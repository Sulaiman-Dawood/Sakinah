package com.sakinah.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.WidgetStyle
import com.sakinah.app.ui.components.SakinahIcons
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.SakinahTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight widget style picker launched when long-pressing any placed Sakinah widget
 * and tapping Edit/Reconfigure on Android 12+.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val settingsRepo = SettingsRepository(applicationContext)

        setContent {
            SakinahTheme {
                val scope = rememberCoroutineScope()
                var lang by remember { mutableStateOf(AppLanguage.ENGLISH) }
                var selectedStyle by remember { mutableStateOf(WidgetStyle.FROSTED_GLASS) }

                LaunchedEffect(Unit) {
                    val settings = settingsRepo.settingsFlow.first()
                    lang = settings.language
                    selectedStyle = SakinahWidgetUpdater.getEffectiveStyleForWidget(
                        applicationContext,
                        appWidgetId,
                        settings.widgetStyle
                    )
                }

                val isAr = lang == AppLanguage.ARABIC
                val layoutDir = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr

                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0A0A))
                            .systemBarsPadding()
                            .padding(20.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF141414))
                                .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(24.dp))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isAr) "سكينة" else "Sakinah",
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isAr) "مظهر الودجت" else "Widget Style",
                                    color = DimensionTokens.SnowWhite,
                                    fontFamily = InterDisplayFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                WidgetStyle.entries.forEach { style ->
                                    val active = style == selectedStyle
                                    val swatchBrush = when (style) {
                                        WidgetStyle.FROSTED_GLASS -> Brush.verticalGradient(
                                            listOf(Color(0xB3282828), Color(0xB3141414))
                                        )
                                        WidgetStyle.DYNAMIC_SKY -> Brush.verticalGradient(
                                            listOf(Color(0xFF155AA2), Color(0xFF539BE0), Color(0xFFD99581))
                                        )
                                        WidgetStyle.PURE_MONOCHROME -> Brush.verticalGradient(
                                            listOf(Color(0xFF111111), Color(0xFF090909))
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f))
                                            .border(
                                                1.dp,
                                                if (active) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable { selectedStyle = style }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(swatchBrush)
                                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                        )
                                        Text(
                                            text = style.localizedLabel(lang),
                                            color = DimensionTokens.SnowWhite,
                                            fontSize = 15.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (active) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(DimensionTokens.SnowWhite)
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
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(999.dp))
                                        .clickable {
                                            scope.launch {
                                                SakinahWidgetUpdater.setPerWidgetStyleOverride(
                                                    applicationContext,
                                                    appWidgetId,
                                                    selectedStyle
                                                )
                                                SakinahWidgetUpdater.updateSingleWidget(applicationContext, appWidgetId)
                                                setResult(
                                                    Activity.RESULT_OK,
                                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                                )
                                                finish()
                                            }
                                        }
                                        .padding(vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "لهذا فقط" else "This Widget",
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(DimensionTokens.SnowWhite)
                                        .clickable {
                                            scope.launch {
                                                SakinahWidgetUpdater.clearPerWidgetOverrides(applicationContext)
                                                settingsRepo.setWidgetStyle(selectedStyle)
                                                SakinahWidgetUpdater.updateAllWidgetsSuspend(applicationContext)
                                                setResult(
                                                    Activity.RESULT_OK,
                                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                                )
                                                finish()
                                            }
                                        }
                                        .padding(vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "تطبيق على الكل" else "Apply to All",
                                        color = DimensionTokens.Graphite,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
