package com.professor360.app.core.network

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class UiResult<out T> {
    data object Loading : UiResult<Nothing>()
    data class Success<T>(val data: T) : UiResult<T>()
    data class Error(
        val message: String,
        val isOffline: Boolean = false,
        val isAccessDenied: Boolean = false,
        val isSessionExpired: Boolean = false
    ) : UiResult<Nothing>()
}

suspend fun <T> safeApiCall(block: suspend () -> T): UiResult<T> {
    return try {
        UiResult.Success(block())
    } catch (e: UnknownHostException) {
        UiResult.Error("No internet connection. Please check Wi-Fi or mobile data.", isOffline = true)
    } catch (e: SocketTimeoutException) {
        UiResult.Error("Connection timed out. Please try again.", isOffline = true)
    } catch (e: IOException) {
        UiResult.Error("Network error. Unable to reach Professor360 servers.", isOffline = true)
    } catch (e: HttpException) {
        val code = e.code()
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
        val extractedMsg = extractServerMessage(body)
        when (code) {
            401 -> UiResult.Error(extractedMsg.ifBlank { "Session expired. Please sign in again." }, isSessionExpired = true)
            403 -> UiResult.Error(extractedMsg.ifBlank { "Access denied. You do not have permission for this action." }, isAccessDenied = true)
            404 -> UiResult.Error(extractedMsg.ifBlank { "Requested record was not found." })
            else -> UiResult.Error(extractedMsg.ifBlank { "Server error ($code). Please try again." })
        }
    } catch (e: Exception) {
        UiResult.Error(e.message ?: "An unexpected error occurred.")
    }
}

private fun extractServerMessage(raw: String): String {
    if (raw.isBlank()) return ""
    val patterns = listOf(
        Regex("\"detail\"\\s*:\\s*\"([^\"]+)\""),
        Regex("\"message\"\\s*:\\s*\"([^\"]+)\""),
        Regex("\"error\"\\s*:\\s*\"([^\"]+)\"")
    )
    for (p in patterns) {
        val match = p.find(raw)
        if (match != null) return match.groupValues[1]
    }
    return raw.take(180)
}
