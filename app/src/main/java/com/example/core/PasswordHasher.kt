package com.example.core

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object PasswordHasher {
  private const val SALT_BYTES = 16

  fun generateSalt(): String {
    val bytes = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hash(password: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val input = "$salt:$password".toByteArray(Charsets.UTF_8)
    val hashed = digest.digest(input)
    return Base64.encodeToString(hashed, Base64.NO_WRAP)
  }

  fun verify(password: String, salt: String, expectedHash: String): Boolean {
    val actual = hash(password, salt)
    if (actual.length != expectedHash.length) return false
    var diff = 0
    for (i in actual.indices) {
      diff = diff or (actual[i].code xor expectedHash[i].code)
    }
    return diff == 0
  }
}
