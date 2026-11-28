package com.momo.dope

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import com.momo.dope.model.ThemeMode
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.momo.dope.ui.watermark
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.momo.dope.ui.Accent
import com.momo.dope.ui.Barlow
import com.momo.dope.ui.Bg
import com.momo.dope.ui.Ink
import com.momo.dope.ui.Muted
import com.momo.dope.ui.Panel
import com.momo.dope.ui.CardScreen
import com.momo.dope.ui.DopeTheme
import com.momo.dope.ui.EnvScreen
import com.momo.dope.ui.MoreScreen
import com.momo.dope.ui.ReticleScreen
import com.momo.dope.ui.SolveScreen

enum class Tab(val label: String, val icon: ImageVector) {
    SOLVE("Solve", Icons.Filled.GpsFixed),
    RETICLE("Reticle", Icons.Filled.Adjust),
    CARD("Card", Icons.Filled.TableRows),
    ENV("Env", Icons.Filled.Air),
    MORE("More", Icons.Filled.Menu),
}

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = when (vm.settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            // Status/navigation bar icons follow the app theme, not the phone's.
            DisposableEffect(dark) {
                val t = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            DopeTheme(dark) {
                var tabletop by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                        val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                        tabletop = fold != null && fold.state == FoldingFeature.State.HALF_OPENED && fold.orientation == FoldingFeature.Orientation.HORIZONTAL
                    }
                }
                LaunchedEffect(vm.settings.keepScreenOn) {
                    if (vm.settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                App(vm, tabletop)
            }
        }
    }
}

@Composable
fun App(vm: AppViewModel, tabletop: Boolean) {
    var tab by rememberSaveable { mutableStateOf(Tab.SOLVE) }
    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                for (t in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == t, onClick = { tab = t },
                        icon = { Icon(t.icon, t.label) }, label = { Text(t.label, fontFamily = Barlow) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Ink, indicatorColor = Accent.copy(alpha = 0.18f), unselectedIconColor = Muted, unselectedTextColor = Muted),
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).watermark("Fuck Brogan")) {
            when (tab) {
                Tab.SOLVE -> SolveScreen(vm, reticleOnTop = tabletop, onOpenEnv = { tab = Tab.ENV }, onOpenReticle = { tab = Tab.RETICLE })
                Tab.RETICLE -> ReticleScreen(vm)
                Tab.CARD -> CardScreen(vm, onPick = { tab = Tab.SOLVE })
                Tab.ENV -> EnvScreen(vm)
                Tab.MORE -> MoreScreen(vm)
            }
        }
    }
}
