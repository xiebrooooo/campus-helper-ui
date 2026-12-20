package com.xiebro.campushelper

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CampusApp() {
    val context = LocalContext.current
    val controller = remember { ThemeController(colorSchemeMode = ColorSchemeMode.System) }
    var accounts by remember { mutableStateOf(AccountStore.load(context)) }
    var results by remember { mutableStateOf<Map<Platform, List<SignResult>>>(emptyMap()) }
    var lastSign by remember { mutableStateOf<Map<Platform, Long>>(emptyMap()) }
    var skipToday by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var signPlatformIndex by rememberSaveable { mutableIntStateOf(0) }
    var coursePlatformIndex by rememberSaveable { mutableIntStateOf(0) }
    var accountFilterIndex by rememberSaveable { mutableIntStateOf(0) }
    var showEditor by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var deletingAccount by remember { mutableStateOf<Account?>(null) }
    var signDialogPlatform by remember { mutableStateOf<Platform?>(null) }
    var detailCourse by remember { mutableStateOf<Course?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var runningPlatform by remember { mutableStateOf<Platform?>(null) }
    var rainLoginAccount by remember { mutableStateOf<Account?>(null) }
    var rainLoginTick by remember { mutableIntStateOf(0) }
    var editorInitialPlatform by remember { mutableStateOf(Platform.XI) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf<Float?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val backdrop = rememberLayerBackdrop()

    fun toast(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    fun updateAccounts(list: List<Account>) {
        accounts = list
        AccountStore.save(context, list)
    }

    // 已登录的雨课堂账号：把服务器返回的真实姓名同步到本地账号显示
    LaunchedEffect(Unit) {
        val synced = accounts.map { a ->
            if (a.platform == Platform.RAIN) {
                val session = RainSession.load(context, a.id)
                if (session != null) {
                    val targetName = if (isPlaceholderName(a.name)) {
                        meaningfulRainName(session.name, session.uid)
                    } else {
                        a.name
                    }
                    val targetNumber = session.uid.ifBlank { a.number }
                    a.copy(
                        name = if (targetName.isNotBlank()) targetName else a.name,
                        number = targetNumber,
                    )
                } else {
                    a
                }
            } else {
                a
            }
        }
        if (synced != accounts) {
            accounts = synced
            AccountStore.save(context, synced)
        }
    }

    // 启动 3 秒后静默检查 GitHub Release
    LaunchedEffect(Unit) {
        delay(3000)
        try {
            val info = UpdateManager.check(context)
            if (info != null) {
                updateInfo = info
                showUpdateDialog = true
            }
        } catch (_: Exception) {
            // 静默检查失败不打扰
        }
    }

    fun startSign(platform: Platform, qrCode: String = "") {
        val enabled = accounts.filter { it.platform == platform && it.enabled }
        if (enabled.isEmpty()) {
            toast("没有可用的${platform.shortLabel}账号，请先在账号页添加")
            return
        }
        runningPlatform = platform

        if (platform == Platform.RAIN) {
            val loggedIn = enabled.filter { RainSession.has(context, it.id) }
            if (loggedIn.isEmpty()) {
                runningPlatform = null
                toast("请先给雨课堂账号扫码登录")
                return
            }
            if (qrCode.isBlank()) {
                runningPlatform = null
                toast("请粘贴雨课堂签到二维码链接")
                return
            }
            scope.launch {
                val list = withContext(Dispatchers.IO) {
                    loggedIn.map { a ->
                        val session = RainSession.load(context, a.id)
                        if (session == null) {
                            SignResult(a.name.ifBlank { a.number }, false, "未登录雨课堂", demo = false)
                        } else {
                            val r = RainClient.scanAndCheckIn(session.cookies, session.uid, qrCode.trim())
                            SignResult(a.name.ifBlank { a.number }, r.ok, r.detail, demo = false)
                        }
                    }
                }
                results = results + (platform to list)
                lastSign = lastSign + (platform to System.currentTimeMillis())
                runningPlatform = null
                val okCount = list.count { it.ok }
                toast("雨课堂签到完成：成功 $okCount / ${list.size}")
            }
            return
        }

        scope.launch {
            delay(650)
            val list = enabled.map { a ->
                SignResult(
                    account = a.name.ifBlank { a.number },
                    ok = true,
                    detail = "签到成功（界面演示，接口待接入）",
                    demo = true,
                )
            }
            results = results + (platform to list)
            lastSign = lastSign + (platform to System.currentTimeMillis())
            runningPlatform = null
            toast("签到完成：${list.size} 个账号（演示）")
        }
    }

    val signPlatform = Platform.entries[signPlatformIndex.coerceIn(0, Platform.entries.size - 1)]
    val coursePlatforms = listOf(Platform.CHAOXING, Platform.RAIN)
    val coursePlatform = coursePlatforms[coursePlatformIndex.coerceIn(0, coursePlatforms.size - 1)]

    MiuixTheme(controller = controller) {
        val colors = MiuixTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.surface)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        AppTopBar(
                            tab = tab,
                            subtitle = when (tab) {
                                0 -> signPlatform.label
                                1 -> coursePlatform.label
                                else -> "仅保存在本机"
                            },
                            onSettings = { showSettings = true },
                            onRefresh = { toast("课程同步接口待接入") },
                            onAdd = {
                                editingAccount = null
                                editorInitialPlatform = Platform.entries[accountFilterIndex.coerceIn(0, 2)]
                                showEditor = true
                            },
                        )
                    },
                ) { padding ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (tab) {
                            0 -> SignInPage(
                                platform = signPlatform,
                                platforms = Platform.entries,
                                accounts = accounts,
                                results = results[signPlatform].orEmpty(),
                                lastSign = lastSign[signPlatform],
                                skipToday = skipToday,
                                running = runningPlatform == signPlatform,
                                onPlatformChange = { signPlatformIndex = it },
                                onSkipTodayChange = { skipToday = it },
                                onStart = {
                                    if (signPlatform == Platform.RAIN &&
                                        accounts.none { it.platform == Platform.RAIN && it.enabled && RainSession.has(context, it.id) }
                                    ) {
                                        toast("请先给雨课堂账号扫码登录")
                                    } else {
                                        signDialogPlatform = signPlatform
                                    }
                                },
                                onOpenAccounts = {
                                    tab = 2
                                    accountFilterIndex = signPlatform.ordinal.coerceIn(0, 2)
                                },
                                rainLoginTick = rainLoginTick,
                                onRainLogin = { rainLoginAccount = it },
                            )

                            1 -> CoursesPage(
                                platform = coursePlatform,
                                platforms = coursePlatforms,
                                onPlatformChange = { coursePlatformIndex = it },
                                onCourseClick = { detailCourse = it },
                                onRefresh = { toast("课程同步接口待接入") },
                            )

                            else -> AccountsPage(
                                accounts = accounts,
                                filterIndex = accountFilterIndex,
                                onFilterChange = { accountFilterIndex = it },
                                onAdd = { platform ->
                                    editingAccount = null
                                    editorInitialPlatform = platform
                                    showEditor = true
                                },
                                onEdit = { editingAccount = it },
                                onToggle = { account, enabled ->
                                    updateAccounts(accounts.map {
                                        if (it.id == account.id) it.copy(enabled = enabled) else it
                                    })
                                },
                                onDelete = { deletingAccount = it },
                            )
                        }
                    }
                }
            }

            GlassNavigationBar(
                items = listOf(
                    GlassNavigationItem(AppIcons.CheckCircle, "签到", "签到"),
                    GlassNavigationItem(AppIcons.Book, "课程", "课程"),
                    GlassNavigationItem(AppIcons.Person, "账号", "账号"),
                ),
                selectedIndex = tab,
                onSelect = { tab = it },
                backdrop = backdrop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            )

            SnackbarHost(
                snackbarHostState,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 88.dp)
            )
        }

        if (showEditor) {
            AccountEditorDialog(
                account = editingAccount,
                initialPlatform = editorInitialPlatform,
                onDismiss = { showEditor = false },
                onSave = { account ->
                    val exists = accounts.any { it.id == account.id }
                    updateAccounts(
                        if (exists) accounts.map { if (it.id == account.id) account else it }
                        else accounts + account
                    )
                    showEditor = false
                    toast(if (exists) "已更新账号" else "已添加账号")
                },
            )
        }

        deletingAccount?.let { account ->
            ConfirmDeleteDialog(
                account = account,
                onDismiss = { deletingAccount = null },
                onConfirm = {
                    updateAccounts(accounts.filterNot { it.id == account.id })
                    deletingAccount = null
                    toast("已删除账号")
                },
            )
        }

        signDialogPlatform?.let { platform ->
            SignCodeDialog(
                platform = platform,
                onDismiss = { signDialogPlatform = null },
                onConfirm = { code ->
                    signDialogPlatform = null
                    startSign(platform, code)
                },
            )
        }

        rainLoginAccount?.let { account ->
            RainQrLoginDialog(
                account = account,
                onDismiss = { rainLoginAccount = null },
                onSuccess = { user ->
                    val displayName = meaningfulRainName(user.name, user.uid)
                    val displayNumber = user.phone.ifBlank { user.uid }.ifBlank { account.number }
                    updateAccounts(
                        accounts.map {
                            if (it.id == account.id) {
                                it.copy(name = displayName, number = displayNumber)
                            } else {
                                it
                            }
                        }
                    )
                    rainLoginAccount = null
                    rainLoginTick++
                    toast("${displayName.ifBlank { displayNumber }} 雨课堂登录成功")
                },
            )
        }

        detailCourse?.let { course ->
            CourseDetailDialog(course = course, onDismiss = { detailCourse = null })
        }

        if (showSettings) {
            SettingsDialog(
                skipToday = skipToday,
                onSkipTodayChange = { skipToday = it },
                onCheckUpdate = {
                    showSettings = false
                    scope.launch {
                        try {
                            val info = UpdateManager.check(context)
                            if (info == null) {
                                toast("已经是最新版本")
                            } else {
                                updateInfo = info
                                showUpdateDialog = true
                            }
                        } catch (e: Exception) {
                            toast("检查更新失败：${e.message ?: "网络异常"}")
                        }
                    }
                },
                onClearResults = {
                    results = emptyMap()
                    lastSign = emptyMap()
                    showSettings = false
                    toast("已清空签到记录")
                },
                onDismiss = { showSettings = false },
            )
        }
        if (showUpdateDialog && updateInfo != null) {
            UpdateDialog(
                info = updateInfo!!,
                progress = updateProgress,
                onDismiss = {
                    if (updateProgress == null) showUpdateDialog = false
                },
                onInstall = {
                    val info = updateInfo ?: return@UpdateDialog
                    if (!UpdateManager.canInstall(context)) {
                        UpdateManager.openInstallSettings(context)
                        toast("请先允许安装未知应用，再回来点检查更新")
                    } else {
                        scope.launch {
                            updateProgress = 0f
                            try {
                                val file = UpdateManager.download(context, info) { received, total ->
                                    if (total > 0) {
                                        mainHandler.post {
                                            updateProgress = (received.toFloat() / total).coerceIn(0f, 1f)
                                        }
                                    }
                                }
                                updateProgress = null
                                showUpdateDialog = false
                                UpdateManager.install(context, file)
                            } catch (e: Exception) {
                                updateProgress = null
                                toast("更新失败：${e.message ?: "网络异常"}")
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun AppTopBar(
    tab: Int,
    subtitle: String,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onAdd: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    SmallTopAppBar(
        title = when (tab) {
            0 -> "签到"
            1 -> "课程"
            else -> "账号"
        },
        subtitle = subtitle,
        actions = {
            when (tab) {
                0 -> IconButton(onClick = onSettings) {
                    Icon(AppIcons.Settings, "设置", tint = colors.onSurface)
                }
                1 -> IconButton(onClick = onRefresh) {
                    Icon(AppIcons.Refresh, "刷新", tint = colors.onSurface)
                }
                else -> IconButton(onClick = onAdd) {
                    Icon(AppIcons.Add, "添加账号", tint = colors.primary)
                }
            }
        },
    )
}

@Composable
private fun SignInPage(
    platform: Platform,
    platforms: List<Platform>,
    accounts: List<Account>,
    results: List<SignResult>,
    lastSign: Long?,
    skipToday: Boolean,
    running: Boolean,
    onPlatformChange: (Int) -> Unit,
    onSkipTodayChange: (Boolean) -> Unit,
    onStart: () -> Unit,
    onOpenAccounts: () -> Unit,
    rainLoginTick: Int,
    onRainLogin: (Account) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val platformAccounts = accounts.filter { it.platform == platform }
    val enabledCount = platformAccounts.count { it.enabled }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabRow(
            tabs = platforms.map { it.shortLabel },
            selectedTabIndex = platform.ordinal,
            onTabSelected = onPlatformChange,
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = platform.label,
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                Text(
                    text = "共 ${platformAccounts.size} 个账号，$enabledCount 个参与签到。账号仅保存在本机，不会上传服务器。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                if (lastSign != null) {
                    Text(
                        text = "上次签到：${formatTime(lastSign)}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }

        if (platform == Platform.RAIN && platformAccounts.isNotEmpty()) {
            key(rainLoginTick) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "雨课堂账号登录",
                            style = MiuixTheme.textStyles.title4,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "用微信扫码登录后，该账号才能扫描签到二维码。",
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                        platformAccounts.forEach { account ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = account.name.ifBlank { account.number },
                                        style = MiuixTheme.textStyles.body1,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = if (RainSession.has(context, account.id)) "已登录" else "未登录",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (RainSession.has(context, account.id)) colors.primary else colors.onSurfaceVariantSummary,
                                    )
                                }
                                Button(
                                    onClick = { onRainLogin(account) },
                                    colors = if (RainSession.has(context, account.id)) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColorsPrimary(),
                                ) {
                                    Text(
                                        text = if (RainSession.has(context, account.id)) "重新登录" else "扫码登录",
                                        color = if (RainSession.has(context, account.id)) colors.onSurface else colors.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (platform != Platform.RAIN && platformAccounts.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "本地${platform.shortLabel}账号",
                        style = MiuixTheme.textStyles.title4,
                        color = colors.onSurface,
                    )
                    platformAccounts.forEach { account ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = account.name.ifBlank { account.number },
                                    style = MiuixTheme.textStyles.body1,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = account.number.ifBlank { "未填写账号" },
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                            Text(
                                text = if (account.enabled) "参与签到" else "已停用",
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (account.enabled) colors.primary else colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            enabled = !running,
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(
                text = when {
                    running -> "签到中…"
                    else -> "扫码签到"
                },
                color = colors.onPrimary,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column {
                SwitchPreference(
                    checked = skipToday,
                    onCheckedChange = onSkipTodayChange,
                    title = "跳过今日已有记录",
                    summary = "提交前查一次当天记录，避免重复打卡",
                )
            }
        }

        if (platformAccounts.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Person,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = colors.primary,
                    )
                    Text(
                        text = "还没有${platform.shortLabel}账号",
                        style = MiuixTheme.textStyles.headline1,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "先在账号页添加本地账号，再回来签到。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Button(
                        onClick = onOpenAccounts,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("去账号页添加", color = colors.onPrimary)
                    }
                }
            }
        } else if (results.isNotEmpty()) {
            Text(
                text = "最近一次结果",
                style = MiuixTheme.textStyles.title4,
                color = colors.onSurface,
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    results.forEach { result ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (result.ok) AppIcons.CheckCircle else AppIcons.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = if (result.ok) colors.primary else colors.error,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = result.account,
                                    style = MiuixTheme.textStyles.body1,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = result.detail,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                            if (result.demo) {
                                Text(
                                    text = "演示",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoursesPage(
    platform: Platform,
    platforms: List<Platform>,
    onPlatformChange: (Int) -> Unit,
    onCourseClick: (Course) -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val courses = demoCourses[platform].orEmpty()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabRow(
            tabs = platforms.map { it.shortLabel },
            selectedTabIndex = platforms.indexOf(platform).coerceAtLeast(0),
            onTabSelected = onPlatformChange,
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${platform.shortLabel}课程",
                        style = MiuixTheme.textStyles.title4,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "当前为界面演示数据，课程接口待接入",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Button(onClick = onRefresh) {
                    Text("刷新", color = colors.onSurface)
                }
            }
        }

        if (courses.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(AppIcons.Book, null, Modifier.size(44.dp), tint = colors.primary)
                    Text("暂无课程", style = MiuixTheme.textStyles.headline1, color = colors.onSurface)
                }
            }
        } else {
            courses.forEach { course ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCourseClick(course) },
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                AppIcons.Book,
                                null,
                                Modifier.size(22.dp),
                                tint = colors.primary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = course.title,
                                style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${course.teacher} · ${course.room}",
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Text(
                                text = course.time,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = course.status,
                                style = MiuixTheme.textStyles.footnote2,
                                color = if (course.status == "进行中") colors.primary else colors.onSurfaceVariantSummary,
                            )
                            Icon(
                                AppIcons.ChevronRight,
                                null,
                                Modifier.size(18.dp),
                                tint = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountsPage(
    accounts: List<Account>,
    filterIndex: Int,
    onFilterChange: (Int) -> Unit,
    onAdd: (Platform) -> Unit,
    onEdit: (Account) -> Unit,
    onToggle: (Account, Boolean) -> Unit,
    onDelete: (Account) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val filters = listOf("西理", "学习通", "雨课堂")
    val filtered = when (filterIndex) {
        0 -> accounts.filter { it.platform == Platform.XI }
        1 -> accounts.filter { it.platform == Platform.CHAOXING }
        else -> accounts.filter { it.platform == Platform.RAIN }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabRow(
            tabs = filters,
            selectedTabIndex = filterIndex,
            onTabSelected = onFilterChange,
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "本地账号",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                Text(
                    text = "账号只保存在本机，打开即可使用全部功能；无需登录，也没有权限限制。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(AppIcons.Person, null, Modifier.size(44.dp), tint = colors.primary)
                    Text("还没有账号", style = MiuixTheme.textStyles.headline1, color = colors.onSurface)
                    Text(
                        text = "添加一个本地账号后即可在签到页使用。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Button(
                        onClick = {
                            onAdd(
                                when (filterIndex) {
                                    0 -> Platform.XI
                                    1 -> Platform.CHAOXING
                                    else -> Platform.RAIN
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("添加账号", color = colors.onPrimary)
                    }
                }
            }
        } else {
            filtered.forEach { account ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEdit(account) },
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (account.name.ifBlank { account.number }).take(1),
                                style = MiuixTheme.textStyles.body1,
                                color = colors.onPrimary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = account.name.ifBlank { "未命名" },
                                    style = MiuixTheme.textStyles.body1,
                                    color = colors.onSurface,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = account.platform.shortLabel,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = colors.primary,
                                )
                            }
                            Text(
                                text = account.number.ifBlank { "未填写账号" },
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                            if (account.note.isNotBlank()) {
                                Text(
                                    text = account.note,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                        Switch(
                            checked = account.enabled,
                            onCheckedChange = { onToggle(account, it) },
                        )
                        IconButton(onClick = { onDelete(account) }) {
                            Icon(AppIcons.Delete, "删除", tint = colors.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = colors.onSurfaceVariantSummary,
        )
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccountEditorDialog(
    account: Account?,
    initialPlatform: Platform,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var name by remember { mutableStateOf(account?.name.orEmpty()) }
    var number by remember { mutableStateOf(account?.number.orEmpty()) }
    var note by remember { mutableStateOf(account?.note.orEmpty()) }
    var platform by remember { mutableStateOf(account?.platform ?: initialPlatform) }
    var enabled by remember { mutableStateOf(account?.enabled ?: true) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (account == null) "添加账号" else "编辑账号",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                TabRow(
                    tabs = Platform.entries.map { it.shortLabel },
                    selectedTabIndex = platform.ordinal,
                    onTabSelected = { platform = Platform.entries[it] },
                    modifier = Modifier.fillMaxWidth(),
                )
                LabeledField("姓名 / 备注名", name) { name = it }
                LabeledField("学号 / 账号", number) { number = it }
                LabeledField("备注（可选）", note) { note = it }
                SwitchPreference(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    title = "参与签到",
                    summary = "关闭后不会出现在签到列表",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("取消", color = colors.onSurface)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() || number.isNotBlank()) {
                                onSave(
                                    Account(
                                        id = account?.id ?: java.util.UUID.randomUUID().toString(),
                                        platform = platform,
                                        name = name.trim(),
                                        number = number.trim(),
                                        note = note.trim(),
                                        enabled = enabled,
                                        hasTicket = account?.hasTicket ?: false,
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("保存", color = colors.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    account: Account,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "删除账号？",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                Text(
                    text = "将删除本机保存的「${account.name.ifBlank { account.number }}」账号，不影响任何服务器数据。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("取消", color = colors.onSurface)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            color = colors.error,
                            contentColor = colors.onError,
                        ),
                    ) {
                        Text("删除", color = colors.onError)
                    }
                }
            }
        }
    }
}

@Composable
private fun SignCodeDialog(
    platform: Platform,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var scanned by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${platform.shortLabel}扫码签到",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                Text(
                    text = if (platform == Platform.RAIN) {
                        "把雨课堂签到二维码放进框内。先完成雨课堂账号扫码登录。"
                    } else {
                        "把签到二维码放进框内。该平台接口将在下一阶段接入，当前为界面演示。"
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainer),
                ) {
                    QrScannerContent(
                        onScanned = {
                            if (!scanned) {
                                scanned = true
                                onConfirm(it)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("取消", color = colors.onSurface)
                }
            }
        }
    }
}

@Composable
private fun CourseDetailDialog(course: Course, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(course.title, style = MiuixTheme.textStyles.title4, color = colors.onSurface)
                Text("${course.platform.shortLabel} · ${course.status}", style = MiuixTheme.textStyles.footnote1, color = colors.primary)
                Text("教师：${course.teacher}", style = MiuixTheme.textStyles.body2, color = colors.onSurface)
                Text("教室：${course.room}", style = MiuixTheme.textStyles.body2, color = colors.onSurface)
                Text("时间：${course.time}", style = MiuixTheme.textStyles.body2, color = colors.onSurface)
                Text(
                    text = "课程详情接口待接入。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("知道了", color = colors.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    skipToday: Boolean,
    onSkipTodayChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onClearResults: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("设置", style = MiuixTheme.textStyles.title4, color = colors.onSurface)
                SwitchPreference(
                    checked = skipToday,
                    onCheckedChange = onSkipTodayChange,
                    title = "跳过今日已有记录",
                    summary = "提交前查一次当天记录，避免重复打卡",
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCheckUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("检查更新", color = colors.onPrimary)
                }
                Button(onClick = onClearResults, modifier = Modifier.fillMaxWidth()) {
                    Text("清空签到记录", color = colors.error)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("关闭", color = colors.onPrimary)
                }
            }
        }
    }
}


@Composable
private fun RainQrLoginDialog(
    account: Account,
    onDismiss: () -> Unit,
    onSuccess: (RainUser) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }

    LaunchedEffect(account.id) {
        while (isActive) {
            try {
                val start = withContext(Dispatchers.IO) { RainClient.startQrLogin() }
                if (start == null) {
                    status = "获取二维码失败，正在重试…"
                    delay(2000)
                    continue
                }
                status = "请用微信扫一扫"
                bitmap = withContext(Dispatchers.IO) {
                    try {
                        URL(start.qrImage).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bitmap == null) {
                    status = "二维码图片加载失败，正在重试…"
                    delay(2000)
                    continue
                }
                val result = withContext(Dispatchers.IO) { RainClient.pollQrLogin(start.token) }
                if (result != null) {
                    val (user, cookies) = result
                    val savedName = user.name.ifBlank { account.name }
                    RainSession.save(
                        context,
                        account.id,
                        RainSession.Session(cookies, user.uid, savedName),
                    )
                    onSuccess(user)
                    return@LaunchedEffect
                }
                status = "二维码已过期，正在刷新…"
                bitmap = null
                delay(500)
            } catch (e: Exception) {
                status = "登录失败：${e.message ?: "网络异常"}"
                delay(2000)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "雨课堂扫码登录",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                Text(
                    text = "账号：${account.name.ifBlank { account.number }}",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
                Box(
                    Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "雨课堂登录二维码",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
                Text(
                    text = status,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                Button(onClick = onDismiss) {
                    Text("取消", color = colors.onSurface)
                }
            }
        }
    }
}


private fun isPlaceholderName(name: String): Boolean {
    val t = name.trim()
    if (t.isEmpty()) return true
    if (t == "Rain" || t.startsWith("雨课堂用户")) return true
    return t.all { !it.isLetterOrDigit() && it.code < 128 }
}

private fun meaningfulRainName(profileName: String, uid: String): String {
    val name = profileName.trim()
    val meaningful = name.any { it.isLetterOrDigit() || it.code > 127 }
    return if (meaningful) name else "雨课堂用户 ${uid.takeLast(4).ifBlank { "未知" }}"
}


@Composable
private fun UpdateDialog(
    info: UpdateInfo,
    progress: Float?,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Dialog(onDismissRequest = { if (progress == null) onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "发现新版本 ${info.versionName}",
                    style = MiuixTheme.textStyles.title4,
                    color = colors.onSurface,
                )
                if (info.notes.isNotBlank()) {
                    Text(
                        text = info.notes,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        enabled = progress == null,
                    ) {
                        Text("稍后", color = colors.onSurface)
                    }
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.weight(1f),
                        enabled = progress == null,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("下载并安装", color = colors.onPrimary)
                    }
                }
            }
        }
    }
}

private fun formatTime(timeMs: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timeMs))
