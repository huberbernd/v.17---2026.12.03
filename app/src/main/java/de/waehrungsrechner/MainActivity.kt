package de.waehrungsrechner

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.waehrungsrechner.ui.AppColors
import de.waehrungsrechner.ui.AppTheme
import de.waehrungsrechner.ui.I18n
import de.waehrungsrechner.ui.S
import de.waehrungsrechner.ui.tr
import de.waehrungsrechner.ui.ChartScreen
import de.waehrungsrechner.ui.ConverterViewModel
import de.waehrungsrechner.ui.MainScreen
import de.waehrungsrechner.ui.PickerScreen
import de.waehrungsrechner.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        // Farben vor dem ersten Zeichnen setzen (kein Aufflackern)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        AppColors.accentIndex = prefs.getInt("accent", 0)
        AppColors.bgIndex = prefs.getInt("bgStyle", 0)
        I18n.lang = prefs.getString("language", "system") ?: "system"
        AppColors.applyCustom(
            prefs.getString("hexAccent", "") ?: "",
            prefs.getString("hexBg", "") ?: "",
            prefs.getString("hexRow", "") ?: "",
            prefs.getString("hexKey", "") ?: "",
        )
        setContent { AppTheme { App() } }
    }
}

sealed interface Screen {
    data object Main : Screen
    data object Settings : Screen
    data class Picker(val replaceIndex: Int?) : Screen
    data class Chart(val base: String, val target: String) : Screen
}

@Composable
fun App(vm: ConverterViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf<Screen>(Screen.Main) }
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, tr(it), Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    BackHandler(enabled = screen != Screen.Main) { screen = Screen.Main }

    when (val s = screen) {
        Screen.Main -> MainScreen(
            state = state,
            vm = vm,
            onSettings = { screen = Screen.Settings },
            onAdd = { screen = Screen.Picker(null) },
            onPick = { i -> screen = Screen.Picker(i) },
            onChart = { target -> screen = Screen.Chart(state.activeCode, target) },
        )

        Screen.Settings -> SettingsScreen(state = state, vm = vm, onBack = { screen = Screen.Main })

        is Screen.Picker -> PickerScreen(
            selected = state.selected,
            available = state.snapshot?.rates?.keys,
            title = if (s.replaceIndex == null) tr(S.ADD_CURRENCY) else tr(S.CHANGE_CURRENCY),
            onBack = { screen = Screen.Main },
            onPick = { code ->
                if (s.replaceIndex == null) vm.addCurrency(code) else vm.replaceCurrency(s.replaceIndex, code)
                screen = Screen.Main
            }
        )

        is Screen.Chart -> ChartScreen(
            base = s.base,
            target = s.target,
            decimals = state.decimals,
            currentRate = { b, t -> state.rate(b, t) },
            load = { b, t, days -> vm.history(b, t, days) },
            onBack = { screen = Screen.Main },
        )
    }
}
