package com.gogether.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.gogether.app.R
import com.gogether.app.core.model.Category
import com.gogether.app.core.model.Event

/** Shared artwork, not a platform emoji font. Sources are listed in docs/design. */
fun Category.artwork() = when (this) {
    Category.SPORTS -> R.drawable.category_sports
    Category.STUDY -> R.drawable.category_study
    Category.SOCIAL -> R.drawable.category_social
    Category.OUTDOOR -> R.drawable.category_outdoor
    Category.LANGUAGE -> R.drawable.category_language
    Category.PHOTOGRAPHY -> R.drawable.category_photography
    Category.BOARD_GAMES -> R.drawable.category_board_games
    Category.READING -> R.drawable.category_reading
    Category.OTHERS -> R.drawable.category_others
}

fun Category.artworkBackground() = when (this) {
    Category.SPORTS -> Color(0xFFFFEADD)
    Category.STUDY -> Color(0xFFE8F0FD)
    Category.SOCIAL -> Color(0xFFF1E8F9)
    Category.OUTDOOR -> Color(0xFFE4F3EC)
    Category.LANGUAGE -> Color(0xFFFFF3D9)
    Category.PHOTOGRAPHY -> Color(0xFFE7F1F7)
    Category.BOARD_GAMES -> Color(0xFFF9E8EE)
    Category.READING -> Color(0xFFF2E9DD)
    Category.OTHERS -> Color(0xFFFFF1CE)
}

@Composable
fun CategoryArtwork(category: Category, modifier: Modifier = Modifier) {
    Image(painterResource(category.artwork()), contentDescription = null, modifier = modifier)
}

/** Soft color fields stay behind opaque text and controls; no per-frame blur work. */
@Composable
fun DiscoveryGlow(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFFFFFBF7))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB98D).copy(alpha = .8f), Color.Transparent),
            center = Offset(size.width * .77f, -size.height * .1f), radius = size.width * .7f),
            radius = size.width * .7f, center = Offset(size.width * .77f, -size.height * .1f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFD5C4EE).copy(alpha = .6f), Color.Transparent),
            center = Offset(-size.width * .05f, size.height * .62f), radius = size.width * .58f),
            radius = size.width * .58f, center = Offset(-size.width * .05f, size.height * .62f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFDF93).copy(alpha = .65f), Color.Transparent),
            center = Offset(size.width * 1.03f, size.height * .9f), radius = size.width * .46f),
            radius = size.width * .46f, center = Offset(size.width * 1.03f, size.height * .9f))
    }
}

@Composable
fun EventCover(event: Event, modifier: Modifier = Modifier, compact: Boolean = false) {
    Box(modifier.clip(RoundedCornerShape(18.dp))) {
        Box(Modifier.matchParentSize().background(Brush.linearGradient(
            listOf(event.category.artworkBackground(), Color(0xFFFFFBF8)))))
        Row(Modifier.fillMaxSize().padding(if (compact) 8.dp else 24.dp).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            if (!compact) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(event.category.label, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = Color(0xFF383238))
                Text("Good moments, together.", style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF706875))
            }
            }
            Box(if (compact) Modifier.fillMaxSize() else Modifier.size(84.dp),
                contentAlignment = Alignment.Center) {
                PreparedCategoryArtwork(event.category, Modifier.size(if (compact) 64.dp else 84.dp))
            }
        }
        // The illustrated fallback remains visible during loading or after a failed URI read.
        if (event.imageUri.isNotBlank()) EventImage(event.imageUri, event.title, Modifier.matchParentSize(),
            shape = RoundedCornerShape(18.dp))
    }
}
