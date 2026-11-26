package com.smsforwarder.clean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwarderLogicTest {
    @Test
    fun shouldForward_blocksDisabledEmptyOrSelfLoop() {
        assertFalse(ForwarderLogic.shouldForward(false, "+919876543210", "+911111111111"))
        assertFalse(ForwarderLogic.shouldForward(true, "   ", "+911111111111"))
        assertFalse(ForwarderLogic.shouldForward(true, "+919876543210", "09876543210"))
        assertTrue(ForwarderLogic.shouldForward(true, "+919876543210", "AX-HDFCBK"))
        assertTrue(ForwarderLogic.shouldForward(true, "+919876543210", "+919123456789"))
    }

    @Test
    fun formatSms_andLogPrepend_respectLimit() {
        assertEquals("From: Bank\nOTP 1234", ForwarderLogic.formatSms("Bank", "OTP 1234"))
        val logs = ForwarderLogic.prependLog(listOf("old1", "old2"), "new\nline", maxItems = 2)
        assertEquals(listOf("new line", "old1"), logs)
    }
}
