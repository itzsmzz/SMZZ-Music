package app.vitune.android.ui.screens.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import app.vitune.android.R
import app.vitune.android.models.toUiMood
import app.vitune.android.preferences.UIStatePreferences
import app.vitune.android.ui.components.themed.Scaffold
import app.vitune.android.ui.screens.GlobalRoutes
import app.vitune.android.ui.screens.Route
import app.vitune.android.ui.screens.listeningStatsRoute
import app.vitune.android.ui.screens.listenTogetherRoute
import app.vitune.android.ui.screens.wrappedRoute
import app.vitune.android.ui.screens.albumRoute
import app.vitune.android.ui.screens.artistRoute
import app.vitune.android.ui.screens.builtInPlaylistRoute
import app.vitune.android.ui.screens.builtinplaylist.BuiltInPlaylistScreen
import app.vitune.android.ui.screens.localPlaylistRoute
import app.vitune.android.ui.screens.localplaylist.LocalPlaylistScreen
import app.vitune.android.ui.screens.mood.MoodScreen
import app.vitune.android.ui.screens.mood.MoreAlbumsScreen
import app.vitune.android.ui.screens.mood.MoreMoodsScreen
import app.vitune.android.ui.screens.moodRoute
import app.vitune.android.ui.screens.pipedPlaylistRoute
import app.vitune.android.ui.screens.playlistRoute
import app.vitune.android.ui.screens.searchRoute
import app.vitune.android.ui.screens.settingsRoute
import app.vitune.android.ui.screens.settings.CustomisationStudio
import app.vitune.compose.persist.PersistMapCleanup
import app.vitune.compose.routing.Route0
import app.vitune.compose.routing.RouteHandler
import app.vitune.core.ui.LocalAppearance
import app.vitune.android.utils.semiBold

private val moreMoodsRoute = Route0("moreMoodsRoute")
private val moreAlbumsRoute = Route0("moreAlbumsRoute")

