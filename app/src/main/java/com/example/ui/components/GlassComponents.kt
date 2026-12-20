package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.MonoFont
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TitaniumGlass
import com.example.ui.theme.TitaniumGlassStrong
import com.example.util.AmountFormatter

/**
 * Ambient Black Titanium canvas with lightweight radial Ice Blue & Violet reflections.
 * Zero heavy blur shaders — silky 60fps on 4GB RAM devices like Redmi A3.
 */
@Composable
fun QuantumBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = LocalHoneyAccent.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.primaryAccent.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.width * 0.85f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.secondaryAccent.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.42f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.primaryAccent.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.95f),
                        radius = size.width * 0.65f
                    )
                )
            }
    ) {
        content()
    }
}

/**
 * Signature translucent Liquid Glass card with glowing Ice Blue/Violet hairline border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderAccent: Color? = null,
    backgroundColor: Color = TitaniumGlass,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = LocalHoneyAccent.current
    val strokeBrush = if (borderAccent != null) {
        Brush.linearGradient(listOf(borderAccent.copy(alpha = 0.65f), borderAccent.copy(alpha = 0.18f)))
    } else {
        Brush.linearGradient(
            listOf(
                accent.primaryAccent.copy(alpha = 0.40f),
                GlassDivider,
                accent.secondaryAccent.copy(alpha = 0.28f)
            )
        )
    }

    val clickableMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickableMod)
            .background(
                brush = Brush.linearGradient(
                    listOf(backgroundColor, TitaniumGlassStrong.copy(alpha = 0.78f))
                ),
                shape = shape
            )
            .border(width = 1.dp, brush = strokeBrush, shape = shape)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

/**
 * Signature Hero Liquid Glass card backed by our generated brushed titanium aurora texture.
 */
@Composable
fun LiquidHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable () -> Unit
) {
    val accent = LocalHoneyAccent.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.primaryAccent.copy(alpha = 0.75f),
                        Color.White.copy(alpha = 0.18f),
                        accent.secondaryAccent.copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_liquid_card_bg_1797746878867),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
            alpha = 0.85f
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x6605070D),
                            Color(0x9905070D)
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Dual-format PKR display: ALWAYS shows Pakistani grouped numeric AND Roman Urdu words.
 */
@Composable
fun DualAmountText(
    amountPaisa: Long,
    currencyCode: String = "PKR",
    hidden: Boolean = false,
    numericColor: Color = TextPrimary,
    wordsColor: Color = TextSecondary,
    numericFontSize: Int = 16,
    wordsFontSize: Int = 11,
    showPlusSign: Boolean = false,
    maxWordsLines: Int = 2,
    modifier: Modifier = Modifier
) {
    val sym = AmountFormatter.currencySymbol(currencyCode)
    val numericStr = if (hidden) "$sym ••••••" else AmountFormatter.formatNumeric(amountPaisa, sym, showPlusSign)
    val wordsStr = if (hidden) "Chhupaya hua balance" else AmountFormatter.formatRomanUrdu(amountPaisa)

    Column(modifier = modifier) {
        Text(
            text = numericStr,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = numericFontSize.sp,
                fontFeatureSettings = "tnum"
            ),
            color = numericColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = wordsStr,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = wordsFontSize.sp,
                lineHeight = (wordsFontSize + 4).sp
            ),
            color = wordsColor,
            maxLines = maxWordsLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassIconBadge(
    icon: ImageVector,
    tint: Color,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalHoneyAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accent.primaryAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun EmptyGlassState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalHoneyAccent.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassIconBadge(icon = icon, tint = accent.primaryAccent, size = 56.dp, iconSize = 26.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.primaryAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.primaryBorder),
                    onClick = onAction
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primaryAccent,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

data class DockDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Premium floating pill-shaped Liquid Glass bottom navigation dock.
 * Properly applies navigationBars WindowInsets padding.
 */
@Composable
fun FloatingGlassDock(
    currentRoute: String,
    homeLabel: String,
    transactionsLabel: String,
    loansLabel: String,
    accountsLabel: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHoneyAccent.current
    val items = listOf(
        DockDestination("home", homeLabel, Icons.Rounded.Home, "nav_home"),
        DockDestination("transactions", transactionsLabel, Icons.Rounded.ReceiptLong, "nav_transactions"),
        DockDestination("loans", loansLabel, Icons.Rounded.Handshake, "nav_loans"),
        DockDestination("accounts", accountsLabel, Icons.Rounded.AccountBalanceWallet, "nav_accounts")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xE60E1422), Color(0xF0080C16))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            accent.primaryAccent.copy(alpha = 0.55f),
                            GlassDivider,
                            accent.secondaryAccent.copy(alpha = 0.45f)
                        )
                    ),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val bgColor by animateColorAsState(
                    if (selected) accent.primaryAccent.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = spring(),
                    label = "dockBg"
                )
                val tint by animateColorAsState(
                    if (selected) accent.primaryAccent else TextMuted,
                    animationSpec = spring(),
                    label = "dockTint"
                )
                val borderColor = if (selected) accent.primaryBorder else Color.Transparent

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(item.testTag)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                        .clickable { onNavigate(item.route) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
