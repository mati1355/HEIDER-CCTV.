package com.heider.cctv.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun hashAndVerifyPassword_worksCorrectly() {
        val stored = PasswordHasher.hashPassword("Seguridad2026!")
        assertTrue(PasswordHasher.verifyPassword("Seguridad2026!", stored))
        assertFalse(PasswordHasher.verifyPassword("OtraClave", stored))
    }
}
