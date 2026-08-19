package com.example.sensado

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.sensado.databinding.ActivitySensorBinding
import com.example.sensado.model.DatosRx
import java.util.UUID

class SensorActivity : AppCompatActivity() {

    // ------ uuid del servicio del esp32 ------

    private val serviceUuid =
        UUID.fromString(
            "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
        )


    // ------ uuid de la caracteristica tx ------

    private val txUuid =
        UUID.fromString(
            "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"
        )


    // ------ uuid de la caracteristica rx ------

    private val rxUuid =
        UUID.fromString(
            "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"
        )


    private var bluetoothGatt:
            BluetoothGatt? = null


    private var txCharacteristic:
            BluetoothGattCharacteristic? = null

    lateinit var vb: ActivitySensorBinding


    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)

        vb = ActivitySensorBinding.inflate(layoutInflater)

        setContentView(
            vb.root
        )
        window.statusBarColor = Color.WHITE

        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        // ------ recuperar datos del dispositivo ------

        val deviceAddress =
            intent.getStringExtra(
                MainActivity.EXTRA_DEVICE_ADDRESS
            )


        val deviceName =
            intent.getStringExtra(
                MainActivity.EXTRA_DEVICE_NAME
            )


        vb.statusSensor.text = "$deviceName conectado"

        Log.d(
            "SENSADO_BLE",
            "SensorActivity iniciada"
        )

        Log.d(
            "SENSADO_BLE",
            "dispositivo: $deviceName"
        )

        Log.d(
            "SENSADO_BLE",
            "direccion: $deviceAddress"
        )


        if (deviceAddress == null) {

            Log.e(
                "SENSADO_BLE",
                "direccion bluetooth no disponible"
            )

            return
        }


        conectarDispositivo(
            deviceAddress
        )
    }


    // ------ conectar al dispositivo ble ------

    private fun conectarDispositivo(
        address: String
    ) {

        try {

            val bluetoothManager =
                getSystemService(
                    BluetoothManager::class.java
                )


            val bluetoothAdapter =
                bluetoothManager.adapter


            val device =
                bluetoothAdapter.getRemoteDevice(
                    address
                )


            Log.d(
                "SENSADO_BLE",
                "conectando a ${device.address}"
            )


            bluetoothGatt =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

                    device.connectGatt(
                        this,
                        false,
                        gattCallback,
                        BluetoothDevice.TRANSPORT_LE
                    )

                } else {

                    device.connectGatt(
                        this,
                        false,
                        gattCallback
                    )
                }


        } catch (
            exception: SecurityException
        ) {

            Log.e(
                "SENSADO_BLE",
                "error de permisos bluetooth",
                exception
            )
        }
    }


    // ------ callback de bluetooth gatt ------

    private val gattCallback =
        object : BluetoothGattCallback() {


            // ------ cambio de estado de conexion ------

            override fun onConnectionStateChange(
                gatt: BluetoothGatt,
                status: Int,
                newState: Int
            ) {

                super.onConnectionStateChange(
                    gatt,
                    status,
                    newState
                )


                Log.d(
                    "SENSADO_BLE",
                    "status: $status"
                )


                if (
                    newState ==
                    BluetoothGatt.STATE_CONNECTED
                ) {

                    Log.d(
                        "SENSADO_BLE",
                        "BLE conectado"
                    )


                    // ------ buscar servicios ------

                    gatt.discoverServices()

                } else if (
                    newState ==
                    BluetoothGatt.STATE_DISCONNECTED
                ) {

                    Log.d(
                        "SENSADO_BLE",
                        "BLE desconectado"
                    )
                    // ------ cerrar conexion gatt ------

                    try {

                        gatt.close()

                    } catch (
                        exception: Exception
                    ) {

                        Log.e(
                            "SENSADO_BLE",
                            "error cerrando GATT",
                            exception
                        )
                    }


                    bluetoothGatt = null


                    // ------ volver a seleccionar dispositivo ------

                    volverASeleccionDispositivo()
                }
            }


            // ------ servicios encontrados ------

            override fun onServicesDiscovered(
                gatt: BluetoothGatt,
                status: Int
            ) {

                super.onServicesDiscovered(
                    gatt,
                    status
                )


                if (
                    status !=
                    BluetoothGatt.GATT_SUCCESS
                ) {

                    Log.e(
                        "SENSADO_BLE",
                        "error descubriendo servicios: $status"
                    )

                    return
                }


                Log.d(
                    "SENSADO_BLE",
                    "servicios descubiertos"
                )


                // ------ obtener servicio del esp32 ------

                val service =
                    gatt.getService(
                        serviceUuid
                    )


                if (service == null) {

                    Log.e(
                        "SENSADO_BLE",
                        "servicio del ESP32 no encontrado"
                    )

                    return
                }


                Log.d(
                    "SENSADO_BLE",
                    "servicio encontrado"
                )


                // ------ obtener caracteristica tx ------

                txCharacteristic =
                    service.getCharacteristic(
                        txUuid
                    )


                if (
                    txCharacteristic == null
                ) {

                    Log.e(
                        "SENSADO_BLE",
                        "caracteristica TX no encontrada"
                    )

                    return
                }


                Log.d(
                    "SENSADO_BLE",
                    "caracteristica TX encontrada"
                )


                // ------ activar notificaciones ------

                activarNotificaciones(
                    gatt,
                    txCharacteristic!!
                )
            }


            // ------ datos recibidos mediante notification ------

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic:
                BluetoothGattCharacteristic
            ) {

                super.onCharacteristicChanged(
                    gatt,
                    characteristic
                )


                if (
                    characteristic.uuid ==
                    txUuid
                ) {

                    val datos =
                        characteristic.value
                            ?.toString(
                                Charsets.UTF_8
                            )


                    Log.d(
                        "SENSADO_BLE",
                        "datos recibidos: $datos"
                    )


                    try {
                        val dataRx = datos?.split(",")
                        val modelData = DatosRx(dataRx?.get(0).toString().toFloat() ?: 0.0F,
                            dataRx?.get(1).toString() .toFloat()?: 0.0F,
                            dataRx?.get(2).toString()?:"")

                        runOnUiThread {
                            vb.temperatureView.setTemperature(modelData.temperatura)
                            vb.humidityView.setHumidity(modelData.humedad)
                            vb.timeView.text = "TIME: ${modelData.timestamp}"
                            vb.terminalText.text = vb.terminalText.text.toString()+"\n"+"$datos"
                        }
                    }catch (e: Exception){
                        Log.d(
                            "SENSADO_BLE",
                            "Error en datos de llegada"
                        )
                    }


                }
            }
        }

