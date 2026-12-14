package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.tl.mynhentai.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.FloatingActionButton
import io.tl.mynhentai.ui.components.NavbarItem
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.NavigationBar
import io.github.suqi8.coui.kmp.basic.NavigationBarItem
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.basic.glowScrollOffsetPx
import io.github.suqi8.coui.kmp.basic.TabRowWithContour
import io.github.suqi8.coui.kmp.basic.TopAppBar

@Composable
fun AppTopBar(
    title: String,
    backdrop: AppBackdrop?,
    scrollBehavior: AppScrollBehavior?,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppTopBar(
            title, backdrop?.miuix, scrollBehavior?.miuix, modifier, navigationIcon, actions, bottomContent,
        )
        UiStyle.COUI -> TopAppBar(
            modifier = modifier,
            title = title,
            scrollBehavior = scrollBehavior?.coui,
            defaultWindowInsetsPadding = false,
            color = if (backdrop?.coui != null) Color.Transparent else AppTheme.colors.surface,
            glow = backdrop?.coui?.let { layer ->
                {
                    TopAppBarGlow(
                        backdrop = layer,
                        scrollOffsetPx = scrollBehavior?.coui?.glowScrollOffsetPx() ?: 0f,
                        isDark = AppTheme.isDark,
                        baseColor = io.github.suqi8.coui.kmp.theme.COUITheme.colorScheme.backgroundWithCard,
                        enabled = true,
                    )
                }
            },
            navigationIcon = navigationIcon,
            actions = actions,
            bottomContent = bottomContent,
        )
    }
}

@Composable
fun AppTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    backdrop: AppBackdrop?,
    scrollBehavior: AppScrollBehavior?,
    modifier: Modifier = Modifier,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppTabRow(tabs, selectedTabIndex, onTabSelected, backdrop?.miuix, scrollBehavior?.miuix, modifier)
        UiStyle.COUI -> TabRowWithContour(tabs, selectedTabIndex, onTabSelected, modifier, maxWidth = Dp.Infinity)
    }
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppIconButton(onClick, icon, contentDescription, modifier)
        UiStyle.COUI -> IconButton(onClick, modifier) {
            Icon(icon, contentDescription)
        }
    }
}

@Composable
fun AppFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: AppBackdrop? = null,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            backdrop = backdrop?.miuix,
            content = content,
        )
        UiStyle.COUI -> FloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
fun AppNavigationBar(
    items: List<NavbarItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    backdrop: AppBackdrop?,
    useFloating: Boolean,
    floatingPosition: Int,
    modifier: Modifier = Modifier,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppNavigationBar(items, currentRoute, onNavigate, backdrop?.miuix, useFloating, floatingPosition, modifier)
        UiStyle.COUI -> {
            if (useFloating) {
                CouiMaterialBackdrop(backdrop) {
                    FloatingNavigationBar(
                        materialEffect = backdrop != null,
                        modifier = modifier,
                        horizontalAlignment = when (floatingPosition) {
                            1 -> Alignment.Start
                            2 -> Alignment.End
                            else -> Alignment.CenterHorizontally
                        },
                    ) {
                        items.forEach { item ->
                            FloatingNavigationBarItem(
                                selected = currentRoute == item.route,
                                onClick = { onNavigate(item.route) },
                                icon = item.icon,
                                label = stringResource(item.labelResId),
                            )
                        }
                    }
                }
            } else {
                NavigationBar(
                    modifier = modifier.appTextureBlur(
                        backdrop, RectangleShape, tint = AppTheme.colors.surface.copy(alpha = 0.8f),
                    ),
                    color = if (backdrop != null) Color.Transparent else AppTheme.colors.surface,
                ) {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { onNavigate(item.route) },
                            icon = item.icon,
                            label = stringResource(item.labelResId),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppBackNavigationIcon(onClick: () -> Unit, modifier: Modifier = Modifier) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppBackNavigationIcon(onClick, modifier)
        UiStyle.COUI -> {
            val layoutDirection = LocalLayoutDirection.current
            IconButton(onClick = onClick, modifier = modifier) {
                Icon(
                    AppIcons.Back,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(24.dp).graphicsLayer {
                        if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                    },
                )
            }
        }
    }
}
