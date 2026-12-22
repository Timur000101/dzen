@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Форматирование ----------

private val RU: Locale = Locale.forLanguageTag("ru")

/** «Вторник, 8 декабря». */
fun ruDayLong(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", RU)).replaceFirstChar { it.uppercase() }

fun ruDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("d MMMM", RU))

private val shortMonths = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

/** «7 ноя»: три буквы без точки, как в макете (у Java — «нояб.», «сент.»). */
fun ruShort(d: LocalDate): String = "${d.dayOfMonth} ${shortMonths[d.monthValue - 1]}"

/** «Октябрь», а для прошлых лет — «Октябрь 2025». */
fun ruMonthName(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern(if (d.year == LocalDate.now().year) "LLLL" else "LLLL yyyy", RU)).replaceFirstChar { it.uppercase() }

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

/** «пн» … «вс». */
fun ruDow(d: LocalDate): String = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")[d.dayOfWeek.value - 1]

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
 * Страница: туманность в шапке, прокрутка, отступы макета (16 по бокам) и место под клавиатуру.
 * [outer] — место под нижней панелью: содержимое проезжает под ней, но последний блок не перекрыт.
 * Туманность лежит под прокруткой и уезжает вместе с ней, поэтому под часами нет резкого края.
 */
@Composable
fun TabPage(
    outer: PaddingValues,
    nebula: Nebula = Nebula.Violet,
    nebulaHeight: Dp = 360.dp,
    gap: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(Palette.bg)) {
        NebulaFill(
            nebula,
            Modifier.fillMaxWidth().height(nebulaHeight).graphicsLayer { translationY = -scroll.value.toFloat() },
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                // В альбомной ориентации панель навигации бывает сбоку.
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + outer.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
    }
}

/** Заголовок страницы: строка 44 dp с кнопками по краям и подзаголовок под ней. */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Text(title, style = display(28), color = Palette.text, modifier = Modifier.weight(1f).semantics { heading() })
            trailing()
        }
        if (subtitle != null) Text(subtitle, style = sans(15, lh = 1.4), color = Palette.soft)
    }
}

@Composable
fun SettingsButton(onClick: () -> Unit) {
    // Область нажатия 48 dp шире самой кнопки — сдвиг возвращает её к правому краю.
    RoundIconButton(Lucide.Settings, "Настройки", onClick, Modifier.offset(x = 4.dp), size = 40.dp, iconSize = 19.dp, background = Color(0x14FFFFFF))
}

/** Заголовок раздела: кнопка со стрелкой, название прописными, справа от него — подсказка. Нажатие сворачивает раздел. */
@Composable
fun SectionHeader(title: String, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, hint: String? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClickLabel = if (open) "Свернуть" else "Развернуть", role = Role.Button, onClick = onToggle)
            .heightIn(min = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(Palette.card), contentAlignment = Alignment.Center) {
            Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = Palette.muted, modifier = Modifier.size(15.dp))
        }
        Text(title.uppercase(RU), style = sans(13, 600).copy(letterSpacing = 0.5.sp), color = Palette.text, modifier = Modifier.semantics { heading() })
        if (hint != null) Text(hint, style = sans(13), color = Palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Сворачиваемый раздел страницы. [closed] — что показать вместо содержимого, когда он свёрнут. */
@Composable
fun Section(
    title: String,
    hint: String? = null,
    open: Boolean,
    onToggle: () -> Unit,
    gap: Dp = 10.dp,
    closed: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        SectionHeader(title, open, onToggle, hint = hint)
        if (open) content() else closed?.invoke()
    }
}

/** То же, но раздел сам помнит, свёрнут ли он. */
@Composable
fun Section(title: String, hint: String? = null, gap: Dp = 10.dp, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(true) }
    Section(title, hint, open, { open = !open }, gap, content = content)
}

/** Карточка. Заливка — цвет, градиент [brush] или туманность [nebula] (так выглядит всё, что связано с циклом). */
@Composable
fun Sheet(
    modifier: Modifier = Modifier,
    color: Color = Palette.card,
    brush: Brush? = null,
    nebula: Nebula? = null,
    radius: Dp = 24.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    gap: Dp = 14.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(color))
            .then(if (nebula != null) Modifier.border(1.dp, Palette.veil, shape) else Modifier),
    ) {
        if (nebula != null) NebulaFill(nebula, Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().padding(padding),
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** Светящийся шар со значком: цвет говорит, к какой части системы относится карточка. */
@Composable
fun Orb(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp, iconSize: Dp = 20.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(0f to color.copy(alpha = 0.9f), 0.62f to color.copy(alpha = 0.35f), 1f to color.copy(alpha = 0.08f)))
            .border(1.dp, color.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

/** Карточка-строка: шар, заголовок с пояснением и что-то справа — номер, галочка или стрелка. */
@Composable
fun OrbRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Orb(icon, color)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = sans(16, 500), color = Palette.text)
            Text(subtitle, style = sans(13), color = Palette.muted)
        }
        trailing()
    }
}

