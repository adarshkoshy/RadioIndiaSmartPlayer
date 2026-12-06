package `in`.radioindia.smartplayer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Explicit 24dp Material Rounded vector icons used across the app so
 * release and debug APKs avoid bundling the full material-icons-extended set.
 */
object StudioIcons {
    private inline fun roundedIcon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "Studio.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

    private inline fun ImageVector.Builder.iconPath(
        block: PathBuilder.() -> Unit
    ) {
        path(fill = SolidColor(Color.Black), pathBuilder = block)
    }

    private var _add: ImageVector? = null
    val Add: ImageVector
        get() {
            _add?.let { return it }
            return roundedIcon("Add") {
                iconPath {
                    moveTo(18.0f, 13.0f)
                    horizontalLineToRelative(-5.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-5.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1f, -1.0f)
                    horizontalLineToRelative(5.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(5.0f)
                    horizontalLineToRelative(5.0f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1.0f, 1f)
                    close()
                }
            }.also { _add = it }
        }


    private var _arrowBack: ImageVector? = null
    val ArrowBack: ImageVector
        get() {
            _arrowBack?.let { return it }
            return roundedIcon("ArrowBack", autoMirror = true) {
                iconPath {
                    moveTo(19.0f, 11.0f)
                    horizontalLineTo(7.83f)
                    lineToRelative(4.88f, -4.88f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.42f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-6.59f, 6.59f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(6.59f, 6.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(7.83f, 13.0f)
                    horizontalLineTo(19.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                }
            }.also { _arrowBack = it }
        }

    private var _bedtime: ImageVector? = null
    val Bedtime: ImageVector
        get() {
            _bedtime?.let { return it }
            return roundedIcon("Bedtime") {
                iconPath {
                    moveTo(11.65f, 3.46f)
                    curveToRelative(0.27f, -0.71f, -0.36f, -1.45f, -1.12f, -1.34f)
                    curveToRelative(-5.52f, 0.8f, -9.47f, 6.07f, -8.34f, 11.88f)
                    curveToRelative(0.78f, 4.02f, 4.09f, 7.21f, 8.14f, 7.87f)
                    curveToRelative(3.74f, 0.61f, 7.16f, -0.87f, 9.32f, -3.44f)
                    curveToRelative(0.48f, -0.57f, 0.19f, -1.48f, -0.55f, -1.62f)
                    curveTo(13.08f, 15.66f, 9.42f, 9.27f, 11.65f, 3.46f)
                    close()
                }
            }.also { _bedtime = it }
        }

    private var _bookmarks: ImageVector? = null
    val Bookmarks: ImageVector
        get() {
            _bookmarks?.let { return it }
            return roundedIcon("Bookmarks") {
                iconPath {
                    moveTo(19.0f, 18.0f)
                    lineToRelative(2f, 1f)
                    verticalLineTo(3.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineTo(8.99f)
                    curveTo(7.89f, 1f, 7.0f, 1.9f, 7.0f, 3.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                    verticalLineToRelative(13.0f)
                    close()
                    moveTo(15.0f, 5.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    verticalLineToRelative(16.0f)
                    lineToRelative(7.0f, -3.0f)
                    lineToRelative(7.0f, 3.0f)
                    verticalLineTo(7.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                }
            }.also { _bookmarks = it }
        }


    private var _chevronRight: ImageVector? = null
    val ChevronRight: ImageVector
        get() {
            _chevronRight?.let { return it }
            return roundedIcon("ChevronRight", autoMirror = true) {
                iconPath {
                    moveTo(9.29f, 6.71f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(13.17f, 12.0f)
                    lineToRelative(-3.88f, 3.88f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(10.7f, 6.7f)
                    curveToRelative(-0.38f, -0.38f, -1.02f, -0.38f, -1.41f, 0.01f)
                    close()
                }
            }.also { _chevronRight = it }
        }

    private var _close: ImageVector? = null
    val Close: ImageVector
        get() {
            _close?.let { return it }
            return roundedIcon("Close") {
                iconPath {
                    moveTo(18.3f, 5.71f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(12.0f, 10.59f)
                    lineTo(7.11f, 5.7f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(10.59f, 12.0f)
                    lineTo(5.7f, 16.89f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(12.0f, 13.41f)
                    lineToRelative(4.89f, 4.89f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(13.41f, 12.0f)
                    lineToRelative(4.89f, -4.89f)
                    curveToRelative(0.38f, -0.38f, 0.38f, -1.02f, 0f, -1.4f)
                    close()
                }
            }.also { _close = it }
        }

    private var _delete: ImageVector? = null
    val Delete: ImageVector
        get() {
            _delete?.let { return it }
            return roundedIcon("Delete") {
                iconPath {
                    moveTo(6.0f, 19.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    verticalLineTo(9.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineTo(8.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    verticalLineToRelative(10.0f)
                    close()
                    moveTo(18.0f, 4.0f)
                    horizontalLineToRelative(-2.5f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    horizontalLineTo(9.91f)
                    curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(8.5f, 4.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                }
            }.also { _delete = it }
        }

    private var _deleteOutline: ImageVector? = null
    val DeleteOutline: ImageVector
        get() {
            _deleteOutline?.let { return it }
            return roundedIcon("DeleteOutline") {
                iconPath {
                    moveTo(6.0f, 19.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    lineTo(18.0f, 9.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    lineTo(8.0f, 7.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    verticalLineToRelative(10.0f)
                    close()
                    moveTo(9.0f, 9.0f)
                    horizontalLineToRelative(6.0f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    lineTo(9.0f, 19.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-8.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    close()
                    moveTo(15.5f, 4.0f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(9.91f, 3.0f)
                    curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(8.5f, 4.0f)
                    lineTo(6.0f, 4.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-2.5f)
                    close()
                }
            }.also { _deleteOutline = it }
        }

    private var _download: ImageVector? = null
    val Download: ImageVector
        get() {
            _download?.let { return it }
            return roundedIcon("Download") {
                iconPath {
                    moveTo(16.59f, 9.0f)
                    horizontalLineTo(15.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(5.0f)
                    horizontalLineTo(7.41f)
                    curveToRelative(-0.89f, 0f, -1.34f, 1.08f, -0.71f, 1.71f)
                    lineToRelative(4.59f, 4.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.63f, -0.63f, 0.19f, -1.71f, -0.7f, -1.71f)
                    close()
                    moveTo(5.0f, 19.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    close()
                }
            }.also { _download = it }
        }

    private var _edit: ImageVector? = null
    val Edit: ImageVector
        get() {
            _edit?.let { return it }
            return roundedIcon("Edit") {
                iconPath {
                    moveTo(3.0f, 17.46f)
                    verticalLineToRelative(3.04f)
                    curveToRelative(0f, 0.28f, 0.22f, 0.5f, 0.5f, 0.5f)
                    horizontalLineToRelative(3.04f)
                    curveToRelative(0.13f, 0f, 0.26f, -0.05f, 0.35f, -0.15f)
                    lineTo(17.81f, 9.94f)
                    lineToRelative(-3.75f, -3.75f)
                    lineTo(3.15f, 17.1f)
                    curveToRelative(-0.1f, 0.1f, -0.15f, 0.22f, -0.15f, 0.36f)
                    close()
                    moveTo(20.71f, 7.04f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineToRelative(-2.34f, -2.34f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineToRelative(-1.83f, 1.83f)
                    lineToRelative(3.75f, 3.75f)
                    lineToRelative(1.83f, -1.83f)
                    close()
                }
            }.also { _edit = it }
        }

    private var _explore: ImageVector? = null
    val Explore: ImageVector
        get() {
            _explore?.let { return it }
            return roundedIcon("Explore") {
                iconPath {
                    moveTo(12.0f, 10.9f)
                    curveToRelative(-0.61f, 0f, -1.1f, 0.49f, -1.1f, 1.1f)
                    reflectiveCurveToRelative(0.49f, 1.1f, 1.1f, 1.1f)
                    curveToRelative(0.61f, 0f, 1.1f, -0.49f, 1.1f, -1.1f)
                    reflectiveCurveToRelative(-0.49f, -1.1f, -1.1f, -1.1f)
                    close()
                    moveTo(12.0f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2f, 12.0f, 2f)
                    close()
                    moveTo(14.19f, 14.19f)
                    lineTo(6.0f, 18.0f)
                    lineToRelative(3.81f, -8.19f)
                    lineTo(18.0f, 6.0f)
                    lineToRelative(-3.81f, 8.19f)
                    close()
                }
            }.also { _explore = it }
        }



    private var _filterAltOff: ImageVector? = null
    val FilterAltOff: ImageVector
        get() {
            _filterAltOff?.let { return it }
            return roundedIcon("FilterAltOff") {
                iconPath {
                    moveTo(19.79f, 5.61f)
                    curveTo(20.3f, 4.95f, 19.83f, 4.0f, 19.0f, 4.0f)
                    horizontalLineTo(6.83f)
                    lineToRelative(7.97f, 7.97f)
                    lineTo(19.79f, 5.61f)
                    close()
                }
                iconPath {
                    moveTo(20.49f, 20.49f)
                    lineTo(3.51f, 3.51f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(10.0f, 13.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                    verticalLineToRelative(-1.17f)
                    lineToRelative(5.07f, 5.07f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    reflectiveCurveTo(20.88f, 20.88f, 20.49f, 20.49f)
                    close()
                }
            }.also { _filterAltOff = it }
        }



    private var _graphicEq: ImageVector? = null
    val GraphicEq: ImageVector
        get() {
            _graphicEq?.let { return it }
            return roundedIcon("GraphicEq") {
                iconPath {
                    moveTo(8.0f, 18.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    lineTo(9.0f, 7.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(12.0f, 22.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    lineTo(13.0f, 3.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(18.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(4.0f, 14.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    verticalLineToRelative(-2.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(16.0f, 18.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    lineTo(17.0f, 7.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(19.0f, 11.0f)
                    verticalLineToRelative(2f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                    verticalLineToRelative(-2.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    close()
                }
            }.also { _graphicEq = it }
        }

    private var _history: ImageVector? = null
    val History: ImageVector
        get() {
            _history?.let { return it }
            return roundedIcon("History") {
                iconPath {
                    moveTo(13.26f, 3.0f)
                    curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
                    lineTo(2.21f, 12.0f)
                    curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.8f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineToRelative(2.79f, -2.8f)
                    curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                    lineTo(6.0f, 12.0f)
                    curveToRelative(0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
                    curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                    curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
                    curveToRelative(-1.61f, 0f, -3.1f, -0.55f, -4.28f, -1.48f)
                    curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                    curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
                    curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
                    curveToRelative(5.05f, 0f, 9.14f, -4.17f, 9.0f, -9.26f)
                    curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                    close()
                    moveTo(12.75f, 8.0f)
                    curveToRelative(-0.41f, 0f, -0.75f, 0.34f, -0.75f, 0.75f)
                    verticalLineToRelative(3.68f)
                    curveToRelative(0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(3.12f, 1.85f)
                    curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                    curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                    lineToRelative(-2.88f, -1.71f)
                    verticalLineToRelative(-3.4f)
                    curveToRelative(0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
                    close()
                }
            }.also { _history = it }
        }

    private var _info: ImageVector? = null
    val Info: ImageVector
        get() {
            _info?.let { return it }
            return roundedIcon("Info") {
                iconPath {
                    moveTo(12.0f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2f, 12.0f, 2f)
                    close()
                    moveTo(12.0f, 17.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    close()
                    moveTo(13.0f, 9.0f)
                    horizontalLineToRelative(-2.0f)
                    lineTo(11.0f, 7.0f)
                    horizontalLineToRelative(2f)
                    verticalLineToRelative(2f)
                    close()
                }
            }.also { _info = it }
        }

    private var _keyboardArrowDown: ImageVector? = null
    val KeyboardArrowDown: ImageVector
        get() {
            _keyboardArrowDown?.let { return it }
            return roundedIcon("KeyboardArrowDown") {
                iconPath {
                    moveTo(8.12f, 9.29f)
                    lineTo(12.0f, 13.17f)
                    lineToRelative(3.88f, -3.88f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(-4.59f, 4.59f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    lineTo(6.7f, 10.7f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    curveToRelative(0.39f, -0.38f, 1.03f, -0.39f, 1.42f, 0f)
                    close()
                }
            }.also { _keyboardArrowDown = it }
        }

    private var _language: ImageVector? = null
    val Language: ImageVector
        get() {
            _language?.let { return it }
            return roundedIcon("Language") {
                iconPath {
                    moveTo(11.99f, 2f)
                    curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                    reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                    curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                    reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                    close()
                    moveTo(18.92f, 8.0f)
                    horizontalLineToRelative(-2.95f)
                    curveToRelative(-0.32f, -1.25f, -0.78f, -2.45f, -1.38f, -3.56f)
                    curveToRelative(1.84f, 0.63f, 3.37f, 1.91f, 4.33f, 3.56f)
                    close()
                    moveTo(12.0f, 4.04f)
                    curveToRelative(0.83f, 1.2f, 1.48f, 2.53f, 1.91f, 3.96f)
                    horizontalLineToRelative(-3.82f)
                    curveToRelative(0.43f, -1.43f, 1.08f, -2.76f, 1.91f, -3.96f)
                    close()
                    moveTo(4.26f, 14.0f)
                    curveTo(4.1f, 13.36f, 4.0f, 12.69f, 4.0f, 12.0f)
                    reflectiveCurveToRelative(0.1f, -1.36f, 0.26f, -2.0f)
                    horizontalLineToRelative(3.38f)
                    curveToRelative(-0.08f, 0.66f, -0.14f, 1.32f, -0.14f, 2f)
                    reflectiveCurveToRelative(0.06f, 1.34f, 0.14f, 2f)
                    lineTo(4.26f, 14.0f)
                    close()
                    moveTo(5.08f, 16.0f)
                    horizontalLineToRelative(2.95f)
                    curveToRelative(0.32f, 1.25f, 0.78f, 2.45f, 1.38f, 3.56f)
                    curveToRelative(-1.84f, -0.63f, -3.37f, -1.9f, -4.33f, -3.56f)
                    close()
                    moveTo(8.03f, 8.0f)
                    lineTo(5.08f, 8.0f)
                    curveToRelative(0.96f, -1.66f, 2.49f, -2.93f, 4.33f, -3.56f)
                    curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8.0f)
                    close()
                    moveTo(12.0f, 19.96f)
                    curveToRelative(-0.83f, -1.2f, -1.48f, -2.53f, -1.91f, -3.96f)
                    horizontalLineToRelative(3.82f)
                    curveToRelative(-0.43f, 1.43f, -1.08f, 2.76f, -1.91f, 3.96f)
                    close()
                    moveTo(14.34f, 14.0f)
                    lineTo(9.66f, 14.0f)
                    curveToRelative(-0.09f, -0.66f, -0.16f, -1.32f, -0.16f, -2.0f)
                    reflectiveCurveToRelative(0.07f, -1.35f, 0.16f, -2.0f)
                    horizontalLineToRelative(4.68f)
                    curveToRelative(0.09f, 0.65f, 0.16f, 1.32f, 0.16f, 2f)
                    reflectiveCurveToRelative(-0.07f, 1.34f, -0.16f, 2f)
                    close()
                    moveTo(14.59f, 19.56f)
                    curveToRelative(0.6f, -1.11f, 1.06f, -2.31f, 1.38f, -3.56f)
                    horizontalLineToRelative(2.95f)
                    curveToRelative(-0.96f, 1.65f, -2.49f, 2.93f, -4.33f, 3.56f)
                    close()
                    moveTo(16.36f, 14.0f)
                    curveToRelative(0.08f, -0.66f, 0.14f, -1.32f, 0.14f, -2.0f)
                    reflectiveCurveToRelative(-0.06f, -1.34f, -0.14f, -2.0f)
                    horizontalLineToRelative(3.38f)
                    curveToRelative(0.16f, 0.64f, 0.26f, 1.31f, 0.26f, 2f)
                    reflectiveCurveToRelative(-0.1f, 1.36f, -0.26f, 2f)
                    horizontalLineToRelative(-3.38f)
                    close()
                }
            }.also { _language = it }
        }

    private var _launch: ImageVector? = null
    val Launch: ImageVector
        get() {
            _launch?.let { return it }
            return roundedIcon("Launch", autoMirror = true) {
                iconPath {
                    moveTo(18.0f, 19.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    horizontalLineToRelative(5.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-1.11f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    verticalLineToRelative(14.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    verticalLineToRelative(-6.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    close()
                    moveTo(14.0f, 4.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(2.59f)
                    lineToRelative(-9.13f, 9.13f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineTo(19.0f, 6.41f)
                    verticalLineTo(9.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                    verticalLineTo(3.0f)
                    horizontalLineToRelative(-6.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    close()
                }
            }.also { _launch = it }
        }

    private var _locationOn: ImageVector? = null
    val LocationOn: ImageVector
        get() {
            _locationOn?.let { return it }
            return roundedIcon("LocationOn") {
                iconPath {
                    moveTo(12.0f, 2f)
                    curveToRelative(-4.2f, 0f, -8.0f, 3.22f, -8.0f, 8.2f)
                    curveToRelative(0f, 3.18f, 2.45f, 6.92f, 7.34f, 11.23f)
                    curveToRelative(0.38f, 0.33f, 0.95f, 0.33f, 1.33f, 0f)
                    curveTo(17.55f, 17.12f, 20.0f, 13.38f, 20.0f, 10.2f)
                    curveTo(20.0f, 5.22f, 16.2f, 2f, 12.0f, 2f)
                    close()
                    moveTo(12.0f, 12.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, -0.9f, -2.0f, -2.0f)
                    curveToRelative(0f, -1.1f, 0.9f, -2.0f, 2f, -2.0f)
                    curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                    curveTo(14.0f, 11.1f, 13.1f, 12.0f, 12.0f, 12.0f)
                    close()
                }
            }.also { _locationOn = it }
        }

    private var _moreVert: ImageVector? = null
    val MoreVert: ImageVector
        get() {
            _moreVert?.let { return it }
            return roundedIcon("MoreVert") {
                iconPath {
                    moveTo(12.0f, 8.0f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    close()
                    moveTo(12.0f, 10.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                    reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(12.0f, 16.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                    reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                    reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                }
            }.also { _moreVert = it }
        }

    private var _pause: ImageVector? = null
    val Pause: ImageVector
        get() {
            _pause?.let { return it }
            return roundedIcon("Pause") {
                iconPath {
                    moveTo(8.0f, 19.0f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    lineTo(10.0f, 7.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    close()
                    moveTo(14.0f, 7.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                    lineTo(18.0f, 7.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                    close()
                }
            }.also { _pause = it }
        }

    private var _playArrow: ImageVector? = null
    val PlayArrow: ImageVector
        get() {
            _playArrow?.let { return it }
            return roundedIcon("PlayArrow") {
                iconPath {
                    moveTo(8.0f, 6.82f)
                    verticalLineToRelative(10.36f)
                    curveToRelative(0f, 0.79f, 0.87f, 1.27f, 1.54f, 0.84f)
                    lineToRelative(8.14f, -5.18f)
                    curveToRelative(0.62f, -0.39f, 0.62f, -1.29f, 0f, -1.69f)
                    lineTo(9.54f, 5.98f)
                    curveTo(8.87f, 5.55f, 8.0f, 6.03f, 8.0f, 6.82f)
                    close()
                }
            }.also { _playArrow = it }
        }

    private var _podcasts: ImageVector? = null
    val Podcasts: ImageVector
        get() {
            _podcasts?.let { return it }
            return roundedIcon("Podcasts") {
                iconPath {
                    moveTo(14.0f, 12.0f)
                    curveToRelative(0f, 0.74f, -0.4f, 1.38f, -1.0f, 1.72f)
                    verticalLineTo(21.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    horizontalLineToRelative(0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-7.28f)
                    curveToRelative(-0.6f, -0.35f, -1.0f, -0.98f, -1.0f, -1.72f)
                    curveToRelative(0f, -1.1f, 0.9f, -2.0f, 2f, -2.0f)
                    reflectiveCurveTo(14.0f, 10.9f, 14.0f, 12.0f)
                    close()
                    moveTo(10.75f, 6.13f)
                    curveToRelative(-2.27f, 0.46f, -4.12f, 2.28f, -4.61f, 4.55f)
                    curveToRelative(-0.4f, 1.86f, 0.07f, 3.62f, 1.08f, 4.94f)
                    curveToRelative(0.35f, 0.45f, 1.03f, 0.47f, 1.43f, 0.07f)
                    lineToRelative(0.07f, -0.07f)
                    curveToRelative(0.34f, -0.34f, 0.34f, -0.87f, 0.06f, -1.25f)
                    curveToRelative(-0.68f, -0.9f, -0.98f, -2.1f, -0.66f, -3.37f)
                    curveToRelative(0.35f, -1.42f, 1.52f, -2.57f, 2.95f, -2.88f)
                    curveTo(13.69f, 7.52f, 16.0f, 9.49f, 16.0f, 12.0f)
                    curveToRelative(0f, 0.87f, -0.28f, 1.67f, -0.76f, 2.32f)
                    curveToRelative(-0.3f, 0.41f, -0.29f, 0.97f, 0.07f, 1.33f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.44f, 0.44f, 1.17f, 0.37f, 1.54f, -0.14f)
                    curveTo(17.57f, 14.53f, 18.0f, 13.31f, 18.0f, 12.0f)
                    curveTo(18.0f, 8.28f, 14.61f, 5.35f, 10.75f, 6.13f)
                    close()
                    moveTo(10.83f, 2.07f)
                    curveTo(6.3f, 2.58f, 2.61f, 6.25f, 2.07f, 10.78f)
                    curveToRelative(-0.35f, 2.95f, 0.59f, 5.67f, 2.32f, 7.7f)
                    curveToRelative(0.37f, 0.43f, 1.03f, 0.46f, 1.43f, 0.06f)
                    lineToRelative(0.05f, -0.05f)
                    curveToRelative(0.35f, -0.35f, 0.38f, -0.92f, 0.05f, -1.3f)
                    curveToRelative(-1.56f, -1.83f, -2.33f, -4.37f, -1.7f, -7.06f)
                    curveToRelative(0.7f, -3.01f, 3.18f, -5.39f, 6.22f, -5.97f)
                    curveTo(15.53f, 3.18f, 20.0f, 7.08f, 20.0f, 12.0f)
                    curveToRelative(0f, 1.96f, -0.72f, 3.76f, -1.9f, 5.16f)
                    curveToRelative(-0.34f, 0.4f, -0.31f, 0.98f, 0.05f, 1.35f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.42f, 0.42f, 1.11f, 0.39f, 1.49f, -0.07f)
                    curveTo(21.11f, 16.7f, 22.0f, 14.46f, 22.0f, 12.0f)
                    curveTo(22.0f, 6.09f, 16.87f, 1.38f, 10.83f, 2.07f)
                    close()
                }
            }.also { _podcasts = it }
        }

    private var _public: ImageVector? = null
    val Public: ImageVector
        get() {
            _public?.let { return it }
            return roundedIcon("Public") {
                iconPath {
                    moveTo(12.0f, 2f)
                    curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2f, 12.0f, 2f)
                    close()
                    moveTo(11.0f, 19.93f)
                    curveToRelative(-3.95f, -0.49f, -7.0f, -3.85f, -7.0f, -7.93f)
                    curveToRelative(0f, -0.62f, 0.08f, -1.21f, 0.21f, -1.79f)
                    lineTo(9.0f, 15.0f)
                    verticalLineToRelative(1f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    verticalLineToRelative(1.93f)
                    close()
                    moveTo(17.9f, 17.39f)
                    curveToRelative(-0.26f, -0.81f, -1.0f, -1.39f, -1.9f, -1.39f)
                    horizontalLineToRelative(-1.0f)
                    verticalLineToRelative(-3.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(8.0f, 12.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(2f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    lineTo(11.0f, 7.0f)
                    horizontalLineToRelative(2f)
                    curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                    verticalLineToRelative(-0.41f)
                    curveToRelative(2.93f, 1.19f, 5.0f, 4.06f, 5.0f, 7.41f)
                    curveToRelative(0f, 2.08f, -0.8f, 3.97f, -2.1f, 5.39f)
                    close()
                }
            }.also { _public = it }
        }

    private var _publicOff: ImageVector? = null
    val PublicOff: ImageVector
        get() {
            _publicOff?.let { return it }
            return roundedIcon("PublicOff") {
                iconPath {
                    moveTo(11.0f, 8.17f)
                    lineTo(6.49f, 3.66f)
                    curveTo(8.07f, 2.61f, 9.96f, 2f, 12.0f, 2f)
                    curveToRelative(5.52f, 0f, 10.0f, 4.48f, 10.0f, 10.0f)
                    curveToRelative(0f, 2.04f, -0.61f, 3.93f, -1.66f, 5.51f)
                    lineToRelative(-1.46f, -1.46f)
                    curveTo(19.59f, 14.87f, 20.0f, 13.48f, 20.0f, 12.0f)
                    curveToRelative(0f, -3.35f, -2.07f, -6.22f, -5.0f, -7.41f)
                    verticalLineTo(5.0f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2.0f, 2f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineTo(8.17f)
                    close()
                    moveTo(20.49f, 21.9f)
                    lineTo(20.49f, 21.9f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                    lineToRelative(-1.56f, -1.56f)
                    curveToRelative(-2.07f, 1.37f, -4.68f, 2f, -7.45f, 1.48f)
                    curveToRelative(-3.95f, -0.75f, -7.13f, -3.92f, -7.88f, -7.88f)
                    curveToRelative(-0.52f, -2.77f, 0.1f, -5.38f, 1.48f, -7.45f)
                    lineTo(2.1f, 4.93f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                    lineToRelative(16.97f, 16.97f)
                    curveTo(20.88f, 20.88f, 20.88f, 21.51f, 20.49f, 21.9f)
                    close()
                    moveTo(11.0f, 18.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, -0.9f, -2.0f, -2.0f)
                    verticalLineToRelative(-1.0f)
                    lineToRelative(-4.79f, -4.79f)
                    curveTo(4.08f, 10.79f, 4.0f, 11.38f, 4.0f, 12.0f)
                    curveToRelative(0f, 4.08f, 3.05f, 7.44f, 7.0f, 7.93f)
                    verticalLineTo(18.0f)
                    close()
                }
            }.also { _publicOff = it }
        }

    private var _radio: ImageVector? = null
    val Radio: ImageVector
        get() {
            _radio?.let { return it }
            return roundedIcon("Radio") {
                iconPath {
                    moveTo(3.24f, 6.15f)
                    curveTo(2.51f, 6.43f, 2f, 7.17f, 2f, 8.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.11f, 0f, 2f, -0.9f, 2f, -2.0f)
                    lineTo(22.0f, 8.0f)
                    curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    lineTo(8.3f, 6.0f)
                    lineToRelative(7.43f, -3.0f)
                    curveToRelative(0.46f, -0.19f, 0.68f, -0.71f, 0.49f, -1.17f)
                    curveToRelative(-0.19f, -0.46f, -0.71f, -0.68f, -1.17f, -0.49f)
                    lineTo(3.24f, 6.15f)
                    close()
                    moveTo(7.0f, 20.0f)
                    curveToRelative(-1.66f, 0f, -3.0f, -1.34f, -3.0f, -3.0f)
                    reflectiveCurveToRelative(1.34f, -3.0f, 3.0f, -3.0f)
                    reflectiveCurveToRelative(3.0f, 1.34f, 3.0f, 3.0f)
                    reflectiveCurveToRelative(-1.34f, 3.0f, -3.0f, 3.0f)
                    close()
                    moveTo(20.0f, 12.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(-1.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(1f)
                    lineTo(4.0f, 12.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(3.0f)
                    close()
                }
            }.also { _radio = it }
        }

    private var _refresh: ImageVector? = null
    val Refresh: ImageVector
        get() {
            _refresh?.let { return it }
            return roundedIcon("Refresh") {
                iconPath {
                    moveTo(17.65f, 6.35f)
                    curveToRelative(-1.63f, -1.63f, -3.94f, -2.57f, -6.48f, -2.31f)
                    curveToRelative(-3.67f, 0.37f, -6.69f, 3.35f, -7.1f, 7.02f)
                    curveTo(3.52f, 15.91f, 7.27f, 20.0f, 12.0f, 20.0f)
                    curveToRelative(3.19f, 0f, 5.93f, -1.87f, 7.21f, -4.56f)
                    curveToRelative(0.32f, -0.67f, -0.16f, -1.44f, -0.9f, -1.44f)
                    curveToRelative(-0.37f, 0f, -0.72f, 0.2f, -0.88f, 0.53f)
                    curveToRelative(-1.13f, 2.43f, -3.84f, 3.97f, -6.8f, 3.31f)
                    curveToRelative(-2.22f, -0.49f, -4.01f, -2.3f, -4.48f, -4.52f)
                    curveTo(5.31f, 9.44f, 8.26f, 6.0f, 12.0f, 6.0f)
                    curveToRelative(1.66f, 0f, 3.14f, 0.69f, 4.22f, 1.78f)
                    lineToRelative(-1.51f, 1.51f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    horizontalLineTo(19.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    verticalLineTo(6.41f)
                    curveToRelative(0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineToRelative(-0.64f, 0.65f)
                    close()
                }
            }.also { _refresh = it }
        }

    private var _search: ImageVector? = null
    val Search: ImageVector
        get() {
            _search?.let { return it }
            return roundedIcon("Search") {
                iconPath {
                    moveTo(15.5f, 14.0f)
                    horizontalLineToRelative(-0.79f)
                    lineToRelative(-0.28f, -0.27f)
                    curveToRelative(1.2f, -1.4f, 1.82f, -3.31f, 1.48f, -5.34f)
                    curveToRelative(-0.47f, -2.78f, -2.79f, -5.0f, -5.59f, -5.34f)
                    curveToRelative(-4.23f, -0.52f, -7.79f, 3.04f, -7.27f, 7.27f)
                    curveToRelative(0.34f, 2.8f, 2.56f, 5.12f, 5.34f, 5.59f)
                    curveToRelative(2.03f, 0.34f, 3.94f, -0.28f, 5.34f, -1.48f)
                    lineToRelative(0.27f, 0.28f)
                    verticalLineToRelative(0.79f)
                    lineToRelative(4.25f, 4.25f)
                    curveToRelative(0.41f, 0.41f, 1.08f, 0.41f, 1.49f, 0f)
                    curveToRelative(0.41f, -0.41f, 0.41f, -1.08f, 0f, -1.49f)
                    lineTo(15.5f, 14.0f)
                    close()
                    moveTo(9.5f, 14.0f)
                    curveTo(7.01f, 14.0f, 5.0f, 11.99f, 5.0f, 9.5f)
                    reflectiveCurveTo(7.01f, 5.0f, 9.5f, 5.0f)
                    reflectiveCurveTo(14.0f, 7.01f, 14.0f, 9.5f)
                    reflectiveCurveTo(11.99f, 14.0f, 9.5f, 14.0f)
                    close()
                }
            }.also { _search = it }
        }

    private var _searchOff: ImageVector? = null
    val SearchOff: ImageVector
        get() {
            _searchOff?.let { return it }
            return roundedIcon("SearchOff") {
                iconPath {
                    moveTo(15.5f, 14.0f)
                    horizontalLineToRelative(-0.79f)
                    lineToRelative(-0.28f, -0.27f)
                    curveToRelative(1.2f, -1.4f, 1.82f, -3.31f, 1.48f, -5.34f)
                    curveToRelative(-0.47f, -2.78f, -2.79f, -4.99f, -5.58f, -5.34f)
                    curveTo(6.54f, 2.58f, 3.3f, 5.38f, 3.03f, 9.0f)
                    horizontalLineToRelative(2.02f)
                    curveToRelative(0.24f, -2.12f, 1.92f, -3.8f, 4.06f, -3.98f)
                    curveTo(11.65f, 4.8f, 14.0f, 6.95f, 14.0f, 9.5f)
                    curveToRelative(0f, 2.49f, -2.01f, 4.5f, -4.5f, 4.5f)
                    curveToRelative(-0.17f, 0f, -0.33f, -0.03f, -0.5f, -0.05f)
                    lineToRelative(0f, 2.02f)
                    curveToRelative(0f, 0f, 0f, 0f, 0.01f, 0.01f)
                    curveToRelative(1.8f, 0.13f, 3.47f, -0.47f, 4.72f, -1.55f)
                    lineTo(14.0f, 14.71f)
                    verticalLineToRelative(0.79f)
                    lineToRelative(4.25f, 4.25f)
                    curveToRelative(0.41f, 0.41f, 1.08f, 0.41f, 1.49f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.41f, -0.41f, 0.41f, -1.08f, 0f, -1.49f)
                    lineTo(15.5f, 14.0f)
                    close()
                }
                iconPath {
                    moveTo(6.12f, 11.17f)
                    lineTo(4.0f, 13.29f)
                    lineToRelative(-2.12f, -2.12f)
                    curveToRelative(-0.2f, -0.2f, -0.51f, -0.2f, -0.71f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                    lineTo(3.29f, 14.0f)
                    lineToRelative(-2.12f, 2.12f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineTo(4.0f, 14.71f)
                    lineToRelative(2.12f, 2.12f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                    lineToRelative(0f, 0f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                    lineTo(4.71f, 14.0f)
                    lineToRelative(2.12f, -2.12f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                    lineToRelative(0f, 0f)
                    curveTo(6.63f, 10.98f, 6.32f, 10.98f, 6.12f, 11.17f)
                    close()
                }
            }.also { _searchOff = it }
        }

    private var _settingsInputAntenna: ImageVector? = null
    val SettingsInputAntenna: ImageVector
        get() {
            _settingsInputAntenna?.let { return it }
            return roundedIcon("SettingsInputAntenna") {
                iconPath {
                    moveTo(12.0f, 5.0f)
                    curveToRelative(-3.48f, 0f, -6.37f, 2.54f, -6.91f, 5.87f)
                    curveToRelative(-0.1f, 0.59f, 0.39f, 1.13f, 1f, 1.13f)
                    curveToRelative(0.49f, 0f, 0.9f, -0.36f, 0.98f, -0.85f)
                    curveTo(7.48f, 8.79f, 9.53f, 7.0f, 12.0f, 7.0f)
                    reflectiveCurveToRelative(4.52f, 1.79f, 4.93f, 4.15f)
                    curveToRelative(0.08f, 0.49f, 0.49f, 0.85f, 0.98f, 0.85f)
                    curveToRelative(0.61f, 0f, 1.09f, -0.54f, 0.99f, -1.13f)
                    curveTo(18.37f, 7.54f, 15.48f, 5.0f, 12.0f, 5.0f)
                    close()
                    moveTo(13.0f, 14.29f)
                    curveToRelative(1.07f, -0.48f, 1.76f, -1.66f, 1.41f, -2.99f)
                    curveToRelative(-0.22f, -0.81f, -0.87f, -1.47f, -1.68f, -1.7f)
                    curveTo(11.04f, 9.12f, 9.5f, 10.38f, 9.5f, 12.0f)
                    curveToRelative(0f, 1.02f, 0.62f, 1.9f, 1.5f, 2.29f)
                    verticalLineToRelative(3.3f)
                    lineToRelative(-2.71f, 2.7f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    lineToRelative(2.3f, -2.3f)
                    lineToRelative(2.3f, 2.3f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    reflectiveCurveToRelative(0.39f, -1.02f, 0f, -1.41f)
                    lineTo(13.0f, 17.59f)
                    verticalLineTo(14.29f)
                    close()
                    moveTo(12.0f, 1f)
                    curveTo(6.3f, 1f, 1.61f, 5.34f, 1.05f, 10.9f)
                    curveTo(1f, 11.49f, 1.46f, 12.0f, 2.05f, 12.0f)
                    curveToRelative(0.51f, 0f, 0.94f, -0.38f, 0.99f, -0.88f)
                    curveTo(3.48f, 6.56f, 7.33f, 3.0f, 12.0f, 3.0f)
                    reflectiveCurveToRelative(8.52f, 3.56f, 8.96f, 8.12f)
                    curveToRelative(0.05f, 0.5f, 0.48f, 0.88f, 0.99f, 0.88f)
                    curveToRelative(0.59f, 0f, 1.06f, -0.51f, 1f, -1.1f)
                    curveTo(22.39f, 5.34f, 17.7f, 1f, 12.0f, 1f)
                    close()
                }
            }.also { _settingsInputAntenna = it }
        }

    private var _skipNext: ImageVector? = null
    val SkipNext: ImageVector
        get() {
            _skipNext?.let { return it }
            return roundedIcon("SkipNext") {
                iconPath {
                    moveTo(7.58f, 16.89f)
                    lineToRelative(5.77f, -4.07f)
                    curveToRelative(0.56f, -0.4f, 0.56f, -1.24f, 0f, -1.63f)
                    lineTo(7.58f, 7.11f)
                    curveTo(6.91f, 6.65f, 6.0f, 7.12f, 6.0f, 7.93f)
                    verticalLineToRelative(8.14f)
                    curveToRelative(0f, 0.81f, 0.91f, 1.28f, 1.58f, 0.82f)
                    close()
                    moveTo(16.0f, 7.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                    verticalLineTo(7.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    close()
                }
            }.also { _skipNext = it }
        }

    private var _skipPrevious: ImageVector? = null
    val SkipPrevious: ImageVector
        get() {
            _skipPrevious?.let { return it }
            return roundedIcon("SkipPrevious") {
                iconPath {
                    moveTo(7.0f, 6.0f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                    reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                    lineTo(6.0f, 7.0f)
                    curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                    close()
                    moveTo(10.66f, 12.82f)
                    lineToRelative(5.77f, 4.07f)
                    curveToRelative(0.66f, 0.47f, 1.58f, -0.01f, 1.58f, -0.82f)
                    lineTo(18.01f, 7.93f)
                    curveToRelative(0f, -0.81f, -0.91f, -1.28f, -1.58f, -0.82f)
                    lineToRelative(-5.77f, 4.07f)
                    curveToRelative(-0.57f, 0.4f, -0.57f, 1.24f, 0f, 1.64f)
                    close()
                }
            }.also { _skipPrevious = it }
        }


    private var _star: ImageVector? = null
    val Star: ImageVector
        get() {
            _star?.let { return it }
            return roundedIcon("Star") {
                iconPath {
                    moveTo(12.0f, 17.27f)
                    lineToRelative(4.15f, 2.51f)
                    curveToRelative(0.76f, 0.46f, 1.69f, -0.22f, 1.49f, -1.08f)
                    lineToRelative(-1.1f, -4.72f)
                    lineToRelative(3.67f, -3.18f)
                    curveToRelative(0.67f, -0.58f, 0.31f, -1.68f, -0.57f, -1.75f)
                    lineToRelative(-4.83f, -0.41f)
                    lineToRelative(-1.89f, -4.46f)
                    curveToRelative(-0.34f, -0.81f, -1.5f, -0.81f, -1.84f, 0f)
                    lineTo(9.19f, 8.63f)
                    lineTo(4.36f, 9.04f)
                    curveToRelative(-0.88f, 0.07f, -1.24f, 1.17f, -0.57f, 1.75f)
                    lineToRelative(3.67f, 3.18f)
                    lineToRelative(-1.1f, 4.72f)
                    curveToRelative(-0.2f, 0.86f, 0.73f, 1.54f, 1.49f, 1.08f)
                    lineTo(12.0f, 17.27f)
                    close()
                }
            }.also { _star = it }
        }

    private var _starBorder: ImageVector? = null
    val StarBorder: ImageVector
        get() {
            _starBorder?.let { return it }
            return roundedIcon("StarBorder") {
                iconPath {
                    moveTo(19.65f, 9.04f)
                    lineToRelative(-4.84f, -0.42f)
                    lineToRelative(-1.89f, -4.45f)
                    curveToRelative(-0.34f, -0.81f, -1.5f, -0.81f, -1.84f, 0f)
                    lineTo(9.19f, 8.63f)
                    lineToRelative(-4.83f, 0.41f)
                    curveToRelative(-0.88f, 0.07f, -1.24f, 1.17f, -0.57f, 1.75f)
                    lineToRelative(3.67f, 3.18f)
                    lineToRelative(-1.1f, 4.72f)
                    curveToRelative(-0.2f, 0.86f, 0.73f, 1.54f, 1.49f, 1.08f)
                    lineToRelative(4.15f, -2.5f)
                    lineToRelative(4.15f, 2.51f)
                    curveToRelative(0.76f, 0.46f, 1.69f, -0.22f, 1.49f, -1.08f)
                    lineToRelative(-1.1f, -4.73f)
                    lineToRelative(3.67f, -3.18f)
                    curveToRelative(0.67f, -0.58f, 0.32f, -1.68f, -0.56f, -1.75f)
                    close()
                    moveTo(12.0f, 15.4f)
                    lineToRelative(-3.76f, 2.27f)
                    lineToRelative(1f, -4.28f)
                    lineToRelative(-3.32f, -2.88f)
                    lineToRelative(4.38f, -0.38f)
                    lineTo(12.0f, 6.1f)
                    lineToRelative(1.71f, 4.04f)
                    lineToRelative(4.38f, 0.38f)
                    lineToRelative(-3.32f, 2.88f)
                    lineToRelative(1f, 4.28f)
                    lineTo(12.0f, 15.4f)
                    close()
                }
            }.also { _starBorder = it }
        }

    private var _stop: ImageVector? = null
    val Stop: ImageVector
        get() {
            _stop?.let { return it }
            return roundedIcon("Stop") {
                iconPath {
                    moveTo(8.0f, 6.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0f, 1.1f, -0.9f, 2f, -2.0f, 2f)
                    horizontalLineTo(8.0f)
                    curveToRelative(-1.1f, 0f, -2.0f, -0.9f, -2.0f, -2.0f)
                    verticalLineTo(8.0f)
                    curveToRelative(0f, -1.1f, 0.9f, -2.0f, 2f, -2.0f)
                    close()
                }
            }.also { _stop = it }
        }

    private var _tune: ImageVector? = null
    val Tune: ImageVector
        get() {
            _tune?.let { return it }
            return roundedIcon("Tune") {
                iconPath {
                    moveTo(3.0f, 18.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(5.0f)
                    verticalLineToRelative(-2.0f)
                    lineTo(4.0f, 17.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    close()
                    moveTo(3.0f, 6.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(9.0f)
                    lineTo(13.0f, 5.0f)
                    lineTo(4.0f, 5.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    close()
                    moveTo(13.0f, 20.0f)
                    verticalLineToRelative(-1.0f)
                    horizontalLineToRelative(7.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-7.0f)
                    verticalLineToRelative(-1.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                    close()
                    moveTo(7.0f, 10.0f)
                    verticalLineToRelative(1f)
                    lineTo(4.0f, 11.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(3.0f)
                    verticalLineToRelative(1f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    close()
                    moveTo(21.0f, 12.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-9.0f)
                    verticalLineToRelative(2f)
                    horizontalLineToRelative(9.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    close()
                    moveTo(16.0f, 9.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    lineTo(17.0f, 7.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-3.0f)
                    lineTo(17.0f, 4.0f)
                    curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                }
            }.also { _tune = it }
        }

    private var _upload: ImageVector? = null
    val Upload: ImageVector
        get() {
            _upload?.let { return it }
            return roundedIcon("Upload") {
                iconPath {
                    moveTo(10.0f, 16.0f)
                    horizontalLineToRelative(4.0f)
                    curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                    verticalLineToRelative(-5.0f)
                    horizontalLineToRelative(1.59f)
                    curveToRelative(0.89f, 0f, 1.34f, -1.08f, 0.71f, -1.71f)
                    lineTo(12.71f, 3.7f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                    lineTo(6.71f, 8.29f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    lineTo(9.0f, 10.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    close()
                    moveTo(6.0f, 18.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                    reflectiveCurveToRelative(-0.45f, 1f, -1.0f, 1f)
                    lineTo(6.0f, 20.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1f, -1.0f)
                    close()
                }
            }.also { _upload = it }
        }

    private var _volumeOff: ImageVector? = null
    val VolumeOff: ImageVector
        get() {
            _volumeOff?.let { return it }
            return roundedIcon("VolumeOff", autoMirror = true) {
                iconPath {
                    moveTo(3.63f, 3.63f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineTo(7.29f, 8.7f)
                    lineTo(7.0f, 9.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(3.0f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.63f, 0.63f, 1.71f, 0.18f, 1.71f, -0.71f)
                    verticalLineToRelative(-4.17f)
                    lineToRelative(4.18f, 4.18f)
                    curveToRelative(-0.49f, 0.37f, -1.02f, 0.68f, -1.6f, 0.91f)
                    curveToRelative(-0.36f, 0.15f, -0.58f, 0.53f, -0.58f, 0.92f)
                    curveToRelative(0f, 0.72f, 0.73f, 1.18f, 1.39f, 0.91f)
                    curveToRelative(0.8f, -0.33f, 1.55f, -0.77f, 2.22f, -1.31f)
                    lineToRelative(1.34f, 1.34f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                    lineTo(5.05f, 3.63f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.42f, 0f)
                    close()
                    moveTo(19.0f, 12.0f)
                    curveToRelative(0f, 0.82f, -0.15f, 1.61f, -0.41f, 2.34f)
                    lineToRelative(1.53f, 1.53f)
                    curveToRelative(0.56f, -1.17f, 0.88f, -2.48f, 0.88f, -3.87f)
                    curveToRelative(0f, -3.83f, -2.4f, -7.11f, -5.78f, -8.4f)
                    curveToRelative(-0.59f, -0.23f, -1.22f, 0.23f, -1.22f, 0.86f)
                    verticalLineToRelative(0.19f)
                    curveToRelative(0f, 0.38f, 0.25f, 0.71f, 0.61f, 0.85f)
                    curveTo(17.18f, 6.54f, 19.0f, 9.06f, 19.0f, 12.0f)
                    close()
                    moveTo(10.29f, 5.71f)
                    lineToRelative(-0.17f, 0.17f)
                    lineTo(12.0f, 7.76f)
                    lineTo(12.0f, 6.41f)
                    curveToRelative(0f, -0.89f, -1.08f, -1.33f, -1.71f, -0.7f)
                    close()
                    moveTo(16.5f, 12.0f)
                    curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                    verticalLineToRelative(1.79f)
                    lineToRelative(2.48f, 2.48f)
                    curveToRelative(0.01f, -0.08f, 0.02f, -0.16f, 0.02f, -0.24f)
                    close()
                }
            }.also { _volumeOff = it }
        }

    private var _volumeUp: ImageVector? = null
    val VolumeUp: ImageVector
        get() {
            _volumeUp?.let { return it }
            return roundedIcon("VolumeUp", autoMirror = true) {
                iconPath {
                    moveTo(3.0f, 10.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                    horizontalLineToRelative(3.0f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.63f, 0.63f, 1.71f, 0.18f, 1.71f, -0.71f)
                    lineTo(12.0f, 6.41f)
                    curveToRelative(0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineTo(7.0f, 9.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                    close()
                    moveTo(16.5f, 12.0f)
                    curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                    verticalLineToRelative(8.05f)
                    curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                    close()
                    moveTo(14.0f, 4.45f)
                    verticalLineToRelative(0.2f)
                    curveToRelative(0f, 0.38f, 0.25f, 0.71f, 0.6f, 0.85f)
                    curveTo(17.18f, 6.53f, 19.0f, 9.06f, 19.0f, 12.0f)
                    reflectiveCurveToRelative(-1.82f, 5.47f, -4.4f, 6.5f)
                    curveToRelative(-0.36f, 0.14f, -0.6f, 0.47f, -0.6f, 0.85f)
                    verticalLineToRelative(0.2f)
                    curveToRelative(0f, 0.63f, 0.63f, 1.07f, 1.21f, 0.85f)
                    curveTo(18.6f, 19.11f, 21.0f, 15.84f, 21.0f, 12.0f)
                    reflectiveCurveToRelative(-2.4f, -7.11f, -5.79f, -8.4f)
                    curveToRelative(-0.58f, -0.23f, -1.21f, 0.22f, -1.21f, 0.85f)
                    close()
                }
            }.also { _volumeUp = it }
        }
}
