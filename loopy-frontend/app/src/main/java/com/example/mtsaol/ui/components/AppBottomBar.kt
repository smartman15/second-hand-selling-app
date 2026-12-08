package com.example.mtsaol.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.ui.navigation.BottomTab
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.ActiveMode

@Composable
fun AppBottomBar(
    selectedTab: BottomTab,
    activeMode: ActiveMode = ActiveMode.BUYER,
    onSelectTab: (BottomTab) -> Unit
) {
    val visibleTabs = if (activeMode == ActiveMode.OWNER) {
        listOf(BottomTab.HOME, BottomTab.MY_LISTINGS, BottomTab.POST, BottomTab.ACTIVITY, BottomTab.PROFILE)
    } else {
        listOf(BottomTab.HOME, BottomTab.EXPLORE, BottomTab.ACTIVITY, BottomTab.PROFILE)
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = selectedTab == tab

                if (tab == BottomTab.POST) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LoopyDarkTeal,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .offset(y = (-10).dp)
                            .size(52.dp)
                            .clickable { onSelectTab(tab) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Post Item",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                } else {
                    val displayLabel = if (tab == BottomTab.ACTIVITY) "Orders" else tab.label
                    val iconTint = if (isSelected) LoopyDarkTeal else LoopyTextMuted

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (tab == BottomTab.EXPLORE) {
                            ExploreCompassIcon(
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            val iconVector = when (tab) {
                                BottomTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                                BottomTab.MY_LISTINGS -> if (isSelected) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Outlined.List
                                BottomTab.ACTIVITY -> Icons.Outlined.DateRange
                                BottomTab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                                else -> Icons.Outlined.Home
                            }
                            Icon(
                                imageVector = iconVector,
                                contentDescription = displayLabel,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = displayLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = iconTint
                        )
                    }
                }
            }
        }
    }
}