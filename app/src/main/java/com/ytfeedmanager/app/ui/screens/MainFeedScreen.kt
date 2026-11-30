package com.ytfeedmanager.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ytfeedmanager.app.R
import com.ytfeedmanager.app.data.local.FeedItemEntity
import com.ytfeedmanager.app.data.local.LocalVideoEntity
import com.ytfeedmanager.app.ui.components.LocalVideoPlayerDialog
import com.ytfeedmanager.app.ui.theme.AccentRed
import com.ytfeedmanager.app.ui.theme.BorderSubtle
import com.ytfeedmanager.app.ui.theme.DarkCard
import com.ytfeedmanager.app.ui.theme.DarkCardElevated
import com.ytfeedmanager.app.ui.theme.PitchBlack
import com.ytfeedmanager.app.ui.theme.TextPrimary
import com.ytfeedmanager.app.ui.theme.TextSecondary
import com.ytfeedmanager.app.ui.viewmodel.BottomNavSection
import com.ytfeedmanager.app.ui.viewmodel.MainUiState
import com.ytfeedmanager.app.ui.viewmodel.SortOrder
import com.ytfeedmanager.app.ui.viewmodel.VideoTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainFeedScreen(
    uiState: MainUiState,
    categories: List<String>,
    onSelectSection: (BottomNavSection) -> Unit,
    onSelectTab: (VideoTab) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSetImportTargetShort: (Boolean) -> Unit,
    onImportClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onDeleteAllClick: () -> Unit,
    onConfirmDeleteAll: () -> Unit,
    onDismissDeleteAll: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSortOrder: () -> Unit,
    onToggleVideoSelection: (Long) -> Unit,
    onDeleteSelectedVideos: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onPlayVideo: (String, String) -> Unit,
    onClosePlayer: () -> Unit,
    onOpenManualClassify: (FeedItemEntity) -> Unit,
    onDismissManualClassify: () -> Unit,
    onSaveManualClassify: (FeedItemEntity, Boolean, String) -> Unit,
    onClearStatusMessage: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    if (uiState.showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteAll,
            containerColor = DarkCardElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(stringResource(R.string.delete_all_title)) },
            text = { Text(stringResource(R.string.delete_all_message)) },
            confirmButton = {
                Button(
                    onClick = onConfirmDeleteAll,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) {
                    Text(stringResource(R.string.btn_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteAll) {
                    Text(stringResource(R.string.btn_cancel), color = TextPrimary)
                }
            }
        )
    }

    uiState.pendingAmbiguousItem?.let { item ->
        ManualClassificationDialog(
            item = item,
            categories = categories.filter { it != "Todas" },
            onDismiss = onDismissManualClassify,
            onSave = { isShort, cat -> onSaveManualClassify(item, isShort, cat) }
        )
    }

    uiState.activePlayerUri?.let { playerUri ->
        LocalVideoPlayerDialog(
            uriString = playerUri,
            title = uiState.activePlayerTitle,
            onDismiss = onClosePlayer
        )
    }

    Scaffold(
        containerColor = PitchBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = DarkCard,
                contentColor = TextPrimary
            ) {
                NavigationBarItem(
                    selected = uiState.section == BottomNavSection.FEED,
                    onClick = { onSelectSection(BottomNavSection.FEED) },
                    icon = { Icon(Icons.Default.Link, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_feed)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentRed,
                        selectedTextColor = AccentRed,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkCardElevated
                    )
                )
                NavigationBarItem(
                    selected = uiState.section == BottomNavSection.FILES,
                    onClick = { onSelectSection(BottomNavSection.FILES) },
                    icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_files)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentRed,
                        selectedTextColor = AccentRed,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkCardElevated
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .padding(innerPadding)
        ) {
            // Encabezado: Logo + Título + Contador de videos guardados
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_yt_feed_logo),
                    contentDescription = stringResource(R.string.app_name),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.saved_count_format, uiState.totalSavedCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (uiState.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AccentRed,
                    trackColor = DarkCard
                )
            }

            // Selector de categorías
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    val selected = category == uiState.selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = DarkCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = AccentRed,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderSubtle,
                            selectedBorderColor = AccentRed
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Botones principales: IMPORTAR, ACTUALIZAR, BORRAR TODO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_import),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onRefreshClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_update),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onDeleteAllClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF5C2323)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color(0xFFEF5350),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_delete_all),
                        color = Color(0xFFEF5350),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pestañas TODOS y SOLO SHORTS
            TabRow(
                selectedTabIndex = if (uiState.selectedTab == VideoTab.ALL) 0 else 1,
                containerColor = PitchBlack,
                contentColor = AccentRed
            ) {
                Tab(
                    selected = uiState.selectedTab == VideoTab.ALL,
                    onClick = { onSelectTab(VideoTab.ALL) },
                    text = {
                        Text(
                            text = stringResource(R.string.tab_all),
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.selectedTab == VideoTab.ALL) AccentRed else TextSecondary
                        )
                    }
                )
                Tab(
                    selected = uiState.selectedTab == VideoTab.SHORTS_ONLY,
                    onClick = { onSelectTab(VideoTab.SHORTS_ONLY) },
                    text = {
                        Text(
                            text = stringResource(R.string.tab_shorts),
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.selectedTab == VideoTab.SHORTS_ONLY) AccentRed else TextSecondary
                        )
                    }
                )
            }

            // Buscador por nombre y orden por fecha
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = { Text("Buscar por nombre...", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleSortOrder,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sort,
                        contentDescription = "Ordenar por fecha",
                        tint = TextPrimary
                    )
                }
            }

            Text(
                text = if (uiState.sortOrder == SortOrder.NEWEST_FIRST) {
                    "Orden: Más recientes primero"
                } else {
                    "Orden: Más antiguos primero"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            // Contenido según sección (Enlaces compartidos o Archivos locales en Movies/YouTube Feed/)
            when (uiState.section) {
                BottomNavSection.FEED -> {
                    if (uiState.feedItems.isEmpty()) {
                        EmptyStateBox(
                            title = stringResource(R.string.no_videos_title),
                            subtitle = stringResource(R.string.no_videos_subtitle)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.feedItems, key = { it.id }) { item ->
                                FeedLinkCard(
                                    item = item,
                                    onOpenInYouTube = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                                        context.startActivity(intent)
                                    },
                                    onClassifyClick = { onOpenManualClassify(item) }
                                )
                            }
                        }
                    }
                }

                BottomNavSection.FILES -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Selector de subcarpeta destino al importar (Videos/ vs Shorts/)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !uiState.importTargetIsShort,
                                onClick = { onSetImportTargetShort(false) },
                                label = { Text("Destino: Videos/") }
                            )
                            FilterChip(
                                selected = uiState.importTargetIsShort,
                                onClick = { onSetImportTargetShort(true) },
                                label = { Text("Destino: Shorts/") }
                            )
                        }

                        // Acciones sobre archivos seleccionados o carpetas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.selectedVideoIds.isNotEmpty()) {
                                Button(
                                    onClick = onDeleteSelectedVideos,
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Eliminar (${uiState.selectedVideoIds.size})")
                                }
                            }
                            TextButton(onClick = { onDeleteFolder("Videos") }) {
                                Text("Vaciar Videos/", color = TextSecondary, maxLines = 1)
                            }
                            TextButton(onClick = { onDeleteFolder("Shorts") }) {
                                Text("Vaciar Shorts/", color = TextSecondary, maxLines = 1)
                            }
                        }

                        if (uiState.localVideos.isEmpty()) {
                            EmptyStateBox(
                                title = stringResource(R.string.no_videos_title),
                                subtitle = stringResource(R.string.no_local_files_subtitle)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(uiState.localVideos, key = { it.id }) { video ->
                                    LocalVideoCard(
                                        video = video,
                                        isSelected = video.id in uiState.selectedVideoIds,
                                        onToggleSelect = { onToggleVideoSelection(video.id) },
                                        onPlay = { onPlayVideo(video.mediaUri, video.displayName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedLinkCard(
    item: FeedItemEntity,
    onOpenInYouTube: () -> Unit,
    onClassifyClick: () -> Unit
) {
    val dateText = remember(item.addedAtMillis) {
        SimpleDateFormat("dd/MM/yyyy", Locale("es", "ES")).format(Date(item.addedAtMillis))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInYouTube)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkCardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(item.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${if (item.isShort) "Short" else "Video"} • ${item.category} • $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onClassifyClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Clasificar manualmente",
                    tint = if (item.isShortAmbiguous) AccentRed else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LocalVideoCard(
    video: LocalVideoEntity,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onPlay: () -> Unit
) {
    val sizeFormatted = remember(video.sizeBytes) { formatFileSize(video.sizeBytes) }
    val durationFormatted = remember(video.durationMs) { formatDuration(video.durationMs) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, if (isSelected) AccentRed else BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )

            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkCardElevated),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(Uri.parse(video.mediaUri))
                        .crossfade(true)
                        .build(),
                    contentDescription = video.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Reproducir",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color(0x88000000), RoundedCornerShape(14.dp))
                        .padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$sizeFormatted • $durationFormatted • ${video.folderName}/",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ManualClassificationDialog(
    item: FeedItemEntity,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (Boolean, String) -> Unit
) {
    var selectedShort by remember(item) { mutableStateOf(item.isShort) }
    var selectedCat by remember(item) {
        mutableStateOf(if (item.category in categories) item.category else "General")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCardElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = { Text("Clasificar elemento") },
        text = {
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedShort = false }
                ) {
                    RadioButton(selected = !selectedShort, onClick = { selectedShort = false })
                    Text("Video normal", color = TextPrimary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedShort = true }
                ) {
                    RadioButton(selected = selectedShort, onClick = { selectedShort = true })
                    Text("Short", color = TextPrimary)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderSubtle)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedShort, selectedCat) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun EmptyStateBox(
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "00:00"
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
