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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.core.content.ContextCompat
import com.sakinah.app.data.notification.PersistentPrayerService
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily

/**
 * First-launch Welcome & Permissions onboarding flow layered over Sakinah's living sky.
 * Step 0: Language selection & concise app overview.
 * Step 1: Essential permissions (Location, Notifications, Exact Alarms, Always-On Live Bar).
 */
@Composable
fun WelcomeOnboardingScreen(
    language: AppLanguage,
    persistentNotificationEnabled: Boolean,
    isRaining: Boolean,
    permissionRefreshTrigger: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTogglePersistentNotification: (Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.ARABIC
    var step by remember { mutableIntStateOf(0) }

    androidx.activity.compose.BackHandler(enabled = step > 0) {
        step = 0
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

    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: Language Switcher + Step Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..1).forEach { idx ->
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
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.8).sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isAr) {
                            "مواقيت الصلاة، المصحف الشريف، الأذكار، والقبلة — بدون إعلانات أو تتبع."
                        } else {
                            "Prayer times, the Mushaf, Athkar, and Qibla — private, offline-first, and ad-free."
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
                            subtitle = if (isAr) "قراءة مريحة، تفسير، وتلاوة ٢٠ قارئاً" else "Clean Mushaf pages, Tafsir & 20 reciters"
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomeFeatureRow(
                            iconRes = SakinahIcons.ShieldCheck,
                            title = if (isAr) "الأذكار والأدعية والرقية" else "Athkar, Dua & Widgets",
                            subtitle = if (isAr) "تعمل دون إنترنت مع أدوات الشاشة الرئيسية" else "Works offline with 6 home screen widgets"
                        )
                    }
                }
            } else {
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
                            letterSpacing = (-0.7).sp
                        )
                        Text(
                            text = if (isAr) {
                                "فعّل الأذونات التالية لحساب المواقيت بدقة وتشغيل تنبيهات الأذان في وقتها."
                            } else {
                                "Allow these permissions so Sakinah can calculate local times and deliver Adhan alerts reliably on time."
                            },
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }

                    SakinahGlassCard(isRaining = isRaining) {
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.MapPin,
                            title = if (isAr) "الموقع الجغرافي" else "Location",
                            subtitle = if (isAr) "لمواقيت الصلاة الدقيقة، القبلة والمساجد القريبة"
                            else "Accurate local prayer times, Qibla & nearby mosques",
                            granted = hasLocation,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = onRequestLocationPermission
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.Bell,
                            title = if (isAr) "الإشعارات" else "Notifications",
                            subtitle = if (isAr) "لتنبيهات الأذان والأذكار والتذكيرات اليومية"
                            else "For Adhan alerts, Athkar & daily reminders",
                            granted = hasNotifications,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = onRequestNotificationPermission
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.Clock,
                            title = if (isAr) "التنبيهات الدقيقة" else "Exact Alarms",
                            subtitle = if (isAr) "لتشغيل الأذان في الدقيقة المحددة دون تأخير"
                            else "Deliver prayer alerts on the exact minute",
                            granted = hasExactAlarms,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = ::requestExactAlarmPermission
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        WelcomePermissionRow(
                            iconRes = SakinahIcons.ShieldCheck,
                            title = if (isAr) "العمل في الخلفية بلا قيود" else "Unrestricted Background Battery",
                            subtitle = if (isAr) "يحافظ على موثوقية تنبيهات الأذان وتحديثات الصلاة في الخلفية"
                            else "Keeps Adhan alerts and background prayer updates reliable",
                            granted = isBatteryUnrestricted,
                            allowLabel = if (isAr) "سماح" else "Allow",
                            grantedLabel = if (isAr) "مفعّل" else "Allowed",
                            onClick = {
                                PersistentPrayerService.requestIgnoreBatteryOptimizations(context)
                            }
                        )
                    }
                }
            }
        }

        // Bottom CTA
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(pillShape)
                    .background(DimensionTokens.SnowWhite)
                    .clickable {
                        if (step == 0) step = 1 else onFinish()
                    }
                    .padding(vertical = 15.dp)
            ) {
                Text(
                    text = if (step == 0) {
                        if (isAr) "ابدأ الآن" else "Get Started"
                    } else {
                        if (isAr) "المتابعة إلى سكينة" else "Continue to Sakinah"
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
                        .clickable(onClick = onFinish)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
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
