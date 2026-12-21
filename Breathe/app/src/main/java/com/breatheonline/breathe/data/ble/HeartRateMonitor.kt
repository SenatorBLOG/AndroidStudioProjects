package com.breatheonline.breathe.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class SensorStatus { IDLE, SCANNING, CONNECTING, CONNECTED, NOT_FOUND, LOST, FAILED }

data class FoundSensor(val address: String, val name: String)

data class HeartRateState(
    val status:  SensorStatus      = SensorStatus.IDLE,
    val found:   List<FoundSensor> = emptyList(),
    val sensor:  FoundSensor?      = null,
    /** Null until the first reading, and while the sensor has no skin contact. */
    val bpm:     Int?              = null,
    /** Last 60 readings, oldest first. */
    val history: List<Int>         = emptyList(),
)

/**
 * Live pulse from any Bluetooth LE sensor with the standard Heart Rate service: chest straps,
 * arm bands, watches that broadcast heart rate. Readings stay in memory and are never stored.
 */
@Singleton
class HeartRateMonitor @Inject constructor(@ApplicationContext private val context: Context) {

    private val _state = MutableStateFlow(HeartRateState())
    val state: StateFlow<HeartRateState> = _state.asStateFlow()

    private val main = Handler(Looper.getMainLooper())
    private val adapter get() = context.getSystemService(BluetoothManager::class.java)?.adapter
    private var gatt: BluetoothGatt? = null
    private var scanning = false

    /** False on phones without Bluetooth LE. */
    val supported: Boolean
        get() = adapter != null && context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    val bluetoothOn: Boolean get() = adapter?.isEnabled == true

    val permissionsGranted: Boolean
        get() = PERMISSIONS.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    // ── Search ────────────────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    fun search() {
        if (_state.value.status == SensorStatus.CONNECTED || !permissionsGranted) return
        stopScan()
        closeGatt()
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner
        if (scanner == null) {
            _state.value = HeartRateState(status = SensorStatus.FAILED)
            return
        }
        _state.value = HeartRateState(status = SensorStatus.SCANNING)
        scanning = true
        scanner.startScan(
            listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(HEART_RATE_SERVICE)).build()),
            ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                // Bluetooth 5 sensors may announce themselves only in the newer, extended format.
                .setLegacy(adapter?.isLeExtendedAdvertisingSupported != true)
                .setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
                .build(),
            scanCallback,
        )
        main.postDelayed(scanTimeout, SCAN_MS)
    }

    /** Ends the search but keeps a sensor that is already connected. */
    fun stopSearch() {
        stopScan()
        if (_state.value.status != SensorStatus.CONNECTED && _state.value.status != SensorStatus.CONNECTING) {
            _state.value = HeartRateState()
        }
    }

    private val scanTimeout = Runnable {
        stopScan()
        _state.update { it.copy(status = if (it.found.isEmpty()) SensorStatus.NOT_FOUND else SensorStatus.IDLE) }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val name = result.scanRecord?.deviceName ?: result.device.name ?: result.device.address
            val sensor = FoundSensor(result.device.address, name)
            _state.update { s ->
                if (s.found.any { it.address == sensor.address }) s else s.copy(found = s.found + sensor)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            main.post {
                stopScan()
                _state.value = HeartRateState(status = SensorStatus.FAILED)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScan() {
        main.removeCallbacks(scanTimeout)
        if (!scanning) return
        scanning = false
        // Throws when Bluetooth was turned off in the meantime.
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
    }

    // ── Connection ────────────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    fun connect(sensor: FoundSensor) {
        if (!permissionsGranted) return
        stopScan()
        closeGatt()
        val device = runCatching { adapter?.getRemoteDevice(sensor.address) }.getOrNull() ?: return
        _state.value = HeartRateState(status = SensorStatus.CONNECTING, sensor = sensor)
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        main.postDelayed(connectTimeout, CONNECT_MS)
    }

    fun disconnect() {
        stopScan()
        closeGatt()
        _state.value = HeartRateState()
    }

    private val connectTimeout = Runnable { end(SensorStatus.FAILED) }

    private fun end(status: SensorStatus) {
        closeGatt()
        _state.update { HeartRateState(status = status, sensor = it.sensor) }
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        main.removeCallbacks(connectTimeout)
        gatt?.let { runCatching { it.disconnect(); it.close() } }
        gatt = null
    }

    @SuppressLint("MissingPermission")
    private val gattCallback = object : BluetoothGattCallback() {
        // Callbacks come on a Bluetooth thread. Those of an earlier connection are ignored.
        private fun onMain(from: BluetoothGatt, action: () -> Unit) { main.post { if (from === gatt) action() } }

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) = onMain(g) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED    -> if (!g.discoverServices()) end(SensorStatus.FAILED)
                BluetoothProfile.STATE_DISCONNECTED ->
                    end(if (_state.value.status == SensorStatus.CONNECTED) SensorStatus.LOST else SensorStatus.FAILED)
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) = onMain(g) {
            val measurement = g.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT)
            val config = measurement?.getDescriptor(CLIENT_CONFIG)
            if (config == null || !g.setCharacteristicNotification(measurement, true) || !enableNotifications(g, config)) {
                end(SensorStatus.FAILED)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) = onMain(g) {
            main.removeCallbacks(connectTimeout)
            if (status == BluetoothGatt.GATT_SUCCESS) _state.update { it.copy(status = SensorStatus.CONNECTED) }
            else end(SensorStatus.FAILED)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) =
            onMain(g) { onReading(parseHeartRate(value)) }

        @Deprecated("Used by Android 12 and older")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            val value = c.value?.copyOf() ?: return
            onMain(g) { onReading(parseHeartRate(value)) }
        }
    }

    private fun onReading(bpm: Int?) = _state.update {
        it.copy(bpm = bpm, history = if (bpm == null) it.history else (it.history + bpm).takeLast(HISTORY))
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(g: BluetoothGatt, config: BluetoothGattDescriptor): Boolean {
        val on = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return g.writeDescriptor(config, on) == android.bluetooth.BluetoothStatusCodes.SUCCESS
        }
        @Suppress("DEPRECATION")
        config.value = on
        @Suppress("DEPRECATION")
        return g.writeDescriptor(config)
    }

    companion object {
        /** Before Android 12, searching for Bluetooth devices needed the location permission. */
        val PERMISSIONS: Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

        private val HEART_RATE_SERVICE     = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HEART_RATE_MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        private val CLIENT_CONFIG          = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private const val HISTORY    = 60
        private const val SCAN_MS    = 20_000L
        private const val CONNECT_MS = 15_000L
    }
}
