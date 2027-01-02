package top.yucol.banshao

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.ui.AuthScreen
import top.yucol.banshao.ui.BanshaoMark
import top.yucol.banshao.ui.BanshaoViewModel
import top.yucol.banshao.ui.MainScreen
import top.yucol.banshao.ui.OnboardingScreen
import top.yucol.banshao.ui.UpdateDialog

@Composable
fun BanshaoApp() {
    val application = LocalContext.current.applicationContext as BanshaoApplication
    val factory = viewModelFactory {
        initializer {
            BanshaoViewModel(
                repository = application.container.repository,
                updater = application.container.updateManager
            )
        }
    }
    val viewModel: BanshaoViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(BanshaoColors.Field)
    ) {
        when {
            state.loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BanshaoMark(Modifier.size(86.dp))
                        Text(
                            "半勺",
                            modifier = Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.displaySmall,
                            color = BanshaoColors.Ink,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            state.user == null -> AuthScreen(
                busy = state.busy,
                errorMessage = state.errorMessage,
                onClearError = viewModel::clearError,
                onLogin = viewModel::login,
                onRegister = viewModel::register
            )
            state.spaces.isEmpty() -> OnboardingScreen(
                nickname = state.user?.nickname.orEmpty(),
                busy = state.busy,
                errorMessage = state.errorMessage,
                onClearError = viewModel::clearError,
                onCreate = viewModel::createSpace,
                onJoin = viewModel::acceptInvite
            )
            else -> MainScreen(state, viewModel)
        }
        UpdateDialog(
            state = state.update,
            onDismiss = viewModel::dismissUpdateDialog,
            onStart = viewModel::startUpdate,
            onCancelDownload = viewModel::cancelUpdateDownload
        )
    }
}
