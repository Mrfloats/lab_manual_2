package com.obey.lab_2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shapes")
data class ShapeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val type: String, // LINE, RECTANGLE, CIRCLE, POLYGON
    val x1: Float,
    val y1: Float,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val color: Int,
    val extraData: String = "" // For polygons or other details
)
