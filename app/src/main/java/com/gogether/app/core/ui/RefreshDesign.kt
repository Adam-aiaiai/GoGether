package com.gogether.app.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Approved refresh foundation. Screens adopt these tokens incrementally in later stages. */
object RefreshDesign {
    object Colors {
        val Primary = AppUi.Primary
        val Canvas = Color(0xFFF7F7FA)
        val Surface = Color.White
        val Text = Color(0xFF26272B)
        val SecondaryText = Color(0xFF646870)
        val Border = Color(0xFFECE9E6)
        val Peach = Color(0xFFFFD9C2)
        val Lilac = Color(0xFFECE3F4)
        val SoftGold = Color(0xFFFFF0CC)
        val WaitlistText = Color(0xFFAF4522)
        val AvailableText = Color(0xFF267047)
    }

    object Spacing {
        val PageInset = 16.dp
        val GridGap = 12.dp
        val CardInset = 12.dp
        val ImageToTitle = 10.dp
        val TitleToMetadata = 8.dp
        val MetadataGap = 5.dp
        val MetadataToStatus = 8.dp
        val SectionGap = 24.dp
        val FieldGap = 16.dp
    }

    object Shapes {
        val Card = RoundedCornerShape(18.dp)
        val Field = RoundedCornerShape(12.dp)
        val Search = RoundedCornerShape(28.dp)
        val Chip = RoundedCornerShape(50)
        val ContentTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    }

    object Typography {
        val PageTitle = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
        val SectionTitle = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
        val CardTitle = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
        val Metadata = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal)
        val Status = Metadata.copy(fontWeight = FontWeight.Medium)
        val CategoryLabel = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
        val PhotoBadge = CategoryLabel.copy(fontWeight = FontWeight.Normal)
        val Body = TextStyle(fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal)
    }

    object Category {
        // A reference size for implementation, not a measurement of the generated mockup.
        val ReferenceArtworkExtent = 44.dp
        const val ArtworkScale = 0.92f
        val ArtworkExtent = ReferenceArtworkExtent * ArtworkScale
        val ArtworkSlot = 52.dp
        val CellWidth = 64.dp
        val LabelGap = 6.dp
    }

    val MinimumTouchTarget = 48.dp
    val PrimaryButtonHeight = 48.dp
    const val CoverAspectRatio = 4f / 3f
    const val CardTitleLines = 2
}
