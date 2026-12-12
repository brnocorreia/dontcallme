package io.github.brnocorreia.dontcallme.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AllowedEntry::class, OutgoingCall::class, BlockedCall::class, Routine::class],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
)
@TypeConverters(RoutineConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun allowedDao(): AllowedDao

    abstract fun outgoingCallDao(): OutgoingCallDao

    abstract fun blockedCallDao(): BlockedCallDao

    abstract fun routineDao(): RoutineDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** Uma só instância, para a tela e o filtro de chamadas verem os mesmos dados. */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dontcallme.db",
                ).build().also { instance = it }
            }
    }
}
