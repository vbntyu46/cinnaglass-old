package com.sosauce.cinnamon.app.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

fun NavBackStack<NavKey>.navigate(element: NavKey) {
    remove(element)
    add(element)
}

/** The screens of the bottom tabs. */
fun Any?.isMainTab(): Boolean = when (this) {
    is Screen.Conversations, is Screen.Contacts, is Screen.Calls, is Screen.Dialer -> true
    else -> false
}

fun NavBackStack<NavKey>.navigateBack() {
    if (size == 1) {
        add(Screen.Conversations)
    } else {
        removeLastOrNull()
    }
}