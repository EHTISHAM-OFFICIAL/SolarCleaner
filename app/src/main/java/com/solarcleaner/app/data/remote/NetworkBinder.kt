package com.solarcleaner.app.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import androidx.annotation.RequiresApi
import com.solarcleaner.app.domain.Esp32Defaults
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ApState { IDLE, REQUESTING, CONNECTED, FAILED }

/**
 * Finds the Wi-Fi [Network] so ESP32 requests are sent through it explicitly.
 * The ESP32 access point has no internet, so Android may otherwise route traffic over
 * mobile data. Binding sockets to the Wi-Fi network avoids that.
 *
 * If there is no Wi-Fi network at all, requests fail immediately instead of silently
 * leaving over mobile data.
 */
class NetworkBinder(context: Context) {
    private val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java)

    private val wifi = MutableStateFlow<Network?>(null)
    private val ap = MutableStateFlow<Network?>(null)
    private val _active = MutableStateFlow<Network?>(null)
    val activeNetwork: StateFlow<Network?> = _active.asStateFlow()

    private val _apState = MutableStateFlow(ApState.IDLE)
    val apState: StateFlow<ApState> = _apState.asStateFlow()

    private var apCallback: ConnectivityManager.NetworkCallback? = null
    private var started = false

    fun currentNetwork(): Network? = _active.value

    private fun publish() {
        _active.value = ap.value ?: wifi.value
    }

    fun start() {
        if (started) return
        started = true
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            // The ESP32 network has no internet; don't require that capability.
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                wifi.value = network
                publish()
            }

            override fun onLost(network: Network) {
                if (wifi.value == network) wifi.value = null
                publish()
            }
        })
    }

    /** Android 10+: asks the system to join the ESP32 access point for this app only. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun connectToAccessPoint() {
        disconnectAccessPoint()
        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(Esp32Defaults.SSID)
            .setWpa2Passphrase(Esp32Defaults.PASSWORD)
            .build()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            // The ESP32 network has no internet; don't require that capability.
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .setNetworkSpecifier(specifier)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                ap.value = network
                _apState.value = ApState.CONNECTED
                publish()
            }

            override fun onUnavailable() {
                _apState.value = ApState.FAILED
            }

            override fun onLost(network: Network) {
                if (ap.value == network) ap.value = null
                _apState.value = ApState.IDLE
                publish()
            }
        }
        apCallback = callback
        _apState.value = ApState.REQUESTING
        cm.requestNetwork(request, callback)
    }

    fun disconnectAccessPoint() {
        apCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }
        apCallback = null
        ap.value = null
        _apState.value = ApState.IDLE
        publish()
    }
}
