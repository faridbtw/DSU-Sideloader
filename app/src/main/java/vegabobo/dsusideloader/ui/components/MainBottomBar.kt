package vegabobo.dsusideloader.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.ui.screen.Destinations

@Composable
fun MainBottomBar(selectedRoute: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = colors.background, shadowElevation = 12.dp) {
            Row(Modifier.selectableGroup().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(Destinations.Homepage, Destinations.Preferences).forEach { route ->
                    val home = route == Destinations.Homepage
                    val selected = selectedRoute == route
                    val label = stringResource(if (home) R.string.home_tab else R.string.settings)
                    val fill = animateColorAsState(if (selected) colors.surfaceContainerHighest else Color.Transparent)
                    Row(
                        Modifier.clip(CircleShape).background(fill.value)
                            .selectable(selected, role = Role.Tab) { onSelect(route) }
                            .heightIn(min = 52.dp).padding(horizontal = 17.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (home) {
                                if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                            } else if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                            if (selected) null else label, tint = colors.onSurfaceVariant,
                        )
                        AnimatedVisibility(selected) {
                            Text(label, Modifier.padding(start = 7.dp).widthIn(max = 145.dp), maxLines = 1,
                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
