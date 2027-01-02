package top.yucol.banshao.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import top.yucol.banshao.designsystem.BanshaoColors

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
            .background(BanshaoColors.Field)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(BanshaoColors.Field)
            )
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
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(168.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.32f to Color(0xFFFAF6EE).copy(alpha = 0.62f),
                            0.62f to Color(0xFFFAF6EE).copy(alpha = 0.84f),
                            1f to Color(0xFFFAF6EE).copy(alpha = 0.94f)
                        )
                    )
            )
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
                color = if (isError) BanshaoColors.Bubble else BanshaoColors.Mint,
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = BanshaoColors.Ink,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        BanshaoBottomBar(
            backdrop = backdrop,
            selectedTab = root?.tab,
            onNavigate = viewModel::navigate,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
