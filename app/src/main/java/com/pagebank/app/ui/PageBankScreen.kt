package com.pagebank.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.CollectionSummary
import com.pagebank.app.data.security.SecuritySettings
import com.pagebank.app.data.util.ShareHelper
import com.pagebank.app.ui.components.AddLinkSheet
import com.pagebank.app.ui.components.BookmarkDetailSheet
import com.pagebank.app.ui.components.BookmarkGridCard
import com.pagebank.app.ui.components.BookmarkRichCard
import com.pagebank.app.ui.components.HowToUseSheet
import com.pagebank.app.ui.components.PageBankLogoMark
import com.pagebank.app.ui.components.QrCodeSheet
import com.pagebank.app.ui.components.QrScannerSheet
import com.pagebank.app.ui.components.ScanMode
import com.pagebank.app.ui.components.SecuritySettingsSheet
import com.pagebank.app.ui.components.ShareBookmarkSheet
import com.pagebank.app.ui.components.StylizedPlatformFallback
import com.pagebank.app.ui.components.VaultToolsSheet
import com.pagebank.app.ui.components.platformBadgeColor
import com.pagebank.app.ui.components.platformIcon
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun PageBankScreen(
    viewModel: MainViewModel,
    securitySettings: SecuritySettings,
    hasPassword: Boolean,
    deviceSupportsBiometric: Boolean,
    biometricStatusText: String,
    showOnboardingOnFirstOpen: Boolean,
    onOnboardingDismissed: () -> Unit,
    onSetPin: (String) -> Unit,
    onDisableLock: (String) -> Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleLockOnResume: (Boolean) -> Unit,
    onSetLockDelayMinutes: (Int) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    onLockNow: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showSecuritySheet by remember { mutableStateOf(false) }
    var showHowToUseSheet by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var scannerInitialMode by remember { mutableStateOf(ScanMode.QR) }
    var selectedBookmarkId by remember { mutableStateOf<Long?>(null) }
    var shareTargetBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var qrTargetBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }

    LaunchedEffect(showOnboardingOnFirstOpen) {
        if (showOnboardingOnFirstOpen) {
            showHowToUseSheet = true
        }
    }

    LaunchedEffect(state.pendingIncomingLink) {
        if (state.pendingIncomingLink != null) {
            showAddSheet = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Removed “${event.bookmark.title.take(28)}”",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.bookmark)
                    }
                }
                is UiEvent.ExportReady -> {
                    ShareHelper.shareText(
                        context = context,
                        text = event.json,
                        chooserTitle = "Export Pages Bank Backup"
                    )
                }
            }
        }
    }

    val selectedBookmark = remember(selectedBookmarkId, state.allBookmarks) {
        selectedBookmarkId?.let { id -> state.allBookmarks.firstOrNull { it.id == id } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scannerInitialMode = ScanMode.QR
                        showQrScanner = true
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan QR code")
                }
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Save Link") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp)
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = state.selectedTab == BankTab.BANK,
                    onClick = { viewModel.selectTab(BankTab.BANK) },
                    icon = {
                        Icon(
                            imageVector = if (state.selectedTab == BankTab.BANK) Icons.Rounded.Bookmarks else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bank"
                        )
                    },
                    label = { Text("Bank") }
                )
                NavigationBarItem(
                    selected = state.selectedTab == BankTab.COLLECTIONS,
                    onClick = { viewModel.selectTab(BankTab.COLLECTIONS) },
                    icon = {
                        Icon(
                            imageVector = if (state.selectedTab == BankTab.COLLECTIONS) Icons.Rounded.Folder else Icons.Outlined.FolderOpen,
                            contentDescription = "Collections"
                        )
                    },
                    label = { Text("Collections") }
                )
                NavigationBarItem(
                    selected = state.selectedTab == BankTab.FAVORITES,
                    onClick = { viewModel.selectTab(BankTab.FAVORITES) },
                    icon = {
                        Icon(
                            imageVector = if (state.selectedTab == BankTab.FAVORITES) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorites"
                        )
                    },
                    label = { Text("Favorites") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PageBankHeader(
                totalCount = state.allBookmarks.size,
                activeCollection = state.selectedCollection,
                isSearchActive = state.isSearchActive,
                isLockEnabled = securitySettings.isLockEnabled,
                layoutMode = state.layoutMode,
                showLayoutToggle = state.selectedTab != BankTab.COLLECTIONS,
                onBackFromCollection = { viewModel.clearCollectionFilter() },
                onShareCollection = {
                    val colName = state.selectedCollection ?: return@PageBankHeader
                    val items = state.allBookmarks.filter { it.collection.equals(colName, ignoreCase = true) }
                    if (items.isNotEmpty()) {
                        ShareHelper.shareText(
                            context,
                            ShareHelper.formatCollectionDigest(colName, items),
                            "Share $colName"
                        )
                    }
                },
                onToggleSearch = viewModel::toggleSearch,
                onToggleLayout = viewModel::toggleLayoutMode,
                onHelpClick = { showHowToUseSheet = true },
                onLockNow = onLockNow,
                onOpenTools = { showToolsSheet = true }
            )

            AnimatedVisibility(
                visible = state.isSearchActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("Search titles, websites, notes or URLs…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (state.selectedTab != BankTab.COLLECTIONS) {
                DynamicSourceFilterStrip(
                    sourceFilters = state.sourceFilters,
                    selectedSourceKey = state.selectedSourceKey,
                    totalCount = state.allBookmarks.size,
                    onSelect = viewModel::selectSource
                )
            }

            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    BankTab.COLLECTIONS -> CollectionsGrid(
                        collections = state.collections,
                        onOpenCollection = viewModel::openCollection,
                        onShareCollection = { summary ->
                            val items = state.allBookmarks.filter {
                                it.collection.equals(summary.name, ignoreCase = true)
                            }
                            ShareHelper.shareText(
                                context,
                                ShareHelper.formatCollectionDigest(summary.name, items),
                                "Share ${summary.name}"
                            )
                        }
                    )

                    BankTab.BANK, BankTab.FAVORITES -> {
                        if (state.visibleBookmarks.isEmpty()) {
                            EmptyBankState(
                                isFavoritesTab = tab == BankTab.FAVORITES,
                                hasFilters = state.selectedSourceKey != null || state.searchQuery.isNotBlank() || state.selectedCollection != null,
                                onAddClick = { showAddSheet = true },
                                onClearFilters = {
                                    viewModel.selectSource(null)
                                    viewModel.clearCollectionFilter()
                                    viewModel.updateSearchQuery("")
                                }
                            )
                        } else if (state.layoutMode == LayoutMode.LIST) {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.visibleBookmarks, key = { it.id }) { bookmark ->
                                    BookmarkRichCard(
                                        bookmark = bookmark,
                                        isRefreshing = bookmark.id in state.refreshingIds,
                                        onCardClick = { selectedBookmarkId = bookmark.id },
                                        onToggleFavorite = { viewModel.toggleFavorite(bookmark) },
                                        onShareClick = { shareTargetBookmark = bookmark },
                                        onOpenClick = {
                                            viewModel.markOpened(bookmark)
                                            ShareHelper.openExternalUrl(context, bookmark.url)
                                        },
                                        onQrClick = { qrTargetBookmark = bookmark },
                                        onThumbnailError = { viewModel.autoRefreshExpiredThumbnail(bookmark.id) }
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.visibleBookmarks, key = { it.id }) { bookmark ->
                                    BookmarkGridCard(
                                        bookmark = bookmark,
                                        isRefreshing = bookmark.id in state.refreshingIds,
                                        onCardClick = { selectedBookmarkId = bookmark.id },
                                        onToggleFavorite = { viewModel.toggleFavorite(bookmark) },
                                        onShareClick = { shareTargetBookmark = bookmark },
                                        onThumbnailError = { viewModel.autoRefreshExpiredThumbnail(bookmark.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddLinkSheet(
            availableCollections = state.availableCollectionNames,
            initialIncoming = state.pendingIncomingLink,
            onDismiss = {
                showAddSheet = false
                viewModel.setPendingIncomingLink(null)
            },
            onScanTextLinkClick = {
                showAddSheet = false
                scannerInitialMode = ScanMode.TEXT_LINK
                showQrScanner = true
            },
            onSave = { url, collection, note, title, fav ->
                viewModel.saveLink(
                    url = url,
                    collection = collection,
                    note = note,
                    suggestedTitle = title,
                    isFavorite = fav,
                    onSaved = { showAddSheet = false }
                )
            }
        )
    }

    selectedBookmark?.let { bookmark ->
        BookmarkDetailSheet(
            bookmark = bookmark,
            availableCollections = state.availableCollectionNames,
            isRefreshing = bookmark.id in state.refreshingIds,
            onDismiss = { selectedBookmarkId = null },
            onSaveChanges = { title, note, collection, fav ->
                viewModel.updateBookmarkDetails(bookmark.id, title, note, collection, fav)
                selectedBookmarkId = null
            },
            onRefreshPreview = { viewModel.refreshPreview(bookmark.id) },
            onShareClick = { shareTargetBookmark = bookmark },
            onQrClick = { qrTargetBookmark = bookmark },
            onOpenClick = {
                viewModel.markOpened(bookmark)
                ShareHelper.openExternalUrl(context, bookmark.url)
            },
            onCopyUrl = {
                ShareHelper.copyToClipboard(context, bookmark.title, bookmark.url)
                selectedBookmarkId = null
            },
            onDelete = {
                selectedBookmarkId = null
                viewModel.deleteBookmark(bookmark)
            }
        )
    }

    shareTargetBookmark?.let { target ->
        ShareBookmarkSheet(
            bookmark = target,
            onDismiss = { shareTargetBookmark = null },
            onShareViaSheet = { payload ->
                shareTargetBookmark = null
                ShareHelper.shareText(context, payload, "Share ${target.title}")
            },
            onCopyMessage = { payload ->
                shareTargetBookmark = null
                ShareHelper.copyToClipboard(context, target.title, payload)
            },
            onShowQrClick = {
                shareTargetBookmark = null
                qrTargetBookmark = target
            }
        )
    }

    qrTargetBookmark?.let { target ->
        QrCodeSheet(
            bookmark = target,
            onDismiss = { qrTargetBookmark = null },
            onSavedToGallery = { message ->
                qrTargetBookmark = null
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
            onCopyLink = {
                qrTargetBookmark = null
                scope.launch { snackbarHostState.showSnackbar("Link copied to clipboard") }
            }
        )
    }

    if (showQrScanner) {
        QrScannerSheet(
            initialMode = scannerInitialMode,
            onDismiss = { showQrScanner = false },
            onLinkScanned = { scanned ->
                showQrScanner = false
                viewModel.setPendingIncomingLink(scanned)
                showAddSheet = true
            },
            onError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    if (showToolsSheet) {
        VaultToolsSheet(
            totalCount = state.allBookmarks.size,
            isLockEnabled = securitySettings.isLockEnabled,
            onDismiss = { showToolsSheet = false },
            onOpenInstructions = {
                showToolsSheet = false
                showHowToUseSheet = true
            },
            onOpenSecurity = {
                showToolsSheet = false
                showSecuritySheet = true
            },
            onExportClick = {
                showToolsSheet = false
                viewModel.exportAllBookmarks()
            },
            onImportJson = { raw ->
                showToolsSheet = false
                viewModel.importBookmarksJson(raw)
            }
        )
    }

    if (showSecuritySheet) {
        SecuritySettingsSheet(
            settings = securitySettings,
            hasPassword = hasPassword,
            deviceSupportsBiometric = deviceSupportsBiometric,
            biometricStatusText = biometricStatusText,
            onSetPin = onSetPin,
            onDisableLock = onDisableLock,
            onToggleBiometric = onToggleBiometric,
            onToggleLockOnResume = onToggleLockOnResume,
            onSetLockDelayMinutes = onSetLockDelayMinutes,
            onToggleHideInRecents = onToggleHideInRecents,
            onLockNow = {
                showSecuritySheet = false
                onLockNow()
            },
            onDismiss = { showSecuritySheet = false }
        )
    }

    if (showHowToUseSheet) {
        HowToUseSheet(
            isFirstLaunch = showOnboardingOnFirstOpen,
            onOpenSecurity = { showSecuritySheet = true },
            onDismiss = {
                showHowToUseSheet = false
                if (showOnboardingOnFirstOpen) onOnboardingDismissed()
            }
        )
    }
}

@Composable
private fun PageBankHeader(
    totalCount: Int,
    activeCollection: String?,
    isSearchActive: Boolean,
    isLockEnabled: Boolean,
    layoutMode: LayoutMode,
    showLayoutToggle: Boolean,
    onBackFromCollection: () -> Unit,
    onShareCollection: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleLayout: () -> Unit,
    onHelpClick: () -> Unit,
    onLockNow: () -> Unit,
    onOpenTools: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activeCollection != null) {
            IconButton(onClick = onBackFromCollection) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeCollection,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Collection board",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onShareCollection) {
                Icon(Icons.Rounded.Share, contentDescription = "Share collection")
            }
        } else {
            PageBankLogoMark(size = 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pages Bank",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = "$totalCount saved link${if (totalCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(onClick = onToggleSearch, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = "Search"
            )
        }
        if (showLayoutToggle) {
            IconButton(onClick = onToggleLayout, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (layoutMode == LayoutMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = "Switch layout"
                )
            }
        }
        if (isLockEnabled) {
            IconButton(onClick = onLockNow, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = "Lock vault")
            }
        } else {
            IconButton(onClick = onHelpClick, modifier = Modifier.size(38.dp)) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "How to use")
            }
        }
        IconButton(onClick = onOpenTools, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Rounded.Tune, contentDescription = "Tools and security")
        }
    }
}

@Composable
private fun DynamicSourceFilterStrip(
    sourceFilters: List<SourceFilterItem>,
    selectedSourceKey: String?,
    totalCount: Int,
    onSelect: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedSourceKey == null,
            onClick = { onSelect(null) },
            label = { Text("All ($totalCount)") }
        )
        sourceFilters.forEach { source ->
            val selected = selectedSourceKey == source.key
            FilterChip(
                selected = selected,
                onClick = { onSelect(source.key) },
                leadingIcon = {
                    Icon(
                        imageVector = platformIcon(source.platform),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            platformBadgeColor(source.platform)
                        }
                    )
                },
                label = { Text("${source.label} (${source.count})") }
            )
        }
    }
}

@Composable
private fun CollectionsGrid(
    collections: List<CollectionSummary>,
    onOpenCollection: (String) -> Unit,
    onShareCollection: (CollectionSummary) -> Unit
) {
    if (collections.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Your collections will appear here as soon as you save links.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(collections, key = { it.name }) { summary ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCollection(summary.name) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.25f)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        if (summary.coverThumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = summary.coverThumbnailUrl,
                                contentDescription = summary.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            StylizedPlatformFallback(
                                platform = summary.topPlatform,
                                authorHint = "",
                                compact = true
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .clickable { onShareCollection(summary) },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share collection",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = summary.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.count} link${if (summary.count == 1) "" else "s"}" +
                            if (summary.favoriteCount > 0) " • ${summary.favoriteCount} ★" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyBankState(
    isFavoritesTab: Boolean,
    hasFilters: Boolean,
    onAddClick: () -> Unit,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isFavoritesTab) Icons.Rounded.Favorite else Icons.Rounded.Bookmarks,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when {
                hasFilters -> "No matching links"
                isFavoritesTab -> "No favorites yet"
                else -> "Your Pages Bank is empty"
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                hasFilters -> "Try clearing your search or switching website filters."
                isFavoritesTab -> "Tap the heart on any saved video or post to keep it handy here."
                else -> "Share any link from YouTube, TikTok, Instagram, or any website straight to Pages Bank."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (hasFilters) {
            TextButton(onClick = onClearFilters) {
                Text("Clear filters")
            }
        } else if (!isFavoritesTab) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAddClick)
            ) {
                Text(
                    text = "Save your first link",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}
