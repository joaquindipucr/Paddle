package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ActiveMatchState
import com.example.ui.MatchViewModel
import kotlinx.coroutines.delay

@Composable
fun ScoreboardScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeMatchState by viewModel.activeMatch.collectAsState()

    // Guided help overlay visibility
    var showHelp by remember { mutableStateOf(true) }

    // Floating temporary notification for gesture tracking
    var gestureToastMessage by remember { mutableStateOf("") }
    LaunchedEffect(gestureToastMessage) {
        if (gestureToastMessage.isNotEmpty()) {
            delay(1500)
            gestureToastMessage = ""
        }
    }

    if (activeMatchState == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val state = activeMatchState!!

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        viewModel.resetActiveMatch()
                        onNavigateBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MODO RELOJ INTELIGENTE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = if (state.useGoldPoint) "Punto de Oro Activo" else "Ventaja Estándar",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { showHelp = !showHelp }
                ) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "Mostrar Ayuda",
                        tint = if (showHelp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // HELP TIP BOX
            AnimatedVisibility(
                visible = showHelp,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gesture,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gestos del Reloj (Wear OS 11)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "👆 Toque o desliza ARRIBA en un lado para sumar punto.\n👇 Desliza ABAJO para restar/deshacer.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 14.sp
                            )
                        }
                        IconButton(
                            onClick = { showHelp = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // WEAR OS WATCH SIMULATOR
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                WatchWidget(
                    state = state,
                    onScorePoint = { team ->
                        viewModel.scorePoint(team)
                        gestureToastMessage = "¡Punto para ${if (team == 1) state.team1Name else state.team2Name}!"
                    },
                    onSubtractPoint = { team ->
                        if (viewModel.hasUndo()) {
                            viewModel.undo()
                            gestureToastMessage = "Deshecho"
                        }
                    },
                    onToggleServer = {
                        viewModel.toggleServer()
                        gestureToastMessage = "Saque Cambiado"
                    }
                )
            }

            // Gesture feedback toast
            AnimatedVisibility(
                visible = gestureToastMessage.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = gestureToastMessage,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // COMPANION / ACCESSIBILITY CONTROLS
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Undo button
                    IconButtonWithLabel(
                        icon = Icons.Default.Undo,
                        label = "Deshacer",
                        enabled = viewModel.hasUndo(),
                        onClick = {
                            viewModel.undo()
                            gestureToastMessage = "Deshecho"
                        },
                        tag = "undo_button"
                    )

                    Divider(
                        modifier = Modifier
                            .height(36.dp)
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    )

                    // Change server button
                    IconButtonWithLabel(
                        icon = Icons.Default.SyncAlt,
                        label = "Saque",
                        enabled = !state.isFinished,
                        onClick = {
                            viewModel.toggleServer()
                            gestureToastMessage = "Servidor Cambiado"
                        },
                        tag = "change_server_button"
                    )

                    Divider(
                        modifier = Modifier
                            .height(36.dp)
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    )

                    // Restart match button
                    IconButtonWithLabel(
                        icon = Icons.Default.Refresh,
                        label = "Reiniciar",
                        enabled = true,
                        onClick = {
                            viewModel.startNewMatch(
                                state.team1Name,
                                state.team2Name,
                                state.setsToWin,
                                state.useGoldPoint
                            )
                            gestureToastMessage = "Partido Reiniciado"
                        },
                        tag = "reset_match_button"
                    )
                }
            }
        }

        // CHAMPION CELEBRATION OVERLAY DIALOG
        if (state.isFinished) {
            WinnerCelebrationDialog(
                state = state,
                onDismiss = {
                    viewModel.resetActiveMatch()
                    onNavigateBack()
                }
            )
        }
    }
}

