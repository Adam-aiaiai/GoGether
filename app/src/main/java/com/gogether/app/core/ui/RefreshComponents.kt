package com.gogether.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.Category
import com.gogether.app.core.model.Event
import androidx.compose.ui.text.style.TextOverflow

/** Page and surface primitives shared by the refreshed main destinations. */
@Composable
fun RefreshPage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).imePadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = RefreshDesign.Spacing.PageInset)
        .padding(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp), content = content)
}

@Composable
fun RefreshSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = RefreshDesign.Shapes.Card, color = RefreshDesign.Colors.Surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable
fun RefreshHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = RefreshDesign.Typography.PageTitle, color = RefreshDesign.Colors.Text)
        Text(subtitle, style = RefreshDesign.Typography.Body, color = RefreshDesign.Colors.SecondaryText)
    }
}

/** Compact context for task pages; the source event and callbacks remain owned by the feature. */
@Composable
fun RefreshEventSummary(event: Event, modifier: Modifier = Modifier, label: String = event.category.label) {
    RefreshSection(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EventCover(event, Modifier.size(64.dp), compact = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(label, style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
                Text(event.title, style = RefreshDesign.Typography.CardTitle, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(displayTime(event.startAt), style = RefreshDesign.Typography.Metadata,
                    color = RefreshDesign.Colors.SecondaryText)
            }
        }
    }
}

@Composable
fun CategoryArtworkLabel(category: Category) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        PreparedCategoryArtwork(category, Modifier.size(24.dp))
        Text(category.label, style = RefreshDesign.Typography.Metadata)
    }
}

@Composable
fun RefreshEmptyState(category: Category, title: String, description: String,
    action: @Composable (() -> Unit)? = null) {
    RefreshSection {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PreparedCategoryArtwork(category, Modifier.size(64.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(description, style = RefreshDesign.Typography.Body,
                color = RefreshDesign.Colors.SecondaryText, textAlign = TextAlign.Center)
            action?.invoke()
        }
    }
}
