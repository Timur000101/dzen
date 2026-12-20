@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Форматирование ----------

private val RU: Locale = Locale.forLanguageTag("ru")

fun ruDayLong(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", RU)).replaceFirstChar { it.uppercase() }

fun ruDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("d MMMM", RU))

private val shortMonths = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

/** «7 ноя»: три буквы без точки, как в макете (у Java — «нояб.», «сент.»). */
fun ruShort(d: LocalDate): String = "${d.dayOfMonth} ${shortMonths[d.monthValue - 1]}"

fun ruMonth(ym: YearMonth): String =
    ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", RU)).replaceFirstChar { it.uppercase() }

/** «14 — 20 декабря» или «30 ноя — 6 дек», если неделя на стыке месяцев. */
fun ruRange(from: LocalDate, to: LocalDate, short: Boolean = false): String = when {
    from.month == to.month && !short -> "${from.dayOfMonth} — ${ruDate(to)}"
    from.month == to.month -> "${from.dayOfMonth} — ${ruShort(to)}"
    else -> "${ruShort(from)} — ${ruShort(to)}"
}

fun formatMinutes(m: Int): String = when {
    m < 60 -> "$m мин"
    m % 60 == 0 -> "${m / 60} ч"
    else -> "${m / 60} ч ${m % 60} мин"
}

fun plural(n: Int, one: String, few: String, many: String): String {
    val n10 = n % 10
    val n100 = n % 100
    return when {
        n10 == 1 && n100 != 11 -> one
        n10 in 2..4 && n100 !in 12..14 -> few
        else -> many
    }
}

fun daysText(n: Int) = "$n ${plural(n, "день", "дня", "дней")}"

fun ruDayOfWeek(day: Int): String = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")[(day - 1).coerceIn(0, 6)]

fun ruDayOfWeekAcc(day: Int): String = listOf("понедельник", "вторник", "среду", "четверг", "пятницу", "субботу", "воскресенье")[(day - 1).coerceIn(0, 6)]

fun hhmm(h: Int, m: Int): String = "%02d:%02d".format(h, m)

/** Среднее по шкале с запятой: «5,3». */
fun ruDecimal(x: Double): String = "%.1f".format(RU, x)

// ---------- Навигация ----------

fun NavController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// ---------- Каркас страницы ----------

/**
 * Страница вкладки: прокрутка, отступы макета (20 по бокам) и место под клавиатуру.
 * [outer] — отступы от Scaffold (нижняя панель), чтобы imePadding не считал их дважды.
 */
@Composable
fun TabPage(
    outer: PaddingValues,
    modifier: Modifier = Modifier,
    gap: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .padding(outer)
            .consumeWindowInsets(outer)
            .imePadding()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

/** Заголовок вкладки: Lora 32 и подзаголовок. */
@Composable
fun PageHeader(title: String, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = serif(32), color = Palette.ink)
            if (subtitle != null) Text(subtitle, style = sans(14, lh = 1.4), color = Palette.ink2)
        }
        trailing()
    }
}

/** Заголовок раздела внутри страницы: «День», «7 дней», «Три вопроса». */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, size: Int = 24, hint: String? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(title, style = serif(size), color = Palette.ink, modifier = Modifier.weight(1f, fill = false))
        if (hint != null) Text(hint, style = sans(12), color = Palette.ink2, modifier = Modifier.padding(start = 12.dp, bottom = 3.dp))
    }
}

/** Карточка-лист: светлая подложка со скруглением 28, как в макете. */
@Composable
fun Sheet(
    modifier: Modifier = Modifier,
    color: Color = Palette.surface,
    radius: Dp = 28.dp,
    padding: PaddingValues = PaddingValues(20.dp),
    gap: Dp = 14.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(color)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}

@Composable
fun HintText(text: String, modifier: Modifier = Modifier, size: Int = 13, color: Color = Palette.ink2) {
    Text(text, style = sans(size, lh = 1.4), color = color, modifier = modifier)
}

/** Подпись группы: «Сейчас прекращаю», «В списке». */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, color: Color = Palette.ink2) {
    Text(text, style = sans(13, 600), color = color, modifier = modifier)
}

// ---------- Кнопки ----------

enum class PillStyle { PRIMARY, OUTLINE, TONAL, TEXT, DASHED, NEUTRAL }

