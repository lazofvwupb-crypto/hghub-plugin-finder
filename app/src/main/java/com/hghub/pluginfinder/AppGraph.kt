package com.hghub.pluginfinder

import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.data.PluginStore
import com.hghub.pluginfinder.data.PluginRepository

/**
 * 进程内单例容器：只暴露仓库与本地存储，避免引入依赖注入框架。
 */
object AppGraph {

    @Volatile
    private var repository: PluginRepository? = null

    @Volatile
    private var store: PluginStore? = null

    fun repository(context: android.content.Context): PluginRepository {
        return repository ?: synchronized(this) {
            repository ?: PluginRepository(context.applicationContext).also { repository = it }
        }
    }

    fun store(context: android.content.Context): PluginStore {
        return store ?: synchronized(this) {
            store ?: PluginStore(context.applicationContext).also { store = it }
        }
    }

    fun installedItems(context: android.content.Context): List<PluginItem> =
        store(context).installedItems()
}
