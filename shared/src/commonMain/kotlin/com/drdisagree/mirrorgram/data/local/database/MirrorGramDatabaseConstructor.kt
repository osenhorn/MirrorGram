package com.drdisagree.MirrorGram.data.local.database

import androidx.room.RoomDatabaseConstructor

@Suppress("KotlinNoActualForExpect")
expect object MirrorGramDatabaseConstructor : RoomDatabaseConstructor<MirrorGramDatabase> {
    override fun initialize(): MirrorGramDatabase
}

