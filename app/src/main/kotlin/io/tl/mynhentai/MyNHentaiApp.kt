package io.tl.mynhentai

import android.app.Application
import io.tl.mynhentai.di.databaseModule
import io.tl.mynhentai.di.imageModule
import io.tl.mynhentai.di.networkModule
import io.tl.mynhentai.di.repositoryModule
import io.tl.mynhentai.di.viewModelModule
import io.tl.mynhentai.data.repository.AccountRepository
import io.tl.mynhentai.data.repository.MangaRepository
import io.tl.mynhentai.data.tracker.UsageTracker
import io.tl.mynhentai.ui.components.NotificationHelper
import org.koin.android.ext.koin.androidContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin

class MyNHentaiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        val koinApplication = startKoin {
            androidContext(this@MyNHentaiApp)
            modules(
                networkModule,
                imageModule,
                databaseModule,
                repositoryModule,
                viewModelModule
            )
        }
        koinApplication.koin.get<UsageTracker>().install()
        koinApplication.koin.get<AccountRepository>().scheduleStartupSync()
        val repository = koinApplication.koin.get<MangaRepository>()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Refresh on every process start so changed CDN server lists are picked up; a
            // cached list keeps cold starts working if this request fails.
            runCatching { repository.refreshCdn() }
        }
    }
}
