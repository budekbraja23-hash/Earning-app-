package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.performSignOut
import com.example.data.AdminRepository
import com.example.data.AppConstants
import com.example.data.RozKamaoRepository
import com.example.data.UiState
import com.example.ui.AdminViewModel
import com.example.ui.RozKamaoViewModel
import com.example.ui.components.CenteredLoader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RozKamaoTheme
import com.example.ui.theme.StatusRejected
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RozKamaoTheme {
                RozKamaoAppRoot()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TASKS("Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    REFER("Refer", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard, "nav_refer"),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object Admin : OverlayRoute
    data class Legal(val privacy: Boolean) : OverlayRoute
}

@Composable
private fun RozKamaoAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authLegalOverlay by remember { mutableStateOf<OverlayRoute.Legal?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        val legal = authLegalOverlay
        if (legal != null) {
            LegalPolicyScreen(
                isPrivacyDefault = legal.privacy,
                onBack = { authLegalOverlay = null }
            )
        } else {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onOpenTerms = { authLegalOverlay = OverlayRoute.Legal(privacy = false) }
            )
        }
    } else {
        val isAdmin = AppConstants.isAdminEmail(user.email, user.isEmailVerified)
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                isAdmin = isAdmin,
                onSignOut = {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    isAdmin: Boolean,
    onSignOut: () -> Unit
) {
    val viewModel: RozKamaoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RozKamaoViewModel(RozKamaoRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tasksState by viewModel.activeTasksState.collectAsStateWithLifecycle()
    val completedTaskIds by viewModel.todayCompletedTaskIds.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.myWithdrawalsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.myReferralsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val profileReadyError by viewModel.profileReadyError.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.message)
            viewModel.clearFeedback()
        }
    }

    when (val currentOverlay = overlay) {
        is OverlayRoute.Legal -> {
            LegalPolicyScreen(
                isPrivacyDefault = currentOverlay.privacy,
                onBack = { overlay = OverlayRoute.None }
            )
            return
        }
        is OverlayRoute.Admin -> {
            if (isAdmin) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_$currentUserId",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            AdminViewModel(AdminRepository(db))
                        }
                    }
                )
                AdminScreen(
                    viewModel = adminViewModel,
                    onBack = { overlay = OverlayRoute.None }
                )
                return
            } else {
                overlay = OverlayRoute.None
            }
        }
        OverlayRoute.None -> Unit
    }

    val activeProfile = (profileState as? UiState.Success)?.data
    val activeTasks = (tasksState as? UiState.Success)?.data ?: emptyList()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "  RozKamao",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    },
                    actions = {
                        if (activeProfile != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = GoldPrimary.copy(alpha = 0.2f),
                                modifier = Modifier.padding(end = if (isAdmin) 4.dp else 12.dp)
                            ) {
                                Text(
                                    text = "${activeProfile.coinsBalance} Coins",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (isAdmin) {
                            IconButton(
                                onClick = { overlay = OverlayRoute.Admin },
                                modifier = Modifier.testTag("topbar_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Panel",
                                    tint = GoldLight
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep)
                )
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (feedback?.isError == true) StatusRejected else NavyDeep,
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyDeep,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = GoldPrimary.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyDeep,
                                    indicatorColor = GoldPrimary.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val pState = profileState) {
                        is UiState.Loading -> CenteredLoader("Aapka wallet taiyaar ho raha hai...")
                        is UiState.Error -> Box(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Person,
                                title = "Profile load nahi hua",
                                subtitle = pState.message,
                                actionButton = {
                                    GoldPrimaryButton(
                                        text = "Dubara Koshish Karein",
                                        onClick = { viewModel.ensureProfile() }
                                    )
                                }
                            )
                        }
                        is UiState.Success -> {
                            val profile = pState.data
                            if (profile == null) {
                                if (profileReadyError != null) {
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.Person,
                                            title = "Account setup pending",
                                            subtitle = profileReadyError ?: "",
                                            actionButton = {
                                                GoldPrimaryButton(
                                                    text = "Retry Setup",
                                                    onClick = { viewModel.ensureProfile() }
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    CenteredLoader("Naya account ban raha hai...")
                                }
                            } else {
                                when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
                                        profile = profile,
                                        activeTasks = activeTasks,
                                        completedTaskIds = completedTaskIds,
                                        isBusy = isBusy,
                                        onClaimDailyBonus = { viewModel.claimDailyBonus(profile) },
                                        onNavigateToTasks = { currentTab = MainTab.TASKS },
                                        onNavigateToWallet = { currentTab = MainTab.WALLET },
                                        onNavigateToRefer = { currentTab = MainTab.REFER },
                                        onNavigateToTerms = { overlay = OverlayRoute.Legal(privacy = false) }
                                    )
                                    MainTab.TASKS -> TasksScreen(
                                        tasksState = tasksState,
                                        completedTaskIds = completedTaskIds,
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        onCompleteTask = { task, seconds, answerIdx, feedbackText, onDone ->
                                            viewModel.completeTask(task, seconds, answerIdx, feedbackText, onDone)
                                        },
                                        onOpenAdmin = { overlay = OverlayRoute.Admin }
                                    )
                                    MainTab.REFER -> ReferScreen(
                                        profile = profile,
                                        referralsState = referralsState,
                                        isBusy = isBusy,
                                        onApplyCode = { code, onDone ->
                                            viewModel.applyReferralCode(profile, code, onDone)
                                        },
                                        onShowMessage = { msg -> viewModel.showMessage(msg) }
                                    )
                                    MainTab.WALLET -> WalletScreen(
                                        profile = profile,
                                        transactionsState = transactionsState,
                                        withdrawalsState = withdrawalsState,
                                        isBusy = isBusy,
                                        onRequestWithdrawal = { coins, upi, onDone ->
                                            viewModel.requestWithdrawal(profile, coins, upi, onDone)
                                        }
                                    )
                                    MainTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        onSaveProfile = { name, upi ->
                                            viewModel.updateProfile(name, upi)
                                        },
                                        onOpenAdmin = { overlay = OverlayRoute.Admin },
                                        onOpenPrivacy = { overlay = OverlayRoute.Legal(privacy = true) },
                                        onOpenTerms = { overlay = OverlayRoute.Legal(privacy = false) },
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
