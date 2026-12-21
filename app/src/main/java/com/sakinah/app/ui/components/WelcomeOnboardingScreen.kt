package com.sakinah.app.ui.components

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sakinah.app.data.notification.PersistentPrayerService
import com.sakinah.app.data.quran.MushafFontCache
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * First-launch Welcome & Permissions onboarding flow layered over Sakinah's living sky.
 * Step 0: Language selection & concise app overview.
 * Step 1: Essential permissions (Location, Notifications, Exact Alarms, Always-On Live Bar).
 */
@Composable
fun WelcomeOnboardingScreen(
    language: AppLanguage,
    selectedLocation: PrayerLocation,
    isRaining: Boolean,
    permissionRefreshTrigger: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenManualLocation: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = language == AppLanguage.ARABIC
    var step by remember { mutableIntStateOf(0) }
    var locationRequested by remember { mutableStateOf(false) }

    // Step 2: Recommended offline downloads state
    var mushafDone by remember { mutableStateOf(false) }
    var downloadedTafsirs by remember { mutableStateOf<Set<TafsirBook>>(emptySet()) }
    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var refreshAssetsKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(step, refreshAssetsKey) {
        if (step == 2) {
            withContext(Dispatchers.IO) {
                val app = context.applicationContext
                var pages = 0
                for (p in 1..604) {
                    if (MushafFontCache.isPageAvailableOffline(app, p)) pages++
                }
                val doneTafsirs = TafsirBook.entries.filter { book ->
                    isTafsirBookDownloadedOffline(app, book)
                }.toSet()
                withContext(Dispatchers.Main) {
                    mushafDone = pages >= 604
                    downloadedTafsirs = doneTafsirs
                }
            }
        }
    }

    suspend fun downloadMushafFontsSuspend(): Boolean {
        val missing = withContext(Dispatchers.IO) {
            (1..604).filter { !MushafFontCache.isPageAvailableOffline(context, it) }
        }
        var completed = 604 - missing.size
        downloadProgress = (completed / 604f).coerceIn(0f, 1f)
        for (batch in missing.chunked(6)) {
            if (!kotlinx.coroutines.currentCoroutineContext().isActive) return false
            coroutineScope {
                batch.map { page ->
                    async(Dispatchers.IO) {
                        MushafFontCache.loadOrDownload(context, page) != null
                    }
                }.awaitAll()
            }
            completed += batch.size
            downloadProgress = (completed / 604f).coerceIn(0f, 1f)
        }
        return withContext(Dispatchers.IO) {
            (1..604).all { MushafFontCache.isPageAvailableOffline(context, it) }
        }
    }

    fun startSingleDownload(id: String) {
        if (activeDownloadId != null) return
        activeDownloadId = id
        downloadProgress = 0.02f
        downloadError = null
        downloadJob = scope.launch {
            val ok = if (id == "mushaf_fonts") {
                downloadMushafFontsSuspend()
            } else {
                val book = TafsirBook.entries.firstOrNull { "tafsir_${it.id}" == id }
                if (book != null) {
                    downloadTafsirBookAll(context, book) { downloadProgress = it }
                } else {
                    false
                }
            }
            activeDownloadId = null
            downloadJob = null
            if (!ok) {
                downloadError = if (isAr) "تعذّر التنزيل، تحقق من الاتصال بالإنترنت" else "Download failed, check your connection"
            }
            refreshAssetsKey += 1
        }
    }

    fun startDownloadAllRecommended() {
        if (activeDownloadId != null) return
        downloadError = null
        downloadJob = scope.launch {
            var allOk = true
            if (!mushafDone && isActive) {
                activeDownloadId = "mushaf_fonts"
                downloadProgress = 0.02f
                if (!downloadMushafFontsSuspend()) allOk = false
                refreshAssetsKey += 1
            }
            for (book in TafsirBook.entries) {
                if (!isActive) break
                if (!downloadedTafsirs.contains(book)) {
                    activeDownloadId = "tafsir_${book.id}"
                    downloadProgress = 0.02f
                    if (!downloadTafsirBookAll(context, book) { downloadProgress = it }) allOk = false
                    refreshAssetsKey += 1
                }
            }
            activeDownloadId = null
            downloadJob = null
            if (!allOk) {
                downloadError = if (isAr) "تعذّر تنزيل بعض الموارد، تحقق من الاتصال" else "Some downloads failed, check your connection"
            }
            refreshAssetsKey += 1
        }
    }

    fun cancelActiveDownload() {
        downloadJob?.cancel()
        downloadJob = null
        activeDownloadId = null
        downloadProgress = 0f
        refreshAssetsKey += 1
    }

    androidx.activity.compose.BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    val hasLocation = remember(permissionRefreshTrigger) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasNotifications = remember(permissionRefreshTrigger) {
        PersistentPrayerService.hasNotificationPermission(context)
    }
    val hasExactAlarms = remember(permissionRefreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() ?: true
        } else {
            true
        }
    }
    val isBatteryUnrestricted = remember(permissionRefreshTrigger) {
        PersistentPrayerService.isIgnoringBatteryOptimizations(context)
    }

    fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    val metrics = LocalAdaptiveMetrics.current
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = metrics.horizontalPadding, vertical = if (metrics.isCompactHeight) 12.dp else 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: Language Switcher + Step Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..2).forEach { idx ->
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (step == idx) 22.dp else 7.dp)
                            .clip(pillShape)
                            .background(
                                if (step == idx) DimensionTokens.SnowWhite
                                else DimensionTokens.SnowWhite.copy(alpha = 0.25f)
                            )
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(pillShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                    .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                    .padding(3.dp)
            ) {
                AppLanguage.entries.forEach { option ->
                    val selected = language == option
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(pillShape)
                            .background(if (selected) DimensionTokens.SnowWhite else Color.Transparent)
                            .clickable { onSelectLanguage(option) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (option == AppLanguage.ENGLISH) "EN" else "العربية",
                            color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Main Body
        Crossfade(
            targetState = step,
            label = "welcome_step_crossfade",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { currentStep ->
            if (currentStep == 0) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(1.dp, DimensionTokens.HairlineBorder, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.MoonStars),
                            contentDescription = null,
                            tint = DimensionTokens.SnowWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = if (isAr) "أهلاً بك في سكينة" else "Welcome to Sakinah",
                        color = DimensionTokens.SnowWhite,
                        fontFamily = InterDisplayFontFamily,
                        fontSize = if (metrics.isSmallPhone) 26.sp else 30.sp,
                        lineHeight = if (metrics.isSmallPhone) 32.sp else 36.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isAr) {
                            "خاص، يعمل بدون إنترنت، وبلا إعلانات."
                        } else {
                            "Private, offline-first, and ad-free."
                        },
                        color = DimensionTokens.Ash,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    SakinahGlassCard(isRaining = isRaining) {
                        WelcomeFeatureRow(
                            iconRes = SakinahIcons.Compass,
                            title = if (isAr) "مواقيت الصلاة والقبلة" else "Accurate Prayer Times & Qibla",
                            subtitle = if (isAr) "حساب فلكي محلي مع تنبيهات الأذان" else "On-device calculation with Adhan alerts"
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomeFeatureRow(
                            iconRes = SakinahIcons.BookOpenText,
                            title = if (isAr) "المصحف الشريف والقراء" else "King Fahd Mushaf & Reciters",
                            subtitle = if (isAr) "قراءة مريحة، تفسير، وتلاوة ٣٩ قارئاً" else "Clean Mushaf pages, Tafsir & 39 reciters"
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomeFeatureRow(
                            iconRes = SakinahIcons.ShieldCheck,
                            title = if (isAr) "الأذكار والأدعية والرقية" else "Athkar, Dua & Widgets",
                            subtitle = if (isAr) "تعمل دون إنترنت مع أدوات الشاشة الرئيسية" else "Works offline with 6 home screen widgets"
                        )
                    }
                }
            } else if (currentStep == 1) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isAr) "الأذونات والإعداد" else "Permissions & Setup",
                            color = DimensionTokens.SnowWhite,
                            fontFamily = InterDisplayFontFamily,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        )
                        Text(
                            text = if (isAr) {
                                "فعّل الأذونات اللازمة لدقة المواقيت وتنبيهات الأذان."
                            } else {
                                "Enable what you need for accurate times and reliable Adhan alerts."
                            },
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }

                    SakinahGlassCard(isRaining = isRaining) {
                        val hasManualLocation = !selectedLocation.isCurrentGps &&
                            !selectedLocation.name.equals("Set Location", ignoreCase = true) &&
                            !selectedLocation.name.equals("Current Location", ignoreCase = true) &&
                            !(selectedLocation.latitude == 0.0 && selectedLocation.longitude == 0.0)
                        val manualLocationLabel = SakinahLocalization.formatPreciseLocation(
                            name = selectedLocation.name,
                            country = selectedLocation.country,
                            language = language
                        )

                        WelcomePermissionRow(
                            iconRes = SakinahIcons.MapPin,
                            title = if (isAr) "الموقع الجغرافي" else "Location",
                            subtitle = if (!hasLocation && locationRequested) {
                                if (isAr) "تم رفض GPS — يمكنك اختيار مدينتك يدوياً أدناه"
                                else "GPS denied — select your city manually below"
                            } else {
                                if (isAr) "مواقيت الصلاة، القبلة والمساجد"
                                else "Local prayer times, Qibla & mosques"
                            },
                            granted = hasLocation,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = {
                                locationRequested = true
                                onRequestLocationPermission()
                            }
                        )
                        if (!hasLocation) {
                            HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                            WelcomeManualLocationRow(
                                title = if (isAr) "تحديد الموقع يدوياً" else "Select Location Manually",
                                subtitle = if (hasManualLocation) {
                                    manualLocationLabel
                                } else {
                                    if (isAr) "اختر مدينتك بدون الحاجة لـ GPS"
                                    else "Choose your city without GPS"
                                },
                                selected = hasManualLocation,
                                actionLabel = if (hasManualLocation) {
                                    if (isAr) "تغيير" else "Change"
                                } else {
                                    if (isAr) "اختيار" else "Choose"
                                },
                                onClick = onOpenManualLocation
                            )
                        }
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.Bell,
                            title = if (isAr) "الإشعارات" else "Notifications",
                            subtitle = if (isAr) "الأذان والأذكار والتذكيرات"
                            else "Adhan, Athkar & daily reminders",
                            granted = hasNotifications,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = onRequestNotificationPermission
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.Clock,
                            title = if (isAr) "التنبيهات الدقيقة" else "Exact Alarms",
                            subtitle = if (isAr) "تشغيل الأذان في وقته الدقيق"
                            else "Deliver Adhan on the exact minute",
                            granted = hasExactAlarms,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = ::requestExactAlarmPermission
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.ShieldCheck,
                            title = if (isAr) "العمل في الخلفية بلا قيود" else "Unrestricted Background Battery",
                            subtitle = if (isAr) "لإبقاء التنبيهات والإشعار الدائم نشطاً"
                            else "Keep alerts & live prayer bar active",
                            granted = isBatteryUnrestricted,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = {
                                PersistentPrayerService.requestIgnoreBatteryOptimizations(context)
                            }
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isAr) "الموارد الموصى بتحميلها" else "Recommended Downloads",
                            color = DimensionTokens.SnowWhite,
                            fontFamily = InterDisplayFontFamily,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        )
                        Text(
                            text = if (isAr) {
                                "نزّلها الآن لقراءة كاملة وسريعة دون إنترنت."
                            } else {
                                "Download for fast, complete offline reading."
                            },
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }

                    if (downloadError != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = downloadError.orEmpty(),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 12.sp
                            )
                        }
                    }

                    SakinahGlassCard(isRaining = isRaining) {
                        WelcomeAssetRow(
                            title = if (isAr) "خطوط المصحف" else "Mushaf Fonts",
                            subtitle = if (isAr) "52.0 م.ب · جميع صفحات المصحف" else "52.0 MB · All 604 Mushaf pages",
                            isDownloaded = mushafDone,
                            isDownloading = activeDownloadId == "mushaf_fonts",
                            progress = if (activeDownloadId == "mushaf_fonts") downloadProgress else 0f,
                            anyDownloading = activeDownloadId != null,
                            isAr = isAr,
                            onDownload = { startSingleDownload("mushaf_fonts") },
                            onCancel = ::cancelActiveDownload
                        )
                        TafsirBook.entries.forEach { book ->
                            HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                            val rowId = "tafsir_${book.id}"
                            WelcomeAssetRow(
                                title = book.localizedName(language),
                                subtitle = "${book.formattedSize(language)} · ${book.localizedDescription(language)}",
                                isDownloaded = downloadedTafsirs.contains(book),
                                isDownloading = activeDownloadId == rowId,
                                progress = if (activeDownloadId == rowId) downloadProgress else 0f,
                                anyDownloading = activeDownloadId != null,
                                isAr = isAr,
                                onDownload = { startSingleDownload(rowId) },
                                onCancel = ::cancelActiveDownload
                            )
                        }
                    }
                }
            }
        }

        // Bottom CTA
        val allRecommendedDone = mushafDone && TafsirBook.entries.all { downloadedTafsirs.contains(it) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            if (step == 2 && !allRecommendedDone) {
                val remainingMb = (if (!mushafDone) 52.0 else 0.0) +
                    TafsirBook.entries.filter { !downloadedTafsirs.contains(it) }.sumOf { it.estimatedSizeMb }
                val totalMbLabel = remainingMb.roundToInt()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pillShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                        .clickable(enabled = activeDownloadId == null) { startDownloadAllRecommended() }
                        .padding(vertical = 13.dp)
                ) {
                    Text(
                        text = if (activeDownloadId != null) {
                            val pct = (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                            if (isAr) "جاري التنزيل... $pct%" else "Downloading... $pct%"
                        } else {
                            if (isAr) "تنزيل الكل (~$totalMbLabel م.ب)" else "Download All (~$totalMbLabel MB)"
                        },
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(pillShape)
                    .background(DimensionTokens.SnowWhite)
                    .clickable {
                        when (step) {
                            0 -> step = 1
                            1 -> step = 2
                            else -> {
                                cancelActiveDownload()
                                onFinish()
                            }
                        }
                    }
                    .padding(vertical = 15.dp)
            ) {
                Text(
                    text = when (step) {
                        0 -> if (isAr) "ابدأ الآن" else "Get Started"
                        1 -> if (isAr) "التالي" else "Next"
                        else -> if (isAr) "المتابعة إلى سكينة" else "Continue to Sakinah"
                    },
                    color = DimensionTokens.Graphite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (step == 1) {
                Text(
                    text = if (isAr) "الإعداد لاحقاً" else "Set up later",
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(pillShape)
                        .clickable { step = 2 }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            } else if (step == 2) {
                Text(
                    text = if (isAr) "التنزيل لاحقاً من الإعدادات" else "Download later in Settings",
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(pillShape)
                        .clickable {
                            cancelActiveDownload()
                            onFinish()
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun WelcomeFeatureRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String
) {
    val badgeShape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(badgeShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = DimensionTokens.Ash,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun WelcomePermissionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
    allowLabel: String,
    grantedLabel: String,
    onClick: () -> Unit
) {
    val badgeShape = RoundedCornerShape(10.dp)
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(badgeShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = DimensionTokens.Ash,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(pillShape)
                .background(
                    if (granted) Color.White.copy(alpha = 0.12f)
                    else DimensionTokens.SnowWhite
                )
                .border(
                    width = 1.dp,
                    color = if (granted) DimensionTokens.HairlineBorder else DimensionTokens.SnowWhite,
                    shape = pillShape
                )
                .clickable(enabled = !granted, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (granted) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Check),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = if (granted) grantedLabel else allowLabel,
                color = if (granted) DimensionTokens.SnowWhite else DimensionTokens.Graphite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun WelcomeManualLocationRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val badgeShape = RoundedCornerShape(10.dp)
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(badgeShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.Compass),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = if (selected) DimensionTokens.Bone else DimensionTokens.Ash,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(pillShape)
                .background(Color.White.copy(alpha = if (selected) 0.14f else 0.10f))
                .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (selected) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Check),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = actionLabel,
                color = DimensionTokens.SnowWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun WelcomeAssetRow(
    title: String,
    subtitle: String,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    progress: Float,
    anyDownloading: Boolean,
    isAr: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                isDownloading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(pillShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                            .clickable(onClick = onCancel)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isAr) "إلغاء" else "Cancel",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                isDownloaded -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(pillShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Check),
                            contentDescription = null,
                            tint = DimensionTokens.SnowWhite,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAr) "مكتمل" else "Done",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                else -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(pillShape)
                            .background(
                                if (anyDownloading) Color.White.copy(alpha = 0.18f)
                                else DimensionTokens.SnowWhite
                            )
                            .clickable(enabled = !anyDownloading, onClick = onDownload)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isAr) "تنزيل" else "Download",
                            color = if (anyDownloading) DimensionTokens.Ash else DimensionTokens.Graphite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (isDownloading) {
            val clamped = progress.coerceIn(0.02f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(pillShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .height(4.dp)
                        .clip(pillShape)
                        .background(DimensionTokens.SnowWhite)
                )
            }
        }
    }
}
