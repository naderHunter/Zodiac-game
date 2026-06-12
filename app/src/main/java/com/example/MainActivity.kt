package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.*
import com.example.ui.ZodiacViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val viewModel: ZodiacViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(themeId = viewModel.currentThemeId) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                        ZodiacAppContent(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun ZodiacAppContent(viewModel: ZodiacViewModel) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = viewModel.currentScreen,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                "splash" -> SplashScreen(viewModel)
                "main" -> DashboardScreen(viewModel)
                "setup" -> GameSetupScreen(viewModel)
                "reveal" -> RoleRevealScreen(viewModel)
                "game" -> ActiveGameScreen(viewModel)
                "game_over" -> GameOverScreen(viewModel)
                "history" -> HistoryRecordsScreen(viewModel)
                "stats" -> AnalyticsStatsScreen(viewModel)
                "backup" -> CloudBackupScreen(viewModel)
            }
        }

        // Global Announcement Dialog
        viewModel.announcementMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { viewModel.announcementMessage = null },
                confirmButton = {
                    TextButton(onClick = { viewModel.announcementMessage = null }) {
                        Text("متوجه شدم", fontWeight = FontWeight.Bold)
                    }
                },
                title = { Text("اعلام عمومی گرداننده", fontWeight = FontWeight.Bold) },
                text = { Text(msg, fontSize = 16.sp, lineHeight = 24.sp) }
            )
        }
    }
}

