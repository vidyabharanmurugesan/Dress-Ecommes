package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.atan2

enum class SalesChartMode(val label: String) {
    REVENUE("Revenue (₹)"),
    UNITS("Units Sold"),
    BY_TYPE("By Type")
}

enum class SalesBreakdownSection(val label: String) {
    TRANSACTIONS("Transaction Logs"),
    CATEGORIES("Top Categories")
}

data class SalesBreakdownTarget(
    val section: SalesBreakdownSection = SalesBreakdownSection.TRANSACTIONS,
    val dayKey: String? = null,
    val category: String? = null
)

data class DailyVolumePoint(
    val dayKey: String,
    val dayLabel: String,
    val fullDateLabel: String,
    val revenue: Long,
    val units: Long,
    val orderCount: Int
)

data class ProductTypeVolumeSlice(
    val productType: String,
    val revenue: Long,
    val unitsSold: Long,
    val orderCount: Int,
    val activeListings: Int,
    val totalStockRemaining: Long,
    val color: Color
)

@Composable
fun sellerChartPalette(): List<Color> = listOf(
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.secondary,
    MaterialTheme.colorScheme.tertiary,
    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
    MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
)

@Composable
fun SellerSalesVolumeChartsCard(
    sarees: List<SareeItem>,
    orders: List<SareeOrder>,
    onOpenBreakdown: (SalesBreakdownTarget) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var chartMode by rememberSaveable { mutableStateOf(SalesChartMode.REVENUE) }
    var selectedDayIndex by rememberSaveable { mutableIntStateOf(6) }

    val activeOrders = remember(orders) {
        orders.filter { it.resolvedStatus() != OrderStatus.CANCELLED }
    }
    val totalRevenue = remember(activeOrders) { activeOrders.sumOf { it.totalAmount } }
    val totalUnitsSold = remember(activeOrders) { activeOrders.sumOf { it.quantity } }
    val avgOrderValue = remember(activeOrders, totalRevenue) {
        if (activeOrders.isEmpty()) 0L else totalRevenue / activeOrders.size
    }

    val dailyPoints = remember(activeOrders) {
        buildLastSevenDaysVolume(activeOrders)
    }

    val palette = sellerChartPalette()

    val typeSlices = remember(sarees, activeOrders, palette) {
        buildProductTypeSlices(sarees, activeOrders, palette)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("seller_sales_volume_charts_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with total sales volume summary + breakdown action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Total Sales Volume",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = formatInr(totalRevenue),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${activeOrders.size} order(s) • $totalUnitsSold pcs sold • Avg ${formatInr(avgOrderValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "LIVE CHART",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    TextButton(
                        onClick = {
                            val defaultTarget = if (chartMode == SalesChartMode.BY_TYPE) {
                                SalesBreakdownTarget(section = SalesBreakdownSection.CATEGORIES)
                            } else {
                                SalesBreakdownTarget(section = SalesBreakdownSection.TRANSACTIONS)
                            }
                            onOpenBreakdown(defaultTarget)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("seller_chart_breakdown_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Insights,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Breakdown", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Chart mode segmented switch
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seller_sales_chart_mode_toggle")
            ) {
                SalesChartMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = chartMode == mode,
                        onClick = { chartMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = SalesChartMode.entries.size
                        ),
                        label = {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            when (chartMode) {
                SalesChartMode.REVENUE, SalesChartMode.UNITS -> {
                    val isUnits = chartMode == SalesChartMode.UNITS
                    val maxValue = dailyPoints.maxOfOrNull {
                        if (isUnits) it.units else it.revenue
                    }?.coerceAtLeast(1L) ?: 1L
                    val safeSelectedIdx = selectedDayIndex.coerceIn(0, dailyPoints.lastIndex)
                    val selectedPoint = dailyPoints[safeSelectedIdx]

                    // Interactive selected day callout (tap to open that day's transaction logs)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                onOpenBreakdown(
                                    SalesBreakdownTarget(
                                        section = SalesBreakdownSection.TRANSACTIONS,
                                        dayKey = selectedPoint.dayKey
                                    )
                                )
                            }
                            .testTag("seller_selected_day_callout")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = selectedPoint.fullDateLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isUnits) {
                                        "${selectedPoint.units} sarees sold (${selectedPoint.orderCount} orders)"
                                    } else {
                                        "${formatInr(selectedPoint.revenue)} • ${selectedPoint.units} pcs (${selectedPoint.orderCount} orders)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "View Logs",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // 7-day animated Canvas Bar Chart (tapping a bar opens its transaction log)
                    DailySalesBarChart(
                        points = dailyPoints,
                        maxValue = maxValue,
                        isUnits = isUnits,
                        selectedIndex = safeSelectedIdx,
                        onSelectDay = { selectedDayIndex = it },
                        onInspectDay = { point ->
                            onOpenBreakdown(
                                SalesBreakdownTarget(
                                    section = SalesBreakdownSection.TRANSACTIONS,
                                    dayKey = point.dayKey
                                )
                            )
                        }
                    )

                    Text(
                        text = "Tap any bar above or the day summary card to inspect specific transaction logs.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (activeOrders.isEmpty()) {
                        Text(
                            text = "No buyer orders yet. Once orders arrive in real time, daily revenue and unit bars populate automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SalesChartMode.BY_TYPE -> {
                    ProductTypeVolumeDonutSection(
                        slices = typeSlices,
                        totalRevenue = totalRevenue,
                        onInspectCategory = { category ->
                            onOpenBreakdown(
                                SalesBreakdownTarget(
                                    section = SalesBreakdownSection.CATEGORIES,
                                    category = category
                                )
                            )
                        },
                        onViewAllCategories = {
                            onOpenBreakdown(
                                SalesBreakdownTarget(
                                    section = SalesBreakdownSection.CATEGORIES
                                )
                            )
                        }
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val target = when (chartMode) {
                        SalesChartMode.BY_TYPE -> SalesBreakdownTarget(
                            section = SalesBreakdownSection.CATEGORIES
                        )
                        SalesChartMode.REVENUE, SalesChartMode.UNITS -> SalesBreakdownTarget(
                            section = SalesBreakdownSection.TRANSACTIONS
                        )
                    }
                    onOpenBreakdown(target)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("seller_open_detailed_breakdown_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (chartMode == SalesChartMode.BY_TYPE) {
                        "Open Top-Performing Categories & Logs"
                    } else {
                        "Open Full Transaction Logs & Categories"
                    }
                )
            }
        }
    }
}

@Composable
private fun DailySalesBarChart(
    points: List<DailyVolumePoint>,
    maxValue: Long,
    isUnits: Boolean,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    onInspectDay: (DailyVolumePoint) -> Unit
) {
    val barColorPrimary = MaterialTheme.colorScheme.primary
    val barColorSecondary = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "bar_chart_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((tapOffset.x / size.width.toFloat()) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectDay(idx)
                            onInspectDay(points[idx])
                        }
                    }
                }
                .testTag("seller_daily_bar_chart_canvas")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val chartHeight = size.height
                val chartWidth = size.width
                val barCount = points.size.coerceAtLeast(1)
                val slotWidth = chartWidth / barCount
                val barWidth = (slotWidth * 0.48f).coerceIn(14.dp.toPx(), 34.dp.toPx())
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                // Horizontal reference grid lines (top, mid, baseline)
                listOf(0.15f, 0.55f, 0.96f).forEach { yFraction ->
                    val y = chartHeight * yFraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (yFraction < 0.9f) dashEffect else null
                    )
                }

                val drawableHeight = chartHeight * 0.84f
                val baselineY = chartHeight * 0.96f

                points.forEachIndexed { index, point ->
                    val value = if (isUnits) point.units else point.revenue
                    val ratio = if (maxValue <= 0L) 0f else (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
                    val barHeight = if (value > 0L) {
                        (drawableHeight * ratio * animatedProgress).coerceAtLeast(10.dp.toPx())
                    } else {
                        6.dp.toPx()
                    }
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    val top = baselineY - barHeight
                    val cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                    // Subtle background track
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.45f),
                        topLeft = Offset(left, chartHeight * 0.12f),
                        size = Size(barWidth, baselineY - chartHeight * 0.12f),
                        cornerRadius = cornerRadius
                    )

                    val isSelected = index == selectedIndex
                    val activeBrush = if (value > 0L) {
                        Brush.verticalGradient(
                            colors = if (isSelected) {
                                listOf(barColorSecondary, barColorPrimary)
                            } else {
                                listOf(barColorPrimary.copy(alpha = 0.88f), barColorPrimary.copy(alpha = 0.55f))
                            }
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                gridColor.copy(alpha = 0.5f),
                                gridColor.copy(alpha = 0.5f)
                            )
                        )
                    }

                    drawRoundRect(
                        brush = activeBrush,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )
                }
            }
        }

        // Day selector labels aligned with bars (48.dp touch target height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, point ->
                val isSelected = index == selectedIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (isSelected) {
                                onInspectDay(point)
                            } else {
                                onSelectDay(index)
                            }
                        }
                        .padding(vertical = 8.dp)
                        .testTag("seller_chart_day_${point.dayKey}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = point.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        val shortMetric = if (isUnits) {
                            "${point.units}"
                        } else {
                            compactInr(point.revenue)
                        }
                        Text(
                            text = shortMetric,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductTypeVolumeDonutSection(
    slices: List<ProductTypeVolumeSlice>,
    totalRevenue: Long,
    onInspectCategory: (String) -> Unit,
    onViewAllCategories: () -> Unit
) {
    if (slices.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DonutLarge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Add saree listings or receive buyer orders to view sales & inventory share by Product Type.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val useRevenueMetric = totalRevenue > 0L
    val totalValue = remember(slices, useRevenueMetric) {
        if (useRevenueMetric) {
            slices.sumOf { it.revenue }.coerceAtLeast(1L)
        } else {
            slices.sumOf { it.activeListings.toLong() }.coerceAtLeast(1L)
        }
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val animatedSweep by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Interactive Donut Chart (tap any arc slice to inspect that category)
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .pointerInput(slices, useRevenueMetric, totalValue) {
                        detectTapGestures { tapOffset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = (tapOffset.x - cx).toDouble()
                            val dy = (tapOffset.y - cy).toDouble()
                            val rawDeg = Math.toDegrees(atan2(dy, dx)).toFloat()
                            val clockwiseFromTop = ((rawDeg + 90f) % 360f + 360f) % 360f

                            var cursor = 0f
                            var matchedCategory: String? = null
                            for (slice in slices) {
                                val sliceValue = if (useRevenueMetric) {
                                    slice.revenue
                                } else {
                                    slice.activeListings.toLong()
                                }
                                if (sliceValue > 0L) {
                                    val sweep = (sliceValue.toFloat() / totalValue.toFloat()) * 360f
                                    if (clockwiseFromTop >= cursor && clockwiseFromTop <= cursor + sweep) {
                                        matchedCategory = slice.productType
                                        break
                                    }
                                    cursor += sweep
                                }
                            }
                            if (matchedCategory != null) {
                                onInspectCategory(matchedCategory)
                            } else {
                                onViewAllCategories()
                            }
                        }
                    }
                    .testTag("seller_category_donut_chart"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    var startAngle = -90f
                    slices.forEach { slice ->
                        val sliceValue = if (useRevenueMetric) slice.revenue else slice.activeListings.toLong()
                        if (sliceValue > 0L) {
                            val rawSweep = (sliceValue.toFloat() / totalValue.toFloat()) * 360f
                            val sweep = (rawSweep * animatedSweep - 3f).coerceAtLeast(4f)
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += rawSweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (useRevenueMetric) "Sales Mix" else "Catalog Mix",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${slices.size} Types",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Clickable Legend column (tapping a category drills into Top Categories breakdown)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                slices.take(4).forEach { slice ->
                    val metricValue = if (useRevenueMetric) slice.revenue else slice.activeListings.toLong()
                    val pct = ((metricValue * 100.0) / totalValue.toDouble()).toInt().coerceIn(0, 100)
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onInspectCategory(slice.productType) }
                            .testTag("seller_donut_legend_${slice.productType.lowercase().replace(' ', '_')}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Text(
                                    text = slice.productType,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (useRevenueMetric) {
                                        "${compactInr(slice.revenue)} ($pct%)"
                                    } else {
                                        "${slice.activeListings} live ($pct%)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Inspect ${slice.productType}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                if (slices.size > 4) {
                    TextButton(
                        onClick = onViewAllCategories,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_donut_more_categories")
                    ) {
                        Text("View all ${slices.size} categories")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = if (useRevenueMetric) {
                "Tap any donut slice or category row to view top-performing categories and transaction logs."
            } else {
                "Tap any slice or category row to inspect category performance and orders."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun buildLastSevenDaysVolume(orders: List<SareeOrder>): List<DailyVolumePoint> {
    val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val shortDayFmt = SimpleDateFormat("EEE", Locale.US)
    val fullDateFmt = SimpleDateFormat("EEE, dd MMM", Locale.US)

    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    val buckets = mutableListOf<Triple<String, String, String>>()
    // Oldest (6 days ago) to Today
    cal.add(Calendar.DAY_OF_YEAR, -6)
    repeat(7) { idx ->
        val date = cal.time
        val key = dayKeyFmt.format(date)
        val label = if (idx == 6) "Today" else shortDayFmt.format(date)
        val fullLabel = if (idx == 6) "Today (${fullDateFmt.format(date)})" else fullDateFmt.format(date)
        buckets += Triple(key, label, fullLabel)
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }

    val todayKey = buckets.last().first
    val ordersByDay = orders.groupBy { order ->
        resolveOrderDayKey(order, todayKey)
    }

    return buckets.map { (key, label, fullLabel) ->
        val dayOrders = ordersByDay[key].orEmpty()
        DailyVolumePoint(
            dayKey = key,
            dayLabel = label,
            fullDateLabel = fullLabel,
            revenue = dayOrders.sumOf { it.totalAmount },
            units = dayOrders.sumOf { it.quantity },
            orderCount = dayOrders.size
        )
    }
}

fun resolveOrderDayKey(
    order: SareeOrder,
    fallbackTodayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
): String {
    val date = (order.createdAt ?: order.updatedAt)?.toDate()
    return if (date != null) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
    } else {
        fallbackTodayKey
    }
}

fun buildProductTypeSlices(
    sarees: List<SareeItem>,
    activeOrders: List<SareeOrder>,
    palette: List<Color>
): List<ProductTypeVolumeSlice> {
    val sareeById = sarees.associateBy { it.id }
    val allListingsByType = sarees.groupBy { it.resolvedProductType() }
    val activeListingsByType = sarees
        .filter { it.published }
        .groupBy { it.resolvedProductType() }

    val ordersByType = activeOrders.groupBy { order ->
        sareeById[order.sareeId]?.resolvedProductType() ?: "Direct Saree"
    }

    val allTypes = (activeListingsByType.keys + ordersByType.keys).distinct()
    return allTypes
        .map { type ->
            val typeOrders = ordersByType[type].orEmpty()
            val activeListings = activeListingsByType[type].orEmpty()
            val totalStock = allListingsByType[type].orEmpty().sumOf { it.stockCount }
            Triple(
                type,
                Triple(
                    typeOrders.sumOf { it.totalAmount },
                    typeOrders.sumOf { it.quantity },
                    typeOrders.size
                ),
                activeListings.size to totalStock
            )
        }
        .filter { (_, sales, listingInfo) -> sales.first > 0L || sales.third > 0 || listingInfo.first > 0 }
        .sortedWith(
            compareByDescending<Triple<String, Triple<Long, Long, Int>, Pair<Int, Long>>> { it.second.first }
                .thenByDescending { it.second.second }
                .thenByDescending { it.third.first }
                .thenBy { it.first }
        )
        .mapIndexed { index, (type, sales, listingInfo) ->
            ProductTypeVolumeSlice(
                productType = type,
                revenue = sales.first,
                unitsSold = sales.second,
                orderCount = sales.third,
                activeListings = listingInfo.first,
                totalStockRemaining = listingInfo.second,
                color = palette[index % palette.size]
            )
        }
}

fun compactInr(amount: Long): String = when {
    amount <= 0L -> "₹0"
    amount >= 100_000L -> String.format(Locale.US, "₹%.1fL", amount / 100_000.0)
    amount >= 1_000L -> String.format(Locale.US, "₹%.1fk", amount / 1_000.0)
    else -> "₹$amount"
}
