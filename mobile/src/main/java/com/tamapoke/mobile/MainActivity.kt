package com.tamapoke.mobile

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import com.tamapoke.mobile.engine.BattleSnapshot
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.multiplayer.BluetoothBattleTransport
import com.tamapoke.mobile.multiplayer.LanBattleTransport
import com.tamapoke.mobile.multiplayer.LinkBattleController
import com.tamapoke.mobile.multiplayer.LinkBattleUiState
import com.tamapoke.mobile.multiplayer.LinkMode
import com.tamapoke.mobile.multiplayer.LinkTradeController
import com.tamapoke.mobile.multiplayer.LinkTradeUiState
import com.tamapoke.mobile.multiplayer.PeerDevice
import com.tamapoke.mobile.platform.AppUpdateState
import com.tamapoke.mobile.platform.AppUpdater
import com.tamapoke.mobile.platform.PhoneNotificationScheduler
import com.tamapoke.mobile.platform.PhoneWearSyncClient
import com.tamapoke.mobile.platform.RegionPackManager
import com.tamapoke.mobile.platform.StepTracker
import com.tamapoke.mobile.platform.TamaPokeWidgetProvider
import com.tamapoke.mobile.platform.UpdatePhase
import com.tamapoke.mobile.platform.WatchUpdatePusher
import com.tamapoke.mobile.platform.WeatherFetcher
import com.tamapoke.mobile.platform.WidgetStateStore
import com.tamapoke.mobile.ui.screens.BattleScreen
import com.tamapoke.mobile.ui.screens.HomeScreen
import com.tamapoke.mobile.ui.screens.LinkLobbySheet
import com.tamapoke.mobile.ui.screens.LinkTradeLobbySheet
import com.tamapoke.mobile.ui.screens.PokedexScreen
import com.tamapoke.mobile.ui.screens.SettingsScreen
import com.tamapoke.mobile.ui.screens.StarterScreen
import com.tamapoke.mobile.ui.theme.TamaColors
import com.tamapoke.mobile.ui.theme.TamaPokeTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var stepTracker: StepTracker
    private lateinit var linkController: LinkBattleController
    private lateinit var linkTradeController: LinkTradeController
    private var petState by mutableStateOf(PetSnapshot())
    private var battleState by mutableStateOf(BattleSnapshot())
    private var linkState by mutableStateOf(LinkBattleUiState())
    private var tradeState by mutableStateOf(LinkTradeUiState())
    private var activeLinkSheet by mutableStateOf(LinkMode.NONE)
    private var activeTradeSheet by mutableStateOf(LinkMode.NONE)
    private var pendingBtIsTrade = false
    private var watchStatus by mutableStateOf("Checking Watch connection…")
    private var syncMessage by mutableStateOf("")
    private var updateState by mutableStateOf(AppUpdateState())
    private var showInstallPermDialog by mutableStateOf(false)
    private var showGuide by mutableStateOf(false)
    private var watchInstalledVer by mutableStateOf("")
    private var watchUpdateStatus by mutableStateOf("")
    private var watchPushBusy by mutableStateOf(false)
    private var watchPushProgress by mutableStateOf<Float?>(null)
    private var weatherCity by mutableStateOf("")
    private var weatherStatus by mutableStateOf("Not configured")
    private var weatherBusy by mutableStateOf(false)
    private var packStatus by mutableStateOf("")
    private var packProgress by mutableStateOf<Float?>(null)
    private var packBusy by mutableStateOf(false)
    private var activeSprite by mutableStateOf<Bitmap?>(null)
    private var foeSprite by mutableStateOf<Bitmap?>(null)
    private var selectedTab by mutableIntStateOf(0)
    private var startedAtMs = 0L

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            TamaPokeEngine.reloadFromDisk()
            syncMessage = "Synced latest progress from Watch"
            refreshSnapshot()
        }
    }

    private val watchStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val msg = intent?.getStringExtra(WatchUpdatePusher.EXTRA_STATUS_MSG) ?: return
            applyWatchUpdateStatus(msg)
        }
    }

    private fun applyWatchUpdateStatus(msg: String) {
        watchUpdateStatus = msg
        if (WatchUpdatePusher.isTerminalStatus(msg)) {
            watchPushBusy = false
            watchPushProgress = null
            WatchUpdatePusher.requestWatchVersion(this)
        }
    }

    private val wearMsgListener = MessageClient.OnMessageReceivedListener { event ->
        runOnUiThread {
            when (event.path) {
                WatchUpdatePusher.PATH_VERSION_RES -> {
                    val raw = String(event.data, Charsets.UTF_8).split("|")
                    if (raw.size >= 2) {
                        watchInstalledVer = "Installed on watch: ${raw[0]} (${raw[1]})"
                        val apkName = updateState.watchApkName ?: ""
                        val tag = updateState.latestTag ?: ""
                        if (watchPushBusy && !WatchUpdatePusher.transferInFlight &&
                            watchUpdateStatus.startsWith("APK sent") &&
                            (apkName.isNotEmpty() || tag.isNotEmpty()) &&
                            !AppUpdater.isNewerRelease(raw[0], apkName, tag)
                        ) {
                            watchPushBusy = false
                            watchPushProgress = null
                            watchUpdateStatus = "Watch updated to ${raw[0]}!"
                        }
                    }
                }
                WatchUpdatePusher.PATH_UPDATE_STATUS -> {
                    val msg = String(event.data, Charsets.UTF_8)
                    WatchUpdatePusher.recordWatchStatus(this, msg)
                    applyWatchUpdateStatus(msg)
                }
            }
        }
    }

    private val btPermLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val ok = grants.values.all { it }
        if (ok) {
            if (pendingBtIsTrade) openTradeBluetoothLobby() else openBluetoothLobby()
        } else {
            Toast.makeText(this, "Bluetooth permissions denied", Toast.LENGTH_SHORT).show()
        }
    }

    private val stepsPermLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && stepTracker.isSupported()) {
            val (_, notifsOn) = TamaPokeEngine.getOptions()
            TamaPokeEngine.setOptions(true, notifsOn)
            stepTracker.resetBaseline()
            stepTracker.start()
            refreshSnapshot()
        } else {
            Toast.makeText(this, "Physical activity permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private val notifsPermLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (stepsOn, _) = TamaPokeEngine.getOptions()
            TamaPokeEngine.setOptions(stepsOn, true)
            PhoneNotificationScheduler.ensureChannel(this)
            refreshSnapshot()
        } else {
            Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startedAtMs = System.currentTimeMillis()
        linkController = LinkBattleController(
            onState = { st -> linkState = st },
            onMatchRecorded = {
                refreshSnapshot()
                PhoneWearSyncClient.pushSave(this)
            },
        )
        linkTradeController = LinkTradeController(
            onState = { st -> tradeState = st },
            onTradeCommitted = {
                refreshSnapshot()
                PhoneWearSyncClient.pushSave(this)
            },
        )
        stepTracker = StepTracker(this) { delta ->
            if (TamaPokeEngine.getOptions().first && delta > 0) {
                TamaPokeEngine.addSteps(delta)
                refreshSnapshot()
            }
        }
        TamaPokeEngine.init(this)
        syncOptionsWithPermissions()
        refreshSnapshot()
        val (instVer, instCode) = AppUpdater.readInstalledVersion(this)
        updateState = AppUpdateState(installedVersion = instVer, installedCode = instCode)
        val startTab = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1
        if (startTab in 0..3) selectedTab = startTab
        AppUpdater.checkForUpdate(this) { st ->
            if (st.phase == UpdatePhase.AVAILABLE) {
                updateState = st
                AppUpdater.notifyUpdateAvailable(this, st)
            }
        }

        setContent {
            TamaPokeTheme {
                LaunchedEffect(Unit) {
                    while (true) {
                        TamaPokeEngine.tick()
                        refreshSnapshot()
                        delay(100)
                    }
                }
                TamaPokeAppContent()
            }
        }
    }

    @Composable
    private fun TamaPokeAppContent() {
        if (petState.awaitingStarter) {
            StarterScreen { dex ->
                TamaPokeEngine.chooseStarter(dex)
                refreshSnapshot()
            }
            return
        }
        Scaffold(
            containerColor = TamaColors.CreamBg,
            bottomBar = {
                NavigationBar(containerColor = TamaColors.CardWhite) {
                    val tabs = listOf(
                        "Home" to Icons.Default.Home,
                        "Battle" to Icons.Default.SportsMma,
                        "Pokédex" to Icons.Default.GridView,
                        "Settings" to Icons.Default.Settings,
                    )
                    tabs.forEachIndexed { idx, (label, icon) ->
                        NavigationBarItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                if (idx == 3 && updateState.phase == UpdatePhase.AVAILABLE) {
                                    BadgedBox(badge = { Badge(containerColor = TamaColors.CrimsonBad) }) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> HomeScreen(petState, onOpenGuide = { showGuide = true }) { refreshSnapshot() }
                    1 -> BattleScreen(
                        pet = petState,
                        battle = battleState,
                        linkState = linkState,
                        tradeState = tradeState,
                        playerSprite = activeSprite,
                        foeSprite = foeSprite,
                        onOpenLink = ::openLinkSheet,
                        onOpenTrade = ::openTradeSheet,
                        onTradeSelectSlot = { linkTradeController.selectSlot(it) },
                        onTradeToggleAccept = { linkTradeController.toggleAccept() },
                        onTradeQuit = { linkTradeController.quit(); activeTradeSheet = LinkMode.NONE },
                        onLinkAction = { linkController.chooseAction(it) },
                        onLinkQuit = { linkController.quit(); activeLinkSheet = LinkMode.NONE },
                        onOpenGuide = { showGuide = true },
                        onRefresh = { refreshSnapshot() },
                    )
                    2 -> PokedexScreen(petState, onOpenGuide = { showGuide = true }) { refreshSnapshot() }
                    3 -> SettingsScreen(
                        pet = petState,
                        watchStatus = watchStatus,
                        syncMessage = syncMessage,
                        updateState = updateState,
                        watchInstalledVer = watchInstalledVer,
                        watchUpdateStatus = watchUpdateStatus,
                        watchPushBusy = watchPushBusy,
                        watchPushProgress = watchPushProgress,
                        weatherCity = weatherCity,
                        weatherStatus = weatherStatus,
                        weatherBusy = weatherBusy,
                        packStatus = packStatus,
                        packProgress = packProgress,
                        packBusy = packBusy,
                        onInstallPack = { slug ->
                            packBusy = true
                            RegionPackManager.installOnPhone(
                                this@MainActivity, slug,
                                onStatus = { packStatus = it },
                                onProgress = { packProgress = it },
                                onDone = { _, msg -> packBusy = false; packProgress = null; packStatus = msg; refreshSnapshot() },
                            )
                        },
                        onPushPackToWatch = { slug ->
                            packBusy = true
                            RegionPackManager.pushToWatch(
                                this@MainActivity, slug,
                                onStatus = { packStatus = it },
                                onProgress = { packProgress = it },
                                onDone = { _, msg -> packBusy = false; packProgress = null; packStatus = msg },
                            )
                        },
                        onSetWeatherCity = { q ->
                            weatherBusy = true
                            WeatherFetcher.setCityAndFetch(this@MainActivity, q) { _, msg ->
                                weatherBusy = false
                                weatherCity = WeatherFetcher.savedCity(this@MainActivity)
                                weatherStatus = msg
                                refreshSnapshot()
                            }
                        },
                        onToggleSteps = ::onToggleSteps,
                        onToggleNotifs = ::onToggleNotifs,
                        onCheckWatch = {
                            PhoneWearSyncClient.checkWatchStatus(this@MainActivity) { watchStatus = it }
                            WatchUpdatePusher.requestWatchVersion(this@MainActivity)
                        },
                        onSyncNow = {
                            syncMessage = "Syncing…"
                            PhoneWearSyncClient.syncNow(this@MainActivity) { syncMessage = it; refreshSnapshot() }
                        },
                        onCheckUpdate = ::checkAppUpdate,
                        onInstallUpdate = ::installAppUpdate,
                        onPushWatchUpdate = ::pushUpdateToWatch,
                        onOpenGuide = { showGuide = true },
                        onRefresh = { refreshSnapshot() },
                    )
                }
            }
        }
        if (showGuide) {
            com.tamapoke.mobile.ui.screens.GuideSheet(onDismiss = { showGuide = false })
        }
        if (activeLinkSheet != LinkMode.NONE && !linkState.isActive) {
            LinkLobbySheet(
                mode = activeLinkSheet,
                state = linkState,
                onHost = { flatLv50 -> startLinkHost(activeLinkSheet, flatLv50) },
                onScan = { startLinkScan(activeLinkSheet) },
                onJoinPeer = { peer -> joinLinkPeer(activeLinkSheet, peer) },
                onJoinManual = { ip, port ->
                    joinLinkPeer(LinkMode.LAN, PeerDevice("$ip:$port", ip, "$ip:$port", ip, port))
                },
                onDismiss = { activeLinkSheet = LinkMode.NONE; linkController.quit() },
            )
        }
        if (activeTradeSheet != LinkMode.NONE && !tradeState.isActive) {
            LinkTradeLobbySheet(
                mode = activeTradeSheet,
                state = tradeState,
                onHost = { val m = activeTradeSheet; activeTradeSheet = LinkMode.NONE; linkTradeController.host(newTransportFor(m), m) },
                onScan = { linkTradeController.startDiscovery(newTransportFor(activeTradeSheet), activeTradeSheet) },
                onJoinPeer = { peer -> val m = activeTradeSheet; activeTradeSheet = LinkMode.NONE; linkTradeController.join(newTransportFor(m), m, peer) },
                onJoinManual = { ip, port ->
                    activeTradeSheet = LinkMode.NONE
                    linkTradeController.join(newTransportFor(LinkMode.LAN), LinkMode.LAN, PeerDevice("$ip:$port", ip, "$ip:$port", ip, port))
                },
                onDismiss = { activeTradeSheet = LinkMode.NONE; linkTradeController.quit() },
            )
        }
        if (showInstallPermDialog) {
            AlertDialog(
                onDismissRequest = { showInstallPermDialog = false },
                title = { Text("Allow installs") },
                text = { Text("Android needs permission to install apps from PokeGatchi. Enable it in Settings, then press Update again.") },
                confirmButton = {
                    TextButton(onClick = { showInstallPermDialog = false; AppUpdater.openUnknownSourcesSettings(this@MainActivity) }) {
                        Text("Open Settings")
                    }
                },
                dismissButton = { TextButton(onClick = { showInstallPermDialog = false }) { Text("Cancel") } },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        if (tab in 0..3) selectedTab = tab
    }

    override fun onResume() {
        super.onResume()
        TamaPokeEngine.resume()
        PhoneNotificationScheduler.cancelAll(this, false)
        val filter = IntentFilter(PhoneWearSyncClient.ACTION_SAVE_SYNCED)
        val statusFilter = IntentFilter(WatchUpdatePusher.ACTION_WATCH_UPDATE_STATUS)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(syncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(watchStatusReceiver, statusFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(syncReceiver, filter)
            registerReceiver(watchStatusReceiver, statusFilter)
        }
        Wearable.getMessageClient(this).addListener(wearMsgListener)
        if (WatchUpdatePusher.lastStatusAtMs >= WatchUpdatePusher.pushStartedAtMs &&
            WatchUpdatePusher.lastStatusMsg.isNotEmpty()
        ) {
            applyWatchUpdateStatus(WatchUpdatePusher.lastStatusMsg)
        }
        WatchUpdatePusher.requestWatchVersion(this)
        PhoneWearSyncClient.checkWatchStatus(this) { watchStatus = it }
        PhoneWearSyncClient.pullLatest(this) { merged ->
            if (merged) runOnUiThread {
                TamaPokeEngine.reloadFromDisk()
                syncMessage = "Synced latest progress from Watch"
                refreshSnapshot()
            }
        }
        syncOptionsWithPermissions()
        weatherCity = WeatherFetcher.savedCity(this)
        weatherStatus = WeatherFetcher.savedStatus(this)
        WeatherFetcher.maybeAutoRefresh(this) {
            weatherStatus = WeatherFetcher.savedStatus(this)
            refreshSnapshot()
        }
        if (TamaPokeEngine.getOptions().first) stepTracker.start()
        refreshSnapshot()
    }

    override fun onPause() {
        stepTracker.stop()
        Wearable.getMessageClient(this).removeListener(wearMsgListener)
        try { unregisterReceiver(watchStatusReceiver) } catch (_: IllegalArgumentException) {}
        try { unregisterReceiver(syncReceiver) } catch (_: IllegalArgumentException) {}
        TamaPokeEngine.pause()
        refreshSnapshot()
        publishWidgetAndAlerts()
        PhoneWearSyncClient.pushSave(this)
        super.onPause()
    }

    override fun onDestroy() {
        linkController.quit()
        linkTradeController.quit()
        TamaPokeEngine.releaseAudio()
        super.onDestroy()
    }

    private fun refreshSnapshot() {
        val pet = TamaPokeEngine.readPetSnapshot()
        val battle = TamaPokeEngine.readBattleSnapshot()
        val tMs = ((System.currentTimeMillis() - startedAtMs) and 0x7FFFFFFFL).toInt()
        val act = when {
            (battle.isOpen && battle.playerAnimAtk) || linkState.playerAnimAtk -> TamaPokeEngine.ACT_ATTACK
            (battle.isOpen && battle.playerAnimHurt) || linkState.playerAnimHurt -> TamaPokeEngine.ACT_HURT
            pet.sleeping -> TamaPokeEngine.ACT_SLEEP
            pet.eating -> TamaPokeEngine.ACT_EAT
            pet.fullness < 25 || pet.joy < 25 || pet.hygiene < 25 -> TamaPokeEngine.ACT_HURT
            else -> TamaPokeEngine.ACT_IDLE
        }
        val foeAct = when {
            battle.foeAnimAtk -> TamaPokeEngine.ACT_ATTACK
            battle.foeAnimHurt -> TamaPokeEngine.ACT_HURT
            else -> TamaPokeEngine.ACT_IDLE
        }
        petState = pet
        battleState = battle
        activeSprite = TamaPokeEngine.renderActiveBitmap(act, tMs, 112)
        foeSprite = if (battle.isOpen) TamaPokeEngine.renderFoeBitmap(foeAct, tMs, 112) else null
    }

    private fun publishWidgetAndAlerts() {
        val icon = TamaPokeEngine.renderActiveBitmap(
            if (petState.sleeping) TamaPokeEngine.ACT_SLEEP else TamaPokeEngine.ACT_IDLE, 0, 64
        )
        WidgetStateStore.saveSnapshot(this, petState, icon)
        TamaPokeWidgetProvider.requestUpdate(this)
        if (petState.notifsEnabled && hasNotifPermission()) {
            PhoneNotificationScheduler.scheduleFromSnapshot(this, TamaPokeEngine.getNotifSchedule(), petState.name)
        } else {
            PhoneNotificationScheduler.cancelAll(this, true)
        }
    }

    private fun onToggleSteps(enable: Boolean) {
        val (_, notifsOn) = TamaPokeEngine.getOptions()
        if (!enable) {
            TamaPokeEngine.setOptions(false, notifsOn)
            stepTracker.stop()
            stepTracker.resetBaseline()
            refreshSnapshot()
            return
        }
        if (!stepTracker.isSupported()) {
            Toast.makeText(this, "No step sensor on device", Toast.LENGTH_SHORT).show()
            return
        }
        if (hasActivityPermission()) {
            TamaPokeEngine.setOptions(true, notifsOn)
            stepTracker.resetBaseline()
            stepTracker.start()
            refreshSnapshot()
        } else if (Build.VERSION.SDK_INT >= 29) {
            stepsPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    private fun onToggleNotifs(enable: Boolean) {
        val (stepsOn, _) = TamaPokeEngine.getOptions()
        if (!enable) {
            TamaPokeEngine.setOptions(stepsOn, false)
            PhoneNotificationScheduler.cancelAll(this, true)
            refreshSnapshot()
            return
        }
        if (hasNotifPermission()) {
            TamaPokeEngine.setOptions(stepsOn, true)
            PhoneNotificationScheduler.ensureChannel(this)
            refreshSnapshot()
        } else if (Build.VERSION.SDK_INT >= 33) {
            notifsPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun syncOptionsWithPermissions() {
        val (savedSteps, savedNotifs) = TamaPokeEngine.getOptions()
        val effSteps = savedSteps && hasActivityPermission() && stepTracker.isSupported()
        val effNotifs = savedNotifs && hasNotifPermission()
        if (effSteps != savedSteps || effNotifs != savedNotifs) TamaPokeEngine.setOptions(effSteps, effNotifs)
        if (effNotifs) PhoneNotificationScheduler.ensureChannel(this)
    }

    private fun hasActivityPermission(): Boolean =
        Build.VERSION.SDK_INT < 29 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    private fun hasNotifPermission(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openLinkSheet(mode: LinkMode) {
        if (mode == LinkMode.BLUETOOTH && !hasBtPermissions()) {
            if (Build.VERSION.SDK_INT >= 31) {
                pendingBtIsTrade = false
                btPermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
                return
            }
        }
        if (mode == LinkMode.BLUETOOTH) openBluetoothLobby()
        else {
            activeLinkSheet = LinkMode.LAN
            startLinkScan(LinkMode.LAN)
        }
    }

    private fun openTradeSheet(mode: LinkMode) {
        if (mode == LinkMode.BLUETOOTH && !hasBtPermissions()) {
            if (Build.VERSION.SDK_INT >= 31) {
                pendingBtIsTrade = true
                btPermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
                return
            }
        }
        if (mode == LinkMode.BLUETOOTH) openTradeBluetoothLobby()
        else {
            activeTradeSheet = LinkMode.LAN
            linkTradeController.startDiscovery(newTransportFor(LinkMode.LAN), LinkMode.LAN)
        }
    }

    private fun openTradeBluetoothLobby() {
        activeTradeSheet = LinkMode.BLUETOOTH
        linkTradeController.startDiscovery(newTransportFor(LinkMode.BLUETOOTH), LinkMode.BLUETOOTH)
    }

    private fun openBluetoothLobby() {
        activeLinkSheet = LinkMode.BLUETOOTH
        startLinkScan(LinkMode.BLUETOOTH)
    }

    private fun startLinkHost(mode: LinkMode, flatLv50: Boolean = false) {
        activeLinkSheet = LinkMode.NONE
        linkController.host(newTransportFor(mode), mode, petState, flatLv50)
    }

    private fun startLinkScan(mode: LinkMode) {
        linkController.startDiscovery(newTransportFor(mode), mode)
    }

    private fun joinLinkPeer(mode: LinkMode, peer: PeerDevice) {
        activeLinkSheet = LinkMode.NONE
        linkController.join(newTransportFor(mode), mode, peer, petState)
    }

    private fun newTransportFor(mode: LinkMode) =
        if (mode == LinkMode.LAN) LanBattleTransport(this) else BluetoothBattleTransport(this)

    private fun hasBtPermissions(): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED)

    private fun checkAppUpdate() {
        updateState = updateState.copy(phase = UpdatePhase.CHECKING, error = null)
        AppUpdater.checkForUpdate(this) { st ->
            updateState = st
            if (st.phase == UpdatePhase.AVAILABLE) AppUpdater.notifyUpdateAvailable(this, st)
        }
    }

    private fun installAppUpdate() {
        val url = updateState.downloadUrl ?: return
        if (!AppUpdater.canInstallPackages(this)) {
            showInstallPermDialog = true
            return
        }
        updateState = updateState.copy(phase = UpdatePhase.DOWNLOADING, progress = null, error = null)
        AppUpdater.downloadAndInstall(
            context = this,
            url = url,
            onProgress = { frac -> updateState = updateState.copy(phase = UpdatePhase.DOWNLOADING, progress = frac) },
            onLaunched = { updateState = updateState.copy(phase = UpdatePhase.INSTALLING, progress = 1f) },
            onError = { msg -> updateState = updateState.copy(phase = UpdatePhase.ERROR, error = msg) },
        )
    }

    private fun pushUpdateToWatch() {
        if (watchPushBusy) return
        val existingUrl = updateState.watchDownloadUrl
        if (!existingUrl.isNullOrEmpty()) {
            startWatchApkPush(existingUrl)
            return
        }
        watchPushBusy = true
        watchPushProgress = null
        watchUpdateStatus = "Checking latest Watch APK release…"
        AppUpdater.checkForUpdate(this) { st ->
            updateState = st
            val url = st.watchDownloadUrl
            if (url.isNullOrEmpty()) {
                watchPushBusy = false
                watchUpdateStatus = st.error ?: "No Watch APK in latest release"
            } else {
                startWatchApkPush(url)
            }
        }
    }

    private fun startWatchApkPush(url: String) {
        watchPushBusy = true
        watchPushProgress = null
        watchUpdateStatus = "Downloading Watch APK on phone…"
        AppUpdater.downloadWatchApk(
            context = this,
            url = url,
            onProgress = { frac -> watchPushProgress = frac },
            onReady = { file ->
                watchPushProgress = null
                WatchUpdatePusher.pushApkToWatch(
                    context = this,
                    apkFile = file,
                    onStatus = { msg -> watchUpdateStatus = msg },
                    onError = { msg -> watchPushBusy = false; watchUpdateStatus = msg },
                )
            },
            onError = { msg -> watchPushBusy = false; watchPushProgress = null; watchUpdateStatus = msg },
        )
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }
}
