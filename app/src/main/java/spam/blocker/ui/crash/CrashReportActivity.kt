package spam.blocker.ui.crash

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.BuildConfig
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.BotTable
import spam.blocker.db.CallTable
import spam.blocker.db.SmsTable
import spam.blocker.ui.M
import spam.blocker.ui.setting.misc.REPO
import spam.blocker.ui.setting.misc.UPSTREAM_REPO
import spam.blocker.ui.theme.AppTheme
import spam.blocker.ui.widgets.ColumnSpaced
import spam.blocker.ui.widgets.HtmlText
import spam.blocker.ui.widgets.NormalColumnScrollbar
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.util.Clipboard

@OptIn(ExperimentalMaterial3Api::class)
class CrashReportActivity : ComponentActivity() {


    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val ctx = this

        setContent {
            val C = G.palette

            AppTheme {
                Scaffold(
                    modifier = M
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    topBar = {
                        TopAppBar(
                            title = {
                                RowVCenterSpaced(10) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = M.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = M.size(18.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = Str(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                    },
                ) { innerPadding ->
                    val scrollState = rememberScrollState()

                    NormalColumnScrollbar(scrollState) {
                        ColumnSpaced(
                            space = 16,
                            modifier = M
                                .padding(innerPadding)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .verticalScroll(scrollState),
                        ) {
                            // Get the error message from the intent
                            val stackTrace by remember {
                                val stackTrace = intent.getStringExtra("stackTrace")

                                mutableStateOf(
                                    "android code: ${Build.VERSION.SDK_INT}\n" +
                                            "app version: ${BuildConfig.VERSION_NAME}\n" +
                                            "$stackTrace"
                                )
                            }

                            var isKnownIssue by remember { mutableStateOf(false) }

                            val promptStr by remember(stackTrace) {
                                val knownIssueLink = when {
                                    "layouts are not part of the same hierarchy" in stackTrace -> "$UPSTREAM_REPO/issues/502"
                                    else -> null
                                }
                                isKnownIssue = knownIssueLink != null

                                mutableStateOf(
                                    if (isKnownIssue) {
                                        ctx.getString(R.string.known_android_issue).format(knownIssueLink, knownIssueLink)
                                    } else {
                                        ctx.getString(R.string.crash_title)
                                    }
                                )
                            }

                            // Tonal Error Summary Banner
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                modifier = M.fillMaxWidth(),
                            ) {
                                Box(modifier = M.padding(14.dp)) {
                                    HtmlText(
                                        html = promptStr,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }

                            // Stacktrace Container
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = M.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = M
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(14.dp),
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = stackTrace,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }

                            if (!isKnownIssue) {
                                Row(
                                    modifier = M.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        space = 10.dp,
                                        alignment = Alignment.End
                                    )
                                ) {
                                    FilledTonalButton(
                                        onClick = { Clipboard.copy(ctx, stackTrace) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            modifier = M.size(16.dp),
                                        )
                                        Spacer(modifier = M.width(6.dp))
                                        Text(Str(R.string.copy))
                                    }

                                    val uriHandler = LocalUriHandler.current
                                    FilledTonalButton(
                                        onClick = { runCatching { uriHandler.openUri("$REPO/issues") } },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BugReport,
                                            contentDescription = null,
                                            modifier = M.size(16.dp),
                                        )
                                        Spacer(modifier = M.width(6.dp))
                                        Text(Str(R.string.report_bug))
                                    }
                                }
                            }

                            // Clear History Card & Dialog
                            val clearTrigger = remember { mutableStateOf(false) }
                            PopupDialog(
                                trigger = clearTrigger,
                                icon = {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = M.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = M.size(22.dp),
                                            )
                                        }
                                    }
                                },
                                title = {
                                    Text(
                                        text = Str(R.string.clear_history),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                buttons = {
                                    StrokeButton(
                                        label = Str(R.string.cancel),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ) {
                                        clearTrigger.value = false
                                    }
                                    Spacer(modifier = M.width(10.dp))
                                    StrokeButton(Str(R.string.delete), color = C.error) {
                                        // Clear Call/SMS history
                                        CallTable().clearAll(ctx)
                                        SmsTable().clearAll(ctx)

                                        // Clear workflow lastLog
                                        BotTable.clearAllLastLogs(ctx)

                                        clearTrigger.value = false
                                    }
                                }
                            ) {
                                Text(
                                    text = Str(R.string.confirm_to_delete),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            OutlineCard(
                                modifier = M.fillMaxWidth(),
                                containerBg = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(
                                    modifier = M
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    HtmlText(
                                        html = Str(R.string.tip_clear_history),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = M.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        StrokeButton(
                                            label = Str(R.string.clear_history),
                                            color = C.error,
                                        ) {
                                            clearTrigger.value = true
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}