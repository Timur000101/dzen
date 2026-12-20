package app.dzen.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.dzen.domain.Ring
import app.dzen.ui.DzenScaffold
import app.dzen.ui.HintText
import app.dzen.ui.RingCard
import app.dzen.ui.SectionTitle

private data class Principle(
    val ring: Ring,
    val video: String,
    val musashi: String,
    val science: String,
    val app: String,
)

private val principles = listOf(
    Principle(
        Ring.EARTH,
        video = "Час за часом записывать, как на самом деле прошла неделя. Каждый вечер — что собирался сделать, что сделал и разрыв. «История удобна, цифры — нет».",
        musashi = "Цитата верна: «Познай самое малое и самое великое, самое мелкое и самое глубокое» — из обзора книг в книге Земли. Книга Земли — введение в стратегию и 9 правил для учеников («Путь — в тренировке», «Обращай внимание даже на мелочи»).",
        science = "Самонаблюдение работает: в мета-анализе 138 исследований фиксация прогресса повышала достижение целей (d ≈ 0,4), особенно когда прогресс записан физически. Разрыв между намерением и поведением реален: изменение намерения d = 0,66 давало изменение поведения лишь d = 0,36. Тезис «все переоценивают свою работу» спорный: «обычные» часы люди завышают на 2–4 ч, но дневник за один день почти точен.",
        app = "Вечерний разбор на 2 минуты: план и факт в минутах + одна строка о разрыве. Почасовой аудит — по желанию, как проверка.",
    ),
    Principle(
        Ring.WATER,
        video = "Идеальное жёсткое расписание продержалось 11 дней. Вместо него — «пол»: 30 минут, что бы ни случилось. Постоянство на устойчивом уровне сильнее интенсивности на неустойчивом.",
        musashi = "Цитата верна: «Вода принимает форму сосуда: то тонкая струйка, то бурное море». Сама книга Воды — о технике меча, стойках, взгляде и настрое.",
        science = "Ошибка планирования подтверждена: даже «худший сценарий» людей оказывался оптимистичным. Привычка формируется повторением в стабильном контексте; в исследовании Lally (2010) медиана — около 66 дней при огромном разбросе, а один пропуск не срывал процесс. Тезис «практика сама вырастет 30→45→60» данными не подтверждён.",
        app = "Пол задаётся под худший день, у практики есть якорь-контекст. День с полом — успешный. Подсказки поднять или снизить пол — эвристика, решение за тобой.",
    ),
    Principle(
        Ring.FIRE,
        video = "Не гасить гнев, а направить его на конкретную слабость: записать, что именно вызвало злость, и превратить каждую неудачу в задачу на завтра. «Не завидуй — это трата топлива».",
        musashi = "Здесь видео искажает книгу. Книга Огня — «эта книга о бое»: поединки, сражения, тактика, перехват инициативы. Про «направление гнева на свою слабость» в ней ничего нет. «Не завидуй» — подлинное предписание из «Доккодо» (1645).",
        science = "Гнев помогает в основном в конфронтационных задачах. «Выпускание пара» гнев не снижает, успокаивающие практики снижают. Самосострадание после неудачи повышало мотивацию исправиться сильнее самокритики. Планы «если–то» надёжно повышают выполнение (d ≈ 0,65 в мета-анализе, в реальной жизни скромнее).",
        app = "Назвать чувство и его силу, по желанию — минута дыхания, затем конкретная причина → слабость → один план «Если…, то…». Задача появляется на экране «Сегодня».",
    ),
    Principle(
        Ring.WIND,
        video = "Опасный момент — середина, когда кажется, что можно расслабиться. Раз в месяц найти того, чья дисциплина делает твою «началом пути», и просить нелестную обратную связь. В видео сказано, что Мусаси в 50 лет «ещё не достиг пути» и «одержимо изучал другие школы».",
        musashi = "Искажено. Книга Ветра — разбор ошибок чужих школ («Трудно познать себя, если не знаешь других»), а не урок смирения. По словам самого Мусаси: 60+ поединков без поражений до 28–29 лет, в 30 он понял, что побеждал не благодаря мастерству, а в 50 «постиг Путь стратегии» — то есть наоборот.",
        science = "Ощущение прогресса действительно «разрешает» расслабиться (Fishbach & Dhar). Срыв — не рецидив: опаснее объяснение «я безвольный», чем сам пропуск. Сравнение вдохновляет, если разрыв кажется достижимым, а с недосягаемым образцом чаще бьёт по самооценке. Обратная связь в среднем помогает, но больше трети вмешательств ухудшали результат — особенно когда она о личности, а не о задаче.",
        app = "Ежемесячный ритуал: образец на 1–2 шага впереди, один повторяемый приём, обратная связь о работе. Детектор «ветра»: если учёт затих после хорошего периода, приложение спокойно зовёт вернуться — без «ты сломал цепочку».",
    ),
    Principle(
        Ring.VOID,
        video = "Борьба не заканчивается: «легче не станет — ты станешь сильнее». Практика становится тем, кто ты есть. «Мост и есть пункт назначения».",
        musashi = "Цитата верна: «В пустоте есть добродетель и нет зла» — финал книги Пустоты. Книга действительно написана в пещере Рэйгандо в 1643–1645 годах, на закате жизни. Каллиграфия и живопись Мусаси подлинные («Сорокопут на сухой ветке» — Важное культурное достояние Японии).",
        science = "«Легче не станет никогда» противоречит данным: конкретное действие в стабильном контексте становится автоматичнее. Люди с высоким самоконтролем меньше «борются» и больше опираются на привычки. Связь привычки с идентичностью есть, но данные в основном корреляционные.",
        app = "Формулировка «Я — …», ежемесячная проверка автоматизма (4 вопроса SRBAI) и долгосрочный «осадок»: дни, время, возвращения, динамика разрыва.",
    ),
)

