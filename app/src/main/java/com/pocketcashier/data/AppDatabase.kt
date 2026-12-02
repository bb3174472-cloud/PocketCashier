package com.pocketcashier.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Product::class, Customer::class, Supplier::class, Sale::class, SaleItem::class, 
        Purchase::class, Expense::class, ReturnDamage::class, SuspendedSale::class, 
        CashSession::class, Stocktake::class, SubscriptionPlan::class, StoreSubscription::class
    ], 
    version = 16, 
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun saleDao(): SaleDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun returnDao(): ReturnDao
    abstract fun suspendedSaleDao(): SuspendedSaleDao
    abstract fun cashSessionDao(): CashSessionDao
    abstract fun stocktakeDao(): StocktakeDao
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // ✅ ترحيل آمن (Safe Migration) من النسخة 15 إلى 16 بدون مسح البيانات
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // إضافة الجداول الجديدة فقط دون المساس بالبيانات القديمة
                database.execSQL("CREATE TABLE IF NOT EXISTS `subscription_plans` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `price` REAL NOT NULL, `durationDays` INTEGER NOT NULL, `maxProducts` INTEGER NOT NULL, `maxUsers` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                database.execSQL("CREATE TABLE IF NOT EXISTS `store_subscription` (`id` INTEGER NOT NULL, `storeId` TEXT NOT NULL, `planId` TEXT NOT NULL, `startDate` INTEGER NOT NULL, `endDate` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, `paymentStatus` TEXT NOT NULL, PRIMARY KEY(`id`))")
                
                // إضافة فهارس للمنتجات إذا لم تكن موجودة
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_products_barcode` ON `products` (`barcode`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_products_name` ON `products` (`name`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pocket_cashier_db"
                )
                // ✅ استبدال fallbackToDestructiveMigration بالترحيل الآمن
                .addMigrations(MIGRATION_15_16)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
