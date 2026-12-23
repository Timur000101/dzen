package app.dzen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.focus.QuoteVoice
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.Nebula
import app.dzen.ui.NebulaFill
import app.dzen.ui.PillButton
import app.dzen.ui.Quote
import app.dzen.ui.formatMinutes
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import kotlinx.coroutines.delay

/** Слово загорается не сразу: так переход между словами мягкий, как сама речь. */
private const val WORD_FADE_MS = 350f

/**
 * Прежде чем закончить фокус раньше времени — одна фраза вслух. Пока она звучит, «Да, выключить» не нажимается,
 * а вернуться к делу можно сразу. [onOver] вызывается, когда сессии больше нет: её закончили или вышло время.
 */
@Composable
fun FocusExitScreen(quote: Quote, timer: TimerState?, save: Boolean, onReturn: () -> Unit, onStop: () -> Unit, onOver: () -> Unit) {
    val over by rememberUpdatedState(onOver)
    LaunchedEffect(timer) {
        while (Cycle.guardsFocus(timer, System.currentTimeMillis())) delay(500)
        over()
    }

    val context = LocalContext.current
    val voice = remember(quote) { QuoteVoice(context, quote.voice) }
    DisposableEffect(voice) { onDispose { voice.release() } }
    LifecycleResumeEffect(voice) {
        voice.play()
        onPauseOrDispose { voice.pause() }
    }
    var position by remember(voice) { mutableIntStateOf(0) }
    LaunchedEffect(voice) {
        // Кадры останавливаются вместе с экраном, поэтому в фоне цикл не крутится.
        while (!voice.done) withFrameMillis { position = voice.position() }
        position = voice.duration
    }

    Box(Modifier.fillMaxSize().background(Palette.bg)) {
        NebulaFill(Nebula.Ember, Modifier.fillMaxWidth().height(560.dp))
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SpokenQuote(quote, position, voice.done, Modifier.weight(1f))
            val minutes = timer?.let { Cycle.sessionMinutes(it.startedAt, it.plannedMinutes, System.currentTimeMillis()) } ?: 0
            HintText(if (save && minutes > 0) "Сессия запишется: ${formatMinutes(minutes)}." else "Сессия не запишется.")
            PillButton("Вернуться к делу", onReturn, Modifier.fillMaxWidth(), icon = Lucide.Flame)
            StopButton(position.toFloat() / voice.duration, voice.done, onStop)
        }
    }
}

/** Фраза во весь экран: прозвучавшие слова светлые, остальные ждут в тени. Автор проявляется с последним словом. */
@Composable
private fun SpokenQuote(quote: Quote, position: Int, done: Boolean, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        fun style(size: Int) = display(size, 500, 1.28)
        // Крупно, насколько позволяет экран: фраза помещается целиком, а длинное слово не рвётся посередине.
        val size = remember(quote, constraints, density) {
            val room = constraints.maxHeight - with(density) { 84.sp.roundToPx() }
            (36 downTo 20 step 2).firstOrNull { size ->
                measurer.measure(quote.text, style(size), constraints = Constraints(maxWidth = constraints.maxWidth)).size.height <= room &&
                    measurer.measure(quote.words.joinToString("\n"), style(size), softWrap = false).size.width <= constraints.maxWidth
            } ?: 20
        }
        val waiting = Palette.text.copy(alpha = 0.22f)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Text(
                buildAnnotatedString {
                    quote.words.forEachIndexed { i, word ->
                        val lit = if (done) 1f else ((position - quote.starts[i]) / WORD_FADE_MS).coerceIn(0f, 1f)
                        withStyle(SpanStyle(color = lerp(waiting, Palette.text, lit))) { append(word) }
                        if (i < quote.words.lastIndex) append(' ')
                    }
                },
                style = style(size),
            )
            val author by animateFloatAsState(if (done || position >= quote.starts.last()) 1f else 0f, tween(700), label = "author")
            Column(Modifier.alpha(author), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(quote.author, style = sans(16, 600), color = Palette.emberText)
                Text(quote.source, style = sans(14), color = Palette.muted)
            }
        }
    }
}

/** «Да, выключить» тлеет слева направо, пока звучит фраза, и нажимается, только когда догорит. */
@Composable
private fun StopButton(progress: Float, enabled: Boolean, onStop: () -> Unit) {
    val text by animateColorAsState(if (enabled) Palette.text else Palette.muted, tween(400), label = "stop")
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Palette.card)
            .drawBehind {
                val x = size.width * progress.coerceIn(0f, 1f)
                if (x <= 0f) return@drawBehind
                drawRect(Brush.horizontalGradient(listOf(Palette.ember.copy(alpha = 0.10f), Palette.ember.copy(alpha = 0.42f)), endX = x), size = Size(x, size.height))
                if (!enabled) drawRect(Palette.emberText, Offset(x - 2.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onStop)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Да, выключить", style = sans(16, 600, 1.2), color = text, textAlign = TextAlign.Center)
    }
}
