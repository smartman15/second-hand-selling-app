package com.example.mtsaol.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.mtsaol.ui.components.AppBottomBar
import com.example.mtsaol.ui.navigation.BottomTab
import com.example.mtsaol.ui.screens.activity.MyActivityScreen
import com.example.mtsaol.ui.screens.explore.ExploreScreen
import com.example.mtsaol.ui.screens.home.HomeScreen
import com.example.mtsaol.ui.screens.profile.ProfileScreen
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenSearch: () -> Unit,
    onOpenItemDetail: (String) -> Unit,
    onOpenPostItem: (String?) -> Unit,
    onOpenOrderDetail: (String) -> Unit,
    onOpenPayment: (String) -> Unit,
    onOpenReviews: (String) -> Unit = {},
    onLoggedOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(BottomTab.HOME) }

    Scaffold(
        bottomBar = {
            AppBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    if (tab == BottomTab.POST) {
                        onOpenPostItem(null)
                    } else {
                        selectedTab = tab
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                BottomTab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenSearch = onOpenSearch,
                        onSelectCategory = { category ->
                            viewModel.setCategoryFilter(category)
                            selectedTab = BottomTab.EXPLORE
                        },
                        onSeeAllExplore = {
                            viewModel.setCategoryFilter("All")
                            selectedTab = BottomTab.EXPLORE
                        },
                        onSelectItem = onOpenItemDetail
                    )
                }
                BottomTab.EXPLORE -> {
                    ExploreScreen(
                        viewModel = viewModel,
                        onSelectItem = onOpenItemDetail
                    )
                }
                BottomTab.POST -> Unit
                BottomTab.ACTIVITY -> {
                    MyActivityScreen(
                        viewModel = viewModel,
                        onOpenOrderDetail = onOpenOrderDetail,
                        onOpenPayment = onOpenPayment
                    )
                }
                BottomTab.PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onSelectItem = onOpenItemDetail,
                        onEditItem = { itemId -> onOpenPostItem(itemId) },
                        onPostNewItem = { onOpenPostItem(null) },
                        onOpenReviews = onOpenReviews,
                        onLogout = onLoggedOut
                    )
                }
            }
        }
    }
}