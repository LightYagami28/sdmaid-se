package testhelpers.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.InterProcessCoordinator
import androidx.datastore.core.ReadScope
import androidx.datastore.core.Serializer
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.createSingleProcessCoordinator
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesFileSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Creates a preferences DataStore whose file writes replace the target atomically on every OS.
 *
 * androidx.datastore's JVM [FileStorage] finalizes a write with `File.renameTo`, which fails on
 * Windows whenever the target already exists (the second write to any store). The Android
 * implementation uses `Files.move(REPLACE_EXISTING)` instead, so the production app is unaffected;
 * only JVM unit tests hit the broken path. This helper supplies an equivalent Storage for tests,
 * so they exercise real file persistence without being skipped or weakened.
 */
fun createPreferenceDataStore(
    scope: CoroutineScope,
    produceFile: () -> File,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        storage = ReplacingFileStorage(PreferencesFileSerializer, produceFile),
        scope = scope,
    )

private class ReplacingFileStorage<T>(
    private val serializer: Serializer<T>,
    private val produceFile: () -> File,
) : Storage<T> {
    override fun createConnection(): StorageConnection<T> = ReplacingFileStorageConnection(produceFile().canonicalFile, serializer)
}

private class ReplacingFileStorageConnection<T>(
    private val file: File,
    private val serializer: Serializer<T>,
) : StorageConnection<T> {
    private val closed = AtomicBoolean(false)
    private val transactionMutex = Mutex()

    override val coordinator: InterProcessCoordinator = createSingleProcessCoordinator(file)

    override suspend fun <R> readScope(block: suspend ReadScope<T>.(locked: Boolean) -> R): R {
        checkNotClosed()
        val lock = transactionMutex.tryLock()
        try {
            return FileReadScope(file, serializer).use { block(it, lock) }
        } finally {
            if (lock) transactionMutex.unlock()
        }
    }

    override suspend fun writeScope(block: suspend WriteScope<T>.() -> Unit) {
        checkNotClosed()
        file.parentFile?.mkdirs()

        transactionMutex.withLock {
            val scratchFile = File(file.absolutePath + ".tmp")
            try {
                FileWriteScope(scratchFile, serializer).use { block(it) }
                if (scratchFile.exists()) moveReplacing(scratchFile, file)
            } catch (e: IOException) {
                scratchFile.delete()
                throw e
            }
        }
    }

    override fun close() {
        closed.set(true)
    }

    private fun checkNotClosed() = check(!closed.get()) { "StorageConnection has already been disposed." }

    private fun moveReplacing(
        source: File,
        target: File,
    ) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (e: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}

private open class FileReadScope<T>(
    protected val file: File,
    protected val serializer: Serializer<T>,
) : ReadScope<T>,
    Closeable {
    private val closed = AtomicBoolean(false)

    override suspend fun readData(): T {
        checkNotClosed()
        return try {
            FileInputStream(file).use { serializer.readFrom(it) }
        } catch (e: FileNotFoundException) {
            if (file.exists()) throw e else serializer.defaultValue
        }
    }

    override fun close() {
        closed.set(true)
    }

    protected fun checkNotClosed() = check(!closed.get()) { "This scope has already been closed." }
}

private class FileWriteScope<T>(
    file: File,
    serializer: Serializer<T>,
) : FileReadScope<T>(file, serializer),
    WriteScope<T> {
    override suspend fun writeData(value: T) {
        checkNotClosed()
        FileOutputStream(file).use { stream ->
            serializer.writeTo(value, stream)
            stream.fd.sync()
        }
    }
}
