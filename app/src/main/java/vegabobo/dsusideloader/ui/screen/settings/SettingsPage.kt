package vegabobo.dsusideloader.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import vegabobo.dsusideloader.preferences.DesignStyle
import vegabobo.dsusideloader.ui.components.CardBox
import vegabobo.dsusideloader.ui.components.LargeTitleScreen
import vegabobo.dsusideloader.ui.theme.LocalDesignStyle

@Composable
fun SettingsPage(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    LargeTitleScreen(title = title, onBack = onBack, content = content)
}

@Composable
fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    if (LocalDesignStyle.current == DesignStyle.MIUIX) {
        CardBox(addPadding = false) { Column(content = content) }
    } else {
        Column(Modifier.clip(RoundedCornerShape(16.dp)), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
    }
}