@Composable
fun Chevron(open: Boolean, tint: Color = Palette.muted) {
    Icon(
        if (open) Lucide.ChevronUp else Lucide.ChevronDown,
        contentDescription = if (open) "Свернуть" else "Развернуть",
        tint = tint,
        modifier = Modifier.size(20.dp),
    )
}

/** Цветная точка: к какой привычке или режиму относится строка. */
@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun HintText(text: String, modifier: Modifier = Modifier, size: Int = 14, color: Color = Palette.muted) {
    Text(text, style = sans(size, lh = 1.45), color = color, modifier = modifier)
}

/** Подпись группы внутри карточки: «Сейчас прекращаю», «В списке». */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, color: Color = Palette.muted) {
    Text(text, style = sans(13, 500), color = color, modifier = modifier)
}

// ---------- Кнопки ----------

/** WHITE — главное действие, RAISE — второе, CARD — тихое на фоне страницы, GLASS — на цветной карточке. */
enum class PillStyle { WHITE, RAISE, CARD, GLASS }

/** Кнопка-пилюля. На экране одна белая — главное действие. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.WHITE,
    height: Dp = 56.dp,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    brush: Brush? = null,
    hPadding: Dp = 16.dp,
) {
    val fg = when (style) {
        PillStyle.WHITE -> Palette.bg
        PillStyle.RAISE, PillStyle.GLASS -> Color.White
        PillStyle.CARD -> Palette.soft
    }
    val bg = when (style) {
        PillStyle.WHITE -> Palette.text
        PillStyle.RAISE -> Palette.raise
        PillStyle.CARD -> Palette.card
        PillStyle.GLASS -> Palette.veilStrong
    }
    Row(
        modifier
            .heightIn(min = height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(height / 2))
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(bg))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = hPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text, style = sans(16, 600, 1.2), color = fg, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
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
    iconSize: Dp = 20.dp,
    background: Color = Color.Transparent,
    tint: Color = Palette.text,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .minimumInteractiveComponentSize()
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

/** Кнопка «ещё» с меню. Пункты — пары «название — действие». */
@Composable
fun MoreMenu(items: List<Pair<String, () -> Unit>>, tint: Color = Palette.muted, background: Color = Color.Transparent) {
    var open by remember { mutableStateOf(false) }
    Box {
        RoundIconButton(Lucide.Ellipsis, "Ещё", { open = true }, size = 40.dp, tint = tint, background = background)
        DzenMenu(open, { open = false }, items)
    }
}

@Composable
fun DzenMenu(open: Boolean, onDismiss: () -> Unit, items: List<Pair<String, () -> Unit>>) {
    DropdownMenu(expanded = open, onDismissRequest = onDismiss, containerColor = Palette.raise, shape = RoundedCornerShape(18.dp)) {
        items.forEach { (text, action) ->
            DropdownMenuItem(
                text = { Text(text, style = sans(15, 500), color = Palette.text) },
                onClick = {
                    onDismiss()
                    action()
                },
            )
        }
    }
}

// ---------- Отметки ----------

/** Круглая отметка: белая с галочкой или пустой контур. */
@Composable
fun DzenCheckbox(checked: Boolean, modifier: Modifier = Modifier, ring: Color = Palette.ring) {
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(if (checked) Modifier.background(Palette.text) else Modifier.border(2.dp, ring, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Lucide.Check, contentDescription = null, tint = Palette.bg, modifier = Modifier.size(15.dp))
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
    hintColor: Color = Palette.muted,
    ring: Color = Palette.ring,
    weight: Int = 500,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        DzenCheckbox(checked, ring = ring)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text, style = sans(16, weight), color = Palette.text)
            if (hint != null) Text(hint, style = sans(13), color = hintColor)
        }
    }
}

/** Переключатель 52×32: фиолетовая дорожка, белый бегунок. */
@Composable
fun DzenSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, dim: Boolean = !enabled) {
    val x by animateDpAsState(if (checked) 24.dp else 4.dp, label = "knob")
    val track by animateColorAsState(if (checked) Palette.violet else Color(0xFF3A3A3A), label = "track")
    Box(
        Modifier
            .minimumInteractiveComponentSize()
            .size(52.dp, 32.dp)
            .alpha(if (dim) 0.4f else 1f)
            .clip(CircleShape)
            .background(track)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    ) {
        Box(Modifier.offset { IntOffset(x.roundToPx(), 4.dp.roundToPx()) }.size(24.dp).clip(CircleShape).background(Color.White))
    }
}

/** Пунктирный контур пустого слота. */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
    )
}

// ---------- Поля ввода ----------

