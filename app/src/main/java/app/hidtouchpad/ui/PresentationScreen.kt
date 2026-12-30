package app.hidtouchpad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hidtouchpad.hid.HidController
import app.hidtouchpad.input.KeyMapper

@Composable
fun PresentationScreen(hid: HidController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text("Presentation clicker", color = SoftWhite, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Controls a slideshow on the laptop. Next and Previous send Page Down and Page Up. Volume up goes to the next slide; volume down goes back.",
            color = Muted,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LargeActionButton(
                label = "Previous",
                subtitle = "Page Up",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 120.dp),
                onClick = { hid.tapKey(KeyMapper.KEY_PAGE_UP) },
            )
            LargeActionButton(
                label = "Next",
                subtitle = "Page Down",
                background = SoftWhite,
                foreground = NightBlack,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 120.dp),
                onClick = { hid.tapKey(KeyMapper.KEY_PAGE_DOWN) },
            )
        }
        Spacer(Modifier.height(12.dp))
        LargeActionButton(
            label = "Start slideshow",
            subtitle = "F5 · from the beginning",
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp),
            onClick = { hid.tapKey(KeyMapper.KEY_F5) },
        )
        Spacer(Modifier.height(8.dp))
        LargeActionButton(
            label = "Start from current slide",
            subtitle = "Shift+F5",
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp),
            onClick = { hid.tapKey(KeyMapper.KEY_F5, KeyMapper.MOD_LEFT_SHIFT) },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LargeActionButton(
                label = "Black screen",
                subtitle = "B",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp),
                onClick = { hid.tapKey(KeyMapper.KEY_B) },
            )
            LargeActionButton(
                label = "End slideshow",
                subtitle = "Esc",
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp),
                onClick = { hid.tapKey(KeyMapper.KEY_ESC) },
            )
        }
    }
}
