package ddd.ui.patterns.paging

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ddd.ui.foundation.button.ExpressiveButton
import ddd.ui.foundation.button.ExpressiveTextButton
import ddd.ui.foundation.semantics.uiTestState
import ddd.ui.generated.symbols.icons.materialsymbols.Icons
import ddd.ui.generated.symbols.icons.materialsymbols.icons.AddW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.ArrowDownwardAltW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.ArrowUpwardAltW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.CloseW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.VerticalAlignBottomW400Outlined
import ddd.ui.generated.symbols.icons.materialsymbols.icons.VerticalAlignTopW400Outlined
import ddd.ui.resources.Res
import ddd.ui.resources.cancel
import ddd.ui.resources.confirm
import ddd.ui.resources.jump_to_page
import ddd.ui.resources.target_page_number
import ddd.ui.resources.target_page_number_with_range
import ddd.ui.resources.waterfall_first_page
import ddd.ui.resources.waterfall_last_page
import ddd.ui.resources.waterfall_next_page
import ddd.ui.resources.waterfall_page_navigation
import ddd.ui.resources.waterfall_page_number
import ddd.ui.resources.waterfall_page_number_unknown
import ddd.ui.resources.waterfall_page_number_with_total
import ddd.ui.resources.waterfall_previous_page
import org.jetbrains.compose.resources.stringResource

private val menuButtonHeight = 40.dp

data class PageControls(
    val paginationKind: PaginationKind? = null,
    val currentPageNumber: Int? = null,
    val lastPageNumber: Int? = null,
    val showFirstPage: Boolean = false,
    val canLoadFirstPage: Boolean = false,
    val showPreviousPage: Boolean = false,
    val canLoadPreviousPage: Boolean = false,
    val showJumpToPage: Boolean = false,
    val canJumpToPage: Boolean = false,
    val showNextPage: Boolean = false,
    val canLoadNextPage: Boolean = false,
    val showLastPage: Boolean = false,
    val canLoadLastPage: Boolean = false,
    val loading: Boolean = false,
) {
  val showPageIndicator: Boolean
    get() = paginationKind == PaginationKind.Numbered

  val hasAnyAction: Boolean
    get() = showFirstPage || showPreviousPage || showPageIndicator || showNextPage || showLastPage
}

enum class PaginationKind {
  Cursor,
  Numbered,
}

private data class PageFabAction(
    val testTag: String,
    val icon: ImageVector? = null,
    val label: String? = null,
    val contentDescription: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
) {
  val isIconOnly: Boolean
    get() = icon != null && label == null
}

