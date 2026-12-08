package com.rigcheck.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.rigcheck.app.data.AppVm
import com.rigcheck.app.data.Catalog
import com.rigcheck.app.ui.C
import com.rigcheck.app.ui.CompareScreen
import com.rigcheck.app.ui.GamesScreen
import com.rigcheck.app.ui.HomeScreen
import com.rigcheck.app.ui.MyPcScreen
import com.rigcheck.app.ui.ResultScreen
import com.rigcheck.app.ui.RigTheme
import com.rigcheck.app.ui.SettingsScreen

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    GAMES("Games", Icons.Filled.List),
    PC("My PC", Icons.Filled.Build),
    COMPARE("Compare", Icons.Filled.Refresh),
    SETTINGS("Settings", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    private val vm: AppVm by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Catalog.load(applicationContext)
        setContent {
            RigTheme {
                var tab by rememberSaveable { mutableStateOf(Tab.HOME.name) }
                var openGameId by rememberSaveable { mutableStateOf<String?>(null) }
                val current = Tab.valueOf(tab)

                BackHandler(enabled = openGameId != null) { openGameId = null }

                Scaffold(
                    containerColor = C.Bg,
                    bottomBar = {
                        NavigationBar(containerColor = C.Surface) {
                            Tab.values().forEach { t ->
                                NavigationBarItem(
                                    selected = t == current && openGameId == null,
                                    onClick = { openGameId = null; tab = t.name },
                                    icon = { Icon(t.icon, contentDescription = t.label) },
                                    label = { Text(t.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = C.Text,
                                        selectedTextColor = C.Red,
                                        indicatorColor = C.RedDim,
                                        unselectedIconColor = C.Muted,
                                        unselectedTextColor = C.Muted
                                    )
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(C.Bg)
                            .padding(pad)
                            .statusBarsPadding()
                    ) {
                        val gid = openGameId
                        if (gid != null) {
                            ResultScreen(vm, gid) { openGameId = null }
                        } else when (current) {
                            Tab.HOME -> HomeScreen(
                                vm,
                                openGame = { openGameId = it },
                                goPc = { tab = Tab.PC.name },
                                goGames = { tab = Tab.GAMES.name }
                            )
                            Tab.GAMES -> GamesScreen(vm) { openGameId = it }
                            Tab.PC -> MyPcScreen(vm)
                            Tab.COMPARE -> CompareScreen(vm)
                            Tab.SETTINGS -> SettingsScreen(vm)
                        }
                    }
                }
            }
        }
    }
}
