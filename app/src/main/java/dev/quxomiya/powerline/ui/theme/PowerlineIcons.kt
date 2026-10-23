package dev.quxomiya.powerline.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// The Material icons Powerline uses (Filled style unless named otherwise), with the path data of
// material-icons-core / -extended. material3 no longer brings those libraries in, and Powerline
// needs only these few.
// Path data runs on across string lines on purpose
@Suppress("TextConcatSpace")
object PowerlineIcons {
    val Apps: ImageVector by lazy {
        icon(
            "Apps",
            "M4 8h4V4H4v4zm6 12h4v-4h-4v4zm-6 0h4v-4H4v4zm0-6h4v-4H4v4zm6 0h4v-4h-4v4zm6-10v4h4V4h-4zm-6 4h4V4h-4v4z" +
                "m6 6h4v-4h-4v4zm0 6h4v-4h-4v4z"
        )
    }

    val Calculate: ImageVector by lazy {
        icon(
            "Calculate",
            "M19 3H5C3.9 3 3 3.9 3 5v14c0 1.1 0.9 2 2 2h14c1.1 0 2-0.9 2-2V5C21 3.9 20.1 3 19 3z" +
                "M13.03 7.06L14.09 6l1.41 1.41L16.91 6l1.06 1.06l-1.41 1.41l1.41 1.41l-1.06 1.06L15.5 9.54" +
                "l-1.41 1.41l-1.06-1.06l1.41-1.41L13.03 7.06z" +
                "M6.25 7.72h5v1.5h-5V7.72z" +
                "M11.5 16h-2v2H8v-2H6v-1.5h2v-2h1.5v2h2V16z" +
                "M18 17.25h-5v-1.5h5V17.25z" +
                "M18 14.75h-5v-1.5h5V14.75z"
        )
    }

    val Public: ImageVector by lazy {
        icon(
            "Public",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z" +
                "M11 19.93c-3.95-0.49-7-3.85-7-7.93c0-0.62 0.08-1.21 0.21-1.79L9 15v1c0 1.1 0.9 2 2 2v1.93z" +
                "M17.9 17.39c-0.26-0.81-1-1.39-1.9-1.39h-1v-3c0-0.55-0.45-1-1-1H8v-2h2c0.55 0 1-0.45 1-1V7h2" +
                "c1.1 0 2-0.9 2-2v-0.41c2.93 1.19 5 4.06 5 7.41c0 2.08-0.8 3.97-2.1 5.39z"
        )
    }

