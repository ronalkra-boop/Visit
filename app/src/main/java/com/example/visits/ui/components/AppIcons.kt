package com.example.visits.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {

    val Visibility: ImageVector by lazy {
        ImageVector.Builder("Visibility", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 4.5f)
                curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
                close()
                moveTo(12f, 17f)
                curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
                curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
                curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
                curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
                close()
                moveTo(12f, 9f)
                curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
                curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
                curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
                curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
                close()
            }
        }.build()
    }

    val VisibilityOff: ImageVector by lazy {
        ImageVector.Builder("VisibilityOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.58f, 10.58f)
                curveTo(10.21f, 10.95f, 10f, 11.46f, 10f, 12f)
                curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
                curveTo(12.54f, 14f, 13.05f, 13.79f, 13.42f, 13.42f)
                moveTo(9.88f, 5.09f)
                curveTo(10.58f, 4.86f, 11.29f, 4.75f, 12f, 4.75f)
                curveTo(17f, 4.75f, 21.27f, 8.11f, 22.5f, 12f)
                curveTo(21.92f, 13.84f, 20.78f, 15.47f, 19.24f, 16.68f)
                moveTo(6.23f, 6.23f)
                curveTo(4.18f, 7.56f, 2.57f, 9.57f, 1.5f, 12f)
                curveTo(2.73f, 15.89f, 7f, 19.25f, 12f, 19.25f)
                curveTo(13.88f, 19.25f, 15.65f, 18.74f, 17.19f, 17.85f)
            }
        }.build()
    }

    val Analytics: ImageVector by lazy {
        ImageVector.Builder("Analytics", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 9.2f)
                horizontalLineTo(8f)
                verticalLineTo(19f)
                horizontalLineTo(5f)
                close()
                moveTo(10.6f, 5f)
                horizontalLineTo(13.4f)
                verticalLineTo(19f)
                horizontalLineTo(10.6f)
                close()
                moveTo(16.2f, 13f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                horizontalLineTo(16.2f)
                close()
            }
        }.build()
    }

    val Groups: ImageVector by lazy {
        ImageVector.Builder("Groups", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 11f)
                curveTo(17.66f, 11f, 18.99f, 9.66f, 18.99f, 8f)
                curveTo(18.99f, 6.34f, 17.66f, 5f, 16f, 5f)
                curveTo(14.34f, 5f, 13f, 6.34f, 13f, 8f)
                curveTo(13f, 9.66f, 14.34f, 11f, 16f, 11f)
                close()
                moveTo(8f, 11f)
                curveTo(9.66f, 11f, 10.99f, 9.66f, 10.99f, 8f)
                curveTo(10.99f, 6.34f, 9.66f, 5f, 8f, 5f)
                curveTo(6.34f, 5f, 5f, 6.34f, 5f, 8f)
                curveTo(5f, 9.66f, 6.34f, 11f, 8f, 11f)
                close()
                moveTo(8f, 13f)
                curveTo(5.67f, 13f, 1f, 14.17f, 1f, 16.5f)
                verticalLineTo(19f)
                horizontalLineTo(15f)
                verticalLineTo(16.5f)
                curveTo(15f, 14.17f, 10.33f, 13f, 8f, 13f)
                close()
                moveTo(16f, 13f)
                curveTo(15.71f, 13f, 15.38f, 13.02f, 15.03f, 13.05f)
                curveTo(16.19f, 13.89f, 17f, 15.02f, 17f, 16.5f)
                verticalLineTo(19f)
                horizontalLineTo(23f)
                verticalLineTo(16.5f)
                curveTo(23f, 14.17f, 18.33f, 13f, 16f, 13f)
                close()
            }
        }.build()
    }

    val PersonAdd: ImageVector by lazy {
        ImageVector.Builder("PersonAdd", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 12f)
                curveTo(17.21f, 12f, 19f, 10.21f, 19f, 8f)
                curveTo(19f, 5.79f, 17.21f, 4f, 15f, 4f)
                curveTo(12.79f, 4f, 11f, 5.79f, 11f, 8f)
                curveTo(11f, 10.21f, 12.79f, 12f, 15f, 12f)
                close()
                moveTo(6f, 10f)
                verticalLineTo(7f)
                horizontalLineTo(4f)
                verticalLineTo(10f)
                horizontalLineTo(1f)
                verticalLineTo(12f)
                horizontalLineTo(4f)
                verticalLineTo(15f)
                horizontalLineTo(6f)
                verticalLineTo(12f)
                horizontalLineTo(9f)
                verticalLineTo(10f)
                horizontalLineTo(6f)
                close()
                moveTo(15f, 14f)
                curveTo(12.33f, 14f, 7f, 15.34f, 7f, 18f)
                verticalLineTo(20f)
                horizontalLineTo(23f)
                verticalLineTo(18f)
                curveTo(23f, 15.34f, 17.67f, 14f, 15f, 14f)
                close()
            }
        }.build()
    }

    val ChatBubble: ImageVector by lazy {
        ImageVector.Builder("ChatBubble", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                verticalLineTo(22f)
                lineTo(6f, 18f)
                horizontalLineTo(20f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                verticalLineTo(4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
            }
        }.build()
    }

    val DocumentText: ImageVector by lazy {
        ImageVector.Builder("DocumentText", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(8f)
                lineTo(14f, 2f)
                close()
                moveTo(16f, 18f)
                horizontalLineTo(8f)
                verticalLineTo(16f)
                horizontalLineTo(16f)
                verticalLineTo(18f)
                close()
                moveTo(16f, 14f)
                horizontalLineTo(8f)
                verticalLineTo(12f)
                horizontalLineTo(16f)
                verticalLineTo(14f)
                close()
                moveTo(13f, 9f)
                verticalLineTo(3.5f)
                lineTo(18.5f, 9f)
                horizontalLineTo(13f)
                close()
            }
        }.build()
    }

    val Cake: ImageVector by lazy {
        ImageVector.Builder("Cake", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 6f)
                curveTo(13.11f, 6f, 14f, 5.1f, 14f, 4f)
                curveTo(14f, 3.62f, 13.9f, 3.27f, 13.71f, 2.97f)
                lineTo(12f, 0f)
                lineTo(10.29f, 2.97f)
                curveTo(10.1f, 3.27f, 10f, 3.62f, 10f, 4f)
                curveTo(10f, 5.1f, 10.9f, 6f, 12f, 6f)
                close()
                moveTo(18f, 9f)
                horizontalLineTo(13f)
                verticalLineTo(7f)
                horizontalLineTo(11f)
                verticalLineTo(9f)
                horizontalLineTo(6f)
                curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
                verticalLineTo(21f)
                curveTo(3f, 21.55f, 3.45f, 22f, 4f, 22f)
                horizontalLineTo(20f)
                curveTo(20.55f, 22f, 21f, 21.55f, 21f, 21f)
                verticalLineTo(12f)
                curveTo(21f, 10.34f, 19.66f, 9f, 18f, 9f)
                close()
                moveTo(19f, 20f)
                horizontalLineTo(5f)
                verticalLineTo(16f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                close()
            }
        }.build()
    }

    val Church: ImageVector by lazy {
        ImageVector.Builder("Church", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 12.22f)
                verticalLineTo(9f)
                lineTo(13f, 6.5f)
                verticalLineTo(5f)
                horizontalLineTo(15f)
                verticalLineTo(3f)
                horizontalLineTo(13f)
                verticalLineTo(1f)
                horizontalLineTo(11f)
                verticalLineTo(3f)
                horizontalLineTo(9f)
                verticalLineTo(5f)
                horizontalLineTo(11f)
                verticalLineTo(6.5f)
                lineTo(6f, 9f)
                verticalLineTo(12.22f)
                lineTo(2f, 14f)
                verticalLineTo(22f)
                horizontalLineTo(10f)
                verticalLineTo(17f)
                curveTo(10f, 15.9f, 10.9f, 15f, 12f, 15f)
                curveTo(13.1f, 15f, 14f, 15.9f, 14f, 17f)
                verticalLineTo(22f)
                horizontalLineTo(22f)
                verticalLineTo(14f)
                lineTo(18f, 12.22f)
                close()
            }
        }.build()
    }

    val Sync: ImageVector by lazy {
        ImageVector.Builder("Sync", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4f)
                verticalLineTo(1f)
                lineTo(8f, 5f)
                lineTo(12f, 9f)
                verticalLineTo(6f)
                curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f)
                curveTo(18f, 13.01f, 17.75f, 13.97f, 17.3f, 14.8f)
                lineTo(18.76f, 16.26f)
                curveTo(19.54f, 15.03f, 20f, 13.57f, 20f, 12f)
                curveTo(20f, 7.58f, 16.42f, 4f, 12f, 4f)
                close()
                moveTo(12f, 18f)
                curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
                curveTo(6f, 10.99f, 6.25f, 10.03f, 6.7f, 9.2f)
                lineTo(5.24f, 7.74f)
                curveTo(4.46f, 8.97f, 4f, 10.43f, 4f, 12f)
                curveTo(4f, 16.42f, 7.58f, 20f, 12f, 20f)
                verticalLineTo(23f)
                lineTo(16f, 19f)
                lineTo(12f, 15f)
                verticalLineTo(18f)
                close()
            }
        }.build()
    }
}
