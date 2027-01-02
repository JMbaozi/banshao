package top.yucol.banshao

import android.app.Application
import top.yucol.banshao.core.auth.TokenStore
import top.yucol.banshao.core.network.BanshaoApi
import top.yucol.banshao.core.network.buildHttpClients
import top.yucol.banshao.data.BanshaoRepository
import top.yucol.banshao.update.AndroidUpdateManager

class BanshaoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
    val tokenStore = TokenStore(application)
    private val clients = buildHttpClients(BuildConfig.API_BASE_URL, tokenStore)
    val api = BanshaoApi(BuildConfig.API_BASE_URL, clients.first)
    val repository = BanshaoRepository(api, tokenStore, application)
    val updateManager = AndroidUpdateManager(
        context = application,
        client = clients.second,
        manifestUrl = BuildConfig.UPDATE_MANIFEST_URL,
        fallbackManifestUrl = BuildConfig.UPDATE_FALLBACK_MANIFEST_URL
    )
}
