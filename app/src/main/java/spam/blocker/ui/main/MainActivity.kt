package spam.blocker.ui.main

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import spam.blocker.BuildConfig
import spam.blocker.G
import spam.blocker.R
import spam.blocker.def.Def
import spam.blocker.ui.M
import spam.blocker.ui.dashboard.DashboardScreen
import spam.blocker.ui.history.HistoryOptions.showHistoryBlocked
import spam.blocker.ui.history.HistoryOptions.showHistoryPassed
import spam.blocker.ui.history.HistoryScreen
import spam.blocker.ui.setting.SettingScreen
import spam.blocker.ui.setting.preset.FrenchArcepPresetCard
import spam.blocker.ui.setting.preset.FrenchArcepPromptDialog
import spam.blocker.ui.theme.AppTheme
import spam.blocker.ui.widgets.BottomBar
import spam.blocker.ui.widgets.BottomBarViewModel
import spam.blocker.ui.widgets.FileChooser
import spam.blocker.ui.widgets.GreyText
import spam.blocker.ui.widgets.LeftDeleteSwipeWrapper
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.SnackBar
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.SwipeInfo
import spam.blocker.ui.widgets.TabItem
import spam.blocker.util.Launcher
import spam.blocker.util.Util
import spam.blocker.util.spf


class MainActivity : ComponentActivity() {

