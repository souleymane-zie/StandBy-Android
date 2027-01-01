package com.standby.ios.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.standby.ios.R
import com.standby.ios.data.model.NightModeMode
import com.standby.ios.ui.theme.StandByColors
import com.standby.ios.viewmodel.StandByViewModel

@Composable
fun SettingsScreen(
    viewModel: StandByViewModel,
    onBack: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasLocation by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val hasCalendar by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
    val searchResults by viewModel.citySearchResults.collectAsStateWithLifecycle()
    val worldResults by viewModel.worldCitySearchResults.collectAsStateWithLifecycle()
    val ambientLux by viewModel.ambientLux.collectAsStateWithLifecycle()

    var cityQuery by remember { mutableStateOf("") }
    var worldQuery by remember { mutableStateOf("") }
    var stockDraft by remember { mutableStateOf("") }
    val sampleTitle = stringResource(R.string.notification_sample_title)
    val sampleBody = stringResource(R.string.notification_sample_body)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StandByColors.OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.settings_title),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Clock & Weather Section
        SectionHeader(stringResource(R.string.section_clock))
        SettingsCard {
            ToggleRow(
                title = stringResource(R.string.setting_24_hour),
                checked = settings.use24Hour,
                onCheckedChange = viewModel::setUse24Hour
            )
            Divider()
            ToggleRow(
                title = stringResource(R.string.setting_smooth_sweep),
                checked = settings.smoothSweep,
                onCheckedChange = viewModel::setSmoothSweep
            )
            Divider()
            ToggleRow(
                title = stringResource(R.string.setting_unit_celsius),
                checked = settings.useCelsius,
                onCheckedChange = viewModel::setUseCelsius
            )
            Divider()
            ToggleRow(
                title = stringResource(R.string.setting_use_gps),
                checked = settings.useGpsLocation,
                onCheckedChange = viewModel::setUseGps
            )
            Divider()
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "${stringResource(R.string.setting_search_city)}: ${settings.selectedCityName}",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        placeholder = { Text(stringResource(R.string.setting_search_city_hint), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.searchCities(cityQuery) },
                        colors = ButtonDefaults.buttonColors(containerColor = StandByColors.AppleBlue)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                    }
                }
                if (searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    searchResults.forEach { res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable {
                                    viewModel.selectCity(res)
                                    cityQuery = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = listOf(res.name, res.region, res.country)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", "),
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }

        // Night Mode Section
        SectionHeader(stringResource(R.string.section_night_mode))
        SettingsCard {
            val modes = listOf(
                NightModeMode.AUTO_SENSOR to stringResource(R.string.setting_night_auto),
                NightModeMode.SCHEDULED to stringResource(R.string.setting_night_scheduled),
                NightModeMode.ALWAYS_ON to stringResource(R.string.setting_night_always),
                NightModeMode.OFF to stringResource(R.string.setting_night_off)
            )
            modes.forEachIndexed { idx, (mode, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setNightModeMode(mode) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = Color.White, fontSize = 15.sp)
                    Text(
                        text = if (settings.nightModeMode == mode) "✓" else "",
                        color = StandByColors.AppleRed,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (idx < modes.lastIndex) Divider()
            }

            if (settings.nightModeMode == NightModeMode.AUTO_SENSOR) {
                Divider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.setting_night_threshold), color = Color.White, fontSize = 14.sp)
                        Text(
                            text = "${settings.nightModeLuxThreshold.toInt()} lux" +
                                (ambientLux?.let { " (${it.toInt()} now)" } ?: ""),
                            color = StandByColors.AppleRed,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = settings.nightModeLuxThreshold,
                        onValueChange = viewModel::setNightLuxThreshold,
                        valueRange = 1f..50f,
                        colors = SliderDefaults.colors(
                            thumbColor = StandByColors.AppleRed,
                            activeTrackColor = StandByColors.AppleRed
                        )
                    )
                }
            }

            if (settings.nightModeMode == NightModeMode.SCHEDULED) {
                Divider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.setting_night_schedule)}: " +
                            "${settings.nightScheduleStartHour}:00 → ${settings.nightScheduleEndHour}:00",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            viewModel.setNightSchedule(
                                (settings.nightScheduleStartHour + 1) % 24,
                                settings.nightScheduleEndHour
                            )
                        }) { Text("+Start") }
                        Button(onClick = {
                            viewModel.setNightSchedule(
                                settings.nightScheduleStartHour,
                                (settings.nightScheduleEndHour + 1) % 24
                            )
                        }) { Text("+End") }
                    }
                }
            }
        }

        // Display Section
        SectionHeader(stringResource(R.string.section_display))
        SettingsCard {
            ToggleRow(
                title = stringResource(R.string.setting_burn_in),
                subtitle = stringResource(R.string.setting_burn_in_desc),
                checked = settings.burnInShiftEnabled,
                onCheckedChange = viewModel::setBurnInShiftEnabled
            )
            Divider()
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.setting_dim_brightness), color = Color.White, fontSize = 15.sp)
                    Text("${(settings.standbyBrightness * 100).toInt()}%", color = StandByColors.TextSecondary)
                }
                Slider(
                    value = settings.standbyBrightness,
                    onValueChange = viewModel::setStandbyBrightness,
                    valueRange = 0.15f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = StandByColors.AppleOrange
                    )
                )
            }
        }

        // Notifications & Privacy Section
        SectionHeader(stringResource(R.string.section_privacy))
        SettingsCard {
            ToggleRow(
                title = stringResource(R.string.setting_show_notifications),
                checked = settings.showNotifications,
                onCheckedChange = viewModel::setShowNotifications
            )
            Divider()
            ToggleRow(
                title = stringResource(R.string.setting_tap_preview),
                subtitle = stringResource(R.string.setting_tap_preview_desc),
                checked = settings.tapToPreviewOnly,
                onCheckedChange = viewModel::setTapToPreviewOnly
            )
            Divider()
            ActionRow(
                title = stringResource(R.string.setting_demo_notification),
                badge = stringResource(R.string.open),
                onClick = {
                    viewModel.triggerSampleNotification(sampleTitle, sampleBody)
                    onBack()
                }
            )
        }

        // Photos Clock Position Section
        SectionHeader(stringResource(R.string.photo_pos_label))
        SettingsCard {
            val positions = listOf(
                com.standby.ios.data.model.PhotoClockPosition.TOP_RIGHT to stringResource(R.string.photo_pos_top_right),
                com.standby.ios.data.model.PhotoClockPosition.TOP_LEFT to stringResource(R.string.photo_pos_top_left),
                com.standby.ios.data.model.PhotoClockPosition.CENTER to stringResource(R.string.photo_pos_center),
                com.standby.ios.data.model.PhotoClockPosition.HIDDEN to stringResource(R.string.photo_pos_hidden)
            )
            positions.forEachIndexed { idx, (pos, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setPhotoClockPosition(pos) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = Color.White, fontSize = 15.sp)
                    Text(
                        text = if (settings.photoClockPosition == pos) "✓" else "",
                        color = StandByColors.AppleOrange,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (idx < positions.lastIndex) Divider()
            }
        }

        // Stocks & Crypto Section
        SectionHeader(stringResource(R.string.section_stocks))
        SettingsCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = stockDraft,
                        onValueChange = { stockDraft = it },
                        placeholder = { Text(stringResource(R.string.stocks_add_symbol), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            viewModel.addStockSymbol(stockDraft)
                            stockDraft = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StandByColors.AppleGreen)
                    ) {
                        Text(stringResource(R.string.add), color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
                settings.stockSymbols.forEach { sym ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sym, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (settings.stockSymbols.size > 1) {
                            Text(
                                text = "✕",
                                color = StandByColors.AppleRed,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { viewModel.removeStockSymbol(sym) }
                                    .padding(horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // World Clock Cities Section
        SectionHeader(stringResource(R.string.section_world_clocks))
        SettingsCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = worldQuery,
                        onValueChange = { worldQuery = it },
                        placeholder = { Text(stringResource(R.string.world_add_city_hint), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.searchWorldCities(worldQuery) },
                        colors = ButtonDefaults.buttonColors(containerColor = StandByColors.AppleBlue)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                    }
                }
                if (worldResults.isNotEmpty()) {
                    worldResults.forEach { res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StandByColors.AppleBlue.copy(alpha = 0.16f))
                                .clickable {
                                    viewModel.addWorldCity(res)
                                    worldQuery = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "+ " + listOf(res.name, res.region, res.country)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", "),
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                settings.worldCities.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(c.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(c.timeZoneId, color = StandByColors.TextSecondary, fontSize = 11.sp)
                        }
                        if (settings.worldCities.size > 1) {
                            Text(
                                text = "✕",
                                color = StandByColors.AppleRed,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { viewModel.removeWorldCity(c.id) }
                                    .padding(horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // System Integration Section
        SectionHeader(stringResource(R.string.section_system))
        SettingsCard {
            ActionRow(
                title = stringResource(R.string.setting_screen_saver),
                subtitle = stringResource(R.string.setting_screen_saver_desc),
                badge = stringResource(R.string.open),
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                }
            )
            Divider()
            ActionRow(
                title = stringResource(R.string.setting_location_perm),
                badge = if (hasLocation) stringResource(R.string.granted) else stringResource(R.string.grant),
                onClick = onRequestLocationPermission
            )
            Divider()
            ActionRow(
                title = stringResource(R.string.setting_calendar_perm),
                badge = if (hasCalendar) stringResource(R.string.granted) else stringResource(R.string.grant),
                onClick = onRequestCalendarPermission
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = StandByColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StandByColors.SurfaceCard)
    ) {
        content()
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        color = StandByColors.Divider,
        thickness = 0.7.dp,
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = StandByColors.TextSecondary, fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = StandByColors.AppleGreen
            )
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String? = null,
    badge: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = StandByColors.TextSecondary, fontSize = 12.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(badge, color = StandByColors.AppleBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = StandByColors.TextTertiary
            )
        }
    }
}
