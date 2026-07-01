package com.chawat.outfit.ui.screens.home

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import java.io.File
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chawat.outfit.data.local.entity.StoreWithContacts

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToScan: () -> Unit,
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModelFactory(application)
    )
    
    val stores by viewModel.stores.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val sortAscending by viewModel.sortAscending.collectAsState()
    
    val distinctCities by viewModel.distinctCities.collectAsState()
    
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var exportFormatToRename by remember { mutableStateOf<String?>(null) }

    fun shareExportFile(file: File, mimeType: String) {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Share Export File"))
    }

    val isLoading by viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("OUTFIT", style = MaterialTheme.typography.titleLarge) },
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
                                    text = { Text("Export list as CSV") },
                                    onClick = {
                                        showExportMenu = false
                                        exportFormatToRename = "CSV"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export list as Excel") },
                                    onClick = {
                                        showExportMenu = false
                                        exportFormatToRename = "Excel"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export list as JSON") },
                                    onClick = {
                                        showExportMenu = false
                                        exportFormatToRename = "JSON"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export list as PDF Table") },
                                    onClick = {
                                        showExportMenu = false
                                        exportFormatToRename = "PDF Table"
                                    }
                                )
                            }
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                )
                
                if (exportFormatToRename != null) {
                    com.chawat.outfit.ui.components.ExportRenameDialog(
                        format = exportFormatToRename!!,
                        onConfirm = { customName ->
                            val file = when(exportFormatToRename) {
                                "CSV" -> com.chawat.outfit.util.export.ExportManager.exportToCsv(context, stores, customName)
                                "Excel" -> com.chawat.outfit.util.export.ExportManager.exportToExcel(context, stores, customName)
                                "JSON" -> com.chawat.outfit.util.export.ExportManager.exportToJson(context, stores, customName)
                                "PDF Table" -> com.chawat.outfit.util.export.ExportManager.exportListToPdf(context, stores, customName)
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
                            exportFormatToRename = null
                        },
                        onDismiss = { exportFormatToRename = null }
                    )
                }
                
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    placeholder = { Text("Search stores, contacts, GST...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true
                )
                
                // Quick Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(Icons.Filled.FilterList, contentDescription = "Filter")
                    }
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(Icons.Filled.Sort, contentDescription = "Sort")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            var expanded by remember { mutableStateOf(false) }
                            val standardCats = listOf(QuickFilter.MENS, QuickFilter.LADIES, QuickFilter.KIDS, QuickFilter.FAMILY_STORE)
                            val isStandardSelected = filters.quickFilter in standardCats
                            
                            Box {
                                FilterChip(
                                    selected = isStandardSelected,
                                    onClick = { expanded = true },
                                    label = { 
                                        Text(if (isStandardSelected) filters.quickFilter.name.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " ") else "Categories") 
                                    },
                                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
                                )
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    standardCats.forEach { qf ->
                                        DropdownMenuItem(
                                            text = { Text(qf.name.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " ")) },
                                            onClick = {
                                                expanded = false
                                                viewModel.setQuickFilter(qf)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        
                        val otherFilters = listOf(QuickFilter.ALL, QuickFilter.BENGALURU, QuickFilter.FAVORITES)
                        items(otherFilters) { quickFilter ->
                            FilterChip(
                                selected = filters.quickFilter == quickFilter,
                                onClick = { viewModel.setQuickFilter(quickFilter) },
                                label = { Text(quickFilter.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToScan,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Card")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(6) {
                        StoreCardSkeleton()
                    }
                }
            } else if (stores.isEmpty()) {
                EmptyState(searchQuery.isNotEmpty() || filters.quickFilter != QuickFilter.ALL)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(stores, key = { it.store.id }) { storeWithContacts ->
                        StoreCard(
                            storeWithContacts = storeWithContacts,
                            onToggleFavorite = { isFav -> 
                                viewModel.toggleFavorite(storeWithContacts.store.id, isFav) 
                            },
                            onClick = { onNavigateToDetail(storeWithContacts.store.id) }
                        )
                    }
                }
            }
        }
    }
    
    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }) {
            SortBottomSheet(
                currentOption = sortOption,
                isAscending = sortAscending,
                onSortChanged = { option, asc ->
                    viewModel.updateSort(option, asc)
                    showSortSheet = false
                }
            )
        }
    }
    
    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            FilterBottomSheet(
                filters = filters,
                cities = distinctCities,
                onApply = { newFilters ->
                    viewModel.updateFilters { newFilters }
                    showFilterSheet = false
                },
                onClear = {
                    viewModel.updateFilters { StoreFilters(quickFilter = it.quickFilter) }
                    showFilterSheet = false
                }
            )
        }
    }
}

