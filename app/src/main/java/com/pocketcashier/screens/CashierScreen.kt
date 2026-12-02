package com.pocketcashier.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pocketcashier.AccentTeal
import com.pocketcashier.AccentRed
import com.pocketcashier.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashierScreen(
    productDao: ProductDao, 
    saleDao: SaleDao,
    customerDao: CustomerDao,
    suspendedDao: SuspendedSaleDao,
    cart: MutableMap<Product, Int>,
    onScanClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val products by productDao.getAllProducts().collectAsState(initial = emptyList())
    val customers by customerDao.getAllCustomers().collectAsState(initial = emptyList())
    val suspendedSales by suspendedDao.getAllSuspended().collectAsState(initial = emptyList())
    
    var searchQuery by remember { mutableStateOf("") }
    var showManualEntry by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showSuspendedDialog by remember { mutableStateOf(false) }

    // دالة معالجة الباركود
    fun processBarcode(barcode: String) {
        val cleanCode = barcode.trim()
        if (cleanCode.isEmpty()) return
        
        var product = products.find { it.cartonBarcode?.trim() == cleanCode }
        var isCarton = false
        if (product == null) product = products.find { it.barcode?.trim() == cleanCode } else isCarton = true

        if (product != null) {
            val qtyInCart = cart[product] ?: 0
            val amountToAdd = if (isCarton) product.conversionFactor else 1
            if (product.quantity >= (qtyInCart + amountToAdd)) {
                cart[product] = qtyInCart + amountToAdd
                Toast.makeText(context, "تمت إضافة ${product.name}", Toast.LENGTH_SHORT).show()
                searchQuery = "" // مسح الحقل بعد الإضافة
            } else {
                Toast.makeText(context, "الكمية غير كافية!", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "باركود غير مسجل", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredProducts = products.filter { 
        it.name.contains(searchQuery, ignoreCase = true) || it.barcode == searchQuery || it.cartonBarcode == searchQuery
    }

    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text("نقطة البيع", fontWeight = FontWeight.Bold) },
                actions = {
                    if (suspendedSales.isNotEmpty()) {
                        IconButton(onClick = { showSuspendedDialog = true }) {
                            Icon(Icons.Default.PauseCircle, contentDescription = "المعلقة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onScanClick) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "كاميرا", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            ) 
        },
        bottomBar = {
            if (cart.isNotEmpty()) {
                val totalAmount = cart.entries.sumOf { (product, totalPieces) ->
                    if (product.conversionFactor > 1 && product.wholesalePrice != null) {
                        val cartons = totalPieces / product.conversionFactor
                        val pieces = totalPieces % product.conversionFactor
                        (cartons * product.wholesalePrice) + (pieces * product.price)
                    } else {
                        totalPieces * product.price
                    }
                }
                
                Surface(
                    shadowElevation = 16.dp,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("الإجمالي المطلوب", style = MaterialTheme.typography.titleMedium)
                            Text("$totalAmount ريال", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { cart.clear() }, modifier = Modifier.weight(0.3f), colors = ButtonDefaults.filledTonalButtonColors(containerColor = AccentRed.copy(alpha = 0.1f), contentColor = AccentRed)) {
                                Icon(Icons.Default.Delete, contentDescription = "إلغاء")
                            }
                            FilledTonalButton(onClick = { 
                                val jsonObject = JSONObject()
                                cart.forEach { (p, q) -> jsonObject.put(p.id.toString(), q) }
                                scope.launch {
                                    suspendedDao.insertSuspendedSale(SuspendedSale(cartData = jsonObject.toString()))
                                    cart.clear()
                                }
                            }, modifier = Modifier.weight(0.3f)) {
                                Icon(Icons.Default.Pause, contentDescription = "تعليق")
                            }
                            Button(onClick = { showCheckoutDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = AccentTeal)) { 
                                Text("الدفع", fontWeight = FontWeight.Bold, color = Color.White) 
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // حقل الباركود الكبير والواضح
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { 
                    searchQuery = it 
                    if (it.length > 3) processBarcode(it) // بحث تلقائي عند كتابة الباركود
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text("امسح الباركود أو اكتب اسم المنتج...", fontSize = MaterialTheme.typography.titleMedium.fontSize) },
                leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                trailingIcon = { 
                    IconButton(onClick = { processBarcode(searchQuery) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "إضافة")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { processBarcode(searchQuery) }),
                singleLine = true
            )

            LazyColumn(modifier = Modifier.padding(horizontal = 16.dp).fillMaxSize()) {
                items(filteredProducts) { product ->
                    val qtyInCart = cart[product] ?: 0
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = if (qtyInCart > 0) AccentTeal.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface),
                        border = if (qtyInCart > 0) androidx.compose.foundation.BorderStroke(1.dp, AccentTeal.copy(alpha = 0.5f)) else null
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("متوفر: ${product.quantity} | الحبة: ${product.price}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (qtyInCart > 0) {
                                    Surface(color = AccentTeal, shape = MaterialTheme.shapes.small) {
                                        Text("$qtyInCart", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { if (product.quantity > qtyInCart) cart[product] = qtyInCart + 1 }, modifier = Modifier.weight(1f)) { Text("+ حبة") }
                                if (product.conversionFactor > 1) {
                                    OutlinedButton(onClick = { 
                                        val newQty = qtyInCart + product.conversionFactor
                                        if (product.quantity >= newQty) cart[product] = newQty else Toast.makeText(context, "الكمية غير كافية", Toast.LENGTH_SHORT).show()
                                    }, modifier = Modifier.weight(1f)) { Text("+ كرتون") }
                                }
                                if (qtyInCart > 0) {
                                    IconButton(onClick = { if (qtyInCart == 1) cart.remove(product) else cart[product] = qtyInCart - 1 }) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "تقليل", tint = AccentRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    // (باقي النوافذ من نافذة الدفع والتعليق تبقى كما هي دون تغيير لضمان عدم كسر الوظائف)
    if (showCheckoutDialog) {
        // ... (نفس كود نافذة الدفع السابق) ...
        var discountStr by remember { mutableStateOf("0") }
        var paidStr by remember { mutableStateOf("") }
        var selectedCustomerId by remember { mutableStateOf<Int?>(null) }
        
        val totalAmount = cart.entries.sumOf { (product, totalPieces) ->
            if (product.conversionFactor > 1 && product.wholesalePrice != null) {
                val cartons = totalPieces / product.conversionFactor
                val pieces = totalPieces % product.conversionFactor
                (cartons * product.wholesalePrice) + (pieces * product.price)
            } else { totalPieces * product.price }
        }
        
        if (paidStr.isEmpty()) paidStr = totalAmount.toString()

        val discount = discountStr.toDoubleOrNull() ?: 0.0
        val finalTotal = totalAmount - discount
        val paid = paidStr.toDoubleOrNull() ?: 0.0
        val remaining = finalTotal - paid

        AlertDialog(
            onDismissRequest = { showCheckoutDialog = false },
            title = { Text("إتمام الدفع", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("الإجمالي: $totalAmount ريال", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = discountStr, onValueChange = { discountStr = it }, label = { Text("الخصم") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("المطلوب: $finalTotal ريال", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("المدفوع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    
                    if (remaining > 0) {
                        Text("المتبقي (دين): $remaining ريال", color = AccentRed, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        LazyColumn(modifier = Modifier.heightIn(max = 120.dp)) {
                            items(customers) { customer ->
                                Row(modifier = Modifier.fillMaxWidth().clickable { selectedCustomerId = customer.id }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = selectedCustomerId == customer.id, onClick = { selectedCustomerId = customer.id })
                                    Text(customer.name)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (remaining > 0 && selectedCustomerId == null) {
                        Toast.makeText(context, "يجب اختيار عميل للدين", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        val customerName = customers.find { it.id == selectedCustomerId }?.name
                        val paymentType = if (remaining <= 0) "نقدي" else if (paid == 0.0) "آجل" else "جزئي"
                        val saleId = saleDao.insertSale(Sale(totalAmount = finalTotal, discount = discount, paidAmount = paid, paymentType = paymentType, customerId = selectedCustomerId, customerName = customerName))
                        val saleItems = cart.map { (product, qty) -> SaleItem(saleId = saleId.toInt(), productName = product.name, price = product.price, quantity = qty) }
                        saleDao.insertSaleItems(saleItems)
                        cart.forEach { (product, qty) -> productDao.updateQuantity(product.id, qty) }
                        if (remaining > 0 && selectedCustomerId != null) { customerDao.updateBalance(selectedCustomerId!!, remaining) }
                        cart.clear()
                        showCheckoutDialog = false
                        Toast.makeText(context, "تمت العملية بنجاح", Toast.LENGTH_SHORT).show()
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentTeal), modifier = Modifier.fillMaxWidth()) { Text("تأكيد الدفع", color = Color.White) }
            }
        )
    }
    
    if (showSuspendedDialog) {
        AlertDialog(
            onDismissRequest = { showSuspendedDialog = false },
            title = { Text("الفواتير المعلقة") },
            text = {
                LazyColumn {
                    items(suspendedSales) { suspended ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("فاتورة معلقة", fontWeight = FontWeight.Bold)
                                Button(onClick = {
                                    try {
                                        val json = JSONObject(suspended.cartData)
                                        cart.clear()
                                        json.keys().forEach { key ->
                                            val product = products.find { it.id == key.toInt() }
                                            if (product != null) cart[product] = json.getInt(key)
                                        }
                                        scope.launch { suspendedDao.deleteSuspendedSale(suspended.id) }
                                        showSuspendedDialog = false
                                    } catch (e: Exception) { Toast.makeText(context, "خطأ", Toast.LENGTH_SHORT).show() }
                                }) { Text("استعادة") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSuspendedDialog = false }) { Text("إغلاق") } }
        )
    }
}
