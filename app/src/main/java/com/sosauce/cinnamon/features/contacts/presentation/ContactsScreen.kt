@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.features.contacts.presentation

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.app.navigation.Screen
import com.sosauce.cinnamon.core.datastore.rememberSortContactsAscending
import com.sosauce.cinnamon.core.ui.components.ContactsSelectedBar
import com.sosauce.cinnamon.core.ui.components.searchbars.GlassFab
import com.sosauce.cinnamon.core.ui.components.searchbars.MainSearchbar
import com.sosauce.cinnamon.core.ui.glass.GlassMenuItem
import com.sosauce.cinnamon.core.ui.glass.GlassScaffold
import com.sosauce.cinnamon.core.ui.glass.GlassSortingMenu
import com.sosauce.cinnamon.core.ui.glass.MainGlassTopBar
import com.sosauce.cinnamon.core.utils.LazyListKeys
import com.sosauce.cinnamon.core.utils.PermissionUtils
import com.sosauce.cinnamon.core.utils.selfAlignHorizontally
import com.sosauce.cinnamon.features.contacts.domain.CuteContact
import com.sosauce.cinnamon.features.contacts.presentation.components.FavoriteContact
import com.sosauce.cinnamon.setup.SetupDefaultDialerScreen
import com.sosauce.cinnamon.core.ui.miuix.LoadingBox
import com.sosauce.cinnamon.core.ui.miuix.NoXFound
import com.sosauce.sweetselect.rememberSweetSelectState
import com.sosauce.cinnamon.core.ui.style.rememberMainTopBarScrollBehavior
import com.sosauce.cinnamon.core.ui.style.styleColors

