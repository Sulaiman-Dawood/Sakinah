package com.sakinah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterFontFamily

/**
 * Unified pill-shaped search input used across every page and modal sheet in Sakinah.
 */
@Composable
fun SakinahSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onDarkSheet: Boolean = false
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    val bgColor = if (onDarkSheet) Color(0xFF1A1A1A) else DimensionTokens.GlassCardComposite
    val borderColor = if (onDarkSheet) Color(0xFF2C2C2C) else DimensionTokens.HairlineBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(
            painter = painterResource(id = SakinahIcons.MagnifyingGlass),
            contentDescription = null,
            tint = DimensionTokens.Ash,
            modifier = Modifier.size(16.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = DimensionTokens.Ash,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = 1.8.dp,
                color = DimensionTokens.SnowWhite,
                modifier = Modifier.size(15.dp)
            )
        } else if (query.isNotEmpty()) {
            Icon(
                painter = painterResource(id = SakinahIcons.Close),
                contentDescription = null,
                tint = DimensionTokens.Ash,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}
