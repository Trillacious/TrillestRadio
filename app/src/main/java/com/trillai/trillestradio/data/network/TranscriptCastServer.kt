package com.trillai.trillestradio.data.network

import com.trillai.trillestradio.data.model.TranscriptCastState
import com.trillai.trillestradio.data.model.TranscriptSegment
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A tiny read-only HTTP server for casting transcripts to a browser on the same LAN.
 * It deliberately has no cloud dependency and binds to all interfaces, not loopback only.
 */
class TranscriptCastServer {
    @Volatile
    var state: TranscriptCastState = TranscriptCastState()
        private set

    @Volatile
    private var transcripts: List<TranscriptSegment> = emptyList()

    private val listeners = CopyOnWriteArrayList<(TranscriptCastState) -> Unit>()
    private val serverSockets = Collections.synchronizedList(mutableListOf<ServerSocket>())
    @Volatile
    private var acceptThread: Thread? = null

    fun addListener(listener: (TranscriptCastState) -> Unit): () -> Unit {
        listeners += listener
        listener(state)
        return { listeners -= listener }
    }

    fun updateTranscripts(value: List<TranscriptSegment>) {
        transcripts = value.toList()
    }

    fun start() {
        if (serverSockets.isNotEmpty()) return
        try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress("0.0.0.0", 0), 50)
            serverSockets += socket
            val host = lanIpv4Address()
            val url = host?.let { "http://$it:${socket.localPort}/" }.orEmpty()
            updateState(
                TranscriptCastState(
                    isRunning = true,
                    url = url,
                    port = socket.localPort,
                    error = if (host == null) "No non-loopback IPv4 address was found on this device." else null,
                ),
            )
            acceptThread = Thread({ acceptLoop(socket) }, "TrillestTranscriptCast").apply {
                isDaemon = true
                start()
            }
        } catch (error: Exception) {
            serverSockets.forEach { socket ->
                try {
                    socket.close()
                } catch (_: IOException) {
                    // The socket may already have been closed by the accept loop.
                }
            }
            serverSockets.clear()
            updateState(
                TranscriptCastState(
                    error = error.localizedMessage ?: "Unable to start the local transcript server.",
                ),
            )
        }
    }

    fun stop() {
        serverSockets.forEach { socket ->
            try {
                socket.close()
            } catch (_: IOException) {
                // Closing an already-closed server socket is harmless during teardown.
            }
        }
        serverSockets.clear()
        acceptThread = null
        updateState(TranscriptCastState())
    }

    private fun acceptLoop(serverSocket: ServerSocket) {
        while (!serverSocket.isClosed) {
            try {
                val client = serverSocket.accept()
                Thread({ handleClient(client) }, "TrillestCastClient").apply {
                    isDaemon = true
                    start()
                }
            } catch (_: IOException) {
                if (!serverSocket.isClosed) continue
                break
            } catch (_: Exception) {
                if (serverSocket.isClosed) break
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            try {
                socket.soTimeout = 5_000
                val reader = BufferedReader(
                    InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII),
                )
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) {
                    writeResponse(socket, 400, "Bad request", "text/plain; charset=utf-8")
                    return
                }
                // Consume headers so clients can reuse or close the connection cleanly.
                while (true) {
                    val header = reader.readLine() ?: break
                    if (header.isBlank()) break
                    if (header.length > 8_192) {
                        writeResponse(socket, 431, "Headers too large", "text/plain; charset=utf-8")
                        return
                    }
                }
                if (parts[0] != "GET") {
                    writeResponse(socket, 405, "Method not allowed", "text/plain; charset=utf-8")
                    return
                }
                when (parts[1].substringBefore('?')) {
                    "/", "/index.html" -> writeResponse(
                        socket,
                        200,
                        browserHtml,
                        "text/html; charset=utf-8",
                    )
                    "/api/transcripts" -> writeResponse(
                        socket,
                        200,
                        transcriptsJson(),
                        "application/json; charset=utf-8",
                    )
                    "/api/health" -> writeResponse(
                        socket,
                        200,
                        "{\"status\":\"ok\",\"transcriptCount\":${transcripts.size}}",
                        "application/json; charset=utf-8",
                    )
                    else -> writeResponse(socket, 404, "Not found", "text/plain; charset=utf-8")
                }
            } catch (_: IOException) {
                // A browser disconnecting is normal for a small LAN casting server.
            }
        }
    }

    private fun writeResponse(socket: Socket, status: Int, body: String, contentType: String) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val reason = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            431 -> "Request Header Fields Too Large"
            else -> "Error"
        }
        val headers = "HTTP/1.1 $status $reason\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "X-Content-Type-Options: nosniff\r\n" +
            "Connection: close\r\n\r\n"
        socket.getOutputStream().apply {
            write(headers.toByteArray(StandardCharsets.US_ASCII))
            write(bytes)
            flush()
        }
    }

    private fun transcriptsJson(): String {
        val current = transcripts
        return current.joinToString(prefix = "[", postfix = "]") { segment ->
            listOf(
                jsonField("id", segment.id),
                jsonField("feedName", segment.feedName),
                jsonField("text", segment.text),
                jsonField("plainEnglishSummary", segment.plainEnglishSummary),
                jsonField("decodedTermsSummary", segment.decodedTermsSummary),
                jsonField("resolvedLocationLabel", segment.resolvedLocationLabel),
                jsonField("possibleMatchedAddress", segment.possibleMatchedAddress),
                jsonField("matterId", segment.matterId),
                jsonField("matterTitle", segment.matterTitle),
                jsonField("matterNotes", segment.matterNotes),
                jsonField("originalText", segment.originalText),
                "\"timestampMs\":${segment.timestampMs}",
                "\"matterTranscriptCount\":${segment.matterTranscriptCount}",
            ).joinToString(prefix = "{", postfix = "}")
        }
    }

    private fun jsonField(name: String, value: String?): String =
        "${jsonString(name)}:${if (value == null) "null" else jsonString(value)}"

    private fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char.code < 0x20) {
                    append("\\u")
                    append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }

    private fun updateState(value: TranscriptCastState) {
        if (state == value) return
        state = value
        listeners.forEach { listener ->
            try {
                listener(value)
            } catch (_: Exception) {
                // A disconnected UI listener must not stop the cast server or other listeners.
            }
        }
    }

    private fun lanIpv4Address(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .filter { address ->
                address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress
            }
            .map { it.hostAddress }
            .firstOrNull()
    }.getOrNull()

    private val browserHtml = """
        <!doctype html>
        <html lang="en">
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <title>Trill Neighborhood Informer · Live transcription</title>
        <style>
        :root { color-scheme: dark; --transcript-size: 24px; }
        * { box-sizing: border-box; }
        body { margin: 0; background: #050a12; color: #eef6ff; font-family: system-ui, sans-serif; }
        body.windowed { max-width: 960px; margin: 0 auto; border-left: 1px solid #17324a; border-right: 1px solid #17324a; }
        header { position: sticky; top: 0; z-index: 2; padding: 16px; background: #08111eeb; border-bottom: 1px solid #17324a; }
        h1 { margin: 0 0 6px; font-size: 20px; letter-spacing: .08em; color: #65d9ff; }
        p { margin: 5px 0; color: #a9bacb; line-height: 1.4; }
        .controls { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
        button { min-height: 44px; padding: 8px 12px; border: 1px solid #28718e; border-radius: 8px; background: #102b3d; color: #eef6ff; font: inherit; cursor: pointer; }
        button:hover { background: #174158; }
        main { padding: 14px; display: grid; gap: 12px; }
        article { padding: 14px; border: 1px solid #17324a; border-radius: 12px; background: #0c1725; }
        .transcript { margin: 0; color: #fff; font-size: var(--transcript-size); line-height: 1.35; font-weight: 650; overflow-wrap: anywhere; }
        .meta { margin-top: 8px; color: #65d9ff; font-size: 13px; }
        details { margin-top: 10px; color: #c4d2df; }
        summary { cursor: pointer; color: #9fb4c7; min-height: 36px; }
        .empty { padding: 28px 8px; text-align: center; color: #a9bacb; }
        #status { color: #8fe3b0; }
        </style>
        </head>
        <body>
        <header>
        <h1>TRILL NEIGHBORHOOD INFORMER · LIVE TRANSCRIPTION</h1>
        <p id="status">Connecting to this device…</p>
        <p>Transcription appears first. Expand a card for summaries, location, original text, and matter notes.</p>
        <div class="controls">
        <button id="fullscreen" type="button">Full screen</button>
        <button id="windowed" type="button">Windowed layout</button>
        <button id="smaller" type="button" aria-label="Decrease transcript text">A−</button>
        <button id="larger" type="button" aria-label="Increase transcript text">A+</button>
        </div>
        </header>
        <main id="transcripts"><div class="empty">Waiting for transcription…</div></main>
        <script>
        (function () {
          var root = document.documentElement;
          var lastPayload = '';
          var size = 24;
          function textElement(tag, className, value) {
            var element = document.createElement(tag);
            if (className) element.className = className;
            element.textContent = value || '';
            return element;
          }
          function detail(label, value) {
            if (!value) return null;
            var details = document.createElement('details');
            var summary = textElement('summary', '', label);
            details.appendChild(summary);
            details.appendChild(textElement('p', '', value));
            return details;
          }
          function render(items) {
            var main = document.getElementById('transcripts');
            main.textContent = '';
            if (!items.length) {
              main.appendChild(textElement('div', 'empty', 'No transcripts yet. Tune a scanner feed in the Android app.'));
              return;
            }
            items.slice().reverse().forEach(function (item) {
              var card = document.createElement('article');
              card.appendChild(textElement('p', 'transcript', item.text));
              var date = new Date(item.timestampMs).toLocaleString();
              card.appendChild(textElement('div', 'meta', item.feedName + ' · ' + date));
              [
                detail('Plain-English summary', item.plainEnglishSummary),
                detail('Decoded terms', item.decodedTermsSummary),
                detail('Location' + (item.possibleMatchedAddress ? ' · possible match: ' + item.possibleMatchedAddress : ''), item.resolvedLocationLabel),
                detail('Original ASR text', item.originalText),
                detail('Matter' + (item.matterTitle ? ': ' + item.matterTitle : ''), item.matterNotes || (item.matterId ? 'Related transmission group ' + item.matterId : '')),
              ].forEach(function (element) { if (element) card.appendChild(element); });
              main.appendChild(card);
            });
          }
          function poll() {
            fetch('/api/transcripts', { cache: 'no-store' })
              .then(function (response) {
                if (!response.ok) throw new Error('Transcript server returned ' + response.status);
                return response.text();
              })
              .then(function (payload) {
                document.getElementById('status').textContent = 'Live · updated ' + new Date().toLocaleTimeString();
                if (payload !== lastPayload) {
                  lastPayload = payload;
                  render(JSON.parse(payload));
                }
              })
              .catch(function (error) {
                document.getElementById('status').textContent = error.message + ' · reconnecting…';
              });
          }
          document.getElementById('fullscreen').addEventListener('click', function () {
            if (document.fullscreenElement) document.exitFullscreen();
            else if (document.documentElement.requestFullscreen) document.documentElement.requestFullscreen();
          });
          document.getElementById('windowed').addEventListener('click', function () {
            document.body.classList.toggle('windowed');
          });
          function changeSize(amount) {
            size = Math.max(16, Math.min(64, size + amount));
            root.style.setProperty('--transcript-size', size + 'px');
          }
          document.getElementById('smaller').addEventListener('click', function () { changeSize(-2); });
          document.getElementById('larger').addEventListener('click', function () { changeSize(2); });
          poll();
          window.setInterval(poll, 2000);
        }());
        </script>
        </body>
        </html>
    """.trimIndent()
}
