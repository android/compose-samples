/*
 * Copyright 2020 The Android Open Source Project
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

package com.example.jetnews.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.NavKey
import androidx.window.core.layout.WindowSizeClass
import com.example.jetnews.data.AppContainer
import com.example.jetnews.ui.components.AppNavRail
import com.example.jetnews.ui.home.HomeKey
import com.example.jetnews.ui.interests.InterestsKey
import com.example.jetnews.ui.navigation.NAVIGATION_ITEMS
import com.example.jetnews.ui.navigation.Navigator
import com.example.jetnews.ui.navigation.PopUpTo
import com.example.jetnews.ui.navigation.rememberNavigationState
import com.example.jetnews.ui.theme.JetnewsTheme
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.scenecore.scene
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch

@Composable
fun JetnewsApp(appContainer: AppContainer, isBackEnabled: Boolean, initialBackStack: List<NavKey>) {

    val navigationState = rememberNavigationState(
        primaryTopLevelKey = HomeKey,
        topLevelKeys = setOf(HomeKey, InterestsKey),
        initialBackStack = initialBackStack,
    )

    val navigator = remember(navigationState) { Navigator(navigationState) }

    val coroutineScope = rememberCoroutineScope()

    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isExpandedScreen = remember(windowSizeClass) {
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    }

    // On Android XR devices (headsets and wired glasses), request Full Space to enable spatial UI
    val xrSession = LocalSession.current
    LaunchedEffect(xrSession) {
        xrSession?.scene?.requestFullSpace()
    }

    JetnewsTheme {
        val sizeAwareDrawerState = rememberSizeAwareDrawerState(isExpandedScreen)

        ModalNavigationDrawer(
            drawerContent = {
                AppDrawer(
                    drawerState = sizeAwareDrawerState,
                    currentTopLevelKey = navigationState.topLevelKey,
                    navigate = { navKey -> navigator.navigate(navKey, PopUpTo(navKey)) },
                    navigationItems = NAVIGATION_ITEMS,
                    closeDrawer = { coroutineScope.launch { sizeAwareDrawerState.close() } },
                )
            },
            drawerState = sizeAwareDrawerState,
            // Only enable opening the drawer via gestures if the screen is not expanded
            gesturesEnabled = !isExpandedScreen,
        ) {
            val isSpatialUiEnabled = LocalSpatialCapabilities.current.isSpatialUiEnabled
            if (isSpatialUiEnabled) {
                // In spatial environments (e.g. Android XR headsets), provide the navigation rail as an Orbiter
                // attached to the main window/panel so that users can navigate comfortably.
                Orbiter(
                    position = OrbiterPosition.TopStart(),
                ) {
                    AppNavRail(
                        currentTopLevelKey = navigationState.topLevelKey,
                        navigationItems = NAVIGATION_ITEMS,
                        navigate = { navKey -> navigator.navigate(navKey) },
                    )
                }
                JetnewsNavDisplay(
                    navigationState = navigationState,
                    navigator = navigator,
                    appContainer = appContainer,
                    onBack = navigator::goUp,
                    isExpandedScreen = isExpandedScreen,
                    isBackEnabled = isBackEnabled,
                    openDrawer = { coroutineScope.launch { sizeAwareDrawerState.open() } },
                )
            } else {
                Row {
                    if (isExpandedScreen) {
                        AppNavRail(
                            currentTopLevelKey = navigationState.topLevelKey,
                            navigationItems = NAVIGATION_ITEMS,
                            navigate = { navKey -> navigator.navigate(navKey) },
                        )
                    }
                    JetnewsNavDisplay(
                        navigationState = navigationState,
                        navigator = navigator,
                        appContainer = appContainer,
                        onBack = navigator::goUp,
                        isExpandedScreen = isExpandedScreen,
                        isBackEnabled = isBackEnabled,
                        openDrawer = { coroutineScope.launch { sizeAwareDrawerState.open() } },
                    )
                }
            }
        }
    }
}

/**
 * Determine the drawer state to pass to the modal drawer.
 */
@Composable
private fun rememberSizeAwareDrawerState(isExpandedScreen: Boolean): DrawerState {
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    return if (!isExpandedScreen) {
        // If we want to allow showing the drawer, we use a real, remembered drawer
        // state defined above
        drawerState
    } else {
        // If we don't want to allow the drawer to be shown, we provide a drawer state
        // that is locked closed. This is intentionally not remembered, because we
        // don't want to keep track of any changes and always keep it closed
        DrawerState(DrawerValue.Closed)
    }
}
