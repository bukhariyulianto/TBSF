package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ContentItem
import com.example.data.DailyAnalytics
import com.example.ui.theme.*
import com.example.viewmodel.CreatorViewModel
import androidx.compose.foundation.text.selection.SelectionContainer
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: CreatorViewModel,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf("dashboard") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedItemForDetail by remember { mutableStateOf<ContentItem?>(null) }
    
    // Bottom sheet simulation state
    var showEditDialog by remember { mutableStateOf<ContentItem?>(null) }

    val allItems by viewModel.allItems.collectAsStateWithLifecycle()
    val dailyAnalytics by viewModel.dailyAnalytics.collectAsStateWithLifecycle()
    val isGoogleConnected by viewModel.isGoogleConnected.collectAsStateWithLifecycle()
    val googleEmail by viewModel.googleEmail.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomNavigationBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        },
        floatingActionButton = {
            if (currentTab == "timeline") {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .testTag("add_item_fab")
                        .padding(bottom = 12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah Jadwal Konten")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Unify top application bar for creators
            AppHeader(
                isGoogleConnected = isGoogleConnected,
                email = googleEmail,
                onBackupClick = { viewModel.backupToDrive() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), thickness = 1.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (currentTab) {
                    "dashboard" -> DashboardView(
                        viewModel = viewModel,
                        allItems = allItems,
                        dailyAnalytics = dailyAnalytics,
                        onItemClick = { selectedItemForDetail = it }
                    )
                    "ai_assistant" -> AIAssistantView(
                        viewModel = viewModel,
                        onAddScheduledItem = { autoFilledItem ->
                            viewModel.saveContentItem(
                                title = autoFilledItem.title,
                                trendUrlOrTopic = autoFilledItem.trendUrlOrTopic,
                                hook = autoFilledItem.hook,
                                script = autoFilledItem.script,
                                cta = autoFilledItem.cta,
                                caption = autoFilledItem.caption,
                                notes = "Dibuat otomatis oleh AI Assistant",
                                status = "Planning/Scripting",
                                scheduleTime = System.currentTimeMillis() + (24 * 60 * 60 * 1000)
                            )
                        }
                    )
                    "timeline" -> TimelineView(
                        allItems = allItems,
                        onItemClick = { selectedItemForDetail = it },
                        onEditClick = { showEditDialog = it },
                        onDeleteClick = { viewModel.deleteItem(it) },
                        onStatusChange = { item, newStatus -> viewModel.updateStatus(item, newStatus) }
                    )
                    "google" -> GoogleHubView(
                        viewModel = viewModel
                    )
                    "playbook" -> PlaybookView()
                }
            }
        }
    }

    // Modal Add Dialog
    if (showAddDialog) {
        AddContentDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, topic, status, time ->
                viewModel.saveContentItem(
                    title = title,
                    trendUrlOrTopic = topic,
                    status = status,
                    scheduleTime = time
                )
                showAddDialog = false
            }
        )
    }

    // Modal Edit Dialog
    if (showEditDialog != null) {
        val item = showEditDialog!!
        EditContentDialog(
            item = item,
            onDismiss = { showEditDialog = null },
            onSave = { title, topic, hook, script, cta, caption, notes, status, time, retention, views ->
                viewModel.saveContentItem(
                    id = item.id,
                    title = title,
                    trendUrlOrTopic = topic,
                    hook = hook,
                    script = script,
                    cta = cta,
                    caption = caption,
                    notes = notes,
                    status = status,
                    scheduleTime = time,
                    retentionRate = retention,
                    viewCount = views,
                    completionScore = item.completionScore
                )
                showEditDialog = null
            }
        )
    }

    // Modal Detail Dialog
    if (selectedItemForDetail != null) {
        ContentDetailDialog(
            item = selectedItemForDetail!!,
            onDismiss = { selectedItemForDetail = null },
            onEdit = { 
                showEditDialog = it
                selectedItemForDetail = null
            },
            onDelete = {
                viewModel.deleteItem(it)
                selectedItemForDetail = null
            },
            onStatusChange = { item, newStatus -> 
                viewModel.updateStatus(item, newStatus)
                selectedItemForDetail = null
            }
        )
    }
}

