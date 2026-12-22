package app.dzen.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.dzen.ui.theme.Palette
import kotlin.random.Random

/** Туманность макета: два цвета свечения, фон, сила и звёзды. [fade] — к низу гаснет в фон страницы. */
@Immutable
data class Nebula(
    val a: Color,
    val b: Color,
    val ground: Color = Palette.bg,
    val strength: Float = 0.9f,
    val fade: Boolean = true,
    val stars: Float = 1f,
) {
    companion object {
        val Violet = Nebula(Color(0xFF2B1C8F), Color(0xFF5A1FA0), strength = 1f)
        val Evening = Nebula(Color(0xFF3A1FA8), Color(0xFF8A1F6A), stars = 1.3f)
        val Ember = Nebula(Color(0xFFA53A08), Color(0xFF6E1D3A), stars = 0.8f)
        val System = Nebula(Color(0xFF14457F), Color(0xFF3A1FA0))
        val Week = Nebula(Color(0xFF1C3FA8), Color(0xFF4A2AB0))

        /** Карточка цикла: свечение по всей площади, звёзд почти нет. */
        val Card = Nebula(Color(0xFF4A2FD0), Color(0xFF8A2FD8), Color(0xFF31167E), strength = 0.8f, fade = false, stars = 0.35f)
    }
}

/**
 * Рисует туманность на всю площадь. Картинка неподвижна, поэтому слой Offscreen:
 * шейдер считается один раз, а при прокрутке двигается готовая текстура.
 */
@Composable
fun NebulaFill(nebula: Nebula, modifier: Modifier = Modifier) {
    Box(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) shaderNebula(nebula) else plainNebula(nebula) },
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun CacheDrawScope.shaderNebula(n: Nebula): DrawResult {
    val shader = RuntimeShader(NEBULA_AGSL)
    shader.setFloatUniform("u_size", size.width, size.height)
    shader.setFloatUniform("u_density", density)
    shader.setFloatUniform("u_a", n.a.red, n.a.green, n.a.blue)
    shader.setFloatUniform("u_b", n.b.red, n.b.green, n.b.blue)
    shader.setFloatUniform("u_ground", n.ground.red, n.ground.green, n.ground.blue)
    shader.setFloatUniform("u_strength", n.strength)
    shader.setFloatUniform("u_fade", if (n.fade) 1f else 0f)
    shader.setFloatUniform("u_stars", n.stars)
    val brush = ShaderBrush(shader)
    return onDrawBehind { drawRect(brush) }
}

/** До Android 13 шейдеров AGSL нет: те же цвета мягкими пятнами и россыпь звёзд. */
private fun CacheDrawScope.plainNebula(n: Nebula): DrawResult {
    fun glow(color: Color, x: Float, y: Float, r: Float) = Brush.radialGradient(
        listOf(color.copy(alpha = (0.85f * n.strength).coerceAtMost(1f)), color.copy(alpha = 0f)),
        center = Offset(size.width * x, size.height * y),
        radius = size.width * r,
    )
    val glows = listOf(glow(n.a, 0.05f, 0.1f, 0.7f), glow(n.b, 1f, 0.35f, 0.6f), glow(n.a, 0.75f, 0f, 0.5f))
    val fade = Brush.verticalGradient(0.1f to n.ground.copy(alpha = 0f), 1f to n.ground)
    val random = Random(13)
    val stars = List((size.width * size.height / (74.dp.toPx() * 40.dp.toPx())).toInt()) {
        Triple(Offset(random.nextFloat() * size.width, random.nextFloat() * size.height), random.nextFloat(), 0.4f + random.nextFloat())
    }
    return onDrawBehind {
        drawRect(n.ground)
        glows.forEach { drawRect(it) }
        stars.forEach { (at, light, r) ->
            drawCircle(Color.White.copy(alpha = (light * 0.7f * n.stars).coerceIn(0f, 1f)), r.dp.toPx(), at)
        }
        if (n.fade) drawRect(fade)
    }
}

/**
 * Порт shaders/nebula.glsl из макета. Координаты — в dp от левого нижнего угла, как в WebGL,
 * чтобы рисунок совпадал с макетом при любой плотности экрана.
 */
private const val NEBULA_AGSL = """
uniform float2 u_size;
uniform float u_density;
uniform float3 u_a;
uniform float3 u_b;
uniform float3 u_ground;
uniform float u_strength;
uniform float u_fade;
uniform float u_stars;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x),
        f.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p * 2.03 + 7.1;
        a *= 0.5;
    }
    return v;
}

float stars(float2 p, float cell, float dens, float rad) {
    float2 id = floor(p / cell);
    float2 f = p - id * cell;
    if (hash(id + 3.7) > dens) return 0.0;
    float2 c = float2(hash(id + 11.1), hash(id + 27.9)) * (cell - 10.0) + 5.0;
    float d = length(f - c);
    float s = rad * (0.4 + 0.9 * hash(id + 5.3));
    return 1.0 - smoothstep(s * 0.3, s, d) + 0.25 * exp(-d / (s * 2.2));
}

half4 main(float2 coord) {
    float2 q = float2(coord.x, u_size.y - coord.y);
    float2 uv = q / u_size;
    float2 dp = q / u_density;
    float2 p = dp / 412.0;
    float a = fbm(p * 1.6 + float2(2.0, 9.0));
    float b = fbm(p * 2.1 + float2(14.0, 3.0));
    float side = smoothstep(0.1, 0.95, abs(uv.x - 0.45) * 1.7);
    float m = mix(1.0, smoothstep(0.0, 0.85, uv.y), u_fade);
    float3 col = u_ground;
    col += u_a * smoothstep(0.32, 0.85, a) * (0.45 + 0.75 * side) * u_strength * m * 1.35;
    col += u_b * smoothstep(0.42, 0.85, b) * (0.25 + 0.8 * side) * u_strength * m;
    float st = stars(dp, 26.0, 0.22, 0.9) * 0.55 + stars(dp + 90.0, 74.0, 0.4, 1.6);
    col += float3(0.92, 0.93, 1.0) * st * u_stars * m;
    col += (hash(floor(q)) - 0.5) * 0.022 * m;
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""
