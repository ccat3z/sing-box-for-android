package io.nekohasekai.sfa.compose.screen.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.nekohasekai.libbox.Libbox
import io.nekohasekai.sfa.R
import io.nekohasekai.sfa.compose.model.CloudflareBestState
import io.nekohasekai.sfa.compose.util.RelativeTimeFormatter
import kotlinx.coroutines.delay
import java.util.Date

/**
 * The result of the cloudflare-best speed test (the best IP, how good it measured) and a
 * button that starts a round. While a round runs, a progress bar shows how far the stage
 * in flight is. One speed test serves every `cloudflare-best` outbound, so there is a
 * single row. Hidden when the profile has no such outbound.
 */
@Composable
fun CloudflareBestCard(
    state: CloudflareBestState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // The bar runs from the tap until the speed test is reported as finished.
    val testing = state.testing || refreshing
    // The status says only when the round started: how long it has been running is
    // counted here, once a second, while it runs.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(testing) {
        while (testing) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }
    val elapsedSeconds =
        if (state.roundStartedAt > 0) {
            ((now - state.roundStartedAt * 1000) / 1000).coerceAtLeast(0)
        } else {
            0L
        }
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudQueue,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cloudflare_best),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = state.selection?.let { selection ->
                            val speed =
                                if (selection.speedMBps > 0) {
                                    Libbox.formatBytes((selection.speedMBps * 1024 * 1024).toLong()) + "/s"
                                } else {
                                    stringResource(R.string.cloudflare_best_latency_only)
                                }
                            val measured = RelativeTimeFormatter.formatShort(context, Date(selection.selectedAt * 1000))
                            stringResource(
                                R.string.cloudflare_best_result,
                                selection.bestIP,
                                speed,
                                selection.delayMs,
                                selection.colo,
                                measured,
                            )
                        } ?: state.error.ifEmpty { stringResource(R.string.cloudflare_best_no_result) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (testing) {
                        // Each stage is measured from its own start, so the bar begins
                        // again when the download stage begins.
                        val progress = state.progress?.takeIf { it.total > 0 }
                        val caption =
                            when {
                                progress == null -> stringResource(R.string.cloudflare_best_testing)
                                progress.isDownload && progress.attempt > 1 ->
                                    stringResource(
                                        R.string.cloudflare_best_testing_batch,
                                        progress.completed,
                                        progress.total,
                                        progress.attempt,
                                        elapsedSeconds,
                                    )
                                else ->
                                    stringResource(
                                        R.string.cloudflare_best_testing_progress,
                                        stringResource(
                                            if (progress.isDownload) {
                                                R.string.cloudflare_best_stage_download
                                            } else {
                                                R.string.cloudflare_best_stage_latency
                                            },
                                        ),
                                        progress.completed,
                                        progress.total,
                                        elapsedSeconds,
                                    )
                            }
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress.completed.toFloat() / progress.total },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        // Why there is no result, or why nothing will update by itself.
                        val note =
                            when {
                                state.error.isNotEmpty() && state.selection == null -> state.error
                                !state.autoRefresh -> stringResource(R.string.cloudflare_best_auto_disabled)
                                else -> null
                            }
                        if (note != null) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !testing,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cloudflare_best_refresh),
                    )
                }
            }
        }
    }
}
