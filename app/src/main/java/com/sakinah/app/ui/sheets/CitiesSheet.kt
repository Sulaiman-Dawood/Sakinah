package com.sakinah.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.sakinah.app.ui.components.SakinahIcons
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.SakinahLocalization
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesSheet(
    language: AppLanguage,
    searchResults: List<PrayerLocation>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectLocation: (PrayerLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val strings = SakinahLocalization.strings(language)
    val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(query) {
        delay(260)
        onSearchQueryChange(query)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DimensionTokens.Graphite,
        contentColor = DimensionTokens.Bone,
        shape = RoundedCornerShape(topStart = DimensionTokens.RadiusCard, topEnd = DimensionTokens.RadiusCard),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 3.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                    .background(DimensionTokens.HairlineBorder)
            )
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = strings.manualGeolocationLink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.4).sp,
                    color = DimensionTokens.Bone
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(strings.searchCityPlaceholder, color = DimensionTokens.Slate, fontSize = 14.sp)
                    },
                    leadingIcon = {
                        Icon(painter = painterResource(id = SakinahIcons.MagnifyingGlass), contentDescription = null, tint = DimensionTokens.Ash)
                    },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                strokeWidth = 1.8.dp,
                                color = DimensionTokens.SnowWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(painter = painterResource(id = SakinahIcons.Close), contentDescription = null, tint = DimensionTokens.Ash)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(DimensionTokens.RadiusUi),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DimensionTokens.Bone,
                        unfocusedTextColor = DimensionTokens.Bone,
                        focusedBorderColor = DimensionTokens.HairlineStrong,
                        unfocusedBorderColor = DimensionTokens.HairlineBorder,
                        focusedContainerColor = DimensionTokens.VoidCanvas,
                        unfocusedContainerColor = DimensionTokens.VoidCanvas
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    if (query.trim().length < 2) {
                        item {
                            Text(
                                text = strings.searchCityPlaceholder,
                                color = DimensionTokens.Ash,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                            )
                        }
                    } else if (!isSearching && searchResults.isEmpty()) {
                        item {
                            Text(
                                text = if (language == AppLanguage.ARABIC) "لم يتم العثور على نتائج" else "No matching locations found",
                                color = DimensionTokens.Ash,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                            )
                        }
                    } else {
                        items(searchResults, key = { it.id }) { city ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DimensionTokens.RadiusUi))
                                    .background(DimensionTokens.VoidCanvas)
                                    .border(1.dp, DimensionTokens.HairlineDivider, RoundedCornerShape(DimensionTokens.RadiusUi))
                                    .clickable {
                                        onSelectLocation(city)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = SakinahLocalization.localizeCityName(city.name, language),
                                        color = DimensionTokens.Bone,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(city.displaySubtitle, color = DimensionTokens.Ash, fontSize = 12.sp)
                                }
                                Icon(
                                    painter = painterResource(id = SakinahIcons.Plus),
                                    contentDescription = null,
                                    tint = DimensionTokens.SnowWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
