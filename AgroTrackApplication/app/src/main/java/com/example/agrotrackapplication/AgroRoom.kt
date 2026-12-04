package com.example.agrotrackapplication

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "lotes_sync")
data class LoteSyncEntity(
    @PrimaryKey val localKey: String,
    val remoteId: Long? = null,
    val usuarioId: Long,
    val especieId: Long,
    val nombreLote: String,
    val cantidad: Double,
    val ubicacion: String? = null,
    val estado: String = "ACTIVO",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING" // "PENDING" | "SYNCED"
)

@Entity(tableName = "tareas_sync")
data class TareaSyncEntity(
    @PrimaryKey val localKey: String,
    val remoteId: Long? = null,
    val usuarioId: Long,
    val loteId: Long? = null,
    val titulo: String,
    val fecha: String,
    val estado: String = "PENDIENTE",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING" // "PENDING" | "SYNCED"
)

@Entity(tableName = "produccion_sync")
data class ProduccionSyncEntity(
    @PrimaryKey val localKey: String,
    val remoteId: Long? = null,
    val usuarioId: Long,
    val loteId: Long,
    val tipoProducto: String,
    val cantidad: Double,
    val unidad: String,
    val fechaRegistro: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING" // "PENDING" | "SYNCED"
)

@Entity(tableName = "inventario_sync")
data class InventarioSyncEntity(
    @PrimaryKey val localKey: String,
    val remoteId: Long? = null,
    val usuarioId: Long,
    val nombreProducto: String,
    val categoria: String,
    val cantidad: Double,
    val unidad: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING" // "PENDING" | "SYNCED"
)

@Dao
interface LoteSyncDao {
    @Query("SELECT * FROM lotes_sync WHERE usuarioId = :usuarioId AND estado = 'ACTIVO'")
    suspend fun getActivos(usuarioId: Long): List<LoteSyncEntity>

    @Query("SELECT * FROM lotes_sync WHERE localKey = :localKey LIMIT 1")
    suspend fun getByKey(localKey: String): LoteSyncEntity?

    @Query("SELECT * FROM lotes_sync WHERE usuarioId = :usuarioId AND syncStatus = 'PENDING'")
    suspend fun getPendientes(usuarioId: Long): List<LoteSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lote: LoteSyncEntity)
}

@Dao
interface TareaSyncDao {
    @Query("SELECT * FROM tareas_sync WHERE usuarioId = :usuarioId")
    suspend fun getByUsuario(usuarioId: Long): List<TareaSyncEntity>

    @Query("SELECT * FROM tareas_sync WHERE localKey = :localKey LIMIT 1")
    suspend fun getByKey(localKey: String): TareaSyncEntity?

    @Query("SELECT * FROM tareas_sync WHERE usuarioId = :usuarioId AND syncStatus = 'PENDING'")
    suspend fun getPendientes(usuarioId: Long): List<TareaSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tarea: TareaSyncEntity)
}

@Dao
interface ProduccionSyncDao {
    @Query("SELECT * FROM produccion_sync WHERE usuarioId = :usuarioId")
    suspend fun getByUsuario(usuarioId: Long): List<ProduccionSyncEntity>

    @Query("SELECT * FROM produccion_sync WHERE localKey = :localKey LIMIT 1")
    suspend fun getByKey(localKey: String): ProduccionSyncEntity?

    @Query("SELECT * FROM produccion_sync WHERE usuarioId = :usuarioId AND syncStatus = 'PENDING'")
    suspend fun getPendientes(usuarioId: Long): List<ProduccionSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(produccion: ProduccionSyncEntity)
}

@Dao
interface InventarioSyncDao {
    @Query("SELECT * FROM inventario_sync WHERE usuarioId = :usuarioId")
    suspend fun getByUsuario(usuarioId: Long): List<InventarioSyncEntity>

    @Query("SELECT * FROM inventario_sync WHERE localKey = :localKey LIMIT 1")
    suspend fun getByKey(localKey: String): InventarioSyncEntity?

    @Query("SELECT * FROM inventario_sync WHERE usuarioId = :usuarioId AND syncStatus = 'PENDING'")
    suspend fun getPendientes(usuarioId: Long): List<InventarioSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventarioSyncEntity)
}

@Database(
    entities = [
        LoteSyncEntity::class,
        TareaSyncEntity::class,
        ProduccionSyncEntity::class,
        InventarioSyncEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AgroDatabase : RoomDatabase() {
    abstract fun loteSyncDao(): LoteSyncDao
    abstract fun tareaSyncDao(): TareaSyncDao
    abstract fun produccionSyncDao(): ProduccionSyncDao
    abstract fun inventarioSyncDao(): InventarioSyncDao

    companion object {
        @Volatile
        private var INSTANCE: AgroDatabase? = null

        fun getInstance(context: Context): AgroDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgroDatabase::class.java,
                    "agrotrack_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lotes_sync ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE lotes_sync ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tareas_sync ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE tareas_sync ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE produccion_sync ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE produccion_sync ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE inventario_sync ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE inventario_sync ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}