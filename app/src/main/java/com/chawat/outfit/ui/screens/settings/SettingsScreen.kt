package com.chawat.outfit.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chawat.outfit.data.preferences.SecurePreferencesManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val securePreferencesManager = remember { SecurePreferencesManager(context) }
    val scope = rememberCoroutineScope()
    
    val currentApiKey by securePreferencesManager.apiKeyFlow.collectAsState(initial = null)
    var apiKeyInput by remember { mutableStateOf("") }
    var showSuccessMessage by remember { mutableStateOf(false) }
    
    LaunchedEffect(currentApiKey) {
        if (currentApiKey != null) {
            apiKeyInput = currentApiKey!!
        }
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
                .padding(16.dp)
        ) {
            Text(
                "Groq API Key",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { 
                    apiKeyInput = it
                    showSuccessMessage = false
                },
                label = { Text("Enter your API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        securePreferencesManager.saveApiKey(apiKeyInput)
                        showSuccessMessage = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Key")
            }
            
            if (showSuccessMessage) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "API Key saved securely!",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Your API key is securely encrypted on this device using Android Keystore. Outfit does not send your data anywhere except directly to the Groq API.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
