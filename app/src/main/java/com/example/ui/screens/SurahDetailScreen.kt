package tech.subhan.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import tech.subhan.data.model.AyahEntity
import tech.subhan.data.model.SurahEntity
import tech.subhan.ui.viewmodel.QuranViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahDetailScreen(
    viewModel: QuranViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surah by viewModel.selectedSurah.collectAsState()
    val ayahs by viewModel.ayahs.collectAsState()
    val isLoading by viewModel.isLoadingAyahs.collectAsState()
    val error by viewModel.ayahsError.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val memorizationItems by viewModel.memorizationItems.collectAsState()

    // simulated player states
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentAyahIndex by viewModel.currentAyahPlayingIndex.collectAsState()
    val reciterSpeed by viewModel.reciterSpeed.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()

    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    // Note dialog states
    var showNoteDialog by remember { mutableStateOf(false) }
    var activeAyahForNote by remember { mutableStateOf<AyahEntity?>(null) }
    var noteInputText by remember { mutableStateOf("") }

    // Auto-scroll to the playing verse
    LaunchedEffect(currentAyahIndex, isPlaying) {
        if (isPlaying && ayahs.isNotEmpty() && currentAyahIndex in ayahs.indices) {
            // Scroll so the playing ayah is visible in the list (offset by 1 to skip header card)
            lazyListState.animateScrollToItem(currentAyahIndex + 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            surah?.englishName ?: "Reading Surah",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            surah?.englishNameTranslation ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.stopRecitation()
                        onBackClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Quick indicator of total verses
                    Text(
                        "${surah?.numberOfAyahs ?: 0} Ayahs  ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // Player controller bar at the bottom
            if (ayahs.isNotEmpty()) {
                RecitationPlayerBar(
                    isPlaying = isPlaying,
                    currentAyahIndex = currentAyahIndex,
                    totalAyahs = ayahs.size,
                    currentAyahText = ayahs.getOrNull(currentAyahIndex)?.arabicText ?: "",
                    reciterSpeed = reciterSpeed,
                    selectedReciter = selectedReciter,
                    onPlayPauseClick = { viewModel.toggleRecitation() },
                    onNextClick = {
                        if (currentAyahIndex < ayahs.size - 1) {
                            viewModel.selectAyahForRecitation(currentAyahIndex + 1)
                        }
                    },
                    onPrevClick = {
                        if (currentAyahIndex > 0) {
                            viewModel.selectAyahForRecitation(currentAyahIndex - 1)
                        }
                    },
                    onSpeedChange = { viewModel.setReciterSpeed(it) },
                    onReciterChange = { viewModel.changeReciter(it) }
                )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (error != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        error!!,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { surah?.let { viewModel.selectSurah(it) } }) {
                        Text("Retry Connection")
                    }
                }
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Header Card displaying Surah Info
                    item {
                        SurahHeaderCard(surah = surah)
                    }

                    // 2. The Verses list
                    itemsIndexed(
                        items = ayahs,
                        key = { _, ayah -> ayah.id }
                    ) { index, ayah ->
                        val isCurrentPlaying = isPlaying && index == currentAyahIndex
                        val isBookmarked = bookmarks.any { it.id == ayah.id }
                        val isMemorizing = memorizationItems.any { it.id == ayah.id }

                        // Observe reflection note dynamically for this specific verse
                        var reflectionNoteText by remember { mutableStateOf<String?>(null) }
                        LaunchedEffect(ayah.id) {
                            viewModel.getNoteForAyah(ayah.surahNumber, ayah.numberInSurah)
                                .collect { note ->
                                    reflectionNoteText = note?.noteText
                                }
                        }

                        AyahItemCard(
                            ayah = ayah,
                            index = index,
                            isCurrentPlaying = isCurrentPlaying,
                            isBookmarked = isBookmarked,
                            isMemorizing = isMemorizing,
                            reflectionNote = reflectionNoteText,
                            onBookmarkToggle = {
                                viewModel.toggleBookmark(ayah, surah?.englishName ?: "Surah")
                            },
                            onNoteClick = {
                                activeAyahForNote = ayah
                                noteInputText = reflectionNoteText ?: ""
                                showNoteDialog = true
                            },
                            onPlayVerseClick = {
                                viewModel.selectAyahForRecitation(index)
                                if (!isPlaying) viewModel.toggleRecitation()
                            },
                            onMemorizeToggle = {
                                if (isMemorizing) {
                                    viewModel.removeMemorizationItem(ayah.id)
                                } else {
                                    viewModel.addToMemorization(ayah, surah?.englishName ?: "Surah")
                                }
                            },
                            onCardClick = {
                                viewModel.saveLastRead(ayah.surahNumber, ayah.numberInSurah, surah?.englishName ?: "Surah")
                                viewModel.incrementDailyProgress(1)
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // Custom dialog for study notes/reflections
    if (showNoteDialog && activeAyahForNote != null) {
        val ayah = activeAyahForNote!!
        Dialog(onDismissRequest = { showNoteDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Verse Note [${ayah.surahNumber}:${ayah.numberInSurah}]",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { showNoteDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Text(
                        ayah.englishText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 3,
                        fontWeight = FontWeight.Light
                    )

                    OutlinedTextField(
                        value = noteInputText,
                        onValueChange = { noteInputText = it },
                        placeholder = { Text("Write your thoughts, reflections, or study notes on this verse...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .testTag("reflection_note_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Delete Button if note already exists
                        val isExistingNote = noteInputText.isNotEmpty()
                        if (isExistingNote) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.deleteNoteForAyah(ayah)
                                    showNoteDialog = false
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1.0f)
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete")
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.saveNoteForAyah(ayah, surah?.englishName ?: "Surah", noteInputText)
                                showNoteDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Reflection")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SurahHeaderCard(surah: SurahEntity?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.02f)
                        )
                    )
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                surah?.name ?: "",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                surah?.englishName ?: "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "${surah?.revelationType} • ${surah?.numberOfAyahs} Verses • English Translation",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )

            // Centered Bismillah except for Surah 9 At-Tawbah
            if (surah?.number != 9) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), thickness = 1.dp, modifier = Modifier.width(120.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AyahItemCard(
    ayah: AyahEntity,
    index: Int,
    isCurrentPlaying: Boolean,
    isBookmarked: Boolean,
    isMemorizing: Boolean,
    reflectionNote: String?,
    onBookmarkToggle: () -> Unit,
    onNoteClick: () -> Unit,
    onPlayVerseClick: () -> Unit,
    onMemorizeToggle: () -> Unit,
    onCardClick: () -> Unit
) {
    // Custom borders or colors if currently playing
    val containerColor = if (isCurrentPlaying) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("ayah_card_${ayah.numberInSurah}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isCurrentPlaying) 2.dp else 1.dp
        ),
        border = if (isCurrentPlaying) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Verse Action Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Verse identifier badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        ayah.numberInSurah.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Action Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Play Verse
                    IconButton(onClick = onPlayVerseClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isCurrentPlaying) Icons.Default.PauseCircle else Icons.Default.PlayArrow,
                            contentDescription = "Listen Verse",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Bookmarks
                    IconButton(onClick = onBookmarkToggle, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark Verse",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Memorization Tracking (School/Study Icon)
                    IconButton(onClick = onMemorizeToggle, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isMemorizing) Icons.Default.School else Icons.Outlined.School,
                            contentDescription = "Toggle Memorization",
                            tint = if (isMemorizing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Notes
                    IconButton(onClick = onNoteClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (reflectionNote != null) Icons.Default.Comment else Icons.Default.AddComment,
                            contentDescription = "Add Reflection Note",
                            tint = if (reflectionNote != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Arabic Text (RTL)
            Text(
                text = ayah.arabicText,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 44.sp,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDirection = TextDirection.Rtl
                )
            )

            // English Translation (LTR)
            Text(
                text = ayah.englishText,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
            )

            // Reflection Note snippet if exists
            if (reflectionNote != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(top = 2.dp)
                        )
                        Column {
                            Text(
                                "My Reflection:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                reflectionNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitationPlayerBar(
    isPlaying: Boolean,
    currentAyahIndex: Int,
    totalAyahs: Int,
    currentAyahText: String,
    reciterSpeed: Float,
    selectedReciter: String,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPrevClick: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onReciterChange: (String) -> Unit
) {
    var showSettingsMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("recitation_player_bar"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Verse rolling indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        selectedReciter,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Verse ${currentAyahIndex + 1} of $totalAyahs",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Recitation speed button
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { showSettingsMenu = true },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${reciterSpeed}x", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Floating settings popup
                    DropdownMenu(
                        expanded = showSettingsMenu,
                        onDismissRequest = { showSettingsMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reciter: Al-Alafasy") },
                            onClick = {
                                onReciterChange("Sheikh Mishary Alafasy")
                                showSettingsMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reciter: Al-Sudais") },
                            onClick = {
                                onReciterChange("Sheikh Abdul Rahman Al-Sudais")
                                showSettingsMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reciter: Saad Al-Ghamdi") },
                            onClick = {
                                onReciterChange("Sheikh Saad Al-Ghamdi")
                                showSettingsMenu = false
                            }
                        )
                        Divider()
                        DropdownMenuItem(
                            text = { Text("Speed: 0.75x") },
                            onClick = { onSpeedChange(0.75f); showSettingsMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Speed: 1.0x (Normal)") },
                            onClick = { onSpeedChange(1.0f); showSettingsMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Speed: 1.25x") },
                            onClick = { onSpeedChange(1.25f); showSettingsMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Speed: 1.5x") },
                            onClick = { onSpeedChange(1.5f); showSettingsMenu = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Text ticker preview of active verse
            Text(
                currentAyahText,
                fontSize = 11.sp,
                maxLines = 1,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Player progress bar
            val progress = if (totalAyahs > 0) (currentAyahIndex.toFloat() / (totalAyahs - 1).toFloat()).coerceIn(0.0f, 1.0f) else 0.0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Playback Actions Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevClick, enabled = currentAyahIndex > 0) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                FloatingActionButton(
                    onClick = onPlayPauseClick,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                IconButton(onClick = onNextClick, enabled = currentAyahIndex < totalAyahs - 1) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
