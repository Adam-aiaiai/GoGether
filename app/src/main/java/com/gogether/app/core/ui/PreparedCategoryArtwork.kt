package com.gogether.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.gogether.app.R
import com.gogether.app.core.model.Category
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Alpha bounds keep apparent size consistent despite different transparent canvas margins. */
internal data class PreparedIllustration(@param:DrawableRes val resource: Int, val bounds: IntRect)

internal fun Category.preparedIllustration(): PreparedIllustration = when (this) {
    Category.SPORTS -> PreparedIllustration(R.drawable.illustration_sports_v1, IntRect(158, 130, 1016, 1137))
    Category.STUDY -> PreparedIllustration(R.drawable.illustration_study_v1, IntRect(133, 231, 1114, 1012))
    Category.SOCIAL -> PreparedIllustration(R.drawable.illustration_social_v1, IntRect(134, 203, 1084, 1079))
    Category.OUTDOOR -> PreparedIllustration(R.drawable.illustration_outdoor_v1, IntRect(177, 287, 1075, 1017))
    Category.LANGUAGE -> PreparedIllustration(R.drawable.illustration_language_v1, IntRect(133, 209, 1115, 1081))
    Category.PHOTOGRAPHY -> PreparedIllustration(R.drawable.illustration_photography_v1, IntRect(194, 280, 1051, 1003))
    Category.BOARD_GAMES -> PreparedIllustration(R.drawable.illustration_board_games_v1, IntRect(209, 213, 1037, 1052))
    Category.READING -> PreparedIllustration(R.drawable.illustration_reading_v1, IntRect(187, 233, 1008, 1048))
    Category.OTHERS -> PreparedIllustration(R.drawable.illustration_others_v1, IntRect(228, 263, 1009, 1013))
}

private val illustrationCache = object : LruCache<Int, ImageBitmap>(6 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
}

/**
 * Decorative artwork: the category control owns its text, selected semantics and touch target.
 * Default visible extent is 40.48 dp. A caller can provide another bounded size for a cover.
 */
@Composable
fun PreparedCategoryArtwork(category: Category, modifier: Modifier = Modifier) {
    val target = modifier.size(RefreshDesign.Category.ArtworkExtent)
    val illustration = category.preparedIllustration()
    val resources = LocalResources.current
    // Decode the source artwork off the UI thread, at ~314 px rather than 1254 px.
    // The bounded cache is shared by category controls and cover/empty-state illustrations.
    val bitmap by produceState(illustrationCache.get(illustration.resource), illustration.resource, resources) {
        value = illustrationCache.get(illustration.resource)
        value = illustrationCache.get(illustration.resource) ?: withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, illustration.resource,
                BitmapFactory.Options().apply { inSampleSize = 4; inScaled = false })
                ?.asImageBitmap()?.also { illustrationCache.put(illustration.resource, it) }
        }
    }
    Canvas(target) {
        val image = bitmap ?: return@Canvas
        val bounds = illustration.bounds
        val scale = min(size.width, size.height) / max(bounds.width, bounds.height).toFloat()
        val centerX = (bounds.left + bounds.right) / 2f
        val centerY = (bounds.top + bounds.bottom) / 2f
        // Draw the whole source to preserve antialiasing and soft shadows outside the solid bounds.
        drawImage(image,
            dstOffset = IntOffset((size.width / 2f - centerX * scale).roundToInt(),
                (size.height / 2f - centerY * scale).roundToInt()),
            dstSize = IntSize((1254 * scale).roundToInt().coerceAtLeast(1),
                (1254 * scale).roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.High)
    }
}