/** Кнопка-пилюля. Все кнопки макета — пилюли разной высоты и заливки. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.PRIMARY,
    height: Dp = 56.dp,
    textSize: Int = 16,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    textColor: Color? = null,
    hPadding: Dp = 16.dp,
    iconSize: Dp = 20.dp,
    gap: Dp = 10.dp,
    textWeight: Int = 600,
) {
    val shape = RoundedCornerShape(height / 2)
    val (bg, fg) = when (style) {
        PillStyle.PRIMARY -> Palette.thread to Palette.onThread
        PillStyle.OUTLINE -> Color.Transparent to Palette.thread
        PillStyle.TONAL -> Palette.threadSoft to Palette.thread
        PillStyle.TEXT -> Color.Transparent to Palette.thread
        PillStyle.DASHED -> Color.Transparent to Palette.ink
        PillStyle.NEUTRAL -> Color.Transparent to Palette.ink2
    }
    val border = when (style) {
        PillStyle.OUTLINE -> Palette.thread
        PillStyle.NEUTRAL -> Palette.lineStrong
        else -> null
    }
    val dashColor = Palette.line
    Row(
        modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(bg)
            .then(if (border != null) Modifier.border(1.5.dp, border, shape) else Modifier)
            .then(
                if (style == PillStyle.DASHED) {
                    Modifier.drawBehind {
                        val w = 1.2.dp.toPx()
                        drawRoundRect(
                            dashColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                            size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                            cornerRadius = CornerRadius(size.height / 2),
                            style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = hPadding),
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        if (icon != null) Icon(icon, contentDescription = null, tint = textColor ?: fg, modifier = Modifier.size(iconSize))
        Text(text, style = sans(textSize, textWeight), color = textColor ?: fg, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** Круглая кнопка-значок: настройки, «ещё», плюс и минус. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    background: Color = Color.Transparent,
    tint: Color = Palette.ink2,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

// ---------- Отметки ----------

/** Квадратная отметка со скруглением 7: заливка нитью, когда отмечено. */
@Composable
fun DzenCheckbox(checked: Boolean, modifier: Modifier = Modifier, size: Dp = 24.dp, uncheckedColor: Color = Palette.lineStrong) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .then(if (checked) Modifier.background(Palette.thread) else Modifier.border(1.5.dp, uncheckedColor, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Palette.onThread, modifier = Modifier.size(size * 0.68f))
    }
}

/** Строка с отметкой: нажимается вся строка. [hint] — пояснение мелким шрифтом. */
@Composable
fun CheckRow(
    text: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    textStyle: TextStyle = sans(16),
    minHeight: Dp = 56.dp,
    boxSize: Dp = 24.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = if (hint != null) 10.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(if (hint != null) 12.dp else 14.dp),
        verticalAlignment = if (hint != null) Alignment.Top else Alignment.CenterVertically,
    ) {
        DzenCheckbox(checked, size = boxSize, uncheckedColor = if (hint != null) Palette.ink2 else Palette.lineStrong)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text, style = textStyle, color = Palette.ink)
            if (hint != null) Text(hint, style = sans(12, lh = 1.3), color = Palette.ink2)
        }
    }
}

@Composable
fun DzenSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Palette.thread,
            checkedThumbColor = Palette.onThread,
            checkedBorderColor = Palette.thread,
            uncheckedTrackColor = Palette.sunken,
            uncheckedThumbColor = Palette.lineStrong,
            uncheckedBorderColor = Palette.lineStrong,
        ),
    )
}

// ---------- Поля ввода ----------

/**
 * Поле макета: подпись внутри скруглённого блока, рамка цвета нити при фокусе.
 * [fill] — подложка поля: на листе — $bg, на фоне страницы — $surface.
 */
@Composable
fun FieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    fill: Color = Palette.bg,
    textStyle: TextStyle = sans(16, lh = 1.4),
    radius: Dp = 16.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .then(if (focused) Modifier.border(1.5.dp, Palette.thread, shape) else Modifier)
            .clickable(interactionSource = null, indication = null) { focus.requestFocus() }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = sans(12, 500), color = if (focused) Palette.thread else Palette.ink2)
        val ink = Palette.ink
        val ink2 = Palette.ink2
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle.copy(color = ink),
            cursorBrush = SolidColor(Palette.thread),
            interactionSource = interaction,
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder != null) Text(placeholder, style = textStyle, color = ink2.copy(alpha = 0.7f))
                    inner()
                }
            },
        )
    }
}

/** Поле без рамки — текст прямо в строке, как дела в «Первом часе». */
@Composable
fun InlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = sans(16),
    color: Color = Palette.ink,
    singleLine: Boolean = true,
) {
    val ink2 = Palette.ink2
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = color),
        cursorBrush = SolidColor(Palette.thread),
        modifier = modifier,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = textStyle, color = ink2.copy(alpha = 0.7f))
                inner()
            }
        },
    )
}

/**
 * Поле, которое сохраняет каждое изменение, но держит текст локально —
 * чтобы курсор не прыгал при асинхронной записи в базу. [initial] читается один раз.
 */
