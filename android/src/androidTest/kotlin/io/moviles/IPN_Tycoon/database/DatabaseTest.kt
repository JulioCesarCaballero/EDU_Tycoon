package io.moviles.IPN_Tycoon.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.moviles.IPN_Tycoon.android.database.AppDatabase
import io.moviles.IPN_Tycoon.data.local.entities.EscuelaEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase

    @Before
    fun createDb() {
        // Usamos una base de datos en memoria para que se borre al terminar la prueba
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun guardaReputacionYProduccion() = runBlocking {
        db.escuelaDao().guardar(
            EscuelaEntity(slot = 1, reputacionBonus = 12, produccionJson = "cafeteria:20.0:0", logrosJson = "3|cobrador|")
        )

        val recuperada = db.escuelaDao().getBySlot(1)!!
        assertEquals(12, recuperada.reputacionBonus)
        assertEquals("cafeteria:20.0:0", recuperada.produccionJson)
        assertEquals("3|cobrador|", recuperada.logrosJson)
    }
}
