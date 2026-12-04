package de.waehrungsrechner.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import kotlin.math.roundToInt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.waehrungsrechner.BuildConfig
import de.waehrungsrechner.data.Currencies
import de.waehrungsrechner.data.Fmt
import de.waehrungsrechner.data.RateSource
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log10
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, tr(S.BACK)) }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = AppColors.Bg,
            titleContentColor = AppColors.OnBg,
            navigationIconContentColor = AppColors.OnBg,
            actionIconContentColor = AppColors.OnBg,
        )
    )
}

// ---------------- Währungsauswahl ----------------

@Composable
fun PickerScreen(
    selected: List<String>,
    available: Set<String>?,
    title: String,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    Scaffold(
        containerColor = AppColors.Bg,
        topBar = { AppTopBar(title, onBack) }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                placeholder = { Text(tr(S.SEARCH)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
            )
            val q = query.trim()
            val loc = I18n.locale
            val list = Currencies.all.filter {
                q.isEmpty() || it.code.contains(q, ignoreCase = true) ||
                        it.name.contains(q, ignoreCase = true) ||
                        Currencies.displayName(it.code, loc).contains(q, ignoreCase = true)
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(list, key = { it.code }) { c ->
                    val missing = available != null && c.code !in available
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(c.code) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.flag, fontSize = 28.sp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.code, color = AppColors.OnBg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                Currencies.displayName(c.code, loc).let { n -> if (missing) n + " · " + tr(S.NO_RATE) else n },
                                color = AppColors.TextGray, fontSize = 14.sp
                            )
                        }
                        if (c.code in selected) {
                            Icon(Icons.Filled.Check, null, tint = AppColors.GreenLight)
                        }
                    }
                    HorizontalDivider(color = Color(0xFF2C2C2E))
                }
            }
        }
    }
}

// ---------------- Einstellungen ----------------

