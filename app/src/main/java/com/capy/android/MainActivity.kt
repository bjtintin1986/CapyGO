package com.capy.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CapyApp() }
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF8B5E3C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E3D0),
    onPrimaryContainer = Color(0xFF3A2412),
    secondary = Color(0xFF5E6B50),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4ECD7),
    onSecondaryContainer = Color(0xFF2C3524),
    background = Color(0xFFFBF6EF),
    surface = Color(0xFFFFFBF5),
    surfaceVariant = Color(0xFFF0E7DB),
    onSurfaceVariant = Color(0xFF5A4E41),
    outline = Color(0xFF8E8071),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0BC94),
    onPrimary = Color(0xFF452B14),
    primaryContainer = Color(0xFF5E4227),
    onPrimaryContainer = Color(0xFFF7E6D2),
    secondary = Color(0xFFBCC9AA),
    onSecondary = Color(0xFF2A3321),
    secondaryContainer = Color(0xFF404A35),
    onSecondaryContainer = Color(0xFFE4ECD7),
    background = Color(0xFF15120E),
    surface = Color(0xFF1E1A15),
    surfaceVariant = Color(0xFF2E2820),
    onSurfaceVariant = Color(0xFFD9CFC2),
    outline = Color(0xFF9A8D7E),
    error = Color(0xFFF2B8B5)
)

@Composable
internal fun CapyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

private val timeFmt = DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault())
private val hmFmt = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

private fun parseTime(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return try {
        Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(iso).toInstant().toEpochMilli()
        } catch (_: Exception) {
            null
        }
    }
}

private fun relTime(iso: String?): String {
    val t = parseTime(iso) ?: return ""
    val diff = System.currentTimeMillis() - t
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000} 分钟前"
        diff < 86_400_000 -> "${diff / 3_600_000} 小时前"
        else -> timeFmt.format(Instant.ofEpochMilli(t))
    }
}

private fun statusLabel(status: String): String = when (status) {
    "working" -> "工作中"
    "waiting" -> "等待中"
    "idle" -> "空闲"
    "failed" -> "失败"
    "archived" -> "已归档"
    else -> status.ifBlank { "未知" }
}

private fun statusColor(status: String): Color = when (status) {
    "working" -> Color(0xFF3C8D40)
    "waiting" -> Color(0xFFC2831A)
    "failed" -> Color(0xFFD03D33)
    "archived" -> Color(0xFF7D7D7D)
    else -> Color(0xFF5B7FB0)
}

@Composable
private fun StatusBadge(status: String) {
    val c = statusColor(status)
    Surface(
        color = c.copy(alpha = 0.16f),
        contentColor = c,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            statusLabel(status),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CapyLogo(size: Int = 72) {
    Image(
        painter = painterResource(R.drawable.ic_capy_logo),
        contentDescription = "Capy",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.24).dp))
    )
}

@Composable
private fun CapyApp() {
    val vm: AppViewModel = viewModel()
    val s by vm.state.collectAsState()
    CapyTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val key = s.apiKey
            when {
                key == null -> LoginScreen(s, vm)
                s.openThreadId != null -> ThreadScreen(s, vm)
                else -> HomeScreen(s, vm)
            }
        }
    }
}

@Composable
internal fun LoginScreen(s: UiState, vm: UiActions) {
    var email by rememberSaveable { mutableStateOf(s.email) }
    var code by rememberSaveable { mutableStateOf("") }
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var showManual by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val soft = Color(0xFF8B5E3C)
            drawCircle(soft.copy(alpha = 0.07f), radius = size.width * 0.55f, center = Offset(size.width * 0.95f, size.height * 0.05f))
            drawCircle(soft.copy(alpha = 0.05f), radius = size.width * 0.45f, center = Offset(size.width * 0.05f, size.height * 0.95f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CapyLogo(76)
            Spacer(Modifier.height(16.dp))
            Text(
                "Capy",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "随时随地管理你的 Capy 会话",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(26.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("邮箱") },
                        singleLine = true,
                        enabled = !s.loginBusy,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { vm.sendCode(email) },
                        enabled = !s.loginBusy && email.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (s.loginBusy && !s.codeSent) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("发送验证码")
                        }
                    }

                    if (s.codeSent) {
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("验证码") },
                            singleLine = true,
                            enabled = !s.loginBusy,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.verifyCode(code) },
                            enabled = !s.loginBusy && code.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            if (s.loginBusy) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("验证并登录")
                            }
                        }
                    }

                    if (s.loginError != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                s.loginError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = { showManual = !showManual }) {
                Text(if (showManual) "收起 API Key 登录" else "使用 API Key 登录")
            }
            if (showManual) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp)) {
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Capy API Key") },
                            singleLine = true,
                            enabled = !s.loginBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { vm.loginWithKey(apiKeyInput) },
                            enabled = !s.loginBusy && apiKeyInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("使用 API Key 登录")
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "登录后自动签发 API Key，仅保存在本机",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(s: UiState, vm: UiActions, autoRefresh: Boolean = true) {
    var showNew by remember { mutableStateOf(false) }

    if (autoRefresh) {
        LaunchedEffect(s.selectedProjectId) {
            while (true) {
                delay(8000)
                if (s.selectedProjectId != null) vm.refreshThreads()
            }
        }
    }

    val activeCount = s.threads.count { it.displayStatus == "working" || it.displayStatus == "waiting" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_capy_logo),
                            contentDescription = "Capy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Capy 会话", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (s.threads.isNotEmpty()) {
                                Text(
                                    if (activeCount > 0) "${s.threads.size} 个会话 · $activeCount 个进行中" else "${s.threads.size} 个会话",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { vm.refreshAll() }) { Text("刷新") }
                    TextButton(onClick = { vm.logout() }) { Text("退出") }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    vm.clearCreateError()
                    showNew = true
                },
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("＋ 新建会话", fontWeight = FontWeight.SemiBold)
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (s.projects.isNotEmpty()) {
                if (s.projects.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(s.projects, key = { it.id }) { p ->
                            FilterChip(
                                selected = p.id == s.selectedProjectId,
                                onClick = { vm.selectProject(p.id) },
                                label = { Text(p.name) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "项目 · ${s.projects.first().name}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            when {
                s.homeError != null && s.threads.isEmpty() -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.homeError, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { vm.refreshAll() }, shape = RoundedCornerShape(14.dp)) { Text("重试") }
                    }
                }
                s.homeLoading && s.threads.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                s.threads.isEmpty() -> {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CapyLogo(56)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (s.projects.isEmpty()) "没有可访问的项目" else "还没有会话",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (s.projects.isEmpty()) "请在 Capy 网页端创建项目" else "点击右下角「新建会话」开始",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(s.threads, key = { it.id }) { t -> ThreadCard(t) { vm.openThread(t.id) } }
                    }
                }
            }
        }
    }

    if (showNew) {
        NewThreadDialog(s, vm) { showNew = false }
    }
}