    private val validTabRoutes = setOf(
        Def.DASHBOARD_TAB_ROUTE,
        Def.CALL_TAB_ROUTE,
        Def.SMS_TAB_ROUTE,
        Def.SETTING_TAB_ROUTE,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()

        super.onCreate(savedInstanceState)

        if (BuildConfig.DEBUG) {
            debug(this)

            // Detect resource leak, such as missing sqlite.close()
            Class.forName("dalvik.system.CloseGuard")
                .getMethod("setEnabled", Boolean::class.javaPrimitiveType)
                .invoke(null, true)
        }

        val ctx = this
        val spf = spf.Global(ctx)

        // language
        Util.setLocale(ctx, spf.language)

        val deepLinkTab = intent?.getStringExtra(Def.EXTRA_OPEN_TAB)
            ?.takeIf { it in validTabRoutes }
        val lastTab = deepLinkTab ?: resolveSavedTab(spf)
        if (deepLinkTab != null) {
            spf.activeTab = deepLinkTab
        }

        G.bottomBarVM = BottomBarViewModel(
            onTabSelected = { spf.activeTab = it },
            onTabReSelected = {
                when (it) {
                    Def.CALL_TAB_ROUTE -> Launcher.launchCallApp(this)
                    Def.SMS_TAB_ROUTE -> Launcher.launchSMSApp(this)
                }
            },
            onTabLeave = {
                when (it) {
                    Def.CALL_TAB_ROUTE -> G.callVM.launchInViewModel {
                        G.callVM.markAllAsReadAsync(applicationContext)
                    }
                    Def.SMS_TAB_ROUTE -> G.smsVM.launchInViewModel {
                        G.smsVM.markAllAsReadAsync(applicationContext)
                    }
                }
            },
            tabItems = listOf(
                TabItem(
                    route = Def.DASHBOARD_TAB_ROUTE,
                    label = ctx.resources.getString(R.string.tab_home),
                    icon = R.drawable.ic_tile,
                    isSelected = mutableStateOf(lastTab == Def.DASHBOARD_TAB_ROUTE),
                    badgeText = { null },
                ) {
                    DashboardScreen(onNavigateTab = { selectTab(it) })
                },
                TabItem(
                    route = Def.CALL_TAB_ROUTE,
                    label = ctx.resources.getString(R.string.tab_calls),
                    icon = R.drawable.ic_call,
                    isSelected = mutableStateOf(lastTab == Def.CALL_TAB_ROUTE),
                    badgeText = {
                        val unreadCount = G.callVM.unreadCount
                        if (unreadCount == 0) null else "$unreadCount"
                    }
                ) {
                    HistoryScreen(G.callVM)
                },
                TabItem(
                    route = Def.SMS_TAB_ROUTE,
                    label = ctx.resources.getString(R.string.tab_sms),
                    icon = R.drawable.ic_sms,
                    isSelected = mutableStateOf(lastTab == Def.SMS_TAB_ROUTE),
                    badgeText = {
                        val unreadCount = G.smsVM.unreadCount
                        if (unreadCount == 0) null else "$unreadCount"
                    },
                ) {
                    HistoryScreen(G.smsVM)
                },
                TabItem(
                    route = Def.SETTING_TAB_ROUTE,
                    label = ctx.resources.getString(R.string.tab_rules),
                    icon = R.drawable.ic_settings,
                    isSelected = mutableStateOf(lastTab == Def.SETTING_TAB_ROUTE),
                    badgeText = { null },
                ) {
                    SettingScreen(
                        presetSlot = { FrenchArcepPresetCard() },
                    )
                }
            )
        )

        setContent {
            AppTheme {
                // Prepare for the permission launcher
                G.permissionChain.Compose()

                // Prepare for the FileChooser
                FileChooser.Compose()

                Main()

                // show warning if this app is running in work profile
                checkWorkProfile()

                // One-time opt-in prompt for French ARCEP telemarketing protection
                FrenchArcepPromptDialog()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(Def.EXTRA_OPEN_TAB)
            ?.takeIf { it in validTabRoutes }
            ?.let { selectTab(it) }
    }

    private fun resolveSavedTab(spfGlobal: spf.Global): String {
        if (!spfGlobal.prefs.contains("active_tab")) {
            return Def.DASHBOARD_TAB_ROUTE
        }
        return spfGlobal.activeTab.takeIf { it in validTabRoutes }
            ?: Def.DASHBOARD_TAB_ROUTE
    }

    private fun selectTab(route: String) {
        val targetRoute = if (route in validTabRoutes) route else Def.DASHBOARD_TAB_ROUTE
        val vm = G.bottomBarVM
        val currentRoute = vm.tabItems.firstOrNull { it.isSelected.value }?.route
        if (currentRoute == targetRoute) {
            return
        }
        currentRoute?.let { vm.onTabLeave(it) }
        vm.tabItems.forEach { tab ->
            tab.isSelected.value = tab.route == targetRoute
        }
        vm.onTabSelected(targetRoute)
    }

    @Composable
    private fun Main() {
        val ctx = LocalContext.current

        // Load all records to show unread badge in the bottom bar.
        LaunchedEffect(showHistoryPassed.value, showHistoryBlocked.value) {
            G.callVM.reloadAsync(ctx)
            G.smsVM.reloadAsync(ctx)
        }

        // An extra surface to make the top-status-bar and bottom-system-bar
        //   to be the same color as the app background.
        Surface(
            modifier = M.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Scaffold(
                modifier = M
                    .fillMaxSize()
                    .systemBarsPadding(), // fix bottom-bar behind system-bar
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(hostState = SnackBar.state) {
                        LeftDeleteSwipeWrapper(
                            left = SwipeInfo(
                                onSwipe = {
                                    SnackBar.dismiss()
                                },
                                background = {}, // don't show the red bg color and a "recycler bin"
                            )
                        ) {
                            Snackbar(
                                modifier = M.padding(horizontal = 10.dp),
                                containerColor = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                actionColor = MaterialTheme.colorScheme.inversePrimary,
                                snackbarData = it
                            )
                        }
                    }
                },
                bottomBar = {
                    BottomBar(G.bottomBarVM)
                }
            ) { scaffoldPadding ->
                Column(
                    modifier = M
                        .padding(scaffoldPadding)
                        .fillMaxSize()
                ) {
                    val activeRoute = remember {
                        derivedStateOf {
                            G.bottomBarVM.tabItems
                                .firstOrNull { it.isSelected.value }
                                ?.route
                                ?: Def.DASHBOARD_TAB_ROUTE
                        }
                    }.value

                    Crossfade(
                        targetState = activeRoute,
                        label = "main_tab",
                    ) { route ->
                        G.bottomBarVM.tabItems
                            .firstOrNull { it.route == route }
                            ?.content
                            ?.invoke()
                    }
                }
            }
        }
    }

    @SuppressLint("ComposableNaming")
    @Composable
    private fun checkWorkProfile() {
        val C = G.palette
        val spf = spf.Global(this)
        val alreadyShown by remember { mutableStateOf(spf.hasPromptedForRunningInWorkProfile) }
        val runningInWorkProf by remember { mutableStateOf(Util.isRunningInWorkProfile(this)) }

        val trigger = remember {
            mutableStateOf(!alreadyShown && runningInWorkProf)
        }
        if (trigger.value) {
            PopupDialog(
                trigger = trigger,
                content = {
                    GreyText(Str(R.string.warning_running_in_work_profile))
                },
                icon = { ResIcon(R.drawable.ic_warning, color = Color.Unspecified) },
                buttons = {
                    StrokeButton(
                        label = getString(R.string.dismiss),
                        color = C.warning,
                    ) {
                        trigger.value = false
                        spf.hasPromptedForRunningInWorkProfile = true
                    }
                }
            )
        }
    }
}