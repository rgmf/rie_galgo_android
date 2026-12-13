package es.rgmf.riegalgoandroid.ui.albums

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import es.rgmf.riegalgoandroid.R
import retrofit2.HttpException
import es.rgmf.riegalgoandroid.RieGalgoApplication
import es.rgmf.riegalgoandroid.data.ApiRepository
import es.rgmf.riegalgoandroid.data.UserPreferencesRepository
import es.rgmf.riegalgoandroid.data.buildMultipartPartsFromUris
import es.rgmf.riegalgoandroid.model.Media
import es.rgmf.riegalgoandroid.model.MediaUploadResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import java.io.IOException

data class AlbumDetailUiState(
    val medias: List<Media> = emptyList(),
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val uploadCurrent: Int = 0,
    val uploadTotal: Int = 0,
    @StringRes val error: Int? = null,
    val skip: Int = 0,
    val limit: Int = 20,
    val authError: Boolean = false,
    val endReached: Boolean = false
)

class AlbumDetailViewModel(
    private val appContext: Context,
    private val apiRepository: ApiRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val uiState = MutableStateFlow(AlbumDetailUiState())

    init {
        verifyToken()
    }

    private fun verifyToken() {
        viewModelScope.launch {
            val token = userPreferencesRepository.token.firstOrNull()
            if (token.isNullOrEmpty()) {
                Log.d(TAG, "Token is null or empty")
                uiState.update {
                    it.copy(
                        medias = emptyList(),
                        error = R.string.error_token,
                        isLoading = false,
                        authError = true
                    )
                }
            }
        }
    }

    fun fetchAlbumDetail(albumId: Int, refresh: Boolean = false) {
        viewModelScope.launch {
            loadAlbumDetail(albumId = albumId, refresh = refresh)
        }
    }

    private suspend fun loadAlbumDetail(albumId: Int, refresh: Boolean) {
        val startSkip = if (refresh) 0 else uiState.value.skip
        val currentList = if (refresh) emptyList() else uiState.value.medias

        uiState.update {
            it.copy(
                medias = currentList,
                error = null,
                isLoading = true,
                skip = startSkip,
                endReached = if (refresh) false else it.endReached
            )
        }

        try {
            val mediaResponse = apiRepository.getAlbumDetail(
                id = albumId,
                skip = uiState.value.skip,
                limit = uiState.value.limit
            )
            val newMedias = mediaResponse.data.filterNot { media ->
                currentList.any { it.id == media.id }
            }

            uiState.update {
                it.copy(
                    medias = currentList + newMedias,
                    isLoading = false,
                    error = null,
                    skip = startSkip + it.limit,
                    endReached = mediaResponse.data.size < it.limit
                )
            }
        } catch (e: HttpException) {
            handleHttpException(e)
        } catch (e: IOException) {
            handleException(R.string.error_network_album_detail, e)
        } catch (e: Exception) {
            handleException(R.string.error_unexpected_album_detail, e)
        }
    }

    fun uploadMedias(albumId: Int, uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            uiState.update { it.copy(isUploading = true) }

            try {
                val parts = buildMultipartPartsFromUris(
                    context = appContext,
                    uris = uris,
                    partName = "file"
                )
                if (parts.isEmpty()) {
                    uiState.update { it.copy(isUploading = false) }
                    return@launch
                }

                uiState.update {
                    it.copy(
                        isUploading = true,
                        uploadCurrent = 0,
                        uploadTotal = parts.size
                    )
                }

                parts.forEachIndexed { index, part ->
                    uiState.update { it.copy(uploadCurrent = index + 1) }
                    val result = uploadMedia(albumId, part)
                    if (result == null && uiState.value.authError) {
                        return@forEachIndexed
                    } else if (result?.data?.uploadError == true) {
                        Log.d(TAG, result.data.message)
                    }
                }

                if (!uiState.value.authError) {
                    loadAlbumDetail(albumId = albumId, refresh = true)
                }
            } finally {
                uiState.update { it.copy(isUploading = false, uploadCurrent = 0, uploadTotal = 0) }
            }
        }
    }

    private suspend fun uploadMedia(albumId: Int, file: MultipartBody.Part): MediaUploadResponse? {
        try {
            return apiRepository.uploadAlbumMedia(albumId, file)
        } catch (e: HttpException) {
            handleHttpException(e)
            return null
        } catch (e: IOException) {
            handleException(R.string.error_network_album_detail, e)
            return null
        } catch (e: Exception) {
            handleException(R.string.error_unexpected_album_detail, e)
            return null
        }
    }

    private fun handleHttpException(e: HttpException) {
        uiState.update {
            if (e.code() == 401) {
                Log.d(TAG, "Error 401: Authentication error: " + e.message())
                it.copy(
                    medias = emptyList(),
                    error = R.string.error_authentication,
                    isLoading = false,
                    authError = true
                )
            } else {
                Log.d(TAG, e.message())
                it.copy(
                    error = R.string.error_unexpected_album_detail,
                    isLoading = false
                )
            }
        }
    }

    private fun handleException(@StringRes message: Int, e: Exception) {
        Log.e(TAG, e.message.toString())
        uiState.update {
            it.copy(
                error = message,
                isLoading = false
            )
        }
    }

    companion object {
        private const val TAG = "AlbumDetailViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as RieGalgoApplication)

                val rieGalgoRepository = application.container.apiRepository
                val userPreferencesRepository = application.container.userPreferencesRepository

                AlbumDetailViewModel(
                    appContext = application.applicationContext,
                    apiRepository = rieGalgoRepository,
                    userPreferencesRepository = userPreferencesRepository
                )
            }
        }
    }
}