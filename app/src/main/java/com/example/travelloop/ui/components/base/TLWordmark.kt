package com.example.travelloop.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.ui.theme.TLNavy
import com.example.travelloop.ui.theme.TLTeal
import com.example.travelloop.ui.theme.TLPaleTeal

@Composable
fun TLWordmark(
    showP: Boolean = false,
    fontSize: Int = 14
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "TRAVEL",
            color = TLNavy,
            fontWeight = FontWeight.Black,
            fontSize = fontSize.sp,
            letterSpacing = 0.5.sp
        )
        
        Box(
            modifier = Modifier
                .height((fontSize * 1.4).dp)
                .width((fontSize * 2).dp)
                .background(TLPaleTeal, RoundedCornerShape(100.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "∞",
                color = TLTeal,
                fontWeight = FontWeight.Black,
                fontSize = (fontSize + 2).sp
            )
        }

        if (showP) {
            Text(
                text = "P",
                color = TLNavy,
                fontWeight = FontWeight.Black,
                fontSize = fontSize.sp
            )
        }
    }
}
