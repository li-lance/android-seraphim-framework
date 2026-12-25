package com.seraphim.android.pokemon

import android.app.Application
import com.seraphim.android.core.logging.initializeLogging
import com.seraphim.pokemon.bootstrap.pokemonNetworkModule
import com.seraphim.shared.logging.SeraphimLog
import com.seraphim.shared.storage.KvStore
import com.seraphim.shared.storage.defaultKvStore
import com.seraphim.shared.storage.initMMKV
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private val storageModule = module {
    single<KvStore> { defaultKvStore }
}

private val homeModule = module {
    single { HomeCatalog(androidApplication().resources, get()) }
    single { DailyPokemon(androidApplication(), get(), get()) }
    viewModel { HomeViewModel(get(), get()) }
    viewModel { (id: Int) -> DetailViewModel(id, get(), get()) }
}

class PokemonApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeLogging()
        SeraphimLog.withTag("App").i { "Application started" }
        initMMKV(this)
        startKoin {
            androidContext(this@PokemonApplication)
            modules(storageModule, homeModule, pokemonNetworkModule(this@PokemonApplication))
        }
    }
}
