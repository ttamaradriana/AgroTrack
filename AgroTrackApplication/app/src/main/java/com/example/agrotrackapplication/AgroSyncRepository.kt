package com.example.agrotrackapplication

class AgroSyncRepository(
    private val loteDao: LoteSyncDao,
    private val api: AgroApiService,
    private val tareaDao: TareaSyncDao? = null,
    private val produccionDao: ProduccionSyncDao? = null,
    private val inventarioDao: InventarioSyncDao? = null
) {
    suspend fun guardarCambioLocal(
        localKey: String,
        usuarioId: Long,
        especieId: Long,
        nombreLote: String,
        cantidad: Double,
        ubicacion: String? = null,
        estado: String = "ACTIVO",
        remoteId: Long? = null
    ) {
        val entity = LoteSyncEntity(
            localKey = localKey,
            remoteId = remoteId,
            usuarioId = usuarioId,
            especieId = especieId,
            nombreLote = nombreLote,
            cantidad = cantidad,
            ubicacion = ubicacion,
            estado = estado,
            updatedAt = System.currentTimeMillis(),
            syncStatus = "PENDING"
        )
        loteDao.upsert(entity)
    }

    suspend fun guardarTareaLocal(tarea: TareaSyncEntity) {
        tareaDao?.upsert(
            tarea.copy(
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING"
            )
        )
    }

    suspend fun guardarProduccionLocal(produccion: ProduccionSyncEntity) {
        produccionDao?.upsert(
            produccion.copy(
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING"
            )
        )
    }

    suspend fun guardarInventarioLocal(item: InventarioSyncEntity) {
        inventarioDao?.upsert(
            item.copy(
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING"
            )
        )
    }

    suspend fun sincronizar(usuarioId: Long): Result<Unit> {
        return try {
            sincronizarLotes(usuarioId)
            sincronizarTareasPendientes(usuarioId)
            sincronizarProduccionPendiente(usuarioId)
            sincronizarInventarioPendiente(usuarioId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun sincronizarLotes(usuarioId: Long) {
        val ahora = System.currentTimeMillis()
        val pendientes = loteDao.getPendientes(usuarioId)
        for (pendiente in pendientes) {
            val response = api.crearLote(pendiente.toDto())
            if (response.isSuccessful) {
                val creado = response.body()
                android.util.Log.d("AGRO_SYNC", "POST OK ${pendiente.localKey} -> remoteId=${creado?.id}")
                val clave = resolverLocalKey(
                    remoto = creado,
                    fallbackKey = pendiente.localKey,
                    fallbackUsuarioId = pendiente.usuarioId,
                    fallbackEspecieId = pendiente.especieId,
                    fallbackNombre = pendiente.nombreLote
                )
                val localActual = loteDao.getByKey(clave) ?: pendiente
                val remotoTimestamp = creado?.let { ahora } ?: pendiente.updatedAt
                val ganador = resolverLastWriteWins(
                    local = localActual,
                    remotoDto = creado,
                    remotoTimestamp = remotoTimestamp,
                    fallbackEntity = pendiente.copy(
                        localKey = clave,
                        remoteId = creado?.id ?: localActual.remoteId,
                        syncStatus = "SYNCED"
                    )
                )
                loteDao.upsert(ganador)
            } else {
                android.util.Log.e(
                    "AGRO_SYNC",
                    "POST FALLO ${pendiente.localKey}: code=${response.code()} body=${response.errorBody()?.string()}"
                )
            }
        }

        val remotos = api.obtenerLotes(usuarioId)
            .filter { it.usuario?.id == null || it.usuario.id == usuarioId }

        for (remoto in remotos) {
            val clave = resolverLocalKey(
                remoto = remoto,
                fallbackKey = null,
                fallbackUsuarioId = remoto.usuario?.id ?: usuarioId,
                fallbackEspecieId = remoto.especie?.id ?: 0L,
                fallbackNombre = remoto.nombreLote
            )
            val local = loteDao.getByKey(clave)
            val ganador = if (local == null) {
                remoto.toEntity(
                    localKey = clave,
                    usuarioId = remoto.usuario?.id ?: usuarioId,
                    especieId = remoto.especie?.id ?: 0L,
                    updatedAt = ahora,
                    syncStatus = "SYNCED"
                )
            } else if (local.syncStatus == "PENDING" && local.updatedAt > ahora) {
                local.copy(remoteId = remoto.id ?: local.remoteId, syncStatus = "PENDING")
            } else {
                remoto.toEntity(
                    localKey = clave,
                    usuarioId = remoto.usuario?.id ?: local.usuarioId,
                    especieId = remoto.especie?.id ?: local.especieId,
                    updatedAt = ahora,
                    syncStatus = "SYNCED"
                )
            }
            loteDao.upsert(ganador)
        }
    }

    private suspend fun sincronizarTareasPendientes(usuarioId: Long) {
        val dao = tareaDao ?: return
        for (pendiente in dao.getPendientes(usuarioId)) {
        }
    }

    private suspend fun sincronizarProduccionPendiente(usuarioId: Long) {
        val dao = produccionDao ?: return
        for (pendiente in dao.getPendientes(usuarioId)) {
        }
    }

    private suspend fun sincronizarInventarioPendiente(usuarioId: Long) {
        val dao = inventarioDao ?: return
        for (pendiente in dao.getPendientes(usuarioId)) {
        }
    }

    private fun resolverLocalKey(
        remoto: LoteDto?,
        fallbackKey: String?,
        fallbackUsuarioId: Long,
        fallbackEspecieId: Long,
        fallbackNombre: String
    ): String {
        if (!fallbackKey.isNullOrBlank()) return fallbackKey
        val nombreLower = fallbackNombre.lowercase()
        val prefijo = when {
            nombreLower.contains("tomate") || nombreLower.contains("trigo") ||
                    nombreLower.contains("maíz") || nombreLower.contains("maiz") ||
                    nombreLower.contains("patata") || nombreLower.contains("olivo") ||
                    nombreLower.contains("vid") || nombreLower.contains("lechuga") ||
                    nombreLower.contains("cebolla") || nombreLower.contains("manzano") ||
                    nombreLower.contains("girasol") -> "cultivo"
            else -> "animal"
        }
        return remoto?.id?.let { "${prefijo}_${fallbackEspecieId}_${it}" }
            ?: "${prefijo}_${fallbackUsuarioId}_${fallbackEspecieId}_${fallbackNombre}"
    }

    private fun resolverLastWriteWins(
        local: LoteSyncEntity,
        remotoDto: LoteDto?,
        remotoTimestamp: Long,
        fallbackEntity: LoteSyncEntity
    ): LoteSyncEntity {
        if (remotoDto == null) return fallbackEntity
        return if (remotoTimestamp >= local.updatedAt) {
            remotoDto.toEntity(
                localKey = local.localKey,
                usuarioId = remotoDto.usuario?.id ?: local.usuarioId,
                especieId = remotoDto.especie?.id ?: local.especieId,
                updatedAt = remotoTimestamp,
                syncStatus = "SYNCED"
            )
        } else {
            local.copy(
                remoteId = remotoDto.id ?: local.remoteId,
                syncStatus = "PENDING"
            )
        }
    }

    private fun LoteSyncEntity.toDto() = LoteDto(
        id = remoteId,
        usuario = IdRefDto(usuarioId),
        especie = IdRefDto(especieId),
        nombreLote = nombreLote,
        cantidadAnimales = cantidad.toInt().coerceAtLeast(0),
        ubicacion = ubicacion,
        estado = estado
    )

    private fun LoteDto.toEntity(
        localKey: String,
        usuarioId: Long,
        especieId: Long,
        updatedAt: Long,
        syncStatus: String
    ) = LoteSyncEntity(
        localKey = localKey,
        remoteId = id,
        usuarioId = usuarioId,
        especieId = especieId,
        nombreLote = nombreLote,
        cantidad = cantidadAnimales.toDouble(),
        ubicacion = ubicacion,
        estado = estado,
        updatedAt = updatedAt,
        syncStatus = syncStatus
    )
}