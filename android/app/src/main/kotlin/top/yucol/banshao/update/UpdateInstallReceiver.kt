package top.yucol.banshao.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import top.yucol.banshao.BanshaoApplication

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        val manager = (context.applicationContext as? BanshaoApplication)
            ?.container
            ?.updateManager
            ?: return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmation = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            if (confirmation == null) {
                manager.reportInstallStatus(
                    PackageInstaller.STATUS_FAILURE,
                    "系统没有返回安装确认页面。"
                )
                return
            }
            confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(confirmation) }
                .onFailure {
                    manager.reportInstallStatus(
                        PackageInstaller.STATUS_FAILURE,
                        "无法打开系统安装确认页面。"
                    )
                }
            return
        }
        if (status != PackageInstaller.STATUS_SUCCESS) {
            manager.reportInstallStatus(
                status,
                intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
            )
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "top.yucol.banshao.action.INSTALL_STATUS"
        const val EXTRA_SESSION_ID = "session_id"
    }
}
