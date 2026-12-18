package com.example.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object PinGateHelper {
    private const val CODE_HASH = "b3bad974ed019487d06cc3f788e898c78b8430883a6819b4fa5b01aeb4096cea"
    const val CODE_LENGTH = 4
    const val MAX_ATTEMPTS = 5
    const val LOCKOUT_SECONDS = 30

    fun verifyPin(digits: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(digits.toByteArray(StandardCharsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex == CODE_HASH
    }
}
