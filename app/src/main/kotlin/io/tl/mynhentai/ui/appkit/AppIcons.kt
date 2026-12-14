package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.suqi8.coui.kmp.icon.COUIIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close as MiuixClose
import io.github.suqi8.coui.kmp.icon.extended.Close as CouiClose
import top.yukonga.miuix.kmp.icon.extended.Back as MiuixBack
import io.github.suqi8.coui.kmp.icon.extended.Back as CouiBack
import top.yukonga.miuix.kmp.icon.extended.Recent as MiuixRecent
import io.github.suqi8.coui.kmp.icon.extended.Recent as CouiRecent
import top.yukonga.miuix.kmp.icon.extended.Ok as MiuixOk
import io.github.suqi8.coui.kmp.icon.extended.Ok as CouiOk
import top.yukonga.miuix.kmp.icon.extended.Favorites as MiuixFavorites
import io.github.suqi8.coui.kmp.icon.extended.Favorites as CouiFavorites
import top.yukonga.miuix.kmp.icon.extended.Sort as MiuixSort
import io.github.suqi8.coui.kmp.icon.extended.Sort as CouiSort
import top.yukonga.miuix.kmp.icon.extended.Search as MiuixSearch
import io.github.suqi8.coui.kmp.icon.extended.Search as CouiSearch
import top.yukonga.miuix.kmp.icon.extended.Filter as MiuixFilter
import io.github.suqi8.coui.kmp.icon.extended.Filter as CouiFilter
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward as MiuixChevronBackward
import io.github.suqi8.coui.kmp.icon.extended.ChevronBackward as CouiChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Settings as MiuixSettings
import io.github.suqi8.coui.kmp.icon.extended.Settings as CouiSettings
import top.yukonga.miuix.kmp.icon.extended.Report as MiuixReport
import io.github.suqi8.coui.kmp.icon.extended.Report as CouiReport
import top.yukonga.miuix.kmp.icon.extended.Refresh as MiuixRefresh
import io.github.suqi8.coui.kmp.icon.extended.Refresh as CouiRefresh
import top.yukonga.miuix.kmp.icon.extended.Play as MiuixPlay
import io.github.suqi8.coui.kmp.icon.extended.Play as CouiPlay
import top.yukonga.miuix.kmp.icon.extended.Link as MiuixLink
import io.github.suqi8.coui.kmp.icon.extended.Link as CouiLink
import top.yukonga.miuix.kmp.icon.extended.Home as MiuixHome
import io.github.suqi8.coui.kmp.icon.extended.Home as CouiHome
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill as MiuixFavoritesFill
import io.github.suqi8.coui.kmp.icon.extended.FavoritesFill as CouiFavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Delete as MiuixDelete
import io.github.suqi8.coui.kmp.icon.extended.Delete as CouiDelete
import top.yukonga.miuix.kmp.icon.extended.ContactsCircle as MiuixContactsCircle
import io.github.suqi8.coui.kmp.icon.extended.ContactsCircle as CouiContactsCircle
import top.yukonga.miuix.kmp.icon.extended.ChevronForward as MiuixChevronForward
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward as CouiChevronForward
import top.yukonga.miuix.kmp.icon.extended.Album as MiuixAlbum
import io.github.suqi8.coui.kmp.icon.extended.Album as CouiAlbum

object AppIcons {
    val Close: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixClose
            UiStyle.COUI -> COUIIcons.CouiClose
        }

    val Back: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixBack
            UiStyle.COUI -> COUIIcons.CouiBack
        }

    val Recent: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixRecent
            UiStyle.COUI -> COUIIcons.CouiRecent
        }

    val Ok: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixOk
            UiStyle.COUI -> COUIIcons.CouiOk
        }

    val Favorites: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixFavorites
            UiStyle.COUI -> COUIIcons.CouiFavorites
        }

    val Sort: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixSort
            UiStyle.COUI -> COUIIcons.CouiSort
        }

    val Search: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixSearch
            UiStyle.COUI -> COUIIcons.CouiSearch
        }

    val Filter: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixFilter
            UiStyle.COUI -> COUIIcons.CouiFilter
        }

    val ChevronBackward: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixChevronBackward
            UiStyle.COUI -> COUIIcons.CouiChevronBackward
        }

    val Settings: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixSettings
            UiStyle.COUI -> COUIIcons.CouiSettings
        }

    val Report: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixReport
            UiStyle.COUI -> COUIIcons.CouiReport
        }

    val Refresh: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixRefresh
            UiStyle.COUI -> COUIIcons.CouiRefresh
        }

    val Play: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixPlay
            UiStyle.COUI -> COUIIcons.CouiPlay
        }

    val Link: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixLink
            UiStyle.COUI -> COUIIcons.CouiLink
        }

    val Home: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixHome
            UiStyle.COUI -> COUIIcons.CouiHome
        }

    val FavoritesFill: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixFavoritesFill
            UiStyle.COUI -> COUIIcons.CouiFavoritesFill
        }

    val Delete: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixDelete
            UiStyle.COUI -> COUIIcons.CouiDelete
        }

    val ContactsCircle: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixContactsCircle
            UiStyle.COUI -> COUIIcons.CouiContactsCircle
        }

    val ChevronForward: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixChevronForward
            UiStyle.COUI -> COUIIcons.CouiChevronForward
        }

    val Album: ImageVector
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> MiuixIcons.MiuixAlbum
            UiStyle.COUI -> COUIIcons.CouiAlbum
        }

}
