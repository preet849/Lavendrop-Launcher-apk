package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeItemDao {

    @Query("SELECT * FROM home_items ORDER BY isDock DESC, pageIndex ASC, row ASC, col ASC, dockSlot ASC")
    fun observeAllItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getAllItemsOnce(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE isDock = 0 AND pageIndex = :page AND row = :row AND col = :col LIMIT 1")
    suspend fun getAtGridCell(page: Int, row: Int, col: Int): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE isDock = 1 AND dockSlot = :slot LIMIT 1")
    suspend fun getAtDockSlot(slot: Int): HomeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HomeItemEntity>)

    @Update
    suspend fun update(item: HomeItemEntity)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM home_items WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM home_items")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(items: List<HomeItemEntity>) {
        clearAll()
        insertAll(items)
    }

    @Transaction
    suspend fun moveOrSwap(
        itemId: Long,
        targetIsDock: Boolean,
        targetPage: Int,
        targetRow: Int,
        targetCol: Int,
        targetDockSlot: Int
    ) {
        val moving = getById(itemId) ?: return
        val occupant = if (targetIsDock) {
            getAtDockSlot(targetDockSlot)
        } else {
            getAtGridCell(targetPage, targetRow, targetCol)
        }

        if (occupant != null && occupant.id == moving.id) return

        val updatedMoving = moving.copy(
            isDock = targetIsDock,
            pageIndex = if (targetIsDock) -1 else targetPage,
            row = if (targetIsDock) -1 else targetRow,
            col = if (targetIsDock) -1 else targetCol,
            dockSlot = if (targetIsDock) targetDockSlot else -1
        )
        update(updatedMoving)

        if (occupant != null) {
            val swappedOccupant = occupant.copy(
                isDock = moving.isDock,
                pageIndex = moving.pageIndex,
                row = moving.row,
                col = moving.col,
                dockSlot = moving.dockSlot
            )
            update(swappedOccupant)
        }
    }
}
