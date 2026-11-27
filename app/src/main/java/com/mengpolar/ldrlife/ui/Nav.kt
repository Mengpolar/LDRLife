package com.mengpolar.ldrlife.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mengpolar.ldrlife.R
import com.mengpolar.ldrlife.session.Phase
import com.mengpolar.ldrlife.session.Session
import com.mengpolar.ldrlife.ui.components.FloatingHeartsLayer
import com.mengpolar.ldrlife.ui.components.UpdateDialog
import com.mengpolar.ldrlife.ui.components.rememberUpdater
import com.mengpolar.ldrlife.ui.screens.ChatScreen
import com.mengpolar.ldrlife.ui.screens.HapticScreen
import com.mengpolar.ldrlife.ui.screens.HomeScreen
import com.mengpolar.ldrlife.ui.screens.MapScreen
import com.mengpolar.ldrlife.ui.screens.PairScreen
import com.mengpolar.ldrlife.ui.screens.SettingsScreen
import com.mengpolar.ldrlife.ui.screens.SetupScreen

/** 底部导航覆盖的主级路由 */
private val MAIN_ROUTES = setOf("home", "chat", "map", "settings")

@Composable
fun AppRoot(session: Session) {
    val nav = rememberNavController()
    val phase = session.phase.collectAsState().value
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route
    Scaffold(
        bottomBar = {
            // 主级页面显示底部导航：对话 / 距离 / 设置
            if (route in MAIN_ROUTES) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == "chat",
                        onClick = { nav.navigateTo("chat") },
                        icon = { Icon(painterResource(R.drawable.ic_nav_chat), contentDescription = null) },
                        label = { Text("对话") },
                    )
                    NavigationBarItem(
                        selected = route == "map",
                        onClick = { nav.navigateTo("map") },
                        icon = { Icon(Icons.Filled.Place, contentDescription = null) },
                        label = { Text("距离") },
                    )
                    NavigationBarItem(
                        selected = route == "settings",
                        onClick = { nav.navigateTo("settings") },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("设置") },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            NavHost(
                navController = nav,
                // 有打包配置的构建：永远自动连接，注册失败也在首页提示；仅"裸构建"才出现手动配置页
                startDestination = if (phase == Phase.UNCONFIGURED && session.embeddedConfig == null) "setup" else "home",
            ) {
                composable("setup") {
                    SetupScreen(session, onDone = {
                        nav.navigate("home") { popUpTo("setup") { inclusive = true } }
                    })
                }
                composable("home") {
                    HomeScreen(
                        session,
                        onPair = { nav.navigate("pair") },
                        onHaptic = { nav.navigate("haptic") },
                    )
                }
                composable("pair") { PairScreen(session, onBack = { nav.popBackStack() }) }
                composable("chat") { ChatScreen(session, onBack = { nav.popBackStack() }) }
                composable("map") { MapScreen(session, onBack = { nav.popBackStack() }) }
                composable("haptic") { HapticScreen(session, onBack = { nav.popBackStack() }) }
                composable("settings") { SettingsScreen(session, onBack = { nav.popBackStack() }) }
            }

            // 触摸爱心特效：全屏浮层，事件不消费，不影响任何下层交互
            FloatingHeartsLayer(Modifier.fillMaxSize())
        }
    }

    // 应用内更新对话框（全局唯一实例；首页横幅 / 设置页入口共用）
    UpdateDialog(rememberUpdater())
}

/** 底部导航切页：单顶复用 + 状态保存恢复，返回始终回到首页 */
private fun androidx.navigation.NavController.navigateTo(route: String) {
    navigate(route) {
        launchSingleTop = true
        popUpTo("home") { saveState = true }
        restoreState = true
    }
}
