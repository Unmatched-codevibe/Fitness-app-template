package com.trackmfit.app

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Ink = Color(0xFF090B0A)
private val Panel = Color(0xFF151916)
private val Green = Color(0xFFB7F34A)
private val Lime = Color(0xFF35C96F)
private val Muted = Color(0xFF9AA39B)
private val White = Color(0xFFF4F6F2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TrackMFitApp() }
    }
}

private data class Food(val name: String, val detail: String, val kcal: Int, val protein: Double, val fibre: Double, val cooked: Boolean = false)
private val foods = listOf(
    Food("Rice, milled (raw)", "Staple · per 100 g dry · IFCT 2017", 356, 7.94, 2.81),
    Food("Rice, brown (raw)", "Whole grain · per 100 g dry · IFCT 2017", 352, 9.16, 4.43),
    Food("Wheat atta", "Whole wheat flour · per 100 g · IFCT 2017", 320, 10.57, 11.36),
    Food("Bengal gram, whole", "Kala chana · per 100 g dry · IFCT 2017", 287, 18.77, 25.22),
    Food("Moong dal (dry)", "Split green gram · per 100 g dry · IFCT 2017", 327, 23.8, 9.4),
    Food("Masoor dal (dry)", "Red lentil · per 100 g dry · IFCT 2017", 322, 24.3, 10.4),
    Food("Chana dal (dry)", "Bengal gram split · per 100 g dry · IFCT 2017", 329, 21.5, 15.2),
    Food("Rajma (dry)", "Kidney beans · per 100 g dry · IFCT 2017", 298, 19.4, 17.0),
    Food("Roti (atta, no oil)", "Estimate · per 100 g cooked", 270, 9.0, 7.0, true),
    Food("Dal, cooked", "Recipe estimate · per 100 g; varies by recipe", 115, 7.0, 4.0, true),
    Food("Plain cooked rice", "Recipe estimate · per 100 g cooked", 130, 2.7, 0.4, true),
    Food("Vegetable khichdi", "Recipe estimate · per 100 g cooked", 120, 4.0, 2.5, true),
)

@Composable
private fun TrackMFitApp() {
    var page by remember { mutableStateOf("Home") }
    var reps by remember { mutableIntStateOf(0) }
    var protein by remember { mutableDoubleStateOf(0.0) }
    var fibre by remember { mutableDoubleStateOf(0.0) }
    var calories by remember { mutableIntStateOf(0) }
    var distance by remember { mutableDoubleStateOf(0.0) }
    var distanceBurn by remember { mutableDoubleStateOf(0.0) }
    var activity by remember { mutableStateOf("Run") }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var steps by remember { mutableLongStateOf(0L) }
    var connected by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val permissions = setOf(HealthPermission.getReadPermission(StepsRecord::class))
    val providerReady = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    val healthClient = remember(providerReady) { if (providerReady) HealthConnectClient.getOrCreate(context) else null }
    val healthLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        connected = granted.containsAll(permissions)
        if (connected && healthClient != null) scope.launch {
            runCatching {
                val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
                val result = healthClient.readRecords(ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(today, Instant.now())))
                steps = result.records.sumOf { it.count }
            }
        }
    }
    LaunchedEffect(running) {
        while (running) { kotlinx.coroutines.delay(1000); seconds++ }
    }
    val progress by animateFloatAsState((protein / 100.0).toFloat().coerceIn(0f, 1f), label = "protein progress")
    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Green, secondary = Lime, onBackground = White, onSurface = White)) {
        Scaffold(containerColor = Ink, bottomBar = { NavBar(page) { page = it } }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).background(Ink)) {
                when (page) {
                    "Home" -> HomePage(protein, fibre, calories, distance, steps, progress, connected, providerReady, { page = it }) {
                        if (providerReady) healthLauncher.launch(permissions)
                    }
                    "Move" -> MovePage(reps, { reps = it }, activity, { activity = it }, distance, { newDistance -> distanceBurn = (distanceBurn + (newDistance - distance) * if (activity == "Cycle") 32 else 60).coerceAtLeast(0.0); distance = newDistance }, distanceBurn.toInt() + reps, seconds, { seconds = it }, running, { running = it })
                    "Food" -> FoodPage(query, { query = it }, protein, fibre, { food, grams ->
                        protein += food.protein * grams / 100.0
                        fibre += food.fibre * grams / 100.0
                        calories += (food.kcal * grams / 100.0).toInt()
                    })
                    else -> HomePage(protein, fibre, calories, distance, steps, progress, connected, providerReady, { page = it }) { if (providerReady) healthLauncher.launch(permissions) }
                }
            }
        }
    }
}

