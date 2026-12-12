package com.nexustools.genericui.examples.mediacatalog

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.feedback.ProgressBar
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.MainAppFragment
import com.nexustools.genericui.component.fragment.helper.HybridColumnFragment
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.HybridFoldMode
import com.nexustools.genericui.component.layout.HybridFullscreenPolicy
import com.nexustools.genericui.component.layout.HybridLayoutMode
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.surface.Card
import com.nexustools.genericui.component.typography.Badge
import com.nexustools.genericui.component.typography.Heading
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.enums.bootstrap.BorderRadiusStyle
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.FontWeight
import com.nexustools.genericui.enums.bootstrap.ShadowElevation
import com.nexustools.genericui.enums.bootstrap.SpacingScale
import com.nexustools.genericui.ext.dsl.bootstrap
import com.nexustools.genericui.ext.dsl.style
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.window.WindowConfiguration

/**
 * Responsive media catalog [HybridColumnFragment] demonstrating automatic layout adaptation
 * across three viewport postures:
 * - **Desktop / Tablet Landscape (`1280x800`)**: Multi-column split layout ([HybridLayoutMode.COLUMNS]).
 * - **Phone Landscape (`800x390`)**: Immersive 100% fullscreen primary media viewport ([HybridLayoutMode.FULLSCREEN]).
 * - **Phone Portrait (`390x844`)**: Single vertical flow with primary stage on top and tabbed panes below ([HybridLayoutMode.SINGLE]).
 */
