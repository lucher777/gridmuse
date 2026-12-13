package com.sudokustudio.app.update

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.BuildConfig
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import kotlinx.coroutines.launch

@Composable
fun InAppUpdateCard(
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    if (!PlatformUpdater.isSupported) return

    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val isZh = s.language == AppLanguage.ZH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by AppUpdateState.status.collectAsState()

    val innerContent: @Composable () -> Unit = {
        val st = status
        Column(
            modifier = Modifier.padding(
                horizontal = if (embedded) 16.dp else 14.dp,
                vertical = if (embedded) 12.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isZh) "检查软件更新" else "Software Updates",
                            color = palette.givenText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        when (st) {
                            is UpdateStatus.Idle -> Text(
                                text = if (isZh) "点击检查官方最新版本" else "Tap to check latest version",
                                color = palette.secondaryText,
                                fontSize = 11.5.sp
                            )
                            is UpdateStatus.Checking -> Text(
                                text = if (isZh) "正在检查最新版本…" else "Checking for updates…",
                                color = palette.accent,
                                fontSize = 11.5.sp
                            )
                            is UpdateStatus.UpToDate -> Text(
                                text = if (isZh) "当前已是最新版本" else "Already on latest version",
                                color = palette.success,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            is UpdateStatus.Available -> Text(
                                text = if (isZh) "发现新版本 v${st.info.versionName}" else "New version v${st.info.versionName}",
                                color = palette.accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            is UpdateStatus.Downloading -> {
                                val pct = (st.progress * 100).toInt().coerceIn(0, 100)
                                Text(
                                    text = if (isZh) "正在下载（$pct%）" else "Downloading ($pct%)",
                                    color = palette.accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            is UpdateStatus.NeedsInstallPermission -> Text(
                                text = if (isZh) "请授权未知应用安装" else "Allow unknown app install",
                                color = palette.accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            is UpdateStatus.ReadyToInstall -> Text(
                                text = if (isZh) "安装包已准备就绪" else "Installer ready",
                                color = palette.success,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            is UpdateStatus.Error -> Text(
                                text = if (isZh) "检查失败，点击重试" else "Check failed, retry",
                                color = palette.errorText,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                when (st) {
                    is UpdateStatus.Checking -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    }
                    is UpdateStatus.Idle, is UpdateStatus.UpToDate, is UpdateStatus.Error -> {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    AppUpdateState.check(
                                        context = context,
                                        currentVersionCode = BuildConfig.VERSION_CODE,
                                        currentVersionName = BuildConfig.VERSION_NAME,
                                        isZh = isZh,
                                        silent = false
                                    )
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (isZh) " 检查更新" else " Check",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    else -> Unit
                }
            }

            when (st) {
                is UpdateStatus.Available -> {
                    val notes = if (isZh) st.info.notesZh else st.info.notesEn
                    if (notes.isNotBlank()) {
                        Text(text = notes, color = palette.secondaryText, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    Button(
                        onClick = { scope.launch { AppUpdateState.downloadAndInstall(context, st.info, isZh) } },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isZh) "  立即下载并安装 v${st.info.versionName}" else "  Download & Install v${st.info.versionName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                is UpdateStatus.Downloading -> {
                    LinearProgressIndicator(
                        progress = { st.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = palette.surfaceElevated
                    )
                }
                is UpdateStatus.NeedsInstallPermission -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { PlatformUpdater.openUnknownSourcesSettings(context) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isZh) "去授权安装" else "Allow Install", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { AppUpdateState.retryLaunchInstall(context, st.info, st.apkFile, isZh) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isZh) "继续安装" else "Install Now", fontSize = 12.sp)
                        }
                    }
                }
                is UpdateStatus.ReadyToInstall -> {
                    Button(
                        onClick = { AppUpdateState.retryLaunchInstall(context, st.info, st.apkFile, isZh) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isZh) "拉起系统安装" else "Open Installer", fontSize = 13.sp)
                    }
                }
                is UpdateStatus.Error -> {
                    Text(
                        text = st.message,
                        color = palette.errorText,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
                else -> Unit
            }
        }
    }

    if (embedded) {
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                color = palette.boardBorder.copy(alpha = 0.25f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            innerContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            shadowElevation = 1.5.dp,
            modifier = modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
        ) {
            innerContent()
        }
    }
}

@Composable
fun StartupUpdateDialogHost(visible: Boolean) {
    if (!PlatformUpdater.isSupported || !visible) return

    val status by AppUpdateState.status.collectAsState()
    val dismissed by AppUpdateState.bannerDismissed.collectAsState()
    if (dismissed) return

    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val isZh = s.language == AppLanguage.ZH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    when (val st = status) {
        is UpdateStatus.Available -> {
            val notes = if (isZh) st.info.notesZh else st.info.notesEn
            AlertDialog(
                onDismissRequest = { AppUpdateState.dismissBanner() },
                title = {
                    Text(
                        text = if (isZh) "发现新版本 v${st.info.versionName}" else "Update Available · v${st.info.versionName}",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = notes.ifBlank {
                            if (isZh) "新版本已发布，可直接应用内下载更新并保留本地战绩。" else "A new release is ready to install right inside the app."
                        },
                        lineHeight = 20.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch { AppUpdateState.downloadAndInstall(context, st.info, isZh) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text(if (isZh) "立即更新" else "Update Now")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdateState.dismissBanner() }) {
                        Text(if (isZh) "稍后再说" else "Later")
                    }
                }
            )
        }

        is UpdateStatus.Downloading -> {
            val pct = (st.progress * 100).toInt().coerceIn(0, 100)
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = if (isZh) "正在下载 v${st.info.versionName}…" else "Downloading v${st.info.versionName}…",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { st.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = palette.accent,
                            trackColor = palette.surfaceElevated
                        )
                        Text("$pct%", color = palette.secondaryText, fontSize = 12.sp)
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateStatus.NeedsInstallPermission -> {
            AlertDialog(
                onDismissRequest = { AppUpdateState.dismissBanner() },
                title = { Text(if (isZh) "需要安装权限" else "Install Permission Needed", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        if (isZh) "请开启「允许来自此来源的应用」安装权限，开启后回到界面点「继续安装」。"
                        else "Please allow installing unknown apps for GridMuse, then tap Continue Install."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { PlatformUpdater.openUnknownSourcesSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text(if (isZh) "去设置授权" else "Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdateState.retryLaunchInstall(context, st.info, st.apkFile, isZh) }) {
                        Text(if (isZh) "继续安装" else "Continue Install")
                    }
                }
            )
        }

        else -> Unit
    }
}
