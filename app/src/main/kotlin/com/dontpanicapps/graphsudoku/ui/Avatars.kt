package com.dontpanicapps.graphsudoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.game.Avatar
import com.dontpanicapps.graphsudoku.game.Profile
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette

private val Avatar.mood: Mood?
    get() = when (this) {
        Avatar.CALM -> Mood.IDLE
        Avatar.HELLO -> Mood.HELLO
        Avatar.HAPPY -> Mood.HAPPY
        Avatar.CURIOUS -> Mood.THINK
        Avatar.SHY -> Mood.SAD
        Avatar.GUIDE -> Mood.POINT
        else -> null
    }

val Avatar.label: Int
    get() = when (this) {
        Avatar.CALM -> R.string.avatar_calm
        Avatar.HELLO -> R.string.avatar_hello
        Avatar.HAPPY -> R.string.avatar_happy
        Avatar.CURIOUS -> R.string.avatar_curious
        Avatar.SHY -> R.string.avatar_shy
        Avatar.GUIDE -> R.string.avatar_guide
        Avatar.CAT -> R.string.avatar_cat
        Avatar.FOX -> R.string.avatar_fox
        Avatar.OWL -> R.string.avatar_owl
        Avatar.OCTOPUS -> R.string.avatar_octopus
        Avatar.BEE -> R.string.avatar_bee
        Avatar.SPIDER -> R.string.avatar_spider
        Avatar.HUB -> R.string.avatar_hub
        Avatar.RING -> R.string.avatar_ring
        Avatar.CLIQUE -> R.string.avatar_clique
        Avatar.BRANCH -> R.string.avatar_branch
        Avatar.TWINS -> R.string.avatar_twins
        Avatar.MATCH -> R.string.avatar_match
    }

