package es.rgmf.riegalgoandroid.data

import es.rgmf.riegalgoandroid.model.AlbumsResponse
import es.rgmf.riegalgoandroid.model.MediaResponse
import es.rgmf.riegalgoandroid.model.MediaUploadResponse
import es.rgmf.riegalgoandroid.model.Token
import es.rgmf.riegalgoandroid.model.UserResponse
import es.rgmf.riegalgoandroid.network.ApiService
import okhttp3.MultipartBody

/**
 * Repository that fetch media list from RIE Galgo API.
 */
interface ApiRepository {
    suspend fun login(username: String, password: String): Token
    suspend fun getUser(): UserResponse
    suspend fun getEphemeris(skip: Int, limit: Int): MediaResponse
    suspend fun getAlbums(): AlbumsResponse
    suspend fun getAlbumDetail(id: Int, skip: Int, limit: Int): MediaResponse
    suspend fun uploadAlbumMedia(albumId: Int, file: MultipartBody.Part): MediaUploadResponse
}

/**
 * Network Implementation of Repository that fetch ephemeris medias from RIE Galgo API.
 */
class NetworkApiRepository(
    private val apiService: ApiService
) : ApiRepository {
    override suspend fun login(username: String, password: String): Token = apiService.login(username, password)
    override suspend fun getUser(): UserResponse = apiService.getUser()
    override suspend fun getEphemeris(skip: Int, limit: Int): MediaResponse = apiService.getEphemeris(skip, limit)
    override suspend fun getAlbums(): AlbumsResponse = apiService.getAlbums()
    override suspend fun getAlbumDetail(id: Int, skip: Int, limit: Int) = apiService.getAlbumDetail(id, skip, limit)
    override suspend fun uploadAlbumMedia(albumId: Int, file: MultipartBody.Part) = apiService.uploadAlbumMedia(albumId, file)
}