package ddd.ui.components.settings

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import ddd.ui.foundation.semantics.accessibleToggleRow
import ddd.ui.foundation.semantics.presentationOnlySemantics

@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supportingText: String? = null,
) {
  SettingsControlRow(
      title = label,
      supportingText = supportingText,
      modifier =
          Modifier.accessibleToggleRow(
              label = label,
              checked = checked,
              role = Role.Switch,
              onCheckedChange = onCheckedChange,
          ),
  ) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = Modifier.presentationOnlySemantics(),
    )
  }
}
