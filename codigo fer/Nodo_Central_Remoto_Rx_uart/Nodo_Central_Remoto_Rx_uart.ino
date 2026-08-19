#include <SD.h>
#include <SPI.h>

#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

#define SD_CS   18
#define SD_MOSI 19
#define SD_MISO 20
#define SD_SCK  21

#define BAUD      4800
#define RXPIN     4
#define TXPIN     5

#define BLE_DEVICE_NAME "ESP32-C6-DATOS2"

#define SERVICE_UUID        "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
#define CHARACTERISTIC_TX   "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"
#define CHARACTERISTIC_RX   "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"

HardwareSerial SerialFibraOp(1);

const char* filename = "/datos_dht.csv";

File dataFile;

BLECharacteristic* pCharacteristicTX;

bool bleConectado = false;

class MyServerCallbacks : public BLEServerCallbacks {

  void onConnect(BLEServer* pServer) {

    bleConectado = true;

    Serial.println("BLE conectado.");
  }

  void onDisconnect(BLEServer* pServer) {

    bleConectado = false;

    Serial.println("BLE desconectado.");

    pServer->startAdvertising();
  }
};

void iniciarBLE() {

  BLEDevice::init(BLE_DEVICE_NAME);

  BLEServer* pServer =
    BLEDevice::createServer();

  pServer->setCallbacks(
    new MyServerCallbacks()
  );

  BLEService* pService =
    pServer->createService(
      SERVICE_UUID
    );

  pCharacteristicTX =
    pService->createCharacteristic(
      CHARACTERISTIC_TX,
      BLECharacteristic::PROPERTY_NOTIFY
    );

  pCharacteristicTX->addDescriptor(
    new BLE2902()
  );

  BLECharacteristic* pCharacteristicRX =
    pService->createCharacteristic(
      CHARACTERISTIC_RX,
      BLECharacteristic::PROPERTY_WRITE
    );

  pService->start();

  BLEAdvertising* pAdvertising =
    BLEDevice::getAdvertising();

  pAdvertising->addServiceUUID(
    SERVICE_UUID
  );

  pAdvertising->setScanResponse(
    true
  );

  BLEDevice::startAdvertising();

  Serial.println("BLE iniciado.");
  Serial.print("Nombre BLE: ");
  Serial.println(BLE_DEVICE_NAME);
  Serial.println("Esperando conexion BLE...");
}

void enviarPorBLE(
  String temperatura,
  String humedad,
  String tiempo
) {

  if (bleConectado) {

    String datos =
      temperatura + "," +
      humedad + "," +
      tiempo + "\r\n";

    pCharacteristicTX->setValue(
      (uint8_t*)datos.c_str(),
      datos.length()
    );

    pCharacteristicTX->notify();
  }
}

void crearEncabezadoSiNoExiste() {

  if (!SD.exists(filename)) {

    dataFile =
      SD.open(
        filename,
        FILE_WRITE
      );

    if (dataFile) {

      dataFile.println("TEMPERATURE,HUMIDITY,TIMESTAMP_MS");

      dataFile.close();
    }
  }
}

void resetearCSV() {

  if (SD.exists(filename)) {

    SD.remove(filename);
  }

  crearEncabezadoSiNoExiste();

  Serial.println("CSV reiniciado con encabezado.");
}

bool guardarEnSD(
  String linea
) {

  dataFile =
    SD.open(
      filename,
      FILE_APPEND
    );

  if (dataFile) {

    dataFile.println(
      linea
    );

    dataFile.close();

    return true;

  } else {

    Serial.println("Error al abrir el archivo CSV en la SD");

    return false;
  }
}

void setup() {

  Serial.begin(
    115200
  );

  SerialFibraOp.begin(
    BAUD,
    SERIAL_8N1,
    RXPIN,
    TXPIN
  );

  SPI.begin(
    SD_SCK,
    SD_MISO,
    SD_MOSI,
    SD_CS
  );

  if (!SD.begin(SD_CS)) {

    Serial.println("Fallo inicializando la tarjeta SD");

  } else {

    resetearCSV();
  }

  iniciarBLE();

  Serial.println("--- Receptor Central Remoto Listo ---");
}

void loop() {

  if (
    SerialFibraOp.available() > 0
  ) {

    String datosRecibidos =
      SerialFibraOp.readStringUntil(
        '\n'
      );

    datosRecibidos.trim();

    if (
      datosRecibidos.length() > 0
    ) {

      guardarEnSD(
        datosRecibidos
      );

      int indices[3];

      int contadorComas = 0;

      for (
        int i = 0;
        i < datosRecibidos.length();
        i++
      ) {

        if (
          datosRecibidos.charAt(i) == ','
        ) {

          if (
            contadorComas < 3
          ) {

            indices[contadorComas] = i;

            contadorComas++;
          }
        }
      }

      if (
        contadorComas == 2
      ) {

        String strTemp =
          datosRecibidos.substring(
            0,
            indices[0]
          );

        String strHum =
          datosRecibidos.substring(
            indices[0] + 1,
            indices[1]
          );

        String strTime =
          datosRecibidos.substring(
            indices[1] + 1
          );

        enviarPorBLE(
          strTemp,
          strHum,
          strTime
        );

        Serial.println("======= NUEVO DATO REGISTRADO =======");

        Serial.print("Temperatura:     ");
        Serial.print(strTemp);
        Serial.println(" °C");

        Serial.print("Humedad:         ");
        Serial.print(strHum);
        Serial.println(" %");

        Serial.print("Timestamp:       ");
        Serial.print(strTime);
        Serial.println(" ms");

        Serial.println("Estado:          Salvado con éxito en SD.\n");

      } else {

        Serial.println("Error: Cadena de datos corrupta o incompleta recibida.");
      }
    }
  }
}