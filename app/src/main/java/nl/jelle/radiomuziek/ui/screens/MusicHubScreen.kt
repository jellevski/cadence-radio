package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.ytmusic.YtTrack

/**
 * Bundelt de twee muziekbronnen onder één navigatie-icoon: de lokale bibliotheek
 * (MusicScreen) en YouTube Music (YtMusicScreen). Zo blijft de navigatiebalk
 * ongewijzigd en is de online-bron toch direct vindbaar.
 *
 * [initialTab] bepaalt welk tabblad actief is bij het openen (0 = Lokaal,
 * 1 = YouTube Music); gebruikt door Home om direct naar YouTube Music te
 * navigeren zonder dat de gebruiker zelf moet schakelen.
 */
@UnstableApi
@Composable
fun MusicHubScreen(
    viewModel: MainViewModel,
    onEditTrack: (Track) -> Unit = {},
    onOpenNowPlaying: () -> Unit = {},
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedSource by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    val labels = listOf(stringResource(R.string.music_source_local), "YouTube Music")

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            space = 0.dp
        ) {
            labels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedSource == index,
                    onClick = { selectedSource = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        when (selectedSource) {
            0 -> MusicScreen(
                viewModel = viewModel,
                onEditTrack = onEditTrack,
                modifier = Modifier.weight(1f)
            )

            else -> YtMusicScreen(
                viewModel = viewModel,
                onPlayTrack = { track: YtTrack, queue: List<YtTrack> ->
                    viewModel.playYtTrack(track, queue)
                    onOpenNowPlaying()
                },
                onOpenNowPlaying = onOpenNowPlaying,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
