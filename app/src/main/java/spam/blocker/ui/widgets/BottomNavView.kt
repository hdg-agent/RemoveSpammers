package spam.blocker.ui.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import spam.blocker.ui.M
import spam.blocker.util.Lambda1

const val BottomNavHeight = 56
const val MaxBottomBarWidth = 1000

data class TabItem(
    val route: String,
    val label: String,
    val icon: Int,

    // Using a State like selectedTab would cause extra recomposition,
    //  when it changes, all tabs got recomposed.
    // Use a State for each tab instead.
    val isSelected: MutableState<Boolean>,

    val badgeText: () -> String?,

    val content: @Composable () -> Unit,
)

data class BottomBarViewModel(
    val tabItems: List<TabItem>,
    val onTabSelected: Lambda1<String>,
    val onTabReSelected: Lambda1<String>,
    val onTabLeave: Lambda1<String>,
)

@Composable
fun BottomBar(vm: BottomBarViewModel) {
    Column(modifier = M.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = M.fillMaxWidth(),
        ) {
            vm.tabItems.forEach { tab ->
                val selected = tab.isSelected.value
                val badgeText = tab.badgeText()

                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        val currentRoute = vm.tabItems.firstOrNull { it.isSelected.value }?.route

                        if (currentRoute == tab.route) { // reselect current tab
                            vm.onTabReSelected(tab.route)
                        } else { // select new tab
                            currentRoute?.let {
                                vm.onTabLeave(it)
                            }

                            // Keep exactly one selected tab.
                            vm.tabItems.forEach {
                                it.isSelected.value = it.route == tab.route
                            }

                            vm.onTabSelected(tab.route)
                        }
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                badgeText?.let { text ->
                                    CompositionLocalProvider( // lock badge font scale regardless of system font scaling
                                        LocalDensity provides Density(
                                            density = LocalDensity.current.density,
                                            fontScale = 1f,
                                        )
                                    ) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError,
                                        ) {
                                            Text(text = text)
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                painter = painterResource(id = tab.icon),
                                contentDescription = tab.label,
                                modifier = M.size(22.dp),
                            )
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}
