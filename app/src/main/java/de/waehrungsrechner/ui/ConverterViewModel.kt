package de.waehrungsrechner.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.waehrungsrechner.data.Expr
import de.waehrungsrechner.data.Fmt
import de.waehrungsrechner.data.RateSnapshot
import de.waehrungsrechner.data.RateSource
import de.waehrungsrechner.data.RatesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class UiState(
    val selected: List<String>,
    val activeIndex: Int,
    val input: String,
    val snapshot: RateSnapshot?,
    val loading: Boolean = false,
    val keypadVisible: Boolean = true,
    val calcMode: Boolean = false,
    val decimals: Int = 4,
    val source: RateSource = RateSource.MARKET,
    val autoRefresh: Boolean = true,
    val accent: Int = 0,
    val bgStyle: Int = 0,
    val header: String = "preset:0",
    val headerVersion: Long = 0L,
    val quickValues: List<String> = DEFAULT_QUICK,
    val headerAlpha: Float = 1f,
    val language: String = "system",
    val hexAccent: String = "",
    val hexBg: String = "",
    val hexRow: String = "",
    val hexKey: String = "",
    val message: S? = null,
) {
    val activeCode: String get() = selected[activeIndex]

    val amount: Double get() = Expr.evaluate(input) ?: 0.0

    fun valueFor(index: Int): Double? {
        val rates = snapshot?.rates ?: return null
        val from = rates[activeCode] ?: return null
        val to = rates[selected[index]] ?: return null
        return amount / from * to
    }

    /** Kurs: 1 [base] = x [target] */
    fun rate(base: String, target: String): Double? {
        val rates = snapshot?.rates ?: return null
        val b = rates[base] ?: return null
        val t = rates[target] ?: return null
        return t / b
    }
}

val DEFAULT_QUICK = listOf("10", "25", "50", "100")

class ConverterViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = RatesRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        val s = _state.value
        if (s.autoRefresh || s.snapshot == null) refresh(silent = true)
    }

    private fun loadState(): UiState {
        val sel = (prefs.getString("selected", null) ?: "EUR,BYN,RUB,USD,PLN")
            .split(",").filter { it.length == 3 }.distinct()
            .ifEmpty { listOf("EUR", "BYN", "RUB", "USD") }
        val active = prefs.getInt("active", 1).coerceIn(0, sel.lastIndex)
        val input = prefs.getString("input", null)?.takeIf { Expr.evaluate(it) != null } ?: "100"
        return UiState(
            selected = sel,
            activeIndex = active,
            input = input,
            snapshot = repo.loadCached(),
            decimals = prefs.getInt("decimals", 4),
            source = runCatching { RateSource.valueOf(prefs.getString("source", "MARKET")!!) }
                .getOrDefault(RateSource.MARKET),
            autoRefresh = prefs.getBoolean("autoRefresh", true),
            accent = prefs.getInt("accent", 0),
            bgStyle = prefs.getInt("bgStyle", 0),
            header = prefs.getString("header", "preset:0") ?: "preset:0",
            headerVersion = prefs.getLong("headerVersion", 0L),
            quickValues = prefs.getString("quick", null)
                ?.split(";")
                ?.let { l -> List(4) { i -> l.getOrElse(i) { "" } } }
                ?: DEFAULT_QUICK,
            headerAlpha = prefs.getFloat("headerAlpha", 1f).coerceIn(0f, 1f),
            language = prefs.getString("language", "system") ?: "system",
            hexAccent = prefs.getString("hexAccent", "") ?: "",
            hexBg = prefs.getString("hexBg", "") ?: "",
            hexRow = prefs.getString("hexRow", "") ?: "",
            hexKey = prefs.getString("hexKey", "") ?: "",
        )
    }

    private fun persist() {
        val s = _state.value
        prefs.edit()
            .putString("selected", s.selected.joinToString(","))
            .putInt("active", s.activeIndex)
            .putString("input", s.input)
            .putInt("decimals", s.decimals)
            .putString("source", s.source.name)
            .putBoolean("autoRefresh", s.autoRefresh)
            .putInt("accent", s.accent)
            .putInt("bgStyle", s.bgStyle)
            .putString("header", s.header)
            .putLong("headerVersion", s.headerVersion)
            .putString("quick", s.quickValues.joinToString(";"))
            .putFloat("headerAlpha", s.headerAlpha)
            .putString("language", s.language)
            .putString("hexAccent", s.hexAccent)
            .putString("hexBg", s.hexBg)
            .putString("hexRow", s.hexRow)
            .putString("hexKey", s.hexKey)
            .apply()
    }

    private fun set(transform: (UiState) -> UiState) {
        _state.update(transform)
        persist()
    }

    // ---------- Kurse ----------

    fun refresh(silent: Boolean = false) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val snap = repo.fetch(_state.value.source)
                _state.update {
                    it.copy(snapshot = snap, loading = false, message = if (silent) null else S.MSG_UPDATED)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        message = if (it.snapshot != null) S.MSG_OFFLINE_CACHED
                        else S.MSG_OFFLINE_NONE
                    )
                }
            }
        }
    }

    suspend fun history(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        repo.history(base, target, days)

    fun clearMessage() = _state.update { it.copy(message = null) }

    // ---------- Tastatur ----------

    private fun currentNumber(input: String): String {
        val idx = input.indexOfLast { Expr.isOp(it) }
        return if (idx >= 0) input.substring(idx + 1) else input
    }

    fun digit(d: Char) = set { s ->
        if (s.input.length >= 30) return@set s
        val num = currentNumber(s.input)
        val newInput = when {
            num == "0" -> s.input.dropLast(1) + d
            num == "-0" -> s.input.dropLast(1) + d
            else -> s.input + d
        }
        s.copy(input = newInput)
    }

    fun dot() = set { s ->
        val num = currentNumber(s.input)
        when {
            num.contains('.') -> s
            num.isEmpty() || num == "-" -> s.copy(input = s.input + "0.")
            else -> s.copy(input = s.input + ".")
        }
    }

    fun operator(op: Char) = set { s ->
        val last = s.input.lastOrNull() ?: return@set s
        when {
            Expr.isOp(last) -> s.copy(input = s.input.dropLast(1) + op)
            last == '.' -> s.copy(input = s.input + "0" + op)
            else -> s.copy(input = s.input + op)
        }
    }

    fun backspace() = set { s ->
        val n = s.input.dropLast(1)
        s.copy(input = if (n.isEmpty() || n == "-") "0" else n)
    }

    fun clear() = set { it.copy(input = "0") }

    fun equalsKey() = set { s ->
        val v = Expr.evaluate(s.input)
        s.copy(input = if (v != null) Fmt.plain(v, 8) else s.input, calcMode = false)
    }

    fun toggleCalc() {
        if (_state.value.calcMode) equalsKey()
        else set { it.copy(calcMode = true, keypadVisible = true) }
    }

    fun hideKeypad() = set { s ->
        val v = Expr.evaluate(s.input)
        s.copy(
            keypadVisible = false,
            calcMode = false,
            input = if (v != null && Expr.hasOps(s.input)) Fmt.plain(v, 8) else s.input
        )
    }

    // ---------- Zeilen ----------

    fun selectRow(i: Int) = set { s ->
        if (i == s.activeIndex) return@set s.copy(keypadVisible = true)
        val v = s.valueFor(i)
        s.copy(
            activeIndex = i,
            input = if (v != null) Fmt.plain(v, s.decimals) else "0",
            keypadVisible = true,
            calcMode = false,
        )
    }

    fun addCurrency(code: String) = set { s ->
        if (code in s.selected) s else s.copy(selected = s.selected + code)
    }

    fun replaceCurrency(index: Int, code: String) = set { s ->
        val list = s.selected.toMutableList()
        val existing = list.indexOf(code)
        if (existing == index) return@set s
        if (existing >= 0) {
            list[existing] = list[index]
        }
        list[index] = code
        s.copy(selected = list)
    }

    fun removeCurrency(index: Int) = set { s ->
        if (s.selected.size <= 2) return@set s.copy(message = S.MSG_MIN_TWO)
        var input = s.input
        var active = s.activeIndex
        if (index == active) {
            val newActive = if (index == 0) 1 else 0
            val v = s.valueFor(newActive)
            input = if (v != null) Fmt.plain(v, s.decimals) else "0"
            active = newActive
        }
        val list = s.selected.toMutableList().also { it.removeAt(index) }
        if (active > index) active -= 1
        s.copy(selected = list, activeIndex = active.coerceIn(0, list.lastIndex), input = input)
    }

    fun move(index: Int, delta: Int) = set { s ->
        val j = index + delta
        if (j !in s.selected.indices) return@set s
        val list = s.selected.toMutableList()
        val tmp = list[index]; list[index] = list[j]; list[j] = tmp
        val active = when (s.activeIndex) {
            index -> j
            j -> index
            else -> s.activeIndex
        }
        s.copy(selected = list, activeIndex = active)
    }

    // ---------- Schnellwahl ----------

    /** Wert eines Schnellwahl-Buttons in die aktive Zeile übernehmen. */
    fun applyQuick(i: Int) = set { s ->
        val v = s.quickValues.getOrElse(i) { "" }
        if (v.isBlank()) return@set s
        val last = s.input.lastOrNull()
        if (s.calcMode && last != null && Expr.isOp(last)) {
            s.copy(input = s.input + v)          // im Rechnermodus nach Operator anhängen
        } else {
            s.copy(input = v)
        }
    }

    fun setQuick(i: Int, raw: String) = set { s ->
        val cleaned = raw.trim().replace(',', '.').replace(" ", "")
        val value = cleaned.toDoubleOrNull()
        val stored = if (value == null || value < 0 || !value.isFinite()) "" else Fmt.plain(value, 6)
        s.copy(quickValues = s.quickValues.toMutableList().also { it[i] = stored })
    }

    // ---------- Aussehen ----------

    fun setAccent(i: Int) {
        AppColors.accentIndex = i
        set { it.copy(accent = i) }
    }

    fun setBgStyle(i: Int) {
        AppColors.bgIndex = i
        set { it.copy(bgStyle = i) }
    }

    fun setHeader(h: String) = set { it.copy(header = h) }

    enum class HexTarget { ACCENT, BG, ROW, KEY }

    /** Eigene Hex-Farbe setzen (leer = Standard). Ungültige Eingaben bleiben stehen, wirken aber nicht. */
    fun setHex(target: HexTarget, raw: String) {
        val v = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
        set {
            when (target) {
                HexTarget.ACCENT -> it.copy(hexAccent = v)
                HexTarget.BG -> it.copy(hexBg = v)
                HexTarget.ROW -> it.copy(hexRow = v)
                HexTarget.KEY -> it.copy(hexKey = v)
            }
        }
        applyHex()
    }

    fun resetHex() {
        set { it.copy(hexAccent = "", hexBg = "", hexRow = "", hexKey = "") }
        applyHex()
    }

    private fun applyHex() {
        val s = _state.value
        AppColors.applyCustom(s.hexAccent, s.hexBg, s.hexRow, s.hexKey)
    }

    fun setHeaderAlpha(a: Float) = set { it.copy(headerAlpha = a.coerceIn(0f, 1f)) }

    fun setLanguage(code: String) {
        I18n.lang = code
        set { it.copy(language = code) }
    }

    /** Foto aus der Galerie verkleinert in den App-Speicher kopieren. */
    fun setHeaderPhoto(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = app.contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 1400) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                        ?: return@runCatching false
                    File(app.filesDir, HeaderPresets.PHOTO_FILE).outputStream().use {
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)
                    }
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                set { it.copy(header = HeaderPresets.PHOTO, headerVersion = System.currentTimeMillis()) }
            } else {
                _state.update { it.copy(message = S.MSG_IMAGE_FAIL) }
            }
        }
    }

    // ---------- Einstellungen ----------

    fun setDecimals(d: Int) = set { it.copy(decimals = d) }

    fun setAutoRefresh(b: Boolean) = set { it.copy(autoRefresh = b) }

    fun setSource(src: RateSource) {
        if (src == _state.value.source) return
        set { it.copy(source = src) }
        refresh()
    }
}
