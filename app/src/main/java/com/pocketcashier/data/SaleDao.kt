package com.pocketcashier.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {
    @Insert
    suspend fun insertSale(sale: Sale): Long

    @Insert
    suspend fun insertSaleItems(items: List<SaleItem>)

    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun getAllSales(): Flow<List<Sale>>

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItems(saleId: Int): List<SaleItem>

    @Query("SELECT SUM(totalAmount) FROM sales")
    fun getTotalSalesAmount(): Flow<Double?>

    @Query("SELECT SUM(totalAmount) FROM sales WHERE timestamp >= :startOfDay")
    fun getTodaySalesAmount(startOfDay: Long): Flow<Double?>

    @Query("SELECT * FROM sales WHERE timestamp >= :startDate")
    suspend fun getSalesSince(startDate: Long): List<Sale>

    @Query("SELECT COUNT(*) FROM sales")
    fun getTotalInvoicesCount(): Flow<Int>

    // استعلام للمنتجات الأكثر مبيعاً
    @Query("SELECT productName, SUM(quantity) as totalSold FROM sale_items GROUP BY productName ORDER BY totalSold DESC LIMIT 5")
    fun getTopSellingProducts(): Flow<List<TopProduct>>
}

data class TopProduct(
    val productName: String,
    val totalSold: Int
)
