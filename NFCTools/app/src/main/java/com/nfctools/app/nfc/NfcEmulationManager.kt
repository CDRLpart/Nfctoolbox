package com.nfctools.app.nfc

object NfcEmulationManager {
    @Volatile
    var currentPayload: ByteArray? = null
        private set

    @Volatile
    var description: String? = null
        private set

    fun setPayload(payload: ByteArray, description: String) {
        currentPayload = payload
        this.description = description
    }

    fun updatePayload(payload: ByteArray) {
        currentPayload = payload
    }

    fun clear() {
        currentPayload = null
        description = null
    }
}
