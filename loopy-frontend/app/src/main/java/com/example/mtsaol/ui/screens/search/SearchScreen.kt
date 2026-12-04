package com.example.mtsaol.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectItem: (String) -> Unit
) {
    val items by viewModel.items.collectAsState()
    var searchText by remember { mutableStateOf("") }

    val recentSearches = remember {
        mutableStateListOf(
            "Sony Alpha A7",
            "MacBook Pro M2",
            "Eiger Carrier",
            "GoPro Hero 12",
            "Tenda Camping"
        )
    }

    // Saran autocomplete dinamis berdasarkan apa yang diketik user
    val keywordSuggestions = remember(searchText, items) {
        val raw = searchText.trim()
        if (raw.isEmpty()) {
            emptyList()
        } else {
            val q = raw.lowercase()
            val presetMap = mapOf(
                "adidas" to listOf("adidas sepatu", "adidas jacket", "adidas tas olahraga", "adidas running shoes"),
                "nike" to listOf("nike sepatu lari", "nike jacket", "nike air jordan"),
                "sony" to listOf("sony alpha a7", "sony a7c kit", "sony lensa 50mm", "sony xm5"),
                "fujifilm" to listOf("fujifilm x-t30 ii", "fujifilm x100v", "fujifilm lensa kit"),
                "camera" to listOf("camera mirrorless", "camera lensa", "camera tripod", "camera action"),
                "macbook" to listOf("macbook air m4", "macbook pro m2", "macbook charger"),
                "tenda" to listOf("tenda camping", "tenda dome 4 orang", "tenda ultralight"),
                "eiger" to listOf("eiger carrier 60l", "eiger jacket gunung", "eiger tenda")
            )
            val matchedPreset = presetMap.entries.firstOrNull { (key, _) ->
                q.startsWith(key) || key.startsWith(q)
            }?.value

            val fromCatalog = items
                .filter { it.title.lowercase().contains(q) || it.category.lowercase().contains(q) }
                .map { it.title.lowercase() }

            val dynamicSuffixes = listOf(
                "$q pro",
                "$q kit",
                "$q jacket",
                "$q sepatu",
                "$q rental harian"
            )

            (matchedPreset.orEmpty() + fromCatalog + dynamicSuffixes)
                .distinct()
                .filter { it != q }
                .take(5)
        }
    }

    val matchingItems = remember(items, searchText) {
        val q = searchText.trim().lowercase()
        if (q.isEmpty()) items else items.filter {
            it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.location.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Search Input Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = LoopyDarkTeal
                    )
                }

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text("Search items in Loopy...", fontSize = 14.sp, color = LoopyTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchText.isNotBlank() && !recentSearches.contains(searchText.trim())) {
                                recentSearches.add(0, searchText.trim())
                            }
                            onSubmitSearch(searchText)
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (searchText.isNotEmpty()) {
                    IconButton(onClick = { searchText = "" }) {
                        Icon(Icons.Outlined.Clear, contentDescription = "Clear", tint = LoopyTextMuted)
                    }
                }
            }
        }

        // Dropdown Autocomplete Kata Kunci Terkait saat sedang mengetik
        if (keywordSuggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    keywordSuggestions.forEachIndexed { idx, suggestion ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    searchText = suggestion
                                    if (!recentSearches.contains(suggestion)) {
                                        recentSearches.add(0, suggestion)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = LoopyTealMedium,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = suggestion,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = LoopyDarkTeal
                            )
                        }
                        if (idx < keywordSuggestions.lastIndex) {
                            HorizontalDivider(color = LoopyInputBorder)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (recentSearches.isNotEmpty() && searchText.isBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent searches", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                Text(
                    text = "Clear All",
                    fontSize = 12.sp,
                    color = LoopyTextBody,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { recentSearches.clear() }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recentSearches.forEach { term ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LoopyMintSoft,
                        border = BorderStroke(1.dp, LoopyMintBorder),
                        modifier = Modifier.clickable { searchText = term }
                    ) {
                        Text(
                            text = term,
                            fontSize = 12.sp,
                            color = LoopyTextBody,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = if (searchText.isBlank()) "Popular Items" else "Matching Items (${matchingItems.size})",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(matchingItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(item.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                Text("${item.category} • ${item.location}", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                        Text(
                            text = AppRepository.formatRupiah(item.effectivePrice()),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTealMedium
                        )
                    }
                }
            }
        }
    }
}