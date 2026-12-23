package ru.zifra42.app.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthLayoutFixerTest {
    @Test
    fun convertsRussianLayoutToEnglishLogin() {
        assertEquals("ivanov.42", fixRussianLayout("шмфтщмю42"))
        assertEquals("student_test", fixRussianLayout("ыегвуте_еуые"))
    }

    @Test
    fun preservesLatinDigitsAndSymbols() {
        assertEquals("alex.petrov-25@edu", fixRussianLayout("alex.petrov-25@edu"))
    }

    @Test
    fun detectsCyrillicOnlyWhenPresent() {
        assertTrue(hasCyrillic("шмфтщм"))
        assertTrue(hasCyrillic("ivanё"))
        assertFalse(hasCyrillic("ivanov.25"))
        assertFalse(hasCyrillic(""))
    }
}
