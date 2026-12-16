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

import com.example.jetcaster.core.player.MockEpisodePlayer
import com.example.jetcaster.core.player.model.PlayerEpisode
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueViewModelTest {

    @Test
    fun onPlayEpisode_whilePlaying_resetsElapsedTimeRestartsTimerAndRemovesFromQueue() {
        val testDispatcher = StandardTestDispatcher()
        val episodePlayer = MockEpisodePlayer(testDispatcher)
        val firstEpisode = PlayerEpisode(
            uri = "episode-1",
            title = "First Episode",
            duration = Duration.ofSeconds(10),
        )
        val secondEpisode = PlayerEpisode(
            uri = "episode-2",
            title = "Second Episode",
            duration = Duration.ofSeconds(30),
        )
        episodePlayer.currentEpisode = firstEpisode
        episodePlayer.addToQueue(firstEpisode)
        episodePlayer.addToQueue(secondEpisode)
        episodePlayer.play()
        testDispatcher.scheduler.advanceTimeBy(4_001)
        assertEquals(Duration.ofSeconds(4), episodePlayer.playerState.value.timeElapsed)
        assertTrue(episodePlayer.playerState.value.isPlaying)

        val viewModel = QueueViewModel(episodePlayer)
        viewModel.onPlayEpisode(secondEpisode)
        testDispatcher.scheduler.runCurrent()

        assertEquals(secondEpisode, episodePlayer.currentEpisode)
        assertEquals(Duration.ZERO, episodePlayer.playerState.value.timeElapsed)
        assertTrue(episodePlayer.playerState.value.isPlaying)
        assertEquals(listOf(firstEpisode), episodePlayer.playerState.value.queue)

        // Advance past firstEpisode's remaining 6s (total 15s < secondEpisode's 30s):
        // timerJob must reflect secondEpisode's 30s duration rather than finishing early.
        testDispatcher.scheduler.advanceTimeBy(15_001)
        assertEquals(secondEpisode, episodePlayer.currentEpisode)
        assertEquals(Duration.ofSeconds(15), episodePlayer.playerState.value.timeElapsed)

        // Finish secondEpisode (remaining 15s): secondEpisode must not replay again.
        testDispatcher.scheduler.advanceTimeBy(15_001)
        assertEquals(firstEpisode, episodePlayer.currentEpisode)
        assertFalse(secondEpisode in episodePlayer.playerState.value.queue)
        episodePlayer.stop()
    }

    @Test
    fun onPlayEpisode_whilePausedMidEpisode_resetsElapsedTimeAndStartsPlaying() {
        val testDispatcher = StandardTestDispatcher()
        val episodePlayer = MockEpisodePlayer(testDispatcher)
        val firstEpisode = PlayerEpisode(
            uri = "episode-1",
            title = "First Episode",
            duration = Duration.ofSeconds(10),
        )
        val secondEpisode = PlayerEpisode(
            uri = "episode-2",
            title = "Second Episode",
            duration = Duration.ofSeconds(30),
        )
        episodePlayer.currentEpisode = firstEpisode
        episodePlayer.addToQueue(secondEpisode)
        episodePlayer.play()
        testDispatcher.scheduler.advanceTimeBy(4_001)
        episodePlayer.pause()
        testDispatcher.scheduler.runCurrent()
        assertEquals(Duration.ofSeconds(4), episodePlayer.playerState.value.timeElapsed)
        assertFalse(episodePlayer.playerState.value.isPlaying)

        val viewModel = QueueViewModel(episodePlayer)
        viewModel.onPlayEpisode(secondEpisode)
        testDispatcher.scheduler.runCurrent()

        assertEquals(secondEpisode, episodePlayer.currentEpisode)
        assertEquals(Duration.ZERO, episodePlayer.playerState.value.timeElapsed)
        assertTrue(episodePlayer.playerState.value.isPlaying)
        assertEquals(listOf(firstEpisode), episodePlayer.playerState.value.queue)
        episodePlayer.stop()
    }
}
