package com.raival.compose.file.explorer.screen.viewer.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.screen.viewer.ViewerFileActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ViewerActionsMenu(
    uri: Uri,
    parentDir: String?,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    showInfo: Boolean = false,
    onInfoClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destination ->
        if (destination != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    ViewerFileActions.copyToUri(context, uri, destination, parentDir)
                }
                globalClass.showMsg(
                    if (success) R.string.saved_successfully else R.string.failed_to_save
                )
            }
        }
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.options),
                tint = tint
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (showInfo && onInfoClick != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.info)) },
                    onClick = {
                        expanded = false
                        onInfoClick()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share)) },
                onClick = {
                    expanded = false
                    ViewerFileActions.share(context, uri, parentDir)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.open_with)) },
                onClick = {
                    expanded = false
                    ViewerFileActions.openWith(context, uri, parentDir)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.save_to)) },
                onClick = {
                    expanded = false
                    saveLauncher.launch(ViewerFileActions.displayName(uri))
                }
            )
        }
    }
}
