package ddd.ui.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

open class TabNavigationController<T : Any, S : Any>(initialTab: T) {
  var selectedTab by mutableStateOf(initialTab)
    private set

  private val navigators = mutableMapOf<T, (S) -> Unit>()
  private val pending = mutableMapOf<T, MutableList<S>>()
  private val depths = mutableStateMapOf<T, Int>()

  val currentDepth: Int
    get() = depths[selectedTab] ?: 1

  fun select(tab: T) {
    selectedTab = tab
  }

  fun register(tab: T, navigator: (S) -> Unit) {
    navigators[tab] = navigator

    pending.remove(tab)?.forEach(navigator)
  }

  fun updateDepth(tab: T, depth: Int) {
    depths[tab] = depth
  }

  fun pushCurrent(screen: S) {
    navigators[selectedTab]?.invoke(screen)
        ?: pending.getOrPut(selectedTab, ::mutableListOf).add(screen)
  }

  fun openExternal(tab: T, screen: S) {
    selectedTab = tab
    navigators[tab]?.invoke(screen) ?: pending.getOrPut(tab, ::mutableListOf).add(screen)
  }
}