@Composable
fun SettingsScreen(state: UiState, vm: ConverterViewModel, onBack: () -> Unit) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setHeaderPhoto(uri)
    }
    var editQuick by remember { mutableStateOf<Int?>(null) }
    var showLang by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AppColors.Bg,
        topBar = { AppTopBar(tr(S.SETTINGS), onBack) }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding()
        ) {
            SectionTitle(tr(S.LANGUAGE))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.RowActive)
                    .clickable { showLang = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Language, null, tint = AppColors.GreenLight)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (state.language == "system") tr(S.SYSTEM_LANG)
                    else I18n.languages.firstOrNull { it.first == state.language }?.second ?: state.language,
                    color = AppColors.OnRow, fontSize = 17.sp, modifier = Modifier.weight(1f)
                )
                Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.TextGray)
            }
            if (showLang) {
                LanguageDialog(
                    current = state.language,
                    onPick = { code -> vm.setLanguage(code); showLang = false },
                    onDismiss = { showLang = false }
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle(tr(S.RATE_SOURCE))
            RadioRow(
                selected = state.source == RateSource.MARKET,
                title = tr(S.MARKET),
                subtitle = tr(S.MARKET_SUB),
                onClick = { vm.setSource(RateSource.MARKET) }
            )
            RadioRow(
                selected = state.source == RateSource.NBRB,
                title = tr(S.NBRB),
                subtitle = tr(S.NBRB_SUB),
                onClick = { vm.setSource(RateSource.NBRB) }
            )

            Spacer(Modifier.height(20.dp))
            SectionTitle(tr(S.DECIMALS))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0, 2, 4, 6).forEach { d ->
                    val sel = state.decimals == d
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AppColors.GreenDark else AppColors.RowActive)
                            .border(1.dp, if (sel) AppColors.GreenLight else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { vm.setDecimals(d) }
                            .padding(horizontal = 22.dp, vertical = 12.dp)
                    ) {
                        Text("$d", color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.setAutoRefresh(!state.autoRefresh) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr(S.AUTO_REFRESH), color = AppColors.OnBg, fontSize = 17.sp)
                    Text(tr(S.AUTO_REFRESH_SUB), color = AppColors.TextGray, fontSize = 13.sp)
                }
                Switch(checked = state.autoRefresh, onCheckedChange = { vm.setAutoRefresh(it) })
            }

            // ---------- Aussehen ----------
            Spacer(Modifier.height(24.dp))
            SectionTitle(tr(S.ACCENT))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemeOptions.accents.forEachIndexed { i, (_, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    3.dp,
                                    if (state.accent == i) Color.White else Color.Transparent,
                                    CircleShape
                                )
                                .clickable { vm.setAccent(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.accent == i) Icon(Icons.Filled.Check, null, tint = Color.White)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(tr(S.BG_COLOR))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeOptions.backgrounds.forEachIndexed { i, bg ->
                    val sel = state.bgStyle == i
                    Column(
                        Modifier
                            .width(78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg.bg)
                            .border(
                                2.dp,
                                if (sel) AppColors.GreenLight else Color(0xFF444444),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { vm.setBgStyle(i) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(bg.rowActive)
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(bg.key)
                        )
                    }
                }
            }

            // ---------- Eigene Hex-Farben ----------
            Spacer(Modifier.height(20.dp))
            SectionTitle(tr(S.CUSTOM_COLORS))
            Text(tr(S.CUSTOM_HINT), color = AppColors.TextGray, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            HexColorRow(tr(S.ACCENT), state.hexAccent, AppColors.GreenLight) {
                vm.setHex(ConverterViewModel.HexTarget.ACCENT, it)
            }
            HexColorRow(tr(S.BG_COLOR), state.hexBg, AppColors.Bg) {
                vm.setHex(ConverterViewModel.HexTarget.BG, it)
            }
            HexColorRow(tr(S.ROWS), state.hexRow, AppColors.RowDark) {
                vm.setHex(ConverterViewModel.HexTarget.ROW, it)
            }
            HexColorRow(tr(S.KEYPAD), state.hexKey, AppColors.KeyBg) {
                vm.setHex(ConverterViewModel.HexTarget.KEY, it)
            }
            TextButton(onClick = { vm.resetHex() }) {
                Text(tr(S.RESET), color = AppColors.GreenLight)
            }

            Spacer(Modifier.height(12.dp))
            SectionTitle(tr(S.HEADER_IMAGE))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeaderPresets.presets.forEachIndexed { i, preset ->
                    HeaderTile(
                        title = "",
                        selected = state.header == "preset:$i",
                        onClick = { vm.setHeader("preset:$i") }
                    ) {
                        LandscapeBackground(preset, Modifier.fillMaxSize())
                    }
                }
                HeaderTile(
                    title = tr(S.PLAIN),
                    selected = state.header == HeaderPresets.PLAIN,
                    onClick = { vm.setHeader(HeaderPresets.PLAIN) }
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(AppColors.GreenDark)
                    )
                }
                HeaderTile(
                    title = tr(S.OWN_PHOTO),
                    selected = state.header == HeaderPresets.PHOTO,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    val bmp = if (state.header == HeaderPresets.PHOTO) rememberHeaderBitmap(state.headerVersion) else null
                    if (bmp != null) {
                        Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(AppColors.RowActive),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, tint = AppColors.OnRow)
                        }
                    }
                }
            }
            if (state.header == HeaderPresets.PHOTO) {
                Text(
                    tr(S.PHOTO_HINT),
                    color = AppColors.TextGray, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(S.OPACITY), color = AppColors.OnBg, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text("${(state.headerAlpha * 100).roundToInt()} %", color = AppColors.TextGray, fontSize = 15.sp)
            }
            Slider(
                value = state.headerAlpha,
                onValueChange = { vm.setHeaderAlpha(it) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = AppColors.GreenLight,
                    activeTrackColor = AppColors.GreenLight,
                    inactiveTrackColor = AppColors.RowActive
                )
            )

            // ---------- Schnellwahl ----------
            Spacer(Modifier.height(24.dp))
            SectionTitle(tr(S.QUICK_BUTTONS))
            Text(
                tr(S.QUICK_BUTTONS_SUB),
                color = AppColors.TextGray, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.quickValues.forEachIndexed { i, v ->
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(AppColors.RowActive)
                            .border(2.dp, AppColors.GreenLight, CircleShape)
                            .clickable { editQuick = i },
                        contentAlignment = Alignment.Center
                    ) {
                        val label = if (v.isBlank()) "+" else Fmt.number(v.toDoubleOrNull() ?: 0.0, 2)
                        Text(
                            label, color = AppColors.OnRow, fontWeight = FontWeight.Bold,
                            fontSize = if (label.length > 5) 13.sp else 17.sp, maxLines = 1
                        )
                    }
                }
            }
            editQuick?.let { i ->
                QuickEditDialog(
                    initial = state.quickValues.getOrElse(i) { "" },
                    onDismiss = { editQuick = null },
                    onSave = { v -> vm.setQuick(i, v); editQuick = null }
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle(tr(S.DATA))
            val snap = state.snapshot
            if (snap == null) {
                Text(tr(S.NO_RATES), color = AppColors.TextGray)
            } else {
                InfoLine(tr(S.SOURCE), snap.sourceLabel)
                InfoLine(tr(S.RATE_DATE), snap.dataDate.ifEmpty { "–" })
                InfoLine(
                    tr(S.FETCHED),
                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT).format(Date(snap.fetchedAt))
                )
                InfoLine(tr(S.CURRENCIES), snap.rates.size.toString())
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { vm.refresh() },
                enabled = !state.loading,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.GreenLight)
            ) {
                Text(if (state.loading) tr(S.REFRESHING) else tr(S.REFRESH_NOW))
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle(tr(S.USAGE))
            Text(
                tr(S.USAGE_TEXT),
                color = AppColors.TextGray, fontSize = 14.sp, lineHeight = 22.sp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                tr(S.PRIVACY),
                color = AppColors.TextGray, fontSize = 13.sp
            )

            // ---------- Unterstützen (nur GitHub-Version) ----------
            if (BuildConfig.DONATIONS) {
                Spacer(Modifier.height(24.dp))
                DonationSection()
            }

            // ---------- Datenquellen, Rechtliches, Lizenzen ----------
            Spacer(Modifier.height(8.dp))
            LegalSection()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HeaderTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(96.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
        ) {
            preview()
            // Rahmen über der Vorschau zeichnen
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        3.dp,
                        if (selected) AppColors.GreenLight else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
            )
        }
        if (title.isNotEmpty()) Text(title, color = AppColors.TextGray, fontSize = 11.sp)
    }
}

