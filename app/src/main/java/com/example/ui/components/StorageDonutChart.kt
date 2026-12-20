package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FileCategory
import com.example.data.model.StorageBreakdown
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.categoryColor
import com.example.ui.theme.categoryLabel
import com.example.ui.theme.formatFileSize
import com.example.ui.theme.localizeDigits

data class BreakdownSlice(
    val category: FileCategory,
    val bytes: Long,
    val count: Int,
    val color: Color
)

@Composable
fun StorageDonutChart(
    breakdown: StorageBreakdown,
    onCategoryClick: (FileCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current

    val slices = listOf(
        BreakdownSlice(FileCategory.IMAGES, breakdown.imagesBytes, breakdown.categoryCounts[FileCategory.IMAGES] ?: 0, categoryColor(FileCategory.IMAGES)),
        BreakdownSlice(FileCategory.VIDEOS, breakdown.videosBytes, breakdown.categoryCounts[FileCategory.VIDEOS] ?: 0, categoryColor(FileCategory.VIDEOS)),
        BreakdownSlice(FileCategory.AUDIO, breakdown.audioBytes, breakdown.categoryCounts[FileCategory.AUDIO] ?: 0, categoryColor(FileCategory.AUDIO)),
        BreakdownSlice(FileCategory.DOCUMENTS, breakdown.documentsBytes, breakdown.categoryCounts[FileCategory.DOCUMENTS] ?: 0, categoryColor(FileCategory.DOCUMENTS)),
        BreakdownSlice(FileCategory.PDF, breakdown.pdfBytes, breakdown.categoryCounts[FileCategory.PDF] ?: 0, categoryColor(FileCategory.PDF)),
        BreakdownSlice(FileCategory.ARCHIVES, breakdown.archivesBytes, breakdown.categoryCounts[FileCategory.ARCHIVES] ?: 0, categoryColor(FileCategory.ARCHIVES)),
        BreakdownSlice(FileCategory.APKS, breakdown.apksBytes, breakdown.categoryCounts[FileCategory.APKS] ?: 0, categoryColor(FileCategory.APKS)),
        BreakdownSlice(FileCategory.OTHER, breakdown.otherBytes, breakdown.categoryCounts[FileCategory.OTHER] ?: 0, categoryColor(FileCategory.OTHER))
    )

    val categorizedTotal = slices.sumOf { it.bytes }.coerceAtLeast(1L)
    val usedRatio = if (breakdown.totalBytes > 0L) {
        (breakdown.usedBytes.toFloat() / breakdown.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedUsed by animateFloatAsState(
        targetValue = usedRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "donut_used"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val strokeWidth = 24.dp.toPx()
                val diameter = minOf(this.size.width, this.size.height) - strokeWidth
                val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Background track
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )

                // Proportional category arcs scaled to animated used ratio
                var startAngle = -90f
                val maxSweep = 360f * animatedUsed.coerceAtLeast(if (slices.any { it.bytes > 0 }) 0.08f else 0f)
                slices.filter { it.bytes > 0L }.forEach { slice ->
                    val fraction = slice.bytes.toFloat() / categorizedTotal.toFloat()
                    val sweep = (fraction * maxSweep).coerceAtLeast(3f)
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 1.5f).coerceAtLeast(1.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val pct = (usedRatio * 100f).toInt()
                Text(
                    text = "${localizeDigits(pct.toString(), isFa)}%",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.usedOf(
                        formatFileSize(breakdown.usedBytes, isFa),
                        formatFileSize(breakdown.totalBytes, isFa)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Summary chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StorageStatPill(
                label = strings.totalCapacity,
                value = formatFileSize(breakdown.totalBytes, isFa),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StorageStatPill(
                label = strings.usedSpaceLabel,
                value = formatFileSize(breakdown.usedBytes, isFa),
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
            StorageStatPill(
                label = strings.freeSpaceLabel,
                value = formatFileSize(breakdown.freeBytes, isFa),
                color = Color(0xFF10B981),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = strings.tapCategoryHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Interactive category bars
        slices.forEach { slice ->
            val share = if (categorizedTotal > 0L) (slice.bytes.toFloat() / categorizedTotal.toFloat()).coerceIn(0f, 1f) else 0f
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onCategoryClick(slice.category) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(slice.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.categoryLabel(slice.category),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = strings.itemsCount(slice.count),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatFileSize(slice.bytes, isFa),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { share },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = slice.color,
                        trackColor = slice.color.copy(alpha = 0.14f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}
