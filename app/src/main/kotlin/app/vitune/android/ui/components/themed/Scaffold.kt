package app.vitune.android.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Down
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Up
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.vitune.android.R
import app.vitune.android.LocalPlayerAwareWindowInsets
import app.vitune.android.preferences.UIStatePreferences
import app.vitune.core.ui.LocalAppearance
import app.vitune.android.utils.center
import app.vitune.android.utils.semiBold
import kotlinx.collections.immutable.toImmutableList

@Composable
fun Scaffold(
    key: String,
    topIconButtonId: Int,
    onTopIconButtonClick: () -> Unit,
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    tabColumnContent: TabsBuilder.() -> Unit,
    modifier: Modifier = Modifier,
    tabsEditingTitle: String = stringResource(R.string.tabs),
    bottomNavigation: Boolean = false,
    content: @Composable AnimatedVisibilityScope.(Int) -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val playerAwareBottomInset = with(density) {
        LocalPlayerAwareWindowInsets.current.getBottom(this).toDp()
    }
    var hiddenTabs by UIStatePreferences.mutableTabStateOf(key)
    val tabs = TabsBuilder.rememberTabs(tabColumnContent)
    // Promote the first four visible tabs into the bottom bar; hidden tabs never leave gaps.
    val primaryTabs = tabs.indices.filter { tabs[it].key !in hiddenTabs }.take(4)
    var showMore by remember { mutableStateOf(false) }
    var navigationWidth by remember { mutableStateOf(0) }
    var dragOverMore by remember { mutableStateOf(false) }
    var lastDragTarget by remember { mutableStateOf(-1) }

    // A long-press drag across the dock selects tabs by horizontal position.
    val navigationTargetCount = primaryTabs.size + 1 // final target is More
    fun selectNavigationTarget(x: Float, provideHaptic: Boolean = false) {
        if (navigationWidth <= 0 || navigationTargetCount <= 0) return
        val target = ((x / navigationWidth) * navigationTargetCount)
            .toInt()
            .coerceIn(0, navigationTargetCount - 1)
        if (provideHaptic && target != lastDragTarget) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastDragTarget = target
        if (target == primaryTabs.size) {
            dragOverMore = true
        } else {
            dragOverMore = false
            primaryTabs.getOrNull(target)?.let(onTabChange)
        }
    }

    if (showMore) DefaultDialog(
        onDismiss = { showMore = false },
        horizontalPadding = 12.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        colorPalette.background2.copy(alpha = 0.88f),
                        colorPalette.background1.copy(alpha = 0.82f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
                ),
                RoundedCornerShape(30.dp)
            )
    ) {
        BasicText(
            text = stringResource(R.string.tabs),
            style = typography.s.center.semiBold,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)
        )
        Spacer(Modifier.height(8.dp))
        tabs.forEachIndexed { index, tab ->
            if (index !in primaryTabs) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colorPalette.background2.copy(alpha = 0.72f),
                                    colorPalette.background1.copy(alpha = 0.58f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                        .clickable {
                            onTabChange(index)
                            showMore = false
                        }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(tab.icon),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colorPalette.text),
                        modifier = Modifier.size(22.dp)
                    )
                    BasicText(
                        text = tab.title(),
                        style = typography.s.copy(color = colorPalette.text),
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colorPalette.accent.copy(alpha = 0.18f),
                            colorPalette.background2.copy(alpha = 0.55f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                .clickable {
                    showMore = false
                    onTopIconButtonClick()
                }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(topIconButtonId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.text),
                modifier = Modifier.size(22.dp)
            )
            BasicText(
                text = if (topIconButtonId == R.drawable.chevron_back) "Back" else "Settings",
                style = typography.s.copy(color = colorPalette.text),
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }

    if (bottomNavigation) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colorPalette.background0)
        ) {
            AnimatedContent(
                targetState = tabIndex,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val direction = if (targetState > initialState) Up else Down
                    val spec = spring(
                        dampingRatio = 0.9f,
                        stiffness = Spring.StiffnessLow,
                        visibilityThreshold = IntOffset.VisibilityThreshold
                    )
                    ContentTransform(
                        targetContentEnter = slideIntoContainer(direction, spec),
                        initialContentExit = slideOutOfContainer(direction, spec),
                        sizeTransform = null
                    )
                },
                content = content,
                label = "home-tab-content"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { navigationWidth = it.width }
                    .pointerInput(navigationWidth, primaryTabs, onTabChange) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                dragOverMore = false
                                lastDragTarget = -1
                                selectNavigationTarget(offset.x)
                            },
                            onDrag = { change, _ ->
                                selectNavigationTarget(change.position.x, provideHaptic = true)
                                change.consume()
                            },
                            onDragEnd = {
                                if (dragOverMore) showMore = true
                                dragOverMore = false
                                lastDragTarget = -1
                            },
                            onDragCancel = {
                                dragOverMore = false
                                lastDragTarget = -1
                            }
                        )
                    }
                    .padding(horizontal = 12.dp)
                    .then(
                        if (playerAwareBottomInset > 0.dp) {
                            Modifier.padding(bottom = playerAwareBottomInset)
                        } else {
                            Modifier.navigationBarsPadding()
                        }
                    )
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colorPalette.background2.copy(alpha = 0.94f),
                                colorPalette.background1.copy(alpha = 0.90f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.045f)
                            )
                        ),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryTabs.forEach { index ->
                    val tab = tabs.getOrNull(index) ?: return@forEach
                    val selected = tabIndex == index
                    if (tab.key !in hiddenTabs) Row(
                        modifier = Modifier
                            .weight(if (selected) 1.55f else 0.86f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) colorPalette.accent.copy(alpha = 0.20f)
                                else Color.Transparent
                            )
                            .clickable { onTabChange(index) }
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(tab.icon),
                            contentDescription = tab.title(),
                            colorFilter = ColorFilter.tint(
                                if (selected) colorPalette.accent else colorPalette.textSecondary
                            ),
                            modifier = Modifier.size(21.dp)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            BasicText(
                                text = tab.title(),
                                style = typography.xs.semiBold.center.copy(color = colorPalette.accent),
                                modifier = Modifier.padding(start = 7.dp, end = 5.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                val moreSelected = tabIndex !in primaryTabs
                Row(
                    modifier = Modifier
                        .weight(if (moreSelected) 1.55f else 0.86f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (moreSelected) colorPalette.accent.copy(alpha = 0.20f)
                            else Color.Transparent
                        )
                        .clickable { showMore = true }
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ellipsis_horizontal),
                        contentDescription = "More",
                        colorFilter = ColorFilter.tint(
                            if (moreSelected) colorPalette.accent else colorPalette.textSecondary
                        ),
                        modifier = Modifier.size(21.dp)
                    )
                    AnimatedVisibility(
                        visible = moreSelected,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        BasicText(
                            text = "More",
                            style = typography.xs.semiBold.center.copy(color = colorPalette.accent),
                            modifier = Modifier.padding(start = 7.dp, end = 5.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .background(colorPalette.background0)
                .fillMaxSize()
        ) {
            NavigationRail(
                topIconButtonId = topIconButtonId,
                onTopIconButtonClick = onTopIconButtonClick,
                tabIndex = tabIndex,
                onTabIndexChange = onTabChange,
                hiddenTabs = hiddenTabs,
                setHiddenTabs = { hiddenTabs = it.toImmutableList() },
                tabsEditingTitle = tabsEditingTitle,
                content = tabColumnContent
            )
            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = {
                    val slideDirection = if (targetState > initialState) Up else Down
                    val animationSpec = spring(
                        dampingRatio = 0.9f,
                        stiffness = Spring.StiffnessLow,
                        visibilityThreshold = IntOffset.VisibilityThreshold
                    )
                    ContentTransform(
                        targetContentEnter = slideIntoContainer(slideDirection, animationSpec),
                        initialContentExit = slideOutOfContainer(slideDirection, animationSpec),
                        sizeTransform = null
                    )
                },
                content = content,
                label = ""
            )
        }
    }
}
