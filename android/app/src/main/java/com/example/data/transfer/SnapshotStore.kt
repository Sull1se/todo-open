package com.example.data.transfer

/** Optional storage boundary. No remote store is configured or started by the app. */
interface SnapshotStore {
    data class Snapshot(val revision: String, val data: BackupData)

    suspend fun read(): Snapshot?

    /** A null revision allows creation only. Reject stale revisions without overwriting data. */
    suspend fun write(expectedRevision: String?, data: BackupData): Snapshot
}
