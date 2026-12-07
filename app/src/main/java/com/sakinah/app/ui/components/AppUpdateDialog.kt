package com.sakinah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sakinah.app.data.update.AppUpdateInfo
import com.sakinah.app.data.update.AppUpdateManager
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import kotlinx.coroutines.launch
import java.io.File

private val UpdateCard = Color(0xFF1E1E1E)
private val UpdateBorder = Color(0xFF2D2D2D)

private enum class UpdatePhase { AVAILABLE, DOWNLOADING, NEEDS_PERMISSION, FAILED }

/**
 * Monochrome glass dialog offering a newer GitHub release: downloads the APK with progress and
 * launches the system installer. [permissionRefreshTrigger] bumps on every Activity resume so the
 * install resumes automatically after the user grants "Install unknown apps".
 */
@Composable
fun AppUpdateDialog(
    info: AppUpdateInfo,
    isArabic: Boolean,
    permissionRefreshTrigger: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf(UpdatePhase.AVAILABLE) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }

    fun install(apk: File) {
        if (!AppUpdateManager.canInstallPackages(appContext)) {
            phase = UpdatePhase.NEEDS_PERMISSION
            return
        }
        if (AppUpdateManager.launchInstaller(appContext, apk)) {
            phase = UpdatePhase.AVAILABLE
            onDismiss()
        } else {
            phase = UpdatePhase.FAILED
        }
    }

    fun startDownload() {
        val ready = downloadedApk
        if (ready != null && ready.exists()) {
            install(ready)
            return
        }
        phase = UpdatePhase.DOWNLOADING
        progress = 0f
        scope.launch {
            runCatching {
                AppUpdateManager.downloadApk(appContext, info) { p -> progress = p }
            }.onSuccess { apk ->
                downloadedApk = apk
                install(apk)
            }.onFailure {
                phase = UpdatePhase.FAILED
            }
        }
    }

    // Resume installation once the user returns from the "Install unknown apps" settings screen.
    LaunchedEffect(permissionRefreshTrigger) {
        val apk = downloadedApk
        if (phase == UpdatePhase.NEEDS_PERMISSION && apk != null &&
            AppUpdateManager.canInstallPackages(appContext)
        ) {
            install(apk)
        }
    }

    val title = when (phase) {
        UpdatePhase.DOWNLOADING -> if (isArabic) "جارٍ تنزيل التحديث" else "Downloading update"
        UpdatePhase.NEEDS_PERMISSION -> if (isArabic) "السماح بالتثبيت" else "Allow installation"
        UpdatePhase.FAILED -> if (isArabic) "تعذّر التحديث" else "Update failed"
        UpdatePhase.AVAILABLE -> if (isArabic) "تحديث جديد متاح" else "Update available"
    }
    val subtitle = when (phase) {
        UpdatePhase.DOWNLOADING -> if (progress >= 0f) "${(progress * 100).toInt()}%" else "…"
        UpdatePhase.NEEDS_PERMISSION -> if (isArabic) {
            "اسمح لسكينة بتثبيت التحديثات من الإعدادات، ثم عُد إلى التطبيق لإكمال التثبيت."
        } else {
            "Allow Sakinah to install updates in Settings, then come back to finish installing."
        }
        UpdatePhase.FAILED -> if (isArabic) {
            "تحقق من اتصالك بالإنترنت وحاول مرة أخرى."
        } else {
            "Check your internet connection and try again."
        }
        UpdatePhase.AVAILABLE -> if (isArabic) "الإصدار ${info.versionName}" else "Version ${info.versionName}"
    }

    Dialog(
        onDismissRequest = { if (phase != UpdatePhase.DOWNLOADING) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = phase != UpdatePhase.DOWNLOADING,
            dismissOnClickOutside = phase != UpdatePhase.DOWNLOADING
        )
    ) {
        val dialogShape = RoundedCornerShape(22.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(dialogShape)
                .background(UpdateCard)
                .border(1.dp, UpdateBorder, dialogShape)
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Download),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
            }

            if (phase == UpdatePhase.AVAILABLE && info.releaseNotes.isNotBlank()) {
                Text(
                    text = info.releaseNotes,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }

            if (phase == UpdatePhase.DOWNLOADING) {
                val trackModifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                if (progress >= 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = DimensionTokens.SnowWhite,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        drawStopIndicator = {},
                        modifier = trackModifier
                    )
                } else {
                    LinearProgressIndicator(
                        color = DimensionTokens.SnowWhite,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = trackModifier
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val primaryLabel = when (phase) {
                        UpdatePhase.NEEDS_PERMISSION -> if (isArabic) "فتح الإعدادات" else "Open Settings"
                        UpdatePhase.FAILED -> if (isArabic) "إعادة المحاولة" else "Try again"
                        else -> if (isArabic) "تحديث الآن" else "Update now"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DimensionTokens.SnowWhite)
                            .clickable {
                                if (phase == UpdatePhase.NEEDS_PERMISSION) {
                                    AppUpdateManager.openInstallPermissionSettings(appContext)
                                } else {
                                    startDownload()
                                }
                            }
                            .padding(vertical = 13.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            color = DimensionTokens.Graphite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                            .clickable { onDismiss() }
                            .padding(vertical = 13.dp)
                    ) {
                        Text(
                            text = if (isArabic) "لاحقاً" else "Later",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
