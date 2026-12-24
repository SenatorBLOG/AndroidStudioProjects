package com.breatheonline.breathe.ui.screens

import androidx.compose.material3.AlertDialog
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.breatheonline.breathe.R
import com.breatheonline.breathe.data.models.GlobePinDto
import com.breatheonline.breathe.ui.components.GeoPoint
import com.breatheonline.breathe.ui.components.GlobeMarker
import com.breatheonline.breathe.ui.components.GlobeState
import com.breatheonline.breathe.ui.components.MeditationGlobe
import com.breatheonline.breathe.ui.icons.LucideAppIcons
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.utils.tr
import com.breatheonline.breathe.viewmodel.GlobePinsViewModel
import com.breatheonline.breathe.viewmodel.PinsStatus
import kotlinx.coroutines.launch

// ── Places tab: the website's globe with place cards ──────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpotsTab(
    colors:    AppColors,
    viewModel: GlobePinsViewModel,
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val globe = remember { GlobeState() }
    val cards = rememberLazyListState()
    var selectedId    by rememberSaveable { mutableStateOf<String?>(null) }
    var openedId      by rememberSaveable { mutableStateOf<String?>(null) }
    var choosingPlace by rememberSaveable { mutableStateOf(false) }
    var addSheet      by rememberSaveable { mutableStateOf(false) }
    var chosenPlace   by remember { mutableStateOf<GeoPoint?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val markers = remember(state.pins) {
        state.pins.map { GlobeMarker(it.id, GeoPoint(it.lat, it.lng), techColor(it.technique ?: "other")) }
    }

    fun select(pin: GlobePinDto) {
        selectedId = pin.id
        scope.launch { globe.flyTo(GeoPoint(pin.lat, pin.lng)) }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            scope.launch { snackbarHostState.showSnackbar(msg) }
            viewModel.consumeSnackbar()
        }
    }

    // A place that was just added is shown right away.
    LaunchedEffect(state.addedPinId) {
        val pin = state.pins.find { it.id == state.addedPinId } ?: return@LaunchedEffect
        cards.scrollToItem(0)
        select(pin)
        viewModel.consumeAddedPin()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MeditationGlobe(
            state         = globe,
            markers       = markers,
            selectedId    = selectedId,
            choosingPlace = choosingPlace,
            placeOpen     = openedId != null || addSheet,
            colors        = colors,
            onMarkerClick = { id ->
                selectedId = id
                val index = state.pins.indexOfFirst { it.id == id }
                if (index >= 0) scope.launch { cards.animateScrollToItem(index) }
            },
            onPlaceChosen = { place ->
                chosenPlace = place
                choosingPlace = false
                addSheet = true
            },
            modifier = Modifier.fillMaxSize().padding(top = 60.dp, bottom = 128.dp),
        )

        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TechniqueFilter(state.filterTech, colors) {
                selectedId = null
                viewModel.setFilterTech(it)
            }
            state.stats?.let { stats ->
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlobeStatBadge(tr("%1\$s spots", stats.totalPins), colors)
                    GlobeStatBadge(tr("%1\$s countries", stats.countries), colors)
                }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (choosingPlace) {
                ChoosePlaceBar(
                    colors   = colors,
                    onUseGps = { chosenPlace = null; choosingPlace = false; addSheet = true },
                    onCancel = { choosingPlace = false },
                )
            } else {
                FloatingActionButton(
                    onClick        = { choosingPlace = true },
                    containerColor = colors.primary,
                    contentColor   = colors.onPrimary,
                    modifier       = Modifier.align(Alignment.End).padding(end = 20.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.globe_add_spot))
                }
                when (val status = state.status) {
                    is PinsStatus.Loading -> SpotsMessage(colors) {
                        CircularProgressIndicator(color = colors.primary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                    is PinsStatus.Error -> SpotsMessage(colors) {
                        Text(status.message, style = MaterialTheme.typography.bodyMedium, color = colors.title, textAlign = TextAlign.Center)
                        TextButton(onClick = viewModel::loadPins) {
                            Text(stringResource(R.string.btn_retry), color = colors.primary)
                        }
                    }
                    is PinsStatus.Empty -> SpotsMessage(colors) {
                        Text(stringResource(R.string.globe_no_spots), style = MaterialTheme.typography.titleMedium, color = colors.title)
                        Text(
                            text = tr("Add the first breathing place for this technique."),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.subtitle,
                            textAlign = TextAlign.Center,
                        )
                    }
                    is PinsStatus.Success -> LazyRow(
                        state = cards,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.pins, key = { it.id }) { pin ->
                            SpotCard(pin, selected = pin.id == selectedId, colors = colors) {
                                // First tap shows the place on the globe, the next one opens it.
                                if (pin.id == selectedId) { openedId = pin.id; viewModel.loadPinDetails(pin.id) } else select(pin)
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier  = Modifier.align(Alignment.BottomCenter),
            snackbar  = { Snackbar(it) },
        )
    }

    if (addSheet) {
        ModalBottomSheet(
            onDismissRequest = { addSheet = false },
            sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor   = colors.surface,
            dragHandle       = { BottomSheetDefaults.DragHandle(color = colors.subtitle.copy(alpha = 0.4f)) },
        ) {
            AddPinSheet(
                colors   = colors,
                place    = chosenPlace,
                isAdding = state.isAddingPin,
                onAdd    = { lat, lng, city, country, title, note, technique ->
                    viewModel.createPin(lat, lng, city, country, title, note, technique)
                    addSheet = false
                },
            )
        }
    }

    state.pins.find { it.id == openedId }?.let { pin ->
        ModalBottomSheet(
            onDismissRequest = { openedId = null },
            sheetState       = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor   = colors.surface,
            dragHandle       = { BottomSheetDefaults.DragHandle(color = colors.subtitle.copy(alpha = 0.4f)) },
        ) {
            PinDetailSheet(
                pin      = pin,
                colors   = colors,
                onLike   = { viewModel.likePin(pin.id) },
                onFlyTo  = { openedId = null; select(pin) },
                onReport = { viewModel.reportPin(pin.id); openedId = null },
                onDelete = { viewModel.deletePin(pin.id); openedId = null },
            )
        }
    }
}

private fun placeName(pin: GlobePinDto): String =
    listOfNotNull(pin.city?.takeIf { it.isNotBlank() }, pin.country?.takeIf { it.isNotBlank() }).joinToString(", ")

/** Other people's places come without a title, so the city is the headline then. */
private fun headline(pin: GlobePinDto): String =
    pin.title?.takeIf { it.isNotBlank() } ?: placeName(pin).ifBlank { tr("Meditation spot") }

@Composable
private fun TechniqueFilter(selectedTech: String, colors: AppColors, onSelect: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FILTER_TECHS) { (key, label) ->
            val selected = selectedTech == key
            val tc = if (key == "all") colors.primary else techColor(key)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) tc.copy(alpha = 0.24f) else colors.surface.copy(alpha = 0.88f))
                    .border(1.dp, if (selected) tc else Color.Transparent, RoundedCornerShape(20.dp))
                    .clickable { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                if (key != "all") Icon(techIcon(key), contentDescription = null, tint = tc, modifier = Modifier.size(14.dp))
                Text(
                    text = tr(label),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colors.title else colors.subtitle,
                )
            }
        }
    }
}

