@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.features.phone.presentation.dialer

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastMap
import androidx.paging.compose.LazyPagingItems
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.app.navigation.Screen
import com.sosauce.cinnamon.core.datastore.rememberConfirmBeforeCall
import com.sosauce.cinnamon.core.ui.components.dialogs.ConfirmCallDialog
import com.sosauce.cinnamon.core.ui.components.dialogs.PendingCall
import com.sosauce.cinnamon.core.ui.components.DefaultContactIcon
import com.sosauce.cinnamon.core.ui.components.items.CuteListItem
import com.sosauce.cinnamon.core.ui.glass.GlassIcon
import com.sosauce.cinnamon.core.ui.glass.GlassPressableCard
import com.sosauce.cinnamon.core.ui.glass.GlassScaffold
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidIconButton
import com.sosauce.cinnamon.core.ui.glass.liquid.blockStrayTouches
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import com.sosauce.cinnamon.core.ui.glass.liquid.liquidGlass
import com.sosauce.cinnamon.core.ui.glass.liquid.liquidSurfaceTint
import com.sosauce.cinnamon.core.ui.style.isMaterial
import com.sosauce.cinnamon.core.ui.style.styleColors
import com.sosauce.cinnamon.core.utils.backspace
import com.sosauce.cinnamon.core.utils.SharedTransitionKeys
import com.sosauce.cinnamon.features.contacts.domain.CuteContact
import com.sosauce.cinnamon.features.contacts.presentation.ContactListItem
import com.sosauce.cinnamon.features.contacts.presentation.ContactsListItem
import com.sosauce.cinnamon.features.contacts.presentation.components.FavoriteContact
import com.sosauce.cinnamon.features.contacts.presentation.components.dialogs.NumberPickerDialog
import com.sosauce.cinnamon.features.contacts.presentation.contactsList
import com.sosauce.cinnamon.core.ui.miuix.LoadingBox
import com.sosauce.cinnamon.core.ui.miuix.NoXFound
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val dialpadLayout = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("*", "0", "#")
)

private val t9Map = mapOf(
    "2" to "ABC",
    "3" to "DEF",
    "4" to "GHI",
    "5" to "JKL",
    "6" to "MNO",
    "7" to "PQRS",
    "8" to "TUV",
    "9" to "WXYZ",
    "0" to "+"
)

@Composable
fun SharedTransitionScope.DialerScreen(
    state: DialerState,
    contacts: LazyPagingItems<ContactsListItem>,
    textFieldState: TextFieldState,
    onNavigate: (Screen) -> Unit,
    onNavigateUp: () -> Unit,
    onHandleDialerAction: (DialerAction) -> Unit
) {
    var numberPickerContact by remember { mutableStateOf<CuteContact?>(null) }
    var confirmBeforeCall by rememberConfirmBeforeCall()
    var pendingCall by remember { mutableStateOf<PendingCall?>(null) }

    // every call started from here goes through the confirmation, unless it was turned off
    val placeCall: (String, String?) -> Unit = { number, name ->
        if (number.isNotBlank()) {
            if (confirmBeforeCall) {
                pendingCall = PendingCall(number, name)
            } else {
                onHandleDialerAction(DialerAction.CallNumber(number))
            }
        }
    }

    pendingCall?.let { call ->
        ConfirmCallDialog(
            call = call,
            onDismissRequest = { pendingCall = null },
            onConfirm = {
                pendingCall = null
                onHandleDialerAction(DialerAction.CallNumber(call.number))
            }
        )
    }

    numberPickerContact?.let { contact ->
        NumberPickerDialog(
            onDismissRequest = { numberPickerContact = null },
            onPickNumber = { number ->
                numberPickerContact = null
                placeCall(number, contact.displayName)
            },
            phoneNumbers = contact.phoneNumbers.fastMap { it.number }
        )
    }

    GlassScaffold(
        sharedTransitionScope = this,
        bottomBar = {
            GlassDialpad(
                textFieldState = textFieldState,
                onNavigateUp = onNavigateUp,
                onCall = { number -> placeCall(number, null) }
            )
        }
    ) { paddingValues ->
        LoadingBox(
            isLoading = state.isLoading
        ) {
            LazyColumn(
                contentPadding = paddingValues,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp)
            ) {
                val onContactClick: (CuteContact) -> Unit = { contact ->
                    if (contact.phoneNumbers.size > 1) {
                        numberPickerContact = contact
                    } else {
                        contact.phoneNumbers.firstOrNull()?.let {
                            placeCall(it.number, contact.displayName)
                        }
                    }
                }

                contactsList(
                    favorites = state.favorites,
                    contacts = contacts,
                    emptyState = {
                        if (textFieldState.text.isEmpty()) {
                            NoXFound(
                                headlineText = R.string.no_contacts_found,
                                bodyText = R.string.no_contacts_found_desc,
                                icon = R.drawable.contacts
                            )
                        } else {
                            val number = textFieldState.text.toString()
                            CuteListItem(
                                backgroundColor = styleColors().surfaceContainer,
                                onClick = {
                                    onNavigate(
                                        Screen.ContactEditor(
                                            rawContactId = null,
                                            prefilledNumber = number
                                        )
                                    )
                                },
                                leadingContent = {
                                    // the same avatar the rest of the lists use, so the row reads as
                                    // a contact row and follows the active style
                                    DefaultContactIcon(
                                        firstLetter = null,
                                        color = styleColors().primaryContainer,
                                        icon = R.drawable.add
                                    )
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.add_contact),
                                    style = MaterialTheme.typography.bodyLargeEmphasized
                                )
                                Text(
                                    text = number,
                                    style = MaterialTheme.typography.bodyMediumEmphasized.copy(
                                        color = styleColors().onSurfaceVariant
                                    )
                                )
                            }
                        }
                    },
                    favoriteContactItem = { contact ->
                        FavoriteContact(
                            contact = contact,
                            isSelected = false,
                            onClick = { onContactClick(contact) },
                            onLongClick = {},
                            showNumber = true
                        )
                    }
                ) { contact ->
                    ContactListItem(
                        contact = contact,
                        isSelected = false,
                        onClick = { onContactClick(contact) },
                        showNumber = true,
                        // the dialer is a separate tab: do not morph names with the contacts tab
                        sharedNameKey = "DIALER_" + SharedTransitionKeys.CONTACT_NAME
                    )
                }
            }
        }
    }
}

