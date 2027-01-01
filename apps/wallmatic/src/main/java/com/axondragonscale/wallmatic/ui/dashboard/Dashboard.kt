package com.axondragonscale.wallmatic.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.axondragonscale.wallmatic.ui.Route
import com.axondragonscale.wallmatic.ui.bottombar.Tab
import com.axondragonscale.wallmatic.ui.component.Masthead
import com.axondragonscale.wallmatic.ui.component.WallmaticTabBar
import com.axondragonscale.wallmatic.ui.home.Home
import com.axondragonscale.wallmatic.ui.library.Library
import com.axondragonscale.wallmatic.ui.settings.Settings
import com.axondragonscale.wallmatic.ui.theme.wallmatic
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 23/06/24
 */

@Composable
fun Dashboard(
    modifier: Modifier = Modifier,
    tab: Tab,
    onNavigate: (Route) -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = tab.ordinal,
        pageCount = { Tab.entries.size },
    )
    val scope = rememberCoroutineScope()
    val activeTab = Tab.entries[pagerState.currentPage]
    var createAlbumRequest by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.wallmatic.paper)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            ),
    ) {
        Masthead(section = activeTab.label)

        HorizontalPager(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = pagerState,
        ) { position ->
            when (Tab.entries[position]) {
                Tab.Home -> Home(
                    onNavigate = onNavigate,
                    onNavigateToLibrary = {
                        createAlbumRequest = true
                        scope.launch { pagerState.animateScrollToPage(Tab.Library.ordinal) }
                    },
                )
                Tab.Library -> Library(
                    onNavigate = onNavigate,
                    openCreateAlbumDialog = createAlbumRequest,
                    onOpenCreateAlbumDialogHandled = { createAlbumRequest = false },
                )
                Tab.Settings -> Settings(onNavigate = onNavigate)
            }
        }

        WallmaticTabBar(
            active = activeTab,
            onSelect = { selected ->
                scope.launch { pagerState.animateScrollToPage(selected.ordinal) }
            },
        )
    }
}
