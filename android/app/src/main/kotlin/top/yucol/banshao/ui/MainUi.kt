package top.yucol.banshao.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.GlassMode
import top.yucol.banshao.designsystem.GlassSurface

private data class NavDestination(val label: String, val mark: String, val tab: AppTab)

private val destinations = listOf(
    NavDestination("首页", "⌂", AppTab.Home),
    NavDestination("菜单", "☰", AppTab.Menu),
    NavDestination("记一笔", "+", AppTab.Create),
    NavDestination("我们", "○", AppTab.Settings)
)

@Composable
fun MainScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val backdrop = rememberLayerBackdrop()
    val root = state.route as? AppRoute.Root

    BackHandler(enabled = root == null || root.tab != AppTab.Home) {
        if (root != null) viewModel.navigate(AppTab.Home) else viewModel.back()
    }

    LaunchedEffect(state.errorMessage, state.noticeMessage) {
        if (state.errorMessage != null || state.noticeMessage != null) {
            delay(4500)
            viewModel.clearMessage()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(BanshaoColors.Paper)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            BanshaoPaperBackdrop(Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                when (val route = state.route) {
                    is AppRoute.Root -> when (route.tab) {
                        AppTab.Home -> HomeScreen(state, viewModel)
                        AppTab.Menu -> MenuScreen(state, viewModel)
                        AppTab.Create -> DishCreateScreen(state, viewModel)
                        AppTab.Settings -> SettingsScreen(state, viewModel)
                    }
                    AppRoute.Tonight -> TonightScreen(state, viewModel)
                    is AppRoute.DishDetail -> DishDetailScreen(route, state, viewModel)
                    is AppRoute.VersionEditor -> VersionEditorScreen(route, state, viewModel)
                }
            }
        }

        val message = state.errorMessage ?: state.noticeMessage
        if (message != null) {
            val isError = state.errorMessage != null
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .clickable(onClick = viewModel::clearMessage),
                color = if (isError) Color(0xFFFFF1EE) else Color(0xFFEDF5E8),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 5.dp
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = if (isError) BanshaoColors.Danger else BanshaoColors.Herb,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        GlassSurface(
            backdrop = backdrop,
            mode = GlassMode.Full,
            cornerRadius = 28.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .fillMaxWidth()
                .height(72.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { item ->
                    val selected = root?.tab == item.tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.navigate(item.tab) }
                            .padding(vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (item.mark == "+") 36.dp else 28.dp)
                                .background(
                                    if (selected) BanshaoColors.Terracotta else Color.Transparent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.mark,
                                color = if (selected) Color.White else BanshaoColors.InkMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (item.mark == "+") 24.sp else 18.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = if (selected) BanshaoColors.Terracotta else BanshaoColors.InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
