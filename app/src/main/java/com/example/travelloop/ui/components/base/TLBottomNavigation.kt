package com.example.travelloop.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.travelloop.ui.theme.*

enum class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
) {
    Home("Home", Icons.Default.Home, "home"),
    Explore("Explore", Icons.Default.Explore, "explore"),
    Create("Create", Icons.Default.Add, "create_post"),
    Activity("Activity", Icons.Default.NotificationsNone, "activity"),
    Profile("Profile", Icons.Default.PersonOutline, "profile")
}

@Composable
fun TLBottomNavigation(
    selectedItem: BottomNavItem,
    onItemClick: (BottomNavItem) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp), // Approx 70 + safe area
        color = TLWhite,
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(color = TLDivider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem.values().forEach { item ->
                    if (item == BottomNavItem.Create) {
                        CreateItem(
                            isActive = selectedItem == BottomNavItem.Create,
                            onClick = { onItemClick(item) }
                        )
                    } else {
                        NavigationItem(
                            item = item,
                            isSelected = selectedItem == item,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationItem(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val translatedLabel = when (item) {
        BottomNavItem.Home -> com.example.travelloop.ui.util.LanguageManager.getString("home")
        BottomNavItem.Explore -> com.example.travelloop.ui.util.LanguageManager.getString("explore")
        BottomNavItem.Create -> com.example.travelloop.ui.util.LanguageManager.getString("create")
        BottomNavItem.Activity -> com.example.travelloop.ui.util.LanguageManager.getString("activity")
        BottomNavItem.Profile -> com.example.travelloop.ui.util.LanguageManager.getString("profile")
    }

    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = translatedLabel,
            tint = if (isSelected) TLBlue else TLInactiveNav,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = translatedLabel,
            style = Typography.labelSmall,
            color = if (isSelected) TLBlue else TLInactiveNav
        )
    }
}

@Composable
private fun CreateItem(
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .offset(y = (-10).dp)
            .size(46.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = TLBlue.copy(alpha = 0.5f)
            )
            .border(2.dp, TLWhite, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) TLNavy else TLBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Create",
            tint = TLWhite,
            modifier = Modifier.size(24.dp)
        )
    }
}
