package de.waehrungsrechner.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.waehrungsrechner.data.Currencies
import de.waehrungsrechner.data.Expr
import de.waehrungsrechner.data.Fmt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    vm: ConverterViewModel,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    onPick: (Int) -> Unit,
    onChart: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            HeaderBackground(
                header = state.header,
                version = state.headerVersion,
                alpha = state.headerAlpha,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                TopBar(onSettings = onSettings, onAdd = onAdd)
                QuickButtons(
                    values = state.quickValues,
                    onTap = { i -> vm.applyQuick(i) },
                    onSave = { i, v -> vm.setQuick(i, v) },
                )
                Spacer(Modifier.height(10.dp))
                UpdatedLine(state)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .padding(horizontal = 12.dp)
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(AppColors.RowDark)
                ) {
                  PullToRefreshBox(
                    isRefreshing = state.loading,
                    onRefresh = { vm.refresh() },
                    modifier = Modifier.fillMaxSize()
                  ) {
                  BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Immer 5 Währungen gleichzeitig sichtbar
                    val rowHeight = (maxHeight / 5).coerceIn(48.dp, 78.dp)
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(state.selected, key = { _, code -> code }) { i, code ->
                            val active = i == state.activeIndex
                            val text = if (active) {
                                Fmt.input(state.input)
                            } else {
                                state.valueFor(i)?.let { Fmt.number(it, state.decimals) } ?: "—"
                            }
                            CurrencyRow(
                                code = code,
                                rowHeight = rowHeight,
                                valueText = text,
                                active = active,
                                onClick = { vm.selectRow(i) },
                                onPick = { onPick(i) },
                                onChart = { onChart(code) },
                                canMoveUp = i > 0,
                                canMoveDown = i < state.selected.lastIndex,
                                canRemove = state.selected.size > 2,
                                onMoveUp = { vm.move(i, -1) },
                                onMoveDown = { vm.move(i, 1) },
                                onRemove = { vm.removeCurrency(i) },
                            )
                        }
                    }
                  }
                  }
                }
            }
        }

        AnimatedVisibility(
            visible = state.keypadVisible,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Keypad(state = state, vm = vm)
        }
        if (!state.keypadVisible) {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

private val shadowStyle = TextStyle(
    shadow = Shadow(color = Color(0x99000000), offset = Offset(1f, 2f), blurRadius = 6f)
)

@Composable
private fun TopBar(onSettings: () -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, tr(S.SETTINGS), tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onAdd) {
            Icon(Icons.Filled.Add, tr(S.ADD_CURRENCY), tint = Color.White, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
private fun UpdatedLine(state: UiState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val snap = state.snapshot
        val text = if (snap == null) {
            if (state.loading) tr(S.LOADING) else tr(S.NO_RATES)
        } else {
            tr(S.UPDATED).replace("%s", SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.ROOT).format(Date(snap.fetchedAt)))
        }
        Text(text, color = Color.White, fontSize = 18.sp, style = shadowStyle)
        if (state.loading) {
            Spacer(Modifier.width(10.dp))
            CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyRow(
    code: String,
    rowHeight: Dp,
    valueText: String,
    active: Boolean,
    onClick: () -> Unit,
    onPick: () -> Unit,
    onChart: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .background(if (active) AppColors.RowActive else AppColors.RowDark)
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onPick)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(Currencies.flagFor(code), fontSize = 30.sp)
                Spacer(Modifier.width(12.dp))
                Text(code, color = AppColors.OnRow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ArrowDropDown, tr(S.CHANGE_CURRENCY), tint = AppColors.TextGray)
            }
            Spacer(Modifier.width(6.dp))
            val size = when {
                valueText.length > 18 -> 16.sp
                valueText.length > 14 -> 19.sp
                else -> 23.sp
            }
            Text(
                valueText,
                modifier = Modifier.weight(1f),
                color = AppColors.OnRow,
                fontSize = size,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1
            )
            if (active) {
                Spacer(Modifier.width(48.dp))
            } else {
                IconButton(onClick = onChart) {
                    Icon(Icons.Filled.ShowChart, tr(S.HISTORY), tint = AppColors.TextGray)
                }
            }
        }
        if (active) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(rowHeight)
                    .background(AppColors.GreenLight)
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(tr(S.MOVE_UP)) }, enabled = canMoveUp,
                onClick = { menu = false; onMoveUp() })
            DropdownMenuItem(
                text = { Text(tr(S.MOVE_DOWN)) }, enabled = canMoveDown,
                onClick = { menu = false; onMoveDown() })
            DropdownMenuItem(
                text = { Text(tr(S.CHANGE_CURRENCY)) },
                onClick = { menu = false; onPick() })
            DropdownMenuItem(
                text = { Text(tr(S.REMOVE)) }, enabled = canRemove,
                onClick = { menu = false; onRemove() })
        }
    }
}

