package com.aj.campusalert.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    // Eye open — visibility on
    val Visibility: ImageVector
        get() =
            ImageVector
                .Builder(
                    name = "Visibility",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                ).path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(12.0f, 4.5f)
                    curveTo(7.0f, 4.5f, 2.73f, 7.61f, 1.0f, 12.0f)
                    curveTo(2.73f, 16.39f, 7.0f, 19.5f, 12.0f, 19.5f)
                    curveTo(17.0f, 19.5f, 21.27f, 16.39f, 23.0f, 12.0f)
                    curveTo(21.27f, 7.61f, 17.0f, 4.5f, 12.0f, 4.5f)
                    close()
                    moveTo(12.0f, 17.0f)
                    curveTo(9.24f, 17.0f, 7.0f, 14.76f, 7.0f, 12.0f)
                    curveTo(7.0f, 9.24f, 9.24f, 7.0f, 12.0f, 7.0f)
                    curveTo(14.76f, 7.0f, 17.0f, 9.24f, 17.0f, 12.0f)
                    curveTo(17.0f, 14.76f, 14.76f, 17.0f, 12.0f, 17.0f)
                    close()
                    moveTo(12.0f, 9.0f)
                    curveTo(10.34f, 9.0f, 9.0f, 10.34f, 9.0f, 12.0f)
                    curveTo(9.0f, 13.66f, 10.34f, 15.0f, 12.0f, 15.0f)
                    curveTo(13.66f, 15.0f, 15.0f, 13.66f, 15.0f, 12.0f)
                    curveTo(15.0f, 10.34f, 13.66f, 9.0f, 12.0f, 9.0f)
                    close()
                }.build()

    // Eye closed — visibility off
    val VisibilityOff: ImageVector
        get() =
            ImageVector
                .Builder(
                    name = "VisibilityOff",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                ).path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(12.0f, 7.0f)
                    curveTo(14.76f, 7.0f, 17.0f, 9.24f, 17.0f, 12.0f)
                    curveTo(17.0f, 12.65f, 16.87f, 13.26f, 16.64f, 13.83f)
                    lineTo(19.56f, 16.75f)
                    curveTo(21.07f, 15.49f, 22.26f, 13.86f, 22.99f, 12.0f)
                    curveTo(21.26f, 7.61f, 16.99f, 4.5f, 11.99f, 4.5f)
                    curveTo(10.59f, 4.5f, 9.25f, 4.75f, 8.01f, 5.2f)
                    lineTo(10.17f, 7.36f)
                    curveTo(10.74f, 7.13f, 11.35f, 7.0f, 12.0f, 7.0f)
                    close()
                    moveTo(2.0f, 4.27f)
                    lineTo(4.28f, 6.55f)
                    lineTo(4.74f, 7.01f)
                    curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1.0f, 12.0f)
                    curveTo(2.73f, 16.39f, 7.0f, 19.5f, 12.0f, 19.5f)
                    curveTo(13.55f, 19.5f, 15.03f, 19.2f, 16.38f, 18.66f)
                    lineTo(16.8f, 19.08f)
                    lineTo(19.73f, 22.0f)
                    lineTo(21.0f, 20.73f)
                    lineTo(3.27f, 3.0f)
                    lineTo(2.0f, 4.27f)
                    close()
                    moveTo(7.53f, 9.8f)
                    lineTo(9.08f, 11.35f)
                    curveTo(9.03f, 11.56f, 9.0f, 11.78f, 9.0f, 12.0f)
                    curveTo(9.0f, 13.66f, 10.34f, 15.0f, 12.0f, 15.0f)
                    curveTo(12.22f, 15.0f, 12.44f, 14.97f, 12.65f, 14.92f)
                    lineTo(14.2f, 16.47f)
                    curveTo(13.53f, 16.8f, 12.79f, 17.0f, 12.0f, 17.0f)
                    curveTo(9.24f, 17.0f, 7.0f, 14.76f, 7.0f, 12.0f)
                    curveTo(7.0f, 11.21f, 7.2f, 10.47f, 7.53f, 9.8f)
                    close()
                    moveTo(11.84f, 9.02f)
                    lineTo(14.98f, 12.16f)
                    lineTo(15.0f, 12.0f)
                    curveTo(15.0f, 10.34f, 13.66f, 9.0f, 12.0f, 9.0f)
                    lineTo(11.84f, 9.02f)
                    close()
                }.build()
}
