package io.tl.mynhentai.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.ui.appkit.AppNavigationBar
import io.tl.mynhentai.ui.components.DownloadOverlayRoot
import io.tl.mynhentai.ui.components.DownloadQueue
import io.tl.mynhentai.ui.components.NavbarItem
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.detail.DetailScreen
import io.tl.mynhentai.ui.account.AccountScreen
import io.tl.mynhentai.ui.about.AboutScreen
import io.tl.mynhentai.ui.about.LicensesScreen
import io.tl.mynhentai.ui.history.HistoryScreen
import io.tl.mynhentai.ui.home.HomeScreen
import io.tl.mynhentai.ui.library.LibraryScreen
import io.tl.mynhentai.ui.reader.ReaderScreen
import io.tl.mynhentai.ui.search.SearchResultsScreen
import io.tl.mynhentai.ui.search.SearchScreen
import io.tl.mynhentai.ui.settings.SettingsScreen
import io.tl.mynhentai.ui.statistics.StatisticsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.AppIcons
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import io.tl.mynhentai.ui.appkit.AppTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import androidx.compose.ui.unit.dp

@Composable
private fun navbarItems(statisticsEnabled: Boolean): List<NavbarItem> {
    val home = AppIcons.Home
    val recent = AppIcons.Recent
    val favorites = AppIcons.Favorites
    val report = AppIcons.Report
    val settings = AppIcons.Settings
    return remember(statisticsEnabled, home, recent, favorites, report, settings) {
        buildList {
            add(NavbarItem(R.string.nav_home, home, Routes.HOME))
            add(NavbarItem(R.string.nav_history, recent, Routes.HISTORY))
            add(NavbarItem(R.string.nav_favorites, favorites, Routes.LIBRARY))
            if (statisticsEnabled) add(NavbarItem(R.string.nav_statistics, report, Routes.STATISTICS))
            add(NavbarItem(R.string.nav_settings, settings, Routes.SETTINGS))
        }
    }
}

private val swipeDismiss = NavSwipeDirection.LeftToRight

/**
 * Pager holder mirroring miuix example's MainPagerState: [selectedPage] flips instantly on
 * click while the pager springs to the target; swipe changes are synced via [syncPage].
 */
