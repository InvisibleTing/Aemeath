package io.github.aemeath.ui

import androidx.compose.animation.core.SpringSpec
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import kotlin.math.PI

/*
 * Letras de la app, con el estilo editorial de Shorekeeper (todas con licencia libre SIL OFL):
 * Pinyon Script para el nombre de cada pantalla, EB Garamond para encabezados y
 * Montserrat en mayúsculas espaciadas para las etiquetas pequeñas.
 */

// Un archivo por grosor: con letras variables Android usa el grosor de fábrica y salían finísimas
private fun face(resId: Int, weight: Int, italic: Boolean = false) =
    Font(resId, FontWeight(weight), if (italic) FontStyle.Italic else FontStyle.Normal)

/** Caligráfica: solo para el nombre de la app y de cada pantalla. */
val Script = FontFamily(Font(R.font.pinyon_script, FontWeight.Normal))

val Garamond = FontFamily(
    face(R.font.eb_garamond_500, 500),
    face(R.font.eb_garamond_600, 600),
    face(R.font.eb_garamond_italic_400, 400, italic = true),
)

val Grotesk = FontFamily(
    face(R.font.montserrat_400, 400),
    face(R.font.montserrat_500, 500),
    face(R.font.montserrat_600, 600),
)

private val Base = Typography()

val AemeathTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    displayMedium = Base.displayMedium.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    displaySmall = Base.displaySmall.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    headlineLarge = Base.headlineLarge.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    headlineMedium = Base.headlineMedium.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    headlineSmall = Base.headlineSmall.copy(fontFamily = Garamond, fontWeight = FontWeight.Medium),
    titleLarge = Base.titleLarge.copy(fontFamily = Garamond, fontWeight = FontWeight.SemiBold, fontSize = 23.sp),
    titleMedium = Base.titleMedium.copy(fontFamily = Garamond, fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    titleSmall = Base.titleSmall.copy(fontFamily = Garamond, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = Base.bodyLarge.copy(fontFamily = Grotesk, fontSize = 15.sp),
    bodyMedium = Base.bodyMedium.copy(fontFamily = Grotesk, fontSize = 14.sp),
    bodySmall = Base.bodySmall.copy(fontFamily = Grotesk, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = Base.labelLarge.copy(fontFamily = Grotesk, fontWeight = FontWeight.Medium),
    labelMedium = Base.labelMedium.copy(fontFamily = Grotesk, fontWeight = FontWeight.Medium),
    labelSmall = Base.labelSmall.copy(fontFamily = Grotesk, fontWeight = FontWeight.Medium),
)

/** Estilos con nombre propio. */
object AeType {
    /** El nombre de la pantalla, grande y caligráfico: «Aemeath», «Mezclas», «Dormir». */
    val Page = TextStyle(fontFamily = Script, fontSize = 50.sp, lineHeight = 58.sp)

    /** Etiqueta pequeña en mayúsculas espaciadas, encima de un encabezado. */
    val Strap = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, letterSpacing = 2.4.sp)

    /** Números grandes (cronómetro, puntuación). */
    val Big = TextStyle(fontFamily = Garamond, fontWeight = FontWeight.Medium, fontSize = 46.sp, lineHeight = 50.sp)
}

/** Resortes (respuesta en segundos y amortiguación) en lugar de animaciones de duración fija. */
object Fluid {
    fun <T> spring(response: Float = 0.45f, damping: Float = 0.86f): SpringSpec<T> {
        val w = 2f * PI.toFloat() / response
        return androidx.compose.animation.core.spring(dampingRatio = damping, stiffness = w * w)
    }

    /** Más elástico, para lo que se toca con el dedo. */
    fun <T> bouncy(): SpringSpec<T> = spring(0.4f, 0.7f)
}
