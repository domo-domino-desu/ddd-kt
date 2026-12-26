package ddd.ui.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 导航壳布局形态。 */
enum class NavigationShellType {
  /** 窄屏底部栏。 */
  BottomBar,

  /** 宽屏侧边 Rail。 */
  SideRail,
}

/** 触发侧边 Rail 的最小宽度。 */
private val navigationRailMinWidth = 960.dp

/** 根据当前可用宽度选择导航壳形态。 */
fun navigationShellTypeFor(
    /** 当前布局宽度。 */
    width: Dp
): NavigationShellType =
    if (width >= navigationRailMinWidth) NavigationShellType.SideRail
    else NavigationShellType.BottomBar

/** Shared rail and bottom navigation with tab-local saved state。 */
@Composable
fun <T : Any> AdaptiveTabScaffold(
    destinations: List<TabItem<T>>,
    stateKey: Any,
    /** 当前选中目标。 */
    currentTopLevelDestination: T,
    /** 顶层导航点击回调。 */
    onTopLevelDestinationClick: (destination: T, reselected: Boolean) -> Unit,
    showNavigation: Boolean = true,
    /** 当前页内容。 */
    content: @Composable () -> Unit,
) {
  val holder = rememberSaveableStateHolder()
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = navigationShellTypeFor(maxWidth) == NavigationShellType.SideRail

    if (useRail) {
      Row(
          modifier =
              Modifier.fillMaxSize()
                  .then(if (showNavigation) Modifier.safeDrawingPadding() else Modifier)
      ) {
        if (showNavigation)
            WideNavigationRail(
                modifier = Modifier.fillMaxHeight(),
                state = rememberWideNavigationRailState(WideNavigationRailValue.Collapsed),
                colors =
                    WideNavigationRailDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
            ) {
              destinations.forEach { destination ->
                val selected = currentTopLevelDestination == destination.destination
                WideNavigationRailItem(
                    selected = selected,
                    onClick = { onTopLevelDestinationClick(destination.destination, selected) },
                    railExpanded = false,
                    modifier = Modifier.testTag(destination.testTag),
                    icon = { TopLevelDestinationIcon(destination, selected) },
                    label = { TopLevelDestinationLabel(destination) },
                )
              }
            }
        Box(modifier = Modifier.fillMaxSize()) { holder.SaveableStateProvider(stateKey, content) }
      }
    } else {
      Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets =
              if (showNavigation) {
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
              } else {
                WindowInsets(0.dp)
              },
          bottomBar = {
            if (showNavigation) {
              ShortNavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                destinations.forEach { destination ->
                  val selected = currentTopLevelDestination == destination.destination
                  ShortNavigationBarItem(
                      selected = selected,
                      onClick = { onTopLevelDestinationClick(destination.destination, selected) },
                      modifier = Modifier.testTag(destination.testTag),
                      icon = { TopLevelDestinationIcon(destination, selected) },
                      label = { TopLevelDestinationLabel(destination) },
                  )
                }
              }
            }
          },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          holder.SaveableStateProvider(stateKey, content)
        }
      }
    }
  }
}

/** 顶层导航条目定义。 */
data class TabItem<T : Any>(
    /** 目标页面。 */
    val destination: T,
    /** 展示文案。 */
    val label: String,
    /** UI 测试标签。 */
    val testTag: String,
    /** 选中图标。 */
    val selectedIcon: ImageVector,
    /** 未选中图标。 */
    val unselectedIcon: ImageVector,
)

/** 导航图标。 */
@Composable
private fun TopLevelDestinationIcon(
    /** 导航条目。 */
    destination: TabItem<*>,
    selected: Boolean,
) {
  Icon(
      imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
      contentDescription = destination.label,
  )
}

/** 导航文案。 */
@Composable
private fun TopLevelDestinationLabel(
    /** 导航条目。 */
    destination: TabItem<*>
) {
  Text(destination.label)
}