@Route
@Composable
fun HomeScreen() {
    val saveableStateHolder = rememberSaveableStateHolder()
    val context = LocalContext.current
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var hasInternet by remember(connectivityManager) {
        mutableStateOf(connectivityManager.hasValidatedInternet())
    }

    fun refreshConnection() {
        hasInternet = connectivityManager.hasValidatedInternet()
    }

    DisposableEffect(connectivityManager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                refreshConnection()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onLost(network: Network) {
                refreshConnection()
            }
        }

        connectivityManager.registerDefaultNetworkCallback(callback)
        refreshConnection()

        onDispose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    PersistMapCleanup("home/")

    RouteHandler {
        GlobalRoutes()

        localPlaylistRoute { playlistId ->
            LocalPlaylistScreen(playlistId = playlistId)
        }

        builtInPlaylistRoute { builtInPlaylist ->
            BuiltInPlaylistScreen(builtInPlaylist = builtInPlaylist)
        }

        moodRoute { mood ->
            MoodScreen(mood = mood)
        }

        moreMoodsRoute {
            MoreMoodsScreen()
        }

        moreAlbumsRoute {
            MoreAlbumsScreen()
        }

        Content {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = !hasInternet,
                    enter = fadeIn(tween(220)) + androidx.compose.animation.expandVertically(tween(260)),
                    exit = fadeOut(tween(160)) + androidx.compose.animation.shrinkVertically(tween(220))
                ) {
                    OfflineConnectionCard(onRetry = ::refreshConnection)
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    key = "home",
                    topIconButtonId = R.drawable.settings,
                    onTopIconButtonClick = { settingsRoute() },
                    onListeningStatsClick = { listeningStatsRoute() },
                    onListenTogetherClick = { listenTogetherRoute() },
                    onWrappedClick = { wrappedRoute() },
                    tabIndex = UIStatePreferences.homeScreenTabIndex,
                    onTabChange = { UIStatePreferences.homeScreenTabIndex = it },
                    bottomNavigation = true,
                    tabColumnContent = {
                        tab(0, R.string.quick_picks, R.drawable.sparkles)
                        tab(1, R.string.discover, R.drawable.globe)
                        tab(2, R.string.songs, R.drawable.musical_notes)
                        tab(3, R.string.playlists, R.drawable.playlist)
                        tab(4, R.string.artists, R.drawable.person)
                        tab(5, R.string.albums, R.drawable.disc)
                        tab(6, R.string.local, R.drawable.download)
                        tab(7, "Customise", R.drawable.color_palette)
                    }
                ) { currentTabIndex ->
                    AnimatedContent(
                        targetState = currentTabIndex,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInHorizontally(
                                animationSpec = tween(280),
                                initialOffsetX = { fullWidth -> fullWidth / 18 }
                            )) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(
                                animationSpec = tween(220),
                                targetOffsetX = { fullWidth -> -fullWidth / 24 }
                            ))
                        },
                        label = "home-tab-transition"
                    ) { tabIndex ->
                    saveableStateHolder.SaveableStateProvider(key = tabIndex) {
                        val onSearchClick = { searchRoute("") }
                        when (tabIndex) {
                            0 -> QuickPicks(
                                onAlbumClick = { albumRoute(it.key) },
                                onArtistClick = { artistRoute(it.key) },
                                onPlaylistClick = {
                                    playlistRoute(
                                        p0 = it.key,
                                        p1 = null,
                                        p2 = null,
                                        p3 = it.channel?.name == "YouTube Music"
                                    )
                                },
                                onSearchClick = onSearchClick
                            )

                            1 -> HomeDiscovery(
                                onMoodClick = { mood -> moodRoute(mood.toUiMood()) },
                                onNewReleaseAlbumClick = { albumRoute(it) },
                                onSearchClick = onSearchClick,
                                onMoreMoodsClick = { moreMoodsRoute() },
                                onMoreAlbumsClick = { moreAlbumsRoute() },
                                onPlaylistClick = { playlistRoute(it, null, null, true) }
                            )

                            2 -> HomeSongs(onSearchClick = onSearchClick)

                            3 -> HomePlaylists(
                                onBuiltInPlaylist = { builtInPlaylistRoute(it) },
                                onPlaylistClick = { localPlaylistRoute(it.id) },
                                onPipedPlaylistClick = { session, playlist ->
                                    pipedPlaylistRoute(
                                        p0 = session.apiBaseUrl.toString(),
                                        p1 = session.token,
                                        p2 = playlist.id.toString()
                                    )
                                },
                                onSearchClick = onSearchClick
                            )

                            4 -> HomeArtistList(
                                onArtistClick = { artistRoute(it.id) },
                                onSearchClick = onSearchClick
                            )

                            5 -> HomeAlbums(
                                onAlbumClick = { albumRoute(it.id) },
                                onSearchClick = onSearchClick
                            )

                            6 -> HomeLocalSongs(onSearchClick = onSearchClick)

                            7 -> CustomisationStudio(onBack = { UIStatePreferences.homeScreenTabIndex = 0 })
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineConnectionCard(onRetry: () -> Unit) {
    val (colorPalette, typography) = LocalAppearance.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colorPalette.background1)
            .border(
                width = 1.dp,
                color = colorPalette.accent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(colorPalette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.cloud_off),
                contentDescription = null,
                modifier = Modifier.size(30.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = "No internet connection",
                style = typography.m.semiBold.copy(color = colorPalette.text)
            )
            BasicText(
                text = "Check your connection to explore online music.",
                style = typography.xs.copy(color = colorPalette.textSecondary),
                modifier = Modifier.padding(top = 3.dp)
            )
            BasicText(
                text = "Downloaded music still works",
                style = typography.xs.copy(color = colorPalette.accent),
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorPalette.accent.copy(alpha = 0.16f))
                .clickable(onClick = onRetry)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Retry",
                style = typography.xs.semiBold.copy(color = colorPalette.accent)
            )
        }
    }
}

private fun ConnectivityManager.hasValidatedInternet(): Boolean {
    val network = activeNetwork ?: return false
    val capabilities = getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
