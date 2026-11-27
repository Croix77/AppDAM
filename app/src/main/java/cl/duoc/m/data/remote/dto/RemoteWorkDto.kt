package cl.duoc.m.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RemoteWorkDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("teacherId") val teacherId: Long,
    @SerializedName("course") val course: String,
    @SerializedName("subject") val subject: String,
    @SerializedName("title") val title: String,
    @SerializedName("instructions") val instructions: String,
    @SerializedName("dueDate") val dueDate: String,
    @SerializedName("etiqueta") val etiqueta: String = "",
    @SerializedName("canSubmit") val canSubmit: Boolean = false,
    @SerializedName("submissionBlockReason") val submissionBlockReason: String? = null
)

data class SubmissionDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("workId") val workId: Long,
    @SerializedName("studentId") val studentId: Long,
    @SerializedName("response") val response: String,
    @SerializedName("submittedAt") val submittedAt: String = "",
    @SerializedName("gradeTenths") val gradeTenths: Int? = null,
    @SerializedName("feedback") val feedback: String = "",
    @SerializedName("published") val published: Boolean = false
)

data class ExternalPostDto(
    @SerializedName("userId") val userId: Int = 0,
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String = "",
    @SerializedName("body") val body: String = ""
)

data class PhotoResponseDto(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("studentId") val studentId: Long = 0,
    @SerializedName("fileName") val fileName: String = "",
    @SerializedName("uploadedAt") val uploadedAt: String = ""
)
