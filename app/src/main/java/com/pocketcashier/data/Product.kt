package com.pocketcashier.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"]), Index(value = ["name"])]
)
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double,
    val cost: Double = 0.0,
    val wholesalePrice: Double? = null,
    val conversionFactor: Int = 1,
    val barcode: String? = null,
    val cartonBarcode: String? = null,
    val unit: String = "حبة",
    val expiryDate: String? = null,
    val quantity: Int
)
