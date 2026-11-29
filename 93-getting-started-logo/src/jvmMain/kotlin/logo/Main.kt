package logo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import fromcrackpot.kintsugi.gameengine.Game

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Kintsugi") {
        Game(Modifier.fillMaxSize().background(Color.Black)) { Logo() }
    }
}
