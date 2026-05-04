package com.obey.lab_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.obey.lab_2.data.AppDatabase
import com.obey.lab_2.data.ShapeDao
import com.obey.lab_2.data.ShapeEntity
import com.obey.lab_2.ui.theme.Lab_2Theme
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class ShapeType { LINE, RECTANGLE, CIRCLE, POLYGON }

// Colour assigned per shape type for a vibrant canvas
private val shapeColors = mapOf(
    ShapeType.LINE      to Color(0xFF22D3EE), // neon cyan
    ShapeType.RECTANGLE to Color(0xFF7C3AED), // electric violet
    ShapeType.CIRCLE    to Color(0xFFF59E0B), // amber
    ShapeType.POLYGON   to Color(0xFF10B981), // emerald
)

class MainActivity : ComponentActivity() {
    private lateinit var shapeDao: ShapeDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.getDatabase(this)
        shapeDao = db.shapeDao()

        enableEdgeToEdge()
        setContent {
            Lab_2Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ShapeLabApp(shapeDao, Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun ShapeLabApp(shapeDao: ShapeDao, modifier: Modifier = Modifier) {
    val shapes by shapeDao.getAllShapes().collectAsStateWithLifecycle(initialValue = emptyList())
    var currentShapeType by remember { mutableStateOf(ShapeType.LINE) }
    var startOffset by remember { mutableStateOf(Offset.Unspecified) }
    var endOffset   by remember { mutableStateOf(Offset.Unspecified) }
    var polygonPoints by remember { mutableStateOf(listOf<Offset>()) }

    val scope = rememberCoroutineScope()
    val activeColor = shapeColors[currentShapeType] ?: Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D1117))
    ) {

        // ── Header ──────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF7C3AED), Color(0xFF22D3EE))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = "Shape Lab",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Draw · Save · Explore",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    letterSpacing = 2.sp
                )
            }
        }

        // ── Tool Bar ─────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF161B22))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShapeType.entries.forEach { type ->
                val selected = currentShapeType == type
                val typeColor = shapeColors[type] ?: Color.Gray
                Button(
                    onClick = {
                        currentShapeType = type
                        polygonPoints = emptyList()
                    },
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) typeColor else Color(0xFF21262D),
                        contentColor   = if (selected) Color(0xFF0D1117) else typeColor
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (selected) 8.dp else 0.dp
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = type.name,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            // Clear button
            IconButton(
                onClick = { scope.launch { shapeDao.deleteAll() } },
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF21262D), CircleShape)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Clear All",
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // ── Active shape indicator ────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF161B22))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(activeColor, CircleShape)
            )
            Text(
                text = "Active: ${currentShapeType.name}",
                color = activeColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }

        // ── Canvas ───────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
                .border(1.dp, activeColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .background(Color(0xFF0F1623), RoundedCornerShape(16.dp))
                .pointerInput(currentShapeType) {
                    if (currentShapeType == ShapeType.POLYGON) {
                        detectTapGestures { offset ->
                            polygonPoints = polygonPoints + offset
                        }
                    } else {
                        detectDragGestures(
                            onDragStart = { offset -> startOffset = offset },
                            onDragEnd = {
                                val finalStart = startOffset
                                val finalEnd   = endOffset
                                if (finalStart != Offset.Unspecified && finalEnd != Offset.Unspecified) {
                                    scope.launch {
                                        shapeDao.insertShape(
                                            ShapeEntity(
                                                type  = currentShapeType.name,
                                                x1    = finalStart.x,
                                                y1    = finalStart.y,
                                                x2    = finalEnd.x,
                                                y2    = finalEnd.y,
                                                color = (shapeColors[currentShapeType] ?: Color.White).toArgb()
                                            )
                                        )
                                    }
                                }
                                startOffset = Offset.Unspecified
                                endOffset   = Offset.Unspecified
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                endOffset = change.position
                            }
                        )
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle grid
                val gridColor = Color(0xFF1E293B)
                val step = 40f
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }

                // Saved shapes
                shapes.forEach { entity -> drawShapeEntity(entity) }

                // Live preview
                if (startOffset != Offset.Unspecified && endOffset != Offset.Unspecified) {
                    drawPreviewShape(currentShapeType, startOffset, endOffset, activeColor)
                }

                // Active polygon
                if (polygonPoints.isNotEmpty()) {
                    drawPolygon(polygonPoints, activeColor)
                    // Draw dot at each vertex
                    polygonPoints.forEach { pt ->
                        drawCircle(activeColor, 6f, pt)
                    }
                }
            }

            // Polygon hint
            if (currentShapeType == ShapeType.POLYGON) {
                Text(
                    text = if (polygonPoints.isEmpty()) "Tap to add points" else "${polygonPoints.size} points",
                    color = activeColor.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
            }

            // Finish Polygon button
            if (currentShapeType == ShapeType.POLYGON && polygonPoints.size >= 3) {
                Button(
                    onClick = {
                        val pointsToSave = polygonPoints
                        scope.launch {
                            val pointsStr = pointsToSave.joinToString(";") { "${it.x},${it.y}" }
                            shapeDao.insertShape(
                                ShapeEntity(
                                    type      = ShapeType.POLYGON.name,
                                    x1        = pointsToSave[0].x,
                                    y1        = pointsToSave[0].y,
                                    color     = activeColor.toArgb(),
                                    extraData = pointsStr
                                )
                            )
                        }
                        polygonPoints = emptyList()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = activeColor)
                ) {
                    Text("Finish Polygon", color = Color(0xFF0D1117), fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Saved Shapes Panel ────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF161B22))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Shapes",
                    color = Color(0xFFE6EDF3),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF7C3AED).copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "${shapes.size}",
                        color = Color(0xFFBB86FC),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF21262D))

            LazyColumn(modifier = Modifier.height(140.dp)) {
                if (shapes.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No shapes yet — start drawing!",
                                color = Color(0xFF8B949E),
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(shapes) { shape ->
                        val chipColor = shapeColors[
                            runCatching { ShapeType.valueOf(shape.type) }.getOrDefault(ShapeType.LINE)
                        ] ?: Color.Gray

                        ListItem(
                            headlineContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(chipColor, CircleShape)
                                    )
                                    Text(
                                        text = shape.type,
                                        color = chipColor,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "#${shape.id}",
                                        color = Color(0xFF8B949E),
                                        fontSize = 12.sp
                                    )
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = { scope.launch { shapeDao.deleteShape(shape) } }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = Color(0xFF8B949E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        HorizontalDivider(color = Color(0xFF21262D).copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

// ── Drawing Helpers ──────────────────────────────────────────────────────────

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShapeEntity(entity: ShapeEntity) {
    val color = Color(entity.color)
    when (entity.type) {
        "LINE" -> drawLine(color, Offset(entity.x1, entity.y1), Offset(entity.x2, entity.y2), strokeWidth = 4f)
        "RECTANGLE" -> {
            val left = minOf(entity.x1, entity.x2)
            val top  = minOf(entity.y1, entity.y2)
            val sz   = Size(abs(entity.x1 - entity.x2), abs(entity.y1 - entity.y2))
            drawRect(color, Offset(left, top), sz, style = Stroke(4f))
        }
        "CIRCLE" -> {
            val radius = Offset(entity.x1, entity.y1).minus(Offset(entity.x2, entity.y2)).getDistance()
            drawCircle(color, radius, Offset(entity.x1, entity.y1), style = Stroke(4f))
        }
        "POLYGON" -> {
            if (entity.extraData.isNotEmpty()) {
                val points = try {
                    entity.extraData.split(";").filter { it.contains(",") }.map {
                        val c = it.split(",")
                        Offset(c[0].toFloat(), c[1].toFloat())
                    }
                } catch (e: Exception) { emptyList() }
                drawPolygon(points, color)
            }
        }
        else -> {}
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPreviewShape(
    type: ShapeType, start: Offset, end: Offset, color: Color
) {
    val dashed = color.copy(alpha = 0.6f)
    when (type) {
        ShapeType.LINE -> drawLine(dashed, start, end, strokeWidth = 4f)
        ShapeType.RECTANGLE -> {
            val left = minOf(start.x, end.x)
            val top  = minOf(start.y, end.y)
            val sz   = Size(abs(start.x - end.x), abs(start.y - end.y))
            drawRect(dashed, Offset(left, top), sz, style = Stroke(4f))
        }
        ShapeType.CIRCLE -> {
            val radius = start.minus(end).getDistance()
            drawCircle(dashed, radius, start, style = Stroke(4f))
        }
        else -> {}
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPolygon(points: List<Offset>, color: Color) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            if (points[i] != Offset.Unspecified) lineTo(points[i].x, points[i].y)
        }
        if (points.size > 2) close()
    }
    drawPath(path, color, style = Stroke(4f))
}