@Composable
private fun HexColorRow(label: String, value: String, current: Color, onChange: (String) -> Unit) {
    val valid = value.isEmpty() || AppColors.parseHex(value) != null
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(current)
                .border(1.dp, AppColors.TextGray, RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.width(12.dp))
        Text(label, color = AppColors.OnBg, fontSize = 15.sp, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.width(140.dp),
            singleLine = true,
            isError = !valid,
            placeholder = { Text("#RRGGBB", fontSize = 14.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(
                color = AppColors.OnBg, fontSize = 15.sp, fontFamily = FontFamily.Monospace
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
        )
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(label, color = AppColors.TextGray, modifier = Modifier.width(120.dp), fontSize = 14.sp)
        Text(value, color = AppColors.OnBg, fontSize = 14.sp)
    }
}

@Composable
private fun RadioRow(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(title, color = AppColors.OnBg, fontSize = 17.sp)
            Text(subtitle, color = AppColors.TextGray, fontSize = 13.sp)
        }
    }
}

// ---------------- Kursverlauf ----------------

@Composable
fun ChartScreen(
    base: String,
    target: String,
    decimals: Int,
    currentRate: (String, String) -> Double?,
    load: suspend (String, String, Int) -> List<Pair<LocalDate, Double>>,
    onBack: () -> Unit,
) {
    var inverted by remember { mutableStateOf(false) }
    var days by remember { mutableIntStateOf(30) }
    var points by remember { mutableStateOf<List<Pair<LocalDate, Double>>?>(null) }
    var failed by remember { mutableStateOf(false) }

    val b = if (inverted) target else base
    val t = if (inverted) base else target
    val shownDecimals = maxOf(decimals, 4)

    LaunchedEffect(b, t, days) {
        points = null
        failed = false
        val r = runCatching { load(b, t, days) }.getOrNull()
        if (r == null || r.size < 2) failed = true
        points = r ?: emptyList()
    }

    Scaffold(
        containerColor = AppColors.Bg,
        topBar = {
            AppTopBar("$b → $t", onBack) {
                IconButton(onClick = { inverted = !inverted }) {
                    Icon(Icons.Filled.SwapHoriz, tr(S.SWAP))
                }
            }
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            val now = currentRate(b, t)
            Text(
                "1 $b = " + (now?.let { Fmt.number(it, shownDecimals) } ?: "—") + " $t",
                color = AppColors.OnBg, fontSize = 26.sp, fontWeight = FontWeight.Bold
            )
            val p = points
            if (p != null && p.size >= 2) {
                val first = p.first().second
                val last = p.last().second
                val change = (last - first) / first * 100
                Text(
                    (if (change >= 0) "+" else "") + String.format(Locale.GERMANY, "%.2f", change) +
                            " % · " + periodLong(days),
                    color = if (change >= 0) AppColors.Up else AppColors.Down,
                    fontSize = 16.sp
                )
            } else {
                Text(" ", fontSize = 16.sp)
            }

            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PERIODS.forEach { d ->
                    val sel = d == days
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) AppColors.GreenDark else AppColors.RowActive)
                            .clickable { days = d }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(periodShort(d), color = AppColors.OnRow, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.RowDark)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    p == null -> CircularProgressIndicator(color = AppColors.GreenLight)
                    failed -> Text(
                        tr(S.UNAVAILABLE),
                        color = AppColors.TextGray
                    )
                    else -> LineChart(p, Modifier.fillMaxSize())
                }
            }

            if (p != null && p.size >= 2) {
                val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(p.first().first.format(fmt), color = AppColors.TextGray, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text(p.last().first.format(fmt), color = AppColors.TextGray, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                val values = p.map { it.second }
                InfoLine(tr(S.HIGH), Fmt.number(values.max(), shownDecimals) + " $t")
                InfoLine(tr(S.LOW), Fmt.number(values.min(), shownDecimals) + " $t")
                InfoLine(tr(S.AVG), Fmt.number(values.average(), shownDecimals) + " $t")
            }
        }
    }
}