// -------------------------------------------------------------
// APP HEADER
// -------------------------------------------------------------
@Composable
fun AppHeader(
    isGoogleConnected: Boolean,
    email: String,
    onBackupClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "TIKTOK CREATOR SYSTEM",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.sp
            )
            Text(
                text = "Business Schedule",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Backup Quick Action
            IconButton(
                onClick = onBackupClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("header_quick_backup")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = "Quick Sync Drive",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Google Profile status indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isGoogleConnected) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isGoogleConnected) TikTokCyan else Color.Gray),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isGoogleConnected) "G" else "X",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TikTokBlack
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isGoogleConnected) "Sync: $email" else "Belum Sinkron",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGoogleConnected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// BOTTOM NAVIGATION BAR
// -------------------------------------------------------------
@Composable
fun BottomNavigationBar(
    currentTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = TikTokDarkGray,
        tonalElevation = 8.dp,
        modifier = Modifier.testTag("app_navigation_bar")
    ) {
        val navItems = listOf(
            Triple("dashboard", "Misi Hari Ini", Icons.Default.Done),
            Triple("timeline", "Jadwal", Icons.Default.DateRange),
            Triple("ai_assistant", "Asisten AI", Icons.Default.AutoAwesome),
            Triple("google", "Google Hub", Icons.Default.AccountCircle),
            Triple("playbook", "Playbook", Icons.Default.MenuBook)
        )

        navItems.forEach { (route, label, icon) ->
            val isSelected = currentTab == route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(route) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isSelected) TikTokCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) TikTokCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = TikTokMutedGray
                ),
                modifier = Modifier.testTag("nav_item_$route")
            )
        }
    }
}

