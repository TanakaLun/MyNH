package io.tl.mynhentai.data.local

import android.app.Application
import android.content.Context
import java.io.File
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.SQLiteMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
// These preference/JSON tests do not need native SQLite or a native TLS provider.
@Suppress("DEPRECATION")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@ConscryptMode(ConscryptMode.Mode.OFF)
class UiStyleSettingsTest {
    private lateinit var context: Context
    private lateinit var settings: SettingsHelper

    private fun newSettings() = SettingsHelper(context, OfflineStore(File(context.filesDir, "offline")))

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(SettingsHelper.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        settings = newSettings()
    }

    @Test
    fun existingUsersDefaultToClassic() {
        assertEquals(SettingsHelper.UI_STYLE_MIUIX, settings.uiStyle)
        assertEquals(SettingsHelper.UI_STYLE_MIUIX, settings.uiStyleFlow.value)
    }

    @Test
    fun switchingStyleUpdatesTheExistingFlowAndSurvivesReconstruction() {
        val flow = settings.uiStyleFlow
        settings.uiStyle = SettingsHelper.UI_STYLE_COUI
        assertEquals(SettingsHelper.UI_STYLE_COUI, flow.value)
        assertEquals(SettingsHelper.UI_STYLE_COUI, newSettings().uiStyle)
        settings.uiStyle = SettingsHelper.UI_STYLE_MIUIX
        assertEquals(SettingsHelper.UI_STYLE_MIUIX, flow.value)
    }

    @Test
    fun backupRoundTripReloadsTheExistingStyleFlowAndPreservesGlass() {
        settings.uiStyle = SettingsHelper.UI_STYLE_COUI
        settings.surfaceEffect = SettingsHelper.SURFACE_EFFECT_GLASS
        val backup = settings.exportToJson()
        assertEquals(JsonPrimitive(SettingsHelper.UI_STYLE_COUI), backup["ui_style"])
        settings.uiStyle = SettingsHelper.UI_STYLE_MIUIX
        settings.surfaceEffect = SettingsHelper.SURFACE_EFFECT_NONE
        val styleFlow = settings.uiStyleFlow
        val effectFlow = settings.surfaceEffectFlow
        settings.importFromJson(backup)
        assertEquals(SettingsHelper.UI_STYLE_COUI, styleFlow.value)
        assertEquals(SettingsHelper.SURFACE_EFFECT_GLASS, effectFlow.value)
        settings.uiStyle = SettingsHelper.UI_STYLE_MIUIX
        assertEquals(SettingsHelper.SURFACE_EFFECT_GLASS, newSettings().surfaceEffect)
    }

    @Test
    fun importingStyleDoesNotImportOrExportAccountFields() {
        settings.accountProfileJson = "local-profile"
        settings.importFromJson(buildJsonObject {
            put("ui_style", SettingsHelper.UI_STYLE_COUI)
            put("account_profile", "foreign-profile")
        })
        assertEquals(SettingsHelper.UI_STYLE_COUI, settings.uiStyleFlow.value)
        assertEquals("local-profile", settings.accountProfileJson)
        assertFalse(settings.exportToJson().keys.any { it.startsWith("account_") })
    }

    @Test
    fun olderBackupWithoutStyleKeepsTheCurrentChoice() {
        settings.uiStyle = SettingsHelper.UI_STYLE_COUI
        settings.importFromJson(buildJsonObject { put("surface_effect", SettingsHelper.SURFACE_EFFECT_GLASS) })
        assertEquals(SettingsHelper.UI_STYLE_COUI, settings.uiStyle)
        assertEquals(SettingsHelper.SURFACE_EFFECT_GLASS, settings.surfaceEffect)
    }
}
