package com.example.travelloop.ui.components.base

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.ui.theme.TLBlue
import com.example.travelloop.ui.theme.TLNavy
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WheelPicker(
    items: List<String>,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    initialIndex: Int = 0,
    visibleItemsCount: Int = 5,
    itemHeight: Dp = 44.dp,
    textStyle: TextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    selectedTextColor: Color = TLBlue,
    unselectedTextColor: Color = TLNavy.copy(alpha = 0.2f)
) {
    val itemsCount = items.size
    val totalHeight = itemHeight * visibleItemsCount
    
    // Key fix: Use a more stable scrolling state
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    
    // Detect the center item
    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = lazyListState.layoutInfo
            val visibleItemsInfo = layoutInfo.visibleItemsInfo
            if (visibleItemsInfo.isEmpty()) initialIndex
            else {
                val fullyVisibleItemsInfo = visibleItemsInfo.toMutableList()
                val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                fullyVisibleItemsInfo.minByOrNull { abs((it.offset + it.size / 2) - center) }?.index ?: initialIndex
            }
        }
    }

    LaunchedEffect(centerIndex) {
        onItemSelected(centerIndex % itemsCount)
    }

    Box(
        modifier = modifier
            .height(totalHeight)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Selection highlight
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .padding(horizontal = 4.dp),
            color = TLBlue.copy(alpha = 0.08f),
            shape = RoundedCornerShape(8.dp)
        ) {}

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = itemHeight * (visibleItemsCount / 2)),
            horizontalAlignment = Alignment.CenterHorizontally,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = lazyListState)
        ) {
            items(itemsCount * 100) { index ->
                val realIndex = index % itemsCount
                val isSelected = centerIndex == index
                
                Box(
                    modifier = Modifier
                        .height(itemHeight)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = items[realIndex],
                        style = textStyle.copy(
                            color = if (isSelected) selectedTextColor else unselectedTextColor,
                            fontSize = if (isSelected) textStyle.fontSize else textStyle.fontSize * 0.8f
                        ),
                        modifier = Modifier.alpha(if (isSelected) 1f else 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun WheelTimePicker(
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHour by remember { mutableIntStateOf(4) }
    var selectedMinute by remember { mutableIntStateOf(30) }
    var selectedAmPm by remember { mutableIntStateOf(0) } // 0 for AM, 1 for PM

    val hours = (1..12).map { it.toString().padStart(2, '0') }
    val minutes = (0..59).map { it.toString().padStart(2, '0') }
    val amPm = listOf("AM", "PM")

    LaunchedEffect(selectedHour, selectedMinute, selectedAmPm) {
        onTimeSelected("${hours[selectedHour-1]}:${minutes[selectedMinute]} ${amPm[selectedAmPm]}")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        WheelPicker(
            items = hours,
            initialIndex = 3, // index 3 is "04"
            onItemSelected = { selectedHour = it + 1 },
            modifier = Modifier.weight(1f)
        )
        
        Text(":", style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TLBlue))
        
        WheelPicker(
            items = minutes,
            initialIndex = 30,
            onItemSelected = { selectedMinute = it },
            modifier = Modifier.weight(1f)
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        WheelPicker(
            items = amPm,
            initialIndex = 0,
            onItemSelected = { selectedAmPm = it },
            modifier = Modifier.weight(1f)
        )
    }
}
