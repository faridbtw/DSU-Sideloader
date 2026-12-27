package vegabobo.dsusideloader.ui.screen.home

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.model.FolderImage
import vegabobo.dsusideloader.model.FolderImageFormat
import vegabobo.dsusideloader.ui.cards.installation.content.NotInstallingCardContent
import vegabobo.dsusideloader.ui.components.IndependentListScrollConnection
import vegabobo.dsusideloader.ui.components.LocalScrollIsolation
import vegabobo.dsusideloader.ui.components.trackScrollOwner
import vegabobo.dsusideloader.ui.util.launcherAcResult
import vegabobo.dsusideloader.ui.util.systemImageSelectionIntent
import vegabobo.dsusideloader.util.SelinuxState

@Composable
fun FolderImagesCard(
    state: FolderImagesState,
    selinux: SelinuxState,
    onCheck: () -> Unit,
    installation: InstallationCardState,
    enabled: Boolean,
    onRefresh: () -> Unit,
    onChangeFolder: (Uri) -> Unit,
    onSelectImage: (FolderImage) -> Unit,
    onSelectFile: (Uri) -> Unit,
    onInstall: () -> Unit,
    onClear: () -> Unit,
) {
    val folderLauncher = launcherAcResult(onChangeFolder)
    val imageLauncher = launcherAcResult(onSelectFile)
    val browseImage = { imageLauncher.launch(systemImageSelectionIntent()) }
    val listState = rememberLazyListState()
    val isolation = LocalScrollIsolation.current
    val typography = MaterialTheme.typography
    val rowSpacing = 2.dp
    val rowHeight = with(LocalDensity.current) {
        (typography.bodyMedium.lineHeight.toDp() +
            typography.bodySmall.lineHeight.toDp() + 24.dp).coerceAtLeast(68.dp)
    }
    val listHeight = with(LocalDensity.current) {
        (rowHeight.roundToPx() * 4 + rowSpacing.roundToPx() * 3).toDp()
    }
    val transition = updateTransition(installation, label = "Image selection")
    LaunchedEffect(state.folderUri) { listState.scrollToItem(0) }
    val selectionRequester = remember { BringIntoViewRequester() }
    var selectionPlaced by remember(installation.selectedFileUri, installation.isInstallable) { mutableStateOf(false) }
    val selectionVisible = installation.isInstallable && selectionPlaced && !transition.isRunning
    LaunchedEffect(installation.selectedFileUri, selectionVisible) {
        if (selectionVisible) selectionRequester.bringIntoView()
    }

    val context = LocalContext.current
    var available by remember { mutableStateOf(0L) }
    LifecycleResumeEffect(Unit) {
        available = Environment.getDataDirectory().usableSpace
        onPauseOrDispose { }
    }
    val chooseFolder = {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        if (state.folderUri.isNotBlank()) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, state.folderUri.toUri())
        folderLauncher.launch(intent)
    }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardTile(
            Modifier.weight(1f).fillMaxHeight(), Icons.Outlined.FolderOpen,
            stringResource(R.string.change_image_folder), state.folderName.ifBlank { stringResource(R.string.folder_system_images) },
            onClick = if (enabled) chooseFolder else null,
        ) {
            Text(state.images.size.toString(), fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        DashboardTile(
            Modifier.weight(1f).fillMaxHeight(), Icons.Rounded.InsertDriveFile,
            stringResource(R.string.browse_images), stringResource(R.string.supported_image_formats),
            onClick = if (enabled) browseImage else null,
        )
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DashboardTile(
            Modifier.weight(1f).fillMaxHeight(), Icons.Rounded.Storage,
            stringResource(R.string.available_space), Formatter.formatShortFileSize(context, available),
        )
        SelinuxTile(Modifier.weight(1f).fillMaxHeight(), selinux, onCheck)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.folder_system_images), Modifier.weight(1f), style = typography.titleMedium)
            Surface(
                enabled = enabled && !state.isLoading, onClick = onRefresh,
                shape = RoundedCornerShape(12.dp), color = colors.surfaceContainerHighest,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                    Text(stringResource(R.string.refresh_image_folder), style = typography.labelMedium)
                }
            }
        }
        transition.AnimatedContent(
            contentKey = { it.isInstallable },
            transitionSpec = {
                (fadeIn(tween(160, delayMillis = 70)) togetherWith fadeOut(tween(110)))
                    .using(SizeTransform { _, _ -> tween(280, easing = FastOutSlowInEasing) })
            },
            modifier = Modifier.fillMaxWidth(),
        ) { displayed ->
            when {
                displayed.isInstallable -> Column(
                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(selectionRequester)
                        .onGloballyPositioned { selectionPlaced = true },
                ) {
                    val selectedImage = state.images.firstOrNull { it.uriString == displayed.selectedFileUri }
                    if (selectedImage != null) {
                        FolderImageRow(image = selectedImage, isSelected = true)
                    } else {
                        Text(
                            text = displayed.text,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    NotInstallingCardContent(
                        onClickSelectFile = browseImage,
                        uiState = displayed,
                        onClickClear = onClear,
                        onClickInstall = { if (installation.isInstallable) onInstall() },
                        showFilePicker = false,
                    )
                }
                state.isLoading && state.images.isEmpty() -> Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.scanning_image_folder), style = MaterialTheme.typography.bodySmall)
                }
                state.hasError -> Text(
                    stringResource(R.string.image_folder_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                state.images.isEmpty() -> Text(
                    stringResource(R.string.image_folder_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                else -> Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.heightIn(max = listHeight).selectableGroup()
                            .trackScrollOwner(isolation, child = true)
                            .nestedScroll(IndependentListScrollConnection),
                        verticalArrangement = Arrangement.spacedBy(rowSpacing),
                    ) {
                        items(state.images, key = { it.uriString }) { image ->
                            FolderImageRow(
                                image = image,
                                isSelected = image.uriString == displayed.selectedFileUri,
                                rowHeight = rowHeight,
                                enabled = enabled && !installation.isInstallable,
                                onClick = { onSelectImage(image) },
                            )
                        }
                    }
                }
            }
        }
        if (!installation.isInstallable && state.limited && !state.isLoading && !state.hasError) {
            Text(
                stringResource(R.string.image_scan_limited),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        if (installation.isError && !installation.isInstallable) {
            NotInstallingCardContent(
                onClickSelectFile = browseImage,
                uiState = installation,
                onClickClear = onClear,
                onClickInstall = onInstall,
                showFilePicker = false,
            )
        }
    }
}

@Composable
private fun FolderImageRow(
    image: FolderImage,
    isSelected: Boolean,
    rowHeight: Dp? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val (format, fileIcon) = when (image.format) {
        FolderImageFormat.IMAGE -> "IMG" to Icons.Rounded.DeveloperBoard
        FolderImageFormat.GZIP -> "GZ" to Icons.Rounded.Inventory2
        FolderImageFormat.XZ -> "XZ" to Icons.Rounded.Inventory2
        FolderImageFormat.DSU_ZIP -> "ZIP" to Icons.Rounded.FolderZip
    }
    val metadata = if (image.size > 0) "$format · ${Formatter.formatShortFileSize(context, image.size)}" else format
    val secondaryColor = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val selection = if (onClick == null) Modifier else {
        Modifier.selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
    }
    val rowSize = if (rowHeight == null) Modifier.heightIn(min = 48.dp) else Modifier.height(rowHeight)
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(if (isSelected) 16.dp else 4.dp))
            .background(if (isSelected) colors.primaryContainer else colors.surfaceContainer)
            .then(selection)
            .then(rowSize)
            .padding(horizontal = 10.dp, vertical = if (onClick == null) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(fileIcon, null, tint = secondaryColor, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                image.filename,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                maxLines = if (onClick == null) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (image.relativePath == image.filename) metadata else "$metadata · ${image.relativePath.substringBeforeLast('/')}",
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isSelected) Icon(Icons.Outlined.Check, null, tint = colors.onPrimaryContainer)
    }
}
