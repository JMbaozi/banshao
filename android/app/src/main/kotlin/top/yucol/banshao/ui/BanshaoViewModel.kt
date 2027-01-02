package top.yucol.banshao.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.yucol.banshao.core.network.ApiException
import top.yucol.banshao.data.BanshaoRepository
import top.yucol.banshao.data.CookLogDto
import top.yucol.banshao.data.DishCreateRequest
import top.yucol.banshao.data.DishDto
import top.yucol.banshao.data.FailedVersionItemDto
import top.yucol.banshao.data.InviteResultDto
import top.yucol.banshao.data.MediaAssetDto
import top.yucol.banshao.data.OverviewDto
import top.yucol.banshao.data.QuickVersionRequest
import top.yucol.banshao.data.SessionSnapshot
import top.yucol.banshao.data.SpaceDetailDto
import top.yucol.banshao.data.SpaceSummaryDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.TonightResponseDto
import top.yucol.banshao.data.UserDto
import top.yucol.banshao.data.VersionDto
import top.yucol.banshao.data.VersionPayload
import top.yucol.banshao.update.AndroidUpdateManager
import top.yucol.banshao.update.InstallLaunchResult
import top.yucol.banshao.update.UpdateCheckResult
import top.yucol.banshao.update.UpdateException
import top.yucol.banshao.update.UpdateInstallEvent
import top.yucol.banshao.update.UpdatePhase
import top.yucol.banshao.update.UpdateUiState

enum class AppTab {
    Home,
    Menu,
    Create,
    Settings
}

sealed interface AppRoute {
    data class Root(val tab: AppTab) : AppRoute
    data object Tonight : AppRoute
    data class DishDetail(val dishId: String, val versionId: String? = null) : AppRoute
    data class VersionEditor(
        val dishId: String,
        val versionId: String? = null,
        val baseVersionId: String? = null
    ) : AppRoute
}

data class MenuFilters(
    val query: String = "",
    val status: String = "all",
    val equipment: String? = null,
    val maxMinutes: Int? = null,
    val sort: String = "recent"
)

data class BanshaoUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val uploading: Boolean = false,
    val user: UserDto? = null,
    val spaces: List<SpaceSummaryDto> = emptyList(),
    val activeSpaceId: String? = null,
    val route: AppRoute = AppRoute.Root(AppTab.Home),
    val overview: OverviewDto? = null,
    val overviewLoading: Boolean = false,
    val menuFilters: MenuFilters = MenuFilters(),
    val dishes: List<DishDto> = emptyList(),
    val menuTotal: Int = 0,
    val menuPage: Int = 1,
    val menuLoading: Boolean = false,
    val menuLoadingMore: Boolean = false,
    val failedVersions: List<FailedVersionItemDto> = emptyList(),
    val tonight: TonightResponseDto? = null,
    val tonightLoading: Boolean = false,
    val dish: DishDto? = null,
    val dishLoading: Boolean = false,
    val spaceDetail: SpaceDetailDto? = null,
    val spaceLoading: Boolean = false,
    val invite: InviteResultDto? = null,
    val update: UpdateUiState = UpdateUiState(),
    val errorMessage: String? = null,
    val noticeMessage: String? = null
) {
    val activeSpace: SpaceSummaryDto?
        get() = spaces.firstOrNull { it.id == activeSpaceId } ?: spaces.firstOrNull()
}

