package com.example.todofromimage.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.glance.appwidget.updateAll
import com.example.todofromimage.ai.TaskDraft
import com.example.todofromimage.widget.TodoLockScreenWidget
import com.example.todofromimage.widget.TodoWidget
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val time: String? = null,
    val emoji: String = "✅",
    val priority: Int = 1,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface TodoDao {
    @Query(
        "SELECT * FROM todos ORDER BY done ASC, " +
            "CASE WHEN time IS NULL OR time = '' THEN 1 ELSE 0 END, time ASC, createdAt DESC"
    )
    fun observeAll(): Flow<List<TodoEntity>>

    @Query(
        "SELECT * FROM todos WHERE done = 0 ORDER BY " +
            "CASE WHEN time IS NULL OR time = '' THEN 1 ELSE 0 END, time ASC, createdAt DESC"
    )
    suspend fun pending(): List<TodoEntity>

    @Insert
    suspend fun insertAll(items: List<TodoEntity>)

    @Update
    suspend fun update(item: TodoEntity)

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun byId(id: Long): TodoEntity?

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [TodoEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}

class TodoRepository(private val context: Context, private val dao: TodoDao) {
    fun observeAll(): Flow<List<TodoEntity>> = dao.observeAll()

    suspend fun pending(limit: Int = 6): List<TodoEntity> = dao.pending().take(limit)

    suspend fun insert(drafts: List<TaskDraft>) {
        dao.insertAll(
            drafts.map {
                TodoEntity(
                    title = it.title.trim(),
                    time = it.time?.takeIf { t -> t.isNotBlank() },
                    emoji = it.emoji.ifBlank { "✅" },
                    priority = it.priority.coerceIn(1, 3)
                )
            }
        )
        refreshWidgets()
    }

    suspend fun toggle(item: TodoEntity) {
        dao.update(item.copy(done = !item.done))
        refreshWidgets()
    }

    suspend fun toggleById(id: Long) {
        dao.byId(id)?.let { dao.update(it.copy(done = !it.done)) }
        refreshWidgets()
    }

    suspend fun delete(item: TodoEntity) {
        dao.deleteById(item.id)
        refreshWidgets()
    }

    suspend fun refreshWidgets() {
        TodoWidget().updateAll(context)
        TodoLockScreenWidget().updateAll(context)
    }
}