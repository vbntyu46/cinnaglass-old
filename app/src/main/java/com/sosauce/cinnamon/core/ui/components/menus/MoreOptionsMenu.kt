package com.sosauce.cinnamon.core.ui.components.menus

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sosauce.cinnamon.core.ui.miuix.MiuixDropdownPopup
import com.sosauce.cinnamon.core.ui.miuix.MiuixMenuItem
import com.sosauce.cinnamon.features.messaging.presentation.conversation.components.bottombar.MoreOptions

/**
 * HyperOS popup menu listing [options], it is dismissed once an option is clicked
 */
@Composable
fun MoreOptionsMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<MoreOptions>
) {
    MiuixDropdownPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) {
        options.forEachIndexed { index, option ->
            MiuixMenuItem(
                text = stringResource(option.text),
                icon = option.icon,
                tint = option.tint,
                isFirst = index == 0,
                isLast = index == options.lastIndex,
                onClick = {
                    option.onClick()
                    onDismissRequest()
                }
            )
        }
    }
}
