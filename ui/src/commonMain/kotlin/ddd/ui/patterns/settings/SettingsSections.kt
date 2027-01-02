package ddd.ui.patterns.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ddd.ui.components.settings.SettingsDropdownField
import ddd.ui.components.settings.SettingsGroup
import ddd.ui.components.settings.SettingsInputRow
import ddd.ui.components.settings.SettingsNavigationRow
import ddd.ui.components.settings.SettingsStackedInputRow
import ddd.ui.components.settings.SettingsSwitchRow
import ddd.ui.foundation.button.ExpressiveIconButton
import ddd.ui.foundation.button.ExpressiveTextButton
import ddd.ui.generated.symbols.icons.materialsymbols.Icons
import ddd.ui.generated.symbols.icons.materialsymbols.icons.RestartAltW400Outlined
import ddd.ui.resources.Res
import ddd.ui.resources.api_key
import ddd.ui.resources.app_language
import ddd.ui.resources.app_language_desc
import ddd.ui.resources.appearance
import ddd.ui.resources.base_url
import ddd.ui.resources.chunk_word_limit
import ddd.ui.resources.chunk_word_limit_desc
import ddd.ui.resources.download_allow_media_indexing
import ddd.ui.resources.download_allow_media_indexing_desc
import ddd.ui.resources.download_file_name_mode
import ddd.ui.resources.download_file_name_mode_desc
import ddd.ui.resources.download_save_path
import ddd.ui.resources.download_settings
import ddd.ui.resources.download_subfolder_mode
import ddd.ui.resources.download_subfolder_mode_desc
import ddd.ui.resources.enable_translation
import ddd.ui.resources.enable_translation_desc
import ddd.ui.resources.hide
import ddd.ui.resources.index_translate_model
import ddd.ui.resources.index_translate_model_desc
import ddd.ui.resources.max_concurrency
import ddd.ui.resources.max_concurrency_desc
import ddd.ui.resources.model
import ddd.ui.resources.openai_api_key_desc
import ddd.ui.resources.openai_base_url_desc
import ddd.ui.resources.openai_model_desc
import ddd.ui.resources.openai_prompt_template_desc
import ddd.ui.resources.prompt_template
import ddd.ui.resources.provider
import ddd.ui.resources.set_to_default
import ddd.ui.resources.show
import ddd.ui.resources.theme_mode
import ddd.ui.resources.theme_mode_desc
import ddd.ui.resources.translation
import ddd.ui.resources.translation_provider_desc
import ddd.ui.resources.translation_target_language
import ddd.ui.resources.translation_target_language_desc
import org.jetbrains.compose.resources.stringResource

class Choice<T>(
    val selected: T,
    val options: List<T>,
    val label: @Composable (T) -> String,
    val select: (T) -> Unit,
)

@Composable
private fun <T> Choice<T>.Row(title: String, description: String) {
  SettingsDropdownField(title, description, selected, options, label, select)
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  SettingsGroup(title = title, framed = false) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { content() }
  }
}

@Composable
fun <T, L> AppearanceSection(theme: Choice<T>, language: Choice<L>, extra: @Composable () -> Unit) {
  Section(stringResource(Res.string.appearance)) {
    theme.Row(stringResource(Res.string.theme_mode), stringResource(Res.string.theme_mode_desc))
    language.Row(
        stringResource(Res.string.app_language),
        stringResource(Res.string.app_language_desc),
    )
    extra()
  }
}

@Composable
fun <D, N> DownloadSection(
    path: String,
    choosePath: () -> Unit,
    onResetPath: (() -> Unit)? = null,
    indexing: Boolean,
    onIndexingChange: (Boolean) -> Unit,
    folder: Choice<D>,
    fileName: Choice<N>,
    customName: @Composable () -> Unit,
) {
  Section(stringResource(Res.string.download_settings)) {
    SettingsNavigationRow(
        title = stringResource(Res.string.download_save_path),
        subtitle = path,
        onClick = choosePath,
        trailingAction =
            onResetPath?.let { reset ->
              {
                ExpressiveIconButton(onClick = reset) {
                  Icon(
                      imageVector = Icons.RestartAltW400Outlined,
                      contentDescription = stringResource(Res.string.set_to_default),
                  )
                }
              }
            },
    )
    SettingsSwitchRow(
        stringResource(Res.string.download_allow_media_indexing),
        indexing,
        onIndexingChange,
        stringResource(Res.string.download_allow_media_indexing_desc),
    )
    folder.Row(
        stringResource(Res.string.download_subfolder_mode),
        stringResource(Res.string.download_subfolder_mode_desc),
    )
    fileName.Row(
        stringResource(Res.string.download_file_name_mode),
        stringResource(Res.string.download_file_name_mode_desc),
    )
    customName()
  }
}

