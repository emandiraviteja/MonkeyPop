package com.ravlal.monkeypop.services.cloud

/** Decides sync direction without mutating either profile. */
internal object CloudSavePolicy {
    enum class Decision { UPLOAD_LOCAL, RESTORE_REMOTE, ASK_TO_RESTORE, CONFLICT, SYNCHRONIZED }

    fun decide(
        remoteExists: Boolean,
        localIsFresh: Boolean,
        localFingerprint: String,
        remoteFingerprint: String,
        lastSyncedFingerprint: String?
    ): Decision {
        if (remoteExists && localFingerprint == remoteFingerprint) return Decision.SYNCHRONIZED
        if (!remoteExists) {
            return if (!lastSyncedFingerprint.isNullOrEmpty()) Decision.CONFLICT else Decision.UPLOAD_LOCAL
        }
        if (lastSyncedFingerprint == null) {
            return if (localIsFresh) Decision.ASK_TO_RESTORE else Decision.CONFLICT
        }
        if (localFingerprint == lastSyncedFingerprint && remoteFingerprint != lastSyncedFingerprint) {
            return Decision.RESTORE_REMOTE
        }
        if (remoteFingerprint != lastSyncedFingerprint) return Decision.CONFLICT
        return Decision.UPLOAD_LOCAL
    }
}
