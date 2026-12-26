package com.music.bitchord.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.music.bitchord.BuildConfig
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetAddress
import java.net.UnknownHostException
import java.security.MessageDigest

/**
 * BitChord ships as a sideloaded APK off GitHub Releases rather than through
 * a store, so there's nothing to push an update notice on its own — this
 * polls the repo's "latest release" once per launch and compares its tag
 * against the running build.
 *
 * The update itself is also handled here: the release's `.apk` asset is
 * downloaded into the app's cache and handed to the system package installer,
 * so the whole round trip stays inside the app instead of bouncing out to a
 * browser.
 */
object AppUpdateChecker {

    data class UpdateInfo(
        val version: String,
        val releaseUrl: String,
        val apkUrl: String?,
        /** SHA-256 GitHub published for the asset, without the `sha256:` prefix. */
        val apkSha256: String? = null,
        val apkSize: Long? = null,
        /** The release's own Markdown body, shown as this update's "what's new". */
        val notes: String?,
        /** Audiomix: real screenshots attached to the release, in order. */
        val pictures: List<String> = emptyList(),
        /** GitHub API asset link. Works when github.com itself does not resolve. */
        val apkFallbackUrl: String? = null,
    )

    internal data class UpdateAsset(
        val name: String,
        val url: String,
        val sha256: String?,
        val size: Long?,
        val apiUrl: String? = null,
    )

    private const val CACHE_SUBDIR = "updates"

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/Jamell-V/BitChord/releases/latest"

    private const val ALL_RELEASES_URL =
        "https://api.github.com/repos/Jamell-V/BitChord/releases?per_page=60"

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Resolves GitHub hosts through the system DNS first, then falls back to
     * DNS-over-HTTPS when the carrier DNS cannot answer (for example, when
     * github.com is blocked or temporarily unresolvable on a mobile network).
     */
    private val updateDns = Dns { hostname ->
        try {
            Dns.SYSTEM.lookup(hostname)
        } catch (e: UnknownHostException) {
            resolveViaDoh(hostname).ifEmpty { throw e }
        }
    }

    private val dohEndpoints = listOf(
        "https://cloudflare-dns.com/dns-query?type=A&name=",
        "https://dns.google/resolve?type=A&name=",
    )

    private fun resolveViaDoh(hostname: String): List<InetAddress> {
        for (base in dohEndpoints) {
            val addresses = runCatching {
                val req = Request.Builder()
                    .url(base + hostname)
                    .header("Accept", "application/dns-json")
                    .build()
                Http.transportClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val root = json.parseToJsonElement(response.body?.string().orEmpty()) as? JsonObject
                        ?: return@use emptyList()
                    if (root["Status"]?.jsonPrimitive?.contentOrNull != "0") return@use emptyList()
                    root["Answer"]?.jsonArray?.mapNotNull { element ->
                        val answer = element as? JsonObject ?: return@mapNotNull null
                        val type = answer["type"]?.jsonPrimitive?.contentOrNull
                        val data = answer["data"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                        if (type != "1") return@mapNotNull null
                        runCatching { InetAddress.getByName(data) }.getOrNull()
                    }.orEmpty()
                }
            }.getOrDefault(emptyList())
            if (addresses.isNotEmpty()) return addresses
        }
        return emptyList()
    }

    private val updateClient: OkHttpClient by lazy {
        Http.transportClient.newBuilder().dns(updateDns).build()
    }

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available = _available.asStateFlow()

    /** Where this update's APK download currently stands, for the dialog's progress row. */
    sealed interface DownloadState {
        data object Idle : DownloadState
        data class Downloading(val fraction: Float) : DownloadState
        data class Ready(val file: File) : DownloadState
        data class Failed(val message: String) : DownloadState
    }

    /** The version whose card was closed on Home; it stays closed until a newer one. */
    val dismissed = MutableStateFlow<String?>(null)

    private fun store(context: Context) = context.getSharedPreferences("audiomix_update", Context.MODE_PRIVATE)

    fun loadDismissed(context: Context) {
        if (dismissed.value == null) dismissed.value = store(context).getString("dismissed", null)
    }

    fun dismiss(context: Context, version: String?) {
        dismissed.value = version
        store(context).edit().putString("dismissed", version).apply()
    }

