package com.sosauce.cinnamon.core.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

/**
 * Transition used by every NavDisplay when navigating to a new screen
 */
fun navForwardTransition(): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally { it } + fadeIn(),
    initialContentExit = slideOutHorizontally { -it / 4 } + fadeOut()
)

/**
 * Transition used by every NavDisplay when going back (regular and predictive)
 */
fun navBackTransition(): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally { -it / 4 } + fadeIn(),
    initialContentExit = slideOutHorizontally { it } + fadeOut()
)

/**
 * Transition between two bottom tabs: none. The tab bar already moves its indicator, sliding
 * the whole page as well made the lists jump and left the old tab on screen while the bar had
 * already moved on.
 */
fun navTabTransition(): ContentTransform = ContentTransform(
    targetContentEnter = EnterTransition.None,
    initialContentExit = ExitTransition.None
)