// -------------------------------------------------------------
// TAB 1: DASHBOARD VIEW
// -------------------------------------------------------------
@Composable
fun DashboardView(
    viewModel: CreatorViewModel,
    allItems: List<ContentItem>,
    dailyAnalytics: List<DailyAnalytics>,
    onItemClick: (ContentItem) -> Unit
) {
    val scrollState = rememberScrollState()
    
    // Calculates Consistency Score
    val todayItems = allItems
    val completedCount = todayItems.count { it.status == "Completed" }
    val totalCount = todayItems.size
    val score = if (totalCount > 0) ((completedCount.toFloat() / totalCount.toFloat()) * 100).toInt() else 100

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_view_container")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Alert
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                border = BorderStroke(1.dp, TikTokBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(TikTokMagenta, TikTokCyan)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Growth",
                            tint = TikTokWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Consistency Beats Motivation.",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TikTokWhite
                        )
                        Text(
                            text = "Gunakan Framework 2026 ini untuk mengubah konten menjadi mesin pertumbuhan bisnis digital yang scalable.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Row containing Consistency Score and Quick Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Score Dial
                Card(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(180.dp),
                    colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                    border = BorderStroke(1.dp, TikTokBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Consistency Score",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TikTokGray,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(80.dp)
                        ) {
                            val strokeWidth = 8.dp
                            Canvas(modifier = Modifier.size(80.dp)) {
                                drawArc(
                                    color = TikTokMutedGray,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth.toPx())
                                )
                                drawArc(
                                    color = if (score >= 80) TikTokGreen else if (score >= 50) TikTokYellow else TikTokMagenta,
                                    startAngle = -90f,
                                    sweepAngle = (score.toFloat() / 100f) * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$score%",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TikTokWhite
                                )
                                Text(
                                    text = "$completedCount/$totalCount Selesai",
                                    fontSize = 9.sp,
                                    color = TikTokGray
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (score >= 80) "Sistem Prima! 🔥" else if (score >= 50) "Progres Baik 📈" else "Bangun Konsistensi 🌅",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (score >= 80) TikTokGreen else if (score >= 50) TikTokYellow else TikTokMagenta,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Quick metrics list
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniStatCard(
                        title = "Workflow Aktif",
                        value = "${allItems.count { it.status != "Completed" }}",
                        subtitle = "Butuh Produksi/Edit",
                        icon = Icons.Default.Schedule,
                        tint = TikTokCyan
                    )
                    MiniStatCard(
                        title = "Google Calendar",
                        value = "${allItems.count { it.isSyncedToCalendar }}",
                        subtitle = "Terjadwal Aktif",
                        icon = Icons.Default.CheckCircle,
                        tint = TikTokGreen
                    )
                }
            }
        }

        // Daily Workflow Core Checklist
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛠️ SISTEM OPERASIONAL KREATOR",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TikTokGray,
                        letterSpacing = 1.sp
                    )
                    
                    Surface(
                        color = TikTokMutedGray,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Daily Workflow 2026",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TikTokCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                
                // 8 Pillars Grid layout
                val workflows = listOf(
                    Triple("1. Riset Trend", "Trend Research", Icons.Default.Search),
                    Triple("2. Scripting", "Planning/Scripting", Icons.Default.EditNote),
                    Triple("3. Produksi", "Video Production", Icons.Default.Videocam),
                    Triple("4. Editing", "Editing", Icons.Default.Cut),
                    Triple("5. Upload", "Upload", Icons.Default.Publish),
                    Triple("6. Live TikTok", "Live Streaming", Icons.Default.CastConnected),
                    Triple("7. Analytics", "Analytics Review", Icons.Default.Analytics),
                    Triple("8. Konversi", "Completed", Icons.Default.Leaderboard)
                )
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TikTokDarkGray)
                        .border(1.dp, TikTokBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    workflows.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { (label, tag, icon) ->
                                val count = allItems.count { it.status == tag }
                                
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (count > 0) TikTokMutedGray else Color.Transparent)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (count > 0) TikTokCyan else TikTokGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (count > 0) TikTokWhite else TikTokGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (count > 0) "$count Item Aktif" else "0 Pekerjaan",
                                            fontSize = 9.sp,
                                            color = if (count > 0) TikTokCyan else TikTokGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming content timeline short row
        item {
            Text(
                text = "📅 JADWAL TERDEKAT",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TikTokGray,
                letterSpacing = 1.sp
            )
        }

        if (allItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada jadwal. Tekan tab 'Jadwal' lalu klik (+) untuk menambah schedule.",
                        fontSize = 12.sp,
                        color = TikTokGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(allItems.take(3)) { item ->
                DashboardItemCard(item = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Composable
fun MiniStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        border = BorderStroke(1.dp, TikTokBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TikTokGray
                )
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TikTokWhite
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = TikTokGray
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun DashboardItemCard(
    item: ContentItem,
    onClick: () -> Unit
) {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val formattedTime = sdf.format(Date(item.scheduleTime))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TikTokDarkGray)
            .border(1.dp, TikTokBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(55.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formattedTime,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TikTokCyan
            )
            Text(
                text = "Pukul",
                fontSize = 9.sp,
                color = TikTokGray
            )
        }
        
        Spacer(
            modifier = Modifier
                .width(1.dp)
                .height(40.dp)
                .background(TikTokBorder)
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TikTokWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadge(status = item.status)
                if (item.trendUrlOrTopic.isNotBlank()) {
                    Text(
                        text = "• ${item.trendUrlOrTopic}",
                        fontSize = 10.sp,
                        color = TikTokGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Detail",
            tint = TikTokGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

// -------------------------------------------------------------
// TAB 2: AI ASSISTANT VIEW
// -------------------------------------------------------------
@Composable
fun AIAssistantView(
    viewModel: CreatorViewModel,
    onAddScheduledItem: (ContentItem) -> Unit
) {
    val aiResultText by viewModel.aiResultText.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val isKeyMissingWarning by viewModel.isKeyMissingWarning.collectAsStateWithLifecycle()

    var topic by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Hooks") } // "Hooks", "Script", "SEO", "Live"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_assistant_view_container")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "🧠 TIKTOK AI CONTENT ENGINE",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TikTokGray,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gunakan asisten kecerdasan buatan Gemini API untuk meriset pola hook viral, menyalin tulisan skrip narasi, menyusun skrip live, dan mengoptimalkan SEO video Anda secara instan.",
                    fontSize = 12.sp,
                    color = TikTokGray
                )
            }
        }

        // Form topic input and action buttons
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                border = BorderStroke(1.dp, TikTokBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Topik / Niche Bisnis",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TikTokWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Contoh: fashion wanita, e-book affiliate, UMKM kuliner", fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TikTokCyan,
                            unfocusedBorderColor = TikTokBorder,
                            focusedContainerColor = TikTokMutedGray,
                            unfocusedContainerColor = TikTokMutedGray
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    Text(
                        text = "Pilih Framework Output AI",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TikTokWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Choice Grid
                    val options = listOf(
                        "Hooks" to "Viral Hooks ⚡",
                        "Script" to "Story Script 🎥",
                        "SEO" to "SEO Caption 📝",
                        "Live" to "Live Outfit 🔴"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.take(2).forEach { (value, label) ->
                            val isSelected = selectedType == value
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedType = value },
                                color = if (isSelected) TikTokCyan else TikTokMutedGray,
                                border = BorderStroke(1.dp, if (isSelected) TikTokCyan else TikTokBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) TikTokBlack else TikTokWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.drop(2).forEach { (value, label) ->
                            val isSelected = selectedType == value
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedType = value },
                                color = if (isSelected) TikTokCyan else TikTokMutedGray,
                                border = BorderStroke(1.dp, if (isSelected) TikTokCyan else TikTokBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) TikTokBlack else TikTokWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { viewModel.generateAIContent(topic, selectedType) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_generate_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokMagenta),
                        shape = RoundedCornerShape(12.dp),
                        enabled = topic.isNotBlank() && !aiLoading
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TikTokWhite, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sedang Merumus...", color = TikTokWhite)
                        } else {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Merumuskan")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rumuskan dengan AI ⚡", color = TikTokWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Display Warning if Fallback is activated
        if (isKeyMissingWarning) {
            item {
                Surface(
                    color = TikTokYellow.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, TikTokYellow.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp)) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = "Pemberitahuan", tint = TikTokYellow)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Panduan: Mode Demonstrasi diaktifkan. Untuk menggunakan real Gemini API, harap masukkan GEMINI_API_KEY Anda di Panel Secrets AI Studio.",
                            fontSize = 11.sp,
                            color = TikTokYellow
                        )
                    }
                }
            }
        }

        // Output Result area
        if (aiResultText.isNotBlank()) {
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📝 HASIL OUTPUT KREASI AI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TikTokGray,
                            letterSpacing = 1.sp
                        )
                        Button(
                            onClick = {
                                val simulatedItem = ContentItem(
                                    title = "Jadwal AI: ${topic.take(20)}",
                                    trendUrlOrTopic = topic,
                                    hook = if (selectedType == "Hooks") aiResultText else "AI Hook",
                                    script = if (selectedType == "Script") aiResultText else "AI Skenario",
                                    cta = "CTA Hasil AI",
                                    caption = if (selectedType == "SEO") aiResultText else "#AI",
                                    status = "Planning/Scripting"
                                )
                                onAddScheduledItem(simulatedItem)
                                viewModel.clearAIState()
                                topic = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Simpan ke Jadwal (+)", color = TikTokBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Surface(
                        color = TikTokDarkGray,
                        border = BorderStroke(1.dp, TikTokBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = aiResultText,
                                fontSize = 13.sp,
                                color = TikTokWhite,
                                modifier = Modifier.padding(16.dp),
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: TIMELINE / CALENDAR VIEW
// -------------------------------------------------------------
@Composable
fun TimelineView(
    allItems: List<ContentItem>,
    onItemClick: (ContentItem) -> Unit,
    onEditClick: (ContentItem) -> Unit,
    onDeleteClick: (ContentItem) -> Unit,
    onStatusChange: (ContentItem, String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("Semua") }

    val statusList = listOf(
        "Semua",
        "Trend Research",
        "Planning/Scripting",
        "Video Production",
        "Editing",
        "Upload",
        "Completed"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("timeline_view_container")
            .padding(16.dp)
    ) {
        Text(
            text = "📅 JADWAL OPERASIONAL KONTEN TIKTOK",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TikTokGray,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal filter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statusList.forEach { filter ->
                val isSelected = selectedFilter == filter
                Surface(
                    modifier = Modifier.clickable { selectedFilter = filter },
                    color = if (isSelected) TikTokCyan else TikTokDarkGray,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (isSelected) TikTokCyan else TikTokBorder)
                ) {
                    Text(
                        text = filter,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) TikTokBlack else TikTokWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val filteredItems = if (selectedFilter == "Semua") {
            allItems
        } else {
            allItems.filter { it.status == selectedFilter }
        }

        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.EventBusy, contentDescription = "Kosong", modifier = Modifier.size(48.dp), tint = TikTokGray)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tidak ada jadwal di filter: $selectedFilter",
                        fontSize = 13.sp,
                        color = TikTokGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredItems) { item ->
                    TimelineItemCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onEdit = { onEditClick(item) },
                        onDelete = { onDeleteClick(item) },
                        onStatusChange = { onStatusChange(item, it) }
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineItemCard(
    item: ContentItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    val formattedTime = sdf.format(Date(item.scheduleTime))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TikTokBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TikTokWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "📅 $formattedTime",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TikTokCyan
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = TikTokGray
                        )
                        Text(
                            text = "Score: ${item.completionScore}% Completed",
                            fontSize = 11.sp,
                            color = TikTokGray
                        )
                    }
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = TikTokCyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Hapus", tint = TikTokMagenta, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = TikTokBorder.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sync badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.isSyncedToCalendar) {
                        Surface(
                            color = TikTokGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("Calendar ✅", fontSize = 9.sp, color = TikTokGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    if (item.isSyncedToTasks) {
                        Surface(
                            color = TikTokCyan.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("Tasks ✅", fontSize = 9.sp, color = TikTokCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }

                // Quick Status Swifter picker
                var isPickerExpanded by remember { mutableStateOf(false) }
                Box {
                    Button(
                        onClick = { isPickerExpanded = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokMutedGray),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = item.status, fontSize = 10.sp, color = TikTokWhite)
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
                    }

                    DropdownMenu(
                        expanded = isPickerExpanded,
                        onDismissRequest = { isPickerExpanded = false },
                        modifier = Modifier.background(TikTokDarkGray)
                    ) {
                        val stages = listOf(
                            "Trend Research",
                            "Planning/Scripting",
                            "Video Production",
                            "Editing",
                            "Upload",
                            "Completed"
                        )
                        stages.forEach { stage ->
                            DropdownMenuItem(
                                text = { Text(stage, color = TikTokWhite, fontSize = 11.sp) },
                                onClick = {
                                    onStatusChange(stage)
                                    isPickerExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 4: GOOGLE CONNECTIONS VIEW
// -------------------------------------------------------------
@Composable
fun GoogleHubView(
    viewModel: CreatorViewModel
) {
    val isConnected by viewModel.isGoogleConnected.collectAsStateWithLifecycle()
    val email by viewModel.googleEmail.collectAsStateWithLifecycle()
    val isCalendarSyncEnabled by viewModel.isCalendarSyncEnabled.collectAsStateWithLifecycle()
    val isGmailReminderEnabled by viewModel.isGmailReminderEnabled.collectAsStateWithLifecycle()
    val isTasksSyncEnabled by viewModel.isTasksSyncEnabled.collectAsStateWithLifecycle()

    val googleEvents by viewModel.googleEvents.collectAsStateWithLifecycle()
    val googleTasks by viewModel.googleTasks.collectAsStateWithLifecycle()
    val driveBackups by viewModel.driveBackups.collectAsStateWithLifecycle()

    var emailInput by remember { mutableStateOf("bukhari.yulianto@gmail.com") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("google_hub_container")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "🔗 GOOGLE INTEGRATION HUB",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TikTokGray,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Satukan schedule konten TikTok dengan sistem manajemen Google Anda. Sinkronisasi event kalender, tugas harian Google Tasks, reminder email, dan backup cloud Google Drive otomatis.",
                fontSize = 12.sp,
                color = TikTokGray
            )
        }

        // Account management cell
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                border = BorderStroke(1.dp, TikTokBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (isConnected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(TikTokCyan.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = TikTokCyan)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = "Google Account Terhubung", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                                    Text(text = email, fontSize = 12.sp, color = TikTokGray)
                                }
                            }
                            
                            OutlinedButton(
                                onClick = { viewModel.signOutGoogle() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokMagenta),
                                border = BorderStroke(1.dp, TikTokMagenta),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Putus", fontSize = 11.sp)
                            }
                        }
                    } else {
                        Column {
                            Text(text = "Sambungkan Akun Google Anda", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Gmail Address", fontSize = 11.sp, color = TikTokGray) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TikTokCyan,
                                    unfocusedBorderColor = TikTokBorder,
                                    focusedContainerColor = TikTokMutedGray,
                                    unfocusedContainerColor = TikTokMutedGray
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.signInGoogle(emailInput) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan)
                            ) {
                                Text("Hubungkan dengan Google", color = TikTokBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (isConnected) {
            // Integration switches block
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                    border = BorderStroke(1.dp, TikTokBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(text = "Pengaturan Sinkronisasi Otomatis", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                        
                        SyncToggleRow(
                            title = "Google Calendar Sync",
                            desc = "Otomatis kirim detail jadwal produksi ke Kalender Google",
                            checked = isCalendarSyncEnabled,
                            onCheckedChange = { viewModel.toggleCalendarSync() }
                        )
                        
                        SyncToggleRow(
                            title = "Google Tasks Integration",
                            desc = "Tambah tugas checklists konten ke daftar Google Tasks",
                            checked = isTasksSyncEnabled,
                            onCheckedChange = { viewModel.toggleTasksSync() }
                        )

                        SyncToggleRow(
                            title = "Gmail Reminder System",
                            desc = "Kirim notifikasi email pengingat 15 menit sebelum upload",
                            checked = isGmailReminderEnabled,
                            onCheckedChange = { viewModel.toggleGmailReminder() }
                        )
                    }
                }
            }

            // Sync reports (simulated calendar, tasks)
            item {
                Text(
                    text = "🔋 LOG SINKRONISASI AKTIF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TikTokGray,
                    letterSpacing = 1.sp
                )
            }

            // Calendar list report
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TikTokDarkGray)
                        .border(1.dp, TikTokBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(text = "📅 Google Calendar Events (${googleEvents.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    if (googleEvents.isEmpty()) {
                        Text(
                            text = "Belum ada event terjadwal. Tambahkan item di menu jadwal untuk sinkronisasi otomatis.",
                            fontSize = 11.sp,
                            color = TikTokGray
                        )
                    } else {
                        googleEvents.forEach { event ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(TikTokCyan))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(event.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TikTokWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                                        Text(event.dateTime, fontSize = 10.sp, color = TikTokGray)
                                    }
                                }
                                Text("Tersinkron ✅", fontSize = 9.sp, color = TikTokGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Task list report
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TikTokDarkGray)
                        .border(1.dp, TikTokBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(text = "📝 Google Tasks Synced (${googleTasks.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    if (googleTasks.isEmpty()) {
                        Text(
                            text = "Daftar kosong. Aktifkan sinkronisasi Tasks lalu rekam jadwal konten baru.",
                            fontSize = 11.sp,
                            color = TikTokGray
                        )
                    } else {
                        googleTasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(task.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TikTokWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                                        Text(task.notes, fontSize = 10.sp, color = TikTokGray, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
                                    }
                                }
                                Text("Google Tasks Aktif", fontSize = 9.sp, color = TikTokCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Google Drive backups section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TikTokDarkGray)
                        .border(1.dp, TikTokBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "☁️ Google Drive Backup", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                        Button(
                            onClick = { viewModel.backupToDrive() },
                            colors = ButtonDefaults.buttonColors(containerColor = TikTokMagenta),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Backup Sekarang", color = TikTokWhite, fontSize = 10.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    driveBackups.forEach { backup ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Save, contentDescription = null, tint = TikTokMagenta, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(backup.fileName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TikTokWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                                    Text("${backup.timestamp} • ${backup.size}", fontSize = 9.sp, color = TikTokGray)
                                }
                            }
                            Surface(color = TikTokGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                Text("Aman ☁️", fontSize = 9.sp, color = TikTokGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SyncToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
            Text(text = desc, fontSize = 10.sp, color = TikTokGray, lineHeight = 14.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TikTokBlack,
                checkedTrackColor = TikTokCyan,
                uncheckedThumbColor = TikTokGray,
                uncheckedTrackColor = TikTokMutedGray
            )
        )
    }
}

// -------------------------------------------------------------
// TAB 5: PLAYBOOK / PLATFORM RULES TAB
// -------------------------------------------------------------
@Composable
fun PlaybookView() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playbook_container")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "🎥 TIKTOK BUSINESS PLAYBOOK 2026",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TikTokGray,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pola-pola penulisan skrip terbukti viral, formula hook pemicu retensi penonton, dan taktik optimasi algoritma TikTok.",
                fontSize = 12.sp,
                color = TikTokGray
            )
        }

        item {
            PlaybookSection(
                title = "⚡ FORMULA HOOK VIRAL (3 Detik Pertama)",
                examples = listOf(
                    "Pola Curiosity Gap: \"Rahasia gelap industri [X] yang sengaja ditutupi dari Anda...\"",
                    "Pola Negasi/Salah Paham: \"Anda salah besar jika mengira [X] adalah jalan terbaik...\"",
                    "Pola Solusi Menohok: \"Trik 1 HP ini bisa menghasilkan [X] dalam seminggu...\"",
                    "Pola Urgensi Algoritma: \"Gunakan suara sound ini sekarang sebelum dibatasi besok...\""
                )
            )
        }

        item {
            PlaybookSection(
                title = "📖 STRUKTUR STORYTELLING BISNIS",
                examples = listOf(
                    "Fase 1 - Masa Sulit (Problem): Perkenalkan rintangan besar yang dihadapi pelaku bisnis di awal.",
                    "Fase 2 - Kejadian Kunci (Twist): Penemuan solusi atau pola rahasia baru secara tak terduga.",
                    "Fase 3 - Kemenangan (Value): Bukti nyata melesatnya omset / views setelah mencoba solusinya.",
                    "Fase 4 - Ajakan (Natural CTA): \"Klik keranjang kuning di bawah jika Anda ingin cepat mencobanya!\""
                )
            )
        }

        item {
            PlaybookSection(
                title = "🚀 STRATEGI LIVE STREAMING TIKTOK CONVERSION",
                examples = listOf(
                    "Menit 00-03 (Trigger Retensi): Sapa nama penonton, berikan umpan giveaway/kupon diskon instan.",
                    "Menit 03-08 (The Objection): Bahas ketakutan penonton (misal: mahal, tidak muat, takut rusak).",
                    "Menit 08-12 (Tunjukkan Solusi): Demonstrasikan produk secara dekat dengan pencahayaan terang.",
                    "Menit 12-15 (Scarcity): Batasi stok diskon, mulai hitung mundur checkout keranjang kuning!"
                )
            )
        }
    }
}

@Composable
fun PlaybookSection(
    title: String,
    examples: List<String>
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        border = BorderStroke(1.dp, TikTokBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TikTokCyan)
            Spacer(modifier = Modifier.height(10.dp))
            examples.forEach { example ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(text = "🔥", fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = example, fontSize = 11.sp, color = TikTokWhite, lineHeight = 16.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STATUS BADGES
// -------------------------------------------------------------
@Composable
fun StatusBadge(status: String) {
    val (bgColor, textColor) = when (status) {
        "Trend Research" -> TikTokMutedGray to TikTokGray
        "Planning/Scripting" -> TikTokYellow.copy(alpha = 0.15f) to TikTokYellow
        "Video Production" -> TikTokMagenta.copy(alpha = 0.15f) to TikTokMagenta
        "Editing" -> TikTokCyan.copy(alpha = 0.15f) to TikTokCyan
        "Upload" -> Color(0xFF9B51E0).copy(alpha = 0.15f) to Color(0xFFBB6BD9)
        "Completed" -> TikTokGreen.copy(alpha = 0.15f) to TikTokGreen
        else -> TikTokMutedGray to TikTokWhite
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.wrapContentSize()
    ) {
        Text(
            text = status,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

// -------------------------------------------------------------
// POPUP DIALOGS (ADD, EDIT, DETAIL)
// -------------------------------------------------------------
@Composable
fun AddContentDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Trend Research") }
    var hoursOffset by remember { mutableStateOf(2) } // Hours from now

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
            border = BorderStroke(1.dp, TikTokBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("add_item_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Tambah Jadwal Konten TikTok", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                Spacer(modifier = Modifier.height(14.dp))

                Text(text = "Judul Konten/Ide", fontSize = 11.sp, color = TikTokGray)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Masukkan ide konten", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = TikTokBorder,
                        focusedContainerColor = TikTokMutedGray,
                        unfocusedContainerColor = TikTokMutedGray
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Topik / Tren / Niche", fontSize = 11.sp, color = TikTokGray)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    placeholder = { Text("Contoh: Edukasi AI, Affiliate Ebook", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = TikTokBorder,
                        focusedContainerColor = TikTokMutedGray,
                        unfocusedContainerColor = TikTokMutedGray
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Status Alur Pekerjaan", fontSize = 11.sp, color = TikTokGray)
                Spacer(modifier = Modifier.height(4.dp))
                
                var showStatusDropdown by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showStatusDropdown = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite),
                        border = BorderStroke(1.dp, TikTokBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(status, fontSize = 12.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    }

                    DropdownMenu(
                        expanded = showStatusDropdown,
                        onDismissRequest = { showStatusDropdown = false },
                        modifier = Modifier.background(TikTokDarkGray)
                    ) {
                        val stages = listOf(
                            "Trend Research",
                            "Planning/Scripting",
                            "Video Production",
                            "Editing",
                            "Upload",
                            "Completed"
                        )
                        stages.forEach { stage ->
                            DropdownMenuItem(
                                text = { Text(stage, color = TikTokWhite, fontSize = 12.sp) },
                                onClick = {
                                    status = stage
                                    showStatusDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Estimasi Rencana Upload", fontSize = 11.sp, color = TikTokGray)
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val offsets = listOf(2 to "2 Jam Lagi", 5 to "5 Jam Lagi", 24 to "Besok", 48 to "Lusa")
                    offsets.forEach { (hours, label) ->
                        val isSelected = hoursOffset == hours
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { hoursOffset = hours },
                            color = if (isSelected) TikTokCyan else TikTokMutedGray,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) TikTokCyan else TikTokBorder)
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) TikTokBlack else TikTokWhite,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite),
                        border = BorderStroke(1.dp, TikTokBorder)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val scheduledTime = System.currentTimeMillis() + (hoursOffset * 60 * 60 * 1000L)
                            onSave(title, topic, status, scheduledTime)
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("save_content_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                        enabled = title.isNotBlank()
                    ) {
                        Text("Simpan Jadwal", color = TikTokBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditContentDialog(
    item: ContentItem,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Long, Double, Int) -> Unit
) {
    var title by remember { mutableStateOf(item.title) }
    var topic by remember { mutableStateOf(item.trendUrlOrTopic) }
    var hook by remember { mutableStateOf(item.hook) }
    var script by remember { mutableStateOf(item.script) }
    var cta by remember { mutableStateOf(item.cta) }
    var caption by remember { mutableStateOf(item.caption) }
    var notes by remember { mutableStateOf(item.notes) }
    var status by remember { mutableStateOf(item.status) }
    var retention by remember { mutableStateOf(item.retentionRate.toString()) }
    var views by remember { mutableStateOf(item.viewCount.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
            border = BorderStroke(1.dp, TikTokBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .heightIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(text = "Edit Detail Pekerjaan Konten", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                Spacer(modifier = Modifier.height(14.dp))

                Text(text = "Judul Konten/Ide", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Topik / Niche Bisnis", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Hook Viral (3 Detik Pertama)", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = hook,
                    onValueChange = { hook = it },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Naskah / Script Cerita", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Call-to-Action (CTA)", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = cta,
                    onValueChange = { cta = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Caption SEO & Hashtags", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Catatan Tambahan", fontSize = 11.sp, color = TikTokGray)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = "Status Pekerjaan", fontSize = 11.sp, color = TikTokGray)
                var showStatusMenu by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showStatusMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, TikTokBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite)
                    ) {
                        Text(status)
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                        modifier = Modifier.background(TikTokDarkGray)
                    ) {
                        val stages = listOf("Trend Research", "Planning/Scripting", "Video Production", "Editing", "Upload", "Completed")
                        stages.forEach { stage ->
                            DropdownMenuItem(
                                text = { Text(stage, color = TikTokWhite) },
                                onClick = {
                                    status = stage
                                    showStatusMenu = false
                                }
                            )
                        }
                    }
                }

                if (status == "Completed") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Hasil Analitik Retention Rate (%)", fontSize = 11.sp, color = TikTokGray)
                    OutlinedTextField(
                        value = retention,
                        onValueChange = { retention = it },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Hasil Analitik View Count (Total)", fontSize = 11.sp, color = TikTokGray)
                    OutlinedTextField(
                        value = views,
                        onValueChange = { views = it },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TikTokCyan, unfocusedBorderColor = TikTokBorder)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite),
                        border = BorderStroke(1.dp, TikTokBorder)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val finalRetention = retention.toDoubleOrNull() ?: 0.0
                            val finalViews = views.toIntOrNull() ?: 0
                            onSave(title, topic, hook, script, cta, caption, notes, status, item.scheduleTime, finalRetention, finalViews)
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan)
                    ) {
                        Text("Simpan Perubahan", color = TikTokBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ContentDetailDialog(
    item: ContentItem,
    onDismiss: () -> Unit,
    onEdit: (ContentItem) -> Unit,
    onDelete: (ContentItem) -> Unit,
    onStatusChange: (ContentItem, String) -> Unit
) {
    val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.getDefault())
    val formattedTime = sdf.format(Date(item.scheduleTime))

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
            border = BorderStroke(1.dp, TikTokBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Rencana Konten Detail", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TikTokGray)
                    StatusBadge(status = item.status)
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text(text = item.title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TikTokWhite)
                
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Event, contentDescription = null, modifier = Modifier.size(14.dp), tint = TikTokCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = formattedTime, fontSize = 11.sp, color = TikTokCyan, fontWeight = FontWeight.Bold)
                }

                if (item.trendUrlOrTopic.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Topic, contentDescription = null, modifier = Modifier.size(14.dp), tint = TikTokGray)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Topik: ${item.trendUrlOrTopic}", fontSize = 11.sp, color = TikTokWhite)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = TikTokBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Frame parameters
                DetailSection(title = "⚡ AIR VIRAL HOOK", content = item.hook)
                DetailSection(title = "📝 NASKAH (SCRIPT STORYTELLING)", content = item.script)
                DetailSection(title = "📈 AJAKAN / CTA", content = item.cta)
                DetailSection(title = "🏷️ TIKTOK SEO CAPTION & HASHTAGS", content = item.caption)
                DetailSection(title = "📓 CATATAN UMUM", content = item.notes)

                if (item.status == "Completed") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokMutedGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "📈 Hasil Analitik Kinerja", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TikTokCyan)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = "Views Count", fontSize = 10.sp, color = TikTokGray)
                                    Text(text = "%,d Views".format(item.viewCount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                                }
                                Column {
                                    Text(text = "Retention Rate", fontSize = 10.sp, color = TikTokGray)
                                    Text(text = "${item.retentionRate}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TikTokWhite)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = TikTokBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite),
                        border = BorderStroke(1.dp, TikTokBorder)
                    ) {
                        Text("Tutup")
                    }

                    OutlinedButton(
                        onClick = { onEdit(item) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokCyan),
                        border = BorderStroke(1.dp, TikTokCyan)
                    ) {
                        Text("Edit")
                    }

                    Button(
                        onClick = { onDelete(item) },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokMagenta)
                    ) {
                        Text("Hapus", color = TikTokWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSection(title: String, content: String) {
    if (content.isNotBlank()) {
        Column(modifier = Modifier.padding(bottom = 12.dp)) {
            Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TikTokGray, letterSpacing = 0.5.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = TikTokMutedGray,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, TikTokBorder.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = content,
                    fontSize = 12.sp,
                    color = TikTokWhite,
                    modifier = Modifier.padding(10.dp),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// Deleted custom extension
