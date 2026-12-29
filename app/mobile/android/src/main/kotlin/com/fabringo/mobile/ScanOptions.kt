package com.fabringo.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal enum class ScanMode(val label: String) { QR("Código QR"), PAPER("Cartilla física") }

@Composable
internal fun ScanSelector(mode: ScanMode, enabled: Boolean, select: (ScanMode) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(16.dp))
        .background(BlueEdge.copy(alpha = .22f)).padding(4.dp).height(IntrinsicSize.Min)) {
        ScanMode.entries.forEach { option ->
            val active = mode == option
            Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .then(if (active) Modifier.background(Gold) else Modifier)
                .selectable(selected = active, enabled = enabled, role = Role.Tab) {
                    if (!active) select(option)
                }.padding(6.dp), contentAlignment = Alignment.Center) {
                Text(option.label, color = if (active) Navy else Ice, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun ScanOptions(select: (ScanMode) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ScanMode.entries.forEach { mode ->
            OutlinedButton(
                onClick = { select(mode) }, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(10.dp), shape = RoundedCornerShape(16.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Canvas(Modifier.size(34.dp)) {
                        val u = size.width / 11
                        if (mode == ScanMode.QR) {
                            listOf(0 to 0, 7 to 0, 0 to 7).forEach { (x, y) ->
                                drawRect(Gold, Offset((x+.5f)*u, (y+.5f)*u), Size(3*u, 3*u), style = Stroke(u))
                                drawCircle(Gold, .65f*u, Offset((x+2)*u, (y+2)*u))
                            }
                            listOf(5 to 2, 5 to 5, 8 to 5, 5 to 8, 9 to 9, 7 to 7).forEach { (x,y) ->
                                drawRect(Gold, Offset(x*u, y*u), Size(1.6f*u, 1.6f*u))
                            }
                        } else {
                            drawRoundRect(Gold, Offset(u/2, 3*u), Size(10*u, 7*u), CornerRadius(u), Stroke(.8f*u))
                            drawRoundRect(Gold, Offset(3*u, u), Size(5*u, 2*u), CornerRadius(u/2))
                            drawCircle(Gold, 2*u, Offset(5.5f*u, 6.5f*u), style = Stroke(.8f*u))
                        }
                    }
                    Text(mode.label, color = Ice, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
