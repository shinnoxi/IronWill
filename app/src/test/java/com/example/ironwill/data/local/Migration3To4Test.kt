package com.example.ironwill.data.local

import org.junit.Assert.assertNotNull
import org.junit.Test

class Migration3To4Test {

    @Test
    fun `verify migration 3 to 4 migration object defined`() {
        val migration = AppDatabase.MIGRATION_3_4
        assertNotNull(migration)
        org.junit.Assert.assertEquals(3, migration.startVersion)
        org.junit.Assert.assertEquals(4, migration.endVersion)
    }
}
