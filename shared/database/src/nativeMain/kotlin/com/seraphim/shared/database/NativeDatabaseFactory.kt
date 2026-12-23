package com.seraphim.shared.database

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlin.reflect.KClass
import platform.Foundation.NSHomeDirectory

/** 在调用处绑定 Room 所需的具体类型，例如 NativeDatabaseFactory.forDatabase<AppDatabase>()。 */
class NativeDatabaseFactory @PublishedApi internal constructor(
    private val databaseClass: KClass<out RoomDatabase>,
    private val newBuilder: (String) -> RoomDatabase.Builder<out RoomDatabase>,
) : DatabaseFactory {
    companion object {
        inline fun <reified T : RoomDatabase> forDatabase(): NativeDatabaseFactory =
            NativeDatabaseFactory(T::class) { path -> Room.databaseBuilder<T>(name = path) }
    }

    override fun <T : RoomDatabase> create(
        klass: KClass<T>,
        name: String,
    ): RoomDatabase.Builder<T> {
        require(klass == databaseClass) {
            "Expected a factory for $klass, but this factory builds $databaseClass"
        }
        // forDatabase binds the same T to both databaseClass and newBuilder.
        @Suppress("UNCHECKED_CAST")
        return newBuilder("${NSHomeDirectory()}/Documents/$name") as RoomDatabase.Builder<T>
    }
}
