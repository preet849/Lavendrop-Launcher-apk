package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val pageIndex: Int,
    val row: Int,
    val col: Int,
    val isDock: Boolean,
    val dockSlot: Int,
    val packageName: String,
    val className: String
)
