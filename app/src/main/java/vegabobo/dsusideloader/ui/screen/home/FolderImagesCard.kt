package vegabobo.dsusideloader.ui.screen.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import vegabobo.dsusideloader.R
import vegabobo.dsusideloader.model.FolderImage
import vegabobo.dsusideloader.model.FolderImageFormat
import vegabobo.dsusideloader.ui.cards.installation.content.NotInstallingCardContent
import vegabobo.dsusideloader.ui.components.CardBox
import vegabobo.dsusideloader.ui.components.IndependentListScrollConnection
import vegabobo.dsusideloader.ui.components.LocalScrollIsolation
import vegabobo.dsusideloader.ui.components.buttons.ActionButton
import vegabobo.dsusideloader.ui.components.trackScrollOwner
import vegabobo.dsusideloader.ui.util.launcherAcResult
import vegabobo.dsusideloader.ui.util.systemImageSelectionIntent

@Composable
fun FolderImagesCard(
    state: FolderImagesState,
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
    val visibleRows = 5
    val listPadding = 4.dp
    val rowSpacing = 3.dp
    val typography = MaterialTheme.typography
    val listHeight = with(LocalDensity.current) {
        val rowHeight = (typography.bodyMedium.lineHeight.toDp() * 2 +
            typography.bodySmall.lineHeight.toDp() + 14.dp).coerceAtLeast(48.dp)
        rowHeight * visibleRows + listPadding * 2 + rowSpacing * (visibleRows - 1)
    }
    val transition = updateTransition(installation, label = "Image selection")
    LaunchedEffect(state.folderUri) { listState.scrollToItem(0) }
    val selectionRequester = remember { BringIntoViewRequester() }
    var selectionPlaced by remember(installation.selectedFileUri, installation.isInstallable) { mutableStateOf(false) }
    val selectionVisible = installation.isInstallable && selectionPlaced && !transition.isRunning
    LaunchedEffect(installation.selectedFileUri, selectionVisible) {
        if (selectionVisible) selectionRequester.bringIntoView()
    }

    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.folder_system_images), style = MaterialTheme.typography.titleMedium)
                if (state.folderName.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.FolderOpen, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                        Text(
                            state.folderName, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(Icons.Outlined.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                        Text(state.images.size.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(
                enabled = enabled,
                onClick = {
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                    if (state.folderUri.isNotBlank()) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, state.folderUri.toUri())
                    folderLauncher.launch(intent)
                },
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = stringResource(R.string.change_image_folder))
            }
            IconButton(enabled = enabled && !state.isLoading, onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.refresh_image_folder))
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
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    val imageRow: @Composable (FolderImage) -> Unit = { image ->
                        FolderImageRow(
                            image = image,
                            isSelected = image.uriString == displayed.selectedFileUri,
                            enabled = enabled && !installation.isInstallable,
                            onClick = { onSelectImage(image) },
                        )
                    }
                    if (state.images.size <= visibleRows) {
                        Column(
                            modifier = Modifier.selectableGroup().padding(listPadding),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing),
                        ) {
                            state.images.forEach { imageRow(it) }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.heightIn(max = listHeight).selectableGroup()
                                .trackScrollOwner(isolation, child = true)
                                .nestedScroll(IndependentListScrollConnection),
                            contentPadding = PaddingValues(listPadding),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing),
                        ) {
                            items(state.images, key = { it.uriString }) { imageRow(it) }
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ActionButton(
                text = stringResource(R.string.browse_images),
                onClick = browseImage,
                textButton = true,
                plainText = true,
                isEnabled = enabled,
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
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh)
            .then(selection)
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(fileIcon, null, tint = secondaryColor, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                image.filename,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                maxLines = if (onClick == null) Int.MAX_VALUE else 2,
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
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (isSelected) Icon(Icons.Outlined.Check, null, tint = colors.onPrimaryContainer)
        }
    }
}
