package com.music.bitchord.vpn

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.URL
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

enum class VpnStatus { OFF, SEARCHING, CONNECTING, ON, ERROR }

data class VpnState(
    val status: VpnStatus = VpnStatus.OFF,
    val message: String = "Off",
    val server: String = "",
    val latencyMs: Int = 0,
    val mbps: Float = 0f,
    val tested: Int = 0,
    val working: Int = 0,
)

/**
 * Audiomix's own VPN. It runs the open-source Xray core inside the app on a local port and sends
 * only the app's own traffic through it (songs, covers, lyrics, searches). Servers come from public
 * lists on GitHub; the fastest one that works right now is chosen each time.
 */
object AudiomixVpn {
    const val PORT = 10808

    /** Public, community-run lists on GitHub that refresh every hour or so. */
    private val SOURCES = listOf(
        "https://raw.githubusercontent.com/barry-far/V2ray-Config/main/Splitted-By-Protocol/trojan.txt",
        "https://raw.githubusercontent.com/barry-far/V2ray-Config/main/Splitted-By-Protocol/vless.txt",
        "https://raw.githubusercontent.com/barry-far/V2ray-Config/main/Splitted-By-Protocol/vmess.txt",
        "https://raw.githubusercontent.com/barry-far/V2ray-Config/main/Splitted-By-Protocol/ss.txt",
        "https://raw.githubusercontent.com/Danialsamadi/v2go/main/AllConfigsSub.txt",
        "https://raw.githubusercontent.com/mahdibland/V2RayAggregator/master/sub/sub_merge.txt",
    )
    private const val TEST_URL = "https://www.gstatic.com/generate_204"
    private const val SPEED_URL = "https://speed.cloudflare.com/__down?bytes=1500000"

    private val _state = MutableStateFlow(VpnState())
    val state = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var controller: CoreController? = null
    private var envReady = false

    @Volatile private var routing = false
    private var selectorInstalled = false

    private val handler = object : CoreCallbackHandler {
        override fun onEmitStatus(p0: Long, p1: String?): Long = 0
        override fun shutdown(): Long = 0
        override fun startup(): Long = 0
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("audiomix_vpn", Context.MODE_PRIVATE)

    fun restore(ctx: Context) {
        if (prefs(ctx).getBoolean("on", false)) connect(ctx)
    }

    fun connect(ctx: Context) {
        val app = ctx.applicationContext
        job?.cancel()
        prefs(app).edit().putBoolean("on", true).apply()
        job = scope.launch { run(app) }
    }

    fun disconnect(ctx: Context) {
        val app = ctx.applicationContext
        job?.cancel()
        prefs(app).edit().putBoolean("on", false).apply()
        scope.launch {
            routing = false
            stopCore()
            _state.value = VpnState()
        }
    }

    private fun ensureEnv(ctx: Context) {
        if (envReady) return
        Libv2ray.initCoreEnv(ctx.filesDir.absolutePath, "audiomix")
        envReady = true
    }

    private fun installSelector() {
        if (selectorInstalled) return
        selectorInstalled = true
        val previous = ProxySelector.getDefault()
        val viaVpn = listOf(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", PORT)))
        ProxySelector.setDefault(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> {
                val host = uri?.host
                if (!routing || host == null || isLocal(host)) {
                    return previous?.select(uri) ?: listOf(Proxy.NO_PROXY)
                }
                return viaVpn
            }

            override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
                previous?.connectFailed(uri, sa, ioe)
            }
        })
    }

    private fun isLocal(h: String): Boolean =
        h == "localhost" || h.startsWith("127.") || h.startsWith("10.") || h.startsWith("192.168.") ||
            h.endsWith(".local") || Regex("^172\\.(1[6-9]|2\\d|3[01])\\..*").matches(h)

    private fun stopCore() {
        runCatching { controller?.stopLoop() }
        controller = null
    }

