package fromcrackpot.kintsugi.brickit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A platform with no way to quit passes no onQuit, and the button is gone.
@Composable
fun MenuScreen(onStart: () -> Unit, onQuit: (() -> Unit)?) {
    Column(Modifier, Arrangement.spacedBy(36.dp), Alignment.CenterHorizontally) {
        BasicText("Brick'It", style = TextStyle(GOLD, 84.sp, FontWeight.Bold))
        val start = Choice("Start", onStart)
        if (onQuit == null) Choices(start) else Choices(start, Choice("Quit", onQuit))
    }
}
