package com.pocketcashier.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephilch.arting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.pocketcashier.AccentOrange
import com.pocketcashier.AccentTeal
import com.pocketcashier.PrimaryBlue
import com.pocketcashier.data.ProductDao
import com.pocketcashier.data.SaleDao
import com.pocketcashier.utils.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(productDao: ProductDao, saleDao: SaleDao, onViewSalesClick: () -> Unit) {
    val context = LocalContext.current
    val products by productDao.getAllProducts().collectAsState(initial = emptyList())
    val totalSales by saleDao.getTotalSalesAmount().collectAsState(initial = 0.0)
    val lowStockCount = products.count { it.quantity < 5 }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    
    var chartEntries by remember { mutableStateOf<List<BarEntry>>(emptyList()) }
    var chartLabels by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (products.isNotEmpty()) NotificationHelper.checkAndNotifyLowStock(context, products)

        withContext(Dispatchers.IO) {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -6)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            val sales = saleDao.getSalesSince(calendar.timeInMillis)
            val dailySales = mutableMapOf<String, Double>()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            
            sales.forEach { sale ->
                val dateStr = dateFormat.format(Date(sale.timestamp))
                dailySales[dateStr] = (dailySales[dateStr] ?: 0.0) + sale.totalAmount
            }

            val entries = mutableListOf<BarEntry>()
            val labels = mutableListOf<String>()
            val displayFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
            calendar.timeInMillis = System.currentTimeMillis()
            calendar.add(Calendar.DAY_OF_YEAR, -6)

            for (i in 0..6) {
                val dateStr = dateFormat.format(calendar.time)
                entries.add(BarEntry(i.toFloat(), (dailySales[dateStr] ?: 0.0).toFloat()))
                labels.add(displayFormat.format(calendar.time))
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }
            chartEntries = entries
            chartLabels = labels
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الرئيسية", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onViewSalesClick) {
                        Icon(Icons.Default.Receipt, contentDescription = "سجل المبيعات")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            
            // شبكة الإحصائيات
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    title = "إجمالي المبيعات",
                    value = "${totalSales ?: 0.0} ريال",
                    icon = Icons.Default.TrendingUp,
                    color = AccentTeal,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "نواقص المخزون",
                    value = "$lowStockCount منتج",
                    icon = Icons.Default.Warning,
                    color = AccentOrange,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Text("اختصارات سريعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            // أزرار الاختصارات
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction(icon = Icons.Default.ShoppingCart, text = "البيع", modifier = Modifier.weight(1f))
                QuickAction(icon = Icons.Default.Inventory, text = "المنتجات", modifier = Modifier.weight(1f))
                QuickAction(icon = Icons.Default.ReceiptLong, text = "التقارير", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("مبيعات آخر 7 أيام", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().height(250.dp)
            ) {
                if (chartEntries.isNotEmpty()) {
                    AndroidView(
                        factory = { ctx ->
                            BarChart(ctx).apply {
                                description.isEnabled = false
                                setDrawGridBackground(false)
                                axisRight.isEnabled = false
                                xAxis.valueFormatter = IndexAxisValueFormatter(chartLabels)
                                xAxis.position = XAxis.XAxisPosition.BOTTOM
                                xAxis.setDrawGridLines(false)
                                xAxis.granularity = 1f
                                xAxis.textSize = 10f
                                val dataSet = BarDataSet(chartEntries, "")
                                dataSet.color = AccentTeal.hashCode()
                                dataSet.valueTextSize = 9f
                                data = BarData(dataSet)
                                data.barWidth = 0.5f
                                invalidate()
                            }
                        },
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun QuickAction(icon: ImageVector, text: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = text, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}
