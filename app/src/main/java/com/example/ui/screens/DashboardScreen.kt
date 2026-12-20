package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DashboardSectionId
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.EntryMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MonoFont
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TransferCyan
import com.example.ui.theme.WarningAmber
import com.example.ui.util.IconRegistry
import com.example.ui.util.S
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    state: HoneyUiState,
    strings: S,
    onToggleHideBalances: () -> Unit,
    onQuickAction: (EntryMode) -> Unit,
    onQuickAddLoan: () -> Unit,
    onNavigate: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onSaveDashboardLayout: (List<String>, Set<String>) -> Unit
) {
    val accent = LocalHoneyAccent.current
    var showCustomizeDialog by remember { mutableStateOf(false) }
    val hide = state.settings.hideBalances
    val cur = state.settings.currencyCode

    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accMap = remember(state.accounts) { state.accounts.associate { it.account.id to it.account } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header & Utility Hub
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hm_monogram_1797746858116),
                        contentDescription = "Honey Manager",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, accent.primaryBorder, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (state.settings.ownerName.isNotBlank()) state.settings.ownerName else "HONEY MANAGER",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Made by Honey • Offline Vault",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.primaryAccent.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showCustomizeDialog = true }, modifier = Modifier.testTag("dashboard_customize_btn")) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Customize Dashboard", tint = MetallicSilver)
                    }
                    IconButton(onClick = { onNavigate("settings") }, modifier = Modifier.testTag("dashboard_settings_btn")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings & Security", tint = MetallicSilver)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Secondary Pages Pill Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UtilityPill(strings.reports, Icons.Rounded.Assessment, accent.primaryAccent, "shortcut_reports") { onNavigate("reports") }
                UtilityPill(strings.reminders, Icons.Rounded.NotificationsActive, WarningAmber, "shortcut_reminders") { onNavigate("reminders") }
                UtilityPill(strings.categories, Icons.Rounded.Category, accent.secondaryAccent, "shortcut_categories") { onNavigate("categories") }
                UtilityPill(strings.settings, Icons.Rounded.Settings, MetallicSilver, "shortcut_settings") { onNavigate("settings") }
            }
        }

        // Dynamic ordered sections per user customization
        val visibleSections = state.dashboardOrder.filter { it !in state.hiddenSections }
        items(items = visibleSections, key = { it }) { sectionId ->
            when (sectionId) {
                DashboardSectionId.BALANCE -> {
                    LiquidHeroCard {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.totalBalance.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                    color = accent.primaryAccent
                                )
                                IconButton(
                                    onClick = onToggleHideBalances,
                                    modifier = Modifier.testTag("toggle_balance_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (hide) "Show balance" else "Hide balance",
                                        tint = MetallicSilver
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            DualAmountText(
                                amountPaisa = state.totalBalancePaisa,
                                currencyCode = cur,
                                hidden = hide,
                                numericColor = TextPrimary,
                                wordsColor = MetallicSilver.copy(alpha = 0.88f),
                                numericFontSize = 32,
                                wordsFontSize = 13,
                                maxWordsLines = 3
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${state.accounts.count { !it.account.isArchived }} active accounts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = if (state.overdueLoanCount > 0) "${state.overdueLoanCount} overdue loan" else cur,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
                                    color = if (state.overdueLoanCount > 0) ExpenseCoral else accent.primaryAccent
                                )
                            }
                        }
                    }
                }

                DashboardSectionId.TODAY_SUMMARY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.todaySummary)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassCard(modifier = Modifier.weight(1f), borderAccent = IncomeEmerald) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassIconBadge(Icons.Rounded.ArrowDownward, IncomeEmerald, size = 34.dp, iconSize = 18.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.income, style = MaterialTheme.typography.labelLarge, color = IncomeEmerald)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                DualAmountText(
                                    amountPaisa = state.todayIncomePaisa,
                                    currencyCode = cur,
                                    hidden = hide,
                                    numericColor = TextPrimary,
                                    wordsColor = TextSecondary,
                                    numericFontSize = 17,
                                    wordsFontSize = 10
                                )
                            }
                            GlassCard(modifier = Modifier.weight(1f), borderAccent = ExpenseCoral) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassIconBadge(Icons.Rounded.ArrowUpward, ExpenseCoral, size = 34.dp, iconSize = 18.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.expense, style = MaterialTheme.typography.labelLarge, color = ExpenseCoral)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                DualAmountText(
                                    amountPaisa = state.todayExpensePaisa,
                                    currencyCode = cur,
                                    hidden = hide,
                                    numericColor = TextPrimary,
                                    wordsColor = TextSecondary,
                                    numericFontSize = 17,
                                    wordsFontSize = 10
                                )
                            }
                        }
                    }
                }

                DashboardSectionId.QUICK_ACTIONS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.quickActions)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(strings.income, Icons.Rounded.Add, IncomeEmerald, Modifier.weight(1f), "qa_income") {
                                onQuickAction(EntryMode.INCOME)
                            }
                            QuickActionTile(strings.expense, Icons.Rounded.Remove, ExpenseCoral, Modifier.weight(1f), "qa_expense") {
                                onQuickAction(EntryMode.EXPENSE)
                            }
                            QuickActionTile(strings.loans, Icons.Rounded.Handshake, accent.secondaryAccent, Modifier.weight(1f), "qa_loan") {
                                onQuickAddLoan()
                            }
                            QuickActionTile(strings.transfer, Icons.Rounded.SwapHoriz, TransferCyan, Modifier.weight(1f), "qa_transfer") {
                                onQuickAction(EntryMode.TRANSFER)
                            }
                        }
                    }
                }

                DashboardSectionId.MY_ACCOUNTS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.myAccounts, strings.seeAll, { onNavigate("accounts") })
                        val activeAccs = state.accounts.filter { !it.account.isArchived }
                        if (activeAccs.isEmpty()) {
                            EmptyGlassState(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = "No Accounts Yet",
                                subtitle = "Create Cash, Bank, Easypaisa or JazzCash accounts.",
                                actionText = "Manage Accounts",
                                onAction = { onNavigate("accounts") }
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                activeAccs.forEach { awb ->
                                    val accColor = Color(awb.account.colorHex)
                                    GlassCard(
                                        modifier = Modifier.width(196.dp),
                                        borderAccent = if (awb.isLowBalance) WarningAmber else accColor,
                                        onClick = { onNavigate("accounts") }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            GlassIconBadge(IconRegistry.get(awb.account.iconKey), accColor, size = 34.dp, iconSize = 18.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    awb.account.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (awb.isLowBalance) {
                                                    Text("Low balance", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        DualAmountText(
                                            amountPaisa = awb.balancePaisa,
                                            currencyCode = cur,
                                            hidden = hide || awb.account.isBalanceHidden,
                                            numericFontSize = 16,
                                            wordsFontSize = 10
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardSectionId.LOAN_SUMMARY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.loanSummary, strings.seeAll, { onNavigate("loans") })
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassCard(modifier = Modifier.weight(1f), borderAccent = IncomeEmerald, onClick = { onNavigate("loans") }) {
                                Text(strings.receivable, style = MaterialTheme.typography.labelLarge, color = IncomeEmerald)
                                Spacer(modifier = Modifier.height(6.dp))
                                DualAmountText(
                                    amountPaisa = state.totalReceivablePaisa,
                                    currencyCode = cur,
                                    hidden = hide,
                                    numericFontSize = 16,
                                    wordsFontSize = 10
                                )
                            }
                            GlassCard(modifier = Modifier.weight(1f), borderAccent = accent.secondaryAccent, onClick = { onNavigate("loans") }) {
                                Text(strings.payable, style = MaterialTheme.typography.labelLarge, color = accent.secondaryAccent)
                                Spacer(modifier = Modifier.height(6.dp))
                                DualAmountText(
                                    amountPaisa = state.totalPayablePaisa,
                                    currencyCode = cur,
                                    hidden = hide,
                                    numericFontSize = 16,
                                    wordsFontSize = 10
                                )
                            }
                        }
                    }
                }

                DashboardSectionId.MONTHLY_SUMMARY -> {
                    val net = state.monthIncomePaisa - state.monthExpensePaisa
                    val totalFlow = (state.monthIncomePaisa + state.monthExpensePaisa).coerceAtLeast(1L)
                    val incomeRatio = (state.monthIncomePaisa.toFloat() / totalFlow.toFloat()).coerceIn(0f, 1f)
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("reports") }) {
                        SectionHeader("${strings.monthlySummary} • ${DateUtils.formatMonthYear(System.currentTimeMillis())}")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.income, style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                                DualAmountText(state.monthIncomePaisa, cur, hide, IncomeEmerald, TextSecondary, 15, 10)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(strings.expense, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral)
                                DualAmountText(state.monthExpensePaisa, cur, hide, ExpenseCoral, TextSecondary, 15, 10)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { if (state.monthIncomePaisa + state.monthExpensePaisa == 0L) 0.5f else incomeRatio },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = IncomeEmerald,
                            trackColor = ExpenseCoral.copy(alpha = 0.55f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.netProfit, style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            DualAmountText(
                                amountPaisa = net,
                                currencyCode = cur,
                                hidden = hide,
                                numericColor = if (net >= 0) IncomeEmerald else ExpenseCoral,
                                wordsColor = TextSecondary,
                                numericFontSize = 15,
                                wordsFontSize = 10,
                                showPlusSign = true
                            )
                        }
                    }
                }

                DashboardSectionId.RECENT_TRANSACTIONS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.recentTransactions, strings.seeAll, { onNavigate("transactions") })
                        val recents = state.transactions.take(5)
                        if (recents.isEmpty()) {
                            EmptyGlassState(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No Transactions Yet",
                                subtitle = "Tap + Income or - Expense above to record your first entry."
                            )
                        } else {
                            recents.forEach { tx ->
                                TransactionRowCard(
                                    tx = tx,
                                    categoryName = catMap[tx.categoryId]?.name,
                                    accountName = accMap[tx.accountId]?.name ?: "Account",
                                    iconKey = catMap[tx.categoryId]?.iconKey ?: "receipt_long",
                                    currencyCode = cur,
                                    hidden = hide,
                                    onClick = { onEditTransaction(tx) }
                                )
                            }
                        }
                    }
                }

                DashboardSectionId.REMINDERS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(strings.upcomingReminders, strings.seeAll, { onNavigate("reminders") })
                        val upcoming = state.reminders.filter { !it.isCompleted && it.isEnabled }.take(3)
                        if (upcoming.isEmpty()) {
                            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("reminders") }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassIconBadge(Icons.Rounded.NotificationsActive, WarningAmber, size = 38.dp, iconSize = 20.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("No Active Reminders", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("Set loan due dates or daily summary alerts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        } else {
                            upcoming.forEach { r ->
                                GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = WarningAmber, onClick = { onNavigate("reminders") }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GlassIconBadge(Icons.Rounded.NotificationsActive, WarningAmber, size = 36.dp, iconSize = 18.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(DateUtils.formatDateTime(r.snoozedUntil ?: r.scheduledAt), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        DashboardCustomizeDialog(
            currentOrder = state.dashboardOrder,
            hiddenSections = state.hiddenSections,
            onDismiss = { showCustomizeDialog = false },
            onSave = { order, hidden ->
                onSaveDashboardLayout(order, hidden)
                showCustomizeDialog = false
            }
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    categoryName: String?,
    accountName: String,
    iconKey: String,
    currencyCode: String,
    hidden: Boolean,
    onClick: () -> Unit
) {
    val isIn = TransactionType.isInflow(tx.type)
    val isTransfer = TransactionType.isTransfer(tx.type)
    val isLoan = TransactionType.isLoanPrincipal(tx.type)
    val color = when {
        isTransfer -> TransferCyan
        isLoan -> LocalHoneyAccent.current.secondaryAccent
        isIn -> IncomeEmerald
        else -> ExpenseCoral
    }
    val icon = when {
        isTransfer -> Icons.Rounded.SwapHoriz
        isLoan -> Icons.Rounded.Handshake
        else -> IconRegistry.get(iconKey)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            GlassIconBadge(icon = icon, tint = color, size = 40.dp, iconSize = 20.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title.ifBlank { categoryName ?: tx.type.replace("_", " ") },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$accountName • ${DateUtils.formatShortDate(tx.timestamp)} ${DateUtils.formatTime(tx.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                DualAmountText(
                    amountPaisa = if (isIn) tx.amountPaisa else -tx.amountPaisa,
                    currencyCode = currencyCode,
                    hidden = hidden,
                    numericColor = color,
                    wordsColor = TextMuted,
                    numericFontSize = 14,
                    wordsFontSize = 9,
                    showPlusSign = true,
                    maxWordsLines = 1
                )
            }
        }
    }
}

@Composable
private fun UtilityPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.testTag(testTag),
        borderAccent = color,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardCustomizeDialog(
    currentOrder: List<String>,
    hiddenSections: Set<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>, Set<String>) -> Unit
) {
    val orderList = remember { mutableStateListOf<String>().apply { addAll(currentOrder) } }
    var hidden by remember { mutableStateOf(hiddenSections) }

    val labelMap = mapOf(
        DashboardSectionId.BALANCE to "Total Balance Card",
        DashboardSectionId.TODAY_SUMMARY to "Today's Income & Expense",
        DashboardSectionId.QUICK_ACTIONS to "Quick Actions",
        DashboardSectionId.MY_ACCOUNTS to "My Accounts",
        DashboardSectionId.LOAN_SUMMARY to "Loan Summary",
        DashboardSectionId.MONTHLY_SUMMARY to "Monthly Financial Summary",
        DashboardSectionId.RECENT_TRANSACTIONS to "Recent Transactions",
        DashboardSectionId.REMINDERS to "Upcoming Reminders"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Dashboard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Show/hide or reorder sections:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                orderList.forEachIndexed { idx, id ->
                    val visible = id !in hidden
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = visible,
                            onCheckedChange = {
                                hidden = if (it) hidden - id else hidden + id
                            }
                        )
                        Text(
                            labelMap[id] ?: id,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val tmp = orderList[idx - 1]
                                orderList[idx - 1] = orderList[idx]
                                orderList[idx] = tmp
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            enabled = idx < orderList.lastIndex,
                            onClick = {
                                val tmp = orderList[idx + 1]
                                orderList[idx + 1] = orderList[idx]
                                orderList[idx] = tmp
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(orderList.toList(), hidden) }) { Text("Save Layout") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
