package com.xiebro.campushelper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** 线性图标，避免引入 Material 组件主题。 */
object AppIcons {
    private fun lineIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.stroke(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    val CheckCircle: ImageVector = lineIcon("CheckCircle") {
        stroke {
            moveTo(12f, 3f)
            curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
            curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
            curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
            curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
            close()
            moveTo(7.5f, 12.4f)
            lineTo(10.6f, 15.5f)
            lineTo(16.8f, 8.6f)
        }
    }

    val Book: ImageVector = lineIcon("Book") {
        stroke {
            moveTo(4f, 5.5f)
            curveTo(7f, 4.4f, 10f, 5f, 12f, 6.8f)
            curveTo(14f, 5f, 17f, 4.4f, 20f, 5.5f)
            lineTo(20f, 18.5f)
            curveTo(17f, 17.6f, 14f, 18.2f, 12f, 19.8f)
            curveTo(10f, 18.2f, 7f, 17.6f, 4f, 18.5f)
            close()
            moveTo(12f, 6.8f)
            lineTo(12f, 19.8f)
        }
    }

    val Person: ImageVector = lineIcon("Person") {
        stroke {
            moveTo(12f, 4.5f)
            curveTo(13.93f, 4.5f, 15.5f, 6.07f, 15.5f, 8f)
            curveTo(15.5f, 9.93f, 13.93f, 11.5f, 12f, 11.5f)
            curveTo(10.07f, 11.5f, 8.5f, 9.93f, 8.5f, 8f)
            curveTo(8.5f, 6.07f, 10.07f, 4.5f, 12f, 4.5f)
            close()
            moveTo(4.8f, 20f)
            curveTo(4.8f, 16.6f, 8f, 14f, 12f, 14f)
            curveTo(16f, 14f, 19.2f, 16.6f, 19.2f, 20f)
        }
    }

    val Scan: ImageVector = lineIcon("Scan") {
        stroke {
            moveTo(4f, 8f)
            lineTo(4f, 5f)
            lineTo(7f, 5f)
            moveTo(17f, 5f)
            lineTo(20f, 5f)
            lineTo(20f, 8f)
            moveTo(20f, 16f)
            lineTo(20f, 19f)
            lineTo(17f, 19f)
            moveTo(7f, 19f)
            lineTo(4f, 19f)
            lineTo(4f, 16f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }

    val Add: ImageVector = lineIcon("Add") {
        stroke {
            moveTo(12f, 5f)
            lineTo(12f, 19f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }

    val Settings: ImageVector = lineIcon("Settings") {
        stroke {
            moveTo(12f, 8.5f)
            curveTo(13.93f, 8.5f, 15.5f, 10.07f, 15.5f, 12f)
            curveTo(15.5f, 13.93f, 13.93f, 15.5f, 12f, 15.5f)
            curveTo(10.07f, 15.5f, 8.5f, 13.93f, 8.5f, 12f)
            curveTo(8.5f, 10.07f, 10.07f, 8.5f, 12f, 8.5f)
            close()
            moveTo(12f, 3.5f)
            lineTo(12f, 6f)
            moveTo(12f, 18f)
            lineTo(12f, 20.5f)
            moveTo(3.5f, 12f)
            lineTo(6f, 12f)
            moveTo(18f, 12f)
            lineTo(20.5f, 12f)
            moveTo(6f, 6f)
            lineTo(7.8f, 7.8f)
            moveTo(16.2f, 16.2f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(16.2f, 7.8f)
            moveTo(7.8f, 16.2f)
            lineTo(6f, 18f)
        }
    }

    val Delete: ImageVector = lineIcon("Delete") {
        stroke {
            moveTo(5f, 7f)
            lineTo(19f, 7f)
            moveTo(9f, 7f)
            lineTo(9f, 4.5f)
            lineTo(15f, 4.5f)
            lineTo(15f, 7f)
            moveTo(7f, 7f)
            lineTo(8f, 20f)
            lineTo(16f, 20f)
            lineTo(17f, 7f)
            moveTo(10f, 10.5f)
            lineTo(10f, 16.5f)
            moveTo(14f, 10.5f)
            lineTo(14f, 16.5f)
        }
    }

    val Refresh: ImageVector = lineIcon("Refresh") {
        stroke {
            moveTo(19f, 12f)
            curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
            curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
            curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f)
            curveTo(14.5f, 5f, 16.7f, 6.3f, 18f, 8.2f)
            moveTo(18.5f, 4.5f)
            lineTo(18.5f, 8.5f)
            lineTo(14.5f, 8.5f)
        }
    }

    val More: ImageVector = lineIcon("More") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 10.5f)
            curveTo(6.83f, 10.5f, 7.5f, 11.17f, 7.5f, 12f)
            curveTo(7.5f, 12.83f, 6.83f, 13.5f, 6f, 13.5f)
            curveTo(5.17f, 13.5f, 4.5f, 12.83f, 4.5f, 12f)
            curveTo(4.5f, 11.17f, 5.17f, 10.5f, 6f, 10.5f)
            close()
            moveTo(12f, 10.5f)
            curveTo(12.83f, 10.5f, 13.5f, 11.17f, 13.5f, 12f)
            curveTo(13.5f, 12.83f, 12.83f, 13.5f, 12f, 13.5f)
            curveTo(11.17f, 13.5f, 10.5f, 12.83f, 10.5f, 12f)
            curveTo(10.5f, 11.17f, 11.17f, 10.5f, 12f, 10.5f)
            close()
            moveTo(18f, 10.5f)
            curveTo(18.83f, 10.5f, 19.5f, 11.17f, 19.5f, 12f)
            curveTo(19.5f, 12.83f, 18.83f, 13.5f, 18f, 13.5f)
            curveTo(17.17f, 13.5f, 16.5f, 12.83f, 16.5f, 12f)
            curveTo(16.5f, 11.17f, 17.17f, 10.5f, 18f, 10.5f)
            close()
        }
    }

    val ChevronRight: ImageVector = lineIcon("ChevronRight") {
        stroke {
            moveTo(9f, 5.5f)
            lineTo(15.5f, 12f)
            lineTo(9f, 18.5f)
        }
    }
}