    private val work = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)

    /** One tap on the Home card: fetch the update, then hand it to Android to install. */
    fun update(context: Context) {
        val app = context.applicationContext
        when (val state = _download.value) {
            is DownloadState.Downloading -> return
            is DownloadState.Ready -> installApk(app, state.file)
            else -> work.launch {
                downloadApk(app)
                (_download.value as? DownloadState.Ready)?.let { installApk(app, it.file) }
            }
        }
    }

    /**
     * What changed in every release after [since] up to this one, newest first, as
     * the releases' own bullet lines. Null when GitHub can't be reached.
     */
    suspend fun changesSince(since: String?): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url("https://api.github.com/repos/Jamell-V/BitChord/releases?per_page=15").build()
            val body = updateClient.newCall(request).execute().use { if (it.isSuccessful) it.body?.string() else null }
                ?: return@runCatching null
            val here = BuildConfig.VERSION_NAME
            json.parseToJsonElement(body).jsonArray.mapNotNull { it as? JsonObject }
                .filter { release ->
                    val v = release["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v") ?: return@filter false
                    !isNewer(v, here) && (if (since == null) !isNewer(here, v) else isNewer(v, since))
                }
                .flatMap { release ->
                    // "[shot 2]" at a line's end means that release's second picture.
                    val pictures = pictureUrls(release)
                    release["body"]?.jsonPrimitive?.contentOrNull.orEmpty().lines().map { line ->
                        line.replace(Regex("\\[shot (\\d)]")) { mark ->
                            pictures.firstOrNull { "/shot-${mark.groupValues[1]}." in it }?.let { "[pic $it]" } ?: mark.value
                        }
                    }
                }
                .filter { it.trim().startsWith("- ") }
                .joinToString("\n")
        }.getOrNull()
    }

    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download = _download.asStateFlow()

    /** Set from the UI thread when the user cancels; polled between network reads. */
    @Volatile
    private var downloadCancelled = false

    suspend fun check() = withContext(Dispatchers.IO) {
        runCatching {
            // The pictures are of the app itself, not of an update offer popping over it.
            if (ShotMode.request != null) return@runCatching
            val request = Request.Builder().url(ALL_RELEASES_URL).build()
            val body = updateClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            } ?: return@runCatching checkWithoutApi()
            // Audiomix: the version right after this one, so that none is ever skipped.
            val release = (json.parseToJsonElement(body) as? kotlinx.serialization.json.JsonArray ?: return@runCatching)
                .mapNotNull { it as? JsonObject }
                .filter { next ->
                    val v = next["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v")
                    v != null && isNewer(v, BuildConfig.VERSION_NAME) &&
                        next["draft"]?.jsonPrimitive?.contentOrNull != "true" &&
                        next["assets"]?.jsonArray?.isNotEmpty() == true
                }
                .reduceOrNull { first, next ->
                    val a = first["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().removePrefix("v")
                    val b = next["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().removePrefix("v")
                    if (isNewer(a, b)) next else first
                } ?: return@runCatching
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
            val url = release["html_url"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
            val asset = selectUpdateApk(release, Build.SUPPORTED_ABIS.toList(), BuildConfig.UPDATE_APK_PREFIX)
            val notes = release["body"]?.jsonPrimitive?.contentOrNull
            val latest = tag.removePrefix("v")
            if (isNewer(latest, BuildConfig.VERSION_NAME)) {
                _available.value = UpdateInfo(
                    version = latest,
                    releaseUrl = url,
                    apkUrl = asset?.url,
                    apkSha256 = asset?.sha256,
                    apkSize = asset?.size,
                    notes = notes,
                    pictures = pictureUrls(release),
                    apkFallbackUrl = asset?.apiUrl,
                )
            }
        }
    }

    /**
     * Audiomix: GitHub's API allows only 60 questions an hour from one phone, and
     * the app asks each time it comes back to the screen. When it says no, ask
     * the plain releases page instead: it redirects to the newest tag, and the
     * file names never change, so the update can still be offered.
     */
    private fun checkWithoutApi() {
        val client = updateClient.newBuilder().followRedirects(false).followSslRedirects(false).build()
        val req = Request.Builder().url("https://github.com/Jamell-V/BitChord/releases/latest").build()
        val build = BuildConfig.VERSION_NAME.substringAfterLast('.').toIntOrNull()
        val following = build?.let { "v" + BuildConfig.VERSION_NAME.substringBeforeLast('.') + "." + (it + 1) }
        val there = following != null && client.newCall(
            Request.Builder().head().url("https://github.com/Jamell-V/BitChord/releases/download/$following/Audiomix-app.apk").build(),
        ).execute().use { it.code in 300..399 }
        val tag = if (there) following!! else {
            val location = client.newCall(req).execute().use { it.header("Location") } ?: return
            location.substringAfterLast("/tag/", "").takeIf { it.startsWith("v") } ?: return
        }
        val latest = tag.removePrefix("v")
        if (!isNewer(latest, BuildConfig.VERSION_NAME)) return
        val base = "https://github.com/Jamell-V/BitChord/releases/download/$tag/"
        val file = if (Build.SUPPORTED_ABIS.contains("arm64-v8a")) "Audiomix-app_arm64-v8a.apk" else "Audiomix-app.apk"
        _available.value = UpdateInfo(
            version = latest,
            releaseUrl = "https://github.com/Jamell-V/BitChord/releases/tag/$tag",
            apkUrl = base + file,
            notes = "A new version of Audiomix is ready.",
        )
    }

    /** The release's `shot-N.jpg` / `.png` assets. */
    private fun pictureUrls(release: JsonObject): List<String> =
        release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.mapNotNull { asset ->
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                if (name.startsWith("shot-") && (name.endsWith(".jpg") || name.endsWith(".png"))) name to url else null
            }
            .orEmpty()
            .sortedBy { it.first }
            .map { it.second }

    /**
     * Wipes any APK left over from a previous run. Called once at cold start
     * so a downloaded update is only ever "Install Now" for the session that
     * downloaded it — the next launch starts clean rather than trying to work
     * out whether a leftover file is still good.
     */
    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        File(context.cacheDir, CACHE_SUBDIR).listFiles()?.forEach { it.delete() }
    }

    /**
     * One release carries the phone app and the TV app, each as a universal
     * APK plus per-ABI splits:
     *
     *     BitChord-v1.8.apk     BitChord-v1.8_arm64-v8a.apk     ...
     *     BitChordTV-v1.8.apk   BitChordTV-v1.8_arm64-v8a.apk   ...
     *
     * so this app's APKs are the ones named with its own
     * [BuildConfig.UPDATE_APK_PREFIX] — "BitChord-" never matches a TV file,
     * since the prefix ends at the hyphen. The universal build (no `_ABI`
     * suffix) is taken first, as it installs anywhere; failing that, the split
     * for this device's ABI. A release with neither leaves
     * [UpdateInfo.apkUrl] null and the UI falls back to opening the releases
     * page.
     */
    /**
     * Pick this device's APK: its own ABI split first, then the universal file.
     * Every asset's published digest and size travel with it so the download
     * can be verified before the installer sees it.
     */
    internal fun selectUpdateApk(
        release: JsonObject,
        supportedAbis: List<String>,
        prefix: String,
    ): UpdateAsset? {
        val apks = release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.mapNotNull { asset ->
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val apiUrl = asset["url"]?.jsonPrimitive?.contentOrNull
                val ours = name.startsWith(prefix, ignoreCase = true) &&
                    name.endsWith(".apk", ignoreCase = true) &&
                    asset["state"]?.jsonPrimitive?.contentOrNull == "uploaded"
                if (!ours) return@mapNotNull null
                val digest = asset["digest"]?.jsonPrimitive?.contentOrNull
                    ?.removePrefix("sha256:")
                    ?.takeIf { it.length == 64 }
                val size = asset["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                UpdateAsset(name, url, digest, size, apiUrl)
            }
            .orEmpty()

        supportedAbis.forEach { abi ->
            apks.firstOrNull { it.name.substringBeforeLast('.').endsWith("_$abi", ignoreCase = true) }
                ?.let { return it }
        }
        return apks.firstOrNull { asset ->
            asset.name.substringBeforeLast('.').substringAfter(prefix).none { it == '_' }
        }
    }

    /**
     * Streams the current update's APK into the app cache, reporting progress
     * through [download]. A finished file survives a cancelled dialog: until
     * the state is reset, "Install Now" comes straight back without a second
     * download.
     */
    suspend fun downloadApk(context: Context): Unit = withContext(Dispatchers.IO) {
        val info = _available.value ?: return@withContext
        val url = info.apkUrl ?: return@withContext
        downloadCancelled = false
        _download.value = DownloadState.Downloading(0f)

        runCatching {
            val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
            // Drop anything left over from an earlier attempt.
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, "bitchord-${info.version}.apk")

            // Try the normal release link first, then GitHub's API asset link.
            // The API link avoids github.com and goes straight to the download
            // CDN, so it still works when only github.com fails to resolve.
            val candidates = buildList {
                add(url to false)
                info.apkFallbackUrl?.takeIf { it != url }?.let { add(it to true) }
            }
            var lastError: Throwable? = null
            var readTotal = 0L
            var actual = ""
            // Audiomix: six parts of the file at once; the single stream below is the fallback.
            val whole = info.apkSize?.takeIf { downloadInParts(url, target, it) }
            if (downloadCancelled) {
                target.delete()
                _download.value = DownloadState.Idle
                return@withContext
            }
            if (whole != null) {
                readTotal = target.length()
                val digest = MessageDigest.getInstance("SHA-256")
                target.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        digest.update(buffer, 0, read)
                    }
                }
                actual = digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
            } else for ((candidate, viaApi) in candidates) {
                var attempt = 0
                while (attempt < 2) {
                    attempt++
                    target.delete()
                    val digest = MessageDigest.getInstance("SHA-256")
                    readTotal = 0L
                    val request = Request.Builder().url(candidate)
                        .apply { if (viaApi) header("Accept", "application/octet-stream") }
                        .build()
                    try {
                        updateClient.newCall(request).execute().use { response ->
                            check(response.isSuccessful) { "Download failed: HTTP ${response.code}" }
                            val body = response.body ?: error("Empty download body")
                            val total = body.contentLength().takeIf { it > 0 }

                            body.byteStream().use { input ->
                                target.outputStream().use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    while (true) {
                                        if (downloadCancelled) {
                                            target.delete()
                                            _download.value = DownloadState.Idle
                                            return@withContext
                                        }
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        digest.update(buffer, 0, read)
                                        readTotal += read
                                        total?.let {
                                            _download.value =
                                                DownloadState.Downloading((readTotal.toFloat() / it).coerceIn(0f, 1f))
                                        }
                                    }
                                }
                            }
                        }
                        actual = digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
                        lastError = null
                        break
                    } catch (e: java.io.IOException) {
                        lastError = e
                        if (attempt < 2 && !downloadCancelled) delay(600)
                    }
                }
                if (lastError == null) break
            }
            if (lastError != null) throw lastError!!
            val expectedSize = info.apkSize
            val failure = when {
                expectedSize != null && readTotal != expectedSize -> "Downloaded APK size does not match the release"
                info.apkSha256 != null && !info.apkSha256.equals(actual, ignoreCase = true) ->
                    "Downloaded APK failed its SHA-256 check"
                else -> null
            }
            if (failure != null) {
                // Never leave a file that failed verification where a later
                // install could pick it up.
                target.delete()
                error(failure)
            }
            _download.value = DownloadState.Ready(target)
        }.onFailure { error ->
            _download.value = if (downloadCancelled) {
                DownloadState.Idle
            } else {
                DownloadState.Failed(friendlyDownloadError(error))
            }
        }
    }

    /** [url] into [target] as byte ranges side by side. False, with nothing kept, if any part fails. */
    private suspend fun downloadInParts(url: String, target: File, total: Long): Boolean = runCatching {
        val done = java.util.concurrent.atomic.AtomicLong()
        val part = total / DOWNLOAD_PARTS + 1
        java.io.RandomAccessFile(target, "rw").use { it.setLength(total) }
        kotlinx.coroutines.coroutineScope {
            (0 until DOWNLOAD_PARTS).map { index ->
                launch {
                    val start = index * part
                    val end = minOf(start + part, total) - 1
                    val request = Request.Builder().url(url).header("Range", "bytes=$start-$end").build()
                    updateClient.newCall(request).execute().use { response ->
                        check(response.code == 206) { "No ranges: HTTP ${response.code}" }
                        java.io.RandomAccessFile(target, "rw").use { out ->
                            out.seek(start)
                            val input = response.body!!.byteStream()
                            val buffer = ByteArray(64 * 1024)
                            var got = 0L
                            while (true) {
                                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                                check(!downloadCancelled)
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                got += read
                                _download.value = DownloadState.Downloading((done.addAndGet(read.toLong()).toFloat() / total).coerceIn(0f, 1f))
                            }
                            check(got == end - start + 1)
                        }
                    }
                }
            }
        }
        true
    }.getOrElse {
        target.delete()
        false
    }

    private const val DOWNLOAD_PARTS = 6

    /** Turns a raw DNS error into something the user can act on. */
    private fun friendlyDownloadError(error: Throwable): String {
        val message = error.message ?: "Download failed"
        return if (error is UnknownHostException || message.contains("Unable to resolve host", ignoreCase = true)) {
            "Cannot reach GitHub. Check your internet connection or switch network, then try again."
        } else {
            message
        }
    }

    /** Stops an in-flight download; the next read loop sees this and bails. */
    fun cancelDownload() {
        downloadCancelled = true
    }

    /** Back to square one after a failure, so the dialog offers Download again. */
    fun resetDownload() {
        _download.value = DownloadState.Idle
    }

    /**
     * Hands a downloaded APK to the system installer.
     *
     * Sideloaded apps need the user's blessing per app ("install unknown apps");
     * without it the installer intent silently does nothing on most ROMs, so
     * the user is sent to that one switch first and taps Install again after.
     * Some TV builds have no such settings screen; there the installer is
     * launched anyway and shows its own "not allowed" prompt with a way in.
     */
    fun installApk(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            if (opened) return
        }
        // Digest and size are checked before this point; also refuse an APK
        // that is a different package, which would otherwise hand the user a
        // silent failed install after a 100 MB download.
        //
        // Reported through the download state, never thrown: both the phone
        // and TV dialogs call this straight from a click handler, so an
        // exception here would crash the app (e.g. a dev build offered the
        // release package).
        val archive = runCatching { context.packageManager.getPackageArchiveInfo(file.absolutePath, 0) }.getOrNull()
        if (!isExpectedPackage(archive?.packageName, context.packageName)) {
            file.delete()
            _download.value = DownloadState.Failed("Downloaded APK is not ${context.packageName}")
            return
        }
        // Android's own self-update session, as Prism does it; the plain installer screen if that fails.
        val app = context.applicationContext
        kotlin.concurrent.thread(name = "update-install") {
            runCatching { startSession(app, file) }.onFailure {
                android.os.Handler(android.os.Looper.getMainLooper()).post { openInstaller(app, file) }
            }
        }
    }

    private fun startSession(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        // An earlier attempt that never finished goes: never two at once.
        runCatching { installer.mySessions.filter { it.appPackageName == context.packageName }.forEach { installer.abandonSession(it.sessionId) } }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
            // Once Audiomix has installed itself, later updates need no confirm screen (Android 12+).
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("Audiomix.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val callback = PendingIntent.getBroadcast(context, id, Intent(context, InstallResultReceiver::class.java), flags)
            session.commit(callback.intentSender)
        }
    }

    private fun openInstaller(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(
            Intent(Intent.ACTION_INSTALL_PACKAGE)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                .putExtra(Intent.EXTRA_RETURN_RESULT, true)
                .addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK,
                ),
        )
    }

    /** Whether a downloaded APK's package is the one installed; an unreadable archive is not. */
    internal fun isExpectedPackage(archivePackage: String?, ownPackage: String): Boolean =
        archivePackage != null && archivePackage == ownPackage

    /** A version split into its numeric dotted parts and whether it carries a "-suffix" (e.g. "-beta2"). */
    private data class ParsedVersion(val parts: List<Int>, val isPreRelease: Boolean)

    private fun parseVersion(raw: String): ParsedVersion {
        val dash = raw.indexOf('-')
        val base = if (dash >= 0) raw.substring(0, dash) else raw
        return ParsedVersion(base.split(".").map { it.toIntOrNull() ?: 0 }, dash >= 0)
    }

    /**
     * Numeric, dot-separated comparison — "1.10" outranks "1.9" — with one
     * extra rule: a "-betaN" build (see the debug build type's
     * `versionNameSuffix` in app/build.gradle.kts) is treated as older than a
     * plain release of the same numbers, since the beta by definition predates
     * the tag it was testing toward. Without this, a beta and the release it
     * matches compare equal and testers never get nudged onto the real build.
     */
    private fun isNewer(latest: String, current: String): Boolean {
        val l = parseVersion(latest)
        val c = parseVersion(current)
        for (i in 0 until maxOf(l.parts.size, c.parts.size)) {
            val a = l.parts.getOrElse(i) { 0 }
            val b = c.parts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return c.isPreRelease && !l.isPreRelease
    }
}