@Composable
fun <P, L, M> TranslationSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    provider: Choice<P>,
    language: Choice<L>,
    indexModel: Choice<M>?,
    chunkSize: String,
    chunkRange: IntRange,
    onChunkSize: (String) -> Unit,
    concurrency: String,
    concurrencyRange: IntRange,
    onConcurrency: (String) -> Unit,
    extra: @Composable () -> Unit = {},
    providerSettings: @Composable () -> Unit,
) {
  Section(stringResource(Res.string.translation)) {
    SettingsSwitchRow(
        stringResource(Res.string.enable_translation),
        enabled,
        onEnabledChange,
        stringResource(Res.string.enable_translation_desc),
    )
    if (enabled) {
      provider.Row(
          stringResource(Res.string.provider),
          stringResource(Res.string.translation_provider_desc),
      )
      indexModel?.Row(
          stringResource(Res.string.index_translate_model),
          stringResource(Res.string.index_translate_model_desc),
      )
      language.Row(
          stringResource(Res.string.translation_target_language),
          stringResource(Res.string.translation_target_language_desc),
      )
      extra()
      SettingsInputRow(
          label = stringResource(Res.string.chunk_word_limit),
          value = chunkSize,
          onValueChange = { onChunkSize(it.filter(Char::isDigit)) },
          supportingText =
              stringResource(Res.string.chunk_word_limit_desc, chunkRange.first, chunkRange.last),
      )
      SettingsInputRow(
          label = stringResource(Res.string.max_concurrency),
          value = concurrency,
          onValueChange = { onConcurrency(it.filter(Char::isDigit)) },
          supportingText =
              stringResource(
                  Res.string.max_concurrency_desc,
                  concurrencyRange.first,
                  concurrencyRange.last,
              ),
      )
      providerSettings()
    }
  }
}

@Composable
fun OpenAiSettings(
    baseUrl: String,
    onBaseUrlChange: (String) -> Unit,
    defaultBaseUrl: String,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    showApiKey: Boolean,
    onToggleShowApiKey: () -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    promptTemplate: String,
    onPromptTemplateChange: (String) -> Unit,
    defaultPromptTemplate: String,
) {
  SettingsStackedInputRow(
      value = baseUrl,
      onValueChange = { next -> onBaseUrlChange(next) },
      label = stringResource(Res.string.base_url),
      supportingText = stringResource(Res.string.openai_base_url_desc),
      headerAction = {
        ExpressiveIconButton(onClick = { onBaseUrlChange(defaultBaseUrl) }) {
          Icon(
              imageVector = Icons.RestartAltW400Outlined,
              contentDescription = stringResource(Res.string.set_to_default),
          )
        }
      },
  )

  SettingsStackedInputRow(
      value = apiKey,
      onValueChange = { next -> onApiKeyChange(next) },
      label = stringResource(Res.string.api_key),
      supportingText = stringResource(Res.string.openai_api_key_desc),
      visualTransformation =
          if (showApiKey) {
            VisualTransformation.None
          } else {
            PasswordVisualTransformation()
          },
      trailingIcon = {
        ExpressiveTextButton(onClick = onToggleShowApiKey) {
          Text(if (showApiKey) stringResource(Res.string.hide) else stringResource(Res.string.show))
        }
      },
  )

  SettingsInputRow(
      value = model,
      onValueChange = { next -> onModelChange(next) },
      label = stringResource(Res.string.model),
      supportingText = stringResource(Res.string.openai_model_desc),
  )

  SettingsStackedInputRow(
      value = promptTemplate,
      onValueChange = { next -> onPromptTemplateChange(next) },
      label = stringResource(Res.string.prompt_template),
      supportingText = stringResource(Res.string.openai_prompt_template_desc),
      headerAction = {
        ExpressiveIconButton(onClick = { onPromptTemplateChange(defaultPromptTemplate) }) {
          Icon(
              imageVector = Icons.RestartAltW400Outlined,
              contentDescription = stringResource(Res.string.set_to_default),
          )
        }
      },
      singleLine = false,
      minLines = 5,
  )
}