// ------ activar notificaciones ------

    private fun activarNotificaciones(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic
    ) {

        try {

            val resultado =
                gatt.setCharacteristicNotification(
                    characteristic,
                    true
                )


            Log.d(
                "SENSADO_BLE",
                "setCharacteristicNotification: $resultado"
            )


            if (!resultado) {

                Log.e(
                    "SENSADO_BLE",
                    "no se pudo habilitar la notificacion local"
                )

                return
            }


            val descriptor =
                characteristic.getDescriptor(
                    UUID.fromString(
                        "00002902-0000-1000-8000-00805f9b34fb"
                    )
                )


            if (descriptor == null) {

                Log.e(
                    "SENSADO_BLE",
                    "CCCD no encontrado"
                )

                return
            }


            Log.d(
                "SENSADO_BLE",
                "CCCD encontrado"
            )


            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                val resultadoEscritura =
                    gatt.writeDescriptor(
                        descriptor,
                        BluetoothGattDescriptor
                            .ENABLE_NOTIFICATION_VALUE
                    )


                Log.d(
                    "SENSADO_BLE",
                    "writeDescriptor iniciado: $resultadoEscritura"
                )

            } else {

                @Suppress("DEPRECATION")

                descriptor.value =
                    BluetoothGattDescriptor
                        .ENABLE_NOTIFICATION_VALUE


                @Suppress("DEPRECATION")

                val resultadoEscritura =
                    gatt.writeDescriptor(
                        descriptor
                    )


                Log.d(
                    "SENSADO_BLE",
                    "writeDescriptor iniciado: $resultadoEscritura"
                )
            }

        } catch (
            exception: SecurityException
        ) {

            Log.e(
                "SENSADO_BLE",
                "error de permisos",
                exception
            )
        }
    }

    // ------ volver a la seleccion de dispositivos ------

    private fun volverASeleccionDispositivo() {

        runOnUiThread {

            Log.d(
                "SENSADO_BLE",
                "volviendo a seleccion de dispositivos"
            )

            val intent =
                android.content.Intent(
                    this@SensorActivity,
                    MainActivity::class.java
                )

            intent.flags =
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP

            startActivity(intent)

            finish()
        }
    }


    override fun onDestroy() {

        super.onDestroy()


        // ------ cerrar conexion gatt ------

        try {

            bluetoothGatt?.disconnect()

            bluetoothGatt?.close()

            bluetoothGatt = null

        } catch (
            exception: Exception
        ) {

            Log.e(
                "SENSADO_BLE",
                "error cerrando GATT",
                exception
            )
        }
    }
}