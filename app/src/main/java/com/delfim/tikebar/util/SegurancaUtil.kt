package com.delfim.tikebar.util

import java.security.MessageDigest

object SegurancaUtil {
    /** Hash simples (SHA-256) do PIN, para não guardar o número em texto puro no banco. */
    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
