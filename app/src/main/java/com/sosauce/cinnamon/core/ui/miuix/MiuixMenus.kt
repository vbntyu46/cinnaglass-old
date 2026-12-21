package com.sosauce.cinnamon.core.ui.miuix

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.ui.style.isMaterial
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowListPopup

/**
 * HyperOS popup menu (Miuix [WindowListPopup] + [ListPopupColumn]).
 * Must be placed next to its anchor (typically in the same Box as the button opening it).
 */
@Composable
fun MiuixDropdownPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    alignEnd: Boolean = true,
    content: @Composable () -> Unit
) {
    if (isMaterial()) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest
        ) {
            content()
        }
        return
    }
    WindowListPopup(
        show = expanded,
        alignment = if (alignEnd) PopupPositionProvider.Align.End else PopupPositionProvider.Align.Start,
        onDismissRequest = onDismissRequest
    ) {
        ListPopupColumn {
            content()
        }
    }
}

/**
 * A row of a [MiuixDropdownPopup].
 *
 * [isFirst] / [isLast] let the press highlight run to the popup edges with the popup's own
 * rounding, the way MIUI highlights a menu row: the top row is filled right up to the top
 * corners instead of leaving an inset rectangle floating inside the panel.
 */
@Composable
fun MiuixMenuItem(
    text: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    @DrawableRes icon: Int? = null,
    summary: String? = null,
    enabled: Boolean = true,
    tint: Color? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    if (isMaterial()) {
        val color = when {
            selected -> MaterialTheme.colorScheme.primary
            tint != null -> tint
            else -> MaterialTheme.colorScheme.onSurface
        }
        val leading: (@Composable () -> Unit)? = if (icon != null) {
            { Icon(painter = painterResource(icon), contentDescription = null, tint = color) }
        } else null
        val trailing: (@Composable () -> Unit)? = when {
            selected -> {
                { Icon(painter = painterResource(R.drawable.check), contentDescription = null, tint = color) }
            }

            summary != null -> {
                { Text(text = summary, style = MaterialTheme.typography.labelMedium) }
            }

            else -> null
        }
        DropdownMenuItem(
            text = { Text(text = text, color = color) },
            onClick = onClick,
            enabled = enabled,
            leadingIcon = leading,
            trailingIcon = trailing
        )
        return
    }

    val colors = MiuixTheme.colorScheme
    val contentColor = tint ?: colors.onSurfaceContainer
    val rowColor = when {
        !enabled -> contentColor.copy(alpha = 0.4f)
        selected -> colors.primary
        else -> contentColor
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // fade the highlight in and out instead of switching it on a frame: a quick tap releases
    // before it is ever drawn, so an instant overlay would not be visible at all
    val highlight by animateColorAsState(
        targetValue = if (isPressed && enabled) colors.onSurface.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
        label = "miuixMenuItemHighlight"
    )
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 20.dp else 0.dp,
        topEnd = if (isFirst) 20.dp else 0.dp,
        bottomStart = if (isLast) 20.dp else 0.dp,
        bottomEnd = if (isLast) 20.dp else 0.dp
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            // gray overlay, no sink: MIUI list rows only light up under the finger
            .background(highlight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = rowColor,
                modifier = Modifier
                    .padding(end = 14.dp)
                    .size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                color = rowColor,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (summary != null) {
                Text(
                    text = summary,
                    color = colors.onSurfaceContainerVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(18.dp)
            )
        }
    }
}
