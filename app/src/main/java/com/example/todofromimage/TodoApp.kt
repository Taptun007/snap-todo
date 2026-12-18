package com.example.todofromimage

import android.app.Application
import androidx.room.Room
import com.example.todofromimage.data.AppDatabase
import com.example.todofromimage.data.SettingsRepository
import com.example.todofromimage.data.TodoRepository

class TodoApp : Application() {
    val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "snap-todo.db").build() }
    val repo by lazy { TodoRepository(this, database.todoDao()) }
    val settings by lazy { SettingsRepository(this) }
}