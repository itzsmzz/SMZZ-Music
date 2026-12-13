package app.vitune.android.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Down
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Up
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateBottomPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.vitune.android.LocalPlayerAwareWindowInsets
import app.vitune.android.R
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
    var hiddenTabs by UIStatePreferences.mutableTabStateOf(key)
    val tabs = TabsBuilder.rememberTabs(tabColumnContent)
    var showMore by remember { mutableStateOf(false) }

    if (showMore) DefaultDialog(onDismiss = { showMore = false }, horizontalPadding = 0.dp) {
        BasicText(
            text = stringResource(R.string.tabs),
            style = typography.s.center.semiBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(8.dp))
        tabs.forEachIndexed { index, tab ->
            if (index >= 4 || tab.key in hiddenTabs) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onTabChange(index)
                            showMore = false
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        style = typography.s.color(colorPalette.text),
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    showMore = false
                    onTopIconButtonClick()
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(topIconButtonId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.text),
                modifier = Modifier.size(22.dp)
            )
            BasicText(
                text = "Settings",
                style = typography.s.color(colorPalette.text),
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
                    .background(colorPalette.background0)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .padding(bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryTabs = listOf(0, 1, 2, 3)
                primaryTabs.forEach { index ->
                    val tab = tabs.getOrNull(index) ?: return@forEach
                    val selected = tabIndex == index
                    if (tab.key !in hiddenTabs) Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onTabChange(index) }
                            .padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) colorPalette.accent.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.title(),
                                colorFilter = ColorFilter.tint(if (selected) colorPalette.accent else colorPalette.textSecondary),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        BasicText(
                            text = tab.title(),
                            style = typography.xs.semiBold.center.color(if (selected) colorPalette.accent else colorPalette.textSecondary)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showMore = true }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.ellipsis_horizontal),
                        contentDescription = "More",
                        colorFilter = ColorFilter.tint(if (tabIndex >= 4) colorPalette.accent else colorPalette.textSecondary),
                        modifier = Modifier.size(21.dp)
                    )
                    BasicText(
                        text = "More",
                        style = typography.xs.semiBold.center.color(if (tabIndex >= 4) colorPalette.accent else colorPalette.textSecondary)
                    )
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
