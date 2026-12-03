package io.github.nosovmihail.sudoku.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Small set of 24dp Material-style glyphs, drawn from path data so no icon library is needed. */
object AppIcons {
    val Undo by lazy {
        icon(
            "Undo",
            "M12.5,8c-2.65,0 -5.05,0.99 -6.9,2.6L2,7v9h9l-3.62,-3.62c1.39,-1.16 3.16,-1.88 5.12,-1.88 " +
                "3.54,0 6.55,2.31 7.6,5.5l2.37,-0.78C21.08,11.03 17.15,8 12.5,8z",
        )
    }

    val Erase by lazy {
        icon(
            "Erase",
            "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15" +
                "c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 " +
                "12.59,12 9,8.41 10.41,7 14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z",
        )
    }

    val Hint by lazy {
        icon(
            "Hint",
            "M9,21c0,0.55 0.45,1 1,1h4c0.55,0 1,-0.45 1,-1v-1H9v1zM12,2C8.14,2 5,5.14 5,9c0,2.38 " +
                "1.19,4.47 3,5.74V17c0,0.55 0.45,1 1,1h6c0.55,0 1,-0.45 1,-1v-2.26c1.81,-1.27 3,-3.36 " +
                "3,-5.74 0,-3.86 -3.14,-7 -7,-7z",
        )
    }

    val Pencil by lazy {
        icon(
            "Pencil",
            "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41" +
                "l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z",
        )
    }

    /** Magic wand with sparkles. */
    val QuickNotes by lazy {
        icon(
            "QuickNotes",
            "M7.5,5.6L10,7 8.6,4.5 10,2 7.5,3.4 5,2 6.4,4.5 5,7zM19.5,15.4L17,14l1.4,2.5L17,19l2.5,-1.4" +
                "L22,19l-1.4,-2.5L22,14zM22,2l-2.5,1.4L17,2l1.4,2.5L17,7l2.5,-1.4L22,7l-1.4,-2.5zM13.34,12.78" +
                "l2.44,-2.44 -2.12,-2.12 -2.44,2.44 2.12,2.12zM14.37,7.29l1.34,1.34c0.39,0.39 0.39,1.02 0,1.41" +
                "L5.04,20.71c-0.39,0.39 -1.02,0.39 -1.41,0l-1.34,-1.34c-0.39,-0.39 -0.39,-1.02 0,-1.41L12.96,7.29" +
                "c0.39,-0.39 1.02,-0.39 1.41,0z",
        )
    }

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()
}