    val Add: ImageVector by lazy {
        icon("Add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }

    // KeyboardArrowRight
    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", "M8.59 16.59L13.17 12L8.59 7.41L10 6l6 6l-6 6l-1.41-1.41z")
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack", "M20 11H7.83l5.59-5.59L12 4l-8 8l8 8l1.41-1.41L7.83 13H20v-2z")
    }

    val Check: ImageVector by lazy {
        icon("Check", "M9 16.17L4.83 12l-1.42 1.41L9 19L21 7l-1.41-1.41z")
    }

    val Close: ImageVector by lazy {
        icon(
            "Close",
            "M19 6.41L17.59 5L12 10.59L6.41 5L5 6.41L10.59 12L5 17.59L6.41 19L12 13.41L17.59 19L19 17.59L13.41 12z"
        )
    }

    val Search: ImageVector by lazy {
        icon(
            "Search",
            "M15.5 14h-0.79l-0.28-0.27C15.41 12.59 16 11.11 16 9.5C16 5.91 13.09 3 9.5 3S3 5.91 3 9.5S5.91 16 9.5 16" +
                "c1.61 0 3.09-0.59 4.23-1.57l0.27 0.28v0.79l5 4.99L20.49 19l-4.99-5z" +
                "M9.5 14C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5S14 7.01 14 9.5S11.99 14 9.5 14z"
        )
    }

    val Share: ImageVector by lazy {
        icon(
            "Share",
            "M18 16.08c-0.76 0-1.44 0.3-1.96 0.77L8.91 12.7c0.05-0.23 0.09-0.46 0.09-0.7s-0.04-0.47-0.09-0.7" +
                "l7.05-4.11c0.54 0.5 1.25 0.81 2.04 0.81c1.66 0 3-1.34 3-3s-1.34-3-3-3s-3 1.34-3 3c0 0.24 0.04 0.47 0.09 0.7" +
                "L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c0.79 0 1.5-0.31 2.04-0.81l7.12 4.16" +
                "c-0.05 0.21-0.08 0.43-0.08 0.65c0 1.61 1.31 2.92 2.92 2.92c1.61 0 2.92-1.31 2.92-2.92s-1.31-2.92-2.92-2.92z"
        )
    }

    // Outlined style
    val Info: ImageVector by lazy {
        icon(
            "Outlined.Info",
            "M11 7h2v2h-2z" +
                "M11 11h2v6h-2z" +
                "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10-4.48 10-10S17.52 2 12 2z" +
                "M12 20c-4.41 0-8-3.59-8-8s3.59-8 8-8s8 3.59 8 8s-3.59 8-8 8z"
        )
    }

    val Settings: ImageVector by lazy {
        icon(
            "Settings",
            "M19.14 12.94c0.04-0.3 0.06-0.61 0.06-0.94c0-0.32-0.02-0.64-0.07-0.94l2.03-1.58c0.18-0.14 0.23-0.41 0.12-0.61" +
                "l-1.92-3.32c-0.12-0.22-0.37-0.29-0.59-0.22l-2.39 0.96c-0.5-0.38-1.03-0.7-1.62-0.94L14.4 2.81" +
                "c-0.04-0.24-0.24-0.41-0.48-0.41h-3.84c-0.24 0-0.43 0.17-0.47 0.41L9.25 5.35C8.66 5.59 8.12 5.92 7.63 6.29" +
                "L5.24 5.33c-0.22-0.08-0.47 0-0.59 0.22L2.74 8.87C2.62 9.08 2.66 9.34 2.86 9.48l2.03 1.58" +
                "C4.84 11.36 4.8 11.69 4.8 12s0.02 0.64 0.07 0.94l-2.03 1.58c-0.18 0.14-0.23 0.41-0.12 0.61l1.92 3.32" +
                "c0.12 0.22 0.37 0.29 0.59 0.22l2.39-0.96c0.5 0.38 1.03 0.7 1.62 0.94l0.36 2.54c0.05 0.24 0.24 0.41 0.48 0.41" +
                "h3.84c0.24 0 0.44-0.17 0.47-0.41l0.36-2.54c0.59-0.24 1.13-0.56 1.62-0.94l2.39 0.96c0.22 0.08 0.47 0 0.59-0.22" +
                "l1.92-3.32c0.12-0.22 0.07-0.47-0.12-0.61L19.14 12.94z" +
                "M12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6s3.6 1.62 3.6 3.6S13.98 15.6 12 15.6z"
        )
    }

    val ToggleOn: ImageVector by lazy {
        icon(
            "ToggleOn",
            "M17 7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h10c2.76 0 5-2.24 5-5s-2.24-5-5-5z" +
                "M17 15c-1.66 0-3-1.34-3-3s1.34-3 3-3s3 1.34 3 3s-1.34 3-3 3z"
        )
    }

    val Flashlight: ImageVector by lazy {
        icon(
            "FlashlightOn",
            "M6 2h12v3H6z" +
                "M6 7v1l2 3v11h8V11l2-3V7H6z" +
                "M12 15.5c-0.83 0-1.5-0.67-1.5-1.5s0.67-1.5 1.5-1.5s1.5 0.67 1.5 1.5S12.83 15.5 12 15.5z"
        )
    }

    val PlayArrow: ImageVector by lazy {
        icon("PlayArrow", "M8 5v14l11-7z")
    }

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = if ("." in name) name else "Filled.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(addPathNodes(pathData), fill = SolidColor(Color.Black)).build()
}
