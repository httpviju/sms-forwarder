package com.smsforwarder.clean

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val subId = SmsSender.resolveIncomingSubId(intent)
        val grouped = linkedMapOf<String, StringBuilder>()
        var latestTs = System.currentTimeMillis()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            grouped.getOrPut(sender) { StringBuilder() }.append(body)
            if (sms.timestampMillis > 0L) latestTs = sms.timestampMillis
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as SmsForwarderApp
        scope.launch {
            try {
                withTimeoutOrNull(9_000L) {
                    val state = app.store.current()
                    if (!state.enabled) return@withTimeoutOrNull

                    for ((sender, bodyBuilder) in grouped) {
                        if (!ForwarderLogic.shouldForward(state.enabled, state.targetNumber, sender)) {
                            continue
                        }
                        val text = ForwarderLogic.formatSms(sender, bodyBuilder.toString())
                        val res = SmsSender.sendSms(app, state.targetNumber, text, subId)
                        val status = res.getOrElse { "Failed: ${it.message}" }
                        app.store.addLog(sender, status, latestTs)
                    }
                    // Keep service alive if process was woken up cold by SMS_RECEIVED.
                    SmsForwarderService.start(app)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pendingResult = goAsync()
        val app = context.applicationContext as SmsForwarderApp
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val state = app.store.current()
                if (state.enabled && state.targetNumber.isNotBlank()) {
                    SmsForwarderService.start(app)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
