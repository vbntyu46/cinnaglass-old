package com.sosauce.cinnamon.features.phone.presentation.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.ui.glass.CinnamonGlassDialog
import com.sosauce.cinnamon.core.ui.style.DialogButtonKind
import com.sosauce.cinnamon.core.ui.style.StyledDialogButton

/**
 * Confirmation before removing [count] entries from the call log (menu of a row or selection
 * bar). Same look as the conversation deletion dialog.
 */
@Composable
fun DeleteCallLogsDialog(
    count: Int,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit
) {
    val title = if (count == 1) {
        stringResource(R.string.delete_call_log)
    } else {
        pluralStringResource(R.plurals.delete_call_logs, count, count)
    }
    val summary = if (count == 1) {
        stringResource(R.string.delete_call_log_u_sure)
    } else {
        pluralStringResource(R.plurals.delete_call_logs_u_sure, count, count)
    }

    CinnamonGlassDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        summary = summary
    ) { dismissThen ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StyledDialogButton(
                text = stringResource(R.string.cancel),
                onClick = { dismissThen(onDismissRequest) },
                modifier = Modifier.weight(1f)
            )
            StyledDialogButton(
                text = stringResource(R.string.delete),
                onClick = { dismissThen(onDelete) },
                modifier = Modifier.weight(1f),
                kind = DialogButtonKind.Destructive
            )
        }
    }
}
