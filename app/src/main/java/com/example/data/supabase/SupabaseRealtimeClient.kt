package com.example.data.supabase

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class RealtimeTableEvent(
    val table: String,
    val eventType: String,
)

/**
 * Lightweight Supabase Realtime v2 WebSocket subscriber built on existing OkHttp.
 * Subscribes to Postgres changes on direct_messages, orders, and shipments.
 * Gracefully disconnects/falls back to polling when unconfigured or offline.
 */
class SupabaseRealtimeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build(),
) {
    private val _events = MutableSharedFlow<RealtimeTableEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<RealtimeTableEvent> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _connected.asStateFlow()

    private var webSocket: WebSocket? = null
    private var heartbeatTimer: Timer? = null
    private val refCounter = AtomicInteger(1)

    fun connect(accessToken: String?) {
        if (!SupabaseConfig.isConfigured || accessToken.isNullOrBlank()) {
            disconnect()
            return
        }
        disconnect()
        val wsBase = SupabaseConfig.baseUrl
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        val wsUrl = "$wsBase/realtime/v1/websocket?apikey=${SupabaseConfig.anonKey}&vsn=1.0.0"
        val request = Request.Builder().url(wsUrl).build()

        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connected.value = true
                joinRealtimeChannel(webSocket, accessToken)
                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val msg = JSONObject(text)
                    val event = msg.optString("event")
                    if (event == "postgres_changes") {
                        val payload = msg.optJSONObject("payload") ?: return@runCatching
                        val data = payload.optJSONObject("data") ?: return@runCatching
                        val table = data.optString("table")
                        val type = data.optString("type", "UPDATE")
                        if (table.isNotBlank()) {
                            _events.tryEmit(RealtimeTableEvent(table = table, eventType = type))
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connected.value = false
                stopHeartbeat()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connected.value = false
                stopHeartbeat()
            }
        })
    }

    private fun joinRealtimeChannel(ws: WebSocket, accessToken: String) {
        val tables = listOf("direct_messages", "orders", "shipments", "escrow_disputes")
        val changesArray = JSONArray().apply {
            tables.forEach { table ->
                put(JSONObject().apply {
                    put("event", "*")
                    put("schema", "public")
                    put("table", table)
                })
            }
        }
        val joinPayload = JSONObject().apply {
            put("topic", "realtime:fellah-live")
            put("event", "phx_join")
            put("payload", JSONObject().apply {
                put("config", JSONObject().apply {
                    put("broadcast", JSONObject().put("self", false))
                    put("postgres_changes", changesArray)
                })
                put("access_token", accessToken)
            })
            put("ref", refCounter.getAndIncrement().toString())
        }
        ws.send(joinPayload.toString())
    }

    private fun startHeartbeat(ws: WebSocket) {
        stopHeartbeat()
        heartbeatTimer = Timer("supabase-rt-hb", true).apply {
            scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    val hb = JSONObject().apply {
                        put("topic", "phoenix")
                        put("event", "heartbeat")
                        put("payload", JSONObject())
                        put("ref", refCounter.getAndIncrement().toString())
                    }
                    runCatching { ws.send(hb.toString()) }
                }
            }, 25_000L, 25_000L)
        }
    }

    private fun stopHeartbeat() {
        heartbeatTimer?.cancel()
        heartbeatTimer = null
    }

    fun disconnect() {
        stopHeartbeat()
        runCatching { webSocket?.close(1000, "client_disconnect") }
        webSocket = null
        _connected.value = false
    }
}
