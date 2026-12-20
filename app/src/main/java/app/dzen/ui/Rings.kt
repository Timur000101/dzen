package app.dzen.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.dzen.domain.Ring
import java.time.LocalDate

data class RingInfo(
    val title: String,
    /** Родительный падеж: «кольцо Воды». */
    val genitive: String,
    val motto: String,
    val essence: String,
    val color: Color,
    val icon: ImageVector,
)

val Ring.info: RingInfo
    get() = when (this) {
        Ring.EARTH -> RingInfo(
            title = "Земля",
            genitive = "Земли",
            motto = "Увидеть, где ты стоишь",
            essence = "Цифры, а не история. Каждый вечер — план и факт в минутах и одна строка о разрыве. " +
                "Почасовой аудит — когда хочешь увидеть, куда на самом деле уходит время.",
            color = Color(0xFF8D6E4A),
            icon = Icons.Outlined.Landscape,
        )
        Ring.WATER -> RingInfo(
            title = "Вода",
            genitive = "Воды",
            motto = "Пол, а не потолок",
            essence = "Минимум, который выдержит худший реальный день. День с выполненным полом — успешный день. " +
                "Повторение в одном и том же контексте постепенно делает действие привычным.",
            color = Color(0xFF3F6E8C),
            icon = Icons.Outlined.WaterDrop,
        )
        Ring.FIRE -> RingInfo(
            title = "Огонь",
            genitive = "Огня",
            motto = "Назвать и направить",
            essence = "Не гасить и не выплёскивать. Назови чувство, запиши его конкретную причину " +
                "и преврати её в один план «если–то» на завтра.",
            color = Color(0xFFB5432F),
            icon = Icons.Outlined.LocalFireDepartment,
        )
        Ring.WIND -> RingInfo(
            title = "Ветер",
            genitive = "Ветра",
            motto = "Остаться учеником",
            essence = "Опасный момент — середина, когда успех начинает казаться прибытием. Раз в месяц: образец на 1–2 шага " +
                "впереди, один его приём, который можно повторить, и обратная связь о работе.",
            color = Color(0xFF5F8A6A),
            icon = Icons.Outlined.Air,
        )
        Ring.VOID -> RingInfo(
            title = "Пустота",
            genitive = "Пустоты",
            motto = "Путь не заканчивается",
            essence = "Практика становится частью того, кто ты есть. Конкретное действие делается привычнее, " +
                "а путь продолжается. Главное — снова и снова возвращаться.",
            color = Color(0xFF6A6A78),
            icon = Icons.Outlined.RadioButtonUnchecked,
        )
    }

data class Quote(val text: String, val source: String)

/**
 * Только цитаты, сверенные с переводом В. Харриса (1974) и текстом «Доккодо».
 * Русский текст — пересказ английского перевода.
 */
object Quotes {
    val all = listOf(
        Quote("Познай самое малое и самое великое, самое мелкое и самое глубокое.", "Мусаси, «Книга пяти колец», книга Земли"),
        Quote("Путь — в тренировке.", "Мусаси, «Книга пяти колец», правила для учеников"),
        Quote("Обращай внимание даже на мелочи. Не делай ничего бесполезного.", "Мусаси, «Книга пяти колец», правила для учеников"),
        Quote("Не думай нечестно.", "Мусаси, «Книга пяти колец», правила для учеников"),
        Quote("Вода принимает форму сосуда: то это тонкая струйка, то бурное море.", "Мусаси, «Книга пяти колец»"),
        Quote("Не заводи любимого оружия: слишком привыкнуть к одному — такая же ошибка, как не знать его вовсе.", "Мусаси, «Книга пяти колец», книга Земли"),
        Quote("Из одного познай десять тысяч вещей.", "Мусаси, «Книга пяти колец»"),
        Quote("Шаг за шагом пройди дорогу в тысячу ри. Сегодня — победа над собой вчерашним.", "Мусаси, «Книга пяти колец», книга Воды"),
        Quote("Трудно познать себя, если не знаешь других.", "Мусаси, «Книга пяти колец», книга Ветра"),
        Quote("В пустоте есть добродетель и нет зла.", "Мусаси, «Книга пяти колец», книга Пустоты"),
        Quote("Не держи в душе зависти к другим — ни в добром, ни в дурном.", "Мусаси, «Доккодо», 1645"),
    )

    fun forDay(date: LocalDate): Quote = all[(date.toEpochDay() % all.size).toInt()]
}
