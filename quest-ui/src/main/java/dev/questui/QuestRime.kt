package dev.questui

import android.content.Context
import android.content.res.AssetManager
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object QuestRime {
    private var initialized = false

    suspend fun prepare(context: Context): Boolean = withContext(Dispatchers.IO) {
        synchronized(this@QuestRime) {
            if (initialized) return@synchronized true
            initialized = try {
                val assets = context.assets
                val version = assets.open("quest_rime/version.txt").bufferedReader().use { it.readText().trim() }
                if (!version.matches(Regex("[a-f0-9]{40}"))) return@synchronized false
                System.loadLibrary("quest_rime")
                val root = File(context.noBackupFilesDir, "quest_rime")
                val shared = File(root, "data-$version")
                if (!shared.isDirectory) {
                    val staging = File(root, "staging")
                    staging.deleteRecursively()
                    copyAssets(assets, "quest_rime", staging)
                    if (!staging.renameTo(shared)) throw IOException("Cannot install Quest Rime data")
                }
                val user = File(root, "user-$version").apply { mkdirs() }
                initialize(shared.absolutePath, user.absolutePath)
            } catch (_: IOException) {
                false
            } catch (_: UnsatisfiedLinkError) {
                false
            }
            initialized
        }
    }

    private fun copyAssets(assets: AssetManager, path: String, destination: File) {
        val children = assets.list(path).orEmpty()
        if (children.isEmpty()) {
            assets.open(path).use { source ->
                destination.outputStream().use(source::copyTo)
            }
        } else {
            if (!destination.isDirectory && !destination.mkdirs()) throw IOException("Cannot create Rime directory")
            for (name in children) copyAssets(assets, "$path/$name", File(destination, name))
        }
    }

    private external fun initialize(shared: String, user: String): Boolean
    external fun create(schema: String): Long
    external fun destroy(session: Long)
    external fun key(session: Long, key: Int): Boolean
    external fun select(session: Long, index: Int): Boolean
    external fun commit(session: Long): String?
    external fun input(session: Long): String?
    external fun candidates(session: Long, first: Int, limit: Int): Array<String?>
}
