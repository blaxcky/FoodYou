package com.maksimowiczm.foodyou.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gif
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaImport
import com.maksimowiczm.foodyou.workout.domain.WorkoutMediaKind
import foodyou.app.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Why a GIF or video picked from the phone could not be added. */
internal fun WorkoutMediaImport.pickErrorText(): StringResource =
    when (this) {
        WorkoutMediaImport.NotMedia -> Res.string.workout_media_error_not_media
        WorkoutMediaImport.TooLarge -> Res.string.workout_media_error_too_large
        else -> Res.string.workout_media_error_failed
    }

/** Why a GIF or video could not be loaded from a link. */
internal fun WorkoutMediaImport.linkErrorText(): StringResource =
    when (this) {
        WorkoutMediaImport.NotMedia -> Res.string.workout_media_error_link_not_media
        WorkoutMediaImport.TooLarge -> Res.string.workout_media_error_too_large
        WorkoutMediaImport.InvalidLink -> Res.string.workout_media_error_invalid_link
        else -> Res.string.workout_media_error_download_failed
    }

/** Previews of the exercise's GIFs and videos, each removable, and the ways to add more. */
@Composable
internal fun WorkoutMediaEditor(
    media: List<String>,
    canAdd: Boolean,
    onPick: (WorkoutMediaKind) -> Unit,
    onAddLink: () -> Unit,
    onRemove: (String) -> Unit,
    preview: @Composable (mediaPath: String, modifier: Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (media.isEmpty()) {
            Text(
                stringResource(Res.string.workout_media_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        media.forEach { mediaPath ->
            Column {
                preview(
                    mediaPath,
                    Modifier.fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
                TextButton(
                    onClick = { onRemove(mediaPath) },
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.workout_media_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (!canAdd) {
            Text(
                stringResource(Res.string.workout_media_limit_reached),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        if (media.isNotEmpty()) {
            Text(
                stringResource(Res.string.workout_media_add_more),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceButton(Icons.Outlined.Gif, Res.string.workout_media_pick_gif, Modifier.weight(1f)) {
                onPick(WorkoutMediaKind.Gif)
            }
            SourceButton(Icons.Outlined.Movie, Res.string.workout_media_pick_video, Modifier.weight(1f)) {
                onPick(WorkoutMediaKind.Video)
            }
        }
        SourceButton(Icons.Outlined.Link, Res.string.workout_media_from_link, Modifier.fillMaxWidth(), onAddLink)
    }
}

@Composable
private fun SourceButton(icon: ImageVector, label: StringResource, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(label), modifier = Modifier.padding(start = 8.dp))
    }
}

/**
 * Asks for a direct link to a GIF or video and shows the download's progress and errors; the
 * caller closes it once the download succeeds.
 */
@Composable
internal fun WorkoutMediaLinkDialog(
    state: LinkDownloadState,
    onLoad: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var link by rememberSaveable { mutableStateOf("") }
    val loading = state == LinkDownloadState.Loading
    val error = (state as? LinkDownloadState.Error)?.reason
    val canLoad = !loading && link.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.workout_media_from_link)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(Res.string.workout_media_link_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text(stringResource(Res.string.workout_media_link_label)) },
                    singleLine = true,
                    enabled = !loading,
                    isError = error != null,
                    supportingText = error?.let { reason -> { Text(stringResource(reason.linkErrorText())) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (canLoad) onLoad(link) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onLoad(link) }, enabled = canLoad) {
                Text(stringResource(Res.string.workout_media_link_load))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}