@Composable
private fun ChoosePlaceBar(colors: AppColors, onUseGps: () -> Unit, onCancel: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(start = 18.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Tap the globe to choose a place"), style = MaterialTheme.typography.titleSmall, color = colors.title)
            Text(tr("Pinch to zoom in for accuracy"), style = MaterialTheme.typography.bodySmall, color = colors.subtitle)
        }
        TextButton(onClick = onUseGps) { Text("GPS", color = colors.primary) }
        IconButton(onClick = onCancel) { Icon(Icons.Default.Close, contentDescription = tr("Close"), tint = colors.subtitle) }
    }
}

@Composable
private fun SpotsMessage(colors: AppColors, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
private fun SpotCard(pin: GlobePinDto, selected: Boolean, colors: AppColors, onClick: () -> Unit) {
    val tech = pin.technique ?: "other"
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .width(260.dp)
            .height(104.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, if (selected) techColor(tech) else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(techIcon(tech), contentDescription = null, tint = techColor(tech), modifier = Modifier.size(16.dp))
            Text(
                text = headline(pin),
                style = MaterialTheme.typography.titleSmall,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (pin.likeCount > 0) {
                Icon(LucideAppIcons.Heart, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(13.dp))
                Text("${pin.likeCount}", style = MaterialTheme.typography.labelSmall, color = colors.subtitle)
            }
        }
        Text(
            text = pin.note?.takeIf { it.isNotBlank() } ?: techLabel(tech),
            style = MaterialTheme.typography.bodySmall,
            color = colors.subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (selected) tr("Tap again to open") else tr("by %1\$s", pin.username ?: tr("Anonymous")),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) techColor(tech) else colors.subtitle,
        )
    }
}