@Composable
fun WatchWidget(
    state: ActiveMatchState,
    onScorePoint: (Int) -> Unit,
    onSubtractPoint: (Int) -> Unit,
    onToggleServer: () -> Unit
) {
    var size by remember { mutableStateOf(IntSize.Zero) }

    // Infinite pulsing glow for active state
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    // Outer metal frame & notches of Samsung Galaxy Watch
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .fillMaxHeight(0.85f)
            .onSizeChanged { size = it }
            .clip(CircleShape)
            .background(Color(0xFF070B0E))
            .border(
                BorderStroke(
                    8.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF505A64),
                            Color(0xFF2C353E),
                            Color(0xFF505A64)
                        )
                    )
                ),
                CircleShape
            )
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha), CircleShape)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Draw standard bezel ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2f - 16
            val tickLength = 10.dp.toPx()
            val strokeWidth = 2.dp.toPx()

            for (angle in 0 until 360 step 30) {
                val rad = Math.toRadians(angle.toDouble())
                val startX = (center.x + (radius - tickLength) * Math.cos(rad)).toFloat()
                val startY = (center.y + (radius - tickLength) * Math.sin(rad)).toFloat()
                val endX = (center.x + radius * Math.cos(rad)).toFloat()
                val endY = (center.y + radius * Math.sin(rad)).toFloat()
                
                drawCircle(
                    color = Color.White.copy(alpha = 0.2f),
                    radius = 2.dp.toPx(),
                    center = Offset(startX, startY)
                )
            }
        }

        // Watch face internals divided into Left half (Team 1) and Right half (Team 2)
        Row(modifier = Modifier.fillMaxSize()) {
            // LEFT PANEL: TEAM 1
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 180.dp, bottomStart = 180.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .pointerInput(Unit) {
                        var accumulatedY = 0f
                        detectDragGestures(
                            onDragStart = { accumulatedY = 0f },
                            onDragEnd = {
                                if (accumulatedY < -50f) {
                                    onScorePoint(1)
                                } else if (accumulatedY > 50f) {
                                    onSubtractPoint(1)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedY += dragAmount.y
                            }
                        )
                    }
                    .clickable { onScorePoint(1) }
                    .testTag("watch_team1_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 8.dp)
                ) {
                    Text(
                        text = state.team1Name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.winnerTeam == 1) MaterialTheme.colorScheme.primary else Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Serving Indicator and Points
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (state.servingTeam == 1 && !state.isFinished) {
                            Icon(
                                imageVector = Icons.Default.SportsTennis,
                                contentDescription = "Saca",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 4.dp)
                            )
                        }
                        Text(
                            text = state.getPointsDisplay1(),
                            fontSize = 42.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (state.servingTeam == 1) MaterialTheme.colorScheme.primary else Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "Juegos: ${state.currentSetTeam1Games}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Subtle vertical center dividing line
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight(0.7f)
                    .background(Color.White.copy(alpha = 0.15f))
                    .align(Alignment.CenterVertically)
            )

            // RIGHT PANEL: TEAM 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 180.dp, bottomEnd = 180.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .pointerInput(Unit) {
                        var accumulatedY = 0f
                        detectDragGestures(
                            onDragStart = { accumulatedY = 0f },
                            onDragEnd = {
                                if (accumulatedY < -50f) {
                                    onScorePoint(2)
                                } else if (accumulatedY > 50f) {
                                    onSubtractPoint(2)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedY += dragAmount.y
                            }
                        )
                    }
                    .clickable { onScorePoint(2) }
                    .testTag("watch_team2_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 8.dp, end = 24.dp)
                ) {
                    Text(
                        text = state.team2Name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.winnerTeam == 2) MaterialTheme.colorScheme.primary else Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Serving Indicator and Points
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.getPointsDisplay2(),
                            fontSize = 42.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (state.servingTeam == 2) MaterialTheme.colorScheme.secondary else Color.White,
                            textAlign = TextAlign.Center
                        )
                        if (state.servingTeam == 2 && !state.isFinished) {
                            Icon(
                                imageVector = Icons.Default.SportsTennis,
                                contentDescription = "Saca",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(start = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Juegos: ${state.currentSetTeam2Games}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Overlay elements on the WATCH FACE (Top and Bottom curved metadata)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Watch top: Sets played representation
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = getSetsRowString(state),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Double tap indicator or simple notice in the middle
            if (state.isTieBreak) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "TIE-BREAK",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Watch bottom: Double click action hint
            Text(
                text = "DOBLE TOQUE: SAQUE",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { onToggleServer() }
                    .padding(4.dp)
            )
        }
    }
}

private fun getSetsRowString(state: ActiveMatchState): String {
    val list = mutableListOf<String>()
    
    // Set 1 is always started/played
    list.add("S1: ${state.set1Team1}-${state.set1Team2}")
    
    if (state.set2Team1 != -1) {
        list.add("S2: ${state.set2Team1}-${state.set2Team2}")
    }
    if (state.set3Team1 != -1) {
        list.add("S3: ${state.set3Team1}-${state.set3Team2}")
    }
    
    return list.joinToString("  ")
}

@Composable
fun WinnerCelebrationDialog(
    state: ActiveMatchState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("celebration_ok_button")
            ) {
                Text("Guardar y Volver al Historial", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "¡PARTIDO FINALIZADO!",
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 20.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val winnerName = if (state.winnerTeam == 1) state.team1Name else state.team2Name
                
                Text(
                    text = "Ganadores:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Text(
                    text = winnerName,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                Text(
                    text = "Resultado Final:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SetScoreMini(1, state.set1Team1, state.set1Team2)
                    if (state.set2Team1 != -1) {
                        SetScoreMini(2, state.set2Team1, state.set2Team2)
                    }
                    if (state.set3Team1 != -1) {
                        SetScoreMini(3, state.set3Team1, state.set3Team2)
                    }
                }
            }
        },
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
fun SetScoreMini(setNumber: Int, s1: Int, s2: Int) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.width(60.dp)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SET $setNumber",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$s1 - $s2",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                contentColor = MaterialTheme.colorScheme.primary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        )
    }
}