@MainAppFragment
class AdaptiveMediaCatalogFragment : HybridColumnFragment(
    foldMode = HybridFoldMode.PIN_FIRST_COLUMN_TOP,
    fullscreenPolicy = HybridFullscreenPolicy.AUTO_PHONE_LANDSCAPE_AND_TABLET_LOCKED
) {

    val catalogChannels: List<CatalogChannelItem> = DEFAULT_CHANNELS

    var selectedChannel: CatalogChannelItem = catalogChannels.first()
        private set

    private val _playbackQueue = mutableListOf(
        catalogChannels[0],
        catalogChannels[1]
    )
    val playbackQueue: List<CatalogChannelItem>
        get() = _playbackQueue

    var isPlaying: Boolean = true
        private set

    var activeViewportConfig: WindowConfiguration = WindowConfiguration(widthPx = 1280, heightPx = 800)
        private set

    val desktopPostureButton: Button = Button("Desktop", BootstrapType.PRIMARY, BootstrapSize.SM).apply {
        id = "btn-posture-desktop"
        bootstrap {
            type = BootstrapType.PRIMARY
            size = BootstrapSize.SM
            fontWeight = FontWeight.SEMIBOLD
        }
        onClick = { applyViewportPosture(1280, 800) }
    }

    val phoneLandscapePostureButton: Button = Button("Landscape", BootstrapType.SECONDARY, BootstrapSize.SM).apply {
        id = "btn-posture-phone-landscape"
        bootstrap {
            type = BootstrapType.SECONDARY
            size = BootstrapSize.SM
        }
        onClick = { applyViewportPosture(800, 390) }
    }

    val phonePortraitPostureButton: Button = Button("Portrait", BootstrapType.SECONDARY, BootstrapSize.SM).apply {
        id = "btn-posture-phone-portrait"
        bootstrap {
            type = BootstrapType.SECONDARY
            size = BootstrapSize.SM
        }
        onClick = { applyViewportPosture(390, 844) }
    }

    val layoutModeBadge: Badge = Badge(HybridLayoutMode.COLUMNS.name, BootstrapType.INFO, pill = true).apply {
        id = "badge-layout-mode"
    }

    val viewportSizeBadge: Badge = Badge("1280x800", BootstrapType.SECONDARY, pill = true).apply {
        id = "badge-viewport-size"
    }

    val nowPlayingTitleLabel: Label = Label(selectedChannel.title).apply {
        id = "label-now-playing-title"
    }

    val nowPlayingGenreBadge: Badge = Badge(selectedChannel.genre, BootstrapType.PRIMARY, pill = true).apply {
        id = "badge-now-playing-genre"
    }

    val nowPlayingDurationLabel: Label = Label(selectedChannel.durationLabel).apply {
        id = "label-now-playing-duration"
    }

    val nowPlayingDescriptionLabel: Label = Label(selectedChannel.description).apply {
        id = "label-now-playing-description"
    }

    val transportStateBadge: Badge = Badge("PLAYING", BootstrapType.SUCCESS, pill = true).apply {
        id = "badge-transport-state"
    }

    val queueCountBadge: Badge = Badge("Queue: 2", BootstrapType.WARNING, pill = true).apply {
        id = "badge-queue-count"
    }

    val playPauseButton: Button = Button("Pause", BootstrapType.SUCCESS, BootstrapSize.SM).apply {
        id = "btn-transport-play-pause"
        bootstrap {
            type = BootstrapType.SUCCESS
            size = BootstrapSize.SM
            fontWeight = FontWeight.SEMIBOLD
        }
        style {
            accentColor = RgbaColor.fromHex("#7C3AED")
        }
        onClick = { togglePlayPause() }
    }

    val prevTrackButton: Button = Button("Prev Channel", BootstrapType.SECONDARY, BootstrapSize.SM, outline = true).apply {
        id = "btn-transport-prev"
        onClick = { skipToPreviousChannel() }
    }

    val nextTrackButton: Button = Button("Next Channel", BootstrapType.PRIMARY, BootstrapSize.SM, outline = true).apply {
        id = "btn-transport-next"
        onClick = { skipToNextChannel() }
    }

    val enqueueCurrentButton: Button = Button("Add Current to Queue", BootstrapType.INFO, BootstrapSize.SM).apply {
        id = "btn-queue-add-current"
        onClick = { enqueueChannelById(selectedChannel.id) }
    }

    val clearQueueButton: Button = Button("Clear Queue", BootstrapType.DANGER, BootstrapSize.SM).apply {
        id = "btn-queue-clear"
        onClick = { clearQueue() }
    }

    val queueSummaryLabel: Label = Label("").apply {
        id = "label-queue-summary"
    }

    val detailChannelIdLabel: Label = Label("ID: ${selectedChannel.id}").apply {
        id = "label-detail-channel-id"
    }

    val detailSynopsisLabel: Label = Label(selectedChannel.description).apply {
        id = "label-detail-synopsis"
    }

    private val queueItemsContainer = VStack(gap = SpacingScale.S2).apply {
        style.height = CssLength.px(340)
    }

    private val streamProgressBar = ProgressBar(
        progress = 0.64f,
        label = "LIVE STREAM  42:15"
    ).apply {
        id = "progress-now-playing"
    }

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)

        hybridColumnContainer.style.height = CssLength.px(752)
        hybridColumnLayout.columnsRow.style.height = CssLength.px(752)

        val primaryStage = buildPrimaryViewportStage()
        addColumn(id = "primary", title = "Now Playing", weight = 1.8f, component = primaryStage)
        addColumn(id = "channels", title = "Channels", weight = 1.0f, component = buildChannelsTabPane())
        addColumn(id = "queue", title = "Queue", weight = 1.0f, component = buildQueueTabPane())
        addColumn(id = "details", title = "Details", weight = 1.0f, component = buildDetailsTabPane())

        refreshNowPlayingAndTabs()
        syncPostureBadges()
    }

    /**
     * Simulates or applies a viewport configuration change (`widthPx` x `heightPx`) and triggers
     * [HybridColumnFragment.onConfigurationChanged].
     */
    fun applyViewportPosture(widthPx: Int, heightPx: Int) {
        val smallest = minOf(widthPx, heightPx)
        val config = WindowConfiguration(
            widthPx = widthPx,
            heightPx = heightPx,
            smallestScreenWidthDp = smallest
        )
        activeViewportConfig = config
        hybridColumnLayout.updateViewport(
            viewportWidthDp = widthPx,
            viewportHeightDp = heightPx,
            smallestScreenWidthDp = smallest,
            isMobileTarget = smallest < breakpointSpec.tabletSmallestWidthDp
        )
        if (isFullscreen() != hybridColumnLayout.isFullscreen) {
            setFullscreen(hybridColumnLayout.isFullscreen, getDisplayCutoutMode())
        }
        syncPostureBadges()
    }

    /**
     * Selects a channel by [channelId] as the active Now Playing item.
     */
    fun selectChannelById(channelId: String): Boolean {
        val found = catalogChannels.firstOrNull { it.id == channelId } ?: return false
        selectedChannel = found
        isPlaying = true
        refreshNowPlayingAndTabs()
        return true
    }

    /**
     * Appends the channel matching [channelId] to the playback queue if not already present.
     */
    fun enqueueChannelById(channelId: String): Boolean {
        val found = catalogChannels.firstOrNull { it.id == channelId } ?: return false
        if (_playbackQueue.none { it.id == found.id }) {
            _playbackQueue.add(found)
        }
        refreshNowPlayingAndTabs()
        return true
    }

    /**
     * Clears all items from the playback queue.
     */
    fun clearQueue() {
        _playbackQueue.clear()
        refreshNowPlayingAndTabs()
    }

    /**
     * Toggles media transport between `PLAYING` and `PAUSED`.
     */
    fun togglePlayPause() {
        isPlaying = !isPlaying
        refreshNowPlayingAndTabs()
    }

    /**
     * Advances to the next channel in the catalog.
     */
    fun skipToNextChannel() {
        val currentIdx = catalogChannels.indexOfFirst { it.id == selectedChannel.id }
        val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % catalogChannels.size
        selectedChannel = catalogChannels[nextIdx]
        isPlaying = true
        refreshNowPlayingAndTabs()
    }

    /**
     * Returns to the previous channel in the catalog.
     */
    fun skipToPreviousChannel() {
        val currentIdx = catalogChannels.indexOfFirst { it.id == selectedChannel.id }
        val prevIdx = if (currentIdx <= 0) catalogChannels.lastIndex else currentIdx - 1
        selectedChannel = catalogChannels[prevIdx]
        isPlaying = true
        refreshNowPlayingAndTabs()
    }

    override fun onConfigurationChanged(newConfig: WindowConfiguration) {
        super.onConfigurationChanged(newConfig)
        activeViewportConfig = newConfig
        syncPostureBadges()
    }

    private fun buildPrimaryViewportStage(): Container {
        val stage = VStack(gap = SpacingScale.S3).apply {
            id = "catalog-primary-stage"
            addClass("catalog-primary-stage")
        }

        val postureCard = Card("Viewport Posture Switcher").apply {
            addClass("catalog-posture-bar")
            bootstrap {
                padding = SpacingScale.S2
                borderRadius = BorderRadiusStyle.MEDIUM
            }
            val statusRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(Label("Mode:"))
                addChild(layoutModeBadge)
                addChild(Label("Viewport:"))
                addChild(viewportSizeBadge)
            }
            val buttonsRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(desktopPostureButton)
                addChild(phoneLandscapePostureButton)
                addChild(phonePortraitPostureButton)
            }
            addChild(statusRow)
            addChild(buttonsRow)
        }

        val nowPlayingCard = Card("Now Playing Viewport").apply {
            bootstrap {
                borderRadius = BorderRadiusStyle.LARGE
                shadow = ShadowElevation.SMALL
                padding = SpacingScale.S3
            }
            val metaRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(nowPlayingGenreBadge)
                addChild(nowPlayingDurationLabel)
                addChild(transportStateBadge)
                addChild(queueCountBadge)
            }
            addChild(nowPlayingTitleLabel)
            addChild(metaRow)
            addChild(streamProgressBar)
            addChild(nowPlayingDescriptionLabel)
        }

        val controlsCard = Card("Media Transport & Queue Controls").apply {
            addClass("catalog-transport-bar")
            bootstrap {
                padding = SpacingScale.S2
                borderRadius = BorderRadiusStyle.SMALL
            }
            val transportRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(prevTrackButton)
                addChild(playPauseButton)
                addChild(nextTrackButton)
            }
            val queueActionsRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(enqueueCurrentButton)
                addChild(clearQueueButton)
            }
            addChild(transportRow)
            addChild(queueActionsRow)
        }

        val postureInfoCard = Card("Responsive Breakpoint Rules").apply {
            addChild(Label("Desktop (1280x800): 4-Column Split"))
            addChild(Label("Landscape (800x390): Fullscreen Stage"))
            addChild(Label("Portrait (390x844): Pinned Top + Tabs"))
        }

        stage.addChild(Heading("Adaptive Media Catalog", level = 4))
        stage.addChild(postureCard)
        stage.addChild(nowPlayingCard)
        stage.addChild(controlsCard)
        stage.addChild(postureInfoCard)
        return stage
    }

    private fun buildChannelsTabPane(): Container {
        val pane = VStack(gap = SpacingScale.S2).apply {
            id = "tab-pane-channels"
        }
        pane.addChild(Heading("Live Catalog Channels (4)", level = 4))
        for (channel in catalogChannels) {
            val channelCard = Card(channel.title).apply {
                id = "channel-row-${channel.id}"
                addClass("catalog-channel-row")
            }
            val selectBtn = Button(
                text = "Play",
                type = BootstrapType.PRIMARY,
                size = BootstrapSize.SM
            ).apply {
                id = "btn-select-channel-${channel.id}"
                onClick = { selectChannelById(channel.id) }
            }
            val queueBtn = Button(
                text = "+ Queue",
                type = BootstrapType.INFO,
                size = BootstrapSize.SM,
                outline = true
            ).apply {
                id = "btn-enqueue-channel-${channel.id}"
                onClick = { enqueueChannelById(channel.id) }
            }
            val actionRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(selectBtn)
                addChild(queueBtn)
                addChild(Badge(channel.genre, BootstrapType.SECONDARY, pill = true))
                addChild(Label(channel.durationLabel))
            }
            channelCard.addChild(Label(channel.description))
            channelCard.addChild(actionRow)
            pane.addChild(channelCard)
        }
        return pane
    }

    private fun buildQueueTabPane(): Container {
        val pane = VStack(gap = SpacingScale.S2).apply {
            id = "tab-pane-queue"
        }
        val summaryCard = Card("Queue Overview").apply {
            addChild(queueSummaryLabel)
        }
        pane.addChild(Heading("Playback Queue", level = 4))
        pane.addChild(summaryCard)
        pane.addChild(queueItemsContainer)
        return pane
    }

    private fun buildDetailsTabPane(): Container {
        val pane = VStack(gap = SpacingScale.S2).apply {
            id = "tab-pane-details"
        }
        val streamInfoCard = Card("Active Stream Metadata").apply {
            addChild(detailChannelIdLabel)
            addChild(detailSynopsisLabel)
        }
        val codecProfileCard = Card("Technical Stream Profile").apply {
            val badgesRow = HStack(gap = SpacingScale.S2).apply {
                bootstrap.flexWrap = FlexWrap.WRAP
                addChild(Badge("4K UHD", BootstrapType.PRIMARY, pill = true))
                addChild(Badge("HDR10", BootstrapType.INFO, pill = true))
                addChild(Badge("60 FPS", BootstrapType.SUCCESS, pill = true))
            }
            addChild(badgesRow)
            addChild(Label("Video: AV1 Main 10-bit @ 18.4 Mbps"))
            addChild(Label("Audio: Opus 48 kHz Stereo (256 kbps)"))
            addChild(Label("Latency: Ultra-Low LL-HLS (1.2s)"))
        }
        val targetsCard = Card("Multiplatform Targets").apply {
            addChild(Label("Desktop: Windows, macOS, GTK, KDE, Swing"))
            addChild(Label("Mobile & Web: Android, iOS, Web Wasm/JS"))
        }
        pane.addChild(Heading("Channel Inspector", level = 4))
        pane.addChild(streamInfoCard)
        pane.addChild(codecProfileCard)
        pane.addChild(targetsCard)
        return pane
    }

    private fun refreshNowPlayingAndTabs() {
        nowPlayingTitleLabel.text = selectedChannel.title
        nowPlayingGenreBadge.text = selectedChannel.genre
        nowPlayingDurationLabel.text = selectedChannel.durationLabel
        nowPlayingDescriptionLabel.text = selectedChannel.description

        transportStateBadge.text = if (isPlaying) "PLAYING" else "PAUSED"
        transportStateBadge.bootstrap.type = if (isPlaying) BootstrapType.SUCCESS else BootstrapType.WARNING
        playPauseButton.text = if (isPlaying) "Pause" else "Play"
        streamProgressBar.label = "${if (isPlaying) "LIVE" else "PAUSED"}  ${selectedChannel.durationLabel}"

        queueCountBadge.text = "Queue: ${_playbackQueue.size}"
        queueSummaryLabel.text = if (_playbackQueue.isEmpty()) {
            "Queue is empty"
        } else {
            "Up Next (${_playbackQueue.size}): " + _playbackQueue.joinToString(", ") { it.title }
        }

        queueItemsContainer.clearChildren()
        for ((index, item) in _playbackQueue.withIndex()) {
            val isCurrent = item.id == selectedChannel.id
            val itemCard = Card("${index + 1}. ${item.title}").apply {
                val meta = HStack(gap = SpacingScale.S2).apply {
                    bootstrap.flexWrap = FlexWrap.WRAP
                    addChild(Badge(item.genre, BootstrapType.SECONDARY, pill = true))
                    addChild(Label(item.durationLabel))
                    addChild(
                        Badge(
                            if (isCurrent) "ACTIVE" else "UP NEXT",
                            if (isCurrent) BootstrapType.SUCCESS else BootstrapType.INFO,
                            pill = true
                        )
                    )
                }
                addChild(meta)
                addChild(Label(item.description))
            }
            queueItemsContainer.addChild(itemCard)
        }

        detailChannelIdLabel.text = "ID: ${selectedChannel.id} | Genre: ${selectedChannel.genre}"
        detailSynopsisLabel.text = selectedChannel.description
    }

    private fun syncPostureBadges() {
        val mode = layoutMode
        layoutModeBadge.text = mode.name
        viewportSizeBadge.text = "${activeViewportConfig.widthPx}x${activeViewportConfig.heightPx}"

        desktopPostureButton.bootstrap.type =
            if (mode == HybridLayoutMode.COLUMNS) BootstrapType.PRIMARY else BootstrapType.SECONDARY
        phoneLandscapePostureButton.bootstrap.type =
            if (mode == HybridLayoutMode.FULLSCREEN) BootstrapType.PRIMARY else BootstrapType.SECONDARY
        phonePortraitPostureButton.bootstrap.type =
            if (mode == HybridLayoutMode.SINGLE) BootstrapType.PRIMARY else BootstrapType.SECONDARY
    }

    companion object {
        val DEFAULT_CHANNELS: List<CatalogChannelItem> = listOf(
            CatalogChannelItem(
                id = "ch-synthwave",
                title = "Neon Horizon Live",
                genre = "Synthwave",
                durationLabel = "42:15",
                description = "4K HDR live visual synthwave broadcast with real-time shader backdrops."
            ),
            CatalogChannelItem(
                id = "ch-kotlin-conf",
                title = "Multiplatform UI Architecture",
                genre = "Engineering",
                durationLabel = "58:40",
                description = "Deep dive into single-codebase native rendering across 8 desktop, mobile, and web targets."
            ),
            CatalogChannelItem(
                id = "ch-lofi-studio",
                title = "Midnight Coding Beats",
                genre = "Lo-Fi",
                durationLabel = "01:24:00",
                description = "Continuous ambient instrumental stream curated for deep focus sessions."
            ),
            CatalogChannelItem(
                id = "ch-space-doc",
                title = "Orbital Telemetry Feed",
                genre = "Documentary",
                durationLabel = "36:10",
                description = "High-frame-rate earth observation camera feed with telemetry overlay."
            )
        )
    }
}
