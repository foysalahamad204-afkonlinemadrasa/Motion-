package com.example

import com.example.data.LicenseCrypto
import com.example.i18n.BnStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bengaliDigitsAndTimeFormat_isCorrect() {
        assertEquals("১০৮০", BnStrings.toBnDigits(1080))
        assertEquals("০:০৩", BnStrings.formatTimeBn(3f))
        assertEquals("০:১০", BnStrings.formatTimeBn(10f))
    }

    @Test
    fun licenseCrypto_formatAndGeneration_isValid() {
        assertTrue(LicenseCrypto.isValidKeyFormat(LicenseCrypto.DEFAULT_STARTER_KEY))
        repeat(10) {
            val generated = LicenseCrypto.generateRandomKey()
            assertTrue("Generated key $generated should match format", LicenseCrypto.isValidKeyFormat(generated))
            assertTrue("Generated key should exclude 0, O, 1, I", !generated.drop(3).any { it in listOf('0', 'O', '1', 'I') })
        }
    }
}
