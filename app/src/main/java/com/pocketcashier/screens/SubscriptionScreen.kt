package com.pocketcashier.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketcashier.AccentTeal
import com.pocketcashier.PrimaryBlue
import com.pocketcashier.data.SubscriptionDao
import com.pocketcashier.data.SubscriptionPlan
import com.pocketcashier.data.StoreSubscription
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(dao: SubscriptionDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentSub by dao.getCurrentSubscription().collectAsState(initial = null)
    val plans by dao.getAllPlans().collectAsState(initial = emptyList())
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // إدخال باقات تجريبية إذا كانت القائمة فارغة (محاكاة للوحة المالك)
    LaunchedEffect(Unit) {
        if (plans.isEmpty()) {
            dao.insertPlans(listOf(
                SubscriptionPlan("free", "الباقة المجانية", 0.0, 14, 100, 1),
                SubscriptionPlan("basic", "الباقة الأساسية", 5000.0, 30, 1000, 1),
                SubscriptionPlan("pro", "الباقة الاحترافية", 10000.0, 30, 10000, 3),
                SubscriptionPlan("business", "باقة الأعمال", 20000.0, 30, 50000, 10)
            ))
            if (currentSub == null) {
                dao.saveSubscription(StoreSubscription())
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("اشتراك المتجر") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            
            // حالة الاشتراك الحالية
            if (currentSub != null) {
                val sub = currentSub!!
                val isExpired = System.currentTimeMillis() > sub.endDate
                val statusColor = if (isExpired) Color.Red else AccentTeal
                val statusText = if (isExpired) "منتهي" else "نشط"

                Card(
                    colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("حالة الاشتراك", fontWeight = FontWeight.Bold)
                            Text(statusText, color = statusColor, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("الباقة الحالية: ${plans.find { it.id == sub.planId }?.name ?: "غير معروف"}")
                        Text("تاريخ الانتهاء: ${dateFormat.format(Date(sub.endDate))}")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("الباقات المتاحة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(plans) { plan ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("${plan.price} ريال / ${plan.durationDays} يوم", color = PrimaryBlue)
                                Text("حتى ${plan.maxProducts} منتج", style = MaterialTheme.typography.bodySmall)
                            }
                            if (currentSub?.planId == plan.id) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "مفعل", tint = AccentTeal)
                            } else {
                                Button(onClick = {
                                    // محاكاة عملية الدفع والترقية محلياً
                                    scope.launch {
                                        val newSub = StoreSubscription(
                                            planId = plan.id,
                                            startDate = System.currentTimeMillis(),
                                            endDate = System.currentTimeMillis() + (plan.durationDays * 24L * 60 * 60 * 1000),
                                            isActive = true,
                                            paymentStatus = "paid"
                                        )
                                        dao.saveSubscription(newSub)
                                        Toast.makeText(context, "تم تفعيل ${plan.name} بنجاح", Toast.LENGTH_LONG).show()
                                    }
                                }) {
                                    Text("ترقية")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