class BanshaoViewModel(
    private val repository: BanshaoRepository,
    private val updater: AndroidUpdateManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        BanshaoUiState(update = UpdateUiState(enabled = updater.enabled))
    )
    val uiState: StateFlow<BanshaoUiState> = _uiState.asStateFlow()

    private val backStack = ArrayDeque<AppRoute>()
    private var menuJob: Job? = null
    private var dishJob: Job? = null
    private var tonightJob: Job? = null
    private var updateJob: Job? = null
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            updater.installEvents.collect { event ->
                if (event is UpdateInstallEvent.Failed && _uiState.value.update.phase == UpdatePhase.AwaitingConfirmation) {
                    _uiState.update {
                        it.copy(
                            update = it.update.copy(
                                phase = UpdatePhase.Available,
                                dialogVisible = true,
                                message = event.message
                            )
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            val restored = repository.restore()
            if (restored == null) {
                _uiState.update { it.copy(loading = false) }
            } else {
                activate(restored)
            }
        }
        viewModelScope.launch { runUpdateCheck(manual = false) }
    }

    fun login(email: String, password: String) = mutate {
        activate(repository.login(email, password))
    }

    fun register(email: String, password: String, nickname: String) = mutate {
        activate(repository.register(email, password, nickname))
    }

    fun createSpace(name: String) = mutate {
        activate(repository.createSpace(name))
        notify("新的小厨房已经开好了。")
    }

    fun acceptInvite(value: String) = mutate {
        activate(repository.acceptInvite(value))
        notify("已经加入这间厨房。")
    }

    fun switchSpace(spaceId: String) {
        if (spaceId == _uiState.value.activeSpace?.id) return
        repository.setActiveSpace(spaceId)
        backStack.clear()
        _uiState.update {
            it.copy(
                activeSpaceId = spaceId,
                route = AppRoute.Root(AppTab.Home),
                overview = null,
                dishes = emptyList(),
                dish = null,
                spaceDetail = null,
                tonight = null,
                invite = null,
                menuFilters = MenuFilters()
            )
        }
        viewModelScope.launch { loadOverview(spaceId) }
    }

    fun refresh() {
        val spaceId = _uiState.value.activeSpace?.id ?: return
        viewModelScope.launch { loadOverview(spaceId) }
    }

    fun navigate(tab: AppTab) {
        backStack.clear()
        _uiState.update { it.copy(route = AppRoute.Root(tab), errorMessage = null) }
        when (tab) {
            AppTab.Menu -> loadMenu(reset = true)
            AppTab.Create -> Unit
            AppTab.Settings -> loadSpace()
            AppTab.Home -> refresh()
        }
    }

    fun openTonight() {
        pushRoute(AppRoute.Tonight)
    }

    fun openDish(dishId: String, versionId: String? = null) {
        val current = _uiState.value.route
        if (current is AppRoute.DishDetail && current.dishId == dishId) {
            _uiState.update { it.copy(route = AppRoute.DishDetail(dishId, versionId)) }
        } else {
            pushRoute(AppRoute.DishDetail(dishId, versionId))
        }
        loadDish(dishId, versionId)
    }

    fun openVersionEditor(dishId: String, versionId: String? = null, baseVersionId: String? = null) {
        pushRoute(AppRoute.VersionEditor(dishId, versionId, baseVersionId))
        val sourceId = versionId ?: baseVersionId
        if (sourceId != null) {
            loadDish(dishId, sourceId)
        } else if (_uiState.value.dish?.id != dishId) {
            loadDish(dishId, null)
        }
    }

    fun back(): Boolean {
        val previous = backStack.removeLastOrNull() ?: return false
        _uiState.update { it.copy(route = previous, errorMessage = null) }
        when (val route = previous) {
            is AppRoute.Root -> when (route.tab) {
                AppTab.Menu -> loadMenu(reset = true)
                AppTab.Settings -> loadSpace()
                AppTab.Home -> refresh()
                AppTab.Create -> Unit
            }
            is AppRoute.DishDetail -> loadDish(route.dishId, route.versionId)
            is AppRoute.VersionEditor -> Unit
            AppRoute.Tonight -> Unit
        }
        return true
    }

    fun setMenuQuery(query: String) = updateMenuFilters { copy(query = query.take(60)) }

    fun setMenuStatus(status: String) = updateMenuFilters { copy(status = status) }

    fun setMenuEquipment(equipment: String?) = updateMenuFilters { copy(equipment = equipment) }

    fun setMenuMaxMinutes(maxMinutes: Int?) = updateMenuFilters { copy(maxMinutes = maxMinutes) }

    fun setMenuSort(sort: String) = updateMenuFilters { copy(sort = sort) }

    fun refreshMenu() = loadMenu(reset = true)

    fun loadMoreMenu() {
        val state = _uiState.value
        if (state.menuLoading || state.menuLoadingMore || state.dishes.size >= state.menuTotal) return
        loadMenu(reset = false)
    }

    private fun updateMenuFilters(transform: MenuFilters.() -> MenuFilters) {
        val next = _uiState.value.menuFilters.transform()
        if (next == _uiState.value.menuFilters) return
        _uiState.update { it.copy(menuFilters = next) }
        loadMenu(reset = true)
    }

    private fun loadMenu(reset: Boolean) {
        val state = _uiState.value
        val spaceId = state.activeSpace?.id ?: return
        val filters = state.menuFilters
        if (reset) menuJob?.cancel()
        val targetPage = if (reset) 1 else state.menuPage + 1
        val job = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    menuLoading = reset,
                    menuLoadingMore = !reset,
                    errorMessage = null
                )
            }
            try {
                if (filters.status == "failed") {
                    val page = repository.failedVersions(spaceId, targetPage)
                    if (_uiState.value.activeSpaceId == spaceId) {
                        _uiState.update {
                            it.copy(
                                failedVersions = if (reset) page.items else it.failedVersions + page.items,
                                menuTotal = page.total,
                                menuPage = page.page,
                                menuLoading = false,
                                menuLoadingMore = false
                            )
                        }
                    }
                } else {
                    val page = repository.dishes(
                        spaceId = spaceId,
                        status = filters.status.takeUnless { value -> value == "all" },
                        equipment = filters.equipment,
                        maxMinutes = filters.maxMinutes,
                        query = filters.query.takeIf { it.isNotBlank() },
                        sort = filters.sort,
                        page = targetPage
                    )
                    if (_uiState.value.activeSpaceId == spaceId && _uiState.value.menuFilters == filters) {
                        _uiState.update {
                            it.copy(
                                dishes = if (reset) page.items else it.dishes + page.items,
                                menuTotal = page.total,
                                menuPage = page.page,
                                menuLoading = false,
                                menuLoadingMore = false
                            )
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update {
                    it.copy(
                        menuLoading = false,
                        menuLoadingMore = false,
                        errorMessage = error.message
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        menuLoading = false,
                        menuLoadingMore = false,
                        errorMessage = "菜单暂时没有端上来，请稍后再试。"
                    )
                }
            }
        }
        menuJob = job
    }

    fun createDish(
        name: String,
        status: String,
        tags: List<String>,
        versionPayload: VersionPayload?,
        draftKey: String?
    ) = mutate {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        val firstVersion = versionPayload?.toQuickVersion()
        val created = repository.createDish(
            spaceId,
            DishCreateRequest(
                name = name.trim(),
                status = status,
                tags = tags,
                firstVersion = firstVersion
            )
        )
        draftKey?.let(repository::clearDraft)
        backStack.clear()
        backStack.addLast(AppRoute.Root(AppTab.Home))
        _uiState.update {
            it.copy(
                route = AppRoute.DishDetail(created.id, created.selectedVersion?.id),
                dish = created,
                dishLoading = false
            )
        }
        notify(if (versionPayload == null) "已经放进待复刻，等你们哪天开火。" else "已经存进我们的菜单。")
        loadOverview(spaceId)
    }

    fun createVersion(
        dishId: String,
        payload: VersionPayload,
        basedOnVersionId: String?,
        setAsCurrent: Boolean,
        draftKey: String
    ) = mutate {
        val result = repository.createVersion(dishId, payload, basedOnVersionId, setAsCurrent)
        repository.clearDraft(draftKey)
        val refreshed = repository.dish(dishId, result.id)
        replaceWithDetail(dishId, result.id, refreshed)
        notify(if (payload.outcome == "failed") "翻车版本也收进配方里了。" else "已存下新的版本。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun updateVersion(
        dishId: String,
        versionId: String,
        payload: VersionPayload,
        revision: Int,
        draftKey: String
    ) = mutate {
        val result = repository.updateVersion(versionId, payload, revision)
        repository.clearDraft(draftKey)
        val refreshed = repository.dish(dishId, result.id)
        replaceWithDetail(dishId, result.id, refreshed)
        notify("这一版的修改已经保存。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun saveTasting(dishId: String, versionId: String, input: TastingInputDto) = mutate {
        repository.upsertTasting(versionId, input)
        val refreshed = repository.dish(dishId, versionId)
        _uiState.update { it.copy(dish = refreshed, dishLoading = false) }
        notify("这次的味道，已经认真记下了。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun logCook(dishId: String, versionId: String, note: String?) = mutate {
        repository.createCookLog(versionId, note?.trim()?.takeIf { it.isNotBlank() })
        val refreshed = repository.dish(dishId, versionId)
        _uiState.update { it.copy(dish = refreshed, dishLoading = false) }
        notify("记下了。这一顿已经存进最近做过。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun setCurrentVersion(dishId: String, versionId: String) = mutate {
        val dish = _uiState.value.dish ?: repository.dish(dishId, versionId)
        repository.setCurrentVersion(dishId, versionId, dish.revision)
        val refreshed = repository.dish(dishId, versionId)
        _uiState.update {
            it.copy(
                route = AppRoute.DishDetail(dishId, versionId),
                dish = refreshed,
                dishLoading = false
            )
        }
        notify("已经换成当前版本，旧版本仍然留在时间里。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun archiveDish(dishId: String, archived: Boolean) = mutate {
        val dish = _uiState.value.dish ?: error("菜品还没有加载完成")
        val selectedId = dish.selectedVersion?.id
        repository.updateDishStatus(dishId, if (archived) "archived" else "experiment", dish.revision)
        val refreshed = repository.dish(dishId, selectedId)
        _uiState.update { it.copy(dish = refreshed, dishLoading = false) }
        notify(if (archived) "已收进归档，需要时可以恢复。" else "这道菜已经回到菜单。")
        _uiState.value.activeSpace?.id?.let { loadOverview(it) }
    }

    fun uploadImages(uris: List<Uri>, onUploaded: (MediaAssetDto) -> Unit) {
        if (uris.isEmpty() || _uiState.value.uploading) return
        val spaceId = _uiState.value.activeSpace?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(uploading = true, errorMessage = null) }
            try {
                uris.forEach { uri ->
                    val asset = repository.upload(spaceId, uri)
                    onUploaded(asset)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update { it.copy(errorMessage = error.message) }
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "照片没有上传成功，请换一张再试。") }
            } finally {
                _uiState.update { it.copy(uploading = false) }
            }
        }
    }

    fun loadDraft(key: String): VersionPayload? = repository.loadDraft(key)

    fun saveDraft(key: String, payload: VersionPayload) = repository.saveDraft(key, payload)

    suspend fun bitmap(path: String): Bitmap? = repository.loadBitmap(path)

    fun loadTonight(
        equipment: String?,
        maxMinutes: Int?,
        includeExperiment: Boolean,
        exclude: List<String>
    ) {
        tonightJob?.cancel()
        val spaceId = _uiState.value.activeSpace?.id ?: return
        tonightJob = viewModelScope.launch {
            _uiState.update { it.copy(tonightLoading = true, errorMessage = null) }
            try {
                val result = repository.tonight(spaceId, equipment, maxMinutes, includeExperiment, exclude)
                if (_uiState.value.activeSpaceId == spaceId) {
                    _uiState.update { it.copy(tonight = result, tonightLoading = false) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update { it.copy(tonightLoading = false, errorMessage = error.message) }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(tonightLoading = false, errorMessage = "今晚的候选菜没有端出来，请稍后再试。")
                }
            }
        }
    }

    fun loadSpace() {
        val spaceId = _uiState.value.activeSpace?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(spaceLoading = true, errorMessage = null) }
            try {
                val detail = repository.space(spaceId)
                _uiState.update { it.copy(spaceDetail = detail, spaceLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update { it.copy(spaceLoading = false, errorMessage = error.message) }
            } catch (_: Throwable) {
                _uiState.update { it.copy(spaceLoading = false, errorMessage = "空间信息暂时打不开。") }
            }
        }
    }

    fun renameSpace(name: String) = mutate {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        val detail = repository.renameSpace(spaceId, name)
        val snapshot = repository.refreshSession()
        _uiState.update {
            it.copy(
                spaceDetail = detail,
                user = snapshot.user,
                spaces = snapshot.spaces,
                activeSpaceId = spaceId
            )
        }
        notify("空间名字已经改好。")
    }

    fun createInvite() = mutate {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        val invite = repository.createInvite(spaceId)
        _uiState.update { it.copy(invite = invite) }
        notify("新邀请已经生成，旧邀请自动失效。")
    }

    fun clearInvite() {
        _uiState.update { it.copy(invite = null) }
    }

    fun leaveSpace() = mutate {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        repository.leaveSpace(spaceId)
        acceptUpdatedSession(repository.refreshSession())
        notify("已经离开这间厨房，你的试吃记录也已移除。")
    }

    fun deleteSpace(confirmName: String) = mutate {
        val spaceId = _uiState.value.activeSpace?.id ?: error("还没有空间")
        repository.deleteSpace(spaceId, confirmName)
        acceptUpdatedSession(repository.refreshSession())
        notify("空间已经删除。")
    }

    fun updateNickname(nickname: String) = mutate {
        val updated = repository.updateProfile(nickname)
        val snapshot = repository.refreshSession()
        _uiState.update {
            it.copy(
                user = updated,
                spaces = snapshot.spaces,
                activeSpaceId = snapshot.spaces.firstOrNull { space -> space.id == it.activeSpaceId }?.id
                    ?: snapshot.spaces.firstOrNull()?.id
            )
        }
        notify("昵称已经更新。")
    }

    fun changePassword(currentPassword: String, newPassword: String) = mutate {
        repository.changePassword(currentPassword, newPassword)
        notify("密码已更新，其他设备上的登录已经退出。")
    }

    fun logout() = mutate(clearSession = true) {
        repository.logout()
    }

    fun clearMessage() {
        _uiState.update { it.copy(errorMessage = null, noticeMessage = null) }
    }

    fun clearError() = clearMessage()

    fun checkForUpdates() {
        synchronized(this) {
            if (
                !updater.enabled ||
                updateJob?.isActive == true ||
                downloadJob?.isActive == true ||
                _uiState.value.update.phase == UpdatePhase.Checking
            ) {
                return
            }
            updateJob = viewModelScope.launch { runUpdateCheck(manual = true) }
        }
    }

    fun showUpdateDialog() {
        if (_uiState.value.update.update == null) return
        _uiState.update { it.copy(update = it.update.copy(dialogVisible = true)) }
    }

    fun dismissUpdateDialog() {
        val update = _uiState.value.update
        if (update.update?.mandatory == true) return
        if (update.phase == UpdatePhase.Downloading) return
        _uiState.update { it.copy(update = it.update.copy(dialogVisible = false)) }
    }

    fun startUpdate() {
        val available = _uiState.value.update.update ?: return
        if (!updater.enabled) return
        synchronized(this) {
            if (downloadJob?.isActive == true) return
            downloadJob = viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        update = it.update.copy(
                            phase = UpdatePhase.Downloading,
                            downloadedBytes = 0L,
                            dialogVisible = true,
                            permissionRequired = false,
                            message = null
                        )
                    )
                }
                try {
                    val apkFile = updater.prepareUpdate(available) { downloaded, _ ->
                        _uiState.update { state ->
                            if (
                                state.update.phase == UpdatePhase.Downloading &&
                                state.update.update?.versionCode == available.versionCode
                            ) {
                                state.copy(
                                    update = state.update.copy(downloadedBytes = downloaded)
                                )
                            } else {
                                state
                            }
                        }
                    }
                    val result = updater.installPrepared(available, apkFile)
                    _uiState.update { state ->
                        if (state.update.update?.versionCode != available.versionCode) {
                            state
                        } else if (result == InstallLaunchResult.Started) {
                            state.copy(
                                update = state.update.copy(
                                    phase = UpdatePhase.AwaitingConfirmation,
                                    downloadedBytes = available.sizeBytes,
                                    permissionRequired = false,
                                    message = null
                                )
                            )
                        } else {
                            state.copy(
                                update = state.update.copy(
                                    phase = UpdatePhase.Available,
                                    permissionRequired = true,
                                    message = "请先允许半勺安装未知应用，返回后再点“继续安装”。"
                                )
                            )
                        }
                    }
                } catch (error: CancellationException) {
                    _uiState.update { state ->
                        if (state.update.update?.versionCode == available.versionCode) {
                            state.copy(
                                update = state.update.copy(
                                    phase = UpdatePhase.Available,
                                    downloadedBytes = 0L,
                                    message = null
                                )
                            )
                        } else {
                            state
                        }
                    }
                    throw error
                } catch (error: UpdateException) {
                    _uiState.update { state ->
                        if (state.update.update?.versionCode == available.versionCode) {
                            state.copy(
                                update = state.update.copy(
                                    phase = UpdatePhase.Available,
                                    permissionRequired = false,
                                    dialogVisible = true,
                                    message = error.message
                                )
                            )
                        } else {
                            state
                        }
                    }
                } catch (_: RuntimeException) {
                    _uiState.update { state ->
                        if (state.update.update?.versionCode == available.versionCode) {
                            state.copy(
                                update = state.update.copy(
                                    phase = UpdatePhase.Available,
                                    permissionRequired = false,
                                    dialogVisible = true,
                                    message = "更新没有完成，请稍后重试。"
                                )
                            )
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        updater.cancelDownload()
    }

    private suspend fun runUpdateCheck(manual: Boolean) {
        val before = _uiState.value.update
        if (!updater.enabled || before.phase == UpdatePhase.Checking) return
        if (!manual && (before.phase == UpdatePhase.Downloading || before.phase == UpdatePhase.AwaitingConfirmation)) {
            return
        }
        _uiState.update {
            it.copy(
                update = it.update.copy(
                    phase = UpdatePhase.Checking,
                    permissionRequired = false,
                    message = null
                )
            )
        }
        try {
            when (val result = updater.check(force = manual)) {
                UpdateCheckResult.Skipped -> restoreUpdateState(before)
                UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            update = it.update.copy(
                                phase = UpdatePhase.Idle,
                                update = null,
                                downloadedBytes = 0L,
                                dialogVisible = false,
                                permissionRequired = false,
                                message = null
                            )
                        )
                    }
                    if (manual) notify("已经是最新版本。")
                }
                is UpdateCheckResult.Available -> {
                    _uiState.update {
                        it.copy(
                            update = it.update.copy(
                                phase = UpdatePhase.Available,
                                update = result.update,
                                downloadedBytes = 0L,
                                dialogVisible = true,
                                permissionRequired = false,
                                message = null
                            )
                        )
                    }
                }
            }
        } catch (error: CancellationException) {
            restoreUpdateState(before)
            throw error
        } catch (error: UpdateException) {
            restoreUpdateState(before)
            if (manual) notify(error.message ?: "检查更新失败，请稍后重试。")
        } catch (_: Throwable) {
            restoreUpdateState(before)
            if (manual) notify("检查更新失败，请稍后重试。")
        }
    }

    private fun restoreUpdateState(previous: UpdateUiState) {
        _uiState.update {
            val phase = if (previous.phase == UpdatePhase.Checking) UpdatePhase.Idle else previous.phase
            it.copy(update = previous.copy(phase = phase))
        }
    }

    private fun loadDish(dishId: String, versionId: String?) {
        dishJob?.cancel()
        dishJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    dishLoading = true,
                    dish = it.dish?.takeIf { dish -> dish.id == dishId },
                    errorMessage = null
                )
            }
            try {
                val dish = repository.dish(dishId, versionId)
                _uiState.update {
                    it.copy(
                        dish = dish,
                        dishLoading = false,
                        route = when (val route = it.route) {
                            is AppRoute.DishDetail ->
                                if (route.dishId == dishId) {
                                    AppRoute.DishDetail(dishId, route.versionId ?: dish.selectedVersion?.id)
                                } else route
                            is AppRoute.VersionEditor ->
                                if (route.dishId == dishId) route else route
                            else -> it.route
                        }
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update {
                    it.copy(
                        dishLoading = false,
                        errorMessage = if (error.status == 404) "找不到这道菜，它可能已经被删除。" else error.message
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(dishLoading = false, errorMessage = "这道菜暂时打不开，请稍后再试。")
                }
            }
        }
    }

    private suspend fun loadOverview(spaceId: String) {
        _uiState.update { it.copy(overviewLoading = true) }
        try {
            val overview = repository.overview(spaceId)
            if (_uiState.value.activeSpaceId == spaceId) {
                _uiState.update { it.copy(overview = overview, overviewLoading = false) }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _uiState.update { it.copy(overviewLoading = false, errorMessage = error.message) }
        } catch (_: Throwable) {
            _uiState.update {
                it.copy(overviewLoading = false, errorMessage = "首页暂时没有端上来，请稍后再试。")
            }
        }
    }

    private fun pushRoute(route: AppRoute) {
        val current = _uiState.value.route
        if (current != route) backStack.addLast(current)
        _uiState.update { it.copy(route = route, errorMessage = null) }
    }

    private fun replaceWithDetail(dishId: String, versionId: String?, dish: DishDto) {
        if (backStack.lastOrNull() is AppRoute.DishDetail) {
            val previous = backStack.lastOrNull() as AppRoute.DishDetail
            if (previous.dishId == dishId) backStack.removeLast()
        }
        _uiState.update {
            it.copy(
                route = AppRoute.DishDetail(dishId, versionId),
                dish = dish,
                dishLoading = false
            )
        }
    }

    private fun VersionPayload.toQuickVersion(): QuickVersionRequest = QuickVersionRequest(
        versionTitle = versionTitle,
        sourceType = sourceType,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        changeSummary = changeSummary,
        outcome = outcome,
        resultNote = resultNote,
        nextChange = nextChange,
        ingredients = ingredients,
        steps = steps,
        equipment = equipment,
        equipmentParams = equipmentParams,
        timeMinutes = timeMinutes,
        servings = servings,
        mediaIds = mediaIds,
        tasting = tasting
    )

    private fun activate(snapshot: SessionSnapshot) {
        val stored = repository.activeSpaceId()
        val active = snapshot.spaces.firstOrNull { it.id == stored } ?: snapshot.spaces.firstOrNull()
        if (active != null) repository.setActiveSpace(active.id)
        backStack.clear()
        _uiState.update {
            it.copy(
                loading = false,
                user = snapshot.user,
                spaces = snapshot.spaces,
                activeSpaceId = active?.id,
                route = AppRoute.Root(AppTab.Home),
                overview = null,
                dishes = emptyList(),
                failedVersions = emptyList(),
                dish = null,
                spaceDetail = null,
                tonight = null,
                invite = null,
                menuFilters = MenuFilters()
            )
        }
        if (active != null) {
            viewModelScope.launch { loadOverview(active.id) }
        }
    }

    private fun acceptUpdatedSession(snapshot: SessionSnapshot) {
        val active = snapshot.spaces.firstOrNull()
        if (active != null) repository.setActiveSpace(active.id)
        backStack.clear()
        _uiState.update {
            it.copy(
                user = snapshot.user,
                spaces = snapshot.spaces,
                activeSpaceId = active?.id,
                route = AppRoute.Root(AppTab.Home),
                overview = null,
                dishes = emptyList(),
                dish = null,
                spaceDetail = null,
                invite = null
            )
        }
        if (active != null) {
            viewModelScope.launch { loadOverview(active.id) }
        }
    }

    private fun mutate(clearSession: Boolean = false, block: suspend () -> Unit) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, errorMessage = null, noticeMessage = null) }
            try {
                block()
                if (clearSession) {
                    backStack.clear()
                    _uiState.value = BanshaoUiState(
                        loading = false,
                        update = _uiState.value.update
                    )
                } else {
                    _uiState.update { it.copy(busy = false) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _uiState.update { it.copy(busy = false, errorMessage = error.message) }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(busy = false, errorMessage = "刚才没有成功，请稍后再试。")
                }
            }
        }
    }

    private fun notify(message: String) {
        _uiState.update { it.copy(noticeMessage = message) }
    }
}
