package com.example.mtsaol.data.remote

import com.google.gson.JsonParseException
import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(
        val message: String,
        val code: Int? = null,
        val errorBody: String? = null,
    ) : NetworkResult<Nothing>()
}

suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): NetworkResult<T> {
    return try {
        val response = apiCall()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                NetworkResult.Success(body)
            } else {
                NetworkResult.Error(
                    message = "Empty response body",
                    code = response.code(),
                )
            }
        } else {
            NetworkResult.Error(
                message = "HTTP ${response.code()}: ${response.message()}",
                code = response.code(),
                errorBody = response.errorBody()?.string(),
            )
        }
    } catch (e: HttpException) {
        NetworkResult.Error(
            message = "HTTP ${e.code()}: ${e.message()}",
            code = e.code(),
            errorBody = e.response()?.errorBody()?.string(),
        )
    } catch (e: SocketTimeoutException) {
        NetworkResult.Error(message = "Request timed out. Please try again.")
    } catch (e: UnknownHostException) {
        NetworkResult.Error(message = "No internet connection or unreachable server.")
    } catch (e: ConnectException) {
        NetworkResult.Error(message = "Unable to connect to server.")
    } catch (e: JsonSyntaxException) {
        NetworkResult.Error(message = "Invalid JSON response format.")
    } catch (e: JsonParseException) {
        NetworkResult.Error(message = "Failed to parse server response.")
    } catch (e: IOException) {
        NetworkResult.Error(message = "Network error: ${e.localizedMessage ?: "Unknown I/O error"}")
    }
}
