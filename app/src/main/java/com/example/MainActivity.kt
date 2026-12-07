package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.components.HisaabBottomNavBar
import com.example.ui.screens.*
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalHisaabStrings
import com.example.ui.theme.appLanguageFromCode
import com.example.ui.theme.stringsForLanguage
import com.example.viewmodel.BuddyAiViewModel
import com.example.viewmodel.HisaabViewModel

sealed interface HisaabDestination {
    data object WelcomeOnboarding : HisaabDestination
    data object OtpLogin : HisaabDestination
    data object MainTabs : HisaabDestination
    data object CreateGroup : HisaabDestination
    data class AddMembers(val groupId: String) : HisaabDestination
    data class GroupDetail(val groupId: String, val initialTab: Int = 0) : HisaabDestination
    data class AddOrEditExpense(
        val groupId: String,
        val existingExpenseId: String? = null,
        val smartDraft: SmartDraftExpense? = null
    ) : HisaabDestination
    data class ExpenseDetail(val groupId: String, val expenseId: String) : HisaabDestination
    data class SettleUp(
        val groupId: String,
        val fromMemberId: String? = null,
        val toMemberId: String? = null,
        val amount: Long? = null,
        val expenseId: String = ""
    ) : HisaabDestination
    data class PaymentReceipt(val groupId: String) : HisaabDestination
    data class GroupSettings(val groupId: String) : HisaabDestination
    data object Notifications : HisaabDestination
    data object BuddyChat : HisaabDestination
}

class MainActivity : ComponentActivity() {
    private val incomingDeepLinkCode = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            configureAppCheck(this, intent)
        } catch (t: Throwable) {
            Log.e("MainActivity", "Safe fallback: FirebaseApp.initializeApp or configureAppCheck failed", t)
        }
        enableEdgeToEdge()
        HisaabPdfAndNotificationHelper.ensureNotificationChannel(this)
        extractDeepLinkInviteCode(intent)?.let { incomingDeepLinkCode.value = it }

        val repository = HisaabRepository(applicationContext)

        setContent {
            val hisaabViewModel: HisaabViewModel = viewModel {
                HisaabViewModel(repository)
            }
            val buddyAiViewModel: BuddyAiViewModel = viewModel()
            val deepLinkCode by incomingDeepLinkCode.collectAsStateWithLifecycle()

            LaunchedEffect(deepLinkCode) {
                if (!deepLinkCode.isNullOrBlank()) {
                    hisaabViewModel.setPendingDeepLinkInviteCode(deepLinkCode)
                    incomingDeepLinkCode.value = null
                }
            }

            val themeMode by hisaabViewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> systemDark
            }

            HisaabTheme(darkTheme = useDarkTheme) {
                HisaabAppRoot(
                    hisaabViewModel = hisaabViewModel,
                    buddyAiViewModel = buddyAiViewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkInviteCode(intent)?.let { incomingDeepLinkCode.value = it }
    }

    private fun extractDeepLinkInviteCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (!data.scheme.equals("hisaab", ignoreCase = true)) return null
        if (!data.host.equals("join", ignoreCase = true)) return null
        val raw = data.getQueryParameter("code")
            ?: data.lastPathSegment
            ?: data.toString()
        return normalizeInviteCode(raw).takeIf { it.isNotBlank() }
    }
}

