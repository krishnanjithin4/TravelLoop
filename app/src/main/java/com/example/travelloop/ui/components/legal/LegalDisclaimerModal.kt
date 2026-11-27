package com.example.travelloop.ui.components.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.ui.theme.*
import com.example.travelloop.ui.util.CountryManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDisclaimerModal(
    actionTitle: String = "Confirm Action",
    countryCode: String = CountryManager.activeCountry.code,
    onDismiss: () -> Unit,
    onConfirmAccepted: () -> Unit
) {
    var isAgreed by remember { mutableStateOf(false) }
    val isGccCountry = countryCode in listOf("OM", "AE", "SA", "QA", "KW", "BH")

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.95f),
        shape = RoundedCornerShape(24.dp),
        containerColor = TLWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = TLOrange.copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = TLOrange)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Legal & Safety Disclaimer", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("Terms of Agreement", style = Typography.labelSmall, color = TLMutedText)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = TLMist)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "ENGLISH TERMS",
                            style = Typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TLBlue
                        )
                        Text(
                            text = "1. Social Connection Platform: Travel Loop is purely a social platform connecting community members. It is not a commercial carrier, delivery company, merchant, or payment processor.\n\n" +
                                   "2. Strict Restrictions: Involving or handling prohibited, illegal, hazardous, or restricted items or activities is strictly forbidden.\n\n" +
                                   "3. Financial Safety: Travel Loop does not collect, hold, or guarantee payments. Do not send or transfer money to unverified individuals.\n\n" +
                                   "4. Verify Identity: Always verify the person's identity and arrangement details before travelling or shopping.\n\n" +
                                   "5. At Your Own Risk: All interactions, travels, and shopping assistance are performed entirely AT YOUR OWN RISK. Travel Loop and its owners disclaim all legal liabilities.",
                            style = Typography.bodySmall,
                            color = TLNavy,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        if (isGccCountry) {
                            HorizontalDivider(color = TLDivider)
                            Text(
                                text = "الشروط والأحكام باللغة العربية",
                                style = Typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TLTeal
                            )
                            Text(
                                text = "١. منصة تواصل اجتماعي: تراڤل لوب هي منصة تواصل مجتمعي فقط لربط الأعضاء، وليست شركة نقل تجارية أو خدمة توصيل أو تاجراً أو وسيطاً مالياً.\n\n" +
                                       "٢. الممنوعات: يُحظر تماماً أي أنشطة غير قانونية أو نقل المواد الممنوعة والخطرة.\n\n" +
                                       "٣. الأمان المالي: المنصة لا تجمع ولا تحتفظ بالمدفوعات. لا تقم بتحويل الأموال لأشخاص غير متحقق منهم.\n\n" +
                                       "٤. التحقق من الهوية: تحقق دائماً من هوية الشخص والتفاصيل قبل التنقل أو التسوق.\n\n" +
                                       "٥. على مسؤوليتك الخاصة: جميع الأنشطة والتنقلات تتم على مسؤوليتك الكاملة بالكامل، وتتبرأ المنصة وملاّكها من أي مسؤولية قانونية.",
                                style = Typography.bodySmall,
                                color = TLNavy,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }

                        if (countryCode == "IN") {
                            HorizontalDivider(color = TLDivider)
                            Text(
                                text = "INDIAN LEGAL NOTICE (IT Act & Intermediary Guidelines)",
                                style = Typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TLPurple
                            )
                            Text(
                                text = "This platform operates as an intermediary under Section 79 of the Information Technology Act, 2000. Users agree to comply with Motor Vehicles Act guidelines and local regulations.",
                                style = Typography.bodySmall,
                                color = TLNavy,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Mandatory Agreement Checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isAgreed = !isAgreed }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = isAgreed,
                        onCheckedChange = { isAgreed = it },
                        colors = CheckboxDefaults.colors(checkedColor = TLBlue)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGccCountry) "I agree to the Terms & Risk Agreement / أوافق على الشروط وإخلاء المسؤولية" else "I agree to the Terms & Risk Agreement",
                        style = Typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TLNavy,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isAgreed) {
                        onConfirmAccepted()
                    }
                },
                enabled = isAgreed,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
            ) {
                Text(actionTitle, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", color = TLMutedText)
            }
        }
    )
}