private val myths = listOf(
    "«Привычка формируется за 21 день» (или «ровно за 66») — разброс в исследованиях от нескольких недель до 5+ месяцев.",
    "«Один пропуск обнуляет прогресс» — в исследовании Lally единичный пропуск не срывал формирование привычки.",
    "«Never miss twice» — полезная эвристика, но не научное правило: таких исследований нет.",
    "«Сила воли истощается» и «тренируй волю как мышцу» — крупные многолабораторные проверки эффект не подтвердили.",
    "«10 000 часов сделают экспертом» — практика объясняет лишь часть различий (от 26% в играх до <1% в профессиях).",
    "«Гнев — топливо, выплесни злость» — выплёскивание не помогает, успокаивающие практики помогают.",
    "«Сравнение с лучшими всегда мотивирует» — мотивирует достижимый образец, недосягаемый чаще демотивирует.",
    "«Легче не станет никогда» — конкретное действие со временем становится привычнее.",
)

private val historyFiction = listOf(
    "Кэндзи — вымышленный персонаж для повествования.",
    "«Шестое кольцо Тени» — авторская идея канала: книг пять (видео это признаёт).",
    "«После Ганрюдзимы два года в горах изучал свои слабости» — источниками не подтверждается.",
    "«В первых 20 поединках ни разу не повторил оружие» — не подтверждается; обычно бился деревянным мечом. Вероятный исток — фраза «Не заводи любимого оружия».",
    "«Тренировался по 14 часов в день» — у Мусаси только «учился утром и вечером».",
    "«Отец умер, когда ему было 7» — спорно: дата смерти отца неизвестна, около 7 лет его отдали на воспитание дяде.",
    "«60 лет практики» — в тексте «в возрасте 60 лет», это возраст, а не стаж.",
    "Книга Огня «о гневе» и книга Ветра «о смирении» — смысл книг подогнан под мотивационный посыл.",
)

