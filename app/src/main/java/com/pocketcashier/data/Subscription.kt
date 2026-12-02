package com.pocketcashier.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscription_plans")
data class SubscriptionPlan(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val durationDays: Int,
    val maxProducts: Int = 1000,
    val maxUsers: Int = 1
)

@Entity(tableName = "store_subscription")
data class StoreSubscription(
    @PrimaryKey val id: Int = 1, // جدول يحتوي على صف واحد فقط
    val storeId: String = "default_store",
    val planId: String = "free",
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000), // 30 يوم افتراضي
    val isActive: Boolean = true,
    val paymentStatus: String = "paid" // paid, pending, failed
)
