package com.example.travelloop.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.R
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLTextButton
import com.example.travelloop.ui.theme.*
import kotlinx.coroutines.launch

data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val description: String,
    val features: List<Pair<String, String>>
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            title = "Welcome to Travel Loop",
            subtitle = "Connecting People Already on the Move",
            description = "Travel together and save more.",
            features = listOf(
                "Share Rides" to "Travel together and save more.",
                "Send Parcels" to "Connect with people already travelling.",
                "Connect People" to "Build a helpful travel community."
            )
        ),
        OnboardingPage(
            title = "Travel Your Way,\nYour Connections\nYour Journey",
            subtitle = "",
            description = "Travel Loop helps you discover people travelling in the same direction.",
            features = listOf(
                "Smart Matching" to "Discover journeys matching your route.",
                "Flexible Connections" to "Choose whom you want to contact.",
                "Stay Updated" to "Receive relevant journey and community updates."
            )
        ),
        OnboardingPage(
            title = "Community First,\nJourneys That Matter.",
            subtitle = "",
            description = "Travel Loop connects helpful people already moving in the same direction.",
            features = listOf(
                "Built for Everyone" to "Travellers, commuters and shoppers.",
                "Community Connections" to "Find people travelling around you.",
                "Local Opportunities" to "Discover journeys nearby."
            )
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TLBackground)
            .padding(top = 16.dp, start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TLTextButton(onClick = onFinish) {
                Text("Skip", color = TLNavy, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            OnboardingContent(pages[index])
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Pager Indicator - Moved below the cards in OnboardingContent via layout structure
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { index ->
                val color = if (pagerState.currentPage == index) TLBlue else Color.LightGray
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(8.dp)
                        .background(color, shape = androidx.compose.foundation.shape.CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        TLPrimaryButton(
            onClick = {
                if (pagerState.currentPage < pages.size - 1) {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                } else {
                    onFinish()
                }
            }
        ) {
            val isLastPage = pagerState.currentPage == pages.size - 1
            Text(
                text = if (isLastPage) "Get Started →" else "Next →",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = if (isLastPage) 18.sp else 16.sp
            )
        }
    }
}

@Composable
fun OnboardingContent(page: OnboardingPage) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Illustration - Reduced height to give more space for text
        Image(
            painter = painterResource(id = R.drawable.img_hero_illustration),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = TLNavy,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )

        if (page.subtitle.isNotEmpty()) {
            Text(
                text = page.subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = TLGreen,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = page.description,
            style = MaterialTheme.typography.bodySmall,
            color = TLTextSecondary,
            textAlign = TextAlign.Center,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Feature cards with reduced font size
        Column(modifier = Modifier.weight(1f, fill = false)) {
            page.features.forEach { (title, sub) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = TLSurfaceLight),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).background(TLBlue, androidx.compose.foundation.shape.CircleShape))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = title, fontWeight = FontWeight.Bold, color = TLNavy, fontSize = 13.sp)
                            Text(text = sub, color = TLTextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
