package nl.jelle.radiomuziek.ui.help

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import nl.jelle.radiomuziek.R

/**
 * Representeert een help-onderwerp in de gids van de applicatie.
 */
data class HelpTopic(
    val id: String,
    val titleResId: Int,
    val summaryResId: Int,
    val descriptionResId: Int,
    val icon: ImageVector
)

/**
 * Volledige handleiding en veelgestelde vragen voor Radio en Muziek (Fase F13).
 * Sluit de functionele 1:1 met Audials Play af.
 */
object HelpContent {

    val topics: List<HelpTopic> = listOf(
        HelpTopic(
            id = "radio",
            titleResId = R.string.help_topic_radio_title,
            summaryResId = R.string.help_topic_radio_summary,
            descriptionResId = R.string.help_topic_radio_desc,
            icon = Icons.Default.Radio
        ),
        HelpTopic(
            id = "custom_stations",
            titleResId = R.string.help_topic_custom_stations_title,
            summaryResId = R.string.help_topic_custom_stations_summary,
            descriptionResId = R.string.help_topic_custom_stations_desc,
            icon = Icons.Default.AddCircleOutline
        ),
        HelpTopic(
            id = "recording",
            titleResId = R.string.help_topic_recording_title,
            summaryResId = R.string.help_topic_recording_summary,
            descriptionResId = R.string.help_topic_recording_desc,
            icon = Icons.Default.FiberManualRecord
        ),
        HelpTopic(
            id = "mass_recording",
            titleResId = R.string.help_topic_mass_recording_title,
            summaryResId = R.string.help_topic_mass_recording_summary,
            descriptionResId = R.string.help_topic_mass_recording_desc,
            icon = Icons.Default.Layers
        ),
        HelpTopic(
            id = "wishlist",
            titleResId = R.string.help_topic_wishlist_title,
            summaryResId = R.string.help_topic_wishlist_summary,
            descriptionResId = R.string.help_topic_wishlist_desc,
            icon = Icons.Default.AutoAwesome
        ),
        HelpTopic(
            id = "guide_alarm",
            titleResId = R.string.help_topic_guide_alarm_title,
            summaryResId = R.string.help_topic_guide_alarm_summary,
            descriptionResId = R.string.help_topic_guide_alarm_desc,
            icon = Icons.Default.Alarm
        ),
        HelpTopic(
            id = "widgets",
            titleResId = R.string.help_topic_widgets_title,
            summaryResId = R.string.help_topic_widgets_summary,
            descriptionResId = R.string.help_topic_widgets_desc,
            icon = Icons.Default.Widgets
        ),
        HelpTopic(
            id = "equalizer",
            titleResId = R.string.help_topic_equalizer_title,
            summaryResId = R.string.help_topic_equalizer_summary,
            descriptionResId = R.string.help_topic_equalizer_desc,
            icon = Icons.Default.Equalizer
        ),
        HelpTopic(
            id = "sharing",
            titleResId = R.string.help_topic_sharing_title,
            summaryResId = R.string.help_topic_sharing_summary,
            descriptionResId = R.string.help_topic_sharing_desc,
            icon = Icons.Default.Share
        ),
        HelpTopic(
            id = "battery",
            titleResId = R.string.help_topic_battery_title,
            summaryResId = R.string.help_topic_battery_summary,
            descriptionResId = R.string.help_topic_battery_desc,
            icon = Icons.Default.BatteryChargingFull
        ),
        HelpTopic(
            id = "privacy",
            titleResId = R.string.help_topic_privacy_title,
            summaryResId = R.string.help_topic_privacy_summary,
            descriptionResId = R.string.help_topic_privacy_desc,
            icon = Icons.Default.Security
        )
    )
}
