package com.breatheonline.breathe.viewmodel

import androidx.lifecycle.ViewModel
import com.breatheonline.breathe.data.ble.FoundSensor
import com.breatheonline.breathe.data.ble.HeartRateMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HeartRateViewModel @Inject constructor(private val monitor: HeartRateMonitor) : ViewModel() {
    val state = monitor.state
    val supported get() = monitor.supported
    val bluetoothOn get() = monitor.bluetoothOn
    val permissionsGranted get() = monitor.permissionsGranted

    fun search() = monitor.search()
    fun stopSearch() = monitor.stopSearch()
    fun connect(sensor: FoundSensor) = monitor.connect(sensor)
    fun disconnect() = monitor.disconnect()
}
