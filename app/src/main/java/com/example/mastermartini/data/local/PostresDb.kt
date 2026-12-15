package com.example.mastermartini.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.mastermartini.data.model.Postre
import kotlinx.coroutines.flow.Flow

/** Fila de la tabla postre_favorito: un postre guardado en el teléfono. Los ingredientes van uno por línea. */
@Entity(tableName = "postre_favorito")
data class PostreEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val imagenUrl: String?,
    val categoria: String?,
    val area: String?,
    val instrucciones: String?,
    val ingredientes: String,
    val guardadoEn: Long
)

/** DAO: las únicas consultas que se hacen a la tabla. Room genera el código de cada una al compilar. */
@Dao
interface PostreDao {
    /** Se vuelve a emitir sola cada vez que la tabla cambia, por eso la pantalla se actualiza sin recargar. */
    @Query("SELECT * FROM postre_favorito ORDER BY guardadoEn DESC")
    fun observarTodos(): Flow<List<PostreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(postre: PostreEntity)

    @Query("DELETE FROM postre_favorito WHERE id = :id")
    suspend fun borrar(id: String)
}

@Database(entities = [PostreEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun postreDao(): PostreDao

    companion object {
        @Volatile private var instancia: AppDatabase? = null

        /** Una sola base de datos por proceso. */
        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "mastermartini.db")
                .build()
                .also { instancia = it }
        }
    }
}

fun PostreEntity.aModelo() = Postre(
    id = id, nombre = nombre, imagenUrl = imagenUrl, categoria = categoria, area = area, instrucciones = instrucciones,
    ingredientes = ingredientes.lines().filter { it.isNotBlank() }
)

fun Postre.aEntidad(guardadoEn: Long) = PostreEntity(
    id = id, nombre = nombre, imagenUrl = imagenUrl, categoria = categoria, area = area, instrucciones = instrucciones,
    ingredientes = ingredientes.joinToString("\n"), guardadoEn = guardadoEn
)