/** Zeiträume in Tagen, 0 = maximal (ab 2000) */
private val PERIODS = listOf(7, 30, 90, 365, 3 * 365, 5 * 365, 10 * 365, 0)

private fun periodShort(d: Int): String = when {
    d == 0 -> tr(S.MAX)
    d < 365 -> "$d" + tr(S.DAY_SHORT)
    else -> "${d / 365}" + tr(S.YEAR_SHORT)
}

private fun periodLong(d: Int): String = when {
    d == 0 -> tr(S.MAX)
    d < 365 -> "$d " + tr(S.DAYS)
    else -> "${d / 365} " + tr(S.YEARS)
}

@Composable
private fun LanguageDialog(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val options = listOf("system" to tr(S.SYSTEM_LANG)) + I18n.languages
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(S.LANGUAGE)) },
        text = {
            LazyColumn(Modifier.height(420.dp)) {
                items(options, key = { it.first }) { (code, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(code) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = code == current, onClick = { onPick(code) })
                        Text(name, color = AppColors.OnRow, fontSize = 17.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) } }
    )
}

@Composable
private fun LineChart(points: List<Pair<LocalDate, Double>>, modifier: Modifier) {
    val values = points.map { it.second }
    val min = values.min()
    val max = values.max()
    val range = (max - min).takeIf { it > 0 } ?: (abs(max) * 0.01).takeIf { it > 0 } ?: 1.0
    val lo = min - range * 0.06
    val hi = max + range * 0.06
    // 4 Achsenwerte von oben nach unten
    val step = (hi - lo) / 3
    val yDecimals = ceil(-log10(step)).toInt().plus(1).coerceIn(0, 6)
    val yLabels = (3 downTo 0).map { Fmt.number(lo + step * it, yDecimals) }

    val first = points.first().first
    val last = points.last().first
    val spanDays = ChronoUnit.DAYS.between(first, last).coerceAtLeast(1)
    val xFmt = DateTimeFormatter.ofPattern(
        when {
            spanDays > 3 * 365 -> "yyyy"
            spanDays > 120 -> "MM.yy"
            else -> "dd.MM."
        }
    )
    val xLabels = (0..3).map { i -> first.plusDays(spanDays * i / 3).format(xFmt) }

    val axisWidth = 58.dp
    val labelPad = 7.dp
    val gridColor = Color(0xFF2E2F33)
    val accent = AppColors.GreenLight

    Column(modifier) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Y-Achse
            Column(
                Modifier
                    .width(axisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yLabels.forEach {
                    Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1, lineHeight = 14.sp)
                }
            }
            Canvas(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val pad = labelPad.toPx()
                val w = size.width
                val h = size.height - 2 * pad
                fun y(v: Double) = (pad + h - (v - lo) / (hi - lo) * h).toFloat()
                val stepX = w / (values.size - 1)

                // Gitter: waagerecht passend zu den Y-Werten, senkrecht passend zu den Daten
                for (i in 0..3) {
                    val gy = pad + h * i / 3f
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    val gx = w * i / 3f
                    drawLine(gridColor, Offset(gx, pad), Offset(gx, pad + h), strokeWidth = 1f)
                }

                val line = Path()
                values.forEachIndexed { i, v ->
                    val x = i * stepX
                    if (i == 0) line.moveTo(x, y(v)) else line.lineTo(x, y(v))
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(w, pad + h)
                    lineTo(0f, pad + h)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
                drawPath(line, accent, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(Color.White, radius = 7f, center = Offset(w, y(values.last())))
                drawCircle(accent, radius = 4.5f, center = Offset(w, y(values.last())))
            }
        }
        // X-Achse
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = axisWidth, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabels.forEach { Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1) }
        }
    }
}
