package com.sitecheck.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import java.io.File

@Composable
fun SignaturePad(
    onEnregistrer: (File) -> Unit,
    nouveauFichier: () -> File,
    modifier: Modifier = Modifier
) {
    // Chaque trait est une liste de points
    val traits = remember { mutableStateListOf<SnapshotStateList<Offset>>() }
    var largeur by remember { mutableStateOf(0) }
    var hauteur by remember { mutableStateOf(0) }

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(Color.White)
                .border(1.dp, Color.Gray)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { debut -> traits.add(mutableStateListOf(debut)) },
                        onDrag = { change, _ ->
                            traits.lastOrNull()?.add(change.position)
                        }
                    )
                }
        ) {
            largeur = size.width.toInt()
            hauteur = size.height.toInt()
            traits.forEach { points ->
                val chemin = Path()
                points.forEachIndexed { i, p -> if (i == 0) chemin.moveTo(p.x, p.y) else chemin.lineTo(p.x, p.y) }
                drawPath(chemin, Color.Black, style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { traits.clear() }) { Text("Effacer") }
            Button(
                onClick = {
                    if (traits.isNotEmpty() && largeur > 0 && hauteur > 0) {
                        val bitmap = Bitmap.createBitmap(largeur, hauteur, Bitmap.Config.ARGB_8888)
                        val toile = AndroidCanvas(bitmap)
                        toile.drawColor(AndroidColor.WHITE)
                        val peinture = Paint().apply {
                            color = AndroidColor.BLACK
                            strokeWidth = 4f
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            isAntiAlias = true
                        }
                        traits.forEach { points ->
                            val p = AndroidPath()
                            points.forEachIndexed { i, o -> if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
                            toile.drawPath(p, peinture)
                        }
                        val fichier = nouveauFichier()
                        fichier.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        onEnregistrer(fichier)
                    }
                },
                enabled = traits.isNotEmpty()
            ) { Text("Enregistrer la signature") }
        }
    }
}