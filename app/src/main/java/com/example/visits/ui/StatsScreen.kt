package com.example.visits.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.visits.data.Visit
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.KpiSummaryCard
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.ui.theme.SuccessContainer
import com.example.visits.ui.theme.SuccessGreen
import com.example.visits.util.DateUtils
import com.example.visits.util.ReportExporter
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    visits: List<Visit>,
    churchName: String,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by rememberSaveable { mutableStateOf("Todos") }

    val categories = remember(visits) {
        val distinct = visits.map { it.serviceName }.distinct().take(6)
        listOf("Todos") + distinct
    }

    val filteredVisits = remember(visits, selectedCategory) {
        if (selectedCategory == "Todos") {
            visits
        } else {
            visits.filter { it.serviceName.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val totalMembers = filteredVisits.sumOf { it.totalMembers }
    val totalNewVisitors = filteredVisits.sumOf { it.totalNewVisitors }
    val totalAdults = filteredVisits.sumOf { it.totalAdults }
    val totalChildren = filteredVisits.sumOf { it.totalChildren }
    val totalAttendance = totalMembers + totalNewVisitors
    val avgAttendance = if (filteredVisits.isNotEmpty()) totalAttendance / filteredVisits.size else 0

    // Comparación mensual justa basada en el PROMEDIO por servicio de cada mes
    val nowCal = Calendar.getInstance()
    val currentMonth = nowCal.get(Calendar.MONTH)
    val currentYear = nowCal.get(Calendar.YEAR)

    val prevCal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
    val lastMonth = prevCal.get(Calendar.MONTH)
    val lastMonthYear = prevCal.get(Calendar.YEAR)

    val currentMonthVisits = remember(filteredVisits, currentMonth, currentYear) {
        filteredVisits.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.date }
            c.get(Calendar.MONTH) == currentMonth && c.get(Calendar.YEAR) == currentYear
        }
    }
    val lastMonthVisits = remember(filteredVisits, lastMonth, lastMonthYear) {
        filteredVisits.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.date }
            c.get(Calendar.MONTH) == lastMonth && c.get(Calendar.YEAR) == lastMonthYear
        }
    }

    val currentMonthAvg = if (currentMonthVisits.isNotEmpty()) {
        currentMonthVisits.sumOf { it.totalAttendance }.toFloat() / currentMonthVisits.size
    } else 0f

    val lastMonthAvg = if (lastMonthVisits.isNotEmpty()) {
        lastMonthVisits.sumOf { it.totalAttendance }.toFloat() / lastMonthVisits.size
    } else 0f

    val growthPercent: Int? = when {
        lastMonthAvg > 0f && currentMonthVisits.isNotEmpty() ->
            (((currentMonthAvg - lastMonthAvg) / lastMonthAvg) * 100f).roundToInt()
        else -> null
    }

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = "Análisis y Crecimiento",
                subtitle = churchName,
                showLogo = onBack == null,
                onBack = onBack,
                actions = {
                    if (filteredVisits.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    ReportExporter.exportVisitsPdf(context, churchName, filteredVisits)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.DocumentText,
                                contentDescription = "Exportar PDF"
                            )
                        }
                        IconButton(
                            onClick = {
                                shareTextSummary(
                                    context = context,
                                    churchName = churchName,
                                    visits = filteredVisits,
                                    total = totalAttendance,
                                    avg = avgAttendance
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Compartir resumen"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (visits.isEmpty()) {
            EmptyStateCard(
                icon = AppIcons.Analytics,
                title = "Sin estadísticas disponibles todavía",
                subtitle = "En cuanto registres servicios y asistencias podrás visualizar tendencias, promedios y crecimiento mensual.",
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (categories.size > 2) {
                item(key = "category_filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            item(key = "growth_banner") {
                val isPositive = (growthPercent ?: 0) >= 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Variación de promedio mensual",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when {
                                    growthPercent == null -> "Mes base en curso"
                                    growthPercent >= 0 -> "+$growthPercent%"
                                    else -> "$growthPercent%"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    growthPercent == null -> MaterialTheme.colorScheme.primary
                                    isPositive -> SuccessGreen
                                    else -> MaterialTheme.colorScheme.error
                                }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Promedio este mes: ${currentMonthAvg.roundToInt()} (${currentMonthVisits.size} serv.) • Mes anterior: ${lastMonthAvg.roundToInt()} (${lastMonthVisits.size} serv.)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (growthPercent != null) {
                            Surface(
                                shape = CircleShape,
                                color = if (isPositive) SuccessContainer else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPositive) {
                                            Icons.Default.KeyboardArrowUp
                                        } else {
                                            Icons.Default.KeyboardArrowDown
                                        },
                                        contentDescription = null,
                                        tint = if (isPositive) SuccessGreen else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiSummaryCard(
                            label = "Promedio / Servicio",
                            value = "$avgAttendance",
                            subtitle = "${filteredVisits.size} servicios evaluados",
                            icon = AppIcons.Analytics,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            label = "Nuevas Visitas",
                            value = "$totalNewVisitors",
                            subtitle = "Personas nuevas recibidas",
                            icon = AppIcons.PersonAdd,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (filteredVisits.isNotEmpty()) {
                item(key = "trend_chart_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Tendencia Reciente",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Últimos ${filteredVisits.take(8).size} servicios registrados",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LegendDot(color = MaterialTheme.colorScheme.primary, label = "Miembros")
                                    LegendDot(color = MaterialTheme.colorScheme.tertiary, label = "Nuevos")
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            StackedAttendanceBarChart(recentVisits = filteredVisits.take(8).reversed())
                        }
                    }
                }
            }

            if (totalAttendance > 0) {
                item(key = "composition_card") {
                    val memberRatio = totalMembers.toFloat() / totalAttendance.toFloat()
                    val adultRatio = totalAdults.toFloat() / totalAttendance.toFloat()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Composición de Asistencia",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            ProportionRow(
                                leftLabel = "Miembros ($totalMembers)",
                                rightLabel = "Nuevos ($totalNewVisitors)",
                                progress = memberRatio,
                                trackColor = MaterialTheme.colorScheme.tertiaryContainer,
                                barColor = MaterialTheme.colorScheme.primary
                            )

                            ProportionRow(
                                leftLabel = "Adultos ($totalAdults)",
                                rightLabel = "Niños ($totalChildren)",
                                progress = adultRatio,
                                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                barColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            item(key = "history_title") {
                Text(
                    text = "Detalle por Servicio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(filteredVisits, key = { it.id }) { visit ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = visit.serviceName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateUtils.formatFriendlyDate(visit.date)}  •  ${visit.totalMembers} M / ${visit.totalNewVisitors} N",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "${visit.totalAttendance}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StackedAttendanceBarChart(recentVisits: List<Visit>) {
    val maxAttendance = (recentVisits.maxOfOrNull { it.totalAttendance } ?: 1).coerceAtLeast(1)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            recentVisits.forEach { visit ->
                val totalFraction = (visit.totalAttendance.toFloat() / maxAttendance.toFloat()).coerceIn(0.08f, 1f)
                val newRatio = if (visit.totalAttendance > 0) {
                    visit.totalNewVisitors.toFloat() / visit.totalAttendance.toFloat()
                } else 0f

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "${visit.totalAttendance}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .fillMaxHeight(totalFraction * 0.78f)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    ) {
                        if (newRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(newRatio.coerceAtLeast(0.01f))
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                        }
                        if (1f - newRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight((1f - newRatio).coerceAtLeast(0.01f))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = DateUtils.formatCompactDate(visit.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProportionRow(
    leftLabel: String,
    rightLabel: String,
    progress: Float,
    trackColor: Color,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = leftLabel, style = MaterialTheme.typography.labelMedium)
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = trackColor
        )
    }
}

private fun shareTextSummary(
    context: Context,
    churchName: String,
    visits: List<Visit>,
    total: Int,
    avg: Int
) {
    val sb = StringBuilder()
    sb.append("📊 *REPORTE DE ASISTENCIA — ${churchName.uppercase()}*\n\n")
    sb.append("• Servicios incluidos: ${visits.size}\n")
    sb.append("• Promedio por servicio: $avg\n")
    sb.append("• Asistencia acumulada: $total\n\n")
    sb.append("*Últimos servicios:*\n")
    visits.take(10).forEach { visit ->
        sb.append(
            "• ${DateUtils.formatShortDate(visit.date)} — ${visit.serviceName}: ${visit.totalAttendance} (${visit.totalMembers} M / ${visit.totalNewVisitors} N)\n"
        )
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Compartir resumen:"))
}
