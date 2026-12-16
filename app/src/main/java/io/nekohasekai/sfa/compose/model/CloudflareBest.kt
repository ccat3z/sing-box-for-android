package io.nekohasekai.sfa.compose.model

import androidx.compose.runtime.Immutable

/**
 * The best IP of one cloudflare-best speed test round. [selectedAt] is Unix
 * seconds, [delayMs] milliseconds, [speedMBps] MB/s (1024 x 1024 bytes).
 */
@Immutable
data class CloudflareBestSelection(
    val bestIP: String,
    val delayMs: Int,
    val speedMBps: Double,
    val colo: String,
    val selectedAt: Long,
) {
    constructor(selection: io.nekohasekai.libbox.CloudflareBestSelection) : this(
        selection.bestIP,
        selection.delayMs,
        selection.speedMBps,
        selection.colo,
        selection.selectedAt,
    )
}

/**
 * One stage of a running speed test: [completed] of [total] items. [stage] is
 * [STAGE_LATENCY] or [STAGE_DOWNLOAD]; [attempt] is the download batch, from 1.
 */
@Immutable
data class CloudflareBestProgress(
    val stage: String,
    val completed: Int,
    val total: Int,
    val attempt: Int,
) {
    constructor(progress: io.nekohasekai.libbox.CloudflareBestProgress) : this(
        progress.stage,
        progress.completed,
        progress.total,
        progress.attempt,
    )

    val isDownload: Boolean
        get() = stage == STAGE_DOWNLOAD

    companion object {
        const val STAGE_LATENCY = "latency"
        const val STAGE_DOWNLOAD = "download"
    }
}

/** The cloudflare-best speed test as the dashboard shows it. One speed test serves every
 * `cloudflare-best` outbound of the profile, so the card has one row, not one per outbound.
 * [progress] is where the running round is; [roundStartedAt] is Unix seconds. */
@Immutable
data class CloudflareBestState(
    val testing: Boolean,
    val selection: CloudflareBestSelection?,
    val autoRefresh: Boolean,
    val error: String,
    val roundStartedAt: Long = 0L,
    val progress: CloudflareBestProgress? = null,
) {
    constructor(status: io.nekohasekai.libbox.CloudflareBestStatus) : this(
        status.testing,
        status.selection?.let { CloudflareBestSelection(it) },
        status.autoRefresh,
        status.error,
        status.roundStartedAt,
        status.progress?.let { CloudflareBestProgress(it) },
    )
}
