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
    onNavigateBack: () -> Unit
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

    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var dialogTitle by remember { mutableStateOf<String?>(null) }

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
                OutlinedButton(onClick = { 
                    viewModel.fetchAllStores { stores -> 
                        val file = ExportManager.exportToCsv(context, stores)
                        shareExportFile(file, "text/csv")
                    }
                }, modifier = Modifier.weight(1f)) { Text("CSV") }
                
                OutlinedButton(onClick = { 
                    viewModel.fetchAllStores { stores -> 
                        val file = ExportManager.exportToExcel(context, stores)
                        shareExportFile(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    }
                }, modifier = Modifier.weight(1f)) { Text("Excel") }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { 
                    viewModel.fetchAllStores { stores -> 
                        val file = ExportManager.exportToJson(context, stores)
                        shareExportFile(file, "application/json")
                    }
                }, modifier = Modifier.weight(1f)) { Text("JSON") }
                
                OutlinedButton(onClick = { 
                    viewModel.fetchAllStores { stores -> 
                        val file = ExportManager.exportListToPdf(context, stores)
                        shareExportFile(file, "application/pdf")
                    }
                }, modifier = Modifier.weight(1f)) { Text("PDF Table") }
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("App: OUTFIT", style = MaterialTheme.typography.bodyLarge)
                    Text("Developer: Bhavya Chawat", style = MaterialTheme.typography.bodyLarge)
                    Text("Owned by: Rajesh Chawat", style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Version: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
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
}