/** L'avatar scelto. Chi ha nascosto Ed e non ha scelto altro vede l'iniziale del nome. */
@Composable
fun AvatarBadge(profile: Profile, mascot: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val mood = profile.avatar.mood
    val drawing = Drawings[profile.avatar]
    Box(modifier.size(size).clip(CircleShape).background(p.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        when {
            drawing != null -> Portrait(drawing, size)
            mascot && mood != null -> Ed(mood, size * 0.9f)
            else -> Text(profile.name.take(1).ifEmpty { "?" }.uppercase(), color = p.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Una forma del disegno, su una tela di 100 × 100. Con [stroke] è una linea, altrimenti è piena. */
private class Layer(val color: Char, val path: String, val stroke: Float = 0f)
private class Drawing(val ground: Char, vararg val layers: Layer)

@Composable
private fun Portrait(d: Drawing, size: Dp) {
    val paths = remember(d) { d.layers.map { PathParser().parsePathString(it.path).toPath() } }
    Canvas(Modifier.size(size)) {
        drawRect(Inks.getValue(d.ground))
        scale(this.size.width / 100f, pivot = Offset.Zero) {
            d.layers.forEachIndexed { i, l ->
                drawPath(paths[i], Inks.getValue(l.color), style = if (l.stroke > 0f) Stroke(l.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill)
            }
        }
    }
}

/** Colori degli avatar: gli stessi nel tema chiaro e in quello scuro. */
private val Inks = mapOf(
    'I' to Color(0xFF2E2825),
    'S' to Color(0xFFF0A35B),
    'P' to Color(0xFF23605F),
    'W' to Color(0xFFFFFDF9),
    'R' to Color(0xFFC8674B),
    'M' to Color(0xFF97CEC6),
    'B' to Color(0xFF8A5A3C),
    'G' to Color(0xFF8F9BA0),
    'Y' to Color(0xFFE9BE62),
    'L' to Color(0xFFDCE9E5),
    'O' to Color(0xFFF6DFC6),
    'V' to Color(0xFFE8DDE9),
    'D' to Color(0xFF4A3F3A),
)

private val Drawings = mapOf(
    Avatar.CAT to Drawing(
        'O',
        Layer('G', "M24 48L25 20L45 34ZM76 48L75 20L55 34Z"),
        Layer('R', "M29 38L30 28L38 34ZM71 38L70 28L62 34Z"),
        Layer('G', "M22 55a28 25 0 1 0 56 0a28 25 0 1 0 -56 0Z"),
        Layer('W', "M38 65a12 9 0 1 0 24 0a12 9 0 1 0 -24 0Z"),
        Layer('I', "M34.8 53a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0ZM56.8 53a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0Z"),
        Layer('W', "M39 51.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM61 51.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('R', "M46.5 60H53.5L50 64.5Z"),
        Layer('I', "M50 64.5V67M50 67Q46 71 42.5 68M50 67Q54 71 57.5 68", 2.4f),
        Layer('I', "M20 58L31 61M19 67L31 66M80 58L69 61M81 67L69 66", 1.8f),
    ),
    Avatar.FOX to Drawing(
        'L',
        Layer('S', "M21 50L23 17L46 35ZM79 50L77 17L54 35Z"),
        Layer('D', "M25 30L23.5 17L33 25ZM75 30L76.500 17L67 25Z"),
        Layer('S', "M20 47Q50 22 80 47Q76 66 50 82Q24 66 20 47Z"),
        Layer('W', "M20.500 49Q36 50 50 70Q64 50 79.500 49Q75 66 50 82Q25 66 20.500 49Z"),
        Layer('I', "M34.2 50a3.8 4.8 0 1 0 7.6 0a3.8 4.8 0 1 0 -7.6 0ZM58.2 50a3.8 4.8 0 1 0 7.6 0a3.8 4.8 0 1 0 -7.6 0Z"),
        Layer('W', "M38 48.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM62 48.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('I', "M45 78a5 4 0 1 0 10 0a5 4 0 1 0 -10 0Z"),
    ),
    Avatar.OWL to Drawing(
        'O',
        Layer('P', "M24 22Q34 30 50 29Q66 30 76 22L78 56A28 28 0 0 1 22 56Z"),
        Layer('M', "M33 70a17 14 0 1 0 34 0a17 14 0 1 0 -34 0Z"),
        Layer('W', "M23.5 46a13.5 13.5 0 1 0 27 0a13.5 13.5 0 1 0 -27 0ZM49.5 46a13.5 13.5 0 1 0 27 0a13.5 13.5 0 1 0 -27 0Z"),
        Layer('I', "M33.5 46a5.5 6.9 0 1 0 11 0a5.5 6.9 0 1 0 -11 0ZM55.5 46a5.5 6.9 0 1 0 11 0a5.5 6.9 0 1 0 -11 0Z"),
        Layer('W', "M39 44.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM61 44.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('S', "M44.500 54H55.500L50 63Z"),
        Layer('P', "M41 70Q44 74 47 70M53 70Q56 74 59 70M47 77Q50 81 53 77", 2.4f),
    ),
    Avatar.OCTOPUS to Drawing(
        'L',
        Layer('R', "M30 55Q28 76 15 73M38 60Q38 82 27 85M46 62Q47 84 43 89M54 62Q53 84 57 89M62 60Q62 82 73 85M70 55Q72 76 85 73", 7.5f),
        Layer('R', "M25 41a25 26 0 1 0 50 0a25 26 0 1 0 -50 0Z"),
        Layer('I', "M36.8 45a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0ZM54.8 45a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0Z"),
        Layer('W', "M41 43.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM59 43.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('I', "M45 53Q50 59 55 53", 3f),
        Layer('W', "M34.5 26a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0ZM45 21a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z"),
    ),
    Avatar.BEE to Drawing(
        'L',
        Layer('W', "M21 28a15 12 0 1 0 30 0a15 12 0 1 0 -30 0ZM49 28a15 12 0 1 0 30 0a15 12 0 1 0 -30 0Z"),
        Layer('G', "M36 16A15 12 0 1 0 36.100 16ZM64 16A15 12 0 1 0 64.100 16Z", 1.6f),
        Layer('Y', "M23 58a27 24 0 1 0 54 0a27 24 0 1 0 -54 0Z"),
        Layer('I', "M31 41Q26 58 31 75M69 41Q74 58 69 75", 7f),
        Layer('I', "M43 35Q41 24 34 20M57 35Q59 24 66 20", 2.8f),
        Layer('I', "M30.5 19.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0ZM63.5 19.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z"),
        Layer('I', "M38.8 54a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0ZM52.8 54a4.2 5.2 0 1 0 8.4 0a4.2 5.2 0 1 0 -8.4 0Z"),
        Layer('W', "M43 52.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM57 52.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('I', "M45 63Q50 69 55 63", 3f),
    ),
    Avatar.SPIDER to Drawing(
        'V',
        Layer('G', "M50 0V32", 2f),
        Layer('D', "M34 48Q20 38 14 48M32 56Q17 52 11 63M34 64Q20 66 17 79M38 70Q29 76 29 88M66 48Q80 38 86 48M68 56Q83 52 89 63M66 64Q80 66 83 79M62 70Q71 76 71 88", 4f),
        Layer('D', "M28 55a22 22 0 1 0 44 0a22 22 0 1 0 -44 0Z"),
        Layer('W', "M34.5 51a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0ZM50.5 51a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0Z"),
        Layer('I', "M39.2 52a3.8 4.8 0 1 0 7.6 0a3.8 4.8 0 1 0 -7.6 0ZM53.2 52a3.8 4.8 0 1 0 7.6 0a3.8 4.8 0 1 0 -7.6 0Z"),
        Layer('W', "M43 50.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM57 50.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
        Layer('W', "M44 64Q50 69 56 64", 2.8f),
    ),
    Avatar.HUB to Drawing(
        'P',
        Layer('M', "M50 50L50 19M50 50L79 40M50 50L68 75M50 50L32 75M50 50L21 40", 4f),
        Layer('W', "M42 19a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM71 40a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM60 75a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM24 75a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM13 40a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
        Layer('S', "M40.5 50a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
    Avatar.RING to Drawing(
        'P',
        Layer('M', "M50 19L77 34M77 34L77 66M77 66L50 81M50 81L23 66M23 66L23 34M23 34L50 19", 4f),
        Layer('W', "M69 34a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM69 66a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM42 81a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM15 66a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM15 34a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
        Layer('S', "M40.5 19a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
    Avatar.CLIQUE to Drawing(
        'P',
        Layer('M', "M71 29L71 71M71 29L29 71M71 29L29 29M71 71L29 71M71 71L29 29M29 71L29 29", 4f),
        Layer('W', "M63 29a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM63 71a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM21 29a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
        Layer('S', "M19.5 71a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
    Avatar.BRANCH to Drawing(
        'P',
        Layer('M', "M50 20L31 48M50 20L69 48M31 48L20 77M31 48L43 77M69 48L74 77", 4f),
        Layer('W', "M23 48a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM61 48a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM12 77a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM35 77a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM66 77a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
        Layer('S', "M40.5 20a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
    Avatar.TWINS to Drawing(
        'P',
        Layer('M', "M37 50L63 50M37 50L20 29M37 50L20 71M20 29L20 71M63 50L80 29M63 50L80 71M80 29L80 71", 4f),
        Layer('W', "M55 50a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM12 29a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM12 71a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM72 29a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM72 71a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
        Layer('S', "M27.5 50a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
    Avatar.MATCH to Drawing(
        'P',
        Layer('M', "M29 24L71 35M29 50L71 35M29 50L71 65M29 76L71 65M29 24L71 65", 4f),
        Layer('W', "M21 24a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM21 76a8 8 0 1 0 16 0a8 8 0 1 0 -16 0ZM63.5 27.5h15v15h-15ZM63.5 57.5h15v15h-15Z"),
        Layer('S', "M19.5 50a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0Z"),
    ),
)
