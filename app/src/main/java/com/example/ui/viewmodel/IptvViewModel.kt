package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.ChannelOverride
import com.example.data.model.ChannelSortMode
import com.example.data.model.ChannelViewLayout
import com.example.data.model.IptvChannel
import com.example.data.model.PlayerResizeMode
import com.example.data.model.PlayerUiState
import com.example.data.model.PlayerUserAgentMode
import com.example.data.model.PlaylistImportMode
import com.example.data.model.QualityPreset
import com.example.data.model.SubscriptionConstants
import com.example.data.model.VideoQualityOption
import com.example.data.model.countryToFlag
import com.example.data.model.normalizeChannelKey
import com.example.data.repository.PlaylistRepository
import com.example.player.IptvPlayerManager
import com.example.util.DevicePerformance
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TvOsdState(
    val volumePercent: Int? = null,
    val volumeTick: Int = 0,
    val channelTick: Int = 0,
    val numberInputBuffer: String = "",
    val numberPreviewChannel: IptvChannel? = null,
    val numberNotFound: Boolean = false,
)

data class IptvUiState(
    val isLoadingPlaylist: Boolean = true,
    val isTvDevice: Boolean = false,
    val isTvEdition: Boolean = false,
    val isUltraLowRam: Boolean = false,
    val channels: List<IptvChannel> = emptyList(),
    val filteredChannels: List<IptvChannel> = emptyList(),
    val quickOverlayChannels: List<IptvChannel> = emptyList(),
    val countries: List<String> = listOf(ALL_COUNTRIES),
    val categories: List<String> = listOf(ALL_CATEGORIES),
    val favoriteCount: Int = 0,
    val categoryCount: Int = 0,
    val favoriteIds: Set<String> = emptySet(),
    val recentChannelIds: List<String> = emptyList(),
    val showRecentOnly: Boolean = false,
    val sortMode: ChannelSortMode = ChannelSortMode.NUMBER,
    val selectedTab: AppTab = AppTab.CHANNELS,
    val searchQuery: String = "",
    val selectedCountry: String = ALL_COUNTRIES,
    val selectedCategory: String = ALL_CATEGORIES,
    val viewLayout: ChannelViewLayout = ChannelViewLayout.LIST,
    val activeChannel: IptvChannel? = null,
    val playlistKey: String = "",
    val sourceLabel: String = "",
    val isCustomPlaylist: Boolean = false,
    val resizeMode: PlayerResizeMode = PlayerResizeMode.FIT,
    val qualityPreset: QualityPreset = QualityPreset.AUTO,
    val lowPowerMode: Boolean = false,
    val userAgentMode: PlayerUserAgentMode = PlayerUserAgentMode.AUTO,
    val isFullscreen: Boolean = false,
    val isLandscapeForced: Boolean = false,
    val isInPipMode: Boolean = false,
    val isImporting: Boolean = false,
    val isSyncingRemote: Boolean = false,
    val isRemoteSynced: Boolean = false,
    val remoteVersion: Long = 0L,
    val activeOverridesCount: Int = 0,
    val isPremiumActive: Boolean = true,
    val showImportSheet: Boolean = false,
    val showUrlDialog: Boolean = false,
    val showPasteDialog: Boolean = false,
    val showQualityDialog: Boolean = false,
    val showQuickChannelOverlay: Boolean = false,
    val fullscreenControlsVisible: Boolean = true,
    val controlsRevealTick: Int = 0,
) {
    companion object {
        const val ALL_CATEGORIES = "__ALL__"
        const val ALL_COUNTRIES = "__ALL_COUNTRIES__"
    }
}

class IptvViewModel(application: Application) : AndroidViewModel(application) {

    private val perf = DevicePerformance.profile(application)
    private val repository = PlaylistRepository(application)
    val playerManager = IptvPlayerManager(application)

    private val _uiState = MutableStateFlow(
        IptvUiState(
            isTvDevice = perf.isTvMode,
            isTvEdition = DevicePerformance.isTvEdition,
            isUltraLowRam = perf.isUltraLowRam,
            viewLayout = ChannelViewLayout.LIST,
            lowPowerMode = perf.isLowEndDevice || perf.isTvMode,
            isPremiumActive = true,
        )
    )
    val uiState: StateFlow<IptvUiState> = _uiState.asStateFlow()

    private val _tvOsdState = MutableStateFlow(TvOsdState())
    val tvOsdState: StateFlow<TvOsdState> = _tvOsdState.asStateFlow()