@Composable
private fun ThreadCard(t: ThreadItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(statusColor(t.displayStatus).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    t.title.trim().take(1).uppercase().ifEmpty { "C" },
                    color = statusColor(t.displayStatus),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.title.ifBlank { "未命名会话" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(t.displayStatus)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        relTime(t.updatedAt ?: t.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun NewThreadDialog(s: UiState, vm: UiActions, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var model by remember { mutableStateOf<ModelItem?>(null) }
    var menu by remember { mutableStateOf(false) }
    val project = s.projects.firstOrNull { it.id == s.selectedProjectId }

    AlertDialog(
        onDismissRequest = { if (!s.createBusy) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("新建会话", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (project != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            "项目 · ${project.name}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Box {
                    OutlinedButton(
                        onClick = { menu = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "模型：${model?.name ?: "默认"}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("默认（不指定）") },
                            onClick = {
                                model = null
                                menu = false
                            }
                        )
                        s.models.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.name) },
                                onClick = {
                                    model = m
                                    menu = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("发给 Capy 的消息") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (s.createError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(s.createError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !s.createBusy && text.isNotBlank() && project != null,
                shape = RoundedCornerShape(14.dp),
                onClick = {
                    if (project != null) {
                        vm.createThread(project.id, model?.id, text) { onDismiss() }
                    }
                }
            ) {
                if (s.createBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("创建")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !s.createBusy) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThreadScreen(s: UiState, vm: UiActions, autoRefresh: Boolean = true) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var showRename by remember { mutableStateOf(false) }

    if (autoRefresh) {
        LaunchedEffect(s.openThreadId) {
            while (true) {
                delay(2000)
                vm.refreshThread()
            }
        }
        LaunchedEffect(s.messages.size) {
            if (s.messages.isNotEmpty()) {
                listState.animateScrollToItem(s.messages.lastIndex)
            }
        }
    }

    val title = s.thread?.title?.takeIf { it.isNotBlank() } ?: "会话"
    val status = s.thread?.displayStatus ?: ""

    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (status.isNotBlank()) {
                        Text(
                            statusLabel(status),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor(status)
                        )
                    }
                }
            },
            navigationIcon = { TextButton(onClick = { vm.closeThread() }) { Text("‹ 返回") } },
            actions = {
                if (status == "working" || status == "waiting") {
                    TextButton(onClick = { vm.interrupt() }) { Text("停止", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = { showRename = true }) { Text("重命名") }
            }
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                s.threadLoading && s.messages.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                s.threadError != null && s.messages.isEmpty() -> {
                    Column(
                        Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.threadError, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { vm.refreshThread() }, shape = RoundedCornerShape(14.dp)) { Text("重试") }
                    }
                }
                s.messages.isEmpty() -> {
                    Text(
                        "暂无消息",
                        Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(s.messages, key = { it.id }) { m -> MessageBubble(m) }
                    }
                }
            }
        }

        if (s.threadError != null && s.messages.isNotEmpty()) {
            Text(
                s.threadError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        Surface(
            modifier = Modifier.navigationBarsPadding(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("发消息给 Capy…") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = input.isNotBlank() && !s.sending,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.height(50.dp),
                    onClick = {
                        val t = input
                        input = ""
                        vm.sendMessage(t)
                    }
                ) {
                    if (s.sending) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("发送")
                    }
                }
            }
        }
    }

    if (showRename) {
        var newTitle by remember { mutableStateOf(s.thread?.title?.takeIf { it.isNotBlank() } ?: "") }
        AlertDialog(
            onDismissRequest = { showRename = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("重命名会话", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    label = { Text("标题") },
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        vm.rename(newTitle)
                        showRename = false
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun MessageBubble(m: MessageItem) {
    val isUser = m.source == "user"
    val ts = parseTime(m.createdAt)
    if (m.source == "tool" || m.source == "system") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    m.text,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (!isUser) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("C", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
            Column(
                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 16.dp, topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    ),
                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                    shadowElevation = if (isUser) 0.dp else 1.dp
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        if (!isUser) {
                            Text(
                                m.authorName ?: "Capy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(m.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (ts != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        hmFmt.format(Instant.ofEpochMilli(ts)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
