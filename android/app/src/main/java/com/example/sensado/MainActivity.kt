package com.example.sensado

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    companion object {

        private const val TAG =
            "SENSADO_BLE"

        const val EXTRA_DEVICE_ADDRESS =
            "device_address"

        const val EXTRA_DEVICE_NAME =
            "device_name"
    }


    private lateinit var bluetoothAdapter:
            BluetoothAdapter

    private var bluetoothScanner:
            BluetoothLeScanner? = null


    private lateinit var deviceListView:
            ListView

    private lateinit var deviceAdapter:
            ArrayAdapter<String>


    private val devices =
        mutableListOf<BluetoothDevice>()


    // ------ solicitar permisos ------

    private val permisosBluetooth =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permisos ->

            Log.d(
                TAG,
                "permisos: $permisos"
            )


            val concedidos =
                permisos.values.all {
                    it
                }


            if (concedidos) {

                Log.d(
                    TAG,
                    "todos los permisos concedidos"
                )

                iniciarBluetooth()

            } else {

                Log.e(
                    TAG,
                    "faltan permisos"
                )

                Toast.makeText(
                    this,
                    "faltan permisos bluetooth",
                    Toast.LENGTH_LONG
                ).show()
            }
        }


    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(
            R.layout.activity_main
        )



        window.statusBarColor = Color.WHITE

        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR


        configurarLista()

        solicitarPermisos()
    }


    // ------ configurar lista ------

    private fun configurarLista() {

        deviceListView =
            findViewById(
                R.id.deviceListView
            )


        deviceAdapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_list_item_1,
                mutableListOf()
            )


        deviceListView.adapter =
            deviceAdapter


        // ------ seleccionar dispositivo ------

        deviceListView.setOnItemClickListener { _, _, position, _ ->

            if (position >= devices.size) {
                return@setOnItemClickListener
            }


            val device =
                devices[position]


            val nombre =
                try {

                    device.name
                        ?: "dispositivo BLE"

                } catch (
                    exception: SecurityException
                ) {

                    "dispositivo BLE"
                }


            // ------ detener escaneo ------

            detenerEscaneo()


            Log.d(
                "SENSADO_BLE",
                "dispositivo seleccionado: $nombre"
            )

            Log.d(
                "SENSADO_BLE",
                "direccion: ${device.address}"
            )


            // ------ enviar dispositivo a SensorActivity ------

            val intent =
                Intent(
                    this,
                    SensorActivity::class.java
                )


            intent.putExtra(
                EXTRA_DEVICE_ADDRESS,
                device.address
            )


            intent.putExtra(
                EXTRA_DEVICE_NAME,
                nombre
            )


            startActivity(
                intent
            )
        }
    }


    // ------ solicitar permisos ------

    private fun solicitarPermisos() {

        val permisos =
            mutableListOf<String>()


        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {

            permisos.add(
                Manifest.permission.BLUETOOTH_SCAN
            )

            permisos.add(
                Manifest.permission.BLUETOOTH_CONNECT
            )
        }


        // ------ ubicacion para escaneo ble ------

        permisos.add(
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        permisos.add(
            Manifest.permission.ACCESS_COARSE_LOCATION
        )


        Log.d(
            TAG,
            "solicitando permisos: $permisos"
        )


        permisosBluetooth.launch(
            permisos.toTypedArray()
        )
    }


    // ------ inicializar bluetooth ------

    private fun iniciarBluetooth() {

        val bluetoothManager =
            getSystemService(
                BluetoothManager::class.java
            )


        bluetoothAdapter =
            bluetoothManager.adapter


        if (!bluetoothAdapter.isEnabled) {

            Toast.makeText(
                this,
                "bluetooth esta apagado",
                Toast.LENGTH_LONG
            ).show()

            Log.e(
                TAG,
                "bluetooth apagado"
            )

            return
        }


        Log.d(
            TAG,
            "bluetooth activo"
        )


        bluetoothScanner =
            bluetoothAdapter.bluetoothLeScanner


        if (bluetoothScanner == null) {

            Log.e(
                TAG,
                "bluetoothLeScanner es null"
            )

            return
        }


        iniciarEscaneo()
    }


    // ------ iniciar escaneo ble ------

    private fun iniciarEscaneo() {

        val scanner =
            bluetoothAdapter.bluetoothLeScanner


        if (scanner == null) {

            Log.e(
                "SENSADO_BLE",
                "scanner BLE es null"
            )

            return
        }


        bluetoothScanner =
            scanner


        devices.clear()

        deviceAdapter.clear()


        val settings =
            android.bluetooth.le.ScanSettings.Builder()
                .setScanMode(
                    android.bluetooth.le.ScanSettings
                        .SCAN_MODE_LOW_LATENCY
                )
                .setCallbackType(
                    android.bluetooth.le.ScanSettings
                        .CALLBACK_TYPE_ALL_MATCHES
                )
                .setReportDelay(0)
                .build()


        Log.d(
            "SENSADO_BLE",
            "iniciando escaneo BLE"
        )


        scanner.startScan(
            null,
            settings,
            scanCallback
        )
    }

// ------ callback del escaneo ------

    private val scanCallback =
        object : ScanCallback() {

            override fun onScanResult(
                callbackType: Int,
                result: ScanResult
            ) {

                val device =
                    result.device


                // ------ obtener nombre del dispositivo ------

                val nombre =
                    try {

                        device.name
                            ?: result
                                .scanRecord
                                ?.deviceName

                    } catch (
                        exception: SecurityException
                    ) {

                        result
                            .scanRecord
                            ?.deviceName
                    }


                // ------ ignorar dispositivos sin nombre ------

                if (nombre.isNullOrBlank()) {
                    return
                }


                // ------ evitar dispositivos duplicados por mac ------

                val yaExiste =
                    devices.any {
                        it.address == device.address
                    }


                if (yaExiste) {
                    return
                }


                // ------ agregar dispositivo ------

                devices.add(
                    device
                )


                Log.d(
                    "SENSADO_BLE",
                    "dispositivo encontrado: $nombre - ${device.address}"
                )


                runOnUiThread {

                    deviceAdapter.add(
                        "$nombre\n${device.address}"
                    )

                    deviceAdapter.notifyDataSetChanged()
                }
            }


            override fun onScanFailed(
                errorCode: Int
            ) {

                Log.e(
                    "SENSADO_BLE",
                    "SCAN FAILED: $errorCode"
                )
            }
        }

    // ------ detener escaneo ------

    private fun detenerEscaneo() {

        try {

            bluetoothScanner?.stopScan(
                scanCallback
            )

        } catch (
            e: SecurityException
        ) {

            Log.e(
                TAG,
                "error deteniendo scanner",
                e
            )
        }
    }


    override fun onDestroy() {

        detenerEscaneo()

        super.onDestroy()
    }
}