package com.rachana.pollvoteapp.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Reports whether the device currently has a validated internet connection. */
interface NetworkMonitor {
    val isOnline: StateFlow<Boolean>
}

/**
 * Firestore keeps offline writes pending until the connection returns, which would leave a
 * "Publish" button spinning indefinitely (and invite duplicate submissions). Repositories call
 * this before writing so the user gets an immediate, clear message instead. Reads keep working
 * offline from Firestore's local cache.
 */
fun NetworkMonitor.requireOnline() {
    if (!isOnline.value) throw AppException("You're offline. Check your connection and try again.")
}

class AndroidNetworkMonitor(context: Context) : NetworkMonitor {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val validNetworks = mutableSetOf<Network>()
    private val _isOnline = MutableStateFlow(currentlyOnline())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        // Registered for the lifetime of the process (the monitor is an app-wide singleton).
        connectivity.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                synchronized(validNetworks) {
                    if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                        validNetworks += network
                    } else {
                        validNetworks -= network
                    }
                    _isOnline.value = validNetworks.isNotEmpty()
                }
            }

            override fun onLost(network: Network) {
                synchronized(validNetworks) {
                    validNetworks -= network
                    _isOnline.value = validNetworks.isNotEmpty()
                }
            }
        })
    }

    private fun currentlyOnline(): Boolean {
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
