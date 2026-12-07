package com.experimental

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.jetbrains.skia.Image

/** The app logo for the window title bar and taskbar; installers use the files in desktopApp/icons. */
private val appIcon: BitmapPainter? =
    object {}.javaClass.getResourceAsStream("/app_icon.png")?.use { stream ->
        BitmapPainter(Image.makeFromEncoded(stream.readBytes()).toComposeImageBitmap())
    }

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "TheExcerimantal",
        icon = appIcon,
    ) {
        App()
    }
}
