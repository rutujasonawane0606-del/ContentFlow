package com.contentflow.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object CreatorIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private val stroke = SolidColor(Color.Black)

    val Home: ImageVector by lazy {
        icon("Home") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(9f)
            }
        }
    }

    val Scripts: ImageVector by lazy {
        icon("Scripts") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f)
                horizontalLineTo(15f)
                lineTo(19f, 7f)
                verticalLineTo(21f)
                horizontalLineTo(6f)
                close()
                moveTo(15f, 3f)
                verticalLineTo(7f)
                horizontalLineTo(19f)
                moveTo(9f, 12f)
                horizontalLineTo(15f)
                moveTo(9f, 16f)
                horizontalLineTo(14f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(8f, 3f)
                verticalLineTo(6f)
                moveTo(16f, 3f)
                verticalLineTo(6f)
                moveTo(4f, 10f)
                horizontalLineTo(20f)
            }
        }
    }

    val Captions: ImageVector by lazy {
        icon("Captions") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 4f)
                lineTo(7f, 20f)
                moveTo(17f, 4f)
                lineTo(15f, 20f)
                moveTo(4f, 9f)
                horizontalLineTo(20f)
                moveTo(3f, 15f)
                horizontalLineTo(19f)
            }
        }
    }

    val Ideas: ImageVector by lazy {
        icon("Ideas") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 18f)
                horizontalLineTo(15f)
                moveTo(10f, 21f)
                horizontalLineTo(14f)
                moveTo(12f, 3f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 16f, 13.5f)
                curveTo(15.2f, 14.3f, 15f, 15f, 15f, 16f)
                horizontalLineTo(9f)
                curveTo(9f, 15f, 8.8f, 14.3f, 8f, 13.5f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12f, 3f)
            }
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = false, 11f, 18f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = false, 11f, 4f)
                moveTo(16.2f, 16.2f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        icon("StarFilled") {
            path(fill = stroke) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.6f)
                lineTo(21.5f, 9.5f)
                lineTo(16.7f, 14.1f)
                lineTo(17.9f, 20.7f)
                lineTo(12f, 17.5f)
                lineTo(6.1f, 20.7f)
                lineTo(7.3f, 14.1f)
                lineTo(2.5f, 9.5f)
                lineTo(9.1f, 8.6f)
                close()
            }
        }
    }

    val StarOutline: ImageVector by lazy {
        icon("StarOutline") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.6f)
                lineTo(21.5f, 9.5f)
                lineTo(16.7f, 14.1f)
                lineTo(17.9f, 20.7f)
                lineTo(12f, 17.5f)
                lineTo(6.1f, 20.7f)
                lineTo(7.3f, 14.1f)
                lineTo(2.5f, 9.5f)
                lineTo(9.1f, 8.6f)
                close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 9f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                horizontalLineTo(9f)
                close()
                moveTo(5f, 15f)
                horizontalLineTo(4f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                moveTo(9f, 6f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(6f)
                moveTo(6f, 6f)
                verticalLineTo(20f)
                horizontalLineTo(18f)
                verticalLineTo(6f)
                moveTo(10f, 10f)
                verticalLineTo(16f)
                moveTo(14f, 10f)
                verticalLineTo(16f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        icon("Bell") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 15f)
                verticalLineTo(10f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6f, 10f)
                verticalLineTo(15f)
                lineTo(4f, 17f)
                horizontalLineTo(20f)
                close()
                moveTo(10f, 20f)
                horizontalLineTo(14f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19f, 6.5f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f)
                horizontalLineTo(8f)
                lineTo(19f, 9f)
                lineTo(15f, 5f)
                lineTo(4f, 16f)
                close()
            }
        }
    }

    val Person: ImageVector by lazy {
        icon("Person") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 12f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 5f)
                moveTo(5f, 20f)
                curveTo(5f, 16f, 8f, 14f, 12f, 14f)
                curveTo(16f, 14f, 19f, 16f, 19f, 20f)
            }
        }
    }

    val Studio: ImageVector by lazy {
        icon("Studio") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val PlayMark: ImageVector by lazy {
        icon("PlayMark") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.5f, 5f)
                horizontalLineTo(20.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 22.5f, 7f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.5f, 19f)
                horizontalLineTo(3.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1.5f, 17f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.5f, 5f)
                moveTo(5.5f, 9f)
                horizontalLineTo(13.5f)
                moveTo(5.5f, 12f)
                horizontalLineTo(11f)
                moveTo(5.5f, 15f)
                horizontalLineTo(10f)
            }
            path(fill = stroke) {
                moveTo(14.5f, 9.5f)
                lineTo(19f, 12.2f)
                lineTo(14.5f, 15f)
                close()
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 21f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 3f)
                moveTo(8.5f, 12.3f)
                lineTo(11f, 14.8f)
                lineTo(15.8f, 9.6f)
            }
        }
    }

    val FilterSliders: ImageVector by lazy {
        icon("FilterSliders") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f)
                horizontalLineTo(14f)
                moveTo(18f, 7f)
                horizontalLineTo(20f)
                moveTo(16f, 5f)
                verticalLineTo(9f)
                moveTo(4f, 12f)
                horizontalLineTo(7f)
                moveTo(11f, 12f)
                horizontalLineTo(20f)
                moveTo(9f, 10f)
                verticalLineTo(14f)
                moveTo(4f, 17f)
                horizontalLineTo(13f)
                moveTo(17f, 17f)
                horizontalLineTo(20f)
                moveTo(15f, 15f)
                verticalLineTo(19f)
            }
        }
    }

    val MoreHoriz: ImageVector by lazy {
        icon("MoreHoriz") {
            path(fill = stroke) {
                moveTo(6f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 13.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 10.5f)
                moveTo(12f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 13.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 10.5f)
                moveTo(18f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 13.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 10.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 4f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 9f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 4f)
                moveTo(6f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 9.5f)
                moveTo(18f, 15f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 20f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18f, 15f)
                moveTo(8.2f, 10.8f)
                lineTo(15.8f, 7.2f)
                moveTo(8.2f, 13.2f)
                lineTo(15.8f, 16.8f)
            }
        }
    }

    val Duplicate: ImageVector by lazy {
        icon("Duplicate") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 8f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                horizontalLineTo(9f)
                close()
                moveTo(6f, 16f)
                horizontalLineTo(5f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(6f)
                moveTo(14f, 11.5f)
                verticalLineTo(16.5f)
                moveTo(11.5f, 14f)
                horizontalLineTo(16.5f)
            }
        }
    }

    val OpenInNew: ImageVector by lazy {
        icon("OpenInNew") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 6f)
                horizontalLineTo(5f)
                verticalLineTo(19f)
                horizontalLineTo(18f)
                verticalLineTo(13f)
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                moveTo(20f, 4f)
                lineTo(11f, 13f)
            }
        }
    }

    val VideoCamera: ImageVector by lazy {
        icon("VideoCamera") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 6.5f)
                horizontalLineTo(15f)
                verticalLineTo(17.5f)
                horizontalLineTo(2f)
                close()
                moveTo(15f, 10f)
                lineTo(22f, 6.5f)
                verticalLineTo(17.5f)
                lineTo(15f, 14f)
            }
        }
    }

    val Send: ImageVector by lazy {
        icon("Send") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 2f)
                lineTo(11f, 13f)
                moveTo(22f, 2f)
                lineTo(15f, 22f)
                lineTo(11f, 13f)
                lineTo(2f, 9f)
                close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        icon("Mic") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9f, 6f)
                verticalLineTo(11f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15f, 11f)
                verticalLineTo(6f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12f, 3f)
                moveTo(5f, 11f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19f, 11f)
                moveTo(12f, 18f)
                verticalLineTo(21f)
                moveTo(8f, 21f)
                horizontalLineTo(16f)
            }
        }
    }

    val MicOff: ImageVector by lazy {
        icon("MicOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 9f)
                verticalLineTo(11f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14.5f, 12.6f)
                moveTo(15f, 9.5f)
                verticalLineTo(6f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.6f, 4.2f)
                moveTo(5f, 11f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.5f, 16.3f)
                moveTo(12f, 18f)
                verticalLineTo(21f)
                moveTo(8f, 21f)
                horizontalLineTo(16f)
                moveTo(3f, 3f)
                lineTo(21f, 21f)
            }
        }
    }

    val PlayArrow: ImageVector by lazy {
        icon("PlayArrow") {
            path(fill = stroke) {
                moveTo(7.5f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7.5f, 18.5f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = stroke) {
                moveTo(6.5f, 5f)
                horizontalLineTo(10f)
                verticalLineTo(19f)
                horizontalLineTo(6.5f)
                close()
                moveTo(14f, 5f)
                horizontalLineTo(17.5f)
                verticalLineTo(19f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val Stop: ImageVector by lazy {
        icon("Stop") {
            path(fill = stroke) {
                moveTo(6f, 6f)
                horizontalLineTo(18f)
                verticalLineTo(18f)
                horizontalLineTo(6f)
                close()
            }
        }
    }

    val Replay: ImageVector by lazy {
        icon("Replay") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6.4f, 17.7f)
                moveTo(4f, 7f)
                verticalLineTo(12f)
                horizontalLineTo(9f)
            }
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f)
                horizontalLineTo(12f)
                moveTo(16f, 7f)
                horizontalLineTo(20f)
                moveTo(14f, 4.5f)
                verticalLineTo(9.5f)
                moveTo(4f, 17f)
                horizontalLineTo(8f)
                moveTo(12f, 17f)
                horizontalLineTo(20f)
                moveTo(10f, 14.5f)
                verticalLineTo(19.5f)
            }
        }
    }

    val Visibility: ImageVector by lazy {
        icon("Visibility") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 12f)
                curveTo(4.6f, 7.5f, 8f, 5.5f, 12f, 5.5f)
                curveTo(16f, 5.5f, 19.4f, 7.5f, 22f, 12f)
                curveTo(19.4f, 16.5f, 16f, 18.5f, 12f, 18.5f)
                curveTo(8f, 18.5f, 4.6f, 16.5f, 2f, 12f)
                close()
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 15f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 9f)
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        icon("VisibilityOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.6f, 5.6f)
                curveTo(11.1f, 5.5f, 11.5f, 5.5f, 12f, 5.5f)
                curveTo(16f, 5.5f, 19.4f, 7.5f, 22f, 12f)
                curveTo(21f, 13.8f, 19.8f, 15.2f, 18.5f, 16.3f)
                moveTo(6.2f, 7.6f)
                curveTo(4.5f, 8.7f, 3.1f, 10.2f, 2f, 12f)
                curveTo(4.6f, 16.5f, 8f, 18.5f, 12f, 18.5f)
                curveTo(13.4f, 18.5f, 14.7f, 18.2f, 15.9f, 17.7f)
            }
        }
    }

    val FlashOn: ImageVector by lazy {
        icon("FlashOn") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13f, 2f)
                lineTo(5f, 13.5f)
                horizontalLineTo(12f)
                lineTo(11f, 22f)
                lineTo(19f, 10.5f)
                horizontalLineTo(12f)
                close()
            }
        }
    }

    val FlashOff: ImageVector by lazy {
        icon("FlashOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(13f, 2f)
                lineTo(10.5f, 5.6f)
                moveTo(15.2f, 10.5f)
                horizontalLineTo(19f)
                lineTo(15.8f, 15.1f)
                moveTo(7.4f, 10f)
                lineTo(5f, 13.5f)
                horizontalLineTo(12f)
                lineTo(11f, 22f)
                lineTo(13.6f, 18.2f)
            }
        }
    }

    val Cameraswitch: ImageVector by lazy {
        icon("Cameraswitch") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 7f)
                horizontalLineTo(17f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 9.5f)
                verticalLineTo(14.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 17f)
                horizontalLineTo(7f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 14.5f)
                verticalLineTo(9.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 7f)
                moveTo(10f, 12f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 14f, 12f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 10f, 12f)
                moveTo(8f, 4f)
                lineTo(12f, 2f)
                lineTo(11.5f, 5.5f)
                moveTo(16f, 20f)
                lineTo(12f, 22f)
                lineTo(12.5f, 18.5f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9.5f)
                horizontalLineTo(8f)
                lineTo(13f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(8f, 14.5f)
                horizontalLineTo(4f)
                close()
                moveTo(16.5f, 8.8f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16.5f, 15.2f)
                moveTo(19f, 6.2f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 17.8f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9.5f)
                horizontalLineTo(8f)
                lineTo(13f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(8f, 14.5f)
                horizontalLineTo(4f)
                close()
                moveTo(16.5f, 9.5f)
                lineTo(21f, 14.5f)
                moveTo(21f, 9.5f)
                lineTo(16.5f, 14.5f)
            }
        }
    }

    val DarkMode: ImageVector by lazy {
        icon("DarkMode") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20.5f, 14.5f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.5f, 14.5f)
                close()
            }
        }
    }

    val Brightness: ImageVector by lazy {
        icon("Brightness") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 16f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 8f)
                moveTo(12f, 2.5f)
                verticalLineTo(4.5f)
                moveTo(12f, 19.5f)
                verticalLineTo(21.5f)
                moveTo(2.5f, 12f)
                horizontalLineTo(4.5f)
                moveTo(19.5f, 12f)
                horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f)
                lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    val Remove: ImageVector by lazy {
        icon("Remove") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        icon("Pin") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15.5f, 3.5f)
                lineTo(20.5f, 8.5f)
                lineTo(18.5f, 10.5f)
                lineTo(15.5f, 11.5f)
                lineTo(13f, 14f)
                lineTo(14f, 17f)
                lineTo(12.5f, 18.5f)
                lineTo(5.5f, 11.5f)
                lineTo(7f, 10f)
                lineTo(10f, 11f)
                lineTo(12.5f, 8.5f)
                lineTo(13.5f, 5.5f)
                close()
                moveTo(9f, 15f)
                lineTo(4f, 20f)
            }
        }
    }

    val PinFilled: ImageVector by lazy {
        icon("PinFilled") {
            path(fill = stroke) {
                moveTo(15.5f, 3.5f)
                lineTo(20.5f, 8.5f)
                lineTo(18.5f, 10.5f)
                lineTo(15.5f, 11.5f)
                lineTo(13f, 14f)
                lineTo(14f, 17f)
                lineTo(12.5f, 18.5f)
                lineTo(5.5f, 11.5f)
                lineTo(7f, 10f)
                lineTo(10f, 11f)
                lineTo(12.5f, 8.5f)
                lineTo(13.5f, 5.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(9f, 15f)
                lineTo(4f, 20f)
            }
        }
    }
}
