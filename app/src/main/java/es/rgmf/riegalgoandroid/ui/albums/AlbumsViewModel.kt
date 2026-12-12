package es.rgmf.riegalgoandroid.ui.albums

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
import es.rgmf.riegalgoandroid.model.Album
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val isLoading: Boolean = false,
    @StringRes val error: Int? = null,
    val authError: Boolean = false
)

class AlbumsViewModel(
    private val apiRepository: ApiRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    var uiState = MutableStateFlow(AlbumsUiState())

    init {
        verifyTokenAndFetchAlbums()
    }

    private fun verifyTokenAndFetchAlbums() {
        viewModelScope.launch {
            val token = userPreferencesRepository.token.firstOrNull()
            if (token.isNullOrEmpty()) {
                Log.d(TAG, "Token is null or empty")
                uiState.update {
                    it.copy(
                        albums = emptyList(),
                        error = R.string.error_token,
                        isLoading = false,
                        authError = true
                    )
                }
            } else {
                uiState.update { it.copy(error = null, isLoading = true) }
                fetchAlbums()
            }
        }
    }

    fun fetchAlbums() {
        viewModelScope.launch {
            uiState.update { it.copy(error = null, isLoading = true) }
            try {
                val albumsResponse = apiRepository.getAlbums()
                val albums = albumsResponse.data

                uiState.update {
                    it.copy(
                        albums = albums,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: HttpException) {
                handleHttpException(e)
            } catch (e: IOException) {
                handleException(R.string.error_network_albums, e)
            } catch (e: Exception) {
                handleException(R.string.error_unexpected_albums, e)
            }
        }
    }

    private fun handleHttpException(e: HttpException) {
        uiState.update {
            if (e.code() == 401) {
                Log.d(TAG, "Error 401: Authentication error: " + e.message())
                it.copy(
                    albums = emptyList(),
                    error = R.string.error_authentication,
                    isLoading = false,
                    authError = true
                )
            } else {
                Log.d(TAG, e.message())
                it.copy(
                    error = R.string.error_unexpected_ephemeris,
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
        private const val TAG = "AlbumsViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as RieGalgoApplication)

                val rieGalgoRepository = application.container.apiRepository
                val userPreferencesRepository = application.container.userPreferencesRepository

                AlbumsViewModel(
                    apiRepository = rieGalgoRepository,
                    userPreferencesRepository = userPreferencesRepository
                )
            }
        }
    }
}