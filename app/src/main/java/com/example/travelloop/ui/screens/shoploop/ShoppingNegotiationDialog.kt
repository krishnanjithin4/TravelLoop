package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.domain.model.ShoppingNegotiation
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.domain.model.ShoppingRequestStatus
import com.example.travelloop.ui.theme.*
import com.example.travelloop.ui.util.LanguageManager

private val IOSNavy = Color(0xFF1C1C1E)
private val IOSBlue = Color(0xFF007AFF)
private val IOSBg = Color(0xFFF2F2F7)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSSecondaryText = Color(0xFF8E8E93)
private val IOSGreen = Color(0xFF34C759)
private val IOSRed = Color(0xFFFF3B30)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingNegotiationDialog(
    request: ShoppingRequest,
    negotiations: List<ShoppingNegotiation>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onAcceptAmount: (amount: Double) -> Unit,
    onCounterPropose: (amount: Double, note: String?) -> Unit,
    onConfirmAssignment: () -> Unit,
    onDecline: () -> Unit
) {
    val isRtl = LanguageManager.currentLanguage.isRtl
    val isRequester = currentUserId == request.requesterId
    var counterAmount by remember { mutableStateOf(request.counterContribution?.toString() ?: request.teaAmount.toString()) }
    var counterNote by remember { mutableStateOf("") }
    var showCounterInput by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IOSCardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalCafe, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRtl) "☕ مفاوضة مبلغ الشاي" else "☕ Tea Amount Negotiation",
                        style = Typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = IOSSecondaryText)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Current Offered Tea Amount Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F7FF)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isRtl) "مبلغ الشاي الحالي المقترح" else "Current Proposed Tea Amount",
                        style = Typography.labelSmall,
                        color = IOSSecondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${request.currency} ${String.format(java.util.Locale.US, "%.3f", request.counterContribution ?: request.teaAmount)}",
                        style = Typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = IOSBlue
                    )
                    if (!request.counterNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"${request.counterNote}\"",
                            style = Typography.bodySmall,
                            color = IOSNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Negotiation History List
            if (negotiations.isNotEmpty()) {
                Text(
                    text = if (isRtl) "سجل الاقتراحات" else "Proposal History",
                    style = Typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
                Spacer(modifier = Modifier.height(8.dp))

                negotiations.forEach { neg ->
                    val isMine = neg.senderId == currentUserId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) Color(0xFFE5F1FF) else IOSBg
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = neg.senderName ?: if (isMine) "You" else "Partner",
                                    style = Typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IOSNavy
                                )
                                Text(
                                    text = "${request.currency} ${String.format(java.util.Locale.US, "%.3f", neg.proposedAmount)}",
                                    style = Typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IOSBlue
                                )
                            }
                            if (!neg.note.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = neg.note, style = Typography.bodySmall, color = IOSSecondaryText)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Status Specific Actions
            val isAmountAgreed = request.status == ShoppingRequestStatus.AMOUNT_AGREED || request.feeStatus == "AGREED"
            val userAlreadyConfirmed = if (isRequester) request.requesterConfirmed else request.helperConfirmed

            if (isAmountAgreed) {
                // Both agreed on amount -> Needs Mutual Confirmation
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F1)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRtl) "☕ تم الاتفاق على مبلغ الشاي" else "☕ Tea Amount Agreed!",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = IOSNavy
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isRtl)
                                "كلاكما متفقان على المبلغ. يرجى تأكيد المساعدة في التسوق للمتابعة."
                            else
                                "Both of you have agreed on the tea amount. Please confirm to finalize shopping assistance.",
                            style = Typography.bodySmall,
                            color = IOSNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (userAlreadyConfirmed) {
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isRtl) "✓ تم تأكيدك · في انتظار الطرف الآخر" else "✓ You Confirmed · Waiting for Partner",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onConfirmAssignment,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSGreen)
                    ) {
                        Text(
                            text = if (isRequester) (if (isRtl) "تأكيد المساعد" else "Confirm Helper") else (if (isRtl) "تأكيد المساعدة" else "Confirm Assistance"),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            } else {
                // Negotiation Actions
                if (showCounterInput) {
                    OutlinedTextField(
                        value = counterAmount,
                        onValueChange = { counterAmount = it },
                        label = { Text(if (isRtl) "مبلغ الشاي المقترح" else "Suggested Tea Amount") },
                        prefix = { Text("${request.currency} ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = counterNote,
                        onValueChange = { counterNote = it },
                        label = { Text(if (isRtl) "ملاحظة (اختياري)" else "Note (Optional)") },
                        placeholder = { Text(if (isRtl) "مثال: سأكون متواجداً في المتجر الساعة 5" else "e.g. I can deliver after 6 PM") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showCounterInput = false },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDC2626)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                        ) {
                            Text(if (isRtl) "إلغاء" else "Cancel", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val amt = counterAmount.toDoubleOrNull() ?: 0.0
                                onCounterPropose(amt, counterNote.ifBlank { null })
                                showCounterInput = false
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                        ) {
                            Text(if (isRtl) "إرسال العرض" else "Submit Counter", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val currentAmt = request.counterContribution ?: request.teaAmount
                                onAcceptAmount(currentAmt)
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                        ) {
                            Text(
                                text = if (isRtl) "قبول هذا المبلغ" else "Accept Tea Amount",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        OutlinedButton(
                            onClick = { showCounterInput = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isRtl) "اقتراح مبلغ آخر" else "Suggest Another Amount",
                                fontWeight = FontWeight.Bold,
                                color = IOSBlue
                            )
                        }

                        TextButton(
                            onClick = onDecline,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isRtl) "رفض" else "Decline",
                                color = IOSRed
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
