package es.rgmf.riegalgoandroid.network

import es.rgmf.riegalgoandroid.model.AlbumsResponse
import es.rgmf.riegalgoandroid.model.MediaResponse
import es.rgmf.riegalgoandroid.model.MediaUploadResponse
import es.rgmf.riegalgoandroid.model.Token
import es.rgmf.riegalgoandroid.model.UserResponse
import okhttp3.MultipartBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/login/")
    @FormUrlEncoded
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Token

    @GET("users/me/")
    suspend fun getUser(): UserResponse

    @GET("medias/ephemeris/")
    suspend fun getEphemeris(
        @Query("skip") skip: Int,
        @Query("limit") limit: Int
    ): MediaResponse

    @GET("albums/")
    suspend fun getAlbums(): AlbumsResponse

    @GET("albums/{id}/medias/")
    suspend fun getAlbumDetail(
        @Path("id") id: Int,
        @Query("skip") skip: Int,
        @Query("limit") limit: Int
    ): MediaResponse

    @Multipart
    @POST("albums/{id}/medias/")
    suspend fun uploadAlbumMedia(
        @Path("id") albumId: Int,
        @Part file: MultipartBody.Part
    ): MediaUploadResponse
}