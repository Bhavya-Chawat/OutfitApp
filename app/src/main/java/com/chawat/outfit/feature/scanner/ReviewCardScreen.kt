package com.chawat.outfit.feature.scanner

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chawat.outfit.data.remote.dto.ContactDto
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewCardScreen(
    parsedJsonEncoded: String,
    onNavigateBack: () -> Unit,
    onSaveSuccess: (Int) -> Unit,
    onViewDuplicate: (Int) -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    // Decode the URI-encoded JSON string
    val decodedJson = remember(parsedJsonEncoded) {
        URLDecoder.decode(parsedJsonEncoded, StandardCharsets.UTF_8.toString())
    }
    
    val viewModel: ReviewViewModel = viewModel(
        factory = ReviewViewModelFactory(application, decodedJson)
    )
    
    val data by viewModel.parsedData.collectAsState()
    val isValid by viewModel.isValid.collectAsState()
    val duplicateStore by viewModel.duplicateFound.collectAsState()

    var shopNameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review & Edit") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                Button(
                    onClick = {
                        var isFormValid = true
                        if (data.shopName.isNullOrBlank()) {
                            shopNameError = "Shop name is required"
                            isFormValid = false
                        } else {
                            shopNameError = null
                        }
                        
                        val firstPhone = data.contacts?.firstOrNull()?.phone ?: ""
                        val digitsOnly = firstPhone.replace(Regex("\\D"), "")
                        if (digitsOnly.isNotBlank() && digitsOnly.length < 10) {
                            phoneError = "Primary phone must be at least 10 digits"
                            isFormValid = false
                        } else {
                            phoneError = null
                        }

                        if (isFormValid && isValid) {
                            viewModel.attemptSave { storeId ->
                                onSaveSuccess(storeId)
                            }
                        } else if (!isFormValid) {
                            Toast.makeText(context, "Please fix the errors", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please complete required fields", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    enabled = isValid
                ) {
                    Text("Save", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (!isValid) {
                Text(
                    text = "Please complete required fields (*)",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            OutlinedTextField(
                value = data.shopName ?: "",
                onValueChange = { v -> 
                    viewModel.updateField { it.copy(shopName = v) }
                    if (v.isNotBlank()) shopNameError = null
                },
                label = { Text("Shop Name *") },
                modifier = Modifier.fillMaxWidth(),
                isError = shopNameError != null,
                supportingText = { shopNameError?.let { Text(it) } }
            )
            
            data.contacts?.forEachIndexed { index, contact ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Contact ${index + 1}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            if (index > 0) {
                                IconButton(onClick = {
                                    val newContacts = data.contacts!!.toMutableList().apply { removeAt(index) }
                                    viewModel.updateField { it.copy(contacts = newContacts) }
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Contact")
                                }
                            } else {
                                Spacer(modifier = Modifier.size(48.dp))
                            }
                        }
                        OutlinedTextField(
                            value = contact.name ?: "",
                            onValueChange = { v -> 
                                val newContacts = data.contacts!!.toMutableList().apply { set(index, contact.copy(name = v)) }
                                viewModel.updateField { it.copy(contacts = newContacts) }
                            },
                            label = { Text("Contact Person") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contact.phone ?: "",
                            onValueChange = { v -> 
                                val newContacts = data.contacts!!.toMutableList().apply { set(index, contact.copy(phone = v)) }
                                viewModel.updateField { it.copy(contacts = newContacts) }
                                if (index == 0) {
                                    val digitsOnly = v.replace(Regex("\\D"), "")
                                    if (digitsOnly.length >= 10) phoneError = null
                                }
                            },
                            label = { Text("Phone Number ${if(index==0) "*" else ""}") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = index == 0 && phoneError != null,
                            supportingText = { if (index == 0) phoneError?.let { Text(it) } }
                        )
                    }
                }
            }
            
            TextButton(
                onClick = {
                    val newContacts = (data.contacts ?: emptyList()) + ContactDto("", "")
                    viewModel.updateField { it.copy(contacts = newContacts) }
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Contact")
                Spacer(Modifier.width(4.dp))
                Text("Add Another Contact")
            }
            
            OutlinedTextField(
                value = data.address ?: "",
                onValueChange = { v -> viewModel.updateField { it.copy(address = v) } },
                label = { Text("Address *") },
                modifier = Modifier.fillMaxWidth()
            )
            
            OutlinedTextField(
                value = data.area ?: "",
                onValueChange = { v -> viewModel.updateField { it.copy(area = v) } },
                label = { Text("Area / Neighborhood") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = data.city ?: "",
                    onValueChange = { v -> viewModel.updateField { it.copy(city = v) } },
                    label = { Text("City") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = data.pincode ?: "",
                    onValueChange = { v -> viewModel.updateField { it.copy(pincode = v) } },
                    label = { Text("Pincode") },
                    modifier = Modifier.weight(1f)
                )
            }
            
            OutlinedTextField(
                value = data.state ?: "",
                onValueChange = { v -> viewModel.updateField { it.copy(state = v) } },
                label = { Text("State") },
                modifier = Modifier.fillMaxWidth()
            )
            
            OutlinedTextField(
                value = data.gstin ?: "",
                onValueChange = { v -> viewModel.updateField { it.copy(gstin = v) } },
                label = { Text("GSTIN") },
                modifier = Modifier.fillMaxWidth()
            )
            
            OutlinedTextField(
                value = data.email ?: "",
                onValueChange = { v -> viewModel.updateField { it.copy(email = v) } },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth()
            )
            
            val standardCategories = listOf("Mens", "Ladies", "Kids", "Family Store")
            var showAddCategoryDialog by remember { mutableStateOf(false) }
            var newCategoryText by remember { mutableStateOf("") }
            
            Text("Categories", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val allCategories = (standardCategories + (data.categories ?: emptyList())).distinct()
                
                allCategories.forEach { cat ->
                    val isSelected = data.categories?.contains(cat) == true
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val current = data.categories?.toMutableList() ?: mutableListOf()
                            if (isSelected) current.remove(cat) else current.add(cat)
                            viewModel.updateField { it.copy(categories = current) }
                        },
                        label = { Text(cat) }
                    )
                }
                
                FilterChip(
                    selected = false,
                    onClick = { showAddCategoryDialog = true },
                    label = { Text("+ Custom", color = MaterialTheme.colorScheme.primary) }
                )
            }
            
            if (showAddCategoryDialog) {
                AlertDialog(
                    onDismissRequest = { showAddCategoryDialog = false },
                    title = { Text("Add Custom Category") },
                    text = {
                        OutlinedTextField(
                            value = newCategoryText,
                            onValueChange = { newCategoryText = it },
                            label = { Text("Category Name") }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (newCategoryText.isNotBlank()) {
                                val current = data.categories?.toMutableList() ?: mutableListOf()
                                current.add(newCategoryText.trim())
                                viewModel.updateField { it.copy(categories = current) }
                            }
                            newCategoryText = ""
                            showAddCategoryDialog = false
                        }) { Text("Add") }
                    },
                    dismissButton = {
                        TextButton(onClick = { 
                            newCategoryText = ""
                            showAddCategoryDialog = false 
                        }) { Text("Cancel") }
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (duplicateStore != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDuplicateDialog() },
            title = { Text("Possible Duplicate Found") },
            text = { Text("A store with a matching phone number or GSTIN already exists: ${duplicateStore?.shopName}. What would you like to do?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissDuplicateDialog()
                    viewModel.forceSave { storeId -> onSaveSuccess(storeId) }
                }) { Text("Save Anyway") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.dismissDuplicateDialog() }) {
                        Text("Cancel")
                    }
                    TextButton(onClick = {
                        viewModel.dismissDuplicateDialog()
                        onViewDuplicate(duplicateStore!!.id)
                    }) {
                        Text("View Existing", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        )
    }
}