/**
 * Поле макета: подпись внутри скруглённого блока, фиолетовая рамка при фокусе.
 * [fill] — подложка: внутри карточки и листа — well, на фоне страницы — card.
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
    fill: Color = Palette.well,
    labelColor: Color = Palette.muted,
    textStyle: TextStyle = sans(16, 500, 1.4),
    radius: Dp = 20.dp,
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
            .then(if (focused) Modifier.border(1.5.dp, Palette.violet, shape) else Modifier)
            .clickable(interactionSource = null, indication = null) { focus.requestFocus() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label, style = sans(13), color = if (focused) Palette.violetText else labelColor)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle.copy(color = Palette.text),
            cursorBrush = SolidColor(Palette.violetText),
            interactionSource = interaction,
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder != null) Placeholder(placeholder, textStyle)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun Placeholder(text: String, style: TextStyle) =
    Text(text, style = style.copy(fontWeight = sans(16).fontWeight), color = Palette.text.copy(alpha = 0.45f))

/** Поле без рамки — текст прямо в строке, как дела в «Первом часе». */
@Composable
fun InlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = sans(16, 500),
    color: Color = Palette.text,
    singleLine: Boolean = true,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = color),
        cursorBrush = SolidColor(Palette.violetText),
        modifier = modifier,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Placeholder(placeholder, textStyle)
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
    fill: Color = Palette.well,
    labelColor: Color = Palette.muted,
    textStyle: TextStyle = sans(16, 500, 1.4),
    radius: Dp = 20.dp,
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
        labelColor = labelColor,
        textStyle = textStyle,
        radius = radius,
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
    color: Color = Palette.text,
    singleLine: Boolean = true,
    textStyle: TextStyle = sans(16, 500),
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

/** Нижний лист макета: ручка 40×4, скругление 32, светлая кромка сверху. */
@Composable
fun DzenBottomSheet(onDismiss: () -> Unit, gap: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Palette.sheet,
        contentColor = Palette.text,
        scrimColor = Color(0xA6000000),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFF5C5C5C)))
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
    }
}

@Composable
private fun DialogTitle(text: String) = Text(text, style = display(22), color = Palette.text)

@Composable
private fun DialogButton(text: String, onClick: () -> Unit, enabled: Boolean = true, color: Color = Palette.violetText) {
    TextButton(onClick = onClick, enabled = enabled) { Text(text, style = sans(15, 600), color = if (enabled) color else Palette.ring) }
}

/** Диалог с полями и текстом. Общий вид для всех диалогов приложения. */
@Composable
fun DzenDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    confirmColor: Color = Palette.violetText,
    onClear: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.card,
        shape = RoundedCornerShape(28.dp),
        title = { DialogTitle(title) },
        text = content,
        confirmButton = { DialogButton(confirmLabel, onConfirm, enabled, confirmColor) },
        dismissButton = {
            Row {
                if (onClear != null) DialogButton("Убрать", onClear, color = Palette.muted)
                DialogButton("Отмена", onDismiss, color = Palette.muted)
            }
        },
    )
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
    DzenDialog(title, "Готово", { onConfirm(LocalTime.of(state.hour, state.minute)) }, onDismiss, onClear = onClear) {
        TimePicker(
            state = state,
            colors = TimePickerDefaults.colors(
                clockDialColor = Palette.raise,
                clockDialSelectedContentColor = Color.White,
                clockDialUnselectedContentColor = Palette.text,
                selectorColor = Palette.violet,
                timeSelectorSelectedContainerColor = Palette.plum,
                timeSelectorSelectedContentColor = Color.White,
                timeSelectorUnselectedContainerColor = Palette.raise,
                timeSelectorUnselectedContentColor = Palette.text,
            ),
        )
    }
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
    DzenDialog(
        title,
        confirmLabel,
        { onConfirm(values.map { it.value.trim() }) },
        onDismiss,
        enabled = !requireFirst || values.firstOrNull()?.value?.isNotBlank() == true,
    ) {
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
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Удалить",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    DzenDialog(title, confirmLabel, onConfirm, onDismiss, confirmColor = Palette.red) {
        Text(text, style = sans(15, lh = 1.45), color = Palette.body)
    }
}

// ---------- Мелочи ----------

/** Выбор из нескольких: дни недели, трение или видимость. Выбранный — белый. */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 46.dp,
    dim: Boolean = !enabled,
) {
    Box(
        modifier
            .height(height)
            .alpha(if (dim) 0.4f else 1f)
            .clip(CircleShape)
            .background(if (selected) Color.White else Palette.raise)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = sans(14, if (selected) 600 else 500), color = if (selected) Palette.bg else Palette.soft)
    }
}

/** Небольшая плашка: «частично», «верно». */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CircleShape).background(color.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(color, 6.dp)
        Text(text, style = sans(12, 500), color = Palette.body)
    }
}

/** Тонкий разделитель. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Palette.line))
}
