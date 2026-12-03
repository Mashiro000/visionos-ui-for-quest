package dev.questui

import androidx.compose.runtime.remember

import androidx.compose.runtime.getValue

import androidx.compose.foundation.clickable

import androidx.compose.ui.unit.sp

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.material3.ripple

import androidx.compose.foundation.interaction.collectIsFocusedAsState

import androidx.compose.foundation.interaction.collectIsHoveredAsState

import androidx.compose.foundation.interaction.MutableInteractionSource

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Ink = Color(0xFF38332E)
private val Accent = Color(0xFFC5DEF4)

@Composable
fun QuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Ink,
            secondaryContainer = Color(0xFF5A5148),
            onSecondaryContainer = Color(0xFFF5EFE8),
            surface = Ink,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFFD4D4D4),
            outlineVariant = Color(0xFF756A60),
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/** Use with a translucent Activity theme and Quest compositor metadata on the Activity. */
fun ComponentActivity.configureQuestGlass(blurRadiusPx: Int = 80) {
    require(blurRadiusPx >= 0)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) setTranslucent(true)
    window.configureGlass(blurRadiusPx)
}

private fun Window.configureGlass(blurRadiusPx: Int) {
    setFormat(android.graphics.PixelFormat.TRANSLUCENT)
    setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
    clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // PhoneWindow needs its decor before applying the background blur.
        decorView
        setBackgroundBlurRadius(blurRadiusPx)
    }
}

@Composable
fun QuestPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Box(
            Modifier.background(
                Brush.linearGradient(listOf(
                    Color(0xC961574D), Color(0xBA39332D), Color(0xC74E443A),
                ))
            )
        ) { content() }
    }
}

@Composable
fun QuestToolbar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    QuestToolbarWithColor(MaterialTheme.colorScheme.secondaryContainer, modifier, content)
}

@Composable
fun QuestToolbarWithColor(
    containerColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun QuestTableRow(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    if (onClick == null) {
        ListItem(headlineContent = { Text(label) }, modifier = modifier, trailingContent = trailing, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
    } else {
        Surface(onClick = onClick, modifier = modifier, color = Color.Transparent) {
            ListItem(headlineContent = { Text(label) }, trailingContent = trailing, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
        }
    }
}

/** A tinted column for navigation inside a glass window. */
@Composable
fun QuestSidebar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.background(Color(0x45221C17)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
fun QuestSidebarItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White.copy(alpha = 0.15f) else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Groups rows on a recessed surface while allowing the glass tint to show through. */
@Composable
fun QuestInsetTable(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x57201812)),
        content = content,
    )
}

/** Centers the title independently of the navigation and action slots. */
@Composable
fun QuestNavigationBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = navigation)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.weight(2f),
        )
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

enum class QuestPromptRole { PRIMARY, SECONDARY, DESTRUCTIVE }

@Composable
fun QuestPromptAction(
    label: String,
    role: QuestPromptRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val color = when (role) {
        QuestPromptRole.PRIMARY -> MaterialTheme.colorScheme.primary
        QuestPromptRole.SECONDARY -> MaterialTheme.colorScheme.onSurfaceVariant
        QuestPromptRole.DESTRUCTIVE -> MaterialTheme.colorScheme.error
    }
    QuestPromptAction(label, color, emphasized = role == QuestPromptRole.PRIMARY,
        defaultAction = role == QuestPromptRole.PRIMARY, modifier = modifier,
        onClick = onClick, enabled = enabled)
}

@Composable
fun QuestPrompt(
    title: String,
    message: String,
    containerColor: Color,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
    border: BorderStroke? = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    spacing: androidx.compose.ui.unit.Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
    ) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            badge?.invoke()
            Text(title, style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

@Composable
fun QuestPromptAction(
    label: String,
    color: Color,
    emphasized: Boolean,
    defaultAction: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val highlighted = hovered || focused
    val fill = when {
        !highlighted -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        defaultAction -> Brush.radialGradient(listOf(
            Color.White.copy(alpha = .20f),
            Color.White.copy(alpha = .09f),
        ))
        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = .08f), Color.White.copy(alpha = .08f)))
    }
    Box(
        modifier.fillMaxWidth().height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .clickable(enabled = enabled, interactionSource = interactions, indication = ripple(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, fontSize = 17.sp, lineHeight = 22.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal)
    }
}
