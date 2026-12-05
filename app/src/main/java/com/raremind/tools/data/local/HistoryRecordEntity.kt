package com.raremind.tools.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_records")
data class HistoryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val toolType: String,
    val title: String,
    val summary: String,
    val filePath: String,
    val originalSizeBytes: Long,
    val outputSizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val mimeType: String,
    val extraPayload: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val parsedToolType: ToolType
        get() = runCatching { ToolType.valueOf(toolType) }.getOrDefault(ToolType.IMAGE_COMPRESSOR)
}
