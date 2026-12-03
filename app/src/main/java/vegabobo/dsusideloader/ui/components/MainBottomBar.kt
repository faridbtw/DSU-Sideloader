package vegabobo.dsusideloader.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cottage
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationBarItem
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.preferences.DesignStyle
import vegabobo.dsusideloader.ui.screen.Destinations
import vegabobo.dsusideloader.ui.theme.LocalDesignStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainBottomBar(selectedRoute: String, onSelect: (String) -> Unit) {
    val tabs = listOf(
        Triple(Destinations.Homepage, stringResource(R.string.home_tab), Icons.Rounded.Cottage),
        Triple(Destinations.Preferences, stringResource(R.string.settings), Icons.Rounded.Settings),
    )
    if (LocalDesignStyle.current == DesignStyle.MIUIX) {
        MiuixNavigationBar(
            mode = NavigationBarDisplayMode.IconWithSelectedLabel,
            showDivider = true,
        ) {
            tabs.forEach { (route, label, icon) ->
                MiuixNavigationBarItem(
                    selected = selectedRoute == route,
                    onClick = { onSelect(route) },
                    icon = icon,
                    label = label,
                )
            }
        }
    } else {
        ShortNavigationBar {
            tabs.forEach { (route, label, icon) ->
                val selected = selectedRoute == route
                ShortNavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(route) },
                    icon = { Icon(icon, contentDescription = if (selected) null else label) },
                    label = if (selected) ({ Text(label, maxLines = 1) }) else null,
                    iconPosition = NavigationItemIconPosition.Top,
                )
            }
        }
    }
}
