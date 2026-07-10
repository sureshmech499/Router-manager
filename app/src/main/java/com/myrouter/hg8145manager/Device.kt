package com.myrouter.hg8145manager

data class Device(
    val host: String,
    val type: String,
    val ip: String,
    val mac: String,
    val status: String
) {
    val isOnline: Boolean get() = status.equals("Online", ignoreCase = true)
}