@Composable
fun StoreCard(
    storeWithContacts: StoreWithContacts,
    onToggleFavorite: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val store = storeWithContacts.store
    val primaryContact = storeWithContacts.contacts.find { it.isPrimary } ?: storeWithContacts.contacts.firstOrNull()
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = store.shopName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    val location = listOfNotNull(store.area?.takeIf { it.isNotBlank() }, store.city?.takeIf { it.isNotBlank() }).joinToString(", ")
                    if (location.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = location,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = { onToggleFavorite(!store.isFavorite) }) {
                        Icon(
                            imageVector = if (store.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (store.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = "Contact",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = primaryContact?.name ?: "No Name",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                if (store.rating > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                        Text(text = store.rating.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(Icons.Filled.Star, contentDescription = "Rating", modifier = Modifier.size(12.dp), tint = Color(0xFFFFB300))
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(hasFilters: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (hasFilters) Icons.Filled.SearchOff else Icons.Filled.AddCard,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasFilters) "No results match your filters" else "No stores yet",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (!hasFilters) {
            Text(
                text = "Tap the + button to scan your first business card.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortBottomSheet(
    currentOption: SortOption,
    isAscending: Boolean,
    onSortChanged: (SortOption, Boolean) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Sort By", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        
        SortOption.values().forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSortChanged(option, isAscending) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = option == currentOption,
                    onClick = { onSortChanged(option, isAscending) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(option.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() })
            }
        }
        
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Order", style = MaterialTheme.typography.titleMedium)
            Row {
                FilterChip(
                    selected = isAscending,
                    onClick = { onSortChanged(currentOption, true) },
                    label = { Text("Ascending") }
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(
                    selected = !isAscending,
                    onClick = { onSortChanged(currentOption, false) },
                    label = { Text("Descending") }
                )
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    filters: StoreFilters,
    cities: List<String>,
    onApply: (StoreFilters) -> Unit,
    onClear: () -> Unit
) {
    var localFilters by remember { mutableStateOf(filters) }
    
    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Advanced Filters", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onClear) { Text("Clear All") }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Example for City (could use ExposedDropdownMenu for a real app, keeping it simple for now)
        if (cities.isNotEmpty()) {
            Text("Cities", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cities) { city ->
                    FilterChip(
                        selected = localFilters.cities.contains(city),
                        onClick = { 
                            val newSet = if (localFilters.cities.contains(city)) {
                                localFilters.cities - city
                            } else {
                                localFilters.cities + city
                            }
                            localFilters = localFilters.copy(cities = newSet)
                        },
                        label = { Text(city) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        Text("Status", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = localFilters.hasGstin == true,
                    onCheckedChange = { localFilters = localFilters.copy(hasGstin = if (it) true else null) }
                )
                Text("Has GSTIN")
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = { onApply(localFilters) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Apply Filters")
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun StoreCardSkeleton() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(modifier = Modifier.height(20.dp).fillMaxWidth(0.6f).shimmer())
                Box(modifier = Modifier.size(24.dp).shimmer())
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.height(14.dp).fillMaxWidth(0.4f).shimmer())
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(modifier = Modifier.height(16.dp).fillMaxWidth(0.3f).shimmer())
                Box(modifier = Modifier.height(16.dp).width(30.dp).shimmer())
            }
        }
    }
}

fun Modifier.shimmer(
    visible: Boolean = true,
    durationMillis: Int = 1000
) = composed {
    if (!visible) return@composed this
    val transition = rememberInfiniteTransition()
    val translateAnimation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color.LightGray.copy(alpha = 0.6f),
            Color.LightGray.copy(alpha = 0.2f),
            Color.LightGray.copy(alpha = 0.6f)
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnimation.value, y = translateAnimation.value)
    )
    this.then(Modifier.background(brush))
}
