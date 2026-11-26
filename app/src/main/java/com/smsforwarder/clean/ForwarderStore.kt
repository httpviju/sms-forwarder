package com.smsforwarder.clean

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.forwarderDataStore by preferencesDataStore(name = "sms_forwarder")

data class ForwarderState(
    val enabled: Boolean = false,
    val targetNumber: String = "",
    val recentLogs: List<String> = emptyList()
)

object ForwarderLogic {
    fun normalizeDigits(phone: String): String = phone.filter { it.isDigit() }

    fun shouldForward(enabled: Boolean, targetNumber: String, sender: String): Boolean {
        if (!enabled) return false
        val targetDigits = normalizeDigits(targetNumber)
        if (targetDigits.isEmpty()) return false

        // Prevent infinite loop if the target number sends an SMS back to this phone.
        val senderDigits = normalizeDigits(sender)
        if (targetDigits.length >= 7 && senderDigits.length >= 7) {
            if (targetDigits.takeLast(10) == senderDigits.takeLast(10)) return false
        }
        return true
    }

    fun formatSms(sender: String, body: String): String = "From: $sender\n$body"

    fun prependLog(existing: List<String>, line: String, maxItems: Int = 25): List<String> {
        val clean = line.replace('\n', ' ').trim()
        return (listOf(clean) + existing).take(maxItems)
    }
}

class ForwarderStore(private val context: Context) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val TARGET_NUMBER = stringPreferencesKey("target_number")
        val RECENT_LOGS = stringPreferencesKey("recent_logs")
    }

    val stateFlow: Flow<ForwarderState> = context.forwarderDataStore.data.map { prefs ->
        val rawLogs = prefs[Keys.RECENT_LOGS].orEmpty()
        ForwarderState(
            enabled = prefs[Keys.ENABLED] ?: false,
            targetNumber = prefs[Keys.TARGET_NUMBER] ?: "",
            recentLogs = if (rawLogs.isEmpty()) emptyList() else rawLogs.split('\n')
        )
    }

    suspend fun current(): ForwarderState = stateFlow.first()

    suspend fun setEnabled(enabled: Boolean) {
        context.forwarderDataStore.edit { it[Keys.ENABLED] = enabled }
    }

    suspend fun setTargetNumber(number: String) {
        context.forwarderDataStore.edit { it[Keys.TARGET_NUMBER] = number.trim() }
    }

    suspend fun addLog(sender: String, status: String, timestampMillis: Long = System.currentTimeMillis()) {
        val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestampMillis))
        val entry = "$time | $sender | $status"
        context.forwarderDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_LOGS].orEmpty()
                .let { if (it.isEmpty()) emptyList() else it.split('\n') }
            prefs[Keys.RECENT_LOGS] = ForwarderLogic.prependLog(current, entry).joinToString("\n")
        }
    }

    suspend fun clearLogs() {
        context.forwarderDataStore.edit { it.remove(Keys.RECENT_LOGS) }
    }
}
