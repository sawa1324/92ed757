package ru.yukischool.app.integration

import java.time.LocalDate

/**
 * Stable boundary between the app and any authorized school diary provider.
 *
 * The Android app must never contain regional OAuth client secrets. An authorized
 * server-side connector is responsible for talking to the regional information
 * system and exposing a narrowly scoped, user-authorized API to Yuki School.
 */
data class HomeworkRecord(
    val providerId: String,
    val title: String,
    val subject: String,
    val dueDate: LocalDate?,
    val description: String?,
    val attachmentIds: List<String> = emptyList(),
    val updatedAtEpochMillis: Long
)

data class HomeworkQuery(
    val from: LocalDate,
    val to: LocalDate
)

data class DiarySyncResult(
    val records: List<HomeworkRecord>,
    val syncedAtEpochMillis: Long,
    val nextCursor: String? = null
)

sealed interface DiaryConnectionState {
    data object NotConfigured : DiaryConnectionState
    data object NeedsAuthorization : DiaryConnectionState
    data object Connected : DiaryConnectionState
    data class Failed(val reason: String) : DiaryConnectionState
}

/**
 * Implementations must be backed by an officially authorized integration.
 * Do not implement this by replaying the Gosuslugi app's private requests,
 * extracting its session, or storing the user's Gosuslugi password.
 */
interface SchoolDiaryProvider {
    val providerName: String
    suspend fun connectionState(): DiaryConnectionState
    suspend fun fetchHomework(query: HomeworkQuery): DiarySyncResult
}

/**
 * Future backend contract for Yuki School's server-side integration.
 *
 * The backend, not this Android client, owns any regional-system OAuth
 * client_credentials secret. No real endpoint is configured until an operator
 * grants Yuki School access and supplies the documented integration details.
 */
object DiaryBackendContract {
    const val HOMEWORK_PATH = "/v1/integrations/school-diary/homework"
    const val CONNECTION_PATH = "/v1/integrations/school-diary/status"
    const val AUTHORIZATION_PATH = "/v1/integrations/school-diary/authorize"
}
