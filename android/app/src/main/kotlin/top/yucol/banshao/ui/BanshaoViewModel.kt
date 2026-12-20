package top.yucol.banshao.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.yucol.banshao.core.network.ApiException
import top.yucol.banshao.data.BanshaoRepository
import top.yucol.banshao.data.DishCardDto
import top.yucol.banshao.data.OverviewDto
import top.yucol.banshao.data.SessionSnapshot
import top.yucol.banshao.data.SpaceSummaryDto
import top.yucol.banshao.data.TonightResponseDto
import top.yucol.banshao.data.UserDto

data class BanshaoUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val user: UserDto? = null,
    val spaces: List<SpaceSummaryDto> = emptyList(),
    val activeSpaceId: String? = null,
    val overview: OverviewDto? = null,
    val dishes: List<DishCardDto> = emptyList(),
    val tonight: TonightResponseDto? = null,
    val errorMessage: String? = null
) {
    val activeSpace: SpaceSummaryDto?
        get() = spaces.firstOrNull { it.id == activeSpaceId } ?: spaces.firstOrNull()
}

class BanshaoViewModel(private val repository: BanshaoRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(BanshaoUiState())
    val uiState: StateFlow<BanshaoUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val restored = repository.restore()
            if (restored == null) {
                _uiState.update { it.copy(loading = false) }
            } else {
                activate(restored)
            }
        }
    }

    fun login(email: String, password: String) = launchTask {
        activate(repository.login(email, password))
    }

    fun register(email: String, password: String, nickname: String) = launchTask {
        activate(repository.register(email, password, nickname))
    }

    fun createSpace(name: String) = launchTask {
        activate(repository.createSpace(name))
    }

    fun acceptInvite(value: String) = launchTask {
        activate(repository.acceptInvite(value))
    }

    fun switchSpace(spaceId: String) {
        repository.setActiveSpace(spaceId)
        _uiState.update { it.copy(activeSpaceId = spaceId, overview = null, dishes = emptyList()) }
        viewModelScope.launch { loadDashboard(spaceId) }
    }

    fun refresh() {
        val spaceId = _uiState.value.activeSpace?.id ?: return
        viewModelScope.launch { loadDashboard(spaceId) }
    }

    fun createDish(name: String, changeSummary: String, outcome: String) = launchTask {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        repository.createDish(spaceId, name, changeSummary, outcome)
        loadDashboard(spaceId)
    }

    fun loadTonight(exclude: List<String> = emptyList()) = launchTask {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        val result = repository.tonight(spaceId, exclude)
        _uiState.update { it.copy(tonight = result) }
    }

    fun clearTonight() {
        _uiState.update { it.copy(tonight = null) }
    }

    fun logout() = launchTask(clearSession = true) {
        repository.logout()
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun launchTask(clearSession: Boolean = false, block: suspend () -> Unit) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, errorMessage = null) }
            try {
                block()
                if (clearSession) {
                    _uiState.value = BanshaoUiState(loading = false)
                } else {
                    _uiState.update { it.copy(busy = false) }
                }
            } catch (error: ApiException) {
                _uiState.update { it.copy(busy = false, errorMessage = error.message) }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(busy = false, errorMessage = "刚才没有成功，请稍后再试。")
                }
            }
        }
    }

    private suspend fun activate(snapshot: SessionSnapshot) {
        val stored = repository.activeSpaceId()
        val active = snapshot.spaces.firstOrNull { it.id == stored } ?: snapshot.spaces.firstOrNull()
        if (active != null) repository.setActiveSpace(active.id)
        _uiState.update {
            it.copy(
                loading = false,
                user = snapshot.user,
                spaces = snapshot.spaces,
                activeSpaceId = active?.id,
                overview = null,
                dishes = emptyList()
            )
        }
        if (active != null) loadDashboard(active.id)
    }

    private suspend fun loadDashboard(spaceId: String) = coroutineScope {
        val overview = async { repository.overview(spaceId) }
        val dishes = async { repository.dishes(spaceId) }
        val loadedOverview = overview.await()
        val loadedDishes = dishes.await()
        if (_uiState.value.activeSpaceId == spaceId) {
            _uiState.update {
                it.copy(overview = loadedOverview, dishes = loadedDishes.items, busy = false)
            }
        }
    }
}
