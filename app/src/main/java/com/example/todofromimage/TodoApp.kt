package com.example.todofromimage

import android.app.Application
import androidx.room.Room
import com.example.todofromimage.data.AppDatabase
import com.example.todofromimage.data.MIGRATION_1_2
import com.example.todofromimage.data.SettingsRepository
import com.example.todofromimage.data.TodoRepository
import com.example.todofromimage.reminders.Reminders

class TodoApp : Application() {
    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "snap-todo.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    val repo by lazy { TodoRepository(this, database.todoDao()) }
    val settings by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        Reminders.ensureChannel(this)
    }
}