    val playerState: StateFlow<PlayerUiState> = playerManager.uiState
    val playerFlow = playerManager.playerFlow

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var hasInitializedLastChannel = false
    private var lastAppliedLowPower: Boolean? = null
    private var lastAppliedQuality: QualityPreset? = null
    private var isSearchInputFocused: Boolean = false
    private var numberZapJob: Job? = null
    private var rawBaseChannels: List<IptvChannel> = emptyList()
    private var activeOverrides: List<ChannelOverride> = emptyList()
    private var lastRemoteUrl: String = ""
    private var lastRemoteVersion: Long = 0L
    private var lastRemoteLabel: String = ""
    private var hasReceivedRemoteConfig: Boolean = false

    init {
        observeStoredPlaylist()
    }

    private fun computeCountries(channels: List<IptvChannel>): List<String> {
        if (channels.isEmpty()) return listOf(IptvUiState.ALL_COUNTRIES)
        val dynamic = channels.mapTo(LinkedHashSet()) { it.country }
        val preferred = listOf("Azərbaycan", "Türkiyə", "Rusiya")
        val ordered = preferred.filter { it in dynamic } +
            dynamic.filter { it !in preferred && it != "Beynəlxalq" }.sorted() +
            listOf("Beynəlxalq").filter { it in dynamic }
        return listOf(IptvUiState.ALL_COUNTRIES) + ordered
    }

    private fun computeCategories(channels: List<IptvChannel>, selectedCountry: String): List<String> {
        if (channels.isEmpty()) return listOf(IptvUiState.ALL_CATEGORIES)
        val scoped = if (selectedCountry == IptvUiState.ALL_COUNTRIES) {
            channels
        } else {
            channels.filter { it.country == selectedCountry }
        }
        val dynamic = scoped.mapTo(LinkedHashSet()) { it.category }
        val preferredOrder = listOf(
            "Ümumi",
            "İdman",
            "Xəbər",
            "Film / Dizi",
            "Uşaq",
            "Sənədli",
            "Musiqi",
            "Mədəniyyət",
            "Əyləncə",
        )
        val ordered = preferredOrder.filter { it in dynamic } +
            dynamic.filter { it !in preferredOrder }.sorted()
        return listOf(IptvUiState.ALL_CATEGORIES) + ordered
    }

    private fun computeFiltered(
        channels: List<IptvChannel>,
        selectedTab: AppTab,
        selectedCountry: String,
        selectedCategory: String,
        searchQuery: String,
        favoriteIds: Set<String>,
        recentChannelIds: List<String> = _uiState.value.recentChannelIds,
        showRecentOnly: Boolean = _uiState.value.showRecentOnly,
        sortMode: ChannelSortMode = _uiState.value.sortMode,
    ): List<IptvChannel> {
        if (channels.isEmpty()) return emptyList()
        val query = searchQuery.trim().lowercase()
        val isFavTab = selectedTab == AppTab.FAVORITES
        val matchAllCountries = isFavTab || showRecentOnly || selectedCountry == IptvUiState.ALL_COUNTRIES
        val matchAllCategories = isFavTab || showRecentOnly || selectedCategory == IptvUiState.ALL_CATEGORIES
        val base = if (showRecentOnly && query.isEmpty()) {
            val byId = channels.associateBy { it.id }
            recentChannelIds.mapNotNull { byId[it] }
        } else if (!isFavTab && !showRecentOnly && matchAllCountries && matchAllCategories && query.isEmpty()) {
            channels
        } else {
            val recentSet = if (showRecentOnly) recentChannelIds.toSet() else emptySet()
            channels.filter { ch ->
                if (isFavTab && ch.id !in favoriteIds) return@filter false
                if (showRecentOnly && ch.id !in recentSet) return@filter false
                if (!matchAllCountries && ch.country != selectedCountry) return@filter false
                if (!matchAllCategories && ch.category != selectedCategory) return@filter false
                if (query.isNotEmpty() && !ch.searchIndex.contains(query) && ch.number.toString() != query) {
                    return@filter false
                }
                true
            }
        }
        return when {
            showRecentOnly && query.isEmpty() -> base
            sortMode == ChannelSortMode.NAME -> base.sortedBy { it.name.lowercase() }
            else -> base
        }
    }

    private fun computeQuickOverlay(
        channels: List<IptvChannel>,
        selectedCountry: String,
    ): List<IptvChannel> {
        return if (selectedCountry == IptvUiState.ALL_COUNTRIES) {
            channels
        } else {
            channels.filter { it.country == selectedCountry }
        }
    }

