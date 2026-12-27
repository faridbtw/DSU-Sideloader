package vegabobo.dsusideloader.ui.screen.home

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.flow.collectLatest
import vegabobo.dsusideloader.ui.screen.about.AboutViewModel
import vegabobo.dsusideloader.ui.screen.about.DevOptToastDisplay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vegabobo.dsusideloader.BuildConfig
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.ui.screen.Destinations
import vegabobo.dsusideloader.util.OperationMode

@Composable
fun WorkspaceToolbar(navigate: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { navigate(Destinations.Libraries) }) {
            Icon(Icons.Rounded.Layers, stringResource(R.string.libraries_title), Modifier.size(28.dp))
        }
        IconButton(onClick = { navigate(Destinations.Theme) }) {
            Icon(Icons.Outlined.Palette, stringResource(R.string.theme_mode))
        }
    }
}

@Composable
internal fun VersionClickHandler(aboutViewModel: AboutViewModel = hiltViewModel()): () -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(resources) {
        aboutViewModel.resetDeveloperOptionsCounter()
        aboutViewModel.uiState.value.toastDisplay.collectLatest {
            when (it) {
                DevOptToastDisplay.ENABLED_DEV_OPT ->
                    Toast.makeText(
                        context,
                        resources.getString(R.string.developer_options_enabled),
                        Toast.LENGTH_LONG,
                    ).show()

                DevOptToastDisplay.DISABLED_DEV_OPT ->
                    Toast.makeText(
                        context,
                        resources.getString(R.string.developer_options_disabled),
                        Toast.LENGTH_LONG,
                    ).show()

                else -> return@collectLatest
            }
            aboutViewModel.uiState.value.toastDisplay.value = DevOptToastDisplay.NONE
        }
    }

    return aboutViewModel::onClickImage
}

@Composable
fun WorkspaceHeader(operationMode: OperationMode, onVersionClick: () -> Unit) {
    val mode = when (operationMode) {
        OperationMode.ADB -> "ADB"
        OperationMode.SHIZUKU -> "Shizuku"
        OperationMode.ROOT -> "Root"
        OperationMode.SYSTEM -> "System"
        OperationMode.SYSTEM_AND_ROOT -> "System + Root"
    }
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHighest) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).background(colors.onSurface.copy(alpha = .11f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = colors.onSurfaceVariant)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.operation_mode_badge, mode), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(Build.MODEL + " · Android " + Build.VERSION.RELEASE, style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("DSU · " + BuildConfig.VERSION_NAME, color = colors.surface,
                modifier = Modifier.clickable(onClick = onVersionClick).background(colors.onSurfaceVariant, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DashboardTile(
    modifier: Modifier, icon: ImageVector, title: String, detail: String,
    onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val tile: @Composable () -> Unit = {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(icon, null, Modifier.size(38.dp).background(colors.background, CircleShape).padding(9.dp), tint = colors.onSurfaceVariant)
                trailing()
            }
            Text(title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    val shape = RoundedCornerShape(21.dp)
    if (onClick == null) Surface(modifier, shape, colors.surfaceContainer, content = tile)
    else Surface(onClick = onClick, modifier = modifier, shape = shape, color = colors.surfaceContainer, content = tile)
}
