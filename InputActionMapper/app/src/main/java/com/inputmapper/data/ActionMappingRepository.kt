package com.inputmapper.data

import kotlinx.coroutines.flow.Flow

/**
 * Thin repository over [ActionMappingDao] so the ViewModel and the accessibility service share a
 * single data access surface.
 */
class ActionMappingRepository(private val dao: ActionMappingDao) {

    val mappings: Flow<List<ActionMapping>> = dao.observeAll()

    suspend fun getEnabled(): List<ActionMapping> = dao.getEnabled()

    suspend fun getEnabledByTrigger(triggerType: TriggerType): ActionMapping? =
        dao.getEnabledByTrigger(triggerType.storageValue)

    suspend fun save(mapping: ActionMapping): Long =
        if (mapping.id == 0L) dao.insert(mapping) else {
            dao.update(mapping)
            mapping.id
        }

    suspend fun delete(mapping: ActionMapping) = dao.delete(mapping)
}