@Composable private fun Header(kicker: String, title: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Text(kicker.uppercase(), color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(5.dp)); Text(title, color = White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable private fun HomePage(protein: Double, fibre: Double, calories: Int, distance: Double, steps: Long, progress: Float, connected: Boolean, providerReady: Boolean, open: (String) -> Unit, connect: () -> Unit) {
    Header("Track M'Fit", "Your day, moving.")
    LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            CardBox(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PROTEIN INTAKE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(8.dp)); Text("${protein.fmt()} g", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Text("of 100 g daily target", color = Muted, fontSize = 13.sp)
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                        CircularProgressIndicator(progress = { progress }, color = Green, trackColor = Color(0xFF303830), strokeWidth = 7.dp)
                        Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold, color = Green)
                    }
                }
                Spacer(Modifier.height(16.dp)); HorizontalMetric("Dietary fibre", "${fibre.fmt()} g", "Calories logged", "$calories kcal")
            }
        }
        item {
            Text("TODAY'S MOVEMENT", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 3.dp, top = 5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                SmallStat("DISTANCE", "${distance.fmt()} km", Icons.Default.DirectionsRun, Modifier.weight(1f))
                SmallStat("STEPS", if (connected) steps.toString() else "Connect", Icons.Default.DirectionsWalk, Modifier.weight(1f))
            }
        }
        item {
            CardBox(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF263423)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Sync, null, tint = Green) }
                    Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Health Connect", fontWeight = FontWeight.Bold); Text(if (!providerReady) "Health Connect isn’t available on this device" else if (connected) "Steps are connected" else "Sync steps from your health apps", color = Muted, fontSize = 12.sp) }
                    TextButton(onClick = connect, enabled = providerReady) { Text(if (connected) "SYNC" else "CONNECT", color = Green, fontWeight = FontWeight.Bold) }
                }
            }
        }
        item { Text("Quick start", color = White, fontWeight = FontWeight.Bold, fontSize = 19.sp, modifier = Modifier.padding(start = 3.dp, top = 2.dp)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { QuickTile("Workout", "Reps + timer", Icons.Default.FitnessCenter, Modifier.weight(1f).clickable { open("Move") }); QuickTile("Nutrition", "Indian food log", Icons.Default.Restaurant, Modifier.weight(1f).clickable { open("Food") }) } }
        item { Text("Nutrition values are estimates. Dry grain and cooked serving weights differ.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 7.dp)) }
    }
}

@Composable private fun MovePage(reps: Int, setReps: (Int) -> Unit, activity: String, setActivity: (String) -> Unit, distance: Double, setDistance: (Double) -> Unit, calories: Int, seconds: Int, setSeconds: (Int) -> Unit, running: Boolean, setRunning: (Boolean) -> Unit) {
    Header("Training", "Get it done.")
    val context = androidx.compose.ui.platform.LocalContext.current
    var gpsTracking by remember { mutableStateOf(false) }
    var gpsAccuracy by remember { mutableFloatStateOf(0f) }
    var routePoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var lastLocation by remember { mutableStateOf<Location?>(null) }
    val currentDistance by rememberUpdatedState(distance)
    val currentPoints by rememberUpdatedState(routePoints)
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        gpsTracking = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    DisposableEffect(gpsTracking) {
        val locationManager = context.getSystemService(LocationManager::class.java)
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                gpsAccuracy = location.accuracy
                if (location.accuracy > 25f) return
                val previous = lastLocation
                if (previous != null) {
                    val delta = previous.distanceTo(location)
                    if (delta >= 2f && delta < 200f) setDistance(currentDistance + delta / 1000.0)
                }
                lastLocation = Location(location)
                routePoints = currentPoints + (location.latitude to location.longitude)
            }
        }
        if (gpsTracking && (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)) {
            runCatching { locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener, Looper.getMainLooper()) }
        }
        onDispose { runCatching { locationManager.removeUpdates(listener) }; lastLocation = null }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        CardBox(Modifier.fillMaxWidth()) {
            Text("ACTIVITY", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) { listOf("Run", "Cycle", "Workout").forEach { label -> FilterChip(selected = activity == label, onClick = { setActivity(label) }, label = { Text(label) }, leadingIcon = { Icon(if (label == "Cycle") Icons.Default.DirectionsBike else if (label == "Workout") Icons.Default.FitnessCenter else Icons.Default.DirectionsRun, null, Modifier.size(17.dp)) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green, selectedLabelColor = Ink, selectedLeadingIconColor = Ink)) } }
        }
        if (activity != "Workout") {
            CardBox(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("GPS ROUTE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(if (gpsTracking) if (gpsAccuracy > 0f) "Tracking · ±${gpsAccuracy.toInt()} m" else "Waiting for GPS signal…" else "Ready to map your route", color = if (gpsTracking) Green else Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    Button(onClick = {
                        if (gpsTracking) gpsTracking = false
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) gpsTracking = true
                        else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }, colors = ButtonDefaults.buttonColors(containerColor = if (gpsTracking) Color(0xFF303830) else Green, contentColor = if (gpsTracking) White else Ink)) { Text(if (gpsTracking) "STOP GPS" else "START GPS", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                }
                Spacer(Modifier.height(10.dp))
                RouteMap(routePoints, Modifier.fillMaxWidth().height(96.dp))
                Text("Route stays on screen while tracking. Keep Track M'Fit open during your activity.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 7.dp))
            }
        }
        CardBox(Modifier.fillMaxWidth()) {
            Text("STOPWATCH", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("%02d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60), fontSize = 43.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { setRunning(!running) }, colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Ink)) { Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, null); Text(if (running) "PAUSE" else "START", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { setRunning(false); setSeconds(0) }) { Text("RESET") }
            }
        }
        CardBox(Modifier.fillMaxWidth()) {
            Text("DISTANCE · ${activity.uppercase()}", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 7.dp)) {
                Text("${distance.fmt()}", fontSize = 36.sp, fontWeight = FontWeight.Bold); Text(" km", color = Green, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f)); IconButton(onClick = { setDistance((distance - .25).coerceAtLeast(0.0)) }) { Icon(Icons.Default.Remove, null, tint = Green) }; IconButton(onClick = { setDistance(distance + .25) }) { Icon(Icons.Default.Add, null, tint = Green) }
            }
            Text("Calories burned · estimate", color = Muted, fontSize = 12.sp); Text("$calories kcal", color = Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        CardBox(Modifier.fillMaxWidth()) {
            Text("REP COUNTER", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Text("$reps", fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { setReps((reps - 1).coerceAtLeast(0)) }) { Text("−", fontSize = 18.sp) }
                Spacer(Modifier.width(8.dp)); Button(onClick = { setReps(reps + 1) }, colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Ink)) { Text("+ REP", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable private fun RouteMap(points: List<Pair<Double, Double>>, modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF0D110E))) {
        val grid = Color(0xFF202820)
        for (x in 20..size.width.toInt() step 28) drawLine(grid, Offset(x.toFloat(), 0f), Offset(x.toFloat(), size.height), 1f)
        for (y in 12..size.height.toInt() step 24) drawLine(grid, Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1f)
        if (points.isEmpty()) {
            drawCircle(Green.copy(alpha = .8f), radius = 4.dp.toPx(), center = Offset(size.width * .5f, size.height * .5f), style = Stroke(width = 2.dp.toPx()))
            return@Canvas
        }
        val minLat = points.minOf { it.first }; val maxLat = points.maxOf { it.first }
        val minLon = points.minOf { it.second }; val maxLon = points.maxOf { it.second }
        val latRange = (maxLat - minLat).coerceAtLeast(0.00003)
        val lonRange = (maxLon - minLon).coerceAtLeast(0.00003)
        val scale = minOf((size.width - 28.dp.toPx()) / lonRange.toFloat(), (size.height - 24.dp.toPx()) / latRange.toFloat())
        val routeWidth = (lonRange.toFloat() * scale).coerceAtMost(size.width - 28.dp.toPx())
        val routeHeight = (latRange.toFloat() * scale).coerceAtMost(size.height - 24.dp.toPx())
        val xOffset = (size.width - routeWidth) / 2f
        val yOffset = (size.height - routeHeight) / 2f
        val path = androidx.compose.ui.graphics.Path()
        points.forEachIndexed { index, point ->
            val x = xOffset + ((point.second - minLon).toFloat() * scale)
            val y = size.height - yOffset - ((point.first - minLat).toFloat() * scale)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Lime, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        val end = points.last()
        val endX = xOffset + ((end.second - minLon).toFloat() * scale)
        val endY = size.height - yOffset - ((end.first - minLat).toFloat() * scale)
        drawCircle(Green, radius = 5.dp.toPx(), center = Offset(endX, endY))
    }
}

@Composable private fun FoodPage(query: String, setQuery: (String) -> Unit, protein: Double, fibre: Double, add: (Food, Double) -> Unit) {
    Header("Fuel", "Eat with intent.")
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        CardBox(Modifier.fillMaxWidth()) { HorizontalMetric("Protein today", "${protein.fmt()} g", "Fibre today", "${fibre.fmt()} g") }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(query, setQuery, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search rice, dal, roti…", color = Muted) }, leadingIcon = { Icon(Icons.Default.Search, null, tint = Green) }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF303830), focusedTextColor = White, unfocusedTextColor = White))
        Text("INDIAN FOOD GUIDE · PROTEIN + FIBRE PER 100 G", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(vertical = 12.dp, horizontal = 3.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(foods.filter { it.name.contains(query, true) }) { food -> FoodRow(food) { grams -> add(food, grams) } }
        }
    }
}

@Composable private fun FoodRow(food: Food, onAdd: (Double) -> Unit) {
    var grams by remember { mutableStateOf("100") }
    CardBox(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(food.name, color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(food.detail, color = Muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                Text("${food.kcal} kcal  ·  P ${food.protein} g  ·  F ${food.fibre} g", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                OutlinedTextField(grams, { grams = it.filter(Char::isDigit).take(4) }, modifier = Modifier.width(76.dp).height(52.dp), singleLine = true, suffix = { Text("g", fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF303830)), shape = RoundedCornerShape(12.dp))
                TextButton(onClick = { onAdd((grams.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0)) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("+ ADD", color = Green, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable private fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(Panel).padding(17.dp), content = content)
}

@Composable private fun HorizontalMetric(label1: String, value1: String, label2: String, value2: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column { Text(label1, color = Muted, fontSize = 11.sp); Text(value1, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        Column(horizontalAlignment = Alignment.End) { Text(label2, color = Muted, fontSize = 11.sp); Text(value2, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable private fun SmallStat(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    CardBox(modifier) { Icon(icon, null, tint = Green, modifier = Modifier.size(19.dp)); Spacer(Modifier.height(12.dp)); Text(value, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(label, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
}

@Composable private fun QuickTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    CardBox(modifier) { Icon(icon, null, tint = Green); Spacer(Modifier.height(12.dp)); Text(title, color = White, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 11.sp) }
}

@Composable private fun NavBar(page: String, onPage: (String) -> Unit) {
    NavigationBar(containerColor = Panel) {
        listOf("Home" to Icons.Default.Home, "Move" to Icons.Default.FitnessCenter, "Food" to Icons.Default.Restaurant).forEach { (label, icon) ->
            NavigationBarItem(selected = page == label, onClick = { onPage(label) }, icon = { Icon(icon, null) }, label = { Text(label) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = Color(0xFF25301D), unselectedIconColor = Muted, unselectedTextColor = Muted))
        }
    }
}

private fun Double.fmt(): String = String.format(java.util.Locale.US, "%.1f", this)
