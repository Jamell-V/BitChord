package com.music.bitchord.vpn

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder

/** One server taken from a public list, turned into an Xray outbound. */
data class VpnServer(val link: String, val name: String, val host: String, val outbound: JSONObject)

/** Reads vless://, vmess://, trojan:// and ss:// links into Xray outbounds. Anything it can't use gives null. */
object VpnLinks {
    fun parse(raw: String): VpnServer? = try {
        val link = raw.trim()
        when {
            link.startsWith("vmess://") -> vmess(link)
            link.startsWith("vless://") -> vless(link)
            link.startsWith("trojan://") -> trojan(link)
            link.startsWith("ss://") -> shadowsocks(link)
            else -> null
        }
    } catch (_: Throwable) {
        null
    }

    /** The whole config for a running proxy on 127.0.0.1:[port]; no inbound at all when [port] is 0 (speed test). */
    fun config(server: VpnServer, port: Int): String {
        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "none"))
        val inbounds = JSONArray()
        if (port > 0) {
            inbounds.put(
                JSONObject()
                    .put("tag", "socks")
                    .put("listen", "127.0.0.1")
                    .put("port", port)
                    .put("protocol", "socks")
                    .put("settings", JSONObject().put("auth", "noauth").put("udp", true))
                    .put("sniffing", JSONObject().put("enabled", true).put("destOverride", JSONArray().put("http").put("tls"))),
            )
        }
        root.put("inbounds", inbounds)
        root.put(
            "outbounds",
            JSONArray()
                .put(server.outbound)
                .put(JSONObject().put("protocol", "freedom").put("tag", "direct")),
        )
        root.put("dns", JSONObject().put("servers", JSONArray().put("1.1.1.1").put("8.8.8.8")))
        return root.toString()
    }

    /** The same server with its address swapped for [ip] (the name stays in the TLS/Host settings). */
    fun withAddress(server: VpnServer, ip: String): VpnServer {
        val out = JSONObject(server.outbound.toString())
        val settings = out.getJSONObject("settings")
        val list = settings.optJSONArray("vnext") ?: settings.optJSONArray("servers")
        list?.getJSONObject(0)?.put("address", ip)
        return server.copy(outbound = out)
    }

    private fun dec(s: String?): String = if (s == null) "" else URLDecoder.decode(s, "UTF-8")

    private fun b64(s: String): String {
        val clean = s.trim().replace('-', '+').replace('_', '/')
        return String(Base64.decode(clean + "=".repeat((4 - clean.length % 4) % 4), Base64.DEFAULT))
    }

    private fun query(uri: URI): Map<String, String> =
        (uri.rawQuery ?: "").split("&").filter { it.contains("=") }.associate {
            val i = it.indexOf('=')
            it.substring(0, i) to dec(it.substring(i + 1))
        }

    private fun stream(net: String, security: String, q: Map<String, String>, host: String): JSONObject? {
        val network = when (net) {
            "", "tcp" -> "tcp"
            "ws" -> "ws"
            "grpc" -> "grpc"
            "httpupgrade" -> "httpupgrade"
            else -> return null
        }
        val s = JSONObject().put("network", network)
        val sni = q["sni"].orEmpty().ifEmpty { q["host"].orEmpty() }.ifEmpty { host }
        when (security) {
            "tls" -> {
                s.put("security", "tls")
                val tls = JSONObject().put("serverName", sni).put("allowInsecure", true)
                q["fp"]?.takeIf { it.isNotEmpty() }?.let { tls.put("fingerprint", it) }
                q["alpn"]?.takeIf { it.isNotEmpty() }?.let { a ->
                    tls.put("alpn", JSONArray().also { arr -> a.split(",").forEach { arr.put(it) } })
                }
                s.put("tlsSettings", tls)
            }
            "reality" -> {
                s.put("security", "reality")
                s.put(
                    "realitySettings",
                    JSONObject()
                        .put("serverName", sni)
                        .put("fingerprint", q["fp"].orEmpty().ifEmpty { "chrome" })
                        .put("publicKey", q["pbk"].orEmpty())
                        .put("shortId", q["sid"].orEmpty())
                        .put("spiderX", q["spx"].orEmpty()),
                )
            }
            else -> s.put("security", "none")
        }
        when (network) {
            "ws" -> s.put(
                "wsSettings",
                JSONObject().put("path", q["path"].orEmpty().ifEmpty { "/" })
                    .put("headers", JSONObject().put("Host", q["host"].orEmpty().ifEmpty { sni })),
            )
            "httpupgrade" -> s.put(
                "httpupgradeSettings",
                JSONObject().put("path", q["path"].orEmpty().ifEmpty { "/" }).put("host", q["host"].orEmpty().ifEmpty { sni }),
            )
            "grpc" -> s.put("grpcSettings", JSONObject().put("serviceName", q["serviceName"].orEmpty()))
        }
        return s
    }

    private fun vless(link: String): VpnServer? {
        val uri = URI(link.substringBefore('#'))
        val q = query(uri)
        val st = stream(q["type"].orEmpty(), q["security"].orEmpty(), q, uri.host) ?: return null
        val user = JSONObject().put("id", uri.userInfo).put("encryption", "none")
        q["flow"]?.takeIf { it.isNotEmpty() }?.let { user.put("flow", it) }
        val out = JSONObject().put("tag", "proxy").put("protocol", "vless")
            .put(
                "settings",
                JSONObject().put(
                    "vnext",
                    JSONArray().put(JSONObject().put("address", uri.host).put("port", uri.port).put("users", JSONArray().put(user))),
                ),
            ).put("streamSettings", st)
        return VpnServer(link, dec(link.substringAfter('#', "")), uri.host, out)
    }

    private fun trojan(link: String): VpnServer? {
        val uri = URI(link.substringBefore('#'))
        val q = query(uri)
        val st = stream(q["type"].orEmpty(), q["security"].orEmpty().ifEmpty { "tls" }, q, uri.host) ?: return null
        val out = JSONObject().put("tag", "proxy").put("protocol", "trojan")
            .put(
                "settings",
                JSONObject().put(
                    "servers",
                    JSONArray().put(JSONObject().put("address", uri.host).put("port", uri.port).put("password", dec(uri.userInfo))),
                ),
            ).put("streamSettings", st)
        return VpnServer(link, dec(link.substringAfter('#', "")), uri.host, out)
    }

    private fun vmess(link: String): VpnServer? {
        val j = JSONObject(b64(link.removePrefix("vmess://")))
        val host = j.optString("add")
        val q = mapOf(
            "host" to j.optString("host"),
            "path" to j.optString("path"),
            "sni" to j.optString("sni"),
            "fp" to j.optString("fp"),
            "alpn" to j.optString("alpn"),
            "serviceName" to j.optString("path"),
        )
        val st = stream(j.optString("net"), if (j.optString("tls") == "tls") "tls" else "none", q, host) ?: return null
        val user = JSONObject().put("id", j.optString("id")).put("alterId", j.optString("aid", "0").toIntOrNull() ?: 0)
            .put("security", j.optString("scy").ifEmpty { "auto" })
        val out = JSONObject().put("tag", "proxy").put("protocol", "vmess")
            .put(
                "settings",
                JSONObject().put(
                    "vnext",
                    JSONArray().put(
                        JSONObject().put("address", host).put("port", j.optString("port").toInt()).put("users", JSONArray().put(user)),
                    ),
                ),
            ).put("streamSettings", st)
        return VpnServer(link, j.optString("ps"), host, out)
    }

    private fun shadowsocks(link: String): VpnServer? {
        if (link.contains("plugin=")) return null
        val name = dec(link.substringAfter('#', ""))
        val body = link.removePrefix("ss://").substringBefore('#').substringBefore('?')
        val method: String
        val password: String
        val host: String
        val port: Int
        if (body.contains('@')) {
            val cred = body.substringBeforeLast('@')
            val decoded = if (cred.contains(':')) cred else b64(cred)
            method = decoded.substringBefore(':')
            password = decoded.substringAfter(':')
            val hp = body.substringAfterLast('@')
            host = hp.substringBeforeLast(':')
            port = hp.substringAfterLast(':').toInt()
        } else {
            val decoded = b64(body)
            method = decoded.substringBefore(':')
            password = decoded.substringAfter(':').substringBeforeLast('@')
            val hp = decoded.substringAfterLast('@')
            host = hp.substringBeforeLast(':')
            port = hp.substringAfterLast(':').toInt()
        }
        val out = JSONObject().put("tag", "proxy").put("protocol", "shadowsocks")
            .put(
                "settings",
                JSONObject().put(
                    "servers",
                    JSONArray().put(JSONObject().put("address", host).put("port", port).put("method", method).put("password", password)),
                ),
            )
        return VpnServer(link, name, host, out)
    }
}
