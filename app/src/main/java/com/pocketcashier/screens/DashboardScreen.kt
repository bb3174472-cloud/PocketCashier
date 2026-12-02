package com.pocketcashier.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.pocketcashier.AccentOrange
import com.pocketcashier.AccentRed
import com.pocketcashier.AccentTeal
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
    
    // إحصائيات
    val totalSales by saleDao.getTotalSalesAmount().collectAsState(initial = 0.0)
    val totalInvoices by saleDao.getTotalInvoicesCount().collectAsState(initial = 0)
    val topProducts by saleDao.getTopSellingProducts().collectAsState(initial = emptyList())
    
    val avgInvoice = if (totalInvoices > 0) (totalSales ?: 0.0) / totalInvoices else 0.0
    val lowStockCount = products.count { it.quantity < 5 }
    
    // تنبيهات الصلاحية (المنتجات التي ستنتهي قريباً - هنا نفترض أنها تحتوي على تاريخ)
    val expiringSoon = products.filter { !it.expiryDate.isNullOrBlank() }.take(3)

    // جلب مبيعات اليوم
    val startOfDay = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todaySales by saleDao.getTodaySalesAmount(startOfDay).collectAsState(initial = 0.0)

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
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("مبيعات اليوم", "${todaySales ?: 0.0}", Icons.Default.Today, AccentTeal, Modifier.weight(1f))
                    StatCard("إجمالي المبيعات", "${totalSales ?: 0.0}", Icons.Default.MonetizationOn, AccentTeal, Modifier.weight(1f))
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("عدد الفواتير", "$totalInvoices", Icons.Default.ReceiptLong, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatCard("متوسط الفاتورة", "${String.format("%.1f", avgInvoice)}", Icons.Default.BarChart, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text("اختصارات سريعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAction(Icons.Default.ShoppingCart, "البيع", Modifier.weight(1f))
                    QuickAction(Icons.Default.Inventory, "المنتجات", Modifier.weight(1f))
                    QuickAction(Icons.Default.ReceiptLong, "التقارير", Modifier.weight(1f))
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text("تنبيهات المخزون", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = AccentRed.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AccentRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("يوجد $lowStockCount منتجات قاربت على النفاد", color = AccentRed, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text("المنتجات الأكثر مبيعاً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                topProducts.forEach { top ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(top.productName, fontWeight = FontWeight.SemiBold)
                        Text("${top.totalSold} قطعة", color = AccentTeal, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text("مبيعات آخر 7 أيام", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().height(250.dp)) {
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
                                    val dataSet = BarDataSet(chartEntries, "")
                                    dataSet.color = AccentTeal.hashCode()
                                    data = BarData(dataSet)
                                    data.barWidth = 0.5f
                                    invalidate()
                                }
                            },
                            modifier = Modifier.fillMaxSize().padding(8.dp)
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun QuickAction(icon: ImageVector, text: String, modifier: Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = text, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}
