package com.boardinghousefinder.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boardinghousefinder.app.ui.theme.Bhf

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFFDECEA),
        border = BorderStroke(1.dp, Color(0xFFF1B5AD)),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = Color(0xFF8A2A1F))
            if (onRetry != null) Button(onClick = onRetry) { Text("Try again") }
        }
    }
}

@Composable
fun EmptyBox(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** White card with a thin border, like the website's cards. */
@Composable
fun BhfCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.material3.Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Bhf.Line),
        content = content,
    )
}

@Composable
fun Pill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(50), color = bg) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A coloured status label: green = good, amber = waiting, red = problem. */
@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val color = when (status.uppercase()) {
        "APPROVED", "VERIFIED", "ACTIVE", "RESOLVED", "COMPLETED", "ONLINE" -> Bhf.Green
        "PENDING", "OPEN", "DRAFT" -> Bhf.Amber
        "REJECTED", "DECLINED", "CANCELLED", "SUSPENDED", "DEACTIVATED", "DISMISSED" -> Bhf.Red
        else -> Bhf.Muted
    }
    Pill(statusLabel(status), color, color.copy(alpha = 0.12f), modifier)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Bhf.Ink)
}

/** The website's top bar: brand name in blue on white, with a line underneath. */
@Composable
fun TopBar(subtitle: String? = null, trailing: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BoardingHouse Finder", color = Bhf.Blue, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                if (subtitle != null) Text(subtitle, color = Bhf.Muted, fontSize = 12.sp)
            }
            trailing()
        }
        HorizontalDivider(color = Bhf.Line)
    }
}
