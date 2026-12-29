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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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

private enum class OnboardingStep {
    WELCOME,
    LOCATION,
    NOTIFICATIONS,
    EXACT_ALARMS,
    BATTERY,
    DOWNLOADS
}

private val GrantedGreen = Color(0xFF4ADE80)
private val GrantedGreenTint = Color(0x224ADE80)
private val GrantedGreenBorder = Color(0x554ADE80)

/**
 * First-launch Welcome & Step-by-Step Permissions onboarding flow layered over Sakinah's living sky.
 * Each permission is presented on its own focused page so setup feels calm, clear, and effortless.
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
    val haptic = LocalHapticFeedback.current
    val isAr = language == AppLanguage.ARABIC

    val steps = remember {
        buildList {
            add(OnboardingStep.WELCOME)
            add(OnboardingStep.LOCATION)
            add(OnboardingStep.NOTIFICATIONS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(OnboardingStep.EXACT_ALARMS)
            }
            add(OnboardingStep.BATTERY)
            add(OnboardingStep.DOWNLOADS)
        }
    }
    val permissionSteps = remember(steps) {
        steps.filter {
            it == OnboardingStep.LOCATION ||
                it == OnboardingStep.NOTIFICATIONS ||
                it == OnboardingStep.EXACT_ALARMS ||
                it == OnboardingStep.BATTERY
        }
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    var locationRequested by remember { mutableStateOf(false) }

    // Recommended offline downloads state
    var mushafDone by remember { mutableStateOf(false) }
    var downloadedTafsirs by remember { mutableStateOf<Set<TafsirBook>>(emptySet()) }
    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var refreshAssetsKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentStep, refreshAssetsKey) {
        if (currentStep == OnboardingStep.DOWNLOADS) {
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

    fun goNext() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (stepIndex < steps.lastIndex) {
            stepIndex += 1
        } else {
            cancelActiveDownload()
            onFinish()
        }
    }

    fun goBack() {
        if (stepIndex > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            stepIndex -= 1
        }
    }

    androidx.activity.compose.BackHandler(enabled = stepIndex > 0) {
        goBack()
    }

    val hasLocation = remember(permissionRefreshTrigger) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasManualLocation = !selectedLocation.isCurrentGps &&
        !selectedLocation.name.equals("Set Location", ignoreCase = true) &&
        !selectedLocation.name.equals("Current Location", ignoreCase = true) &&
        selectedLocation.name != "الموقع الحالي" &&
        !(selectedLocation.latitude == 0.0 && selectedLocation.longitude == 0.0)
    val locationReady = hasLocation || hasManualLocation
    val locationDisplayLabel = SakinahLocalization.formatPreciseLocation(
        name = selectedLocation.name,
        country = selectedLocation.country,
        language = language
    )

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
            // Top bar: Back button + Animated Step Dots + Language Switcher
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stepIndex > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, DimensionTokens.HairlineBorder, CircleShape)
                                .clickable { goBack() }
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isAr) SakinahIcons.CaretRight else SakinahIcons.CaretLeft
                                ),
                                contentDescription = if (isAr) "رجوع" else "Back",
                                tint = DimensionTokens.SnowWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        steps.indices.forEach { idx ->
                            val isActive = idx == stepIndex
                            val isPast = idx < stepIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (isActive) 22.dp else 6.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "step_dot_width_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(dotWidth)
                                    .clip(pillShape)
                                    .background(
                                        when {
                                            isActive -> DimensionTokens.SnowWhite
                                            isPast -> DimensionTokens.SnowWhite.copy(alpha = 0.55f)
                                            else -> DimensionTokens.SnowWhite.copy(alpha = 0.22f)
                                        }
                                    )
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (option == AppLanguage.ENGLISH) "EN" else "العربية",
                                color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Main Body with directional slide + fade animation
            AnimatedContent(
                targetState = stepIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    val dir = if (isAr) (if (forward) -1 else 1) else (if (forward) 1 else -1)
                    (slideInHorizontally(animationSpec = tween(280)) { fullWidth -> dir * (fullWidth / 4) } +
                        fadeIn(animationSpec = tween(260))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(220)) { fullWidth -> -dir * (fullWidth / 5) } +
                            fadeOut(animationSpec = tween(180)))
                },
                label = "onboarding_page_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { targetIdx ->
                val pageStep = steps[targetIdx.coerceIn(0, steps.lastIndex)]
                val permPosition = permissionSteps.indexOf(pageStep)
                val permStepBadge = if (permPosition >= 0) {
                    if (isAr) "الإذن ${permPosition + 1} من ${permissionSteps.size}"
                    else "PERMISSION ${permPosition + 1} OF ${permissionSteps.size}"
                } else {
                    ""
                }

                when (pageStep) {
                    OnboardingStep.WELCOME -> {
                        WelcomeIntroPage(
                            isAr = isAr,
                            isRaining = isRaining,
                            isSmallPhone = metrics.isSmallPhone
                        )
                    }

                    OnboardingStep.LOCATION -> {
                        PermissionSpotlightPage(
                            stepLabel = permStepBadge,
                            iconRes = SakinahIcons.MapPin,
                            title = if (isAr) "الموقع الجغرافي" else "Location",
                            description = if (isAr) {
                                "يُستخدم محلياً على جهازك لحساب مواقيت الصلاة بدقة، اتجاه القبلة، والمساجد القريبة — ويعمل حتى بدون إنترنت."
                            } else {
                                "Used on-device to calculate exact prayer times, Qibla direction, and nearby mosques — even while offline."
                            },
                            granted = locationReady,
                            grantedText = when {
                                hasLocation && locationDisplayLabel.isNotBlank() &&
                                    !locationDisplayLabel.equals("Set Location", ignoreCase = true) ->
                                    if (isAr) "تم التفعيل · $locationDisplayLabel" else "Enabled · $locationDisplayLabel"
                                hasLocation ->
                                    if (isAr) "تم تفعيل الموقع الجغرافي" else "GPS Location Enabled"
                                hasManualLocation ->
                                    if (isAr) "تم الاختيار · $locationDisplayLabel" else "Selected · $locationDisplayLabel"
                                else -> ""
                            },
                            warningText = if (!locationReady && locationRequested) {
                                if (isAr) "تم رفض إذن GPS — يمكنك اختيار مدينتك يدوياً أدناه."
                                else "GPS permission denied — you can select your city manually below."
                            } else null,
                            highlights = listOf(
                                SakinahIcons.Clock to (if (isAr) "مواقيت صلاة دقيقة حسب موقعك" else "Exact local prayer schedule"),
                                SakinahIcons.Compass to (if (isAr) "بوصلة قبلة دقيقة دون إنترنت" else "Accurate offline Qibla compass"),
                                SakinahIcons.ShieldCheck to (if (isAr) "لا يتم إرسال موقعك لأي خادم تتبع" else "Never tracked or sold — stays private")
                            ),
                            isRaining = isRaining
                        )
                    }

                    OnboardingStep.NOTIFICATIONS -> {
                        PermissionSpotlightPage(
                            stepLabel = permStepBadge,
                            iconRes = SakinahIcons.Bell,
                            title = if (isAr) "الإشعارات والتنبيهات" else "Notifications",
                            description = if (isAr) {
                                "اسمح بالإشعارات لتصلك تنبيهات الأذان، الأذكار اليومية، وتذكير الورد القرآني بهدوء ودون تكدّس."
                            } else {
                                "Allow notifications for timely Adhan alerts, daily Athkar, and Quran Wird reminders — clean and never cluttered."
                            },
                            granted = hasNotifications,
                            grantedText = if (isAr) "تم تفعيل الإشعارات بنجاح" else "Notifications Enabled",
                            warningText = null,
                            highlights = listOf(
                                SakinahIcons.Bell to (if (isAr) "أذان وتكبيرات بأصوات المؤذنين" else "Adhan & Takbiratayn prayer alerts"),
                                SakinahIcons.Sun to (if (isAr) "أذكار الصباح والمساء والصلاة على النبي ﷺ" else "Morning, Evening Athkar & Salawat"),
                                SakinahIcons.BookOpenText to (if (isAr) "تذكير الورد اليومي وسورة الكهف" else "Daily Khatmah & Surah Al-Kahf")
                            ),
                            isRaining = isRaining
                        )
                    }

                    OnboardingStep.EXACT_ALARMS -> {
                        PermissionSpotlightPage(
                            stepLabel = permStepBadge,
                            iconRes = SakinahIcons.Clock,
                            title = if (isAr) "التنبيهات الدقيقة" else "Exact Alarms",
                            description = if (isAr) {
                                "يمنح سكينة القدرة على إطلاق الأذان في الدقيقة المحددة تماماً دون أن يؤخره النظام أثناء وضع السكون."
                            } else {
                                "Lets Sakinah deliver Adhan on the exact minute without Android delaying alerts during Doze mode."
                            },
                            granted = hasExactAlarms,
                            grantedText = if (isAr) "التنبيهات الدقيقة مفعّلة" else "Exact Alarms Enabled",
                            warningText = null,
                            highlights = listOf(
                                SakinahIcons.Clock to (if (isAr) "انطلاق الأذان على الدقيقة تماماً" else "On-the-minute Adhan delivery"),
                                SakinahIcons.MoonStars to (if (isAr) "دقة عالية لصلاة الفجر وقيام الليل" else "Reliable Fajr & Qiyam wake-ups")
                            ),
                            isRaining = isRaining
                        )
                    }

                    OnboardingStep.BATTERY -> {
                        PermissionSpotlightPage(
                            stepLabel = permStepBadge,
                            iconRes = SakinahIcons.ShieldCheck,
                            title = if (isAr) "العمل في الخلفية بلا قيود" else "Unrestricted Battery",
                            description = if (isAr) {
                                "استثناء سكينة من قيود البطارية يحافظ على دقة الأذان، تحديث أدوات الشاشة الرئيسية، والإشعار الدائم."
                            } else {
                                "Exempting Sakinah from aggressive battery limits keeps Adhan alerts, home widgets, and the live prayer bar reliable."
                            },
                            granted = isBatteryUnrestricted,
                            grantedText = if (isAr) "العمل في الخلفية مفعّل بلا قيود" else "Unrestricted Background Enabled",
                            warningText = null,
                            highlights = listOf(
                                SakinahIcons.Bell to (if (isAr) "منع إيقاف تنبيهات الصلاة في الخلفية" else "Prevents missed prayer alerts"),
                                SakinahIcons.SquaresFour to (if (isAr) "تحديث مستمر للويدجت وشريط الصلاة" else "Live prayer countdown & widgets")
                            ),
                            isRaining = isRaining
                        )
                    }

                    OnboardingStep.DOWNLOADS -> {
                        RecommendedDownloadsPage(
                            language = language,
                            isAr = isAr,
                            isRaining = isRaining,
                            mushafDone = mushafDone,
                            downloadedTafsirs = downloadedTafsirs,
                            activeDownloadId = activeDownloadId,
                            downloadProgress = downloadProgress,
                            downloadError = downloadError,
                            onStartSingle = ::startSingleDownload,
                            onCancel = ::cancelActiveDownload
                        )
                    }
                }
            }

            // Bottom Action Area tailored per page
            val allRecommendedDone = mushafDone && TafsirBook.entries.all { downloadedTafsirs.contains(it) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                when (currentStep) {
                    OnboardingStep.WELCOME -> {
                        PrimaryOnboardingButton(
                            label = if (isAr) "ابدأ الإعداد" else "Get Started",
                            onClick = ::goNext
                        )
                    }

                    OnboardingStep.LOCATION -> {
                        if (locationReady) {
                            PrimaryOnboardingButton(
                                label = if (isAr) "التالي" else "Continue",
                                onClick = ::goNext
                            )
                            if (!hasLocation) {
                                SecondaryOnboardingButton(
                                    label = if (isAr) "تغيير المدينة" else "Change City",
                                    onClick = onOpenManualLocation
                                )
                            }
                        } else {
                            PrimaryOnboardingButton(
                                label = if (isAr) "السماح بالموقع (GPS)" else "Allow Location",
                                onClick = {
                                    locationRequested = true
                                    onRequestLocationPermission()
                                }
                            )
                            SecondaryOnboardingButton(
                                label = if (isAr) "اختيار المدينة يدوياً" else "Select City Manually",
                                onClick = onOpenManualLocation
                            )
                            SkipOnboardingLink(
                                label = if (isAr) "تخطي الآن" else "Skip for now",
                                onClick = ::goNext
                            )
                        }
                    }

                    OnboardingStep.NOTIFICATIONS -> {
                        if (hasNotifications) {
                            PrimaryOnboardingButton(
                                label = if (isAr) "التالي" else "Continue",
                                onClick = ::goNext
                            )
                        } else {
                            PrimaryOnboardingButton(
                                label = if (isAr) "السماح بالإشعارات" else "Allow Notifications",
                                onClick = onRequestNotificationPermission
                            )
                            SkipOnboardingLink(
                                label = if (isAr) "تخطي الآن" else "Skip for now",
                                onClick = ::goNext
                            )
                        }
                    }

                    OnboardingStep.EXACT_ALARMS -> {
                        if (hasExactAlarms) {
                            PrimaryOnboardingButton(
                                label = if (isAr) "التالي" else "Continue",
                                onClick = ::goNext
                            )
                        } else {
                            PrimaryOnboardingButton(
                                label = if (isAr) "السماح بالتنبيهات الدقيقة" else "Allow Exact Alarms",
                                onClick = ::requestExactAlarmPermission
                            )
                            SkipOnboardingLink(
                                label = if (isAr) "تخطي الآن" else "Skip for now",
                                onClick = ::goNext
                            )
                        }
                    }

                    OnboardingStep.BATTERY -> {
                        if (isBatteryUnrestricted) {
                            PrimaryOnboardingButton(
                                label = if (isAr) "التالي" else "Continue",
                                onClick = ::goNext
                            )
                        } else {
                            PrimaryOnboardingButton(
                                label = if (isAr) "السماح بالعمل في الخلفية" else "Allow Unrestricted",
                                onClick = {
                                    PersistentPrayerService.requestIgnoreBatteryOptimizations(context)
                                }
                            )
                            SkipOnboardingLink(
                                label = if (isAr) "تخطي الآن" else "Skip for now",
                                onClick = ::goNext
                            )
                        }
                    }

                    OnboardingStep.DOWNLOADS -> {
                        if (!allRecommendedDone) {
                            val remainingMb = (if (!mushafDone) 52.0 else 0.0) +
                                TafsirBook.entries.filter { !downloadedTafsirs.contains(it) }.sumOf { it.estimatedSizeMb }
                            val totalMbLabel = remainingMb.roundToInt()
                            SecondaryOnboardingButton(
                                label = if (activeDownloadId != null) {
                                    val pct = (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                                    if (isAr) "جاري التنزيل... $pct%" else "Downloading... $pct%"
                                } else {
                                    if (isAr) "تنزيل الكل (~$totalMbLabel م.ب)" else "Download All (~$totalMbLabel MB)"
                                },
                                enabled = activeDownloadId == null,
                                onClick = ::startDownloadAllRecommended
                            )
                        }
                        PrimaryOnboardingButton(
                            label = if (isAr) "المتابعة إلى سكينة" else "Continue to Sakinah",
                            onClick = {
                                cancelActiveDownload()
                                onFinish()
                            }
                        )
                        if (!allRecommendedDone) {
                            SkipOnboardingLink(
                                label = if (isAr) "التنزيل لاحقاً من الإعدادات" else "Download later in Settings",
                                onClick = {
                                    cancelActiveDownload()
                                    onFinish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeIntroPage(
    isAr: Boolean,
    isRaining: Boolean,
    isSmallPhone: Boolean
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        OnboardingHeroEmblem(
            iconRes = SakinahIcons.MoonStars,
            granted = false
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Subtle serene tagline pill
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(Color.White.copy(alpha = 0.09f))
                .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isAr) "بلا إعلانات · يعمل دون إنترنت" else "PRIVATE · OFFLINE-FIRST · AD-FREE",
                color = DimensionTokens.Bone,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isAr) 0.sp else 1.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (isAr) "أهلاً بك في سكينة" else "Welcome to Sakinah",
            color = DimensionTokens.SnowWhite,
            fontFamily = InterDisplayFontFamily,
            fontSize = if (isSmallPhone) 28.sp else 32.sp,
            lineHeight = if (isSmallPhone) 34.sp else 38.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (isAr) 0.sp else (-0.4).sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isAr) {
                "رفيقك اليومي الهادئ للصلاة والقرآن والأذكار."
            } else {
                "Your calm daily companion for prayer, Quran, and remembrance."
            },
            color = DimensionTokens.Ash,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        )

        Spacer(modifier = Modifier.height(26.dp))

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
                title = if (isAr) "الأذكار والأدعية والويدجت" else "Athkar, Dua & Widgets",
                subtitle = if (isAr) "تعمل دون إنترنت مع ٦ أدوات للشاشة الرئيسية" else "Works offline with 6 home screen widgets"
            )
        }
    }
}

@Composable
private fun PermissionSpotlightPage(
    stepLabel: String,
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    granted: Boolean,
    grantedText: String,
    warningText: String?,
    highlights: List<Pair<Int, String>>,
    isRaining: Boolean
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        OnboardingHeroEmblem(
            iconRes = iconRes,
            granted = granted
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (stepLabel.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stepLabel,
                    color = DimensionTokens.Bone,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = title,
            color = DimensionTokens.SnowWhite,
            fontFamily = InterDisplayFontFamily,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = description,
            color = DimensionTokens.Ash,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )

        if (granted && grantedText.isNotBlank()) {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(pillShape)
                    .background(GrantedGreenTint)
                    .border(1.dp, GrantedGreenBorder, pillShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Check),
                    contentDescription = null,
                    tint = GrantedGreen,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = grantedText,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (!warningText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = warningText,
                    color = DimensionTokens.Bone,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        SakinahGlassCard(isRaining = isRaining) {
            highlights.forEachIndexed { index, (itemIcon, text) ->
                if (index > 0) {
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(9.dp))
                    ) {
                        Icon(
                            painter = painterResource(id = itemIcon),
                            contentDescription = null,
                            tint = DimensionTokens.SnowWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = text,
                        color = DimensionTokens.Bone,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedDownloadsPage(
    language: AppLanguage,
    isAr: Boolean,
    isRaining: Boolean,
    mushafDone: Boolean,
    downloadedTafsirs: Set<TafsirBook>,
    activeDownloadId: String?,
    downloadProgress: Float,
    downloadError: String?,
    onStartSingle: (String) -> Unit,
    onCancel: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isAr) "الموارد الموصى بتحميلها" else "Offline Library",
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isAr) {
                    "نزّل خطوط المصحف والتفاسير الآن لقراءة كاملة وسريعة دون إنترنت."
                } else {
                    "Download Mushaf fonts and Tafsir books now for fast, complete offline reading."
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
                    text = downloadError,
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
                onDownload = { onStartSingle("mushaf_fonts") },
                onCancel = onCancel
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
                    onDownload = { onStartSingle(rowId) },
                    onCancel = onCancel
                )
            }
        }
    }
}

@Composable
private fun OnboardingHeroEmblem(
    @DrawableRes iconRes: Int,
    granted: Boolean
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(104.dp)
    ) {
        // Outer luminous radial halo
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (granted) GrantedGreen.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Frosted inner emblem circle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(
                    if (granted) GrantedGreenTint else Color.White.copy(alpha = 0.10f)
                )
                .border(
                    width = 1.dp,
                    color = if (granted) GrantedGreenBorder else DimensionTokens.HairlineStrong,
                    shape = CircleShape
                )
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (granted) GrantedGreen else DimensionTokens.SnowWhite,
                modifier = Modifier.size(32.dp)
            )
        }
        if (granted) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(GrantedGreen)
                    .border(2.dp, DimensionTokens.Graphite, CircleShape)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Check),
                    contentDescription = null,
                    tint = DimensionTokens.Graphite,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun PrimaryOnboardingButton(
    label: String,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(DimensionTokens.SnowWhite)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp)
    ) {
        Text(
            text = label,
            color = DimensionTokens.Graphite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SecondaryOnboardingButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(Color.White.copy(alpha = if (enabled) 0.12f else 0.06f))
            .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 13.dp)
    ) {
        Text(
            text = label,
            color = if (enabled) DimensionTokens.SnowWhite else DimensionTokens.Ash,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SkipOnboardingLink(
    label: String,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Text(
        text = label,
        color = DimensionTokens.Ash,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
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
                            .background(GrantedGreenTint)
                            .border(1.dp, GrantedGreenBorder, pillShape)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Check),
                            contentDescription = null,
                            tint = GrantedGreen,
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
