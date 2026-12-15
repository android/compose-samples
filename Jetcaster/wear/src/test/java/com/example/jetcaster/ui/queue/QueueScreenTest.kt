/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.jetcaster.ui.queue

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.jetcaster.core.player.MockEpisodePlayer
import com.example.jetcaster.core.player.model.PlayerEpisode
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QueueScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun clickingQueuedEpisode_playsClickedEpisodeAndNotifiesCallback() {
        val episodePlayer = MockEpisodePlayer(Dispatchers.Unconfined)
        val firstEpisode = PlayerEpisode(
            uri = "episode-1",
            title = "First Episode",
            duration = Duration.ofMinutes(10),
        )
        val secondEpisode = PlayerEpisode(
            uri = "episode-2",
            title = "Second Episode",
            duration = Duration.ofMinutes(15),
        )
        episodePlayer.currentEpisode = firstEpisode
        episodePlayer.addToQueue(firstEpisode)
        episodePlayer.addToQueue(secondEpisode)

        val viewModel = QueueViewModel(episodePlayer)
        var clickedEpisode: PlayerEpisode? = null

        composeTestRule.setContent {
            QueueScreen(
                onPlayButtonClick = {},
                onEpisodeItemClick = { clickedEpisode = it },
                onDismiss = {},
                queueViewModel = viewModel,
            )
        }

        composeTestRule.onNodeWithText("Second Episode").performClick()

        assertEquals(secondEpisode, episodePlayer.currentEpisode)
        assertEquals(secondEpisode, clickedEpisode)
        episodePlayer.stop()
    }
}