@Composable
fun SyncedField(
    initial: String,
    label: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    fill: Color = Palette.bg,
    textStyle: TextStyle = sans(16, lh = 1.4),
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    FieldBox(
        value = text,
        onValueChange = {
            text = it
            onSave(it)
        },
        label = label,
        placeholder = placeholder,
        singleLine = singleLine,
        minLines = minLines,
        fill = fill,
        textStyle = textStyle,
        modifier = modifier,
    )
}

/** Строка дела без рамки, которая сохраняет каждое изменение. */
@Composable
fun SyncedInline(
    initial: String,
    placeholder: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Palette.ink,
    singleLine: Boolean = true,
    textStyle: TextStyle = sans(16),
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    InlineField(
        value = text,
        onValueChange = {
            text = it
            onSave(it)
        },
        placeholder = placeholder,
        color = color,
        singleLine = singleLine,
        textStyle = textStyle,
        modifier = modifier,
    )
}

@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    FieldBox(
        value = value,
        onValueChange = { v -> onValueChange(v.filter { it.isDigit() }.take(4)) },
        label = label,
        placeholder = placeholder,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

// ---------- Листы и диалоги ----------

/** Нижний лист макета: ручка 36×4, скругление 28, отступы 20. */
@Composable
fun DzenBottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Palette.surface,
        contentColor = Palette.ink,
        scrimColor = Color(0x800B0F0D),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Palette.line))
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun DialogTitle(text: String) = Text(text, style = serif(22), color = Palette.ink)

@Composable
private fun DialogButton(text: String, onClick: () -> Unit, enabled: Boolean = true, color: Color = Palette.thread) {
    TextButton(onClick = onClick, enabled = enabled) { Text(text, style = sans(15, 600), color = if (enabled) color else Palette.ink2) }
}

/** Диалог выбора времени. [onClear] — убрать время (если null, кнопки нет). */
@Composable
fun TimeDialog(
    title: String,
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { DialogTitle(title) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Palette.bg,
                    selectorColor = Palette.thread,
                    timeSelectorSelectedContainerColor = Palette.threadSoft,
                    timeSelectorSelectedContentColor = Palette.thread,
                    timeSelectorUnselectedContainerColor = Palette.bg,
                    periodSelectorSelectedContainerColor = Palette.threadSoft,
                ),
            )
        },
        confirmButton = { DialogButton("Готово", { onConfirm(LocalTime.of(state.hour, state.minute)) }) },
        dismissButton = {
            Row {
                if (onClear != null) DialogButton("Убрать", onClear, color = Palette.ink2)
                DialogButton("Отмена", onDismiss, color = Palette.ink2)
            }
        },
    )
}

/** Простой диалог с полями ввода. */
@Composable
fun TextInputDialog(
    title: String,
    fields: List<Pair<String, String>>,
    confirmLabel: String = "Сохранить",
    hint: String? = null,
    extra: @Composable ColumnScope.() -> Unit = {},
    requireFirst: Boolean = true,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val values = remember { fields.map { mutableStateOf("") }.toMutableStateList() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { DialogTitle(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hint != null) HintText(hint)
                fields.forEachIndexed { i, (label, placeholder) ->
                    FieldBox(
                        value = values[i].value,
                        onValueChange = { values[i].value = it },
                        label = label,
                        placeholder = placeholder.ifEmpty { null },
                    )
                }
                extra()
            }
        },
        confirmButton = {
            DialogButton(confirmLabel, { onConfirm(values.map { it.value.trim() }) }, enabled = !requireFirst || values.firstOrNull()?.value?.isNotBlank() == true)
        },
        dismissButton = { DialogButton("Отмена", onDismiss, color = Palette.ink2) },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Удалить",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { DialogTitle(title) },
        text = { Text(text, style = sans(15, lh = 1.4), color = Palette.ink) },
        confirmButton = { DialogButton(confirmLabel, onConfirm, color = Palette.danger) },
        dismissButton = { DialogButton("Отмена", onDismiss, color = Palette.ink2) },
    )
}

// ---------- Мелочи ----------

/** Выбор из нескольких пилюль: дни недели, трение/видимость. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 40.dp) {
    Box(
        modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(height / 2))
            .background(if (selected) Palette.thread else Palette.bg)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = sans(13, if (selected) 600 else 400), color = if (selected) Palette.onThread else Palette.ink)
    }
}

/** Небольшая плашка: «частично», «верно». */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, outlined: Boolean = false, leading: (@Composable () -> Unit)? = null) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .clip(shape)
            .then(if (outlined) Modifier.border(BorderStroke(1.2.dp, Palette.thread), shape) else Modifier.background(Palette.threadSoft))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(text, style = sans(11, 600), color = Palette.thread)
    }
}

/** Тонкий разделитель цвета $line. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Palette.line))
}

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))
