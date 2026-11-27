package cl.duoc.m.data.remote

import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MpazApiService {
    @GET("api/works")
    suspend fun works(): List<RemoteWorkDto>

    @GET("api/works/{id}")
    suspend fun work(@Path("id") id: Long): RemoteWorkDto

    @POST("api/works")
    suspend fun createWork(@Body work: RemoteWorkDto): RemoteWorkDto

    @PUT("api/works/{id}")
    suspend fun updateWork(@Path("id") id: Long, @Body work: RemoteWorkDto): RemoteWorkDto

    @DELETE("api/works/{id}")
    suspend fun deleteWork(@Path("id") id: Long): Response<Unit>

    @GET("api/submissions")
    suspend fun submissions(@Query("workId") workId: Long): List<SubmissionDto>

    @POST("api/submissions")
    suspend fun createSubmission(@Body submission: SubmissionDto): SubmissionDto

    @PUT("api/submissions/{id}")
    suspend fun updateSubmission(@Path("id") id: Long, @Body submission: SubmissionDto): SubmissionDto

    @GET("api/health")
    suspend fun health(): Map<String, String>

    @Multipart
    @POST("api/photos")
    suspend fun uploadPhoto(
        @Part("studentId") studentId: RequestBody,
        @Part file: MultipartBody.Part
    ): PhotoResponseDto
}
