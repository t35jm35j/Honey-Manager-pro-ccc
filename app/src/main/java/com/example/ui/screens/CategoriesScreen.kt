package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryType
import com.example.data.local.TransactionType
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.util.IconRegistry
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.util.UUID

@Composable
fun CategoriesScreen(
    state: HoneyUiState,
    onBack: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteOrArchiveCategory: (CategoryEntity) -> Unit,
    onSaveBudget: (String, Long) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val accent = LocalHoneyAccent.current
    var typeFilter by remember { mutableStateOf(CategoryType.EXPENSE) }
    var editingCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var budgetTarget by remember { mutableStateOf<CategoryEntity?>(null) }

    val monthStart = DateUtils.startOfMonth()
    val monthEnd = DateUtils.endOfMonth()
    val spentMap = remember(state.transactions, typeFilter) {
        val matchType = if (typeFilter == CategoryType.EXPENSE) TransactionType.EXPENSE else TransactionType.INCOME
        state.transactions
            .filter { it.timestamp in monthStart..monthEnd && it.type == matchType && it.categoryId != null }
            .groupBy { it.categoryId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountPaisa } }
    }
    val budgetMap = remember(state.budgets) {
        state.budgets.associateBy { it.categoryId }
    }
    val visibleCats = remember(state.categories, typeFilter) {
        state.categories.filter { !it.isArchived && it.type == typeFilter }
    }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                        Text("Categories & Budgets", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                    IconButton(onClick = onRestoreDefaults) {
                        Icon(Icons.Rounded.Restore, contentDescription = "Restore default categories", tint = accent.primaryAccent)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = typeFilter == CategoryType.EXPENSE,
                        onClick = { typeFilter = CategoryType.EXPENSE },
                        label = { Text("Expense Categories") }
                    )
                    FilterChip(
                        selected = typeFilter == CategoryType.INCOME,
                        onClick = { typeFilter = CategoryType.INCOME },
                        label = { Text("Income Categories") }
                    )
                }
            }

            items(items = visibleCats, key = { it.id }) { cat ->
                val color = Color(cat.colorHex)
                val spent = spentMap[cat.id] ?: 0L
                val budgetLimit = budgetMap[cat.id]?.monthlyLimitPaisa
                val parentName = cat.parentId?.let { catById[it]?.name }

                GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = color) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        GlassIconBadge(IconRegistry.get(cat.iconKey), color, size = 40.dp, iconSize = 20.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (parentName != null) "↳ ${cat.name}" else cat.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                buildString {
                                    if (cat.nameRomanUrdu.isNotBlank()) append(cat.nameRomanUrdu)
                                    if (parentName != null) append(" • Sub of $parentName")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { editingCat = cat; showEditor = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit category", tint = TextSecondary)
                        }
                        IconButton(onClick = { onDeleteOrArchiveCategory(cat) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = ExpenseCoral)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DualAmountText(spent, state.settings.currencyCode, false, color, TextSecondary, 14, 9)
                        if (typeFilter == CategoryType.EXPENSE) {
                            OutlinedButton(
                                onClick = { budgetTarget = cat },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    if (budgetLimit != null && budgetLimit > 0L)
                                        "Limit: ${AmountFormatter.formatNumeric(budgetLimit)}"
                                    else "Set Budget",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    if (typeFilter == CategoryType.EXPENSE && budgetLimit != null && budgetLimit > 0L) {
                        val ratio = (spent.toFloat() / budgetLimit.toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = when {
                                spent > budgetLimit -> ExpenseCoral
                                ratio > 0.8f -> WarningAmber
                                else -> IncomeEmerald
                            },
                            trackColor = Color.White.copy(alpha = 0.08f)
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingCat = null; showEditor = true },
            containerColor = accent.primaryAccent,
            contentColor = ObsidianVoid,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 28.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add custom category")
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            existing = editingCat,
            defaultType = typeFilter,
            parents = state.categories.filter { !it.isArchived && it.type == typeFilter && it.parentId == null },
            onDismiss = { showEditor = false },
            onSave = { onSaveCategory(it); showEditor = false }
        )
    }

    budgetTarget?.let { cat ->
        var limitInput by remember {
            mutableStateOf(budgetMap[cat.id]?.let { AmountFormatter.paisaToInputString(it.monthlyLimitPaisa) } ?: "")
        }
        AlertDialog(
            onDismissRequest = { budgetTarget = null },
            title = { Text("Monthly Budget • ${cat.name}") },
            text = {
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    label = { Text("Monthly Limit (${AmountFormatter.currencySymbol(state.settings.currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = AmountFormatter.parseRupeesInputToPaisa(limitInput) ?: 0L
                    onSaveBudget(cat.id, p)
                    budgetTarget = null
                }) { Text("Save Limit") }
            },
            dismissButton = { TextButton(onClick = { budgetTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    existing: CategoryEntity?,
    defaultType: String,
    parents: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var nameRu by remember { mutableStateOf(existing?.nameRomanUrdu ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: defaultType) }
    var parentId by remember { mutableStateOf(existing?.parentId) }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "category") }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: 0xFF7CE8FFL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameRu, onValueChange = { nameRu = it }, label = { Text("Roman Urdu Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Parent Category (Optional Subcategory)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = parentId == null, onClick = { parentId = null }, label = { Text("Top-level") })
                    parents.filter { it.id != existing?.id }.forEach { p ->
                        FilterChip(selected = parentId == p.id, onClick = { parentId = p.id }, label = { Text(p.name) })
                    }
                }
                Text("Icon", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconRegistry.allKeys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (iconKey == key) Color(colorHex).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (iconKey == key) Color(colorHex) else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(IconRegistry.get(key), contentDescription = key, tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconRegistry.colorPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (colorHex == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = LocalHoneyAccent.current.primaryAccent, contentColor = ObsidianVoid),
                onClick = {
                    if (name.isBlank()) return@Button
                    onSave(
                        (existing ?: CategoryEntity(
                            id = "cat_${UUID.randomUUID()}",
                            name = name.trim(),
                            type = type
                        )).copy(
                            name = name.trim(),
                            nameRomanUrdu = nameRu.trim(),
                            type = type,
                            parentId = parentId,
                            iconKey = iconKey,
                            colorHex = colorHex
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
