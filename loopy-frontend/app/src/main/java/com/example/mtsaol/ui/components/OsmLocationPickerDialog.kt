package com.example.mtsaol.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.mtsaol.BuildConfig
import com.example.mtsaol.data.remote.NetworkModule
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.data.remote.PlaceAutocompleteItemDto
import com.example.mtsaol.data.remote.safeApiCall
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun OsmLocationPickerDialog(
    title: String,
    initialLatitude: Double = -6.2088,
    initialLongitude: Double = 106.8456,
    initialAddress: String = "",
    readOnly: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (address: String, latitude: Double, longitude: Double) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(lifecycleOwner, mapViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceAutocompleteItemDto>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var selectedLat by remember { mutableDoubleStateOf(initialLatitude) }
    var selectedLon by remember { mutableDoubleStateOf(initialLongitude) }
    var selectedAddress by remember { mutableStateOf(initialAddress) }
    var isReverseGeocoding by remember { mutableStateOf(false) }
    var markerRef by remember { mutableStateOf<Marker?>(null) }

    LaunchedEffect(selectedLat, selectedLon) {
        isReverseGeocoding = true
        val geoRes = safeApiCall {
            NetworkModule.apiService.reverseGeocode(selectedLat, selectedLon)
        }
        isReverseGeocoding = false
        if (geoRes is NetworkResult.Success) {
            val resolved = geoRes.data.formattedAddress?.takeIf { it.isNotBlank() }
            if (resolved != null) {
                selectedAddress = resolved
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyTextDark
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari lokasi (Nominatim)...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (searchQuery.trim().length < 2) return@Button
                            isSearching = true
                            searchError = null
                            scope.launch {
                                val res = safeApiCall {
                                    NetworkModule.apiService.searchPlaces(searchQuery.trim())
                                }
                                isSearching = false
                                when (res) {
                                    is NetworkResult.Success -> {
                                        searchResults = res.data
                                        if (res.data.isEmpty()) {
                                            searchError = "Lokasi tidak ditemukan."
                                        }
                                    }
                                    is NetworkResult.Error -> {
                                        searchError = res.message
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal)
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.height(16.dp)
                            )
                        } else {
                            Text("Cari", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                if (!searchError.isNullOrBlank()) {
                    Text(searchError!!, color = LoopyRedText, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }

                if (searchResults.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .padding(top = 6.dp)
                    ) {
                        items(searchResults) { place ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val label = place.description?.takeIf { it.isNotBlank() }
                                            ?: place.mainText?.takeIf { it.isNotBlank() }
                                            ?: "Lokasi Terpilih"
                                        searchResults = emptyList()
                                        if (!place.placeId.isNullOrBlank()) {
                                            scope.launch {
                                                isReverseGeocoding = true
                                                searchError = null
                                                val detailRes = safeApiCall {
                                                    NetworkModule.apiService.getPlaceDetails(place.placeId)
                                                }
                                                isReverseGeocoding = false
                                                if (detailRes is NetworkResult.Success) {
                                                    selectedLat = detailRes.data.latitude
                                                    selectedLon = detailRes.data.longitude
                                                    selectedAddress = detailRes.data.formattedAddress?.takeIf { it.isNotBlank() } ?: label
                                                } else {
                                                    searchError = "Gagal mengambil detail koordinat lokasi."
                                                }
                                            }
                                        } else {
                                            searchError = "placeId tidak tersedia untuk lokasi ini."
                                        }
                                    }
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = place.mainText?.takeIf { it.isNotBlank() } ?: place.description.orEmpty(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoopyTextDark
                                )
                                if (!place.secondaryText.isNullOrBlank()) {
                                    Text(
                                        text = place.secondaryText,
                                        fontSize = 11.sp,
                                        color = LoopyTextMuted
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            val prefs = ctx.getSharedPreferences("osmdroid_prefs", android.content.Context.MODE_PRIVATE)
                            val osmConfig = Configuration.getInstance()
                            osmConfig.load(ctx, prefs)
                            osmConfig.userAgentValue = "LoopyAndroid/1.0 (${ctx.packageName})"
                            osmConfig.additionalHttpRequestProperties.remove("Cache-Control")
                            osmConfig.additionalHttpRequestProperties.remove("Pragma")

                            // Bersihkan cache tile OSM lama sekali agar PNG "Access Blocked" tidak muncul lagi
                            if (!prefs.getBoolean("tile_cache_cleared_maptiler_v1", false)) {
                                osmConfig.osmdroidTileCache?.let { cacheDir ->
                                    if (cacheDir.exists()) {
                                        cacheDir.deleteRecursively()
                                        cacheDir.mkdirs()
                                    }
                                }
                                prefs.edit().putBoolean("tile_cache_cleared_maptiler_v1", true).apply()
                            }

                            val mapTilerSource = object : OnlineTileSourceBase(
                                "MapTilerStreetsV4",
                                0,
                                20,
                                256,
                                ".png",
                                arrayOf("https://api.maptiler.com/maps/streets-v4/256/")
                            ) {
                                override fun getTileURLString(pMapTileIndex: Long): String {
                                    val z = MapTileIndex.getZoom(pMapTileIndex)
                                    val x = MapTileIndex.getX(pMapTileIndex)
                                    val y = MapTileIndex.getY(pMapTileIndex)
                                    return "${baseUrl}$z/$x/$y.png?key=${BuildConfig.MAPTILER_API_KEY}"
                                }
                            }

                            osmConfig.isDebugMode = false
                            osmConfig.isDebugMapView = false
                            osmConfig.isDebugTileProviders = false
                            osmConfig.isDebugMapTileDownloader = false

                            MapView(ctx).apply {
                                setTileSource(mapTilerSource)
                                setMultiTouchControls(true)
                                setUseDataConnection(true)
                                controller.setZoom(15.0)
                                val startPoint = GeoPoint(selectedLat, selectedLon)
                                controller.setCenter(startPoint)

                                val marker = Marker(this).apply {
                                    position = startPoint
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    this.title = selectedAddress
                                }
                                overlays.add(marker)
                                markerRef = marker

                                val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                        if (readOnly) return false
                                        android.util.Log.d(
                                            "LoopyOsmDiag",
                                            "TapEvent init=($initialLatitude,$initialLongitude) tap=(${p.latitude},${p.longitude})"
                                        )
                                        selectedLat = p.latitude
                                        selectedLon = p.longitude
                                        selectedAddress = ""
                                        android.util.Log.d(
                                            "LoopyOsmDiag",
                                            "AfterTap selected=($selectedLat,$selectedLon)"
                                        )
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint): Boolean = false
                                })
                                overlays.add(eventsOverlay)

                                onResume()
                                mapViewRef = this
                            }
                        },
                        onRelease = { mapView ->
                            mapView.onPause()
                            mapView.onDetach()
                            markerRef = null
                            mapViewRef = null
                        },
                        update = { mapView ->
                            val point = GeoPoint(selectedLat, selectedLon)
                            mapView.controller.setCenter(point)
                            markerRef?.apply {
                                position = point
                                this.title = selectedAddress
                            }
                            android.util.Log.d(
                                "LoopyOsmDiag",
                                "MapUpdate marker=(${markerRef?.position?.latitude},${markerRef?.position?.longitude}) selected=($selectedLat,$selectedLon)"
                            )
                            mapView.invalidate()
                        },
                        modifier = Modifier.matchParentSize()
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "© MapTiler © OpenStreetMap contributors",
                            fontSize = 9.sp,
                            color = LoopyTextDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = LoopyDarkTeal
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReverseGeocoding) "Mencari nama lokasi..." else selectedAddress.ifBlank { "Alamat lokasi belum tersedia" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTextDark
                        )
                        Text(
                            text = "Koordinat: ${"%.5f".format(selectedLat)}, ${"%.5f".format(selectedLon)}",
                            fontSize = 11.sp,
                            color = LoopyTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            android.util.Log.d(
                                "LoopyOsmDiag",
                                "ConfirmLocation selected=($selectedLat,$selectedLon) addr=$selectedAddress"
                            )
                            onConfirm(selectedAddress, selectedLat, selectedLon)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pilih Lokasi", color = Color.White)
                    }
                }
            }
        }
    }
}
