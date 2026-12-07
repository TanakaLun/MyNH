package io.tl.mynhentai.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import io.tl.mynhentai.data.api.CdnRepository
import io.tl.mynhentai.data.api.AccountService
import io.tl.mynhentai.data.api.AuthInterceptor
import io.tl.mynhentai.data.api.MangaService
import io.tl.mynhentai.data.api.RateLimitInterceptor
import io.tl.mynhentai.data.local.AccountStore
import io.tl.mynhentai.data.local.MangaDatabase
import io.tl.mynhentai.data.local.BackupHelper
import io.tl.mynhentai.data.local.PowerSaveModeTracker
import io.tl.mynhentai.data.local.SecretStore
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.local.DownloadStateHolder
import io.tl.mynhentai.data.local.DownloadTaskStore
import io.tl.mynhentai.data.local.OfflineStore
import java.io.File
import io.tl.mynhentai.data.repository.AccountRepository
import io.tl.mynhentai.data.repository.MangaRepository
import io.tl.mynhentai.data.repository.UsageRepository
import io.tl.mynhentai.data.tracker.UsageTracker
import io.tl.mynhentai.ui.account.AccountViewModel
import io.tl.mynhentai.ui.detail.DetailViewModel
import io.tl.mynhentai.ui.history.HistoryViewModel
import io.tl.mynhentai.ui.home.HomeViewModel
import io.tl.mynhentai.ui.library.LibraryViewModel
import io.tl.mynhentai.ui.reader.ReaderViewModel
import io.tl.mynhentai.ui.search.SearchResultsViewModel
import io.tl.mynhentai.ui.search.SearchViewModel
import io.tl.mynhentai.ui.settings.SettingsViewModel
import io.tl.mynhentai.ui.statistics.StatisticsViewModel
import io.tl.mynhentai.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val networkModule = module {
    single {
        OkHttpClient.Builder()
            .dispatcher(Dispatcher().apply {
                maxRequestsPerHost = 20
                maxRequests = 100
            })
            .addInterceptor(AuthInterceptor(get()))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header(
                            "User-Agent",
                            "MyNHentai/${BuildConfig.VERSION_NAME} (+https://github.com/TanakaLun/MyNH)"
                        )
                        .build()
                )
            }
            .addInterceptor(RateLimitInterceptor())
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
                redactHeader("Authorization")
            })
            .build()
    }

    single {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
        retrofit2.Retrofit.Builder()
            .baseUrl("https://nhentai.net/")
            .client(get())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    single { get<retrofit2.Retrofit>().create(MangaService::class.java) }
    single { get<retrofit2.Retrofit>().create(AccountService::class.java) }
    single { CdnRepository(get(), get()) }
}

val imageModule = module {
    single<ImageLoader> {
        val ctx: Context = androidContext()
        // Image traffic gets its own dispatcher: the API client allows 20 parallel calls per
        // host, which is far too aggressive for CDN pages and thumbnails.
        val client: OkHttpClient = get<OkHttpClient>().newBuilder()
            .dispatcher(Dispatcher().apply {
                maxRequestsPerHost = 6
                maxRequests = 24
            })
            .build()
        val memCache = MemoryCache.Builder(ctx)
            .maxSizePercent(0.25)
            .build()
        val diskCache = DiskCache.Builder()
            .directory(ctx.cacheDir.resolve("coil_cache"))
            .maxSizeBytes(250L * 1024 * 1024)
            .build()
        ImageLoader.Builder(ctx)
            .okHttpClient(client)
            .memoryCache(memCache)
            .diskCache(diskCache)
            .build()
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `history` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `thumbnail` TEXT NOT NULL, `thumbnailWidth` INTEGER NOT NULL, `thumbnailHeight` INTEGER NOT NULL, `numPages` INTEGER NOT NULL, `viewedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `usage_event` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`startAt` INTEGER NOT NULL, " +
                "`durationMillis` INTEGER NOT NULL, " +
                "`galleryId` INTEGER, " +
                "`galleryTitle` TEXT, " +
                "`coverPath` TEXT, " +
                "`query` TEXT)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_event_startAt` ON `usage_event` (`startAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_event_kind` ON `usage_event` (`kind`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `reading_record` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`galleryId` INTEGER NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`coverPath` TEXT, " +
                "`startedAt` INTEGER NOT NULL, " +
                "`durationMillis` INTEGER NOT NULL, " +
                "`pageCount` INTEGER NOT NULL, " +
                "`lastPage` INTEGER NOT NULL, " +
                "`tagsJson` TEXT NOT NULL, " +
                "`language` TEXT)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_record_startedAt` ON `reading_record` (`startedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_record_galleryId` ON `reading_record` (`galleryId`)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pending_sync` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`targetId` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_pending_sync_kind_targetId` " +
                "ON `pending_sync` (`kind`, `targetId`)"
        )
    }
}

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            MangaDatabase::class.java,
            "mynhentai.db"
        ).addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build()
    }
    single { get<MangaDatabase>().mangaDao() }
    single { get<MangaDatabase>().usageDao() }
    single { get<MangaDatabase>().syncDao() }
}

val repositoryModule = module {
    single { OfflineStore(File(androidContext().filesDir, "offline")) }
    single { DownloadTaskStore(File(androidContext().filesDir, "download_tasks")) }
    single { MangaRepository(get(), get(), get(), get()) }
    single { SettingsHelper(androidContext(), get()) }
    single { DownloadStateHolder(get()) }
    single { PowerSaveModeTracker(androidContext()) }
    single { UsageRepository(get(), get()) }
    single { UsageTracker(get(), get()) }
    single { BackupHelper(androidContext(), get(), get(), get(), get()) }
    single { SecretStore(androidContext()) }
    single { AccountStore(get(), get()) }
    single { AccountRepository(get(), get(), get(), get(), get(), get()) }
}

val viewModelModule = module {
    viewModel { HomeViewModel(get(), get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { SearchResultsViewModel(get(), get(), get()) }
    viewModel { DetailViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { ReaderViewModel(get(), get(), get()) }
    viewModel { LibraryViewModel(get(), get(), get()) }
    viewModel { HistoryViewModel(get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
    viewModel { StatisticsViewModel(get(), get(), get()) }
    viewModel { AccountViewModel(get(), get(), get(), get(), get()) }
}
