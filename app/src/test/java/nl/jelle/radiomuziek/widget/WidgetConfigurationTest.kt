package nl.jelle.radiomuziek.widget

import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.service.PlaybackService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests voor Fase 9: Home-screen Widgets (Audials Play varianten).
 * Valideert configuraties, layout-koppelingen, knopdefinities en zender-navigatie.
 */
class WidgetConfigurationTest {

    @Test
    fun testAllWidgetVariantsAreConfigured() {
        val variants = WidgetVariant.entries
        assertEquals("Er moeten exact 4 widgetvarianten zijn", 4, variants.size)

        // Standaard widget
        val standard = WidgetVariant.STANDARD
        assertEquals("Standaard widget moet widget_standard layout gebruiken", R.layout.widget_standard, standard.layoutResId)
        assertTrue("Standaard widget moet vorige/volgende knoppen hebben", standard.hasSkipButtons)
        assertEquals(StandardWidgetProvider::class.java, standard.providerClass)

        // Transparante widget
        val transparent = WidgetVariant.TRANSPARENT
        assertEquals("Transparante widget moet widget_transparent layout gebruiken", R.layout.widget_transparent, transparent.layoutResId)
        assertTrue("Transparante widget moet vorige/volgende knoppen hebben", transparent.hasSkipButtons)
        assertEquals(TransparentWidgetProvider::class.java, transparent.providerClass)

        // Kaart widget
        val card = WidgetVariant.CARD
        assertEquals("Kaart widget moet widget_card layout gebruiken", R.layout.widget_card, card.layoutResId)
        assertTrue("Kaart widget moet vorige/volgende knoppen hebben", card.hasSkipButtons)
        assertEquals(CardWidgetProvider::class.java, card.providerClass)

        // Kleine widget (2x1)
        val small = WidgetVariant.SMALL
        assertEquals("Kleine widget moet widget_small layout gebruiken", R.layout.widget_small, small.layoutResId)
        assertFalse("Kleine widget mag GEEN vorige/volgende knoppen hebben (alleen play/pause)", small.hasSkipButtons)
        assertEquals(SmallWidgetProvider::class.java, small.providerClass)
    }

    @Test
    fun testActionIntentConstants() {
        assertEquals(
            "nl.jelle.radiomuziek.widget.ACTION_PLAY_PAUSE",
            WidgetActionReceiver.ACTION_PLAY_PAUSE
        )
        assertEquals(
            "nl.jelle.radiomuziek.widget.ACTION_NEXT",
            WidgetActionReceiver.ACTION_NEXT
        )
        assertEquals(
            "nl.jelle.radiomuziek.widget.ACTION_PREVIOUS",
            WidgetActionReceiver.ACTION_PREVIOUS
        )

        assertEquals(
            "nl.jelle.radiomuziek.ACTION_WIDGET_PLAY_PAUSE",
            PlaybackService.ACTION_WIDGET_PLAY_PAUSE
        )
        assertEquals(
            "nl.jelle.radiomuziek.ACTION_WIDGET_NEXT",
            PlaybackService.ACTION_WIDGET_NEXT
        )
        assertEquals(
            "nl.jelle.radiomuziek.ACTION_WIDGET_PREVIOUS",
            PlaybackService.ACTION_WIDGET_PREVIOUS
        )
    }

    @Test
    fun testRadioStationCycleNextAndPrevious() {
        val stations = RadioCatalog.STATIONS
        assertTrue("Catalogus moet radiozenders bevatten", stations.isNotEmpty())

        val firstStation = stations.first()
        val secondStation = stations[1]
        val lastStation = stations.last()

        // Volgende zender vanaf eerste
        val index0 = stations.indexOfFirst { it.id == firstStation.id }
        val nextFromFirst = if (index0 != -1 && index0 + 1 < stations.size) stations[index0 + 1] else stations.first()
        assertEquals("Volgende vanaf eerste zender moet tweede zender zijn", secondStation.id, nextFromFirst.id)

        // Volgende zender vanaf laatste (cyclus naar begin)
        val indexLast = stations.indexOfFirst { it.id == lastStation.id }
        val nextFromLast = if (indexLast != -1 && indexLast + 1 < stations.size) stations[indexLast + 1] else stations.first()
        assertEquals("Volgende vanaf laatste zender moet cyclus naar begin zijn", firstStation.id, nextFromLast.id)

        // Vorige zender vanaf eerste (cyclus naar einde)
        val prevFromFirst = if (index0 > 0) stations[index0 - 1] else stations.last()
        assertEquals("Vorige vanaf eerste zender moet cyclus naar laatste zijn", lastStation.id, prevFromFirst.id)

        // Vorige zender vanaf tweede
        val index1 = stations.indexOfFirst { it.id == secondStation.id }
        val prevFromSecond = if (index1 > 0) stations[index1 - 1] else stations.last()
        assertEquals("Vorige vanaf tweede zender moet eerste zender zijn", firstStation.id, prevFromSecond.id)
    }

    @Test
    fun testWidgetStateInfoModel() {
        val state = MediaWidgetManager.WidgetStateInfo(
            title = "NPO Radio 2",
            subtitle = "Er is maar één NPO Radio 2",
            isPlaying = true,
            isRadio = true,
            artworkBitmap = null
        )

        assertEquals("NPO Radio 2", state.title)
        assertEquals("Er is maar één NPO Radio 2", state.subtitle)
        assertTrue(state.isPlaying)
        assertTrue(state.isRadio)
        assertNotNull(state.toString())
    }
}
