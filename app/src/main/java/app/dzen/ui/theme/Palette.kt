package app.dzen.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Токены стиля «Ночь» — переменные `n-*` макета dzen-redesign.pen и повторяющиеся в нём цвета. */
object Palette {
    val bg = Color(0xFF0A0A0A)
    val card = Color(0xFF171717)
    /** Поле ввода или строка внутри карточки. */
    val well = Color(0xFF202020)
    val raise = Color(0xFF262626)
    val sheet = Color(0xFF141414)
    val line = Color(0xFF2B2B2B)
    /** Контур пустой отметки. */
    val ring = Color(0xFF6B6B6B)

    val text = Color(0xFFFAFAFA)
    /** Длинный текст на карточке: чуть тише основного. */
    val body = Color(0xFFE5E5E5)
    val soft = Color(0xFFD4D4D4)
    val muted = Color(0xFFA3A3A3)
    val faint = Color(0xFF8A8A8A)

    // Цвет закреплён за разделом: синий — утро, среда и неделя, фиолетовый — цикл, зелёный — отдых,
    // жёлтый — решения и двухминутки, розовый — вечер и честность, уголёк — фокус, красный — стоп-лист.
    val violet = Color(0xFFA855F7)
    val violetText = Color(0xFFC795FF)
    val blue = Color(0xFF4C7DFF)
    val green = Color(0xFF3DD67A)
    val yellow = Color(0xFFF2C744)
    val pink = Color(0xFFF257B0)
    val ember = Color(0xFFFF8A3D)
    val emberText = Color(0xFFFFB37F)
    val red = Color(0xFFFF5A5F)

    /** Отмеченный день в полосе недели и пройденная часть шкалы. */
    val plum = Color(0xFF5B34C9)
    /** Середина пустой бусины на карточке цикла. */
    val beadHole = Color(0xFF3A1A8C)

    // Слои поверх цветных карточек.
    val onColor = Color(0xD9FFFFFF)
    val veil = Color(0x1FFFFFFF)
    val veilStrong = Color(0x24FFFFFF)
    val shade = Color(0x590A0A0A)
}

/** Заливки цветных карточек: линейный градиент под 160°, от верхнего левого угла к нижнему правому. */
object Slopes {
    val green = slope(0xFF1F6B3F, 0xFF123D26)
    val yellow = slope(0xFF7A5E12, 0xFF40300A)
    val pink = slope(0xFF7A2358, 0xFF3A102C)
    val rose = slope(0xFF9A2A6E, 0xFF4A1238)
    val blue = slope(0xFF2850C8, 0xFF14255E)
    val violet = slope(0xFF4A2AB0, 0xFF26145E)
    val red = slope(0xFF9E2B34, 0xFF4A1218)
    val ember = slope(0xFFD9601A, 0xFF6B2408)
    val alert = slope(0xFFA8460F, 0xFF4A1C08)

    private fun slope(from: Long, to: Long): Brush = object : ShaderBrush() {
        private val dir = Math.toRadians(160.0).let { Offset(sin(it).toFloat(), -cos(it).toFloat()) }

        override fun createShader(size: Size): Shader {
            val half = dir * ((abs(size.width * dir.x) + abs(size.height * dir.y)) / 2)
            val c = Offset(size.width / 2, size.height / 2)
            return LinearGradientShader(c - half, c + half, listOf(Color(from), Color(to)))
        }
    }
}
