package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.PeriodReport
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TransferCyan
import com.example.ui.theme.WarningAmber
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.util.Calendar

@Composable
fun ReportsScreen(
    state: HoneyUiState,
    onBack: () -> Unit,
    onBuildReport: (String, Long, Long) -> PeriodReport,
    onExportPdf: (PeriodReport, Boolean, android.net.Uri?) -> Unit,
    onExportExcel: (PeriodReport, Boolean, android.net.Uri?) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalHoneyAccent.current
    var rangeMode by remember { mutableStateOf("MONTHLY") }
    var customStart by remember { mutableLongStateOf(DateUtils.startOfMonth()) }
    var customEnd by remember { mutableLongStateOf(DateUtils.endOfDay()) }

    val (label, startMillis, endMillis) = remember(rangeMode, customStart, customEnd) {
        val now = System.currentTimeMillis()
        when (rangeMode) {
            "DAILY" -> Triple("Daily Report", DateUtils.startOfDay(now), DateUtils.endOfDay(now))
            "WEEKLY" -> Triple("Weekly Report", DateUtils.startOfWeek(now), DateUtils.endOfDay(now))
            "MONTHLY" -> Triple("Monthly Report", DateUtils.startOfMonth(now), DateUtils.endOfMonth(now))
            "YEARLY" -> Triple("Yearly Report", DateUtils.startOfYear(now), DateUtils.endOfYear(now))
            else -> Triple("Custom Range", DateUtils.startOfDay(customStart), DateUtils.endOfDay(customEnd))
        }
    }

    val report = remember(state.transactions, state.accounts, state.categories, state.budgets, state.loans, label, startMillis, endMillis) {
        onBuildReport(label, startMillis, endMillis)
    }

    val pdfSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) onExportPdf(report, false, uri)
    }
    val xlsxSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) onExportExcel(report, false, uri)
    }

    val cur = state.settings.currencyCode

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Text("Reports & Analytics", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                IconButton(onClick = { onExportPdf(report, true, null) }, modifier = Modifier.testTag("report_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share PDF report", tint = accent.primaryAccent)
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly", "CUSTOM" to "Custom").forEach { (k, lbl) ->
                    FilterChip(selected = rangeMode == k, onClick = { rangeMode = k }, label = { Text(lbl) })
                }
            }
            if (rangeMode == "CUSTOM") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = customStart }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d); customStart = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(DateUtils.formatShortDate(customStart))
                    }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = customEnd }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d); customEnd = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(DateUtils.formatShortDate(customEnd))
                    }
                }
            }
        }

        // Export action strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { pdfSaver.launch("HoneyManager_${label.replace(" ", "_")}.pdf") },
                    modifier = Modifier.weight(1f).testTag("export_pdf_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save PDF")
                }
                OutlinedButton(
                    onClick = { xlsxSaver.launch("HoneyManager_${label.replace(" ", "_")}.xlsx") },
                    modifier = Modifier.weight(1f).testTag("export_excel_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Excel")
                }
            }
        }

        // Profit / Loss & Cashflow Overview
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("$label (${DateUtils.formatShortDate(startMillis)} – ${DateUtils.formatShortDate(endMillis)})", style = MaterialTheme.typography.titleSmall, color = accent.primaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Income", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                        DualAmountText(report.totalIncomePaisa, cur, false, IncomeEmerald, TextSecondary, 16, 10)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Total Expense", style = MaterialTheme.typography.bodySmall, color = ExpenseCoral)
                        DualAmountText(report.totalExpensePaisa, cur, false, ExpenseCoral, TextSecondary, 16, 10)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                IncomeExpenseBarChart(report.totalIncomePaisa, report.totalExpensePaisa)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Profit / Loss", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    DualAmountText(
                        amountPaisa = report.netProfitLossPaisa,
                        currencyCode = cur,
                        numericColor = if (report.netProfitLossPaisa >= 0) IncomeEmerald else ExpenseCoral,
                        wordsColor = TextSecondary,
                        numericFontSize = 18,
                        wordsFontSize = 10,
                        showPlusSign = true
                    )
                }
                if (report.transferVolumePaisa > 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Internal Transfers Excluded: ${AmountFormatter.formatNumeric(report.transferVolumePaisa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TransferCyan
                    )
                }
            }
        }

        // Loan & Outstanding Debt Report
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Loans & Outstanding Debt")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Receivable (Given)", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                        DualAmountText(state.totalReceivablePaisa, cur, false, TextPrimary, TextSecondary, 15, 9)
                        Text("New in period: ${AmountFormatter.formatNumeric(report.loanGivenPaisa)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Payable (Taken)", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                        DualAmountText(state.totalPayablePaisa, cur, false, TextPrimary, TextSecondary, 15, 9)
                        Text("New in period: ${AmountFormatter.formatNumeric(report.loanTakenPaisa)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                if (report.interestReceivedPaisa > 0L || report.interestPaidPaisa > 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Interest Received: ${AmountFormatter.formatNumeric(report.interestReceivedPaisa)} • Interest Paid: ${AmountFormatter.formatNumeric(report.interestPaidPaisa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                }
            }
        }

        // Category-wise Spending Donut Chart & Breakdown
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Category-wise Spending")
                if (report.categoryExpenses.isEmpty()) {
                    Text("No expense records in this period.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                } else {
                    CategoryDonutChart(
                        slices = report.categoryExpenses.map { Color(it.category.colorHex) to it.spentPaisa }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    report.categoryExpenses.forEach { cs ->
                        val col = Color(cs.category.colorHex)
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${cs.category.name} (${(cs.percentageOfTotal * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(AmountFormatter.formatNumeric(cs.spentPaisa), style = MaterialTheme.typography.titleSmall, color = col)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { cs.percentageOfTotal.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = col,
                                trackColor = Color.White.copy(alpha = 0.08f)
                            )
                        }
                    }
                }
            }
        }

        // Account-wise Financial Report
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Account-wise Report")
                report.accountSummaries.forEach { row ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.account.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            DualAmountText(row.closingBalancePaisa, cur, false, accent.primaryAccent, TextSecondary, 14, 9)
                        }
                        Text(
                            "Open: ${AmountFormatter.formatNumeric(row.openingBalancePaisa)}  •  In: ${AmountFormatter.formatNumeric(row.inflowPaisa)}  •  Out: ${AmountFormatter.formatNumeric(row.outflowPaisa)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseBarChart(income: Long, expense: Long) {
    val maxVal = maxOf(income, expense, 1L).toFloat()
    Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
        val barH = 24.dp.toPx()
        val incW = (size.width * (income / maxVal)).coerceAtLeast(8f)
        val expW = (size.width * (expense / maxVal)).coerceAtLeast(8f)
        drawRoundRect(
            color = Color(0x22FFFFFF),
            topLeft = Offset(0f, 10f),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = IncomeEmerald,
            topLeft = Offset(0f, 10f),
            size = Size(incW, barH),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = Color(0x22FFFFFF),
            topLeft = Offset(0f, 10f + barH + 18f),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = ExpenseCoral,
            topLeft = Offset(0f, 10f + barH + 18f),
            size = Size(expW, barH),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }
}

@Composable
private fun CategoryDonutChart(slices: List<Pair<Color, Long>>) {
    val total = slices.sumOf { it.second }.coerceAtLeast(1L).toFloat()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Canvas(modifier = Modifier.size(148.dp)) {
            val stroke = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Butt)
            var startAngle = -90f
            slices.forEach { (color, value) ->
                val sweep = (value / total) * 360f
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                    useCenter = false,
                    style = stroke
                )
                startAngle += sweep
            }
        }
    }
}
