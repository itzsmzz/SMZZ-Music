package app.vitune.android.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Down
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Up
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.core.animateFloatAsState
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
import kotlin.math.abs
import androidx.compose.foundation.layout.BoxWithConstraints

@Composable
fun Scaffold(
    key: String,
    topIconButtonId: Int,
    onTopIconButtonClick: () -> Unit,
    onListenTogetherClick: (() -> Unit)? = null,
    onListeningStatsClick: (() -> Unit)? = null,
    onWrappedClick: (() -> Unit)? = null,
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
    // Keep the dock motion synchronized with the mini-player's player-aware inset.
    val animatedPlayerInset by animateDpAsState(
        targetValue = playerAwareBottomInset,
        animationSpec = tween(durationMillis = 320),
        label = "navigationPlayerInset"
    )
    val dockScale by animateFloatAsState(
        targetValue = if (playerAwareBottomInset > 0.dp) 0.985f else 1f,
        animationSpec = tween(durationMillis = 320),
        label = "navigationDockScale"
    )
    var hiddenTabs by UIStatePreferences.mutableTabStateOf(key)
    val tabs = TabsBuilder.rememberTabs(tabColumnContent)
    // Promote the first four visible tabs into the bottom bar; hidden tabs never leave gaps.
    val primaryTabs = tabs.indices.filter { tabs[it].key !in hiddenTabs }.take(4)
    var showMore by remember { mutableStateOf(false) }
    var navigationWidth by remember { mutableStateOf(0) }
    var dragOverMore by remember { mutableStateOf(false) }
    var lastDragTarget by remember { mutableStateOf(-1) }
    var swipePreviewIndex by remember { mutableStateOf<Int?>(null) }
    var swipePreviewProgress by remember { mutableStateOf(0f) }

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

        if (onListeningStatsClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colorPalette.accent.copy(alpha = 0.15f),
                                colorPalette.background2.copy(alpha = 0.58f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                    .combinedClickable(
                        onClick = {
                            showMore = false
                            onListeningStatsClick()
                        },
                        onLongClick = {
                            showMore = false
                            onWrappedClick?.invoke()
                        }
                    )
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "◷",
                    style = typography.m.semiBold.copy(color = colorPalette.accent)
                )
                BasicText(
                    text = "Listening statistics",
                    style = typography.s.copy(color = colorPalette.text),
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }

        if (onListenTogetherClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colorPalette.accent.copy(alpha = 0.15f),
                                colorPalette.background2.copy(alpha = 0.58f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                    .clickable {
                        showMore = false
                        onListenTogetherClick()
                    }
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "♫",
                    style = typography.m.semiBold.copy(color = colorPalette.accent)
                )
                BasicText(
                    text = "Listen Together",
                    style = typography.s.copy(color = colorPalette.text),
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }

    if (bottomNavigation) {
        Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorPalette.background0)
                .pointerInput(tabIndex, tabs, hiddenTabs) {
                    var fromEdge = false
                    var dragDistance = 0f
                    var changedTab = false
                    val edgeWidth = 28.dp.toPx()
                    val swipeThreshold = 56.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            fromEdge = start.x <= edgeWidth || start.x >= size.width - edgeWidth
                            dragDistance = 0f
                            changedTab = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (fromEdge && !changedTab) {
                                dragDistance += dragAmount
                                if (abs(dragDistance) >= swipeThreshold) {
                                    val visibleTabs = tabs.indices.filter { tabs[it].key !in hiddenTabs || it == tabIndex }
                                    val currentPosition = visibleTabs.indexOf(tabIndex)
                                    val targetPosition = if (dragDistance < 0f) currentPosition + 1 else currentPosition - 1
                                    visibleTabs.getOrNull(targetPosition)?.let(onTabChange)
                                    changedTab = true
                                    change.consume()
                                }
                            }
                        },
                        onDragEnd = {
                            fromEdge = false
                            dragDistance = 0f
                            changedTab = false
                        },
                        onDragCancel = {
                            fromEdge = false
                            dragDistance = 0f
                            changedTab = false
                        }
                    )
                }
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
            val selectedNavigationIndex = primaryTabs.indexOf(tabIndex).let {
                if (it >= 0) it else primaryTabs.size
            }
            val navigationItemCount = primaryTabs.size + 1
            val totalNavigationWeight = navigationItemCount * 0.86f + 0.69f

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { navigationWidth = it.width }
                    .pointerInput(tabIndex, tabs, hiddenTabs) {
                        var dragDistance = 0f
                        val swipeStep = 72.dp.toPx()
                        val swipeTargets = tabs.indices.filter {
                            tabs[it].key !in hiddenTabs || it == tabIndex
                        }
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragDistance = 0f
                                swipePreviewIndex = tabIndex
                                swipePreviewProgress = 0f
                            },
                            onHorizontalDrag = { change, amount ->
                                dragDistance += amount
                                val currentPosition = swipeTargets.indexOf(tabIndex).coerceAtLeast(0)
                                val steps = (kotlin.math.abs(dragDistance) / swipeStep).toInt()
                                val targetPosition = (currentPosition + if (dragDistance < 0f) steps else -steps)
                                    .coerceIn(0, swipeTargets.lastIndex.coerceAtLeast(0))
                                swipePreviewIndex = swipeTargets.getOrNull(targetPosition) ?: tabIndex
                                swipePreviewProgress = (dragDistance / swipeStep).coerceIn(-1f, 1f)
                                change.consume()
                            },
                            onDragEnd = {
                                swipePreviewIndex?.takeIf { it != tabIndex }?.let(onTabChange)
                                swipePreviewIndex = null
                                swipePreviewProgress = 0f
                            },
                            onDragCancel = {
                                swipePreviewIndex = null
                                swipePreviewProgress = 0f
                            }
                        )
                    }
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
                        if (animatedPlayerInset > 0.dp) {
                            Modifier.padding(bottom = animatedPlayerInset)
                        } else {
                            Modifier.navigationBarsPadding()
                        }
                    )
                    .padding(vertical = 8.dp)
                    .graphicsLayer {
                        scaleX = dockScale
                        scaleY = dockScale
                    }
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
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .height(48.dp)
            ) {
                val pillOffset by animateDpAsState(
                    targetValue = maxWidth * (selectedNavigationIndex * 0.86f / totalNavigationWeight),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "navigationMorphOffset"
                )
                val pillWidth by animateDpAsState(
                    targetValue = maxWidth * (1.55f / totalNavigationWeight),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "navigationMorphWidth"
                )

                // One shared glass pill travels between destinations.
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = pillOffset)
                        .size(width = pillWidth, height = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.13f),
                                    colorPalette.accent.copy(alpha = 0.22f),
                                    colorPalette.accent.copy(alpha = 0.11f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.07f)
                                )
                            ),
                            RoundedCornerShape(20.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryTabs.forEach { index ->
                        val tab = tabs.getOrNull(index) ?: return@forEach
                        val selected = tabIndex == index
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                            label = "navigationIconScale"
                        )
                        Row(
                            modifier = Modifier
                                .weight(if (selected) 1.55f else 0.86f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabChange(index)
                                }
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
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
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
                    val moreIconScale by animateFloatAsState(
                        targetValue = if (moreSelected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "navigationMoreIconScale"
                    )
                    Row(
                        modifier = Modifier
                            .weight(if (moreSelected) 1.55f else 0.86f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showMore = true
                            }
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(R.drawable.ellipsis_horizontal),
                                contentDescription = "More",
                                colorFilter = ColorFilter.tint(
                                    if (moreSelected) colorPalette.accent else colorPalette.textSecondary
                                ),
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = moreIconScale
                                        scaleY = moreIconScale
                                    }
                            )
                            // Count badge tells users how many extra destinations are in More.
                            if (hiddenTabs.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-5).dp)
                                        .size(15.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(colorPalette.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = hiddenTabs.size.toString(),
                                        style = typography.xs.semiBold.center.copy(color = colorPalette.background0),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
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
                // Align the snow layer with the dock's outer glass bounds, not the
                // inset content bounds created by the dock's inner 4dp/6dp padding.
                // The parent clip keeps the extended edge inside the rounded silhouette.
                SnowCap(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = -6.dp.toPx()
                            scaleX = 1.02f
                        }
                )
            }
        }
        AnimatedVisibility(
            visible = swipePreviewIndex != null,
            enter = fadeIn(animationSpec = tween(180)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(130)) +
                scaleOut(targetScale = 1.02f, animationSpec = tween(130))
        ) {
            val previewIndex = swipePreviewIndex ?: tabIndex
            val previewTab = tabs.getOrNull(previewIndex)
            val pageTurnRotation by animateFloatAsState(
                targetValue = -swipePreviewProgress * 150f,
                animationSpec = tween(durationMillis = 90),
                label = "navigationPreviewPageTurn"
            )
            val previewScale by animateFloatAsState(
                targetValue = if (swipePreviewIndex != null) 1f else 0.96f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "navigationPreviewScale"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorPalette.background0.copy(alpha = 0.965f)),
                contentAlignment = Alignment.Center
            ) {
                if (previewTab != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = previewIndex,
                                transitionSpec = {
                                    ContentTransform(
                                        targetContentEnter = fadeIn(tween(170)) +
                                            scaleIn(initialScale = 0.88f, animationSpec = tween(190)),
                                        initialContentExit = fadeOut(tween(110)) +
                                            scaleOut(targetScale = 0.94f, animationSpec = tween(110)),
                                        sizeTransform = null
                                    )
                                },
                                label = "navigationDestinationIcon"
                            ) { animatedIndex ->
                                val animatedTab = tabs.getOrNull(animatedIndex)
                                if (animatedTab != null) {
                                    val isAlbums = animatedTab.title().contains("album", ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(190.dp)
                                            .graphicsLayer {
                                                scaleX = previewScale
                                                scaleY = previewScale
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isAlbums) {
                                            // Stacked sheets create depth behind the turning front page.
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 146.dp, height = 170.dp)
                                                    .offset(x = 12.dp, y = 2.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                colorPalette.textSecondary.copy(alpha = 0.12f),
                                                                colorPalette.text.copy(alpha = 0.28f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 142.dp, height = 166.dp)
                                                    .offset(x = 5.dp, y = 1.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                colorPalette.textSecondary.copy(alpha = 0.20f),
                                                                colorPalette.text.copy(alpha = 0.38f)
                                                            )
                                                        )
                                                    )
                                            )
                                        }
                                        Image(
                                            painter = painterResource(animatedTab.icon),
                                            contentDescription = animatedTab.title(),
                                            colorFilter = ColorFilter.tint(colorPalette.text),
                                            modifier = Modifier
                                                .size(if (isAlbums) 154.dp else 142.dp)
                                                .graphicsLayer {
                                                    rotationY = if (isAlbums) pageTurnRotation else -pageTurnRotation * 0.18f
                                                    rotationZ = if (isAlbums) 0f else swipePreviewProgress * 5f
                                                    scaleX = 1f + abs(swipePreviewProgress) * 0.035f
                                                    scaleY = 1f + abs(swipePreviewProgress) * 0.035f
                                                    cameraDistance = 18f * density.density
                                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
                                                }
                                        )
                                    }
                                }
                            }
                        }
                        AnimatedContent(
                            targetState = previewTab.title(),
                            transitionSpec = {
                                ContentTransform(
                                    targetContentEnter = fadeIn(tween(160)),
                                    initialContentExit = fadeOut(tween(100)),
                                    sizeTransform = null
                                )
                            },
                            label = "navigationDestinationTitle"
                        ) { title ->
                            BasicText(
                                text = title.uppercase(),
                                style = typography.m.semiBold.center.copy(color = colorPalette.text),
                                modifier = Modifier.padding(top = 18.dp)
                            )
                        }
                    }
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
