package com.sosauce.cinnamon.app.navigation

import android.content.Context
import android.content.Intent
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.sosauce.cinnamon.core.utils.CuteIntents
import com.sosauce.cinnamon.core.utils.getThreadIdOrCreate

/**
 * Opens the screen an intent asks for.
 *
 * Everything goes through [navigate] (remove, then add): a plain `add` pushed a second copy of a
 * screen that was already in the back stack. The launcher shortcuts ("quick actions" on the app
 * icon) hit that every time with the default tab: Messages on top of Messages, Dialer on top of
 * Dialer. Nav3 keys its saved state by entry, two equal entries crash the app at launch, which
 * the user got as a launch error / the crash screen.
 */
fun NavBackStack<NavKey>.handleIntent(
    context: Context,
    intent: Intent?
) {
    if (intent == null) return

    when (intent.action) {
        CuteIntents.NOTIFICATION_NAVIGATE_TO_THREAD -> {
            val threadId = intent.getLongExtra("threadId", 0L)
            navigate(Screen.ConversationDetails(threadId))
        }

        CuteIntents.SHORTCUT_MESSAGES -> openTab(Screen.Conversations)
        CuteIntents.SHORTCUT_CONTACTS -> openTab(Screen.Contacts)
        CuteIntents.SHORTCUT_DIALPAD -> openTab(Screen.Dialer())

        Intent.ACTION_DIAL -> {
            val number = intent.data?.schemeSpecificPart.orEmpty().replace('%', ' ')
            // any dialer already in the stack is replaced by the one with the number
            removeAll { it is Screen.Dialer }
            navigate(Screen.Dialer(number))
        }

        Intent.ACTION_SENDTO -> {

            val threadId = intent.data
                ?.schemeSpecificPart
                .orEmpty()
                .getThreadIdOrCreate(context)
            val message = intent.getStringExtra("sms_body") ?: ""
            navigate(Screen.ConversationDetails(threadId, message))
        }

        else -> return
    }
}

/** A main tab from a shortcut: brought to the top, never duplicated. */
private fun NavBackStack<NavKey>.openTab(tab: Screen) {
    if (tab is Screen.Dialer) removeAll { it is Screen.Dialer }
    navigate(tab)
}