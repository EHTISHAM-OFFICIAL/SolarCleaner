package com.solarcleaner.app.data.remote

import android.net.Network
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.MachineStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNames
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/** A failure with a message that is safe to show to the user. */
class Esp32Exception(message: String) : Exception(message)

/**
 * Matches the real firmware, which sends capitalised keys:
 * {"connected":true,"Machine":"IDLE","Motor":"STOPPED","Pump":false,"LeftLimit":false,"RightLimit":false}
 * The lowercase names from the original brief are accepted too.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
private data class StatusDto(
    val connected: Boolean,
    @JsonNames("Motor") val motor: String,
    @JsonNames("Pump") val pump: Boolean,
    @JsonNames("LeftLimit") val leftLimit: Boolean,
    @JsonNames("RightLimit") val rightLimit: Boolean,
    @JsonNames("Machine") val machine: String,
)

/** Reply to a POST command: {"success":true, ...same fields as status...}. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
private data class CommandDto(
    val success: Boolean = false,
    val connected: Boolean? = null,
    @JsonNames("Motor") val motor: String? = null,
    @JsonNames("Pump") val pump: Boolean? = null,
    @JsonNames("LeftLimit") val leftLimit: Boolean? = null,
    @JsonNames("RightLimit") val rightLimit: Boolean? = null,
    @JsonNames("Machine") val machine: String? = null,
)

/** Accepted command: HTTP code plus the machine state the ESP32 reported in its reply. */
data class CommandAck(val code: Int, val status: MachineStatus?)

private val esp32Json = Json { ignoreUnknownKeys = true }

internal fun parseStatusJson(text: String): MachineStatus {
    if (text.isBlank()) throw Esp32Exception("ESP32 sent an empty response.")
    val d = esp32Json.decodeFromString<StatusDto>(text)
    return MachineStatus(d.connected, d.motor, d.pump, d.leftLimit, d.rightLimit, d.machine)
}

/** A command only counts as confirmed when the ESP32 explicitly answers success:true. */
internal fun parseAckJson(text: String, code: Int): CommandAck {
    if (text.isBlank()) throw Esp32Exception("ESP32 accepted the request but sent no confirmation.")
    val d = esp32Json.decodeFromString<CommandDto>(text)
    if (!d.success) throw Esp32Exception("ESP32 did not confirm the command (success was not true).")
    val status = if (d.connected != null && d.motor != null && d.pump != null &&
        d.leftLimit != null && d.rightLimit != null && d.machine != null
    ) MachineStatus(d.connected, d.motor, d.pump, d.leftLimit, d.rightLimit, d.machine) else null
    return CommandAck(code, status)
}

/**
 * Talks to the existing ESP32 API. POST commands are sent with an EMPTY body because the
 * project brief defines no request body. (To be re-checked against the real firmware.)
 */
class Esp32Client(private val networkBinder: NetworkBinder) {
    private val json = Json { ignoreUnknownKeys = true }

    private val baseClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .writeTimeout(3, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private var cachedNetwork: Network? = null
    private var cachedClient: OkHttpClient? = null

    @Synchronized
    private fun clientFor(network: Network): OkHttpClient {
        val existing = cachedClient
        if (existing != null && network == cachedNetwork) return existing
        val created = baseClient.newBuilder()
            .socketFactory(network.socketFactory)
            .connectionPool(ConnectionPool(1, 20, TimeUnit.SECONDS))
            .build()
        cachedNetwork = network
        cachedClient = created
        return created
    }

    suspend fun fetchStatus(host: String): Result<MachineStatus> =
        execute(host, "/api/status", post = false) { response ->
            parseStatusJson(response.body?.string().orEmpty())
        }

    /** Succeeds only for HTTP 2xx AND a body with "success":true. */
    suspend fun send(host: String, command: Command): Result<CommandAck> =
        execute(host, command.path, post = true) { response ->
            parseAckJson(response.body?.string().orEmpty(), response.code)
        }

    private suspend fun <T> execute(
        host: String,
        path: String,
        post: Boolean,
        parse: (Response) -> T,
    ): Result<T> = withContext(Dispatchers.IO) {
        val network = networkBinder.currentNetwork()
            ?: return@withContext Result.failure<T>(
                Esp32Exception("Phone is not connected to Wi-Fi. Join the SolarCleaner_ESP32 network first.")
            )
        val url = "http://$host$path".toHttpUrlOrNull()
            ?: return@withContext Result.failure<T>(Esp32Exception("Invalid ESP32 address: $host"))
        val builder = Request.Builder().url(url)
        val request = if (post) builder.post(ByteArray(0).toRequestBody(null)).build() else builder.get().build()
        try {
            clientFor(network).newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw Esp32Exception("ESP32 returned HTTP ${response.code}.")
                Result.success(parse(response))
            }
        } catch (e: Esp32Exception) {
            Result.failure<T>(e)
        } catch (e: SerializationException) {
            Result.failure<T>(Esp32Exception("Invalid response. This does not look like the Solar Cleaner ESP32."))
        } catch (e: SocketTimeoutException) {
            Result.failure<T>(Esp32Exception("ESP32 did not respond in time."))
        } catch (e: ConnectException) {
            Result.failure<T>(Esp32Exception("Cannot reach the ESP32 at $host. Check you are joined to SolarCleaner_ESP32."))
        } catch (e: IOException) {
            Result.failure<T>(Esp32Exception("Network error: ${e.message ?: "unknown"}"))
        }
    }
}