@Composable
fun HisaabAppRoot(
    hisaabViewModel: HisaabViewModel,
    buddyAiViewModel: BuddyAiViewModel
) {
    val context = LocalContext.current
    val hasCompletedOnboarding by hisaabViewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()
    val isLoggedIn by hisaabViewModel.isLoggedIn.collectAsStateWithLifecycle()
    val currentUserId by hisaabViewModel.currentUserId.collectAsStateWithLifecycle()
    val needsProfileCompletion by hisaabViewModel.needsProfileCompletion.collectAsStateWithLifecycle()

    val profile by hisaabViewModel.profile.collectAsStateWithLifecycle()
    val groups by hisaabViewModel.groups.collectAsStateWithLifecycle()
    val expenses by hisaabViewModel.expenses.collectAsStateWithLifecycle()
    val settlements by hisaabViewModel.settlements.collectAsStateWithLifecycle()
    val activities by hisaabViewModel.activities.collectAsStateWithLifecycle()
    val notifications by hisaabViewModel.notifications.collectAsStateWithLifecycle()
    val latestIncomingNotification by hisaabViewModel.latestIncomingNotification.collectAsStateWithLifecycle()
    val pendingUndoExpense by hisaabViewModel.pendingUndoExpense.collectAsStateWithLifecycle()
    val undoSecondsRemaining by hisaabViewModel.undoSecondsRemaining.collectAsStateWithLifecycle()
    val lastSettlementReceipt by hisaabViewModel.lastSettlementReceipt.collectAsStateWithLifecycle()
    val toastMessage by hisaabViewModel.toastMessage.collectAsStateWithLifecycle()
    val themeMode by hisaabViewModel.themeMode.collectAsStateWithLifecycle()
    val pendingDeepLinkCode by hisaabViewModel.pendingDeepLinkInviteCode.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Request Android 13+ POST_NOTIFICATIONS runtime permission on Home launch
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Trigger real Android system notification whenever a new unread notification arrives in Firestore
    LaunchedEffect(latestIncomingNotification) {
        val incoming = latestIncomingNotification
        if (incoming != null && profile.pushNotifications) {
            HisaabPdfAndNotificationHelper.showSystemNotification(
                context = context,
                title = incoming.title,
                body = incoming.body,
                notificationId = incoming.id.hashCode()
            )
            hisaabViewModel.clearLatestIncomingNotification()
        }
    }

    val buddyMessages by buddyAiViewModel.messages.collectAsStateWithLifecycle()
    val buddyIsGenerating by buddyAiViewModel.isGenerating.collectAsStateWithLifecycle()
    val buddyDeepThinking by buddyAiViewModel.deepThinkingEnabled.collectAsStateWithLifecycle()
    val buddyDailyCount by buddyAiViewModel.dailyQueryCount.collectAsStateWithLifecycle()

    var selectedBottomTab by remember { mutableIntStateOf(0) } // 0 = Home, 1 = Groups, 2 = Activity, 3 = Profile
    var downloadedPdfBanner by remember { mutableStateOf<Pair<android.net.Uri, String>?>(null) }

    val navStack = remember {
        mutableStateListOf<HisaabDestination>(
            if (isLoggedIn) HisaabDestination.MainTabs
            else if (hasCompletedOnboarding) HisaabDestination.OtpLogin
            else HisaabDestination.WelcomeOnboarding
        )
    }

    // Automatically jump to MainTabs when Firebase Auth session becomes active
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && (navStack.lastOrNull() == HisaabDestination.WelcomeOnboarding || navStack.lastOrNull() == HisaabDestination.OtpLogin)) {
            navStack.clear()
            navStack.add(HisaabDestination.MainTabs)
        } else if (!isLoggedIn && navStack.lastOrNull() != HisaabDestination.WelcomeOnboarding && navStack.lastOrNull() != HisaabDestination.OtpLogin) {
            navStack.clear()
            navStack.add(HisaabDestination.OtpLogin)
        }
    }

    fun navigateTo(dest: HisaabDestination) {
        navStack.add(dest)
    }

    // Auto-join group when a hisaab://join?code=XXXXXX deep link is received
    LaunchedEffect(isLoggedIn, needsProfileCompletion, pendingDeepLinkCode) {
        val codeToJoin = pendingDeepLinkCode
        if (isLoggedIn && !needsProfileCompletion && !codeToJoin.isNullOrBlank()) {
            hisaabViewModel.setPendingDeepLinkInviteCode(null)
            hisaabViewModel.joinGroupByInviteCode(codeToJoin) { joinedGroupId ->
                navStack.clear()
                navStack.add(HisaabDestination.MainTabs)
                navStack.add(HisaabDestination.GroupDetail(joinedGroupId))
            }
        }
    }

    fun popBack() {
        if (navStack.size > 1) {
            navStack.removeAt(navStack.lastIndex)
        } else if (selectedBottomTab != 0 && navStack.lastOrNull() == HisaabDestination.MainTabs) {
            selectedBottomTab = 0
        }
    }

    val currentDest = navStack.lastOrNull() ?: HisaabDestination.MainTabs

    // Intercept system back button for secondary destinations or non-home tabs
    BackHandler(enabled = navStack.size > 1 || (currentDest == HisaabDestination.MainTabs && selectedBottomTab != 0)) {
        popBack()
    }

    val visibleGroups = remember(groups) { groups.filter { !it.archived } }
    val (overallNet, totalMilna, totalDena) = remember(groups, expenses, settlements, currentUserId) {
        hisaabViewModel.computeOverallHisaab()
    }
    val unreadNotifCount = remember(notifications) { notifications.count { it.isUnread } }

    val activeStrings = stringsForLanguage(profile.language)
    val activeAppLanguage = appLanguageFromCode(profile.language)
    CompositionLocalProvider(
        LocalHisaabStrings provides activeStrings,
        LocalAppLanguage provides activeAppLanguage
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // If user is authenticated via Google Sign-In or Phone Auth without a completed +91 profile,
            // prompt immediately to capture their +91 mobile number and UPI ID and link placeholders.
            if (isLoggedIn && needsProfileCompletion) {
                CompleteProfileSetupScreen(
                    currentProfile = profile,
                    onCompleteProfile = { fullName, rawPhone, upiId ->
                        hisaabViewModel.completeRegistrationAndLinkPlaceholders(
                            rawName = fullName,
                            rawPhone = rawPhone,
                            rawUpiId = upiId
                        )
                    }
                )
            } else {
                when (val dest = currentDest) {
                    is HisaabDestination.WelcomeOnboarding -> {
                        WelcomeOnboardingScreen(
                            onFinishOnboarding = {
                                hisaabViewModel.completeOnboarding()
                                navStack.clear()
                                navStack.add(HisaabDestination.OtpLogin)
                            }
                        )
                    }

                    is HisaabDestination.OtpLogin -> {
                        OtpLoginScreen(
                            onPhoneAuthCompleted = { rawPhone, fullName, upiId ->
                                hisaabViewModel.completeRegistrationAndLinkPlaceholders(
                                    rawName = fullName,
                                    rawPhone = rawPhone,
                                    rawUpiId = upiId,
                                    onComplete = {
                                        navStack.clear()
                                        navStack.add(HisaabDestination.MainTabs)
                                    }
                                )
                            },
                            onShowMessage = { hisaabViewModel.showToast(it) }
                        )
                    }

                    is HisaabDestination.MainTabs -> {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.systemBars,
                            bottomBar = {
                                HisaabBottomNavBar(
                                    selectedTab = selectedBottomTab,
                                    onSelectTab = { selectedBottomTab = it }
                                )
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                val homePendingSettlements = remember(settlements, currentUserId) {
                                    settlements.filter { s ->
                                        (s.isPendingVerification && s.toMemberId == currentUserId) ||
                                            (s.isDisputed && (s.fromMemberId == currentUserId || s.toMemberId == currentUserId))
                                    }
                                }
                                when (selectedBottomTab) {
                                    0 -> {
                                        HomeDashboardScreen(
                                            profile = profile,
                                            groups = visibleGroups,
                                            overallNet = overallNet,
                                            totalMilna = totalMilna,
                                            totalDena = totalDena,
                                            unreadNotificationsCount = unreadNotifCount,
                                            pendingSettlements = homePendingSettlements,
                                            currentUserId = currentUserId,
                                            computeMyNetInGroup = { hisaabViewModel.computeMyNetInGroup(it) },
                                            computeGroupTotalSpent = { hisaabViewModel.computeGroupTotalSpent(it) },
                                            onOpenGroup = { groupId ->
                                                navigateTo(HisaabDestination.GroupDetail(groupId))
                                            },
                                            onOpenCreateGroup = {
                                                navigateTo(HisaabDestination.CreateGroup)
                                            },
                                            onOpenQuickAddExpense = {
                                                val firstGroup = visibleGroups.firstOrNull()
                                                if (firstGroup != null) {
                                                    navigateTo(HisaabDestination.AddOrEditExpense(firstGroup.id))
                                                } else {
                                                    navigateTo(HisaabDestination.CreateGroup)
                                                }
                                            },
                                            onJoinGroupByCode = { code ->
                                                hisaabViewModel.joinGroupByInviteCode(code) { joinedGroupId ->
                                                    navigateTo(HisaabDestination.GroupDetail(joinedGroupId))
                                                }
                                            },
                                            onCycleLanguage = {
                                                val nextLang = when (profile.language.lowercase()) {
                                                    "english", "en" -> "Hinglish"
                                                    "hinglish" -> "Hindi"
                                                    "hindi", "hi" -> "English"
                                                    else -> "English"
                                                }
                                                hisaabViewModel.updateProfile(
                                                    name = profile.name,
                                                    phone = profile.phone,
                                                    upiId = profile.upiId,
                                                    language = nextLang,
                                                    pushNotifications = profile.pushNotifications,
                                                    whatsappReminders = profile.whatsappReminders
                                                )
                                            },
                                            onOpenNotifications = {
                                                navigateTo(HisaabDestination.Notifications)
                                            },
                                            onApproveSettlement = { settlementId ->
                                                hisaabViewModel.verifyAndApproveSettlement(settlementId)
                                            },
                                            onDisputeSettlement = { settlementId ->
                                                hisaabViewModel.disputeSettlement(settlementId)
                                            },
                                            onDismissDisputedSettlement = { settlementId ->
                                                hisaabViewModel.dismissDisputedSettlement(settlementId)
                                            }
                                        )
                                    }
                                    1 -> {
                                        HomeGroupsScreen(
                                            groups = visibleGroups,
                                            overallNet = overallNet,
                                            totalMilna = totalMilna,
                                            totalDena = totalDena,
                                            unreadNotificationsCount = unreadNotifCount,
                                            pendingSettlements = homePendingSettlements,
                                            currentUserId = currentUserId,
                                            computeMyNetInGroup = { hisaabViewModel.computeMyNetInGroup(it) },
                                            computeGroupTotalSpent = { hisaabViewModel.computeGroupTotalSpent(it) },
                                            onOpenGroup = { groupId ->
                                                navigateTo(HisaabDestination.GroupDetail(groupId))
                                            },
                                            onOpenCreateGroup = {
                                                navigateTo(HisaabDestination.CreateGroup)
                                            },
                                            onJoinGroupByCode = { code ->
                                                hisaabViewModel.joinGroupByInviteCode(code) { joinedGroupId ->
                                                    navigateTo(HisaabDestination.GroupDetail(joinedGroupId))
                                                }
                                            },
                                            onOpenBuddyChat = {
                                                navigateTo(HisaabDestination.BuddyChat)
                                            },
                                            onOpenNotifications = {
                                                navigateTo(HisaabDestination.Notifications)
                                            },
                                            onApproveSettlement = { settlementId ->
                                                hisaabViewModel.verifyAndApproveSettlement(settlementId)
                                            },
                                            onDisputeSettlement = { settlementId ->
                                                hisaabViewModel.disputeSettlement(settlementId)
                                            },
                                            onDismissDisputedSettlement = { settlementId ->
                                                hisaabViewModel.dismissDisputedSettlement(settlementId)
                                            }
                                        )
                                    }
                                    2 -> {
                                        ActivityFeedScreen(
                                            activities = activities,
                                            groups = visibleGroups,
                                            currentUserId = currentUserId,
                                            settlements = settlements,
                                            onOpenGroup = { groupId ->
                                                navigateTo(HisaabDestination.GroupDetail(groupId))
                                            },
                                            onOpenExpenseDetail = { groupId, expenseId ->
                                                if (expenses.any { it.id == expenseId }) {
                                                    navigateTo(HisaabDestination.ExpenseDetail(groupId, expenseId))
                                                } else {
                                                    navigateTo(HisaabDestination.GroupDetail(groupId))
                                                }
                                            },
                                            onOpenSettlementReceipt = { settlementId ->
                                                hisaabViewModel.selectSettlementReceipt(settlementId)
                                                val grpId = settlements.find { it.id == settlementId }?.groupId
                                                    ?: visibleGroups.firstOrNull()?.id
                                                    ?: ""
                                                if (grpId.isNotBlank()) {
                                                    navigateTo(HisaabDestination.PaymentReceipt(grpId))
                                                }
                                            },
                                            onApproveSettlement = { settlementId ->
                                                hisaabViewModel.verifyAndApproveSettlement(settlementId)
                                            },
                                            onDisputeSettlement = { settlementId ->
                                                hisaabViewModel.disputeSettlement(settlementId)
                                            },
                                            onDismissDisputedSettlement = { settlementId ->
                                                hisaabViewModel.dismissDisputedSettlement(settlementId)
                                            }
                                        )
                                    }
                                    else -> {
                                        ProfileAndSettingsScreen(
                                            profile = profile,
                                            themeMode = themeMode,
                                            exportCsvText = hisaabViewModel.buildExportCsvText(),
                                            groups = visibleGroups,
                                            expenses = expenses,
                                            settlements = settlements,
                                            onSetThemeMode = { hisaabViewModel.setThemeMode(it) },
                                            onUpdateProfile = { name, phone, upi, lang, push, wa ->
                                                hisaabViewModel.updateProfile(name, phone, upi, lang, push, wa)
                                            },
                                            onDownloadBrandedPdfToDevice = { scopeGroupId ->
                                                HisaabPdfAndNotificationHelper.downloadBrandedPdfToDownloads(
                                                    context = context,
                                                    profile = profile,
                                                    groups = visibleGroups,
                                                    expenses = expenses,
                                                    settlements = settlements,
                                                    targetGroupId = scopeGroupId,
                                                    onSavedToDownloads = { uri, fileName ->
                                                        downloadedPdfBanner = uri to fileName
                                                    },
                                                    onError = { err -> hisaabViewModel.showToast(err) }
                                                )
                                            },
                                            onExportBrandedPdf = { scopeGroupId ->
                                                HisaabPdfAndNotificationHelper.generateAndShareBrandedPdf(
                                                    context = context,
                                                    profile = profile,
                                                    groups = visibleGroups,
                                                    expenses = expenses,
                                                    settlements = settlements,
                                                    targetGroupId = scopeGroupId,
                                                    onError = { err -> hisaabViewModel.showToast(err) }
                                                )
                                            },
                                            onShareCleanSummary = { scopeGroupId ->
                                                val summaryText = hisaabViewModel.buildCleanSummaryText(scopeGroupId)
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "Hisaab Statement Summary")
                                                    putExtra(Intent.EXTRA_TEXT, summaryText)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share Hisaab Summary"))
                                            },
                                            onSendTestNotification = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                                ) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                                HisaabPdfAndNotificationHelper.showSystemNotification(
                                                    context = context,
                                                    title = "Hisaab Live Ledger Alert",
                                                    body = "System notifications are active for your Hisaab groups!",
                                                    notificationId = (System.currentTimeMillis() % 100000).toInt()
                                                )
                                                hisaabViewModel.triggerTestNotification()
                                            },
                                            onDeleteAccountPermanently = {
                                                hisaabViewModel.deleteAccountAndWipeData {
                                                    navStack.clear()
                                                    navStack.add(HisaabDestination.OtpLogin)
                                                }
                                            },
                                            onLogout = {
                                                hisaabViewModel.logoutSession()
                                                navStack.clear()
                                                navStack.add(HisaabDestination.OtpLogin)
                                            },
                                            onShowMessage = { hisaabViewModel.showToast(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is HisaabDestination.CreateGroup -> {
                        CreateGroupScreen(
                            onBack = { popBack() },
                            onCreateGroup = { name, type, icon ->
                                hisaabViewModel.createGroup(name, type, icon)
                            },
                            onGroupCreated = { newGroupId ->
                                navStack.removeAt(navStack.lastIndex)
                                navigateTo(HisaabDestination.AddMembers(newGroupId))
                            }
                        )
                    }

                    is HisaabDestination.AddMembers -> {
                        val group = groups.find { it.id == dest.groupId } ?: groups.firstOrNull()
                        if (group != null) {
                            AddMembersScreen(
                                group = group,
                                currentUserId = currentUserId,
                                onBack = { popBack() },
                                onAddMemberWithAutoDetect = { name, phone, onResult ->
                                    hisaabViewModel.addMemberWithAutoDetect(
                                        groupId = group.id,
                                        friendName = name,
                                        rawPhone = phone,
                                        onAddedSuccess = onResult
                                    )
                                },
                                onRemoveMember = { memberId ->
                                    hisaabViewModel.removeMemberFromGroup(group.id, memberId)
                                },
                                onDone = {
                                    navStack.removeAt(navStack.lastIndex)
                                    if (navStack.lastOrNull() !is HisaabDestination.GroupDetail) {
                                        navigateTo(HisaabDestination.GroupDetail(group.id))
                                    }
                                },
                                onShowMessage = { hisaabViewModel.showToast(it) }
                            )
                        }
                    }

                    is HisaabDestination.GroupDetail -> {
                        val group = groups.find { it.id == dest.groupId } ?: groups.firstOrNull()
                        if (group != null) {
                            val groupExpenses = expenses.filter { it.groupId == group.id }
                            val groupSettlements = settlements.filter { it.groupId == group.id }
                            val myNet = hisaabViewModel.computeMyNetInGroup(group.id)
                            val totalSpend = hisaabViewModel.computeGroupTotalSpent(group.id)
                            val memberNets = hisaabViewModel.computeGroupMemberBalances(group.id)
                            val suggested = hisaabViewModel.computeSuggestedSettlements(group.id)
                            val (userBreakdown, unsettledBills) = hisaabViewModel.computeUserGroupBalanceBreakdown(group.id)

                            GroupDetailScreen(
                                group = group,
                                expenses = groupExpenses,
                                currentUserId = currentUserId,
                                myNetBalance = myNet,
                                totalGroupSpend = totalSpend,
                                memberNetBalances = memberNets,
                                suggestedSettlements = suggested,
                                userBalanceBreakdown = userBreakdown,
                                unsettledExpenses = unsettledBills,
                                groupSettlements = groupSettlements,
                                pendingUndoExpense = pendingUndoExpense,
                                undoSecondsRemaining = undoSecondsRemaining,
                                initialTab = dest.initialTab,
                                onBack = { popBack() },
                                onOpenBuddyChat = { navigateTo(HisaabDestination.BuddyChat) },
                                onOpenGroupSettings = { navigateTo(HisaabDestination.GroupSettings(group.id)) },
                                onOpenAddMembers = { navigateTo(HisaabDestination.AddMembers(group.id)) },
                                onOpenAddExpense = { navigateTo(HisaabDestination.AddOrEditExpense(group.id)) },
                                onOpenExpenseDetail = { expenseId ->
                                    navigateTo(HisaabDestination.ExpenseDetail(group.id, expenseId))
                                },
                                onOpenSettleUp = { fromId, toId, amt ->
                                    navigateTo(HisaabDestination.SettleUp(group.id, fromId, toId, amt))
                                },
                                onToggleSimplifyDebts = { simplify ->
                                    hisaabViewModel.toggleGroupSimplifyDebts(group.id, simplify)
                                },
                                onSendReminder = { targetMemberId, memberName, amount ->
                                    hisaabViewModel.sendPaymentReminder(group.id, targetMemberId, memberName, amount)
                                },
                                onApproveSettlement = { settlementId ->
                                    hisaabViewModel.verifyAndApproveSettlement(settlementId)
                                },
                                onDisputeSettlement = { settlementId ->
                                    hisaabViewModel.disputeSettlement(settlementId)
                                },
                                onDismissDisputedSettlement = { settlementId ->
                                    hisaabViewModel.dismissDisputedSettlement(settlementId)
                                },
                                isExpenseSettled = { exp ->
                                    hisaabViewModel.isExpenseSettled(exp)
                                },
                                onUndoDelete = {
                                    hisaabViewModel.undoDeleteExpense()
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { popBack() }
                        }
                    }

                    is HisaabDestination.AddOrEditExpense -> {
                        val group = groups.find { it.id == dest.groupId } ?: groups.firstOrNull()
                        val existing = dest.existingExpenseId?.let { id -> expenses.find { it.id == id } }
                        if (group != null) {
                            AddOrEditExpenseScreen(
                                group = group,
                                currentUserId = currentUserId,
                                existingExpense = existing,
                                smartDraft = dest.smartDraft,
                                onBack = { popBack() },
                                onSaveExpense = { existingId, groupId, title, amount, category, paidById, splitType, dateLabel, splits, payerContributions ->
                                    hisaabViewModel.saveExpense(
                                        existingExpenseId = existingId,
                                        groupId = groupId,
                                        title = title,
                                        amount = amount,
                                        category = category,
                                        paidById = paidById,
                                        splitType = splitType,
                                        dateLabel = dateLabel,
                                        splits = splits,
                                        payerContributions = payerContributions
                                    )
                                    popBack()
                                },
                                onShowMessage = { hisaabViewModel.showToast(it) }
                            )
                        }
                    }

                    is HisaabDestination.ExpenseDetail -> {
                        val expense = expenses.find { it.id == dest.expenseId }
                        val group = groups.find { it.id == dest.groupId }
                        if (expense != null) {
                            val (isExpenseSettledFlag, remainingOwedForExp, isPartiallySettledFlag) =
                                hisaabViewModel.computeExpenseSettlementStatus(expense)
                            ExpenseDetailScreen(
                                expense = expense,
                                groupName = group?.name ?: "Group",
                                currentUserId = currentUserId,
                                groupMembers = group?.members ?: emptyList(),
                                isGroupAdmin = group?.isAdmin(currentUserId) == true,
                                isSettled = isExpenseSettledFlag,
                                remainingOwedAmount = remainingOwedForExp,
                                isPartiallySettled = isPartiallySettledFlag,
                                onBack = { popBack() },
                                onEditExpense = {
                                    navigateTo(
                                        HisaabDestination.AddOrEditExpense(
                                            groupId = expense.groupId,
                                            existingExpenseId = expense.id
                                        )
                                    )
                                },
                                onDeleteExpense = {
                                    hisaabViewModel.deleteExpenseWithUndo(expense.id)
                                    popBack()
                                },
                                onSettleExpense = { fromId, toId, amt ->
                                    navigateTo(
                                        HisaabDestination.SettleUp(
                                            groupId = expense.groupId,
                                            fromMemberId = fromId,
                                            toMemberId = toId,
                                            amount = amt,
                                            expenseId = expense.id
                                        )
                                    )
                                },
                                onAddComment = { commentText ->
                                    hisaabViewModel.addCommentToExpense(expense.id, commentText)
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { popBack() }
                        }
                    }

                    is HisaabDestination.SettleUp -> {
                        if (visibleGroups.isNotEmpty()) {
                            SettleUpScreen(
                                groups = visibleGroups,
                                currentUserId = currentUserId,
                                initialGroupId = dest.groupId,
                                initialFromMemberId = dest.fromMemberId,
                                initialToMemberId = dest.toMemberId,
                                initialAmount = dest.amount,
                                initialExpenseId = dest.expenseId,
                                computeDirectionalOwed = { gId, fromId, toId ->
                                    hisaabViewModel.computeDirectionalOwedAmount(gId, fromId, toId)
                                },
                                hasPendingVerificationBetween = { gId, fromId, toId ->
                                    hisaabViewModel.hasPendingVerificationBetween(gId, fromId, toId)
                                },
                                onBack = { popBack() },
                                onRecordSettlement = { gId, fromId, toId, amt, method, note, upiRef, status ->
                                    hisaabViewModel.recordSettlement(gId, fromId, toId, amt, method, note, upiRef, status, dest.expenseId)
                                },
                                onSettlementRecorded = { recorded ->
                                    navStack.removeAt(navStack.lastIndex)
                                    navigateTo(HisaabDestination.PaymentReceipt(recorded.groupId))
                                },
                                onShowMessage = { hisaabViewModel.showToast(it) }
                            )
                        }
                    }

                    is HisaabDestination.PaymentReceipt -> {
                        val receipt = lastSettlementReceipt ?: settlements.firstOrNull()
                        if (receipt != null) {
                            val savedRecipientPhone = remember(groups, receipt.groupId, receipt.toMemberId) {
                                groups.find { it.id == receipt.groupId }
                                    ?.parsedMembers()
                                    ?.find { it.id == receipt.toMemberId }
                                    ?.phone
                                    .orEmpty()
                            }
                            PaymentReceiptScreen(
                                settlement = receipt,
                                recipientPhone = savedRecipientPhone,
                                onBackToGroup = {
                                    popBack()
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { popBack() }
                        }
                    }

                    is HisaabDestination.GroupSettings -> {
                        val group = groups.find { it.id == dest.groupId }
                        if (group != null) {
                            val myNet = hisaabViewModel.computeMyNetInGroup(group.id)
                            GroupSettingsScreen(
                                group = group,
                                currentUserId = currentUserId,
                                myNetBalance = myNet,
                                exportCsvText = hisaabViewModel.buildCleanSummaryText(group.id),
                                onBack = { popBack() },
                                onSaveGroupSettings = { newName, newIcon, simplify ->
                                    hisaabViewModel.updateGroupDetails(group.id, newName, newIcon, simplify)
                                    popBack()
                                },
                                onOpenAddMembers = {
                                    navigateTo(HisaabDestination.AddMembers(group.id))
                                },
                                onRemoveMember = { memberId ->
                                    hisaabViewModel.removeMemberFromGroup(group.id, memberId)
                                },
                                onDownloadGroupPdf = {
                                    HisaabPdfAndNotificationHelper.downloadBrandedPdfToDownloads(
                                        context = context,
                                        profile = profile,
                                        groups = listOf(group),
                                        expenses = expenses.filter { it.groupId == group.id },
                                        settlements = settlements.filter { it.groupId == group.id },
                                        targetGroupId = group.id,
                                        onSavedToDownloads = { uri, fileName ->
                                            downloadedPdfBanner = uri to fileName
                                        },
                                        onError = { err -> hisaabViewModel.showToast(err) }
                                    )
                                },
                                onClearGroupHistoryAdmin = {
                                    hisaabViewModel.clearGroupHistoryAsAdmin(group.id)
                                },
                                onDeleteGroupAdmin = {
                                    hisaabViewModel.deleteGroupAsAdmin(group.id) {
                                        navStack.clear()
                                        navStack.add(HisaabDestination.MainTabs)
                                    }
                                },
                                onSettleAllAndArchive = {
                                    hisaabViewModel.settleAllAndArchiveGroup(group.id)
                                    navStack.clear()
                                    navStack.add(HisaabDestination.MainTabs)
                                },
                                onLeaveGroup = {
                                    val left = hisaabViewModel.leaveGroup(group.id)
                                    if (left) {
                                        navStack.clear()
                                        navStack.add(HisaabDestination.MainTabs)
                                    }
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { popBack() }
                        }
                    }

                    is HisaabDestination.Notifications -> {
                        NotificationsScreen(
                            notifications = notifications,
                            currentUserId = currentUserId,
                            onBack = { popBack() },
                            onMarkAllRead = { hisaabViewModel.markAllNotificationsRead() },
                            onDeleteNotification = { notifId ->
                                hisaabViewModel.deleteNotificationForCurrentUser(notifId)
                            },
                            onOpenGroup = { groupId ->
                                if (groups.any { it.id == groupId }) {
                                    navigateTo(HisaabDestination.GroupDetail(groupId))
                                }
                            }
                        )
                    }

                    is HisaabDestination.BuddyChat -> {
                        BuddyAiChatScreen(
                            messages = buddyMessages,
                            groups = visibleGroups,
                            isGenerating = buddyIsGenerating,
                            deepThinkingEnabled = buddyDeepThinking,
                            dailyQueryCount = buddyDailyCount,
                            onBack = { popBack() },
                            onToggleDeepThinking = { buddyAiViewModel.toggleDeepThinking() },
                            onSendPrompt = { promptText ->
                                buddyAiViewModel.sendUserPrompt(
                                    promptText = promptText,
                                    hisaabContext = hisaabViewModel.buildLiveContextForBuddy(),
                                    groups = visibleGroups
                                )
                            },
                            onOpenSmartDraftInAddExpense = { draft ->
                                navigateTo(
                                    HisaabDestination.AddOrEditExpense(
                                        groupId = draft.groupId,
                                        smartDraft = draft
                                    )
                                )
                            },
                            onQuickSaveSmartDraft = { draft ->
                                val group = groups.find { it.id == draft.groupId } ?: visibleGroups.firstOrNull()
                                if (group != null) {
                                    val cnt = group.members.size.coerceAtLeast(1)
                                    val base = draft.amount / cnt
                                    val rem = draft.amount % cnt
                                    val splits = group.members.mapIndexed { i, m ->
                                        ExpenseSplit(
                                            memberId = m.id,
                                            memberName = m.name,
                                            amount = base + if (i == 0) rem else 0L,
                                            percentage = 100.0 / cnt,
                                            shares = 1
                                        )
                                    }
                                    hisaabViewModel.saveExpense(
                                        existingExpenseId = null,
                                        groupId = group.id,
                                        title = draft.title,
                                        amount = draft.amount,
                                        category = draft.category,
                                        paidById = currentUserId.ifBlank { group.members.firstOrNull()?.id ?: "" },
                                        splitType = "Equally",
                                        dateLabel = "Today",
                                        splits = splits
                                    )
                                    navigateTo(HisaabDestination.GroupDetail(group.id))
                                }
                            },
                            onOpenSettleUpFromBuddy = { groupId, fromMemberId, toMemberId, amount ->
                                val group = groups.find { it.id == groupId } ?: visibleGroups.firstOrNull()
                                val suggested = group?.let { hisaabViewModel.computeSuggestedSettlements(it.id).firstOrNull() }
                                navigateTo(
                                    HisaabDestination.SettleUp(
                                        groupId = group?.id ?: groupId,
                                        fromMemberId = fromMemberId ?: suggested?.fromMember?.id ?: currentUserId,
                                        toMemberId = toMemberId ?: suggested?.toMember?.id ?: group?.members?.firstOrNull { it.id != currentUserId }?.id,
                                        amount = amount
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Top Floating Feedback Toast Banner
            if (toastMessage != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = toastMessage ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }

            // Bottom Floating "Saved to Downloads" + "Open" Action Banner
            val pdfBanner = downloadedPdfBanner
            if (pdfBanner != null) {
                val (pdfUri, pdfFileName) = pdfBanner
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeStrings.tr(
                                en = "Saved to Downloads",
                                hinglish = "Downloads mein save ho gaya",
                                hi = "Downloads में सेव हो गया"
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                        Text(
                            text = pdfFileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                downloadedPdfBanner = null
                                HisaabPdfAndNotificationHelper.openPdfUri(
                                    context = context,
                                    uri = pdfUri,
                                    onError = { err -> hisaabViewModel.showToast(err) }
                                )
                            },
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = activeStrings.tr("Open", "Kholein", "खोलें"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        TextButton(
                            onClick = { downloadedPdfBanner = null },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = "✕",
                                color = MaterialTheme.colorScheme.inverseOnSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
