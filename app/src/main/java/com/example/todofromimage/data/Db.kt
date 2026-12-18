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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.todofromimage.ai.TaskDraft
import com.example.todofromimage.reminders.Reminders
import com.example.todofromimage.util.cleanDate
import com.example.todofromimage.util.cleanTime
import com.example.todofromimage.widget.renderAllWidgets
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val time: String? = null,
    val emoji: String = "✅",
    val date: String? = null,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface TodoDao {
    @Query(
        "SELECT * FROM todos ORDER BY done ASC, " +
            "CASE WHEN date IS NULL OR date = '' THEN 1 ELSE 0 END, date ASC, " +
            "CASE WHEN time IS NULL OR time = '' THEN 1 ELSE 0 END, time ASC, createdAt DESC"
    )
    fun observeAll(): Flow<List<TodoEntity>>

    @Query(
        "SELECT * FROM todos WHERE done = 0 ORDER BY " +
            "CASE WHEN date IS NULL OR date = '' THEN 1 ELSE 0 END, date ASC, " +
            "CASE WHEN time IS NULL OR time = '' THEN 1 ELSE 0 END, time ASC, createdAt DESC"
    )
    suspend fun pending(): List<TodoEntity>

    @Insert
    suspend fun insertAll(items: List<TodoEntity>): List<Long>

    @Update
    suspend fun update(item: TodoEntity)

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun byId(id: Long): TodoEntity?

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/** v1 -> v2: drops `priority`, adds nullable `date`. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `todos_new` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                "`time` TEXT, `emoji` TEXT NOT NULL, `date` TEXT, " +
                "`done` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "INSERT INTO `todos_new` (`id`, `title`, `time`, `emoji`, `done`, `createdAt`) " +
                "SELECT `id`, `title`, `time`, `emoji`, `done`, `createdAt` FROM `todos`"
        )
        db.execSQL("DROP TABLE `todos`")
        db.execSQL("ALTER TABLE `todos_new` RENAME TO `todos`")
    }
}

@Database(entities = [TodoEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}

class TodoRepository(private val context: Context, private val dao: TodoDao) {
    fun observeAll(): Flow<List<TodoEntity>> = dao.observeAll()

    suspend fun pending(limit: Int = 6): List<TodoEntity> = dao.pending().take(limit)

    suspend fun pendingAll(): List<TodoEntity> = dao.pending()

    suspend fun byId(id: Long): TodoEntity? = dao.byId(id)

    suspend fun insert(drafts: List<TaskDraft>) {
        val entities = drafts.map {
            TodoEntity(
                title = it.title.trim(),
                date = cleanDate(it.date),
                time = cleanTime(it.time),
                emoji = it.emoji.ifBlank { "✅" }
            )
        }
        val ids = dao.insertAll(entities)
        entities.forEachIndexed { index, entity ->
            val saved = if (index < ids.size) entity.copy(id = ids[index]) else entity
            Reminders.schedule(context, saved)
        }
        refreshWidgets()
    }

    suspend fun toggle(item: TodoEntity) {
        val updated = item.copy(done = !item.done)
        dao.update(updated)
        Reminders.schedule(context, updated)
        refreshWidgets()
    }

    suspend fun toggleById(id: Long) {
        val current = dao.byId(id) ?: return
        toggle(current)
    }

    suspend fun delete(item: TodoEntity) {
        dao.deleteById(item.id)
        Reminders.cancel(context, item.id)
        refreshWidgets()
    }

    suspend fun rescheduleAll() {
        dao.pending().forEach { Reminders.schedule(context, it) }
    }

    suspend fun refreshWidgets() {
        renderAllWidgets(context)
    }
}