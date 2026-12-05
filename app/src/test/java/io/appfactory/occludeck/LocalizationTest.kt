package io.appfactory.occludeck

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.occludeck.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val enSettings = enContext.getString(R.string.nav_settings)
        val enOccPrompt = enContext.getString(R.string.card_occlusion_default_prompt)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val showAnswer = localized.getString(R.string.study_btn_show_answer)
            val studyDue = localized.getString(R.string.desk_study_due_cards, 5)
            val avgStab = localized.getString(R.string.stats_decimal_days_suffix, "4.2")
            val occPrompt = localized.getString(R.string.card_occlusion_default_prompt)
            val occLabel = localized.getString(R.string.card_occlusion_default_label)
            val expectedCount = String.format(Locale.forLanguageTag(locale.languageTag), "%d", 5)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertFalse("Blank study_btn_show_answer for ${locale.languageTag}", showAnswer.isBlank())
            assertFalse("Blank occLabel for ${locale.languageTag}", occLabel.isBlank())
            assertTrue("Missing 4.2 in stats_decimal_days_suffix for ${locale.languageTag}", avgStab.contains("4.2"))
            assertTrue(
                "Missing formatted count in desk_study_due_cards for ${locale.languageTag}",
                studyDue.contains(expectedCount),
            )
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
            assertNotEquals(
                "Untranslated card_occlusion_default_prompt for ${locale.languageTag}",
                enOccPrompt,
                occPrompt,
            )
        }
    }
}