// ---------------- Tastatur ----------------

@Composable
private fun Keypad(state: UiState, vm: ConverterViewModel) {
    val haptic = LocalHapticFeedback.current
    fun tap(action: () -> Unit): () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }
    val calc = state.calcMode

    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Bg)
            .padding(top = 8.dp, bottom = 8.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 90 % Breite = je 5 % Abstand links und rechts
        Column(
            Modifier
                .fillMaxWidth(0.90f)
                .height(300.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.KeyDivider),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            KeyRow {
                DigitKey("7", tap { vm.digit('7') })
                DigitKey("8", tap { vm.digit('8') })
                DigitKey("9", tap { vm.digit('9') })
                if (calc) OpKey("÷", tap { vm.operator(Expr.DIV) })
                Key(AppColors.GreenDark, tap(vm::backspace), onLongClick = tap(vm::clear)) {
                    Icon(Icons.Filled.Backspace, tr(S.DELETE), tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            KeyRow {
                DigitKey("4", tap { vm.digit('4') })
                DigitKey("5", tap { vm.digit('5') })
                DigitKey("6", tap { vm.digit('6') })
                if (calc) OpKey("×", tap { vm.operator(Expr.TIMES) })
                Key(AppColors.GreenDark, tap(vm::clear)) {
                    Text("C", color = Color.White, fontSize = 40.sp)
                }
            }
            KeyRow {
                DigitKey("1", tap { vm.digit('1') })
                DigitKey("2", tap { vm.digit('2') })
                DigitKey("3", tap { vm.digit('3') })
                if (calc) OpKey("−", tap { vm.operator(Expr.MINUS) })
                Key(AppColors.GreenDark, tap { vm.refresh() }) {
                    if (state.loading) {
                        CircularProgressIndicator(Modifier.size(30.dp), color = Color.White, strokeWidth = 3.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, tr(S.REFRESH), tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }
            }
            KeyRow {
                DigitKey(".", tap(vm::dot))
                DigitKey("0", tap { vm.digit('0') })
                Key(AppColors.KeyBg, tap(vm::hideKeypad)) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown, tr(S.HIDE_KEYPAD),
                        tint = AppColors.KeyText, modifier = Modifier.size(44.dp)
                    )
                }
                if (calc) OpKey("+", tap { vm.operator(Expr.PLUS) })
                Key(AppColors.GreenLight, tap(vm::toggleCalc)) {
                    if (calc) {
                        Text("=", color = AppColors.OnAccent, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Outlined.Calculate, tr(S.CALCULATOR), tint = AppColors.OnAccent, modifier = Modifier.size(44.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.Key(
    bg: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun RowScope.DigitKey(label: String, onClick: () -> Unit) {
    Key(AppColors.KeyBg, onClick) {
        Text(label, color = AppColors.KeyText, fontSize = 38.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
private fun RowScope.OpKey(label: String, onClick: () -> Unit) {
    Key(AppColors.OpBg, onClick) {
        Text(label, color = AppColors.GreenLight, fontSize = 36.sp)
    }
}

// ---------------- Schnellwahl-Buttons ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickButtons(
    values: List<String>,
    onTap: (Int) -> Unit,
    onSave: (Int, String) -> Unit,
) {
    var editIndex by remember { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        values.forEachIndexed { i, v ->
            val empty = v.isBlank()
            val label = if (empty) "+" else Fmt.number(v.toDoubleOrNull() ?: 0.0, 2)
            Box(
                Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
                    .border(2.dp, AppColors.GreenLight, CircleShape)
                    .combinedClickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (empty) editIndex = i else onTap(i)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            editIndex = i
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = when {
                        label.length > 6 -> 12.sp
                        label.length > 4 -> 15.sp
                        else -> 19.sp
                    },
                    maxLines = 1
                )
            }
        }
    }

    editIndex?.let { i ->
        QuickEditDialog(
            initial = values.getOrElse(i) { "" },
            onDismiss = { editIndex = null },
            onSave = { v -> onSave(i, v); editIndex = null }
        )
    }
}

@Composable
fun QuickEditDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(S.QUICK_VALUE)) },
        text = {
            Column {
                Text(
                    tr(S.QUICK_HINT),
                    color = AppColors.TextGray, fontSize = 14.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.filter { it.isDigit() || it == '.' || it == ',' } },
                    singleLine = true,
                    placeholder = { Text(tr(S.EXAMPLE)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(tr(S.SAVE)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) } }
    )
}
