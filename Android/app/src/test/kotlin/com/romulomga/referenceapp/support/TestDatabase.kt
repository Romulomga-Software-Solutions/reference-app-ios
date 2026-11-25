package com.romulomga.referenceapp.support

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.romulomga.referenceapp.data.store.AppDatabase

/** O banco de verdade, em memória, para os testes do Room (com o Robolectric). */
fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
