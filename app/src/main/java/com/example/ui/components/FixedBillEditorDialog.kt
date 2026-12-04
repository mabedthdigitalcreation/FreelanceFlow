package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PocketEntity
import com.example.ui.theme.AvailablePocketColors
import com.example.ui.theme.Coral600
import com.example.util.formatRupiah
import com.example.util.parseRupiahDigits

private data class BillPreset(
    val name: String,
    val defaultCost: Long,
    val iconKey: String,
    val colorHex: Long
)

private val FixedBillPresets = listOf(
    BillPreset("Listrik PLN", 300_000L, "home", AvailablePocketColors[4]),
    BillPreset("Sewa Kost", 1_500_000L, "home", AvailablePocketColors[1]),
    BillPreset("Tools & Cloud", 250_000L, "laptop", AvailablePocketColors[3]),
    BillPreset("Asuransi", 350_000L, "shield", AvailablePocketColors[0]),
    BillPreset("Cicilan", 750_000L, "car", AvailablePocketColors[5])
)

/**
 * Scrollable dialog to create a new Fixed Bill or edit an existing Fixed Bill's name, monthly cost, icon, and color.
 */
@Composable
fun FixedBillEditorDialog(
    existingPocket: PocketEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, monthlyTarget: Long, iconKey: String, colorHex: Long) -> Unit
) {
    val isEdit = existingPocket != null
    var name by remember(existingPocket?.id) { mutableStateOf(existingPocket?.name ?: "") }
    var targetDigits by remember(existingPocket?.id) {
        mutableStateOf(existingPocket?.monthlyTarget?.takeIf { it > 0L }?.toString() ?: "")
    }
    var selectedIcon by remember(existingPocket?.id) { mutableStateOf(existingPocket?.iconKey ?: "home") }
    var selectedColor by remember(existingPocket?.id) {
        mutableLongStateOf(existingPocket?.colorHex ?: AvailablePocketColors.first())
    }

    val parsedCost = parseRupiahDigits(targetDigits)
    val canSubmit = name.isNotBlank() && parsedCost > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Ubah Tagihan Wajib" else "Tambah Tagihan Wajib",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isEdit) {
                    Text(
                        text = "Template Cepat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FixedBillPresets) { preset ->
                            SuggestionChip(
                                onClick = {
                                    name = preset.name
                                    targetDigits = preset.defaultCost.toString()
                                    selectedIcon = preset.iconKey
                                    selectedColor = preset.colorHex
                                },
                                label = { Text(preset.name, maxLines = 1) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Tagihan Wajib") },
                    placeholder = { Text("Misal: BPJS, Internet, Listrik PLN") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fixed_bill_name_input")
                )

                RupiahAmountField(
                    rawDigits = targetDigits,
                    onDigitsChange = { targetDigits = it },
                    label = "Biaya Wajib per Bulan (IDR)",
                    testTagName = "fixed_bill_cost_input",
                    supportingText = "Diprioritaskan lunas dulu di Tahap 1 saat income masuk."
                )

                Text(
                    text = "Pilih Ikon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvailablePocketIcons) { (key, label) ->
                        val isSel = selectedIcon == key
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSel) Color(selectedColor).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (isSel) 2.dp else 0.dp,
                                    color = if (isSel) Color(selectedColor) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedIcon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = pocketIconVector(key),
                                contentDescription = label,
                                tint = if (isSel) Color(selectedColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Pilih Warna",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AvailablePocketColors) { hex ->
                        val isSel = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSel) 3.dp else 0.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, parsedCost, selectedIcon, selectedColor) },
                enabled = canSubmit,
                modifier = Modifier.testTag("confirm_fixed_bill_button")
            ) {
                Text(if (isEdit) "Simpan Perubahan" else "Tambah Tagihan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ConfirmDeleteFixedBillDialog(
    pocket: PocketEntity,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus Tagihan Wajib?", fontWeight = FontWeight.Bold) },
        text = {
            val balanceInfo = if (pocket.balance > 0L) {
                " Saldo tersimpan saat ini sebesar ${formatRupiah(pocket.balance)} juga akan dihapus dari daftar kantong."
            } else {
                ""
            }
            Text("Tagihan \"${pocket.name}\" (${formatRupiah(pocket.monthlyTarget)}/bln) akan dihapus permanen dari prioritas Tahap 1 di database SQL.$balanceInfo")
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = Coral600, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_delete_fixed_bill_btn")
            ) {
                Text("Ya, Hapus")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
