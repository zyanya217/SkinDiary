package app.skindiary.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.skindiary.feature.diary.CameraScreen
import app.skindiary.feature.diary.DiaryScreen
import app.skindiary.feature.goals.GoalsScreen
import app.skindiary.feature.shelf.ProductFormScreen
import app.skindiary.feature.shelf.ShelfScreen
import app.skindiary.feature.today.TodayScreen
import app.skindiary.ui.theme.InkSoft
import app.skindiary.ui.theme.Rose

@Composable
fun SkinDiaryNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            // 問卷和新增產品是子頁面，拍照頁是全螢幕，都不顯示底部列
            if (currentRoute != Routes.CAMERA && Tab.entries.any { it.route == currentRoute }) {
                NavigationBar(containerColor = Color.White) {
                    Tab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { openTab(tab.route) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = {
                                Text(
                                    stringResource(tab.label),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Rose,
                                selectedTextColor = Rose,
                                unselectedIconColor = InkSoft,
                                unselectedTextColor = InkSoft,
                                indicatorColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            // 拍照頁自己處理狀態列，背景才能延伸到螢幕頂端
            modifier = if (currentRoute == Routes.CAMERA) {
                val bottom = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                Modifier.padding(bottom).consumeWindowInsets(bottom)
            } else {
                Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
            },
        ) {
            composable(Routes.TODAY) {
                TodayScreen(onEditGoals = { navController.navigate(Routes.GOALS) })
            }
            composable(Routes.CAMERA) {
                CameraScreen(
                    onSaved = { openTab(Routes.DIARY) },
                    onClose = { openTab(Routes.TODAY) },
                )
            }
            composable(Routes.DIARY) { DiaryScreen(onRetake = { openTab(Routes.CAMERA) }) }
            composable(Routes.SHELF) {
                ShelfScreen(
                    onAddProduct = { navController.navigate(Routes.productForm()) },
                    onEditProduct = { navController.navigate(Routes.productForm(it)) },
                )
            }
            composable(Routes.GOALS) {
                GoalsScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = Routes.PRODUCT_FORM,
                arguments = listOf(
                    navArgument(Routes.ARG_PRODUCT_ID) {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                ),
            ) {
                ProductFormScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