// ==========================================
// 1. SPLASH SCREEN
// ==========================================
@Composable
fun SplashScreen(viewModel: ZodiacViewModel) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        delay(2500)
        viewModel.currentScreen = "main"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ZodiacGlowLogo()
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "دستیار صوتی زودیاک",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "هوشمند‌ترین گرداننده بازی مافیا",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(48.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
fun ZodiacGlowLogo() {
    val primaryColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(160.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.width / 2 - 10

        // External circle
        drawCircle(
            color = primaryColor,
            radius = radius,
            style = Stroke(width = 3.dp.toPx())
        )

        // Astrological constellation layout lines
        val dots = 12
        val points = mutableListOf<Offset>()
        for (i in 0 until dots) {
            val angle = i * (2 * Math.PI / dots)
            val dx = center.x + radius * cos(angle).toFloat()
            val dy = center.y + radius * sin(angle).toFloat()
            points.add(Offset(dx, dy))
            drawCircle(
                color = primaryColor,
                radius = 4.dp.toPx(),
                center = Offset(dx, dy)
            )
        }

        // Draw connections inside circle to look like Zodiac
        for (i in 0 until dots step 2) {
            val next = (i + 5) % dots
            drawLine(
                color = primaryColor.copy(alpha = 0.5f),
                start = points[i],
                end = points[next],
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

// ==========================================
// 2. MAIN / DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(viewModel: ZodiacViewModel) {
    Scaffold(
        bottomBar = { SimpleBottomNavigation("main", viewModel) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "گرداننده سناریو زودیاک",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "یک بازی متعادل، خودکار و جذاب را مدیریت کنید",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Main Play Card Banner
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.currentScreen = "setup" }
                    .testTag("start_game_banner"),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(64.dp)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                            .padding(12.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "شروع بازی مافیا جدید",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "توزیع خودکار نقش‌ها، اجرای فاز شب و روز با تایمر هوشمند",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Row Options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardSquareButton(
                    title = "تاریخچه بازی‌ها",
                    sub = "جستجو و فیلتر آرشیو",
                    icon = Icons.Default.List,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.currentScreen = "history" }
                )
                DashboardSquareButton(
                    title = "نمودار پیشرفت",
                    sub = "بررسی هفتگی بردها",
                    icon = Icons.Default.Info, // Use info for stats
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.currentScreen = "stats" }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            DashboardRowButton(
                title = "پشتیبان‌گیری ابری و ایمنی داده‌ها",
                sub = "برون‌بری و بازگردانی ابزار آفلاین پیشرفته",
                icon = Icons.Default.Share,
                color = MaterialTheme.colorScheme.surface,
                onClick = { viewModel.currentScreen = "backup" }
            )

            Spacer(modifier = Modifier.height(30.dp))
            
            // Rules Quick Reference
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "خلاصه نقش‌های سناریو زودیاک",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "• مستقل زودیاک: هر شب زوج یا فرد شلیک می‌کند. او زره پوش است.\n" +
                        "• بمب‌گذار: هر شب بمب می‌گذارد. فردا هدف باید بمب را خنثی کند.\n" +
                        "• شعبده‌باز: نوبت شب هدف را لغو می‌کند.\n" +
                        "• تفنگدار: توزیع تفنگ‌های واقعی و مشقی برای تیراندازی روز بعد.",
                        lineHeight = 22.sp,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardSquareButton(
    title: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(140.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = color),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    sub,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun DashboardRowButton(
    title: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = color),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Column(modifier = Modifier.weight(1.0f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    sub,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ==========================================
// 3. GAME SETUP SCREEN
// ==========================================
@Composable
fun GameSetupScreen(viewModel: ZodiacViewModel) {
    val context = LocalContext.current
    var configTab by remember { mutableStateOf("PLAYERS") } // PLAYERS, ROLES, THEMES

    Scaffold(
        topBar = {
            OptWithBackHeader("تنظیم بازی جدید", onBack = { viewModel.currentScreen = "main" })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Configuration Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabButton(
                    title = "بازیکنان",
                    selected = configTab == "PLAYERS",
                    modifier = Modifier.weight(1f),
                    onClick = { configTab = "PLAYERS" }
                )
                TabButton(
                    title = "نقش‌ها",
                    selected = configTab == "ROLES",
                    modifier = Modifier.weight(1f),
                    onClick = { configTab = "ROLES" }
                )
                TabButton(
                    title = "تم رنگی",
                    selected = configTab == "THEMES",
                    modifier = Modifier.weight(1f),
                    onClick = { configTab = "THEMES" }
                )
            }

            // Scrollable Content
            Box(modifier = Modifier.weight(1.0f)) {
                when (configTab) {
                    "PLAYERS" -> SetupPlayersTab(viewModel)
                    "ROLES" -> SetupRolesTab(viewModel)
                    "THEMES" -> SetupThemesTab(viewModel)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Start Play Button
            Button(
                onClick = {
                    if (viewModel.selectedRolesList.value.size != viewModel.numPlayers) {
                        Toast.makeText(
                            context,
                            "خطا: تعداد نقش‌های انتخابی (${viewModel.selectedRolesList.value.size}) با تعداد بازیکنان (${viewModel.numPlayers}) برابر نیست.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        viewModel.startGameDistribution()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_distribution_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    "توزیع نقش‌ها و شروع بازی",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TabButton(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)) else null
    ) {
        Text(
            title,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SetupPlayersTab(viewModel: ZodiacViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("تعداد بازیکنان: ${viewModel.numPlayers}", fontWeight = FontWeight.Bold)
        Slider(
            value = viewModel.numPlayers.toFloat(),
            onValueChange = {
                val newVal = it.toInt()
                viewModel.numPlayers = newVal
                viewModel.configureDefaultRolesForCount(newVal)
            },
            valueRange = 8f..12f,
            steps = 3,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text("نام‌های بازیکنان به ترتیب صندلی:", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(viewModel.numPlayers) { index ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${index + 1}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(24.dp)
                    )
                    OutlinedTextField(
                        value = viewModel.setupPlayerNames.value.getOrElse(index) { "" },
                        onValueChange = { newVal ->
                            val currentList = viewModel.setupPlayerNames.value.toMutableList()
                            while (currentList.size <= index) {
                                currentList.add("")
                            }
                            currentList[index] = newVal
                            viewModel.setupPlayerNames.value = currentList
                        },
                        placeholder = { Text("نام بازیکن روی صندلی ${index + 1}") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("player_name_input_$index"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            }
        }
    }
}

@Composable
fun SetupRolesTab(viewModel: ZodiacViewModel) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "نقش‌های انتخابی (${viewModel.selectedRolesList.value.size} از ${viewModel.numPlayers} نقش)",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(ZodiacRoles.ALL_ROLES) { role ->
            val countInGame = viewModel.selectedRolesList.value.count { it.name == role.name }
            val isSelected = countInGame > 0

            Card(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(role.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                role.faction,
                                color = when (role.faction) {
                                    "مافیا" -> Color.Red
                                    "زودیاک" -> Color(0xFFB04CFF)
                                    else -> Color(0xFF00E676)
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(
                                        when (role.faction) {
                                            "مافیا" -> Color.Red.copy(alpha = 0.1f)
                                            "زودیاک" -> Color(0xFFB04CFF).copy(alpha = 0.1f)
                                            else -> Color(0xFF00E676).copy(alpha = 0.1f)
                                        },
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            role.description,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSelected) {
                            Text(
                                "تعداد: $countInGame",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleCustomRole(role) }
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.5f
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SetupThemesTab(viewModel: ZodiacViewModel) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("طرح رنگی و استایل گرداننده را خصوصی‌سازی کنید:", fontWeight = FontWeight.Bold)

        ThemeChoiceCard(
            title = "Midnight Dracula (خونین عمیق)",
            desc = "پک کلاسیک صامت با رنگ‌های تیره خونین و تضاد بسیار بالا.",
            themeId = 0,
            active = viewModel.currentThemeId == 0,
            color = Color(0xFFE50914),
            onClick = { viewModel.currentThemeId = 0 }
        )

        ThemeChoiceCard(
            title = "Nebula Emerald (فضای شش ضمیمه)",
            desc = "تم مرموز نجومی ستاره زودیاک با سایه‌های سبز گود زمردی.",
            themeId = 1,
            active = viewModel.currentThemeId == 1,
            color = Color(0xFF00E676),
            onClick = { viewModel.currentThemeId = 1 }
        )

        ThemeChoiceCard(
            title = "Royal Amethyst (یاقوت پادشاهی)",
            desc = "رنگ بنفش کهکشانی برای تداعی فضای تاریک بازی لرد مافیا.",
            themeId = 2,
            active = viewModel.currentThemeId == 2,
            color = Color(0xFFB04CFF),
            onClick = { viewModel.currentThemeId = 2 }
        )
    }
}

@Composable
fun ThemeChoiceCard(title: String, desc: String, themeId: Int, active: Boolean, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        border = BorderStroke(1.5.dp, if (active) color else Color.Transparent),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(color, shape = CircleShape)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(
                    desc,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            RadioButton(selected = active, onClick = onClick)
        }
    }
}

// ==========================================
// 4. ROLE REVEAL SCREEN (Pass & Play safe)
// ==========================================
@Composable
fun RoleRevealScreen(viewModel: ZodiacViewModel) {
    val player = viewModel.players.value.getOrNull(viewModel.currentRevealIndex)

    Scaffold(
        topBar = {
            OptWithBackHeader("اعلام و تایید نقش‌ها", onBack = { viewModel.currentScreen = "setup" })
        }
    ) { innerPadding ->
        if (player != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Player seat
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                ) {
                    Text(
                        "بازیکن ${viewModel.currentRevealIndex + 1} از ${viewModel.players.value.size}",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Hidden/Revealed Card Column
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedVisibility(
                        visible = viewModel.revealLocked,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .size(240.dp)
                                .clickable { viewModel.revealLocked = false }
                                .testTag("unlock_role_card"),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    player.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "برای نمایش نقش خود کلیک کنید",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !viewModel.revealLocked,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .width(280.dp)
                                .padding(12.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            elevation = CardDefaults.cardElevation(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    player.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "نقش شما:",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    player.role.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "جبهه: " + player.role.faction,
                                    fontWeight = FontWeight.Bold,
                                    color = when (player.role.faction) {
                                        "مافیا" -> Color.Red
                                        "زودیاک" -> Color(0xFFB04CFF)
                                        else -> Color(0xFF00E676)
                                    }
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    player.role.description,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = { viewModel.revealLocked = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("پنهان کردن نقش")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (viewModel.currentRevealIndex > 0) {
                                viewModel.currentRevealIndex--
                                viewModel.revealLocked = true
                            }
                        },
                        enabled = viewModel.currentRevealIndex > 0
                    ) {
                        Text("قبلی")
                    }

                    Button(
                        onClick = {
                            if (viewModel.currentRevealIndex < viewModel.players.value.size - 1) {
                                viewModel.currentRevealIndex++
                                viewModel.revealLocked = true
                            } else {
                                // Transition to active Game manager screen
                                viewModel.currentScreen = "game"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            if (viewModel.currentRevealIndex < viewModel.players.value.size - 1) "بعدی"
                            else "ورود به زمین بازی"
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. ACTIVE GAME SCREEN (Rally control)
// ==========================================
@Composable
fun ActiveGameScreen(viewModel: ZodiacViewModel) {
    val context = LocalContext.current
    var showNightWizard by remember { mutableStateOf(false) }
    var selectedPlayerForSpeechNote by remember { mutableStateOf<Player?>(null) }
    var showTimelineLogDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "روز ${viewModel.currentDayNumber}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        if (viewModel.isDayPhase) "فاز روز - استماع صحبت‌ها" else "فاز شب - هدایت گرداننده",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showTimelineLogDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.List, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("وقایع بازی", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    Button(
                        onClick = {
                            if (viewModel.isDayPhase) {
                                showNightWizard = true
                            } else {
                                viewModel.executeNightPhase()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(if (viewModel.isDayPhase) "ورود به شب" else "بیدار کردن شهر")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Speech Timer Controller bar
            ActiveTimerBarWidget(viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            Text("بازیکنان و گزارش سلامت:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1.0f)
            ) {
                items(viewModel.players.value) { player ->
                    PlayerStatusRallyCard(
                        player = player,
                        viewModel = viewModel,
                        onNotesClick = { selectedPlayerForSpeechNote = player }
                    )
                }
            }
        }

        // Night Wizard dialog trigger
        if (showNightWizard) {
            NightWizardSetupDialog(
                viewModel = viewModel,
                onDismiss = { showNightWizard = false },
                onConfirm = {
                    showNightWizard = false
                    viewModel.isDayPhase = false
                    Toast.makeText(context, "فاز شب با موفقیت ثبت شد. تاییدات فاز صبح را کلیک کنید.", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Speech notes & AI analytics popups
        selectedPlayerForSpeechNote?.let { player ->
            SpeechNoteAndAiPopup(
                player = player,
                viewModel = viewModel,
                onDismiss = { selectedPlayerForSpeechNote = null }
            )
        }

        // Timeline game logs popup representation
        if (showTimelineLogDialog) {
            TimelineLogsDialog(
                viewModel = viewModel,
                onDismiss = { showTimelineLogDialog = false }
            )
        }
    }
}

@Composable
fun ActiveTimerBarWidget(viewModel: ZodiacViewModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (viewModel.timerRunning) Color.Green else Color.Red,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (viewModel.activeTimerPlayerName.isEmpty()) "هیچ تایمری فعال نیست" else "صحبت: ${viewModel.activeTimerPlayerName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Text(
                    text = "${viewModel.timerSecondsRemaining} ثانیه",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar
            val totalSec = if (viewModel.activeTimerType == "SPEECH") 60 else 30
            val progress = viewModel.timerSecondsRemaining.toFloat() / totalSec.toFloat()
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Actions Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (viewModel.timerRunning) viewModel.pauseTimer() else viewModel.resumeTimer()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        if (viewModel.timerRunning) "توقف موقت" else "ادامه ده",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Button(
                    onClick = { viewModel.resetTimer() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Text("ریست", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun PlayerStatusRallyCard(player: Player, viewModel: ZodiacViewModel, onNotesClick: () -> Unit) {
    val isDead = player.status != PlayerStatus.ALIVE

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDead) MaterialTheme.colorScheme.surface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDead) Color.Transparent else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Player Seat bubble
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            player.id.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        player.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (isDead) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "(${player.role.name})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Displaying weapon, mute and bomb status indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (player.hasGun != "없음" && player.hasGun.length > 2) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFF9100), modifier = Modifier.size(14.dp))
                        Text("دارای تفنگ ${player.hasGun}", fontSize = 10.sp, color = Color(0xFFFF9100))
                    }
                    if (player.isMutedByMagician) {
                        Text(
                            "ساکت‌شده شعبده‌باز",
                            fontSize = 9.sp,
                            color = Color.Red,
                            modifier = Modifier
                                .background(Color.Red.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    if (player.bombPlaced) {
                        Text(
                            "بمب متصل 💣",
                            fontSize = 9.sp,
                            color = Color.Red,
                            modifier = Modifier
                                .background(Color.Red.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    if (isDead) {
                        Text(
                            "خارج شده: " + when (player.status) {
                                PlayerStatus.DEAD_NIGHT -> "شات شب"
                                PlayerStatus.DEAD_VOTED -> "رای روز"
                                PlayerStatus.DEAD_BOMB -> "بمب ترکید"
                                else -> "خطا حرفه‌ای"
                            },
                            fontSize = 10.sp,
                            color = Color.Red,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            "سالم و زنده",
                            fontSize = 10.sp,
                            color = Color(0xFF00E676),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Quick Actions column
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isDead) {
                    // Speech Timer 60s
                    IconButton(
                        onClick = { viewModel.startTimer(player, "SPEECH") },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }

                    // Challenge Timer 30s
                    IconButton(
                        onClick = { viewModel.startTimer(player, "CHALLENGE") },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape
                            )
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }

                    // Bomb detonation toggle if has bomb
                    if (player.bombPlaced) {
                        Button(
                            onClick = { viewModel.detonateBomb(player, defused = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("انفجار بمب", fontSize = 10.sp)
                        }
                        Button(
                            onClick = { viewModel.detonateBomb(player, defused = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("خنثی", fontSize = 10.sp)
                        }
                    } else {
                        // Regular day exclusion vote out button
                        Button(
                            onClick = { viewModel.voteOutPlayer(player) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("رای خروج", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // AI Speech argument analyzer notes button
                IconButton(
                    onClick = onNotesClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// Dialog: Speech claims & AI reasoning analysis
@Composable
fun SpeechNoteAndAiPopup(player: Player, viewModel: ZodiacViewModel, onDismiss: () -> Unit) {
    var notepadText by remember { mutableStateOf(player.currentSpeechNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    player.currentSpeechNotes = notepadText
                    viewModel.requestAiSpeechAnalysis(player, notepadText)
                },
                enabled = !viewModel.isAiAnalyzing
            ) {
                if (viewModel.isAiAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                } else {
                    Text("شروع تحلیل با هوش مصنوعی (Gemini)")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        },
        title = {
            Text("ثبت ادعا و آنالیز گفتار ${player.name}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "خلاصه صحبت‌ها، جهت‌گیری‌ها یا ادعاهای بازیکن را برای تحلیل استدلال بنویسید:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                OutlinedTextField(
                    value = notepadText,
                    onValueChange = { notepadText = it },
                    placeholder = { Text("مثال: من شهروند دکتر بازی ام، تارگت هام صندلی ۴ و ۶ هستند. به نظرم صندلی ۲ مشکوک بازی می کنه...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    shape = RoundedCornerShape(12.dp)
                )

                // Render dynamic Gemini AI reports
                viewModel.aiAnalysisResult?.let { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("گزارش آنالیز منطق استدلال:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                report,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}

// Dialog: guided checklist of role inputs for the night
@Composable
fun NightWizardSetupDialog(
    viewModel: ZodiacViewModel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val alivePlayers = viewModel.players.value.filter { it.status == PlayerStatus.ALIVE }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("ثبت نهایی وقایع شب و رفتن به فاز روز")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("لغو") }
        },
        title = {
            Text("جادوگر فاز شب (گرداننده)", fontWeight = FontWeight.Bold)
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "بر اساس بیدار شدن نقش‌های شب صندلی‌ها را برای اعمال در صبح انتخاب کنید:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    // 1. Magician (شعبده‌باز)
                    NightRoleSpinnerRow(
                        title = "شعبده‌باز (محرومیت شب صندلی)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedMuteId,
                        onSelect = { viewModel.selectedMuteId = it }
                    )

                    // 2. Bomb thrower
                    NightRoleSpinnerRow(
                        title = "آل کاپون (محل نصب بمب)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedBombId,
                        onSelect = { viewModel.selectedBombId = it }
                    )

                    // 3. Mafia Team shot
                    NightRoleSpinnerRow(
                        title = "شلیک نهایی تفنگ مافیا (شات شب)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedMafiaShotId,
                        onSelect = { viewModel.selectedMafiaShotId = it }
                    )

                    // 4. Zodiac shot
                    NightRoleSpinnerRow(
                        title = "شلیک نهایی قاتل زنجیره‌ای زودیاک",
                        list = alivePlayers,
                        selectedId = viewModel.selectedZodiacShotId,
                        onSelect = { viewModel.selectedZodiacShotId = it }
                    )

                    // 5. Doctor Save
                    NightRoleSpinnerRow(
                        title = "نجات دکتر رضا (پزشک بازی)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedDoctorSaveId,
                        onSelect = { viewModel.selectedDoctorSaveId = it }
                    )

                    // 6. Sniper Target
                    NightRoleSpinnerRow(
                        title = "شلیک تک‌تیرانداز (حرفه‌ای اسنایپر)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedSniperShotId,
                        onSelect = { viewModel.selectedSniperShotId = it }
                    )

                    // 7. Detective checks
                    NightRoleSpinnerRow(
                        title = "استعلام کارآگاه (تحقق هویت)",
                        list = alivePlayers,
                        selectedId = viewModel.selectedDetectiveInquireId,
                        onSelect = {
                            viewModel.selectedDetectiveInquireId = it
                            val target = alivePlayers.find { p -> p.id == it }
                            if (target != null) {
                                viewModel.getInquiryResult(target)
                            }
                        }
                    )

                    // Render Detective Feedback directly
                    viewModel.currentInquiryResult?.let { res ->
                        Text(
                            res,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(6.dp))
                                .padding(8.dp)
                                .fillMaxWidth()
                        )
                    }

                    // 8. Gunner triggers
                    NightRoleSpinnerRow(
                        title = "تفنگدار: اهدای تفنگ جنگی صندلی",
                        list = alivePlayers,
                        selectedId = viewModel.selectedGunnerRealId,
                        onSelect = { viewModel.selectedGunnerRealId = it }
                    )
                    NightRoleSpinnerRow(
                        title = "تفنگدار: اهدای تفنگ مشقی صندلی",
                        list = alivePlayers,
                        selectedId = viewModel.selectedGunnerFakeId,
                        onSelect = { viewModel.selectedGunnerFakeId = it }
                    )
                }
            }
        }
    )
}

@Composable
fun NightRoleSpinnerRow(
    title: String,
    list: List<Player>,
    selectedId: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedPlayer = list.find { it.id == selectedId }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = selectedPlayer?.let { "${it.id}. ${it.name}" } ?: "انتخاب صندلی یا رد کردن فاز",
                    textAlign = TextAlign.Right
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                DropdownMenuItem(
                    text = { Text("هیچ کدام / رد کردن") },
                    onClick = {
                        onSelect(-1)
                        expanded = false
                    }
                )
                list.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.id}. ${p.name}") },
                        onClick = {
                            onSelect(p.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// Popup: historical log events
@Composable
fun TimelineLogsDialog(viewModel: ZodiacViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onDismiss) { Text("متوجه شدم") }
        },
        title = {
            Text("وقایع‌نگار و خاطره بازی زودیاک جاری", fontWeight = FontWeight.Bold)
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                if (viewModel.gameLogTimeline.value.isEmpty()) {
                    Text("هیچ رویدادی تاکنون ثبت نشده است.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(viewModel.gameLogTimeline.value) { item ->
                            Text(
                                "• $item",
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}

// ==========================================
// 6. GAME OVER / FINAL SUMMARY SCREEN
// ==========================================
@Composable
fun GameOverScreen(viewModel: ZodiacViewModel) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF00E676),
                modifier = Modifier.size(96.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "بازی به اتمام رسید!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "برنده کل رقابت:",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (viewModel.announcementMessage?.contains("شهروندان") == true) "شهروندان گرامی"
                        else if (viewModel.announcementMessage?.contains("مافیا") == true) "گروه مخوف مافیا"
                        else "لرد مستقل زودیاک",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        viewModel.announcementMessage ?: "بازی متوازن و عالی خاتمه یافت.",
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Action rows
            Button(
                onClick = {
                    val shareMsg = "من در اپلیکیشن دستیار صوتی زودیاک بازی رو ثبت کردم! \n" +
                                   "برنده بازی: ${viewModel.announcementMessage}\n" +
                                   "ببین کدوم جناح زرنگ‌تر بود اسطوره‌سازان!"
                    val intent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, shareMsg)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(intent, "اشتراک با دوستان"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("share_results_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("اشتراک‌گذاری نتایج نهایی", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { viewModel.currentScreen = "main" },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("بازگشت به منو اصلی")
            }
        }
    }
}

// ==========================================
// 7. HISTORY ARCHIVE LIST SCREEN (Offline Room)
// ==========================================
@Composable
fun HistoryRecordsScreen(viewModel: ZodiacViewModel) {
    val context = LocalContext.current
    val games by viewModel.dbGames.collectAsStateWithLifecycle()
    val filteredGames = viewModel.getFilteredGames()

    Scaffold(
        topBar = {
            OptWithBackHeader("آرشیو مسابقات زودیاک", onBack = { viewModel.currentScreen = "main" })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Search Input Row
            OutlinedTextField(
                value = viewModel.historySearchQuery,
                onValueChange = { viewModel.historySearchQuery = it },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("جستجوی نقش‌ها، بازی‌ها یا تاریخچه...") },
                modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Filter faction
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterTabButton(
                    title = "همه",
                    selected = viewModel.historyFilterFaction == "ALL",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.historyFilterFaction = "ALL" }
                )
                FilterTabButton(
                    title = "شهروند",
                    selected = viewModel.historyFilterFaction == "شهروندان",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.historyFilterFaction = "شهروندان" }
                )
                FilterTabButton(
                    title = "مافیا",
                    selected = viewModel.historyFilterFaction == "مافیا",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.historyFilterFaction = "مافیا" }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // List history
            if (filteredGames.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "هیچ مسابقه‌ای یافت نشد. اولین رقابت را ثبت کنید!",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredGames) { record ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "برنده: ${record.winnerFaction}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        viewModel.formatGameDate(record.timestamp),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "تعداد بازیکنان: ${record.playerCount} نفر",
                                    fontSize = 12.sp
                                )

                                val timelineList = GameSerialization.jsonToLog(record.actionsLogJson)
                                if (timelineList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "خلاصه وقایع ثبت شده: ${timelineList.size} رویداد مهم",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            val logData = "جزئیات بازی زودیاک:\n" +
                                                          "تاریخ: ${viewModel.formatGameDate(record.timestamp)}\n" +
                                                          "تعداد: ${record.playerCount}\n" +
                                                          "جناح برنده: ${record.winnerFaction}\n" +
                                                          "وقایع: \n" + timelineList.take(5).joinToString("\n")
                                            val intent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, logData)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(intent, "ارسال بازی"))
                                        },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("اشتراک‌گذاری وقایع", fontSize = 11.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            viewModel.deleteGame(record.id)
                                            Toast.makeText(context, "بازی با موفقیت حذف شد.", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("حذف", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterTabButton(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
        modifier = modifier,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            title,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

// ==========================================
// 8. WEEKLY ANALYTICS / PROGRESS CHART SCREEN
// ==========================================
@Composable
fun AnalyticsStatsScreen(viewModel: ZodiacViewModel) {
    val analytics = viewModel.getWeeklyAnalytics()
    val totalGames = analytics.values.sum()

    Scaffold(
        topBar = {
            OptWithBackHeader("نمودار پیشرفت هفتگی", onBack = { viewModel.currentScreen = "main" })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("آمار برد جناح‌های بازی", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(
                "نمودار آماری پیروزی‌های تیم‌ها در مسابقات شما:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            // Canvas drawn stats chart
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .padding(vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (totalGames == 0) {
                        Text(
                            "داده‌ای برای تمثیل نمودار یافت نشد. چند بازی انجام دهید و ثبت کنید!",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    } else {
                        // Custom Canvas Chart
                        Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                            val w = size.width
                            val h = size.height
                            val citizenWins = analytics["شهروندان"] ?: 0
                            val mafiaWins = analytics["مافیا"] ?: 0
                            val zodiacWins = analytics["زودیاک"] ?: 0

                            val maxWin = maxOf(citizenWins, mafiaWins, zodiacWins, 1).toFloat()

                            val colWidth = w / 5
                            val gap = w / 15

                            // 1. Citizen Bar
                            val cHeight = (citizenWins / maxWin) * (h - 40f)
                            drawRect(
                                color = Color(0xFF00E676),
                                size = androidx.compose.ui.geometry.Size(colWidth, cHeight),
                                topLeft = Offset(gap, h - cHeight)
                            )

                            // 2. Mafia Bar
                            val mHeight = (mafiaWins / maxWin) * (h - 40f)
                            drawRect(
                                color = Color.Red,
                                size = androidx.compose.ui.geometry.Size(colWidth, mHeight),
                                topLeft = Offset(gap * 2 + colWidth, h - mHeight)
                            )

                            // 3. Zodiac Bar
                            val zHeight = (zodiacWins / maxWin) * (h - 40f)
                            drawRect(
                                color = Color(0xFFB04CFF),
                                size = androidx.compose.ui.geometry.Size(colWidth, zHeight),
                                topLeft = Offset(gap * 3 + colWidth * 2, h - zHeight)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Legends indicators
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            ChartLegendItem("شهروندان (${analytics["شهروندان"]})", Color(0xFF00E676))
                            ChartLegendItem("مافیا (${analytics["مافیا"]})", Color.Red)
                            ChartLegendItem("زودیاک (${analytics["زودیاک"]})", Color(0xFFB04CFF))
                        }
                    }
                }
            }

            // Statistics Summary layout
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("خلاصه عملکرد", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("کل بازی‌های ثبت شده: $totalGames مسابقه")
                    Spacer(modifier = Modifier.height(4.dp))
                    val winPercentage = if (totalGames > 0) ((analytics["شهروندان"] ?: 0) * 100) / totalGames else 0
                    Text("نرخ پیروزی شهروندان: $winPercentage%")
                    Spacer(modifier = Modifier.height(4.dp))
                    val mafiaWinRate = if (totalGames > 0) ((analytics["مافیا"] ?: 0) * 100) / totalGames else 0
                    Text("نرخ پیروزی مافیا: $mafiaWinRate%")
                }
            }
        }
    }
}

@Composable
fun ChartLegendItem(title: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).background(color, shape = CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ==========================================
// 9. CLOUD BACKUP SCREEN (Reliability)
// ==========================================
@Composable
fun CloudBackupScreen(viewModel: ZodiacViewModel) {
    val clipboardManager = LocalClipboardManager.current
    var inputBackupJson by remember { mutableStateOf("") }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            OptWithBackHeader("درگاه پشتیان‌گیری ابری مستقل", onBack = { viewModel.currentScreen = "main" })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "ایمنی داده‌ها و بازیابی بی دغدغه",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "جهت جلوگیری از پاک شدن رکوردهای بازی در فواصل زمانی مختلف یا هنگام خرابی تلفن، رونوشت پشتیبان را ذخیره و بازگردانی کنید:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                lineHeight = 20.sp
            )

            // Dynamic Backup Export card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("پشتیان‌گیری ابری و دریافت رونوشت", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "با کلیک روی دکمه زیر، فایل پشتیبان به صورت متنی در حافظه کپی می‌شود. آن را در محل مناسب یا نوت گوشی ذخیره کنید.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val jsonBackup = viewModel.exportBackup()
                            clipboardManager.setText(AnnotatedString(jsonBackup))
                            Toast.makeText(context, "کد بک‌آپ با موفقیت در کلیپ‌بورد کپی شد!", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("دریافت رونوشت کل حافظه")
                    }
                }
            }

            // Restore card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("بازگردانی رونوشت پشتیبان", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputBackupJson,
                        onValueChange = { inputBackupJson = it },
                        placeholder = { Text("کد بک‌آپ کپی شده را اینجا پیست کنید...") },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (inputBackupJson.trim().isEmpty()) {
                                Toast.makeText(context, "لطفاً ابتدا کد را وارد کنید.", Toast.LENGTH_SHORT).show()
                            } else {
                                val success = viewModel.restoreBackup(inputBackupJson)
                                if (success) {
                                    Toast.makeText(context, "بازگرانی بک‌آپ با موفقیت انجام پذیرفت!", Toast.LENGTH_SHORT).show()
                                    inputBackupJson = ""
                                } else {
                                    Toast.makeText(context, "خطا: کد بک‌آپ معتبر نیست.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("شروع بازگردانی بازی‌ها")
                    }
                }
            }
        }
    }
}


// ==========================================
// CENTRALIZED GENERIC REUSABLE WIDGETS
// ==========================================

@Composable
fun OptWithBackHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SimpleBottomNavigation(currentNav: String, viewModel: ZodiacViewModel) {
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        NavigationBarItem(
            selected = currentNav == "main",
            onClick = { viewModel.currentScreen = "main" },
            icon = { Icon(imageVector = Icons.Default.Home, contentDescription = null) },
            label = { Text("خانه/لابی") }
        )
        NavigationBarItem(
            selected = currentNav == "history",
            onClick = { viewModel.currentScreen = "history" },
            icon = { Icon(imageVector = Icons.Default.List, contentDescription = null) },
            label = { Text("بازی‌های قبلی") }
        )
        NavigationBarItem(
            selected = currentNav == "stats",
            onClick = { viewModel.currentScreen = "stats" },
            icon = { Icon(imageVector = Icons.Default.Info, contentDescription = null) },
            label = { Text("پیشرفت") }
        )
    }
}
