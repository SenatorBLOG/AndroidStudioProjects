package com.breatheonline.breathe.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.breatheonline.breathe.data.ble.FoundSensor
import com.breatheonline.breathe.data.ble.HeartRateMonitor
import com.breatheonline.breathe.data.ble.SensorStatus
import com.breatheonline.breathe.data.health.WatchPulse
import com.breatheonline.breathe.data.health.WatchPulseReader
import com.breatheonline.breathe.utils.UserPrefsKeys
import com.breatheonline.breathe.utils.userPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HeartRateViewModel @Inject constructor(
    private val monitor: HeartRateMonitor,
    private val watchPulseReader: WatchPulseReader,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val state = monitor.state
    val supported get() = monitor.supported
    val bluetoothOn get() = monitor.bluetoothOn
    val permissionsGranted get() = monitor.permissionsGranted

    private val _watchPulse = MutableStateFlow<WatchPulse?>(null)
    /** Pulse from the watch app via Health Connect, when there is no live sensor. */
    val watchPulse: StateFlow<WatchPulse?> = _watchPulse.asStateFlow()

    init {
        reconnectLastSensor()
        rememberConnectedSensor()
        // Watches sync to Health Connect every few minutes; check once a minute while visible
        viewModelScope.launch {
            while (isActive) {
                _watchPulse.value = watchPulseReader.latest()
                delay(60_000)
            }
        }
    }

    fun search() = monitor.search()
    fun stopSearch() = monitor.stopSearch()
    fun connect(sensor: FoundSensor) = monitor.connect(sensor)

    /** Disconnecting on purpose also stops the automatic reconnect. */
    fun disconnect() {
        monitor.disconnect()
        viewModelScope.launch {
            context.userPrefs.edit {
                it.remove(UserPrefsKeys.HR_SENSOR_ADDRESS)
                it.remove(UserPrefsKeys.HR_SENSOR_NAME)
            }
        }
    }

    /** The watch or strap used last time connects by itself, without a new search. */
    private fun reconnectLastSensor() = viewModelScope.launch {
        val idle = monitor.state.value.status.let { it == SensorStatus.IDLE || it == SensorStatus.LOST || it == SensorStatus.FAILED }
        if (!idle || !monitor.supported || !monitor.permissionsGranted || !monitor.bluetoothOn) return@launch
        val prefs = context.userPrefs.data.first()
        val address = prefs[UserPrefsKeys.HR_SENSOR_ADDRESS] ?: return@launch
        monitor.connect(FoundSensor(address, prefs[UserPrefsKeys.HR_SENSOR_NAME] ?: address))
    }

    private fun rememberConnectedSensor() = viewModelScope.launch {
        monitor.state.collect { s ->
            val sensor = s.sensor
            if (s.status == SensorStatus.CONNECTED && sensor != null) {
                context.userPrefs.edit {
                    it[UserPrefsKeys.HR_SENSOR_ADDRESS] = sensor.address
                    it[UserPrefsKeys.HR_SENSOR_NAME] = sensor.name
                }
            }
        }
    }
}