@Composable
fun PageJumpFabMenu(
    controls: PageControls?,
    onLoadFirstPage: (() -> Unit)?,
    onLoadPreviousPage: (() -> Unit)?,
    onLoadNextPage: (() -> Unit)?,
    onLoadLastPage: (() -> Unit)?,
    onJumpToPage: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    collapseAfterAction: Boolean = false,
) {
  val pageControls = controls?.takeIf { it.hasAnyAction } ?: return
  var navigationExpanded by rememberSaveable { mutableStateOf(false) }
  var jumpDialogVisible by rememberSaveable { mutableStateOf(false) }
  var jumpPageInput by
      rememberSaveable(pageControls.currentPageNumber) {
        mutableStateOf(pageControls.currentPageNumber?.toString().orEmpty())
      }

  PageActions(
      controls = pageControls,
      expanded = navigationExpanded,
      onExpandedChange = { expanded -> navigationExpanded = expanded },
      onLoadFirstPage = {
        if (collapseAfterAction) navigationExpanded = false
        onLoadFirstPage?.invoke()
      },
      onLoadPreviousPage = {
        if (collapseAfterAction) navigationExpanded = false
        onLoadPreviousPage?.invoke()
      },
      onOpenJumpDialog = {
        jumpPageInput = pageControls.currentPageNumber?.toString().orEmpty()
        jumpDialogVisible = true
      },
      onLoadNextPage = {
        if (collapseAfterAction) navigationExpanded = false
        onLoadNextPage?.invoke()
      },
      onLoadLastPage = {
        if (collapseAfterAction) navigationExpanded = false
        onLoadLastPage?.invoke()
      },
      modifier = modifier,
  )

  if (jumpDialogVisible) {
    val knownLastPageNumber = pageControls.lastPageNumber
    val parsedPageNumber =
        jumpPageInput.toIntOrNull()?.takeIf { value ->
          value > 0 && (knownLastPageNumber == null || value <= knownLastPageNumber)
        }
    AlertDialog(
        onDismissRequest = { jumpDialogVisible = false },
        title = { Text(stringResource(Res.string.jump_to_page)) },
        text = {
          OutlinedTextField(
              value = jumpPageInput,
              onValueChange = { next -> jumpPageInput = next.filter(Char::isDigit) },
              label = {
                Text(
                    knownLastPageNumber?.let { pageCount ->
                      stringResource(Res.string.target_page_number_with_range, pageCount)
                    } ?: stringResource(Res.string.target_page_number)
                )
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("page-input"),
          )
        },
        confirmButton = {
          ExpressiveButton(
              modifier = Modifier.testTag("page-confirm"),
              onClick = {
                parsedPageNumber?.let { pageNumber ->
                  if (collapseAfterAction) navigationExpanded = false
                  onJumpToPage?.invoke(pageNumber)
                  jumpDialogVisible = false
                }
              },
              enabled =
                  parsedPageNumber != null && pageControls.canJumpToPage && !pageControls.loading,
          ) {
            Text(stringResource(Res.string.confirm))
          }
        },
        dismissButton = {
          ExpressiveTextButton(onClick = { jumpDialogVisible = false }) {
            Text(stringResource(Res.string.cancel))
          }
        },
    )
  }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun PageActions(
    controls: PageControls?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onLoadFirstPage: (() -> Unit)?,
    onLoadPreviousPage: (() -> Unit)?,
    onOpenJumpDialog: (() -> Unit)?,
    onLoadNextPage: (() -> Unit)?,
    onLoadLastPage: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
  val effectiveControls = controls?.takeIf { it.hasAnyAction } ?: return
  val actions = buildList {
    if (effectiveControls.showFirstPage) {
      add(
          PageFabAction(
              icon = Icons.VerticalAlignTopW400Outlined,
              testTag = "page-first",
              contentDescription = stringResource(Res.string.waterfall_first_page),
              enabled = effectiveControls.canLoadFirstPage && !effectiveControls.loading,
              onClick = { onLoadFirstPage?.invoke() },
          )
      )
    }
    if (effectiveControls.showPreviousPage) {
      add(
          PageFabAction(
              icon = Icons.ArrowUpwardAltW400Outlined,
              testTag = "page-previous",
              contentDescription = stringResource(Res.string.waterfall_previous_page),
              enabled = effectiveControls.canLoadPreviousPage && !effectiveControls.loading,
              onClick = { onLoadPreviousPage?.invoke() },
          )
      )
    }
    if (effectiveControls.showPageIndicator) {
      val currentPageNumber = effectiveControls.currentPageNumber
      val lastPageNumber = effectiveControls.lastPageNumber
      val description =
          when {
            currentPageNumber != null && lastPageNumber != null ->
                stringResource(
                    Res.string.waterfall_page_number_with_total,
                    currentPageNumber,
                    lastPageNumber,
                )
            currentPageNumber != null ->
                stringResource(Res.string.waterfall_page_number, currentPageNumber)
            else -> stringResource(Res.string.waterfall_page_number_unknown)
          }
      add(
          PageFabAction(
              label =
                  when {
                    currentPageNumber != null ->
                        stringResource(Res.string.waterfall_page_number, currentPageNumber)
                    else -> stringResource(Res.string.waterfall_page_number_unknown)
                  },
              testTag = "page-current",
              contentDescription = description,
              enabled =
                  effectiveControls.showJumpToPage &&
                      effectiveControls.canJumpToPage &&
                      !effectiveControls.loading,
              onClick = { onOpenJumpDialog?.invoke() },
          )
      )
    }
    if (effectiveControls.showNextPage) {
      add(
          PageFabAction(
              icon = Icons.ArrowDownwardAltW400Outlined,
              testTag = "page-next",
              contentDescription = stringResource(Res.string.waterfall_next_page),
              enabled = effectiveControls.canLoadNextPage && !effectiveControls.loading,
              onClick = { onLoadNextPage?.invoke() },
          )
      )
    }
    if (effectiveControls.showLastPage) {
      add(
          PageFabAction(
              icon = Icons.VerticalAlignBottomW400Outlined,
              testTag = "page-last",
              contentDescription = stringResource(Res.string.waterfall_last_page),
              enabled = effectiveControls.canLoadLastPage && !effectiveControls.loading,
              onClick = { onLoadLastPage?.invoke() },
          )
      )
    }
  }
  FloatingActionButtonMenu(
      expanded = expanded,
      modifier =
          modifier.testTag("page-menu").semantics {
            uiTestState =
                "page=${effectiveControls.currentPageNumber};last=${effectiveControls.lastPageNumber};loading=${effectiveControls.loading};expanded=$expanded"
          },
      button = {
        ToggleFloatingActionButton(
            modifier = Modifier.testTag("page-toggle"),
            checked = expanded,
            onCheckedChange = onExpandedChange,
        ) {
          Icon(
              imageVector =
                  if (checkedProgress >= 0.5f) Icons.CloseW400Outlined else Icons.AddW400Outlined,
              contentDescription = stringResource(Res.string.waterfall_page_navigation),
          )
        }
      },
  ) {
    actions.forEach { action ->
      val containerColor =
          if (action.enabled) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
                .copy(alpha = 0.12f)
                .compositeOver(MaterialTheme.colorScheme.surface)
          }
      val contentColor =
          if (action.enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
          }
      if (action.isIconOnly) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
          Surface(
              onClick = { action.onClick() },
              enabled = action.enabled,
              modifier =
                  Modifier.testTag(action.testTag).size(menuButtonHeight).semantics {
                    contentDescription = action.contentDescription
                  },
              shape = CircleShape,
              color = containerColor,
              contentColor = contentColor,
              tonalElevation = 0.dp,
              shadowElevation = 0.dp,
          ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              action.icon?.let { icon -> Icon(imageVector = icon, contentDescription = null) }
            }
          }
        }
      } else {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
          Surface(
              onClick = { action.onClick() },
              enabled = action.enabled,
              modifier =
                  Modifier.testTag(action.testTag).semantics {
                    contentDescription = action.contentDescription
                  },
              shape = RoundedCornerShape(menuButtonHeight / 2),
              color = containerColor,
              contentColor = contentColor,
              tonalElevation = 0.dp,
              shadowElevation = 0.dp,
          ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
              action.label?.let { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }
  }
}
