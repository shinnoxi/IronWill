package com.example.ironwill.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WorkoutEntity::class, WorkoutExerciseEntity::class], version = 1, exportSchema = false)
abstract class IronWillDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: IronWillDatabase? = null

        fun getDatabase(context: Context): IronWillDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IronWillDatabase::class.java,
                    "ironwill_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
