package com.chawat.outfit.feature.settings

import android.app.Application
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chawat.outfit.BuildConfig
import com.chawat.outfit.data.preferences.SecurePreferencesManager
import com.chawat.outfit.data.remote.GroqRepository
import com.chawat.outfit.util.export.ExportManager
import java.io.File
import kotlin.system.exitProcess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGuide: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(
            application,
            SecurePreferencesManager(context),
            GroqRepository()
        )
    )
    
    val apiKey by viewModel.apiKey.collectAsState()
    val testResult by viewModel.testResult.collectAsState()
    val isTesting by viewModel.isTesting.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    val tokenUsage by viewModel.tokenUsage.collectAsState(initial = 0)
    
    var passwordVisible by remember { mutableStateOf(false) }
    var showRestoreWarning by remember { mutableStateOf(false) }
    var exportFormatToRename by remember { mutableStateOf<String?>(null) }

    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(testResult) {
        testResult?.let {
            dialogTitle = "Connection Test"
            dialogMessage = it
            viewModel.clearTestResult()
        }
    }
    
    LaunchedEffect(actionResult) {
        actionResult?.let {
            dialogTitle = "Result"
            dialogMessage = it
            viewModel.clearActionResult()
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-sqlite3")) { uri ->
        if (uri != null) {
            viewModel.backupDatabase(uri)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.restoreDatabase(uri) {
                // Exit app so new DB loads correctly on next launch
                exitProcess(0)
            }
        }
    }

    fun shareExportFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Export File"))
    }
    
    if (exportFormatToRename != null) {
        com.chawat.outfit.ui.components.ExportRenameDialog(
            format = exportFormatToRename!!,
            onConfirm = { customName ->
                viewModel.fetchAllStores { stores ->
                    val file = when(exportFormatToRename) {
                        "CSV" -> ExportManager.exportToCsv(context, stores, customName)
                        "Excel" -> ExportManager.exportToExcel(context, stores, customName)
                        "JSON" -> ExportManager.exportToJson(context, stores, customName)
                        "PDF Table" -> ExportManager.exportListToPdf(context, stores, customName)
                        else -> null
                    }
                    file?.let {
                        val mime = when(exportFormatToRename) {
                            "CSV" -> "text/csv"
                            "Excel" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            "JSON" -> "application/json"
                            "PDF Table" -> "application/pdf"
                            else -> "*/*"
                        }
                        shareExportFile(it, mime)
                    }
                }
                exportFormatToRename = null
            },
            onDismiss = { exportFormatToRename = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            Text("Groq API Settings", style = MaterialTheme.typography.titleLarge)
            
            OutlinedTextField(
                value = apiKey,
                onValueChange = { viewModel.updateApiKey(it) },
                label = { Text("Groq API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility")
                    }
                }
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.saveApiKey() }, modifier = Modifier.weight(1f)) {
                    Text("Save Key")
                }
                
                OutlinedButton(onClick = { viewModel.testConnection() }, modifier = Modifier.weight(1f), enabled = !isTesting) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Test Connection")
                    }
                }
            }
            
            Text(
                text = "Your API key is stored securely using Android Keystore (AES-256 GCM) on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            Text("API Token Usage (Daily)", style = MaterialTheme.typography.titleLarge)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tokens Used Today", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    // Groq free tier Tokens Per Day (TPD) limit is 200,000 for gpt-oss-20b
                    val maxTokens = 200_000f
                    val progress = (tokenUsage / maxTokens).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                        color = if (progress >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$tokenUsage used", style = MaterialTheme.typography.bodyMedium, color = if (progress >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        Text("200k daily limit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val remainingTokens = (maxTokens - tokenUsage).coerceAtLeast(0f)
                    val cardsRemaining = (remainingTokens / 1200f).toInt()
                    
                    Text(
                        text = "Average scans remaining today: ~${cardsRemaining} cards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    
                    Text(
                        text = "Based on Groq's 200K Tokens Per Day limit for this model and an average of 1,200 tokens per scan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "⚠️ Speed Limit: Groq also enforces an 8,000 Tokens Per Minute (TPM) limit. If you rapidly scan more than ~6 cards in 60 seconds, you may hit a temporary error. Just wait a minute to resume.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            Text("Export Entire Database", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exportFormatToRename = "CSV" }, modifier = Modifier.weight(1f)) { Text("CSV") }
                OutlinedButton(onClick = { exportFormatToRename = "Excel" }, modifier = Modifier.weight(1f)) { Text("Excel") }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exportFormatToRename = "JSON" }, modifier = Modifier.weight(1f)) { Text("JSON") }
                OutlinedButton(onClick = { exportFormatToRename = "PDF Table" }, modifier = Modifier.weight(1f)) { Text("PDF Table") }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            Text("Backup & Restore (Offline)", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { 
                    backupLauncher.launch("outfit_backup_${System.currentTimeMillis()}.db")
                }, modifier = Modifier.weight(1f)) { Text("Backup DB") }
                
                OutlinedButton(onClick = { 
                    showRestoreWarning = true
                }, modifier = Modifier.weight(1f)) { Text("Restore DB", color = MaterialTheme.colorScheme.error) }
            }
            Text(
                text = "Create a direct SQLite file backup of your data. Fully offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            Text("About", style = MaterialTheme.typography.titleLarge)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        headlineContent = { Text("App: Outfit Data", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                        supportingContent = { Text("Developer: Bhavya Chawat") }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("How to Use Guide") },
                        leadingContent = { Icon(Icons.Filled.MenuBook, contentDescription = null) },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                        modifier = Modifier.clickable { onNavigateToGuide() }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Privacy Policy") },
                        leadingContent = { Icon(Icons.Filled.PrivacyTip, contentDescription = null) },
                        modifier = Modifier.clickable { showPrivacyDialog = true }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Terms & Conditions") },
                        leadingContent = { Icon(Icons.Filled.Gavel, contentDescription = null) },
                        modifier = Modifier.clickable { showTermsDialog = true }
                    )
                }
            }
        }
    }

    if (showRestoreWarning) {
        AlertDialog(
            onDismissRequest = { showRestoreWarning = false },
            title = { Text("Restore Database") },
            text = { Text("Warning: Restoring a database will permanently overwrite all current app data. The app will close automatically upon a successful restore. Do you want to proceed?") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreWarning = false
                    restoreLauncher.launch(arrayOf("application/x-sqlite3", "application/octet-stream", "*/*"))
                }) { Text("Proceed", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreWarning = false }) { Text("Cancel") }
            }
        )
    }

    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = { dialogMessage = null },
            title = { Text(dialogTitle ?: "Message") },
            text = { Text(dialogMessage!!) },
            confirmButton = {
                TextButton(onClick = { dialogMessage = null }) { Text("OK") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = { 
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Last Updated: 2026-07-02\n\nOutfit Data is a privacy-first application designed to protect your sensitive information.\n\n1. Data Collection & Storage\nWe do not collect, transmit, or store your personal data on external databases. All saved shop details, backup files, and configurations are stored exclusively on your device's local storage.\n\n2. Image Processing & AI Services\nWhen you scan a visiting card or banner, the image is processed 100% locally on your device using Google ML Kit. The image is never sent to any external server. Only the raw, extracted text is securely transmitted over the internet to Groq's AI API to format the text into Name, GST, Address, etc. Please review Groq's privacy policy regarding their handling of this text data.\n\n3. Internet Requirement\nWhile your database and image processing are completely offline, the app requires an active internet connection to communicate with the Groq AI API for text structuring.\n\n4. Your Rights\nYou have full control over your data. You can delete individual entries or clear all app data at any time through your Android settings.")
                }
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms & Conditions") },
            text = { 
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Welcome to Outfit Data.\n\n1. Usage & Accuracy\nBy using this application, you agree to use it responsibly. The AI text extraction is provided 'as is' and may contain errors, typos, or hallucinations. You are responsible for verifying all extracted data (especially GSTINs and Phone Numbers) before saving or relying on it.\n\n2. API Key Management\nYou are responsible for providing your own Groq API key. You are solely responsible for managing its usage limits, security, and any associated costs from Groq.\n\n3. Internet Connectivity\nThe app stores data offline, but relies on an internet connection to send extracted text to Groq's AI. The AI features will not function without internet access.\n\n4. Liability\nThe developer (Bhavya Chawat) provides this tool without warranty and is not liable for any data loss, business interruptions, API costs, or inaccurate information generated by the AI.\n\n5. Intellectual Property\nThe app's design, UI, and code remain the intellectual property of the developer.")
                }
            },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text("Close") } }
        )
    }
}
