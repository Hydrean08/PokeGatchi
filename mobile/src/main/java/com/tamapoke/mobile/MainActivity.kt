package com.tamapoke.mobile

import android.Manifest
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.tamapoke.mobile.engine.BattleSnapshot
import com.tamapoke.mobile.engine.PetSnapshot
import com.tamapoke.mobile.engine.TamaPokeEngine
import com.tamapoke.mobile.platform.PhoneNotificationScheduler
import com.tamapoke.mobile.platform.StepTracker
import com.tamapoke.mobile.platform.TamaPokeWidgetProvider
import com.tamapoke.mobile.platform.WidgetStateStore
import com.tamapoke.mobile.ui.screens.BattleScreen
import com.tamapoke.mobile.ui.screens.HomeScreen
import com.tamapoke.mobile.ui.screens.PokedexScreen
import com.tamapoke.mobile.ui.screens.SettingsScreen
import com.tamapoke.mobile.ui.screens.StarterScreen
import com.tamapoke.mobile.ui.theme.TamaColors
import com.tamapoke.mobile.ui.theme.TamaPokeTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var stepTracker: StepTracker
    private var petState by mutableStateOf(PetSnapshot())
    private var battleState by mutableStateOf(BattleSnapshot())
    private var activeSprite by mutableStateOf<Bitmap?>(null)
    private var foeSprite by mutableStateOf<Bitmap?>(null)
    private var selectedTab by mutableIntStateOf(0)
    private var startedAtMs = 0L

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
        stepTracker = StepTracker(this) { delta ->
            if (TamaPokeEngine.getOptions().first && delta > 0) {
                TamaPokeEngine.addSteps(delta)
                refreshSnapshot()
            }
        }
        TamaPokeEngine.init(this)
        syncOptionsWithPermissions()
        refreshSnapshot()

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
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> HomeScreen(petState, activeSprite) { refreshSnapshot() }
                    1 -> BattleScreen(petState, battleState, activeSprite, foeSprite) { refreshSnapshot() }
                    2 -> PokedexScreen(petState)
                    3 -> SettingsScreen(petState, ::onToggleSteps, ::onToggleNotifs) { refreshSnapshot() }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        TamaPokeEngine.resume()
        PhoneNotificationScheduler.cancelAll(this, false)
        syncOptionsWithPermissions()
        if (TamaPokeEngine.getOptions().first) stepTracker.start()
        refreshSnapshot()
    }

    override fun onPause() {
        stepTracker.stop()
        TamaPokeEngine.pause()
        refreshSnapshot()
        publishWidgetAndAlerts()
        super.onPause()
    }

    override fun onDestroy() {
        TamaPokeEngine.releaseAudio()
        super.onDestroy()
    }

    private fun refreshSnapshot() {
        val pet = TamaPokeEngine.readPetSnapshot()
        val battle = TamaPokeEngine.readBattleSnapshot()
        val tMs = ((System.currentTimeMillis() - startedAtMs) and 0x7FFFFFFFL).toInt()
        val act = when {
            battle.isOpen && battle.playerAnimAtk -> TamaPokeEngine.ACT_ATTACK
            battle.isOpen && battle.playerAnimHurt -> TamaPokeEngine.ACT_HURT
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
}