    private fun observeStoredPlaylist() {
        viewModelScope.launch {
            repository.storedStateFlow.collect { stored ->
                val currentKey = _uiState.value.playlistKey
                val parsedBase = if (rawBaseChannels.isNotEmpty() && currentKey == stored.playlistKey) {
                    rawBaseChannels
                } else {
                    repository.loadAndParsePlaylist(stored).also { rawBaseChannels = it }
                }
                val parsed = applyOverridesToChannels(parsedBase, activeOverrides)
                if (lastAppliedLowPower != stored.lowPowerMode) {
                    lastAppliedLowPower = stored.lowPowerMode
                    playerManager.configureLowPowerMode(stored.lowPowerMode)
                }
                if (lastAppliedQuality != stored.qualityPreset) {
                    lastAppliedQuality = stored.qualityPreset
                    playerManager.applyQualityPreset(stored.qualityPreset)
                }

                _uiState.update { current ->
                    val baseChanged = currentKey != stored.playlistKey
                    val channelsChanged = baseChanged || parsed !== current.channels
                    val favoritesChanged = stored.favoriteIds != current.favoriteIds
                    val restoredChannel = if (!hasInitializedLastChannel && stored.lastChannelId != null) {
                        hasInitializedLastChannel = true
                        parsed.firstOrNull { it.id == stored.lastChannelId }
                    } else {
                        current.activeChannel?.let { active ->
                            if (!channelsChanged) active else parsed.firstOrNull { it.id == active.id } ?: active
                        }
                    }

                    val countries = if (channelsChanged) computeCountries(parsed) else current.countries
                    val categories = if (channelsChanged) computeCategories(parsed, current.selectedCountry) else current.categories
                    val quickOverlay = if (channelsChanged) computeQuickOverlay(parsed, current.selectedCountry) else current.quickOverlayChannels
                    val filtered = if (channelsChanged || favoritesChanged) {
                        computeFiltered(
                            channels = parsed,
                            selectedTab = current.selectedTab,
                            selectedCountry = current.selectedCountry,
                            selectedCategory = current.selectedCategory,
                            searchQuery = current.searchQuery,
                            favoriteIds = stored.favoriteIds,
                        )
                    } else {
                        current.filteredChannels
                    }
                    val favCount = if (channelsChanged || favoritesChanged) {
                        parsed.count { it.id in stored.favoriteIds }
                    } else {
                        current.favoriteCount
                    }
                    val catCount = if (channelsChanged) {
                        parsed.mapTo(HashSet()) { it.category }.size
                    } else {
                        current.categoryCount
                    }

                    current.copy(
                        isLoadingPlaylist = false,
                        channels = parsed,
                        filteredChannels = filtered,
                        quickOverlayChannels = quickOverlay,
                        countries = countries,
                        categories = categories,
                        favoriteCount = favCount,
                        categoryCount = catCount,
                        favoriteIds = stored.favoriteIds,
                        playlistKey = stored.playlistKey,
                        sourceLabel = stored.sourceLabel,
                        isCustomPlaylist = stored.isCustom,
                        isRemoteSynced = stored.isRemoteSynced,
                        remoteVersion = stored.remoteVersion,
                        activeOverridesCount = activeOverrides.size,
                        resizeMode = stored.resizeMode,
                        qualityPreset = stored.qualityPreset,
                        lowPowerMode = stored.lowPowerMode,
                        activeChannel = restoredChannel,
                    )
                }
            }
        }
    }

    private fun applyOverridesToChannels(
        base: List<IptvChannel>,
        overrides: List<ChannelOverride>,
    ): List<IptvChannel> {
        if (overrides.isEmpty()) return base
        val byKey = HashMap<String, ChannelOverride>(overrides.size * 2)
        for (ov in overrides) {
            val key = normalizeChannelKey(ov.channelName)
            if (key.isNotEmpty()) byKey[key] = ov
        }
        if (byKey.isEmpty()) return base

        val matchedKeys = HashSet<String>(overrides.size)
        val merged = ArrayList<IptvChannel>(base.size + overrides.size)
        for (ch in base) {
            val key = normalizeChannelKey(ch.name)
            val ov = byKey[key]
            if (ov == null) {
                merged.add(ch)
            } else {
                matchedKeys.add(key)
                if (!ov.disabled) {
                    val newUrl = ov.streamUrl.trim()
                    val hasValidUrl = newUrl.startsWith("http://", ignoreCase = true) ||
                        newUrl.startsWith("https://", ignoreCase = true)
                    val nextCountry = ov.country.trim().ifBlank { ch.country }
                    val nextCategory = ov.category.trim().ifBlank { ch.category }
                    val nextLogo = ov.logoUrl.trim().takeIf {
                        it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true)
                    } ?: ch.logoUrl
                    val finalUrl = if (hasValidUrl) newUrl else ch.streamUrl
                    merged.add(
                        ch.copy(
                            streamUrl = finalUrl,
                            logoUrl = nextLogo,
                            country = nextCountry,
                            category = nextCategory,
                            countryFlag = countryToFlag(nextCountry),
                            isHttps = finalUrl.startsWith("https://", ignoreCase = true),
                            searchIndex = "${ch.name} $nextCategory $nextCountry".lowercase(),
                        )
                    )
                }
            }
        }

