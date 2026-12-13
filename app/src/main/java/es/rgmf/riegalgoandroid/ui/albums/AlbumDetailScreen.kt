package es.rgmf.riegalgoandroid.ui.albums

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import es.rgmf.riegalgoandroid.ui.components.MediasGridScreen

@Composable
fun AlbumDetailScreen(
    albumId: Int,
    onRegisterUploadCallback: (((List<Uri>) -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val albumDetailViewModel: AlbumDetailViewModel = viewModel(factory = AlbumDetailViewModel.Factory)
    val uiState by albumDetailViewModel.uiState.collectAsState()

    LaunchedEffect(albumId) {
        albumDetailViewModel.fetchAlbumDetail(albumId)
    }

    DisposableEffect(albumId) {
        onRegisterUploadCallback { uris ->
            albumDetailViewModel.uploadMedias(albumId, uris)
        }
        onDispose {
            onRegisterUploadCallback(null)
        }
    }

    if (uiState.authError) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(id = uiState.error!!),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            if (uiState.isLoading && uiState.medias.isEmpty()) {
                LoadingIndicator(Modifier.fillMaxSize())
            } else if (uiState.isUploading) {
                UploadingIndicator(
                    current = uiState.uploadCurrent,
                    total = uiState.uploadTotal,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MediasGridScreen(
                    medias = uiState.medias,
                    modifier = modifier.weight(1f),
                    onLoadMore = {
                        if (!uiState.endReached && !uiState.isLoading) {
                            albumDetailViewModel.fetchAlbumDetail(albumId)
                        }
                    }
                )

                if (uiState.isLoading) {
                    LoadingIndicator(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun UploadingIndicator(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(56.dp),
                        strokeWidth = 4.dp
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Uploading",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (total > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$current / $total",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}