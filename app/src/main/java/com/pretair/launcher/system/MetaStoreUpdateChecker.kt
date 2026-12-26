package com.pretair.launcher.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.pretair.launcher.data.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class MetaStoreAppUpdate(
    val packageName: String,
    val storeAppId: String,
    val latestVersionName: String,
    val latestVersionCode: Long
)

@Serializable
private data class OculusDbSearchItem(
    @SerialName("id") val id: String = "",
    @SerialName("packageName") val packageName: String = ""
)

@Serializable
private data class OculusDbConnectedResponse(
    @SerialName("versions") val versions: List<OculusDbVersionItem> = emptyList()
)

@Serializable
private data class OculusDbVersionItem(
    @SerialName("version") val version: String = "",
    @SerialName("versionCode") val versionCode: Long = 0L,
    @SerialName("binary_release_channels") val channels: OculusDbChannelWrapper? = null
)

@Serializable
private data class OculusDbChannelWrapper(
    @SerialName("nodes") val nodes: List<OculusDbChannelNode> = emptyList()
)

@Serializable
private data class OculusDbChannelNode(
    @SerialName("channel_name") val channelName: String = ""
)

class MetaStoreUpdateChecker(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, MetaStoreAppUpdate>()
    private val checkedPackages = ConcurrentHashMap.newKeySet<String>()
    private val semaphore = Semaphore(4)

    suspend fun checkUpdatesForApps(
        apps: List<InstalledApp>,
        onStoreIconDownloaded: ((String) -> Unit)? = null
    ): Map<String, MetaStoreAppUpdate> = withContext(Dispatchers.IO) {
        val metaApps = apps.filter { it.isMetaStoreApp && !it.isSystemProcess && it.versionCode > 0L }
        if (metaApps.isEmpty()) return@withContext emptyMap()

        val results = coroutineScope {
            metaApps.map { app ->
                async {
                    semaphore.withPermit {
                        val update = checkSingleApp(app, onStoreIconDownloaded)
                        if (update != null) app.packageName to update else null
                    }
                }
            }.awaitAll()
        }

        results.filterNotNull().toMap()
    }

    fun openInMetaStore(storeAppId: String): Boolean {
        val storeIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("oculus.store://link/products?item_id=$storeAppId")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (runCatching { appContext.startActivity(storeIntent); true }.getOrDefault(false)) {
            return true
        }

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.meta.com/experiences/$storeAppId/")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(webIntent); true }.getOrDefault(false)
    }

    private fun checkSingleApp(
        app: InstalledApp,
        onStoreIconDownloaded: ((String) -> Unit)?
    ): MetaStoreAppUpdate? {
        if (checkedPackages.contains(app.packageName)) {
            return cache[app.packageName]
        }

        val found = runCatching {
            val encodedPkg = URLEncoder.encode(app.packageName, "UTF-8")
            val searchUrl = "https://oculusdb.rui2015.me/api/v1/search/$encodedPkg?headsets=HOLLYWOOD,MONTEREY,SEACLIFF,EUREKA"
            val searchBody = httpGet(searchUrl) ?: return@runCatching null
            val items = json.decodeFromString<List<OculusDbSearchItem>>(searchBody)
            val matched = items.firstOrNull {
                it.packageName.equals(app.packageName, ignoreCase = true) && it.id.isNotBlank()
            } ?: return@runCatching null

            // Download & cache official Meta Store icon if not already saved locally
            if (downloadStoreIconIfMissing(app.packageName, matched.id)) {
                onStoreIconDownloaded?.invoke(app.packageName)
            }

            val connectedUrl = "https://oculusdb.rui2015.me/api/v1/connected/${matched.id}"
            val connectedBody = httpGet(connectedUrl) ?: return@runCatching null
            val connected = json.decodeFromString<OculusDbConnectedResponse>(connectedBody)

            val liveVersions = connected.versions.filter { v ->
                v.channels?.nodes?.any { it.channelName.equals("LIVE", ignoreCase = true) } == true
            }
            val latest = (if (liveVersions.isNotEmpty()) liveVersions else connected.versions)
                .maxByOrNull { it.versionCode }
                ?: return@runCatching null

            if (latest.versionCode > app.versionCode) {
                MetaStoreAppUpdate(
                    packageName = app.packageName,
                    storeAppId = matched.id,
                    latestVersionName = latest.version.ifBlank { latest.versionCode.toString() },
                    latestVersionCode = latest.versionCode
                )
            } else {
                null
            }
        }.getOrNull()

        if (found != null) {
            cache[app.packageName] = found
        } else {
            cache.remove(app.packageName)
        }
        checkedPackages.add(app.packageName)
        return found
    }

    private fun downloadStoreIconIfMissing(packageName: String, storeAppId: String): Boolean {
        val dir = java.io.File(appContext.filesDir, "store_icons").apply { mkdirs() }
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = java.io.File(dir, "$safePkg.jpg")
        if (targetFile.exists() && targetFile.length() > 512L) return false

        val tempFile = java.io.File(dir, "$safePkg.part")
        return runCatching {
            val url = "https://oculusdb.rui2015.me/cdn/images/$storeAppId"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "PretairLauncher")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching false
                conn.inputStream.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (tempFile.length() > 512L && (tempFile.renameTo(targetFile) || run {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                        true
                    })
                ) {
                    true
                } else {
                    tempFile.delete()
                    false
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    private fun httpGet(url: String): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 9_000
            setRequestProperty("User-Agent", "PretairLauncher")
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