@Composable
fun SharedTransitionScope.ContactsScreen(
    state: ContactsState,
    contacts: LazyPagingItems<ContactsListItem>,
    textFieldState: TextFieldState,
    onNavigate: (Screen) -> Unit,
    onHandleContactsAction: (ContactsAction) -> Unit
) {
    var sortContactsAscending by rememberSortContactsAscending()
    val sweetSelectState = rememberSweetSelectState<CuteContact>()
    val listState = rememberLazyListState()
    val scrollBehavior = rememberMainTopBarScrollBehavior()
    val isDefaultSmsApp by PermissionUtils.observeHasDefaultApp(PermissionUtils.SMS)
    val isDefaultDialer by PermissionUtils.observeHasDefaultApp(PermissionUtils.DIALER)

    // being either one is enough to access contacts
    val isDefaultApp = isDefaultSmsApp || isDefaultDialer

    LaunchedEffect(isDefaultApp) {
        onHandleContactsAction(ContactsAction.DefaultAppChanged(isDefaultApp))
    }

    // account filters, shown under the sort direction in the glass menu
    val accountOptions = state.accountsToCount.toList().map { (account, count) ->
        GlassMenuItem(
            text = account,
            summary = count.toString(),
            icon = R.drawable.contact,
            selected = state.accountFilter == account,
            onClick = {
                onHandleContactsAction(ContactsAction.ChangeAccountFiltering(account))
            }
        )
    }

    GlassScaffold(
        sharedTransitionScope = this,
        topBar = {
            MainGlassTopBar(
                title = stringResource(R.string.contacts),
                isContentScrolled = listState.canScrollBackward,
                scrollBehavior = scrollBehavior,
                onNavigate = onNavigate,
                actions = {
                    GlassSortingMenu(
                        isSortedAscending = sortContactsAscending,
                        onChangeSorting = { sortContactsAscending = it },
                        options = accountOptions
                    )
                }
            )
        },
        bottomBar = {
            MainSearchbar(
                textFieldState = textFieldState,
                isInSelectionMode = sweetSelectState.isInSelectionMode,
                fab = GlassFab(
                    icon = R.drawable.add,
                    visible = isDefaultApp,
                    onClick = { onNavigate(Screen.ContactEditor(null)) }
                ),
                selectedBar = {
                    ContactsSelectedBar(
                        modifier = Modifier.selfAlignHorizontally(),
                        items = state.favorites + contacts.loadedContacts(),
                        multiSelectState = sweetSelectState,
                        onDeleteContacts = {
                            val ids = sweetSelectState.selectedItems.map { it.id }
                            onHandleContactsAction(ContactsAction.DeleteContacts(ids))
                            sweetSelectState.clearSelected()
                        },
                        onToggleFavorite = {
                            val selected = sweetSelectState.selectedItems.toList()
                            onHandleContactsAction(ContactsAction.ToggleFavorite(selected))
                            sweetSelectState.clearSelected()
                        }
                    )
                },
                onNavigate = onNavigate
            )
        }
    ) { paddingValues ->
        if (!isDefaultApp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                SetupDefaultDialerScreen(
                    onNext = {},
                    description = R.string.contacts_desc
                )
            }
        } else {
            LoadingBox(
                isLoading = state.isLoading
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = paddingValues,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                ) {
                    // selects the contact while in selection mode, opens it otherwise
                    val onContactClick: (CuteContact) -> Unit = { contact ->
                        if (sweetSelectState.isInSelectionMode) {
                            sweetSelectState.toggle(contact)
                        } else {
                            onNavigate(Screen.ContactDetails(contact.id))
                        }
                    }

                    contactsList(
                        favorites = state.favorites,
                        contacts = contacts,
                        emptyState = {
                            NoXFound(
                                headlineText = R.string.no_contacts_found,
                                bodyText = R.string.no_contacts_found_desc,
                                icon = R.drawable.contacts
                            )
                        },
                        favoriteContactItem = { contact ->
                            val isSelected by sweetSelectState.isSelectedAsState(contact)
                            FavoriteContact(
                                modifier = Modifier.animateItem(
            fadeInSpec = tween(160),
            placementSpec = spring<IntOffset>(stiffness = Spring.StiffnessMediumLow),
            fadeOutSpec = tween(160)
        ),
                                contact = contact,
                                isSelected = isSelected,
                                onClick = { onContactClick(contact) },
                                onLongClick = { sweetSelectState.toggle(contact) },
                                showNumber = false
                            )
                        }
                    ) { contact ->
                        val isSelected by sweetSelectState.isSelectedAsState(contact)
                        ContactListItem(
                            modifier = Modifier.animateItem(
            fadeInSpec = tween(160),
            placementSpec = spring<IntOffset>(stiffness = Spring.StiffnessMediumLow),
            fadeOutSpec = tween(160)
        ),
                            contact = contact,
                            isSelected = isSelected,
                            onClick = { onContactClick(contact) },
                            onLongClick = { sweetSelectState.toggle(contact) },
                            showNumber = false
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.contactsList(
    favorites: List<CuteContact>,
    contacts: LazyPagingItems<ContactsListItem>,
    emptyState: @Composable LazyItemScope.() -> Unit,
    favoriteContactItem: @Composable LazyItemScope.(CuteContact) -> Unit,
    contactItem: @Composable LazyItemScope.(CuteContact) -> Unit,
) {
    if (favorites.isNotEmpty()) {
        item(LazyListKeys.FAVORITE_CONTACTS) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                items(
                    items = favorites,
                    key = { it.id }
                ) { contact ->
                    favoriteContactItem(contact)
                }
            }
        }
    }

    items(
        count = contacts.itemCount,
        key = contacts.itemKey { it.key },
        contentType = contacts.itemContentType { it::class }
    ) { index ->
        when (val item = contacts[index]) {
            is ContactsListItem.Header -> {
                Text(
                    text = item.letter.toString(),
                    style = MaterialTheme.typography.bodyLargeEmphasized.copy(
                        color = styleColors().primary
                    ),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            is ContactsListItem.Contact -> contactItem(item.contact)
            null -> Unit
        }
    }

    if (favorites.isEmpty() && contacts.itemCount == 0 && contacts.loadState.refresh is LoadState.NotLoading) {
        item(LazyListKeys.EMPTY_STATE) {
            Box {
                emptyState()
            }
        }
    }
}

/**
 * Contacts loaded so far in the paged list
 */
fun LazyPagingItems<ContactsListItem>.loadedContacts(): List<CuteContact> =
    itemSnapshotList.items.mapNotNull { (it as? ContactsListItem.Contact)?.contact }
