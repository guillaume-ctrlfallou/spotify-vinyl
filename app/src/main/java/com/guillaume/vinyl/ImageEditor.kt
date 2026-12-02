package com.guillaume.vinyl

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pinch to zoom, drag to move, slider to darken. The frame has the phone's shape, so what you see is what the wallpaper shows. */
@Composable
fun ImageEditor(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val bmp = remember { IdleImage.load(ctx) }
    if (bmp == null) { onClose(); return }
    val img = remember { bmp.asImageBitmap() }
    val screen = remember { (ctx as Activity).windowManager.maximumWindowMetrics.bounds }
    var crop by remember { mutableStateOf(IdleImage.crop(ctx)) }
    val rect = remember { android.graphics.RectF() }
    androidx.activity.compose.BackHandler(onBack = onClose)

    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0B10)).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Pince pour zoomer, glisse pour déplacer", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier.fillMaxHeight()
                    .aspectRatio(screen.width().toFloat() / screen.height(), matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val w = size.width.toFloat(); val h = size.height.toFloat()
                            val next = crop.copy(zoom = crop.zoom * zoom, ox = crop.ox + pan.x / w, oy = crop.oy + pan.y / h)
                            crop = IdleImage.place(img.width, img.height, w, h, next, rect)
                        }
                    }
            ) {
                IdleImage.place(img.width, img.height, size.width, size.height, crop, rect)
                drawImage(img, dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
                    dstSize = IntSize(rect.width().toInt(), rect.height().toInt()))
                drawRect(Color.Black.copy(alpha = crop.dim))
            }
        }
        Text("Assombrir", color = Color.White, fontSize = 14.sp)
        Slider(value = crop.dim, onValueChange = { crop = crop.copy(dim = it) }, valueRange = 0f..0.8f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { crop = IdleImage.Crop() }, Modifier.weight(1f)) { Text("Réinitialiser") }
            OutlinedButton(onClick = onClose, Modifier.weight(1f)) { Text("Annuler") }
            Button(onClick = { IdleImage.setCrop(ctx, crop); onClose() }, Modifier.weight(1f)) { Text("OK") }
        }
    }
}
