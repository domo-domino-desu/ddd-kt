package ddd.ui.patterns.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ddd.ui.foundation.semantics.uiTestState
import ddd.ui.generated.symbols.icons.materialsymbols.Icons
import ddd.ui.generated.symbols.icons.materialsymbols.icons.CloseW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.InfoW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.SearchW400Outlined
import ddd.ui.resources.Res
import ddd.ui.resources.clear_search_query
import ddd.ui.resources.close
import ddd.ui.resources.search_action
import ddd.ui.resources.search_syntax_help
import org.jetbrains.compose.resources.stringResource

/** Keep manually entered syntax intact, separating an appended token from the previous term. */
fun appendSearchToken(query: String, token: String): String =
    query + (if (query.isNotEmpty() && !query.last().isWhitespace()) " " else "") + token

@Composable
fun SearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    canSubmit: Boolean,
    placeholder: String,
    label: String? = null,
    showSubmit: Boolean = false,
    syntax: @Composable ((String, Int) -> Unit) -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  var input by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
  var showHelp by rememberSaveable { mutableStateOf(false) }
  var focusAfterHelp by remember { mutableStateOf(false) }
  LaunchedEffect(value) {
    if (input.text != value) input = TextFieldValue(value, TextRange(value.length))
  }
  LaunchedEffect(showHelp, focusAfterHelp) {
    if (!showHelp && focusAfterHelp) {
      // Let the real dialog window dispose and return focus to the application's scene.
      withFrameNanos {}
      focusRequester.requestFocus()
      focusAfterHelp = false
    }
  }
  OutlinedTextField(
      value = input,
      onValueChange = {
        input = it
        onValueChange(it.text)
      },
      label =
          if (label == null) null
          else {
            { Text(label) }
          },
      placeholder = { Text(placeholder) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("search-input").focusRequester(focusRequester),
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { if (canSubmit) onSubmit() }),
      leadingIcon = {
        IconButton(
            onClick = { showHelp = true },
            modifier = Modifier.testTag("search-syntax-help"),
        ) {
          Icon(Icons.InfoW400Outlined, stringResource(Res.string.search_syntax_help))
        }
      },
      trailingIcon = {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
          if (showSubmit) {
            IconButton(
                onClick = onSubmit,
                enabled = canSubmit,
                modifier = Modifier.testTag("search-submit"),
            ) {
              Icon(Icons.SearchW400Outlined, stringResource(Res.string.search_action))
            }
          }
          if (value.isNotBlank()) {
            IconButton(
                onClick = {
                  input = TextFieldValue("")
                  onValueChange("")
                },
                modifier = Modifier.size(32.dp),
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
              Icon(
                  Icons.CloseW400Outlined,
                  stringResource(Res.string.clear_search_query),
                  Modifier.size(18.dp),
              )
            }
          }
        }
      },
  )
  if (showHelp) {
    SearchSyntaxDialog(
        syntax = syntax,
        onDismiss = { showHelp = false },
        onTokenSelected = { token, caretOffset ->
          val next = appendSearchToken(input.text, token)
          input = TextFieldValue(next, TextRange(next.length - token.length + caretOffset))
          onValueChange(next)
          focusAfterHelp = true
          showHelp = false
        },
    )
  }
}

@Composable
private fun SearchSyntaxDialog(
    syntax: @Composable ((String, Int) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onTokenSelected: (String, Int) -> Unit,
) {
  val scroll = rememberScrollState()
  AlertDialog(
      modifier = Modifier.testTag("search-syntax-dialog"),
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.search_syntax_help)) },
      text = {
        Column(
            modifier =
                Modifier.testTag("search-syntax-content").verticalScroll(scroll).semantics {
                  uiTestState =
                      "offset=${scroll.value};max=${scroll.maxValue};scrolling=${scroll.isScrollInProgress}"
                },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          syntax(onTokenSelected)
        }
      },
      confirmButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
      },
  )
}

@Composable
fun SyntaxRow(description: String, examples: @Composable () -> Unit) {
  Column {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      examples()
    }
    Text(description, style = MaterialTheme.typography.bodySmall)
  }
}

@Composable
fun SyntaxExample(
    prefix: String,
    example: String,
    onTokenSelected: (String, Int) -> Unit,
    tag: String? = null,
    insertion: String = prefix,
    caretOffset: Int = insertion.length,
) {
  Text(
      prefix + example,
      fontFamily = FontFamily.Monospace,
      color = MaterialTheme.colorScheme.primary,
      textDecoration = TextDecoration.Underline,
      modifier =
          (if (tag == null) Modifier else Modifier.testTag("search-syntax-$tag")).clickable {
            onTokenSelected(insertion, caretOffset)
          },
  )
}
