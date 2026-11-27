package com.example.travelloop.ui.components.base

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.example.travelloop.ui.theme.TLNavy
import com.example.travelloop.ui.theme.TLWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TLTopAppBar(
    title: String,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TLNavy,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = TLWhite,
            titleContentColor = TLNavy,
            navigationIconContentColor = TLNavy,
            actionIconContentColor = TLNavy
        )
    )
}
