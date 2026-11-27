package com.example.travelloop.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.PostType
import com.example.travelloop.ui.theme.*

private val IOSBg = Color(0xFFF5F7FA)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSNavy = Color(0xFF0B2D66)
private val IOSBlue = Color(0xFF007AFF)
private val IOSPrimaryText = Color(0xFF172B4D)
private val IOSSecondaryText = Color(0xFF667085)
private val IOSGreen = Color(0xFF22C55E)
private val IOSRed = Color(0xFFFF3B30)
private val IOSBorder = Color(0xFFE2E8F0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPostsScreen(
    onNavigateBack: () -> Unit,
    onCreatePost: () -> Unit,
    onPostClick: (String) -> Unit,
    viewModel: MyPostsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("All", "Active", "Scheduled", "Completed", "Cancelled")

    Scaffold(
        topBar = {
            Surface(color = IOSCardBg, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IOSBlue)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("My Posts", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                    }

                    Button(
                        onClick = onCreatePost,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Post", color = Color.White, style = Typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = IOSBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Segmented Status Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = IOSCardBg,
                contentColor = IOSBlue,
                edgePadding = 16.dp,
                divider = { HorizontalDivider(color = IOSBorder) }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = Typography.bodyMedium,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) IOSNavy else IOSSecondaryText
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (val s = state) {
                is MyPostsState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IOSBlue)
                    }
                }
                is MyPostsState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.message, color = IOSRed, style = Typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { viewModel.loadMyPosts() }, colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)) {
                                Text("Retry", color = Color.White)
                            }
                        }
                    }
                }
                is MyPostsState.Success -> {
                    val userPosts = s.allPosts

                    val filteredPosts = when (selectedTab) {
                        1 -> userPosts.filter { it.status == "Active" || it.status == "In Progress" }
                        2 -> userPosts.filter { it.status == "Upcoming" || it.status == "SCHEDULED" }
                        3 -> userPosts.filter { it.status == "Completed" }
                        4 -> userPosts.filter { it.status == "Cancelled" }
                        else -> userPosts
                    }

                    if (userPosts.isEmpty()) {
                        EmptyUserPostsState(onCreatePost)
                    } else if (filteredPosts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No posts in this category.", color = IOSSecondaryText, style = Typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredPosts) { post ->
                                MyPostItemCard(
                                    post = post,
                                    onClick = { post.id?.let { onPostClick(it) } },
                                    onCancel = { post.id?.let { viewModel.cancelPost(it) } },
                                    onDelete = { post.id?.let { viewModel.deletePost(it) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyPostItemCard(
    post: Post,
    onClick: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Post?") },
            text = { Text("Are you sure you want to delete this post?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = IOSRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = IOSNavy.copy(alpha = 0.05f))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Category & Action Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when (post.type) {
                        PostType.TRAVEL -> Color(0xFFE5F1FF)
                        PostType.PARCEL -> Color(0xFFFFEFE5)
                        PostType.SHOPPING -> Color(0xFFE5F8F5)
                        PostType.OTHER -> Color(0xFFF3E5FF)
                    },
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = post.subType?.name ?: post.type.name,
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (post.type) {
                            PostType.TRAVEL -> IOSBlue
                            PostType.PARCEL -> Color(0xFFF97316)
                            PostType.SHOPPING -> Color(0xFF0D9488)
                            PostType.OTHER -> Color(0xFF9333EA)
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = when (post.status) {
                            "Cancelled" -> Color(0xFFFFE5E5)
                            "Completed" -> Color(0xE8E7F8ED)
                            else -> Color(0xFFE5F1FF)
                        },
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = post.status,
                            style = Typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (post.status) {
                                "Cancelled" -> IOSRed
                                "Completed" -> IOSGreen
                                else -> IOSBlue
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = IOSSecondaryText)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View") },
                                onClick = {
                                    showMenu = false
                                    onClick()
                                },
                                leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, tint = IOSBlue) }
                            )
                            if (post.status != "Cancelled") {
                                DropdownMenuItem(
                                    text = { Text("Cancel") },
                                    onClick = {
                                        showMenu = false
                                        onCancel()
                                    },
                                    leadingIcon = { Icon(Icons.Default.Cancel, contentDescription = null, tint = IOSRed) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = IOSRed) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Origin -> Destination
            val originClean = (post.origin ?: "Origin").split(",").firstOrNull()?.trim() ?: "Origin"
            val destClean = (post.destination ?: "Destination").split(",").firstOrNull()?.trim() ?: "Destination"

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = originClean,
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (post.type != PostType.OTHER && destClean.isNotBlank() && destClean != originClean) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = IOSBlue, modifier = Modifier.padding(horizontal = 8.dp).size(16.dp))
                    Text(
                        text = destClean,
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Date & Details Row
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = IOSSecondaryText, modifier = Modifier.size(14.dp))
                Text(text = post.scheduledTime ?: "Today", style = Typography.bodySmall, color = IOSSecondaryText)

                if (post.contributionAmount != null && post.contributionAmount!! > 0.0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "· OMR ${post.contributionAmount}", style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = IOSNavy)
                }
            }
        }
    }
}

@Composable
fun EmptyUserPostsState(onCreatePost: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("You haven't created any posts yet.", color = IOSSecondaryText, style = Typography.bodyMedium)
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onCreatePost,
                colors = ButtonDefaults.buttonColors(containerColor = IOSBlue, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create a Post", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
