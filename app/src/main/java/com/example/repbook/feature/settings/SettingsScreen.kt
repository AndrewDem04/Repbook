package com.example.repbook.feature.settings

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.repbook.BuildConfig
import com.example.repbook.R
import com.example.repbook.core.data.Settings
import com.example.repbook.core.data.SettingsRepository
import com.example.repbook.core.data.ThemeSetting
import com.example.repbook.core.designsystem.RepbookCard
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.designsystem.ScreenHeader
import com.example.repbook.core.designsystem.ScreenList
import com.example.repbook.core.designsystem.SectionHeading
import com.example.repbook.navigation.appViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<Settings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    fun setKeepScreenOn(on: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepScreenOn(on) }
    }

    fun setTheme(theme: ThemeSetting) {
        viewModelScope.launch { settingsRepository.setTheme(theme) }
    }
}

@Composable
fun SettingsRoute(onAddProgram: () -> Unit, onBackup: () -> Unit, onImportBackup: () -> Unit) {
    val viewModel = appViewModel { SettingsViewModel(it.settingsRepository) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        versionName = BuildConfig.VERSION_NAME,
        onAddProgram = onAddProgram,
        onBackup = onBackup,
        onImportBackup = onImportBackup,
        onKeepScreenOnChange = viewModel::setKeepScreenOn,
        onThemeChange = viewModel::setTheme,
    )
}

@Composable
fun SettingsScreen(
    settings: Settings,
    versionName: String,
    onAddProgram: () -> Unit,
    onBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onThemeChange: (ThemeSetting) -> Unit,
) {
    val colors = RepbookTheme.colors
    ScreenList {
        item { ScreenHeader(eyebrow = stringResource(R.string.settings_eyebrow), title = stringResource(R.string.settings_title)) }

        item { SectionHeading(stringResource(R.string.settings_programs)) }
        item { LinkCard(stringResource(R.string.settings_add_program), onAddProgram) }

        item { SectionHeading(stringResource(R.string.settings_data)) }
        item {
            RepbookCard(contentPadding = PaddingValues(0.dp)) {
                LinkRow(stringResource(R.string.settings_backup), onBackup)
                HorizontalDivider(color = colors.line, modifier = Modifier.padding(horizontal = 16.dp))
                LinkRow(stringResource(R.string.settings_import_backup), onImportBackup)
            }
        }

        item { SectionHeading(stringResource(R.string.settings_preferences)) }
        item {
            RepbookCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(settings.keepScreenOn, role = Role.Switch, onValueChange = onKeepScreenOnChange),
                ) {
                    Text(stringResource(R.string.settings_keep_screen_on), style = RepbookTheme.type.bodyBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.keepScreenOn,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.ok),
                    )
                }
                HorizontalDivider(color = colors.line, modifier = Modifier.padding(vertical = 10.dp))
                Text(stringResource(R.string.settings_theme), style = RepbookTheme.type.bodyBold, modifier = Modifier.padding(bottom = 8.dp))
                ThemePicker(settings.theme, onThemeChange)
            }
        }

        item { SectionHeading(stringResource(R.string.settings_about)) }
        item {
            RepbookCard {
                Text(stringResource(R.string.app_name), style = RepbookTheme.type.bodyBold)
                Text(stringResource(R.string.settings_version, versionName), style = RepbookTheme.type.secondary, color = colors.muted)
                Text(stringResource(R.string.settings_license), style = RepbookTheme.type.secondary, color = colors.muted)
            }
        }
    }
}

@Composable
private fun ThemePicker(selected: ThemeSetting, onSelect: (ThemeSetting) -> Unit) {
    val labels = mapOf(
        ThemeSetting.SYSTEM to stringResource(R.string.theme_system),
        ThemeSetting.LIGHT to stringResource(R.string.theme_light),
        ThemeSetting.DARK to stringResource(R.string.theme_dark),
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeSetting.entries.forEachIndexed { index, theme ->
            SegmentedButton(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                shape = SegmentedButtonDefaults.itemShape(index, ThemeSetting.entries.size),
                label = { Text(labels.getValue(theme)) },
            )
        }
    }
}

@Composable
private fun LinkCard(text: String, onClick: () -> Unit) {
    RepbookCard(onClick = onClick, contentPadding = PaddingValues(0.dp)) { LinkRow(text, null) }
}

/** A row with a title and an arrow. Pass [onClick] = null when the parent is already clickable. */
@Composable
private fun LinkRow(text: String, onClick: (() -> Unit)?) {
    val base = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    val modifier = if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base
    Row(
        modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = RepbookTheme.type.bodyBold)
        Text("→", style = RepbookTheme.type.bodyBold, color = RepbookTheme.colors.muted)
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() {
    RepbookTheme {
        SettingsScreen(Settings(), "1.0.0", {}, {}, {}, {}, {})
    }
}
