package ddd.ui.app.navigation

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationTest {
  @Test
  fun thresholdIsInclusive() {
    assertEquals(NavigationShellType.BottomBar, navigationShellTypeFor(959.dp))
    assertEquals(NavigationShellType.SideRail, navigationShellTypeFor(960.dp))
  }

  @Test
  fun pendingScreensAreDeliveredOnceAndToTheRightTab() {
    val controller = TabNavigationController<String, Int>("one")
    val screens = mutableListOf<Int>()
    controller.pushCurrent(1)
    controller.openExternal("two", 2)
    controller.pushCurrent(3)
    controller.register("two") { screens.add(it) }
    controller.register("two") { screens.add(it) }
    controller.updateDepth("two", 3)
    assertEquals(3, controller.currentDepth)
    assertEquals(listOf(2, 3), screens)
    controller.select("one")
    assertEquals(1, controller.currentDepth)
    controller.register("one") { screens.add(it) }
    assertEquals(listOf(2, 3, 1), screens)
  }
}
