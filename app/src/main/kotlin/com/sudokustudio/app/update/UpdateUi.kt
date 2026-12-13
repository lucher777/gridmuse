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
    modifier: Modifier = Modifier
) {
    if (!PlatformUpdater.isSupported) return

    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val isZh = s.language == AppLanguage.ZH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by AppUpdateState.status.collectAsState()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        shadowElevation = 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isZh) "应用内更新" else "In-App Updates",
                        color = palette.givenText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surfaceElevated
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        color = palette.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            when (val st = status) {
                is UpdateStatus.Idle -> {
                    Text(
                        text = if (isZh) "从官方渠道安全拉取最新版本并直接覆盖安装。" else "Check for official updates and install directly.",
                        color = palette.secondaryText,
                        fontSize = 12.sp
                    )
                }

                is UpdateStatus.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                        Text(
                            text = if (isZh) "正在检查最新版本…" else "Checking for updates…",
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                }

                is UpdateStatus.UpToDate -> {
                    Text(
                        text = if (isZh) "当前已是最新版本（v${st.currentVersion}）" else "You're up to date (v${st.currentVersion})",
                        color = palette.success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is UpdateStatus.Available -> {
                    val notes = if (isZh) st.info.notesZh else st.info.notesEn
                    Text(
                        text = if (isZh) "发现新版本 v${st.info.versionName}" else "New version available: v${st.info.versionName}",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (notes.isNotBlank()) {
                        Text(text = notes, color = palette.secondaryText, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }

                is UpdateStatus.Downloading -> {
                    val pct = (st.progress * 100).toInt().coerceIn(0, 100)
                    Text(
                        text = if (isZh) "正在下载 v${st.info.versionName}（$pct%）" else "Downloading v${st.info.versionName} ($pct%)",
                        color = palette.givenText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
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
                    Text(
                        text = if (isZh) "安装包已就绪，请先开启「允许安装未知应用」权限后点继续安装。" else "APK downloaded. Enable 'Install unknown apps' permission to proceed.",
                        color = palette.accent,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                is UpdateStatus.ReadyToInstall -> {
                    Text(
                        text = if (isZh) "已准备安装 v${st.info.versionName}，如未弹出安装框请点击下方按钮重试。" else "Ready to install v${st.info.versionName}. Tap below if installer didn't open.",
                        color = palette.success,
                        fontSize = 12.sp
                    )
                }

                is UpdateStatus.Error -> {
                    Text(
                        text = st.message,
                        color = palette.errorText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            when (val st = status) {
                is UpdateStatus.Available -> {
                    Button(
                        onClick = {
                            scope.launch { AppUpdateState.downloadAndInstall(context, st.info, isZh) }
                        },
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

                is UpdateStatus.Checking, is UpdateStatus.Downloading -> Unit

                else -> {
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isZh) "  检查更新" else "  Check for Updates",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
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
