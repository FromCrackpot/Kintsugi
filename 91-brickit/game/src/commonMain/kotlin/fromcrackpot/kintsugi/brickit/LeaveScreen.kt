package fromcrackpot.kintsugi.brickit

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun LeaveScreen(onStay: () -> Unit, onLeave: () -> Unit) {
    Bill {
        BasicText("Leave this game?", style = TextStyle(Color.White, 34.sp, FontWeight.Bold))
        Choices(Choice("Keep playing", onStay), Choice("Menu", onLeave))
    }
}
