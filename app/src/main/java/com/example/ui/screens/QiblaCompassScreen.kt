package tech.subhan.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.subhan.ui.viewmodel.QuranViewModel
import java.util.Locale
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaCompassScreen(
    viewModel: QuranViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    val lat by viewModel.latitude.collectAsState()
    val lng by viewModel.longitude.collectAsState()
    val locationName by viewModel.locationName.collectAsState()

    // Real-time sensor state
    var deviceHeading by remember { mutableStateOf(0f) }
    var sensorsAvailable by remember { mutableStateOf(true) }

    // Shortest-angle interpolation accumulator
    var smoothHeadingAccumulator by remember { mutableStateOf(0f) }

    // Detect sensor existence
    LaunchedEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        sensorsAvailable = rotationVector != null || (accelerometer != null && magnetometer != null)
    }

    // Register sensor listener
    if (sensorsAvailable) {
        DisposableEffect(Unit) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            var hasRotationVector = false

            val listener = object : SensorEventListener {
                private val rotationMatrix = FloatArray(9)
                private val orientationAngles = FloatArray(3)
                private val lastAccelerometer = FloatArray(3)
                private val lastMagnetometer = FloatArray(3)
                private var isLastAccelerometerSet = false
                private var isLastMagnetometerSet = false

                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        hasRotationVector = true
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val azimuthInRadians = orientationAngles[0]
                        var azimuthInDegrees = Math.toDegrees(azimuthInRadians.toDouble()).toFloat()
                        if (azimuthInDegrees < 0) {
                            azimuthInDegrees += 360f
                        }
                        
                        // Accumulate using shortest angle path
                        smoothHeadingAccumulator = getShortestAngle(smoothHeadingAccumulator, azimuthInDegrees)
                        deviceHeading = smoothHeadingAccumulator
                    } else if (!hasRotationVector) {
                        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                            System.arraycopy(event.values, 0, lastAccelerometer, 0, event.values.size)
                            isLastAccelerometerSet = true
                        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                            System.arraycopy(event.values, 0, lastMagnetometer, 0, event.values.size)
                            isLastMagnetometerSet = true
                        }

                        if (isLastAccelerometerSet && isLastMagnetometerSet) {
                            SensorManager.getRotationMatrix(rotationMatrix, null, lastAccelerometer, lastMagnetometer)
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val azimuthInRadians = orientationAngles[0]
                            var azimuthInDegrees = Math.toDegrees(azimuthInRadians.toDouble()).toFloat()
                            if (azimuthInDegrees < 0) {
                                azimuthInDegrees += 360f
                            }
                            
                            smoothHeadingAccumulator = getShortestAngle(smoothHeadingAccumulator, azimuthInDegrees)
                            deviceHeading = smoothHeadingAccumulator
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            if (rotationVector != null) {
                sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    // Calculations
    val qiblaAngle = calculateQiblaDirection(lat, lng)
    val distanceToMecca = calculateDistanceToMecca(lat, lng)

    // Fallback Manual Angle (if no sensors are available)
    var manualHeading by remember { mutableStateOf(0f) }
    val effectiveHeading = if (sensorsAvailable) deviceHeading else manualHeading

    // Animate compass rotation smoothly
    val animatedHeading by animateFloatAsState(
        targetValue = effectiveHeading,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "CompassRotation"
    )

    // The angle from the TOP of the phone to Mecca is (qiblaAngle - effectiveHeading)
    // We normalize this to 0..360 range
    val relativeAngle = ((qiblaAngle - animatedHeading) % 360.0 + 360.0) % 360.0
    val isAligned = abs(getAngleDifference(animatedHeading, qiblaAngle.toFloat())) < 3.0f

    // Vibrate/haptic on alignment
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            wasAligned = true
        } else if (!isAligned) {
            wasAligned = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Qibla Finder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.testTag("qibla_compass_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Current Location Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = locationName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = String.format(Locale.US, "Coordinates: %.4f° N, %.4f° E", lat, lng),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // 2. Alignment Status Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isAligned,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                    },
                    label = "AlignmentBanner"
                ) { aligned ->
                    if (aligned) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color(0xFF2E7D32).copy(alpha = 0.15f))
                                .border(1.dp, Color(0xFF2E7D32), RoundedCornerShape(32.dp))
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aligned with Kaaba!",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    } else {
                        val diff = getAngleDifference(animatedHeading, qiblaAngle.toFloat())
                        val directionText = if (diff > 0) "Turn left by ${abs(diff).roundToInt()}°" else "Turn right by ${abs(diff).roundToInt()}°"
                        
                        Text(
                            text = directionText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(32.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f))
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 3. Dynamic Qibla Compass Dial
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Background Glow when aligned!
                val alignmentGlowAlpha by animateFloatAsState(
                    targetValue = if (isAligned) 0.15f else 0.0f,
                    animationSpec = tween(500),
                    label = "Glow"
                )
                if (alignmentGlowAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .size(310.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF2E7D32).copy(alpha = alignmentGlowAlpha),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                }

                // Outer Ring dial
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .border(
                            width = 4.dp,
                            brush = Brush.sweepGradient(
                                colors = if (isAligned) {
                                    listOf(Color(0xFF2E7D32), Color(0xFF4CAF50), Color(0xFF2E7D32))
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    )
                                }
                            ),
                            shape = CircleShape
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Inner Rotating Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(-animatedHeading) // Rotates to face True North
                    ) {
                        drawCompassTicks()
                        drawDirections()
                    }

                    // Static Needle / Center Kaaba pointer (Points always to Mecca relative to the rotated screen)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(qiblaAngle.toFloat() - animatedHeading) // Points directly to Qibla Angle
                    ) {
                        drawMeccaNeedle(isAligned)
                    }

                    // Center Logo / Circle
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(
                                color = if (isAligned) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surface,
                                shape = CircleShape
                            )
                            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (isAligned) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "KAA'BA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAligned) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 4. Details / Stats Bottom Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "QIBLA DIRECTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f°", qiblaAngle),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DISTANCE TO MECCA",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%,.0f km", distanceToMecca),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 5. Sensor calibration notice / Fallback manual dial
            if (!sensorsAvailable) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Device Compass Sensors Not Found (Manual Mode)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Manual Compass Slider to rotate phone heading
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = String.format(Locale.US, "Rotate Phone Heading: %d°", manualHeading.roundToInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = manualHeading,
                                onValueChange = { manualHeading = it },
                                valueRange = 0f..360f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CompassCalibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "To ensure high compass accuracy, place your device flat and move it in an '8' shape pattern to calibrate sensors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// Drawing Helpers

private fun DrawScope.drawCompassTicks() {
    val center = Offset(size.width / 2, size.height / 2)
    val outerRadius = size.width / 2
    val innerRadiusShort = outerRadius - 15f
    val innerRadiusLong = outerRadius - 30f

    for (angle in 0 until 360 step 5) {
        val angleRad = Math.toRadians(angle.toDouble())
        val isMajor = angle % 30 == 0
        val isCard = angle % 90 == 0
        
        val radiusLimit = if (isCard) innerRadiusLong else innerRadiusShort
        val tickColor = if (isCard) Color(0xFFE53935) else if (isMajor) Color.DarkGray else Color.LightGray
        val strokeWidth = if (isMajor) 4f else 2f

        val startX = (center.x + outerRadius * cos(angleRad)).toFloat()
        val startY = (center.y + outerRadius * sin(angleRad)).toFloat()
        val endX = (center.x + radiusLimit * cos(angleRad)).toFloat()
        val endY = (center.y + radiusLimit * sin(angleRad)).toFloat()

        drawLine(
            color = tickColor,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = strokeWidth
        )
    }
}

private fun DrawScope.drawDirections() {
    val center = Offset(size.width / 2, size.height / 2)
    val labelRadius = size.width / 2 - 50f

    val directions = listOf(
        Pair("N", 0),
        Pair("E", 90),
        Pair("S", 180),
        Pair("W", 270)
    )

    directions.forEach { pair ->
        val label = pair.first
        val degree = pair.second
        // Rotate text clockwise so it draws upright relative to the rotated canvas
        val angleRad = Math.toRadians(degree.toDouble() - 90.0) // Rotate -90 so N is up
        val labelX = (center.x + labelRadius * cos(angleRad)).toFloat()
        val labelY = (center.y + labelRadius * sin(angleRad)).toFloat()

        rotate(degrees = degree.toFloat() + 90f, pivot = Offset(labelX, labelY)) {
            if (label == "N") {
                val northPath = Path().apply {
                    moveTo(labelX, labelY - 12f)
                    lineTo(labelX + 10f, labelY + 8f)
                    lineTo(labelX - 10f, labelY + 8f)
                    close()
                }
                drawPath(northPath, Color(0xFFE53935))
            } else {
                drawCircle(
                    color = Color.DarkGray,
                    radius = 6f,
                    center = Offset(labelX, labelY)
                )
            }
        }
    }
}

private fun DrawScope.drawMeccaNeedle(isAligned: Boolean) {
    val center = Offset(size.width / 2, size.height / 2)
    val outerRadius = size.width / 2
    
    // Needle Path: Points strictly UP (towards Mecca inside the Mecca-rotated canvas context)
    val needlePath = Path().apply {
        // Front pointed end
        moveTo(center.x, center.y - (outerRadius - 40f))
        
        // Right flare
        lineTo(center.x + 16f, center.y - 40f)
        
        // Center pinch
        lineTo(center.x, center.y)
        
        // Left flare
        lineTo(center.x - 16f, center.y - 40f)
        
        close()
    }

    val needleColor = if (isAligned) Color(0xFF2E7D32) else Color(0xFFF1C40F)
    drawPath(
        path = needlePath,
        color = needleColor
    )

    // Tail needle (opposite direction of Mecca)
    val tailPath = Path().apply {
        moveTo(center.x, center.y + (outerRadius - 90f))
        lineTo(center.x + 8f, center.y + 20f)
        lineTo(center.x, center.y)
        lineTo(center.x - 8f, center.y + 20f)
        close()
    }
    drawPath(
        path = tailPath,
        color = Color.LightGray.copy(alpha = 0.7f)
    )
}

// Math Utilities

fun calculateQiblaDirection(userLat: Double, userLng: Double): Double {
    val meccaLat = Math.toRadians(21.4225)
    val meccaLng = Math.toRadians(39.8262)
    val latRad = Math.toRadians(userLat)
    val lngRad = Math.toRadians(userLng)

    val deltaLng = meccaLng - lngRad

    val y = sin(deltaLng)
    val x = cos(latRad) * tan(meccaLat) - sin(latRad) * cos(deltaLng)

    var qiblaAngle = Math.toDegrees(atan2(y, x))
    if (qiblaAngle < 0) {
        qiblaAngle += 360.0
    }
    return qiblaAngle
}

fun calculateDistanceToMecca(userLat: Double, userLng: Double): Double {
    val r = 6371.0 // Earth's radius in km
    val meccaLat = Math.toRadians(21.4225)
    val meccaLng = Math.toRadians(39.8262)
    val latRad = Math.toRadians(userLat)
    val lngRad = Math.toRadians(userLng)

    val dLat = meccaLat - latRad
    val dLng = meccaLng - lngRad

    val a = sin(dLat / 2).pow(2) + cos(latRad) * cos(meccaLat) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

private fun getShortestAngle(current: Float, target: Float): Float {
    var delta = (target - current) % 360f
    if (delta > 180f) {
        delta -= 360f
    } else if (delta < -180f) {
        delta += 360f
    }
    return current + delta
}

private fun getAngleDifference(current: Float, target: Float): Float {
    var diff = (target - current) % 360f
    if (diff > 180f) {
        diff -= 360f
    } else if (diff < -180f) {
        diff += 360f
    }
    return diff
}
