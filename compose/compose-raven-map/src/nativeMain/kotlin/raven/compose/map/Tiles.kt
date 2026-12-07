package raven.compose.map

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.convert
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_is_valid

/**
 * Where a map's tiles come from: the app's own fetching, over HTTP, from a cache or from files.
 * Its bytes are in the map's format: Mapbox Vector Tiles for [VectorMapView], PNG or JPEG images
 * for [MapView].
 */
public interface TileSource {
    /** The zooms the source has tiles for; past [maxZoom], the vector map draws the deepest tiles larger. */
    public val minZoom: Int get() = 0
    public val maxZoom: Int get() = 14

    /**
     * The bytes of tile [z]/[x]/[y], or null where there is none. Throws when it can't tell, such as
     * on a network error: the map asks again later. Called on `Dispatchers.Default`, and cancelled
     * when the map no longer needs the tile.
     */
    public suspend fun tile(z: Int, x: Int, y: Int): ByteArray?

    public companion object {
        /**
         * The tiles in files at [pathTemplate], where `{z}`, `{x}` and `{y}` are replaced (`{-y}`: the
         * row counted from the south, as in TMS and MBTiles); a missing file is a tile there is none
         * of. A relative path is in the application's resource root, an absolute one as it is. Both maps have Raven read and decode them on its workers (`Rmap_view_set_tile_path`,
         * `Rvector_map_set_tile_path`); [tile] reads them too, for a caller of its own.
         */
        public fun files(pathTemplate: String, minZoom: Int = 0, maxZoom: Int = 14): TileSource = FileTiles(pathTemplate, minZoom, maxZoom)
    }
}

/** [TileSource.files]: Raven reads them for both maps; [tile] reads them in Kotlin. */
internal class FileTiles(val pathTemplate: String, override val minZoom: Int, override val maxZoom: Int) : TileSource {
    fun path(z: Int, x: Int, y: Int): String = pathTemplate.replace("{z}", "$z").replace("{x}", "$x")
        .replace("{-y}", "${(1 shl z) - 1 - y}").replace("{y}", "$y")

    override suspend fun tile(z: Int, x: Int, y: Int): ByteArray? =
        readFile(resolved(path(z, x, y)))

    override fun equals(other: Any?): Boolean =
        other is FileTiles && other.pathTemplate == pathTemplate && other.minZoom == minZoom && other.maxZoom == maxZoom

    override fun hashCode(): Int = pathTemplate.hashCode()
}

@OptIn(ExperimentalForeignApi::class)
private fun readFile(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    try {
        if (fseek(file, 0, SEEK_END) != 0) return null
        val size = ftell(file)
        if (size < 0) return null
        fseek(file, 0, SEEK_SET)
        if (size == 0L) return ByteArray(0)
        val bytes = ByteArray(size.toInt())
        val read = bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
        return if (read.toLong() == size) bytes else null
    } finally {
        fclose(file)
    }
}

/** How a [TileLoader] talks to its widget: one map's calls for its tile callbacks and answers. */
internal interface TileTarget {
    /** Points the widget's tile and cancel callbacks at the loader ([userData]); null callbacks stop them. */
    fun connect(widget: Rid, source: TileSource, userData: COpaquePointer?)

    /** Whether [source] is asked for a tile at [z]; one it isn't asked for is none. */
    fun accepts(source: TileSource, z: Int): Boolean = true

    fun loaded(widget: Rid, z: Int, x: Int, y: Int, bytes: ByteArray?)

    fun failed(widget: Rid, z: Int, x: Int, y: Int)
}

/**
 * The tiles a map asks for, fetched from the source on `Dispatchers.Default` in [scope], and handed
 * to the widget as they come (Raven decodes them); a tile the map no longer needs is cancelled.
 * Held by a [StableRef] the widget's callbacks find it by.
 */
internal class TileLoader(private val scope: CoroutineScope, private val target: TileTarget) {
    private var widget: Rid = R_INVALID_ID
    private var source: TileSource? = null
    private val jobs = HashMap<Long, Job>()
    private var ref: StableRef<TileLoader>? = null

    private fun key(z: Int, x: Int, y: Int): Long = (z.toLong() shl 56) or (x.toLong() shl 28) or y.toLong()

    /** The tiles in flight now, for the tests. */
    val pending: Int get() = jobs.size

    @OptIn(ExperimentalForeignApi::class)
    fun attach(widget: Rid, source: TileSource) {
        this.widget = widget
        this.source = source
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        val ref = ref ?: StableRef.create(this).also { ref = it }
        target.connect(widget, source, ref.asCPointer())
    }

    fun request(z: Int, x: Int, y: Int) {
        val source = source ?: return
        val widget = widget
        if (!target.accepts(source, z)) {
            target.failed(widget, z, x, y)
            return
        }
        val key = key(z, x, y)
        jobs[key]?.cancel()
        jobs[key] = scope.launch {
            try {
                val bytes = try {
                    withContext(Dispatchers.Default) { source.tile(z, x, y) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    target.failed(widget, z, x, y)
                    return@launch
                }
                target.loaded(widget, z, x, y, bytes)
            } finally {
                if (jobs[key] === coroutineContext[Job]) jobs.remove(key)
            }
        }
    }

    fun cancel(z: Int, x: Int, y: Int) {
        jobs.remove(key(z, x, y))?.cancel()
    }

    fun dispose() {
        val source = source
        if (widget != R_INVALID_ID && Rwidget_is_valid(widget) == R_TRUE && source != null) target.connect(widget, source, null)
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        ref?.dispose()
        ref = null
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun loader(userData: COpaquePointer?): TileLoader? = userData?.asStableRef<TileLoader>()?.get()

/** The tile callback both maps take: a tile is needed. */
@OptIn(ExperimentalForeignApi::class)
internal val onTileRequest = staticCFunction { _: Rid, z: Int, x: Int, y: Int, userData: COpaquePointer? ->
    // nothing thrown crosses into C
    try {
        loader(userData)?.request(z, x, y)
    } catch (_: Throwable) {
    }
    Unit
}

/** The cancel callback both maps take: a tile asked for is no longer wanted. */
@OptIn(ExperimentalForeignApi::class)
internal val onTileCancel = staticCFunction { _: Rid, z: Int, x: Int, y: Int, userData: COpaquePointer? ->
    try {
        loader(userData)?.cancel(z, x, y)
    } catch (_: Throwable) {
    }
    Unit
}