// ── Pin detail sheet ──────────────────────────────────────────────────────────

@Composable
private fun PinDetailSheet(
    pin:    GlobePinDto,
    colors: AppColors,
    onLike:  () -> Unit,
    onFlyTo: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
) {
    val tech = pin.technique ?: "other"
    val tc   = techColor(tech)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tc.copy(alpha = 0.15f)),
            ) {
                Icon(
                    imageVector = techIcon(tech),
                    contentDescription = techLabel(tech),
                    tint = tc,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text       = headline(pin),
                    style      = MaterialTheme.typography.titleMedium,
                    color      = colors.title,
                    fontWeight = FontWeight.SemiBold,
                )
                val location = listOfNotNull(
                    pin.city?.takeIf    { it.isNotBlank() },
                    pin.country?.takeIf { it.isNotBlank() },
                ).joinToString(", ")
                if (location.isNotBlank() && location != headline(pin)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = LucideAppIcons.MapPin,
                            contentDescription = null,
                            tint = colors.subtitle,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = location,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.subtitle,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .background(tc.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text       = techLabel(tech),
                    style      = MaterialTheme.typography.labelSmall,
                    color      = tc,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        val photo = remember(pin.photoUrl) { decodePhoto(pin.photoUrl) }
        if (photo != null) {
            AsyncImage(
                model              = photo,
                contentDescription = null,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(16.dp)),
            )
        }

        if (!pin.note.isNullOrBlank()) {
            Text(
                text  = pin.note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.title.copy(alpha = 0.85f),
            )
        }

        Text(
            text  = "${tr("by %1\$s", pin.username ?: tr("Anonymous"))} · ${timeAgo(pin.createdAt ?: "")}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.subtitle,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick  = onFlyTo,
                modifier = Modifier.weight(1f),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor   = colors.onPrimary,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = LucideAppIcons.Globe,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(stringResource(R.string.globe_fly_there))
                }
            }
            val heart = Color(0xFFF87171)
            Button(
                onClick  = onLike,
                modifier = Modifier.weight(1f),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = heart.copy(alpha = if (pin.likedByMe) 0.32f else 0.15f),
                    contentColor   = heart,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (pin.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = tr(if (pin.likedByMe) "Unlike" else "Like"),
                        tint = heart,
                        modifier = Modifier.size(16.dp),
                    )
                    Text("${pin.likeCount}")
                }
            }
        }

        var confirmDelete by remember { mutableStateOf(false) }
        if (pin.mine) {
            TextButton(onClick = { confirmDelete = true }) {
                Text(tr("Delete my place"), color = Color(0xFFF87171), style = MaterialTheme.typography.labelMedium)
            }
        }
        if (confirmDelete) AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.surface,
            title = { Text(tr("Delete this place?"), color = colors.title) },
            text = { Text(tr("It disappears from the globe for everyone."), color = colors.subtitle) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(tr("Delete"), color = Color(0xFFF87171)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.profile_cancel), color = colors.subtitle) } },
        )
        if (!pin.mine) TextButton(onClick = onReport) {
            Text(stringResource(R.string.post_report), color = colors.subtitle, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Photos are stored as data URLs. Links to other servers are not loaded. */
private fun decodePhoto(url: String?): ByteArray? {
    if (url == null || !url.startsWith("data:image/")) return null
    return runCatching { Base64.decode(url.substringAfter("base64,"), Base64.DEFAULT) }.getOrNull()?.takeIf { it.isNotEmpty() }
}


@Composable
private fun GlobeStatBadge(text: String, colors: AppColors) {
    Box(
        modifier = Modifier
            .background(colors.surface.copy(alpha = 0.88f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text       = text,
            style      = MaterialTheme.typography.labelSmall,
            color      = colors.title,
            fontWeight = FontWeight.SemiBold,
        )
    }
}


// ── Add pin sheet ─────────────────────────────────────────────────────────────

@Composable
private fun AddPinSheet(
    colors:    AppColors,
    place:     GeoPoint?,
    isAdding:  Boolean,
    onAdd:     (lat: Double, lng: Double, city: String, country: String, title: String, note: String, technique: String) -> Unit,
) {
    val context = LocalContext.current

    var lat       by remember { mutableStateOf(place?.lat) }
    var lng       by remember { mutableStateOf(place?.lng) }
    var city      by rememberSaveable { mutableStateOf("") }
    var country   by rememberSaveable { mutableStateOf("") }
    var title     by rememberSaveable { mutableStateOf("") }
    var note      by rememberSaveable { mutableStateOf("") }
    var technique by rememberSaveable { mutableStateOf("other") }
    var gpsError  by rememberSaveable { mutableStateOf("") }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION]   == true ||
                      grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = getLastLocation(context)
            if (loc != null) { lat = loc.first; lng = loc.second; gpsError = "" }
            else gpsError = tr("Location unavailable")
        } else {
            gpsError = tr("Permission denied")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text       = tr("Add meditation spot"),
            style      = MaterialTheme.typography.titleMedium,
            color      = colors.title,
            fontWeight = FontWeight.SemiBold,
        )

        // GPS row
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (lat != null && lng != null) {
                Icon(Icons.Default.LocationOn, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text     = "%.4f, %.4f".format(lat, lng),
                    style    = MaterialTheme.typography.labelMedium,
                    color    = colors.title,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text     = if (gpsError.isNotBlank()) gpsError else tr("No location set"),
                    style    = MaterialTheme.typography.labelMedium,
                    color    = if (gpsError.isNotBlank()) Color(0xFFF87171) else colors.subtitle,
                    modifier = Modifier.weight(1f),
                )
            }
            TextButton(onClick = {
                val hasFine   = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)   == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    val loc = getLastLocation(context)
                    if (loc != null) { lat = loc.first; lng = loc.second; gpsError = "" }
                    else gpsError = tr("Location unavailable")
                } else {
                    locationLauncher.launch(arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ))
                }
            }) { Text(stringResource(R.string.globe_use_gps), color = colors.primary) }
        }

        OutlinedTextField(
            value         = title,
            onValueChange = { title = it },
            label         = { Text(stringResource(R.string.globe_title_optional), color = colors.subtitle) },
            placeholder   = { Text(stringResource(R.string.globe_meditation_spot), color = colors.subtitle.copy(alpha = 0.5f)) },
            singleLine    = true,
            modifier      = Modifier.fillMaxWidth(),
            colors        = outlineFieldColors(colors),
        )

        OutlinedTextField(
            value         = note,
            onValueChange = { if (it.length <= 300) note = it },
            label         = { Text(stringResource(R.string.globe_note_optional), color = colors.subtitle) },
            modifier      = Modifier.fillMaxWidth().height(96.dp),
            maxLines      = 4,
            colors        = outlineFieldColors(colors),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value         = city,
                onValueChange = { city = it },
                label         = { Text(stringResource(R.string.globe_city), color = colors.subtitle) },
                singleLine    = true,
                modifier      = Modifier.weight(1f),
                colors        = outlineFieldColors(colors),
            )
            OutlinedTextField(
                value         = country,
                onValueChange = { country = it },
                label         = { Text(stringResource(R.string.globe_country), color = colors.subtitle) },
                singleLine    = true,
                modifier      = Modifier.weight(1f),
                colors        = outlineFieldColors(colors),
            )
        }

        Text(stringResource(R.string.globe_technique), style = MaterialTheme.typography.labelMedium, color = colors.subtitle)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TECHNIQUE_LABELS.entries.toList()) { (key, label) ->
                val selected = technique == key
                val tc       = techColor(key)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            color = if (selected) tc else colors.surface,
                            shape = RoundedCornerShape(20.dp),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) tc else colors.subtitle.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(20.dp),
                        )
                        .clickable { technique = key }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = techIcon(key),
                            contentDescription = null,
                            tint = if (selected) Color.White else tc,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tr(label),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else colors.subtitle,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick  = {
                onAdd(lat ?: 0.0, lng ?: 0.0, city, country, title, note, technique)
            },
            enabled  = (lat != null && lng != null) && !isAdding,
            modifier = Modifier.fillMaxWidth(),
            colors   = ButtonDefaults.buttonColors(
                containerColor         = colors.primary,
                contentColor           = colors.onPrimary,
                disabledContainerColor = colors.primary.copy(alpha = 0.4f),
            ),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (isAdding) {
                CircularProgressIndicator(
                    color       = colors.onPrimary,
                    strokeWidth = 2.dp,
                    modifier    = Modifier.size(18.dp),
                )
            } else {
                Text(stringResource(R.string.globe_pin_spot), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun getLastLocation(context: Context): Pair<Double, Double>? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
        try {
            @Suppress("MissingPermission")
            val loc = lm.getLastKnownLocation(provider)
            if (loc != null) return loc.latitude to loc.longitude
        } catch (_: Exception) {}
    }
    return null
}
