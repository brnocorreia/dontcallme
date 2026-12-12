package io.github.brnocorreia.dontcallme.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AllowedEntry::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun allowedDao(): AllowedDao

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