    private suspend fun run(ctx: Context) {
        try {
            ensureEnv(ctx)
            installSelector()
            routing = false
            stopCore()
            var failures = 0
            while (scope.isActive) {
                val ok = connectBest(ctx)
                if (!ok) {
                    _state.value = VpnState(VpnStatus.ERROR, lastFailure.ifEmpty { "No server worked" } + ". Trying again soon…")
                    delay(15_000)
                    continue
                }
                // Watch the connection; search again if it stops working.
                failures = 0
                while (scope.isActive) {
                    delay(20_000)
                    val speed = speedTest()
                    if (speed == null) {
                        failures++
                        if (failures >= 2) break
                    } else {
                        failures = 0
                        _state.value = _state.value.copy(mbps = speed)
                    }
                }
                routing = false
                stopCore()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            routing = false
            _state.value = VpnState(VpnStatus.ERROR, "VPN stopped: ${e.message ?: "unknown error"}")
        }
    }

    private suspend fun connectBest(ctx: Context): Boolean {
        _state.value = VpnState(VpnStatus.SEARCHING, "Looking for the fastest server…")
        val candidates = ArrayList<VpnServer>()
        prefs(ctx).getString("last", null)?.let { VpnLinks.parse(it) }?.let { candidates += it }
        val fetched = fetchServers()
        if (fetched.isEmpty() && candidates.isEmpty()) {
            lastFailure = "Couldn’t download the server lists. Check your internet."
            return false
        }
        candidates += fetched

        val results = ConcurrentLinkedQueue<Pair<VpnServer, Long>>()
        val tested = AtomicInteger(0)
        val firstError = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val errors = java.util.concurrent.ConcurrentHashMap<String, Int>()
        val loadable = ConcurrentLinkedQueue<VpnServer>()
        var unresolved = 0
        val gate = Semaphore(24)
        val jobs = candidates.map { raw ->
            scope.async {
                gate.withPermit {
                    // The core cannot look up names on its own on Android, so the address is looked up here.
                    val server = resolved(raw)
                    if (server == null) {
                        unresolved++
                    } else {
                        val ms = withTimeoutOrNull(9_000) {
                            try {
                                Libv2ray.measureOutboundDelay(VpnLinks.config(server, 0), TEST_URL)
                            } catch (e: Throwable) {
                                val m = (e.message ?: e.javaClass.simpleName).substringAfterLast("> ").take(110)
                                errors.merge(m, 1, Int::plus)
                                firstError.compareAndSet(null, m)
                                if (!m.contains("config", ignoreCase = true) && !m.contains("prohibited", ignoreCase = true)) loadable.add(server)
                                null
                            }
                        }
                        if (ms != null && ms > 0) results.add(server to ms)
                    }
                    val n = tested.incrementAndGet()
                    _state.value = _state.value.copy(tested = n, working = results.size)
                }
            }
        }
        // Wait for everything, but stop early once a few servers have answered.
        val began = System.currentTimeMillis()
        while (jobs.any { it.isActive }) {
            val waited = System.currentTimeMillis() - began
            if (waited > 70_000) break
            // Any server that works will do: go as soon as one has answered.
            if (results.size >= 1 && waited > 2_500) break
            delay(300)
        }
        jobs.forEach { it.cancel() }
        var ranked = results.sortedBy { it.second }.take(5)
        // Nothing answered the quick test: try a few that at least loaded, by really connecting.
        if (ranked.isEmpty() && loadable.isNotEmpty()) ranked = loadable.take(8).map { it to 0L }
        var startError: String? = null
        for ((server, ms) in ranked) {
            _state.value = VpnState(VpnStatus.CONNECTING, "Connecting…", server.name.ifEmpty { server.host }, ms.toInt())
            stopCore()
            val c = Libv2ray.newCoreController(handler)
            try {
                c.startLoop(VpnLinks.config(server, PORT), 0)
            } catch (e: Throwable) {
                startError = e.message ?: e.javaClass.simpleName
                continue
            }
            controller = c
            delay(800)
            val speed = speedTest()
            if (speed != null) {
                routing = true
                prefs(ctx).edit().putString("last", server.link).apply()
                _state.value = VpnState(VpnStatus.ON, "Connected", server.name.ifEmpty { server.host }, ms.toInt(), speed)
                return true
            }
            stopCore()
        }
        lastFailure = when {
            ranked.isNotEmpty() -> "${ranked.size} servers answered but no data came through" + (startError?.let { " ($it)" } ?: "")
            errors.isNotEmpty() -> "Tested ${tested.get()} of ${candidates.size} servers, none answered. Most common: " + errors.entries.sortedByDescending { it.value }.take(2).joinToString(" | ") { "${it.value}\u00D7 ${it.key}" }
            unresolved > 0 && results.isEmpty() -> "Tested ${tested.get()} servers, none answered ($unresolved had no address)"
            else -> "Tested ${tested.get()} servers, none answered"
        }
        return false
    }

    @Volatile private var lastFailure = ""

    private fun plainVless(server: VpnServer): Boolean =
        server.outbound.optString("protocol") == "vless" &&
            server.outbound.optJSONObject("streamSettings")?.optString("security").let { it.isNullOrEmpty() || it == "none" }

    private fun resolved(server: VpnServer): VpnServer? {
        val h = server.host
        if (h.isEmpty()) return null
        // The core refuses VLESS with no encryption at all on a public address.
        if (server.outbound.optString("protocol") == "vless" &&
            server.outbound.optJSONObject("streamSettings")?.optString("security").let { it.isNullOrEmpty() || it == "none" }
        ) return null
        if (h.contains(':') || Regex("^[0-9.]+$").matches(h)) return server
        val ip = runCatching {
            InetAddress.getAllByName(h).firstOrNull { it is Inet4Address }?.hostAddress
        }.getOrNull() ?: return null
        return VpnLinks.withAddress(server, ip)
    }

    private fun fetchServers(): List<VpnServer> {
        val lines = ArrayList<String>()
        val jobs = SOURCES.map { url ->
            scope.async {
                runCatching {
                    val c = URL(url).openConnection(Proxy.NO_PROXY) as HttpURLConnection
                    c.connectTimeout = 12_000
                    c.readTimeout = 20_000
                    val text = c.inputStream.bufferedReader().use { it.readText() }
                    var ls = text.lines()
                    if (ls.none { it.contains("://") }) {
                        val decoded = runCatching { String(android.util.Base64.decode(text.trim(), android.util.Base64.DEFAULT)) }.getOrDefault("")
                        ls = decoded.lines()
                    }
                    ls.filter { it.startsWith("vless://") || it.startsWith("vmess://") || it.startsWith("trojan://") || it.startsWith("ss://") }
                }.getOrDefault(emptyList())
            }
        }
        kotlinx.coroutines.runBlocking { withTimeoutOrNull(30_000) { jobs.forEach { lines += it.await() } } }
        return lines.shuffled()
            .asSequence()
            .mapNotNull { VpnLinks.parse(it) }
            .filter { !plainVless(it) }
            .distinctBy { it.host }
            .sortedBy { if (it.link.contains(":443") || it.link.contains(":8443")) 0 else 1 }
            .take(150)
            .toList()
    }

    /** Megabits per second through the VPN, or null if nothing came back. */
    private fun speedTest(): Float? = speedOnce(SPEED_URL) ?: speedOnce("https://speed.cloudflare.com/__down?bytes=300000")

    private fun speedOnce(url: String): Float? = runCatching {
        val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", PORT))
        val c = URL(url).openConnection(proxy) as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 10_000
        val start = System.nanoTime()
        var total = 0L
        c.inputStream.use { s ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                total += n
            }
        }
        val secs = (System.nanoTime() - start) / 1e9f
        if (total < 50_000 || secs <= 0f) null else total * 8f / secs / 1e6f
    }.getOrNull()
}
