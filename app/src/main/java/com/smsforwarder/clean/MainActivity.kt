package com.smsforwarder.clean

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SimpleSmsForwarderScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleSmsForwarderScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as SmsForwarderApp
    val scope = rememberCoroutineScope()
    val state by app.store.stateFlow.collectAsState(initial = ForwarderState())
    val snackbarHostState = remember { SnackbarHostState() }

    var phoneInput by remember { mutableStateOf("") }
    LaunchedEffect(state.targetNumber) {
        if (phoneInput.isEmpty() && state.targetNumber.isNotEmpty()) {
            phoneInput = state.targetNumber
        }
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var permVersion by remember { mutableIntStateOf(0) }
    val missingPermissions = remember(permVersion) {
        requiredPermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }
    val hasPostNoti = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permVersion++
        if (state.enabled && hasPostNoti) {
            SmsForwarderService.start(context)
        }
    }

    val powerManager = context.getSystemService(PowerManager::class.java)
    val batteryIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

    LaunchedEffect(state.enabled, hasPostNoti) {
        if (state.enabled && hasPostNoti) {
            SmsForwarderService.start(context)
        } else if (!state.enabled) {
            SmsForwarderService.stop(context)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("SMS Forwarder") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (missingPermissions.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                "SMS & Notification Permissions Required",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = { permissionLauncher.launch(requiredPermissions.toTypedArray()) }) {
                                Text("Grant Permissions")
                            }
                        }
                    }
                }
            }

            if (!batteryIgnored) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Allow Background Running", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Disable battery restriction so forwarding stays alive when app is closed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (state.enabled) "Auto Forward: ON" else "Auto Forward: OFF",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (state.enabled) "Every incoming SMS forwards in background"
                                else "Turn ON after entering your number",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.enabled,
                            onCheckedChange = { turnOn ->
                                scope.launch {
                                    val candidate = phoneInput.trim().ifEmpty { state.targetNumber }
                                    if (turnOn && ForwarderLogic.normalizeDigits(candidate).isEmpty()) {
                                        snackbarHostState.showSnackbar("Enter forward phone number first")
                                        return@launch
                                    }
                                    if (turnOn && phoneInput.isNotBlank()) {
                                        app.store.setTargetNumber(phoneInput)
                                    }
                                    app.store.setEnabled(turnOn)
                                    if (turnOn && hasPostNoti) {
                                        SmsForwarderService.start(context)
                                    } else if (!turnOn) {
                                        SmsForwarderService.stop(context)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Forward SMS To Number",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Phone Number (e.g. +919876543210)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val cleaned = phoneInput.trim()
                                        if (ForwarderLogic.normalizeDigits(cleaned).isEmpty()) {
                                            snackbarHostState.showSnackbar("Please enter a valid number")
                                            return@launch
                                        }
                                        app.store.setTargetNumber(cleaned)
                                        app.store.setEnabled(true)
                                        if (hasPostNoti) SmsForwarderService.start(context)
                                        snackbarHostState.showSnackbar("Saved & Auto Forward ON -> $cleaned")
                                    }
                                }
                            ) {
                                Text("Save & Start")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val target = phoneInput.trim().ifEmpty { state.targetNumber }
                                        val msg = withContext(Dispatchers.IO) {
                                            val res = SmsSender.sendSms(
                                                context = context,
                                                destination = target,
                                                text = "Test SMS from SMS Forwarder"
                                            )
                                            val outcome = res.getOrElse { "Failed: ${it.message}" }
                                            app.store.addLog("TEST", outcome)
                                            outcome
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            ) {
                                Text("Send Test")
                            }
                        }
                    }
                }
            }

            if (state.recentLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Forwarded", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { scope.launch { app.store.clearLogs() } }) {
                            Text("Clear")
                        }
                    }
                }
                items(state.recentLogs) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
