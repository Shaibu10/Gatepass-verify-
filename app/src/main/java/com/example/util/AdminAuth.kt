package com.example.util

import java.security.MessageDigest

object AdminAuth {
  private const val ADMIN_ACCESS_CODE = "Developer shai"

  fun verifyAccessCode(input: String): Boolean {
    val candidate = input.trim().toByteArray(Charsets.UTF_8)
    val expected = ADMIN_ACCESS_CODE.toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(candidate, expected)
  }
}
