package com.gestor.clientes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Verde = Color(0xFF0E9F6E)
val VerdeEscuro = Color(0xFF047857)
val VerdeProfundo = Color(0xFF064E3B)
val Vermelho = Color(0xFFDC2626)
val Ambar = Color(0xFFB45309)

private val CoresClaras = lightColorScheme(
    primary = VerdeEscuro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = VerdeProfundo,
    secondary = Verde,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F7F0),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    background = Color(0xFFEEF2F6),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFF1F4F8),
    onSurfaceVariant = Color(0xFF667085),
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F4F8),
    surfaceContainerHighest = Color(0xFFE9EEF5),
    outline = Color(0xFFE4E9F0),
    outlineVariant = Color(0xFFE4E9F0),
    error = Vermelho,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFFB42318),
    inverseSurface = Color(0xFF101828),
    inverseOnSurface = Color(0xFFF2F4F7)
)

private val CoresEscuras = darkColorScheme(
    primary = Verde,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E24),
    secondaryContainer = Color(0xFF0E2B22),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0B1220),
    background = Color(0xFF0A111D),
    onBackground = Color(0xFFE9F0F8),
    surface = Color(0xFF131D2E),
    onSurface = Color(0xFFE9F0F8),
    surfaceVariant = Color(0xFF1B283B),
    onSurfaceVariant = Color(0xFF9DAEC4),
    surfaceContainer = Color(0xFF0F1826),
    surfaceContainerHigh = Color(0xFF1B283B),
    surfaceContainerHighest = Color(0xFF223148),
    outline = Color(0xFF253349),
    outlineVariant = Color(0xFF253349),
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF3B1D1D),
    onErrorContainer = Color(0xFFFCA5A5),
    inverseSurface = Color(0xFFE9F0F8),
    inverseOnSurface = Color(0xFF0A111D)
)

private val Tipografia = Typography(
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold)
)

val PaletaAvatares = listOf(
    Color(0xFF0E9F6E) to Color(0xFF047857),
    Color(0xFF3B82F6) to Color(0xFF1D4ED8),
    Color(0xFF8B5CF6) to Color(0xFF6D28D9),
    Color(0xFFEC4899) to Color(0xFFBE185D),
    Color(0xFFF59E0B) to Color(0xFFB45309),
    Color(0xFF06B6D4) to Color(0xFF0E7490),
    Color(0xFFF97316) to Color(0xFFC2410C),
    Color(0xFF10B981) to Color(0xFF059669)
)

fun coresAvatar(nome: String): Pair<Color, Color> {
    var hash = 0
    for (c in nome) hash = (hash + c.code * 13) % 9973
    return PaletaAvatares[(hash % PaletaAvatares.size + PaletaAvatares.size) % PaletaAvatares.size]
}

fun brushAvatar(nome: String): Brush {
    val cores = coresAvatar(nome)
    return Brush.linearGradient(listOf(cores.first, cores.second))
}

@Composable
fun temaEscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun coresStatus(status: String): Pair<Color, Color> {
    val escuro = temaEscuro()
    return if (status == "vencido") {
        (if (escuro) Color(0xFFFCA5A5) else Color(0xFFB42318)) to
            (if (escuro) Color(0x268F1F1F) else Color(0xFFFDECEC))
    } else {
        (if (escuro) Color(0xFF6EE7B7) else Color(0xFF067647)) to
            (if (escuro) Color(0x2610B981) else Color(0xFFE6F7F0))
    }
}

@Composable
fun corRelativa(classe: String): Color {
    val escuro = temaEscuro()
    return when (classe) {
        "late" -> if (escuro) Color(0xFFFCA5A5) else Color(0xFFB42318)
        "today" -> if (escuro) Color(0xFFFCD34D) else Color(0xFFB45309)
        else -> if (escuro) Color(0xFF6EE7B7) else Color(0xFF067647)
    }
}

@Composable
fun corAtraso(): Color = if (temaEscuro()) Color(0xFFFCA5A5) else Color(0xFFB42318)

@Composable
fun corSucesso(): Color = if (temaEscuro()) Color(0xFF6EE7B7) else Color(0xFF067647)

@Composable
fun brushHero(): Brush {
    val escuro = temaEscuro()
    return if (escuro) {
        Brush.linearGradient(
            listOf(Color(0xFF04251D), Color(0xFF07513D), Color(0xFF0A7A5A))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFF064E3B), Color(0xFF0B7A57), Color(0xFF0E9F6E))
        )
    }
}

val FormaGrande = RoundedCornerShape(18.dp)
val FormaMedia = RoundedCornerShape(14.dp)
val FormaPequena = RoundedCornerShape(10.dp)

@Composable
fun GestorTheme(tema: String, content: @Composable () -> Unit) {
    val escuro = when (tema) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    SideEffect {
        // As cores das barras são ajustadas no AppRoot, que tem acesso à janela.
    }

    MaterialTheme(
        colorScheme = if (escuro) CoresEscuras else CoresClaras,
        typography = Tipografia,
        shapes = androidx.compose.material3.Shapes(
            small = FormaPequena,
            medium = FormaMedia,
            large = FormaGrande,
            extraLarge = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