private val sources = listOf(
    "Видео: «Как стать настолько дисциплинированным…» (канал «Тихая сила»)" to "https://www.youtube.com/watch?v=1YY0DBitmwQ",
    "Мусаси, «Книга пяти колец», пер. В. Харриса" to "https://terebess.hu/zen/mesterek/musashi.html",
    "Go Rin no Sho (ja.wikipedia)" to "https://ja.wikipedia.org/wiki/五輪書",
    "Dokkōdō (en.wikipedia)" to "https://en.wikipedia.org/wiki/Dokk%C5%8Dd%C5%8D",
    "Miyamoto Musashi (en.wikipedia)" to "https://en.wikipedia.org/wiki/Miyamoto_Musashi",
    "Harkin et al. 2016 — самонаблюдение за прогрессом" to "https://eprints.whiterose.ac.uk/91437/",
    "Webb & Sheeran 2006 — разрыв намерение/поведение" to "https://pubmed.ncbi.nlm.nih.gov/16536643/",
    "BLS 2014 — переоценивают ли люди рабочие часы" to "https://www.bls.gov/opub/mlr/2014/article/is-the-workweek-really-overestimated.htm",
    "Gardner, Lally, Wardle 2012 — наука о привычках, SRBAI" to "https://pmc.ncbi.nlm.nih.gov/articles/PMC3505409/",
    "Мета-анализ 2024 — сроки формирования привычек" to "https://pubmed.ncbi.nlm.nih.gov/39685110/",
    "Wood & Neal 2007 — привычка и контекст" to "https://pubmed.ncbi.nlm.nih.gov/17907866/",
    "Gollwitzer & Sheeran 2006 — планы «если–то»" to "https://cancercontrol.cancer.gov/brp/research/constructs/implementation-intentions",
    "Hagger et al. 2016 — проверка «истощения воли»" to "https://pubmed.ncbi.nlm.nih.gov/27474142/",
    "Vohs et al. 2021 — проверка «истощения воли»" to "https://pubmed.ncbi.nlm.nih.gov/34520296/",
    "Galla & Duckworth 2015 — самоконтроль и привычки" to "https://pmc.ncbi.nlm.nih.gov/articles/PMC4731333/",
    "Kjærvik & Bushman 2024 — «выпускание пара» vs успокоение" to "https://pubmed.ncbi.nlm.nih.gov/38518585/",
    "Breines & Chen 2012 — самосострадание и мотивация" to "https://pubmed.ncbi.nlm.nih.gov/22645164/",
    "van de Ven et al. 2011 — зависть и достижимость" to "https://pubmed.ncbi.nlm.nih.gov/21383070/",
    "Fishbach & Dhar 2005 — прогресс и расслабление" to "https://ideas.repec.org/a/oup/jconrs/v32y2005i3p370-377.html",
    "Marlatt — профилактика срывов" to "https://pmc.ncbi.nlm.nih.gov/articles/PMC6760427/",
    "Macnamara et al. 2014 — осознанная практика" to "https://pubmed.ncbi.nlm.nih.gov/24986855/",
    "Silverman & Barasch 2023 — прерванные серии" to "https://knowledge.insead.edu/marketing/consumer-streaks-are-motivating-key-keeping-them-alive",
)

@Composable
fun PrinciplesScreen(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    DzenScaffold(title = "Принципы и источники", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HintText(
                    "Видео — мотивационный пересказ, а не исторический источник. Каждый принцип здесь сверен с текстом " +
                        "«Книги пяти колец» и с исследованиями. Приложение берёт из видео то, что подтверждается, и поправляет то, что нет.",
                )
            }
            items(principles) { p ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RingCard(p.ring)
                    Block("В видео", p.video)
                    Block("У Мусаси на самом деле", p.musashi)
                    Block("Что говорит наука", p.science)
                    Block("Как это сделано в приложении", p.app)
                }
            }
            item { SectionTitle("Чего в приложении нет — это мифы") }
            items(myths) { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            item { SectionTitle("Вымысел и искажения в видео") }
            items(historyFiction) { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            item { SectionTitle("Источники") }
            items(sources) { (title, url) ->
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.fillMaxWidth().clickable { runCatching { uri.openUri(url) } }.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Block(title: String, text: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