@Stable
private class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext[Job]
            try {
                pagerState.springAnimateToPage(targetIndex)
            } finally {
                if (navJob === myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
private fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MainPagerState = remember(pagerState, coroutineScope) {
    MainPagerState(pagerState, coroutineScope)
}

@Composable
fun MainNavGraph(
    initialDeepLink: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val backStack = rememberNavBackStack<AppRoute>(AppRoute.Main)
    val navigator = remember { Navigator(backStack) }
    var mainBottomBarHeightPx by remember { mutableIntStateOf(0) }
    val mainBottomClearance = with(LocalDensity.current) { mainBottomBarHeightPx.toDp() }
    val overlayBottomClearance = if (navigator.current() == AppRoute.Main) mainBottomClearance else 0.dp

    val settings: SettingsHelper = koinInject()
    val backAnimStyle by settings.backAnimStyleFlow.collectAsState()

    LaunchedEffect(initialDeepLink) {
        if (initialDeepLink != null) {
            val parts = initialDeepLink.split("/")
            if (parts.size >= 2 && parts[0] == "gallery") {
                val id = parts[1].toLongOrNull()
                if (id != null) {
                    navigator.push(AppRoute.Detail(id))
                }
            }
            onDeepLinkConsumed()
        }
    }

    val isCrossActivityStyle = backAnimStyle == "scale"
    val cornerRadius = rememberNavSystemCornerRadius()
    val isDark = isSystemInDarkTheme()
    val backdropColor = AppTheme.colors.surface
    val effects = remember(backAnimStyle, cornerRadius, isDark, backdropColor) {
        when (backAnimStyle) {
            "none" -> NavDisplayEffects.None
            else -> NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = if (isCrossActivityStyle && cornerRadius == 0.dp) 32.dp else cornerRadius,
                cornerClipMode = if (isCrossActivityStyle) NavCornerClipMode.All else NavCornerClipMode.Leading,
                dimAmount = when {
                    isCrossActivityStyle -> if (isDark) 0.8f else 0.2f
                    else -> 0.5f
                },
                blockInputDuringTransition = true,
                backdropColor = backdropColor
            )
        }
    }
    val navTransition = when (backAnimStyle) {
        "scale" -> CrossActivityTransition
        "none" -> NavTransitions.None
        else -> NavTransitions.MiuixDefault
    }

    DownloadOverlayRoot(bottomClearance = overlayBottomClearance) {
    MangaCoverTransitionHost(routes = backStack.toList(), enabled = backAnimStyle != "none") {
    NavDisplay(
        backStack = backStack,
        onBack = { navigator.pop() },
        transition = navTransition,
        effects = effects,
        modifier = Modifier.fillMaxSize()
    ) {
        entry<AppRoute.Main> {
            MainTabs(
                navigator = navigator,
                onBottomBarHeightChanged = { mainBottomBarHeightPx = it },
            )
        }
        entry<AppRoute.Search>(swipeDismiss = swipeDismiss) { route ->
            SearchScreen(
                initialQuery = route.query,
                onBack = { navigator.pop() },
                onSearch = { q -> navigator.push(AppRoute.SearchResults(q)) }
            )
        }
        entry<AppRoute.SearchResults>(swipeDismiss = swipeDismiss) { route ->
            SearchResultsScreen(
                query = route.query,
                onBack = { navigator.pop() },
                onItemClick = { navigator.push(AppRoute.Detail(it)) }
            )
        }
        entry<AppRoute.Detail>(swipeDismiss = swipeDismiss) { route ->
            DetailScreen(
                galleryId = route.id,
                onBack = { navigator.pop() },
                onReaderClick = { navigator.push(AppRoute.Reader(it)) },
                onTagClick = { q -> navigator.push(AppRoute.Search(q)) },
                onItemClick = { id -> navigator.push(AppRoute.Detail(id)) }
            )
        }
        entry<AppRoute.Reader>(swipeDismiss = NavSwipeDirection.None) { route ->
            ReaderScreen(
                galleryId = route.id,
                onBack = { navigator.pop() }
            )
        }
        entry<AppRoute.Account>(swipeDismiss = swipeDismiss) {
            AccountScreen(
                onBack = { navigator.pop() },
                onOpenGallery = { navigator.push(AppRoute.Detail(it)) }
            )
        }
        entry<AppRoute.About>(swipeDismiss = swipeDismiss) {
            AboutScreen(
                onBack = { navigator.pop() },
                onLicensesClick = { navigator.push(AppRoute.Licenses) }
            )
        }
        entry<AppRoute.Licenses>(swipeDismiss = swipeDismiss) {
            LicensesScreen(onBack = { navigator.pop() })
        }
    }
    }
    }
}

@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navigator: Navigator,
) {
    val isPagerBackHandlerEnabled by remember {
        derivedStateOf {
            navigator.current() is AppRoute.Main && navigator.backStackSize() == 1 && mainState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = {
            mainState.animateToPage(0)
        },
    )
}

@Composable
private fun MainTabs(navigator: Navigator, onBottomBarHeightChanged: (Int) -> Unit) {
    val settings: SettingsHelper = koinInject()
    val uiStyle by settings.uiStyleFlow.collectAsState()
    val useFloatingNavbar by settings.useFloatingNavbarFlow.collectAsState()
    val floatingNavbarPosition by settings.floatingNavbarPositionFlow.collectAsState()
    val surfaceEffect by settings.surfaceEffectFlow.collectAsState()
    val statisticsEnabled by settings.statisticsEnabledFlow.collectAsState()

    val items = navbarItems(statisticsEnabled)
    val pagerState = rememberPagerState(pageCount = { items.size })
    val mainPagerState = rememberMainPagerState(pagerState)
    LaunchedEffect(pagerState.currentPage) {
        mainPagerState.syncPage()
    }
    LaunchedEffect(items.size) {
        if (mainPagerState.selectedPage > items.lastIndex) {
            mainPagerState.animateToPage(items.lastIndex)
        }
    }
    MainScreenBackHandler(mainState = mainPagerState, navigator = navigator)

    val backdrop = rememberAppBackdrop()
    val currentRoute = items.getOrNull(mainPagerState.selectedPage)?.route

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            AppNavigationBar(
                items = items,
                currentRoute = currentRoute,
                onNavigate = { route ->
                    val index = items.indexOfFirst { it.route == route }
                    if (index >= 0) mainPagerState.animateToPage(index)
                },
                backdrop = backdrop,
                useFloating = useFloatingNavbar &&
                    !(uiStyle == SettingsHelper.UI_STYLE_MIUIX && surfaceEffect == SettingsHelper.SURFACE_EFFECT_GLASS),
                floatingPosition = floatingNavbarPosition,
                modifier = Modifier.onSizeChanged { onBottomBarHeightChanged(it.height) },
            )
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize()) {
            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = PagerNavigationSpringSpec,
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().appLayerBackdrop(backdrop),
                verticalAlignment = Alignment.Top,
                flingBehavior = flingBehavior,
            ) { page ->
                when (items.getOrNull(page)?.route) {
                    Routes.HOME -> HomeScreen(
                        bottomNavPadding = innerPadding.calculateBottomPadding(),
                        onSearchClick = { navigator.push(AppRoute.Search()) },
                        onItemClick = { navigator.push(AppRoute.Detail(it)) }
                    )
                    Routes.HISTORY -> HistoryScreen(
                        bottomNavPadding = innerPadding.calculateBottomPadding(),
                        onItemClick = { navigator.push(AppRoute.Detail(it)) }
                    )
                    Routes.LIBRARY -> LibraryScreen(
                        bottomNavPadding = innerPadding.calculateBottomPadding(),
                        onItemClick = { navigator.push(AppRoute.Detail(it)) }
                    )
                    Routes.STATISTICS -> StatisticsScreen(
                        bottomNavPadding = innerPadding.calculateBottomPadding(),
                        onItemClick = { navigator.push(AppRoute.Detail(it)) },
                        onSearchClick = { query -> navigator.push(AppRoute.SearchResults(query)) }
                    )
                    Routes.SETTINGS -> SettingsScreen(
                        bottomNavPadding = innerPadding.calculateBottomPadding(),
                        onAccountClick = { navigator.push(AppRoute.Account) },
                        onAboutClick = { navigator.push(AppRoute.About) }
                    )
                    else -> {}
                }
            }
            if (navigator.current() == AppRoute.Main) {
                when (currentRoute) {
                    Routes.HOME, Routes.HISTORY, Routes.LIBRARY -> DownloadQueue(
                        backdrop = backdrop,
                        bottomClearance = innerPadding.calculateBottomPadding(),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }
    }
}
