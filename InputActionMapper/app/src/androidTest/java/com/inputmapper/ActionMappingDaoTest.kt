package com.inputmapper

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inputmapper.data.ActionMapping
import com.inputmapper.data.ActionMappingDao
import com.inputmapper.data.AppDatabase
import com.inputmapper.data.TriggerType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActionMappingDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ActionMappingDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.actionMappingDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndObserve() = runBlocking {
        val id = dao.insert(
            ActionMapping(
                triggerType = TriggerType.LEFT_CLICK.storageValue,
                coordinateX = 100,
                coordinateY = 200,
            )
        )
        val stored = dao.getById(id)
        assertNotNull(stored)
        assertEquals(100, stored!!.coordinateX)
        assertEquals(1, dao.observeAll().first().size)
    }

    @Test
    fun getEnabledByTrigger_filtersDisabled() = runBlocking {
        dao.insert(
            ActionMapping(
                triggerType = TriggerType.RIGHT_CLICK.storageValue,
                coordinateX = 10, coordinateY = 20, isEnabled = false,
            )
        )
        assertNull(dao.getEnabledByTrigger(TriggerType.RIGHT_CLICK.storageValue))

        dao.insert(
            ActionMapping(
                triggerType = TriggerType.RIGHT_CLICK.storageValue,
                coordinateX = 30, coordinateY = 40, isEnabled = true,
            )
        )
        val enabled = dao.getEnabledByTrigger(TriggerType.RIGHT_CLICK.storageValue)
        assertNotNull(enabled)
        assertEquals(30, enabled!!.coordinateX)
    }

    @Test
    fun deleteRemovesRow() = runBlocking {
        val id = dao.insert(
            ActionMapping(
                triggerType = TriggerType.MIDDLE_CLICK.storageValue,
                coordinateX = 1, coordinateY = 2,
            )
        )
        dao.deleteById(id)
        assertNull(dao.getById(id))
    }
}
