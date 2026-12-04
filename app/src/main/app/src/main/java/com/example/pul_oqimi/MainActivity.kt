package com.example.pul_oqimi

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Tranzaksiya(
    val id: Int,
    val turi: String, // "Kirim" yoki "Chiqim"
    val kategoriya: String,
    val summa: Long,
    val sana: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                PulOqimiIlovasi()
            }
        }
    }
}

fun tranzaksiyalarniSaqlash(context: Context, list: List<Tranzaksiya>) {
    val prefs = context.getSharedPreferences("pul_oqimi_xotira", Context.MODE_PRIVATE)
    val jsonArray = JSONArray()
    list.forEach { item ->
        val obj = JSONObject().apply {
            put("id", item.id)
            put("turi", item.turi)
            put("kategoriya", item.kategoriya)
            put("summa", item.summa)
            put("sana", item.sana)
        }
        jsonArray.put(obj)
    }
    prefs.edit().putString("tranzaksiyalar", jsonArray.toString()).apply()
}

fun tranzaksiyalarniYuklash(context: Context): List<Tranzaksiya> {
    val prefs = context.getSharedPreferences("pul_oqimi_xotira", Context.MODE_PRIVATE)
    val jsonString = prefs.getString("tranzaksiyalar", null) ?: return emptyList()
    val list = mutableListOf<Tranzaksiya>()
    val jsonArray = JSONArray(jsonString)
    for (i in 0 until jsonArray.length()) {
        val obj = jsonArray.getJSONObject(i)
        list.add(
            Tranzaksiya(
                id = obj.getInt("id"),
                turi = obj.getString("turi"),
                kategoriya = obj.getString("kategoriya"),
                summa = obj.getLong("summa"),
                sana = obj.optString("sana", "")
            )
        )
    }
    return list
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PulOqimiIlovasi() {
    val context = LocalContext.current
    val kirimKategoriyalari = listOf("Oylik", "Avans", "Kunlik", "Boshqa")
    val chiqimKategoriyalari = listOf("Arenda", "Ro'zg'or", "Kredit", "Kontrakt", "Benzin", "Kommunal")

    var tranzaksiyalar by remember {
        mutableStateOf(tranzaksiyalarniYuklash(context))
    }

    var oynaOchiq by remember { mutableStateOf(false) }
    var tanlanganTab by remember { mutableIntStateOf(0) } // 0 = Tahlil, 1 = Tarix
    val sheetState = rememberModalBottomSheetState()

    val jamiKirim = tranzaksiyalar.filter { it.turi == "Kirim" }.sumOf { it.summa }
    val jamiChiqim = tranzaksiyalar.filter { it.turi == "Chiqim" }.sumOf { it.summa }
    val qoldiq = jamiKirim - jamiChiqim
    val format = NumberFormat.getNumberInstance(Locale("uz", "UZ"))

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { oynaOchiq = true },
                containerColor = Color(0xFF2563EB),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Qo'shish")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("Pul Oqimi", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            // Asosiy balans kartasi
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Qoldiq", fontSize = 14.sp, color = Color.Gray)
                    Text(
                        "${format.format(qoldiq)} so'm",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (qoldiq >= 0) Color(0xFF15803D) else Color(0xFFB91C1C)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Kirim", fontSize = 12.sp, color = Color.Gray)
                            Text("+${format.format(jamiKirim)}", color = Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                        }
                        Column {
                            Text("Chiqim", fontSize = 12.sp, color = Color.Gray)
                            Text("-${format.format(jamiChiqim)}", color = Color(0xFFB91C1C), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tahlil va Tarix tablari
            TabRow(selectedTabIndex = tanlanganTab) {
                Tab(
                    selected = tanlanganTab == 0,
                    onClick = { tanlanganTab = 0 },
                    text = { Text("Tahlil") }
                )
                Tab(
                    selected = tanlanganTab == 1,
                    onClick = { tanlanganTab = 1 },
                    text = { Text("Tarix (${tranzaksiyalar.size})") }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (tanlanganTab == 0) {
                // TAHLIL BO'LIMI
                if (jamiChiqim == 0L) {
                    Text("Hozircha xarajatlar kiritilmagan. Pastdagi + tugmasini bosing.", color = Color.Gray, fontSize = 14.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val chiqimGuruhlari = tranzaksiyalar.filter { it.turi == "Chiqim" }
                            .groupBy { it.kategoriya }
                            .mapValues { entry -> entry.value.sumOf { it.summa } }
                            .toList()
                            .sortedByDescending { it.second }

                        items(chiqimGuruhlari) { (kat, summa) ->
                            val ulush = if (jamiChiqim > 0) summa.toFloat() / jamiChiqim else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(kat, fontWeight = FontWeight.Medium)
                                    Text("${format.format(summa)} so'm (${(ulush * 100).toInt()}%)")
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ulush },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = Color(0xFF2563EB),
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            } else {
                // TARIX BO'LIMI
                if (tranzaksiyalar.isEmpty()) {
                    Text("Hozircha hech qanday yozuv yo'q.", color = Color.Gray, fontSize = 14.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tranzaksiyalar, key = { it.id }) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.kategoriya, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                        if (item.sana.isNotEmpty()) {
                                            Text(item.sana, fontSize = 12.sp, color = Color.Gray)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val belgi = if (item.turi == "Kirim") "+" else "-"
                                        val rang = if (item.turi == "Kirim") Color(0xFF15803D) else Color(0xFFB91C1C)
                                        Text(
                                            "$belgi${format.format(item.summa)}",
                                            color = rang,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        IconButton(onClick = {
                                            val yangilangan = tranzaksiyalar.filter { it.id != item.id }
                                            tranzaksiyalar = yangilangan
                                            tranzaksiyalarniSaqlash(context, yangilangan)
                                        }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "O'chirish",
                                                tint = Color.Gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // + bosilganda pastdan ochiladigan tezkor oyna
        if (oynaOchiq) {
            ModalBottomSheet(
                onDismissRequest = { oynaOchiq = false },
                sheetState = sheetState
            ) {
                var tanlanganTuri by remember { mutableStateOf("Chiqim") }
                var tanlanganKategoriya by remember { mutableStateOf(chiqimKategoriyalari[0]) }
                var summaMatni by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text("Yangi yozuv", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                tanlanganTuri = "Chiqim"
                                tanlanganKategoriya = chiqimKategoriyalari[0]
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tanlanganTuri == "Chiqim") Color(0xFFB91C1C) else Color(0xFFE2E8F0),
                                contentColor = if (tanlanganTuri == "Chiqim") Color.White else Color.Black
                            ),
                            modifier = Modifier.weight(1f)
                        ) { Text("Chiqim (-)") }

                        Button(
                            onClick = {
                                tanlanganTuri = "Kirim"
                                tanlanganKategoriya = kirimKategoriyalari[0]
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tanlanganTuri == "Kirim") Color(0xFF15803D) else Color(0xFFE2E8F0),
                                contentColor = if (tanlanganTuri == "Kirim") Color.White else Color.Black
                            ),
                            modifier = Modifier.weight(1f)
                        ) { Text("Kirim (+)") }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Kategoriyani tanlang:", fontSize = 14.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))

                    val joriyKategoriyalar = if (tanlanganTuri == "Kirim") kirimKategoriyalari else chiqimKategoriyalari
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        joriyKategoriyalar.forEach { kat ->
                            FilterChip(
                                selected = (tanlanganKategoriya == kat),
                                onClick = { tanlanganKategoriya = kat },
                                label = { Text(kat) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = summaMatni,
                        onValueChange = { summaMatni = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Summa (so'm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val summa = summaMatni.toLongOrNull() ?: 0L
                            if (summa > 0) {
                                val yangiId = (tranzaksiyalar.maxOfOrNull { it.id } ?: 0) + 1
                                val joriyVaqt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
                                val yangiRoyxat = listOf(
                                    Tranzaksiya(yangiId, tanlanganTuri, tanlanganKategoriya, summa, joriyVaqt)
                                ) + tranzaksiyalar
                                tranzaksiyalar = yangiRoyxat
                                tranzaksiyalarniSaqlash(context, yangiRoyxat)
                                oynaOchiq = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Saqlash", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