        // Append admin-added custom channels (isNew = true) placed cleanly inside their country section
        for (ov in overrides) {
            if (!ov.isNew || ov.disabled) continue
            val key = normalizeChannelKey(ov.channelName)
            if (key.isEmpty() || key in matchedKeys) continue
            val url = ov.streamUrl.trim()
            if (!url.startsWith("http://", ignoreCase = true) &&
                !url.startsWith("https://", ignoreCase = true)
            ) continue
            val country = ov.country.trim().ifBlank { "Azərbaycan" }
            val category = ov.category.trim().ifBlank { "Ümumi" }
            val logo = ov.logoUrl.trim().takeIf {
                it.startsWith("http://", ignoreCase = true) ||
                    it.startsWith("https://", ignoreCase = true)
            }
            val newChannel = IptvChannel(
                id = "custom_${ov.id.ifBlank { key }}",
                number = merged.size + 1,
                name = ov.channelName.trim(),
                streamUrl = url,
                logoUrl = logo,
                rawGroup = category,
                category = category,
                country = country,
                isHttps = url.startsWith("https://", ignoreCase = true),
                countryFlag = countryToFlag(country),
                searchIndex = "${ov.channelName} $category $country".lowercase(),
            )
            // Group right after the last channel of the same country so AZ/TR channels appear together
            val insertAt = merged.indexOfLast { it.country == country }
            if (insertAt >= 0) {
                merged.add(insertAt + 1, newChannel)
            } else {
                merged.add(newChannel)
            }
            matchedKeys.add(key)
        }

