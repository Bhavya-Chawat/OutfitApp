package com.chawat.outfit.ui.screens.detail

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.chawat.outfit.R
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chawat.outfit.data.remote.dto.ParsedStoreData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    storeId: Int?,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit
) {
    if (storeId == null) {
        onNavigateBack()
        return
    }

    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: DetailViewModel = viewModel(factory = DetailViewModelFactory(application, storeId))
    
    val storeWithContacts by viewModel.storeWithContacts.collectAsState()
    
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var exportFormatToRename by remember { mutableStateOf<String?>(null) }

    fun shareExportFile(file: java.io.File, mimeType: String) {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Share Export File"))
    }

    val data = storeWithContacts ?: return
    val store = data.store
    val contacts = data.contacts
    
    if (exportFormatToRename != null) {
        com.chawat.outfit.ui.components.ExportRenameDialog(
            format = exportFormatToRename!!,
            onConfirm = { customName ->
                val file = com.chawat.outfit.util.export.ExportManager.exportToPdf(context, data, customName)
                shareExportFile(file, "application/pdf")
                exportFormatToRename = null
            },
            onDismiss = { exportFormatToRename = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showExportMenu = true }) {
                            Icon(Icons.Filled.Download, contentDescription = "Export")
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export as PDF Card") },
                                onClick = {
                                    showExportMenu = false
                                    exportFormatToRename = "PDF Card"
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share as Text") },
                                onClick = {
                                    showExportMenu = false
                                    val text = "Shop: ${store.shopName}\nLocation: ${listOfNotNull(store.area?.takeIf { it.isNotBlank() }, store.city?.takeIf { it.isNotBlank() }).joinToString(", ")}\nContact: ${contacts.firstOrNull()?.phone ?: ""}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Store Details"))
                                }
                            )
                        }
                    }
                    IconButton(onClick = { 
                        // Convert to ParsedStoreData to re-use Review screen
                        val parsed = ParsedStoreData(
                            id = store.id,
                            shopName = store.shopName,
                            address = store.address,
                            area = store.area,
                            city = store.city,
                            pincode = store.pincode,
                            state = store.state,
                            gstin = store.gstin,
                            email = store.email,
                            website = store.website,
                            categories = store.categories,
                            contacts = contacts.map { com.chawat.outfit.data.remote.dto.ContactDto(it.name, it.phone) },
                            notes = store.notes
                        )
                        val json = Json.encodeToString(parsed)
                        val encoded = URLEncoder.encode(json, StandardCharsets.UTF_8.toString())
                        onNavigateToEdit(encoded)
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = {
                        val shareText = buildString {
                            appendLine(store.shopName)
                            if (!store.area.isNullOrBlank()) appendLine("Area: ${store.area}")
                            appendLine("Address: ${store.address}")
                            contacts.forEach { c -> appendLine("Phone: ${c.phone} ${if (c.name != null) "(${c.name})" else ""}") }
                            if (!store.gstin.isNullOrBlank()) appendLine("GSTIN: ${store.gstin}")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Store Details"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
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
            
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = store.shopName, style = MaterialTheme.typography.headlineMedium)
                    
                }
                IconButton(onClick = { viewModel.toggleFavorite() }) {
                    Icon(
                        imageVector = if (store.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (store.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            HorizontalDivider()

            // Info Section
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Location", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(store.address, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 28.dp))
            
            val loc = listOfNotNull(store.area?.takeIf { it.isNotBlank() }, store.city?.takeIf { it.isNotBlank() }, store.pincode?.takeIf { it.isNotBlank() }).joinToString(", ")
            if (loc.isNotBlank()) Text(loc, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 28.dp))
            
            // Contacts
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Filled.Contacts, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Contacts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            contacts.forEach { contact ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            if (!contact.name.isNullOrBlank()) Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                            Text(contact.phone, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = {
                                viewModel.markContacted()
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                context.startActivity(intent)
                            }) {
                                Icon(Icons.Filled.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                viewModel.markContacted()
                                val cleanNum = contact.phone.replace(Regex("[^0-9]"), "")
                                val formatted = if (cleanNum.startsWith("91")) cleanNum else "91$cleanNum"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$formatted"))
                                context.startActivity(intent)
                            }) {
                                Icon(painter = painterResource(id = R.drawable.ic_whatsapp), contentDescription = "WhatsApp", tint = Color.Unspecified)
                            }
                        }
                    }
                }
            }
            
            HorizontalDivider()
            
            if (!store.gstin.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("GSTIN", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(store.gstin, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 28.dp))
            }
            
            if (store.categories.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp, top = if (store.gstin.isNullOrBlank()) 16.dp else 24.dp)) {
                    Icon(Icons.Filled.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Categories", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 28.dp)) {
                    items(store.categories) { cat ->
                        SuggestionChip(onClick = {}, label = { Text(cat) })
                    }
                }
            }

            HorizontalDivider()

            // Placeholder to remove the old contacts section completely
            
            // Notes
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Filled.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Notes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            var currentNotes by remember(store.notes) { mutableStateOf(store.notes ?: "") }
            
            OutlinedTextField(
                value = currentNotes,
                onValueChange = { currentNotes = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused) {
                            viewModel.updateNotes(currentNotes)
                        }
                    },
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Add notes here...") }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            
            // Rating
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Rating: ${if (store.rating > 0) store.rating.toString() else "Not Rated"}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(
                modifier = Modifier.padding(start = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    Icon(
                        imageVector = if (store.rating >= star) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Rate $star",
                        tint = if (store.rating >= star) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { viewModel.updateRating(star) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
    
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Store") },
            text = { Text("Are you sure you want to delete ${store.shopName}? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteStore { onNavigateBack() }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