/**
 * Floating glass dialpad panel:
 *
 * ```
 *  ╭──────────────────────────────────────╮
 *  │ (←)      +33 6 12 34 56 78       (⌫) │
 *  │  [ 1 ]      [ 2 ABC ]   [ 3 DEF ]    │
 *  │  ...                                 │
 *  │               (  📞  )               │
 *  ╰──────────────────────────────────────╯
 * ```
 * Panel = liquid glass (Kyant) over the contact list, keys = glass cards that sink when
 * pressed, call = liquid button.
 */
@Composable
private fun GlassDialpad(
    textFieldState: TextFieldState,
    onNavigateUp: () -> Unit,
    onCall: (String) -> Unit
) {
    val backdrop = LocalLiquidBackdrop.current
    val panelShape = RoundedCornerShape(32.dp)
    val panelTint = liquidSurfaceTint()
    val hasNumber = textFieldState.text.isNotEmpty()
    val material = isMaterial()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .liquidGlass(
                backdrop = backdrop,
                shape = { panelShape },
                fallbackColor = MiuixTheme.colorScheme.surfaceContainer,
                tint = panelTint,
                blurRadius = 16.dp,
                refractionHeight = 20.dp,
                refractionAmount = 28.dp
            )
            // the panel refracts the contact list and sits right on top of it: nothing here used to
            // consume input, so a tap on a gap or on the number field's background went through to
            // the row behind and opened it. clip keeps a pressed button inside the panel, too.
            .clip(panelShape)
            .blockStrayTouches()
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LiquidIconButton(onClick = onNavigateUp) {
                GlassIcon(icon = R.drawable.back, contentDescription = null)
            }

            // Animated number: digits fade / rise in one by one, blinking caret after the last one
            AnimatedDialNumber(
                number = textFieldState.text.toString(),
                placeholder = stringResource(R.string.enter_number),
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                textColor = if (material) MaterialTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurface,
                cursorColor = if (material) MaterialTheme.colorScheme.primary else MiuixTheme.colorScheme.primary,
                placeholderColor = if (material) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MiuixTheme.colorScheme.onSurfaceContainerVariant
                },
                onPaste = { pasted ->
                    textFieldState.edit {
                        replace(0, length, pasted)
                    }
                },
                modifier = Modifier.weight(1f)
            )

            LiquidIconButton(
                onClick = { if (hasNumber) textFieldState.backspace() },
                enabled = hasNumber
            ) {
                GlassIcon(
                    icon = R.drawable.backspace,
                    contentDescription = stringResource(R.string.backspace)
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dialpadLayout.fastForEach { rowKeys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowKeys.fastForEach { number ->
                            val letters = t9Map[number] ?: ""
                            GlassDialKey(
                                number = number,
                                letters = letters,
                                onClick = {
                                    textFieldState.edit {
                                        insert(textFieldState.text.length, number)
                                    }
                                },
                                onLongClick = if (letters == "+") {
                                    { textFieldState.edit { insert(length, "+") } }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        LiquidIconButton(
            onClick = { onCall(textFieldState.text.toString()) },
            size = 64.dp,
            tint = MiuixTheme.colorScheme.primary,
            enabled = textFieldState.text.isNotBlank(),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            GlassIcon(
                icon = R.drawable.call,
                contentDescription = stringResource(R.string.call),
                tint = MiuixTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun GlassDialKey(
    number: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (isMaterial()) {
        MaterialDialKey(
            number = number,
            letters = letters,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )
        return
    }
    GlassPressableCard(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.height(60.dp),
        cornerRadius = 22.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
    }
}

/** Material 3 Expressive key: tonal container whose corners morph while pressed. */
@Composable
private fun MaterialDialKey(
    number: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 30.dp,
        label = "dialKeyCorner"
    )
    val shape = RoundedCornerShape(corner)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(60.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = number,
            style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                fontWeight = FontWeight.ExtraBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (letters.isNotEmpty()) {
            Text(
                text = letters,
                style = MaterialTheme.typography.labelSmallEmphasized.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
