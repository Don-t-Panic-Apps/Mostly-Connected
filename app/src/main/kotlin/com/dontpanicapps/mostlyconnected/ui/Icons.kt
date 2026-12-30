package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icone a tratto arrotondato, disegnate per l'app. */
object AppIcons {
    val Back = line("M14 5L7 12L14 19")
    val Forward = line("M10 5L17 12L10 19")
    val Sun = line("M12 8A4 4 0 1 0 12 16A4 4 0 1 0 12 8M12 2V4M12 20V22M2 12H4M20 12H22M5 5L6.500 6.500M17.500 17.500L19 19M19 5L17.500 6.500M6.500 17.500L5 19")
    val Target = line("M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3M12 8A4 4 0 1 0 12 16A4 4 0 1 0 12 8M12 11.900V12.100")
    val Flag = line("M6 21V4M6 4H18L15 8.500L18 13H6", 2.6f)
    val Home = line("M4 11L12 4L20 11M6 9.500V20H18V9.500M10 20V14H14V20")
    val Undo = line("M8 5L4 9L8 13M4 9H14A5 5 0 0 1 14 19H9")
    val Redo = line("M16 5L20 9L16 13M20 9H10A5 5 0 0 0 10 19H15")
    val Clear = line("M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16")
    val Arrange = line("M12 5L5 18H19ZM12 5V13M12 13L5 18M12 13L19 18")
    val Probe = line("M2 12C5 6.500 8.500 5 12 5S19 6.500 22 12C19 17.500 15.500 19 12 19S5 17.500 2 12ZM12 9A3 3 0 1 0 12 15A3 3 0 1 0 12 9")
    val Hint = line("M9 17C9 14 6 13 6 9A6 6 0 0 1 18 9C18 13 15 14 15 17ZM10 21H14")
    val Erase = line("M9 5H20V19H9L3 12ZM12 9.500L17 14.500M17 9.500L12 14.500")
    val Calculator = line("M6 3H18A1.500 1.500 0 0 1 19.500 4.500V19.500A1.500 1.500 0 0 1 18 21H6A1.500 1.500 0 0 1 4.500 19.500V4.500A1.500 1.500 0 0 1 6 3ZM8 6.500H16V9H8ZM8.500 13V13.100M12 13V13.100M15.500 13V13.100M8.500 17V17.100M12 17V17.100M15.500 17V17.100")
    val Gear = line("M12 8.500A3.500 3.500 0 1 0 12 15.500A3.500 3.500 0 1 0 12 8.500M12 2V5M12 19V22M2 12H5M19 12H22M5 5L7 7M17 17L19 19M19 5L17 7M7 17L5 19")
    val Map = line("M5 6L12 18L19 6M5 4A2 2 0 1 0 5 8A2 2 0 1 0 5 4M19 4A2 2 0 1 0 19 8A2 2 0 1 0 19 4M12 16A2 2 0 1 0 12 20A2 2 0 1 0 12 16")
    val Bolt = line("M13 2L5 14H11L10 22L19 9H13Z")
    val Flask = line("M9 3H15M10 3V9L4.500 19A1.500 1.500 0 0 0 6 21H18A1.500 1.500 0 0 0 19.500 19L14 9V3M7.500 14H16.500")
    val Book = line("M12 6C10 4 7 4 3 4.500V19C7 18.500 10 18.500 12 20.500C14 18.500 17 18.500 21 19V4.500C17 4 14 4 12 6ZM12 6V20")
    val Share = line("M12 15V3M7 8L12 3L17 8M5 13V20H19V13")
    val Check = line("M5 12.500L10 17.500L19 7", 3f)
    val Cross = line("M6 6L18 18M18 6L6 18", 3f)
    val Trophy = line("M8 4H16V10A4 4 0 0 1 8 10ZM8 6H4.500C4.500 9 6 10.500 8 10.500M16 6H19.500C19.500 9 18 10.500 16 10.500M12 14V18M8 20H16")
    val Lock = line("M6 11H18V20H6ZM8.500 11V8A3.500 3.500 0 0 1 15.500 8V11")
    val Clock = line("M12 4A8 8 0 1 0 12 20A8 8 0 1 0 12 4M12 8V12L15 14")
    val Plus = line("M12 5V19M5 12H19", 2.8f)
    val Minus = line("M5 12H19", 2.8f)
    val Dice = line("M5 5H19V19H5ZM9 9V9.010M15 15V15.010M15 9V9.010M9 15V15.010", 2.4f)
    val Play = line("M8 5L19 12L8 19Z")
    val Pen = line("M4 20L5 15.500L16 4.500L19.500 8L8.500 19ZM13.500 7L17 10.500")
    val Star = fill("M12 2.500L15 8.900L22 9.800L16.900 14.600L18.200 21.500L12 18.100L5.800 21.500L7.100 14.600L2 9.800L9 8.900Z")

    private fun builder(name: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)

    private fun line(d: String, width: Float = 2.2f) = builder("line").addPath(
        pathData = addPathNodes(d),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

    private fun fill(d: String) = builder("fill").addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black)).build()
}
