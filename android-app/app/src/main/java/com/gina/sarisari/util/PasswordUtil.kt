package com.gina.sarisari.util

import java.security.MessageDigest

object PasswordUtil {
    fun hash(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verify(raw: String, hash: String): Boolean = hash(raw) == hash
}
