package fromcrackpot.kintsugi.brickit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun WinScreen(win: Win, onNextLevel: () -> Unit) {
    Bill {
        BasicText("Well done!", style = TextStyle(Color.White, 38.sp, FontWeight.Bold))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("${win.score}", style = TextStyle(GOLD, 60.sp, FontWeight.Bold))
            BasicText("+${win.gained} this level", style = TextStyle(Color.White, 20.sp))
        }
        Choices(Choice("Next level", onNextLevel))
    }
}