        // Keep 1-based channel numbers contiguous for 4-digit TV remote zapping
        return merged.mapIndexed { idx, ch ->
            if (ch.number == idx + 1) ch else ch.copy(number = idx + 1)
        }
    }

    fun applyChannelOverrides(overrides: List<ChannelOverride>) {
        if (overrides == activeOverrides) return
        activeOverrides = overrides
        if (rawBaseChannels.isEmpty()) {
            _uiState.update { it.copy(activeOverridesCount = overrides.size) }
            return
        }
        val merged = applyOverridesToChannels(rawBaseChannels, overrides)
        val previousActive = _uiState.value.activeChannel
        val nextActive = previousActive?.let { active ->
            merged.firstOrNull { it.id == active.id }
        }
        if (previousActive != null && nextActive == null) {
            playerManager.stopAndClear()
        }
        _uiState.update { current ->
            current.copy(
                channels = merged,
                filteredChannels = computeFiltered(
                    channels = merged,
                    selectedTab = current.selectedTab,
                    selectedCountry = current.selectedCountry,
                    selectedCategory = current.selectedCategory,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                ),
                quickOverlayChannels = computeQuickOverlay(merged, current.selectedCountry),
                countries = computeCountries(merged),
                categories = computeCategories(merged, current.selectedCountry),
                favoriteCount = merged.count { it.id in current.favoriteIds },
                categoryCount = merged.mapTo(HashSet()) { it.category }.size,
                activeOverridesCount = overrides.size,
                activeChannel = nextActive,
                isFullscreen = if (nextActive == null) false else current.isFullscreen,
            )
        }
    }

    fun applyRemotePlaylistConfig(url: String, version: Long, label: String) {
        val cleanUrl = url.trim()
        val changed = !hasReceivedRemoteConfig ||
            cleanUrl != lastRemoteUrl ||
            version != lastRemoteVersion ||
            label != lastRemoteLabel
        hasReceivedRemoteConfig = true
        lastRemoteUrl = cleanUrl
        lastRemoteVersion = version
        lastRemoteLabel = label
        if (!changed) return

        viewModelScope.launch {
            if (cleanUrl.isBlank()) {
                repository.clearRemotePlaylist()
                return@launch
            }
            _uiState.update { it.copy(isSyncingRemote = true) }
            repository.syncRemotePlaylist(cleanUrl, version, label, force = false)
            _uiState.update { it.copy(isSyncingRemote = false) }
        }
    }

    fun refreshServersNow() {
        if (_uiState.value.isSyncingRemote) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingRemote = true) }
            val url = lastRemoteUrl.trim()
            if (url.isBlank()) {
                // Re-apply overrides and confirm list is fresh
                if (rawBaseChannels.isNotEmpty()) {
                    applyChannelOverrides(activeOverrides)
                }
                _uiState.update { it.copy(isSyncingRemote = false) }
                _messages.tryEmit(getString(R.string.msg_servers_up_to_date, _uiState.value.channels.size))
                return@launch
            }
            val result = repository.syncRemotePlaylist(url, lastRemoteVersion, lastRemoteLabel, force = true)
            _uiState.update { it.copy(isSyncingRemote = false) }
            result.onSuccess { count ->
                if (count > 0) {
                    _messages.tryEmit(getString(R.string.msg_servers_synced, count))
                } else {
                    _messages.tryEmit(getString(R.string.msg_servers_up_to_date, _uiState.value.channels.size))
                }
            }.onFailure {
                _messages.tryEmit(getString(R.string.msg_servers_sync_failed))
            }
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.CHANNELS && !_uiState.value.isFullscreen) {
            cancelNumberInput()
        }
        _uiState.update { current ->
            if (current.selectedTab == tab) return@update current
            current.copy(
                selectedTab = tab,
                showRecentOnly = false,
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = tab,
                    selectedCountry = current.selectedCountry,
                    selectedCategory = current.selectedCategory,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    showRecentOnly = false,
                ),
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            if (current.searchQuery == query) return@update current
            current.copy(
                searchQuery = query,
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = current.selectedTab,
                    selectedCountry = current.selectedCountry,
                    selectedCategory = current.selectedCategory,
                    searchQuery = query,
                    favoriteIds = current.favoriteIds,
                ),
            )
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { current ->
            if (current.selectedCategory == category) return@update current
            current.copy(
                selectedCategory = category,
                showRecentOnly = false,
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = current.selectedTab,
                    selectedCountry = current.selectedCountry,
                    selectedCategory = category,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    showRecentOnly = false,
                ),
            )
        }
    }

    fun selectCountry(country: String) {
        _uiState.update { current ->
            if (current.selectedCountry == country && current.selectedCategory == IptvUiState.ALL_CATEGORIES) {
                return@update current
            }
            current.copy(
                selectedCountry = country,
                selectedCategory = IptvUiState.ALL_CATEGORIES,
                showRecentOnly = false,
                categories = computeCategories(current.channels, country),
                quickOverlayChannels = computeQuickOverlay(current.channels, country),
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = current.selectedTab,
                    selectedCountry = country,
                    selectedCategory = IptvUiState.ALL_CATEGORIES,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    showRecentOnly = false,
                ),
            )
        }
    }

    fun openCountryInChannels(country: String) {
        _uiState.update { current ->
            current.copy(
                selectedTab = AppTab.CHANNELS,
                selectedCountry = country,
                selectedCategory = IptvUiState.ALL_CATEGORIES,
                showRecentOnly = false,
                categories = computeCategories(current.channels, country),
                quickOverlayChannels = computeQuickOverlay(current.channels, country),
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = AppTab.CHANNELS,
                    selectedCountry = country,
                    selectedCategory = IptvUiState.ALL_CATEGORIES,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    showRecentOnly = false,
                ),
            )
        }
    }

    fun toggleViewLayout() {
        _uiState.update {
            it.copy(
                viewLayout = if (it.viewLayout == ChannelViewLayout.GRID) {
                    ChannelViewLayout.LIST
                } else {
                    ChannelViewLayout.GRID
                }
            )
        }
    }

    fun selectSortMode(mode: ChannelSortMode) {
        _uiState.update { current ->
            if (current.sortMode == mode) return@update current
            current.copy(
                sortMode = mode,
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = current.selectedTab,
                    selectedCountry = current.selectedCountry,
                    selectedCategory = current.selectedCategory,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    recentChannelIds = current.recentChannelIds,
                    showRecentOnly = current.showRecentOnly,
                    sortMode = mode,
                ),
            )
        }
    }

    fun setShowRecentOnly(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                selectedTab = AppTab.CHANNELS,
                showRecentOnly = enabled,
                filteredChannels = computeFiltered(
                    channels = current.channels,
                    selectedTab = AppTab.CHANNELS,
                    selectedCountry = if (enabled) IptvUiState.ALL_COUNTRIES else current.selectedCountry,
                    selectedCategory = if (enabled) IptvUiState.ALL_CATEGORIES else current.selectedCategory,
                    searchQuery = current.searchQuery,
                    favoriteIds = current.favoriteIds,
                    recentChannelIds = current.recentChannelIds,
                    showRecentOnly = enabled,
                    sortMode = current.sortMode,
                ),
            )
        }
    }

    fun setPremiumActive(active: Boolean) {
        _uiState.update { current ->
            if (current.isPremiumActive) current else current.copy(isPremiumActive = true)
        }
    }

    fun isChannelLocked(channel: IptvChannel): Boolean = false

    fun playChannel(channel: IptvChannel, openFullscreenOnTv: Boolean = true) {
        val shouldOpenFullscreen = openFullscreenOnTv && (_uiState.value.isTvDevice || _uiState.value.isTvEdition)
        if (shouldOpenFullscreen) {
            isSearchInputFocused = false
        }
        hasInitializedLastChannel = true
        _uiState.update { state ->
            val updatedRecent = buildList {
                add(channel.id)
                state.recentChannelIds.forEach { if (it != channel.id && size < 20) add(it) }
            }
            state.copy(
                activeChannel = channel,
                recentChannelIds = updatedRecent,
                // On TV, automatically switch to fullscreen with controls hidden so ←→ volume & ↑↓ zap work immediately
                isFullscreen = if (shouldOpenFullscreen) true else state.isFullscreen,
                fullscreenControlsVisible = if (shouldOpenFullscreen) false else state.fullscreenControlsVisible,
            )
        }
        if (shouldOpenFullscreen) {
            triggerChannelOsd()
        }
        playerManager.playChannel(channel, _uiState.value.userAgentMode)
        viewModelScope.launch {
            repository.saveLastChannelId(channel.id)
        }
    }

    fun playFirstOrLastChannel() {
        val state = _uiState.value
        val candidate = state.activeChannel ?: state.channels.firstOrNull() ?: return
        val target = if (isChannelLocked(candidate)) {
            state.channels.firstOrNull { !isChannelLocked(it) } ?: candidate
        } else {
            candidate
        }
        playChannel(target)
    }

    fun playNextChannel() {
        val state = _uiState.value
        val list = if (state.isPremiumActive || state.isCustomPlaylist) {
            state.channels
        } else {
            state.channels.filter { !isChannelLocked(it) }
        }
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.activeChannel?.id }
        val next = list[(currentIdx + 1) % list.size]
        playChannel(next, openFullscreenOnTv = false)
        triggerChannelOsd()
    }

    fun playPreviousChannel() {
        val state = _uiState.value
        val list = if (state.isPremiumActive || state.isCustomPlaylist) {
            state.channels
        } else {
            state.channels.filter { !isChannelLocked(it) }
        }
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.activeChannel?.id }
        val prevIdx = if (currentIdx <= 0) list.lastIndex else currentIdx - 1
        playChannel(list[prevIdx], openFullscreenOnTv = false)
        triggerChannelOsd()
    }

    fun showVolumeOsd(percent: Int) {
        _tvOsdState.update {
            it.copy(
                volumePercent = percent.coerceIn(0, 100),
                volumeTick = it.volumeTick + 1,
            )
        }
    }

    fun triggerChannelOsd() {
        _tvOsdState.update {
            it.copy(channelTick = it.channelTick + 1)
        }
    }

    fun setSearchFocused(focused: Boolean) {
        isSearchInputFocused = focused
        if (focused) {
            cancelNumberInput()
        }
    }

    fun isSearchFocused(): Boolean = isSearchInputFocused

    fun hasActiveNumberInput(): Boolean = _tvOsdState.value.numberInputBuffer.isNotEmpty()

    fun onNumberDigitPressed(digit: Int) {
        if (digit !in 0..9) return
        val state = _uiState.value
        val allowedScreen = state.selectedTab == AppTab.CHANNELS || state.isFullscreen
        if (!allowedScreen || isSearchInputFocused || state.showQuickChannelOverlay) {
            cancelNumberInput()
            return
        }
        val current = _tvOsdState.value.numberInputBuffer
        if (current.isEmpty() && digit == 0) return
        if (current.length >= 4) return

        val nextBuffer = current + digit.toString()
        val parsed = nextBuffer.toIntOrNull()
        val match = parsed?.let { num -> state.channels.firstOrNull { it.number == num } }
        _tvOsdState.update {
            it.copy(
                numberInputBuffer = nextBuffer,
                numberPreviewChannel = match,
                numberNotFound = parsed != null && match == null,
            )
        }
        numberZapJob?.cancel()
        numberZapJob = viewModelScope.launch {
            delay(1_600L)
            commitNumberChannel()
        }
    }

    fun onNumberBackspace() {
        val current = _tvOsdState.value.numberInputBuffer
        if (current.isEmpty()) return
        val nextBuffer = current.dropLast(1)
        if (nextBuffer.isEmpty()) {
            cancelNumberInput()
            return
        }
        val parsed = nextBuffer.toIntOrNull()
        val match = parsed?.let { num -> _uiState.value.channels.firstOrNull { it.number == num } }
        _tvOsdState.update {
            it.copy(
                numberInputBuffer = nextBuffer,
                numberPreviewChannel = match,
                numberNotFound = parsed != null && match == null,
            )
        }
        numberZapJob?.cancel()
        numberZapJob = viewModelScope.launch {
            delay(1_600L)
            commitNumberChannel()
        }
    }

    fun commitNumberChannel() {
        numberZapJob?.cancel()
        numberZapJob = null
        val buffer = _tvOsdState.value.numberInputBuffer
        _tvOsdState.update {
            it.copy(
                numberInputBuffer = "",
                numberPreviewChannel = null,
                numberNotFound = false,
            )
        }
        val num = buffer.toIntOrNull() ?: return
        val state = _uiState.value
        val allowedScreen = state.selectedTab == AppTab.CHANNELS || state.isFullscreen
        if (!allowedScreen || isSearchInputFocused) return
        val match = state.channels.firstOrNull { it.number == num }
        if (match != null) {
            playChannel(match, openFullscreenOnTv = true)
            triggerChannelOsd()
        } else {
            _messages.tryEmit(getString(R.string.osd_number_not_found, num))
        }
    }

    fun cancelNumberInput() {
        numberZapJob?.cancel()
        numberZapJob = null
        if (_tvOsdState.value.numberInputBuffer.isNotEmpty() ||
            _tvOsdState.value.numberPreviewChannel != null ||
            _tvOsdState.value.numberNotFound
        ) {
            _tvOsdState.update {
                it.copy(
                    numberInputBuffer = "",
                    numberPreviewChannel = null,
                    numberNotFound = false,
                )
            }
        }
    }

    fun setFullscreenControlsVisible(visible: Boolean) {
        _uiState.update { current ->
            if (current.fullscreenControlsVisible == visible) current
            else current.copy(fullscreenControlsVisible = visible)
        }
    }

    fun revealFullscreenControls() {
        _uiState.update { current ->
            current.copy(
                fullscreenControlsVisible = true,
                controlsRevealTick = current.controlsRevealTick + 1,
            )
        }
    }

    fun closePlayer() {
        playerManager.stopAndClear()
        _uiState.update {
            it.copy(
                activeChannel = null,
                isFullscreen = false,
                isLandscapeForced = false,
            )
        }
    }

    fun retryPlayback() {
        val active = _uiState.value.activeChannel
        if (active != null) {
            playerManager.playChannel(active, _uiState.value.userAgentMode)
        }
    }

    fun cycleUserAgentModeAndRetry() {
        val next = _uiState.value.userAgentMode.next()
        _uiState.update { it.copy(userAgentMode = next) }
        val active = _uiState.value.activeChannel
        if (active != null) {
            playerManager.playChannel(active, next)
        }
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    fun toggleMute() {
        playerManager.toggleMute()
    }

    fun cycleResizeMode() {
        val next = _uiState.value.resizeMode.next()
        _uiState.update { it.copy(resizeMode = next) }
        viewModelScope.launch {
            repository.saveResizeMode(next)
        }
    }

    fun showQualityDialog(show: Boolean) {
        if (show) cancelNumberInput()
        _uiState.update { it.copy(showQualityDialog = show) }
    }

    fun selectQualityPreset(preset: QualityPreset) {
        playerManager.applyQualityPreset(preset)
        _uiState.update { it.copy(qualityPreset = preset) }
        viewModelScope.launch {
            repository.saveQualityPreset(preset)
        }
    }

    fun selectStreamTrackQuality(option: VideoQualityOption) {
        playerManager.applyTrackQuality(option)
    }

    fun setLowPowerMode(enabled: Boolean) {
        playerManager.configureLowPowerMode(enabled)
        _uiState.update { it.copy(lowPowerMode = enabled) }
        viewModelScope.launch {
            repository.saveLowPowerMode(enabled)
        }
    }

    fun setFullscreen(fullscreen: Boolean) {
        if (fullscreen) {
            isSearchInputFocused = false
        }
        _uiState.update { state ->
            state.copy(
                isFullscreen = fullscreen,
                isLandscapeForced = if (!fullscreen) false else state.isLandscapeForced,
            )
        }
    }

    fun toggleFullscreen() {
        val next = !_uiState.value.isFullscreen
        setFullscreen(next)
    }

    fun toggleLandscapeRotation() {
        _uiState.update { state ->
            state.copy(isLandscapeForced = !state.isLandscapeForced)
        }
    }

    fun setLandscapeForced(landscape: Boolean) {
        _uiState.update { it.copy(isLandscapeForced = landscape) }
    }

    fun setInPipMode(inPip: Boolean) {
        _uiState.update { it.copy(isInPipMode = inPip) }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(channelId)
        }
    }

    fun showImportSheet(show: Boolean) {
        if (show) cancelNumberInput()
        _uiState.update { it.copy(showImportSheet = show) }
    }

    fun showUrlDialog(show: Boolean) {
        if (show) cancelNumberInput()
        _uiState.update { it.copy(showUrlDialog = show, showImportSheet = false) }
    }

    fun showPasteDialog(show: Boolean) {
        if (show) cancelNumberInput()
        _uiState.update { it.copy(showPasteDialog = show, showImportSheet = false) }
    }

    fun toggleQuickChannelOverlay() {
        val next = !_uiState.value.showQuickChannelOverlay
        if (next) cancelNumberInput()
        _uiState.update { it.copy(showQuickChannelOverlay = next) }
    }

    fun setQuickChannelOverlay(show: Boolean) {
        if (show) cancelNumberInput()
        _uiState.update { it.copy(showQuickChannelOverlay = show) }
    }

    fun importFromUri(uri: Uri, mode: PlaylistImportMode, fileName: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, showImportSheet = false) }
            runCatching {
                val raw = repository.readPlaylistFromUri(uri)
                applyImportedM3u(raw, fileName ?: "Fayl.m3u", mode)
            }.onFailure {
                _messages.tryEmit(getString(R.string.error_import_failed))
            }
            _uiState.update { it.copy(isImporting = false) }
        }
    }

    fun importFromUrl(url: String, mode: PlaylistImportMode) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            _messages.tryEmit(getString(R.string.error_invalid_url))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, showUrlDialog = false) }
            runCatching {
                val raw = repository.fetchPlaylistFromUrl(cleanUrl)
                val label = cleanUrl.substringAfterLast('/').substringBefore('?')
                    .ifBlank { cleanUrl.substringAfter("://").substringBefore('/') }
                applyImportedM3u(raw, label, mode)
            }.onFailure {
                _messages.tryEmit(getString(R.string.error_import_failed))
            }
            _uiState.update { it.copy(isImporting = false) }
        }
    }

    fun importFromPastedText(text: String, mode: PlaylistImportMode) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, showPasteDialog = false) }
            runCatching {
                applyImportedM3u(text, "Yapışdırılmış siyahı", mode)
            }.onFailure {
                _messages.tryEmit(getString(R.string.error_import_failed))
            }
            _uiState.update { it.copy(isImporting = false) }
        }
    }

    private suspend fun applyImportedM3u(
        incomingRaw: String,
        sourceLabel: String,
        mode: PlaylistImportMode,
    ) {
        val incomingChannels = repository.parseChannels(incomingRaw)
        if (incomingChannels.isEmpty()) {
            _messages.tryEmit(getString(R.string.error_empty_playlist))
            return
        }

        val combinedRaw = if (mode == PlaylistImportMode.APPEND) {
            val currentRaw = repository.getCurrentRawM3u().trimEnd()
            val cleanedIncoming = incomingRaw.lines()
                .filterNot { it.trim().equals("#EXTM3U", ignoreCase = true) }
                .joinToString("\n")
                .trim()
            "$currentRaw\n$cleanedIncoming"
        } else {
            val trimmed = incomingRaw.trim()
            if (trimmed.startsWith("#EXTM3U", ignoreCase = true)) trimmed else "#EXTM3U\n$trimmed"
        }

        repository.saveCustomPlaylist(combinedRaw, sourceLabel)
        val total = repository.parseChannels(combinedRaw).size
        _uiState.update { it.copy(selectedCategory = IptvUiState.ALL_CATEGORIES) }
        _messages.tryEmit(getString(R.string.msg_playlist_loaded, total))
    }

    fun resetToDefaultPlaylist() {
        viewModelScope.launch {
            repository.resetToDefaultPlaylist()
            _uiState.update {
                it.copy(
                    selectedCategory = IptvUiState.ALL_CATEGORIES,
                    showImportSheet = false,
                )
            }
            _messages.tryEmit(getString(R.string.msg_playlist_reset))
        }
    }

    fun notifyPipUnsupported() {
        _messages.tryEmit(getString(R.string.msg_pip_unsupported))
    }

    private fun getString(resId: Int, vararg args: Any): String {
        return getApplication<Application>().getString(resId, *args)
    }

    override fun onCleared() {
        playerManager.release()
        super.onCleared()
    }
}
