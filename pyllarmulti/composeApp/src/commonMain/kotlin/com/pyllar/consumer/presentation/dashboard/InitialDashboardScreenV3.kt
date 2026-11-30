package com.pyllar.consumer.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pyllar.consumer.analytics.PlatformAnalyticsLogger
import com.pyllar.consumer.data.local.KeyValueConstants
import com.pyllar.consumer.data.remote.model.dto.NavigationAction
import com.pyllar.consumer.domain.storage.SessionStore
import com.pyllar.consumer.navigation.ScreenNames
import com.pyllar.consumer.presentation.components.LoadingScreen
import com.pyllar.consumer.presentation.ui.components.LanguageLetterButton
import com.pyllar.consumer.presentation.ui.components.rememberDebouncedClick
import com.pyllar.consumer.presentation.ui.theme.getCursiveFontFamily
import com.pyllar.consumer.util.BackHandler
import com.pyllar.consumer.util.Resource
import com.pyllar.consumer.util.currentTimeMillis
import com.pyllar.consumer.util.platformLog
import com.pyllar.consumer.util.toUserFriendlyErrorMessage
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import pyllar.composeapp.generated.resources.*

// ─── DESIGN TOKENS ───────────────────────────────────────────────────────────
private val WarmCreamBackground = Color(0xFFFBF9F4)
private val LuxuryGold         = Color(0xFFD4AF37)
private val GreenDark          = Color(0xFF1A7A42)

// ─── PRESET 3 GOALS (SILVER, MARKET EXPLORER, SAVINGS PLUS) ───────────────────
// Displayed instantly without requiring any API call. Gold is excluded.
private val InitialPresetGoalsV3 = listOf(
    InvestmentGoal(
        goalId = "silver",
        name = "Silver",
        description = "Invest in silver for wealth preservation",
        iconType = "⚪",
        investedAmount = 0.0,
        currentValue = 0.0,
        returnsPercentage = 0.0,
        category = "SILVER",
        colorTheme = "silver",
        actionButtonText = "Start Investing"
    ),
    InvestmentGoal(
        goalId = "market_explorer",
        name = "Market Explorer",
        description = "Growth through diversified active equity investing",
        iconType = "🧭",
        investedAmount = 0.0,
        currentValue = 0.0,
        returnsPercentage = 0.0,
        category = "MARKET_EXPLORER",
        colorTheme = "jade",
        actionButtonText = "Start Exploring"
    ),
    InvestmentGoal(
        goalId = "savings_plus",
        name = "Savings Plus",
        description = "Premium savings with instant liquidity",
        iconType = "⚡",
        investedAmount = 0.0,
        currentValue = 0.0,
        returnsPercentage = 0.0,
        category = "SAVINGS_PLUS",
        colorTheme = "teal",
        actionButtonText = "Start Saving"
    )
)

// ─── SCREEN COMPOSABLE ────────────────────────────────────────────────────────
@Composable
fun InitialDashboardScreenV3(
    userId: String = "",
    onNavigateToOnboarding: (goalId: String, userId: String) -> Unit,
    onNavigateToRoute: (screen: String, preVerificationId: String?) -> Unit = { _, _ -> },
    onNavigateToHelp: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val viewModel: InitialDashboardViewModel = koinInject()
    val sessionStore: SessionStore = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var isSubmitting by remember { mutableStateOf(false) }
    var lastClickTime by remember { mutableStateOf(0L) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var effectiveUserId by remember(userId) { mutableStateOf(userId) }

    // Dismiss logout dialog on back
    BackHandler(enabled = showLogoutDialog) {
        showLogoutDialog = false
    }

    // Dismiss lingering keyboard on entry
    SideEffect {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(userId) {
        if (effectiveUserId.isBlank()) {
            effectiveUserId = sessionStore.getValue(KeyValueConstants.USER_ID) ?: ""
        }
    }

    LaunchedEffect(Unit) {
        PlatformAnalyticsLogger.logScreenView("InitialDashboardV3")
        try {
            val alreadySent = sessionStore.getValue("analytics_dashboard_events_sent")
            if (alreadySent.isNullOrBlank()) {
                PlatformAnalyticsLogger.logEvent("pyllar_onboarding_complete")
                sessionStore.saveValue("analytics_dashboard_events_sent", "true")
            }
        } catch (_: Throwable) {}
    }

    // Goal click handler - full flow matching Android & server-driven navigation
    val handleGoalClick: (String) -> Unit = { goalId ->
        val currentTime = currentTimeMillis()
        if (currentTime - lastClickTime >= 1000 && !isSubmitting) {
            lastClickTime = currentTime
            isSubmitting = true
            errorMessage = null
            coroutineScope.launch {
                try {
                    val finalUserId = effectiveUserId.ifBlank {
                        sessionStore.getValue(KeyValueConstants.USER_ID) ?: ""
                    }
                    if (finalUserId.isBlank()) {
                        isSubmitting = false
                        return@launch
                    }
                    val result = viewModel.selectGoal(
                        userId = finalUserId,
                        goalId = goalId,
                        currentScreen = ScreenNames.ONBOARDING_GOALS_V3
                    )
                    when (result) {
                        is Resource.Success -> {
                            val response = result.data
                            val userPurposeId = response?.userPurposeId

                            // Save selected goal ID and user purpose ID into session store
                            sessionStore.saveValue(KeyValueConstants.SELECTED_GOAL_ID, goalId)
                            if (!userPurposeId.isNullOrBlank()) {
                                sessionStore.saveValue("pre_verification_id", userPurposeId)
                                sessionStore.saveValue(KeyValueConstants.USER_PURPOSE_ID, userPurposeId)
                            }

                            val navigationInfo = result.navigation
                            val navigationAction = navigationInfo?.action ?: NavigationAction.NAVIGATE
                            val nextScreen = navigationInfo?.nextScreen

                            if (!nextScreen.isNullOrBlank() &&
                                navigationAction !in listOf(NavigationAction.STAY, NavigationAction.RETRY, NavigationAction.POLL)
                            ) {
                                platformLog("🚀 Server-driven navigation to: $nextScreen (purposeId: $userPurposeId)")
                                onNavigateToRoute(nextScreen, userPurposeId)
                            } else if (navigationAction !in listOf(NavigationAction.STAY, NavigationAction.RETRY, NavigationAction.POLL)) {
                                platformLog("⚠️ No nextScreen in response, falling back to default onboarding")
                                onNavigateToOnboarding(goalId, finalUserId)
                            }
                        }
                        is Resource.Error -> {
                            val rawMsg = result.message ?: "Unable to select goal"
                            errorMessage = rawMsg.toUserFriendlyErrorMessage()
                        }
                        else -> {}
                    }
                } catch (e: Exception) {
                    val rawMsg = e.message ?: "Something went wrong"
                    errorMessage = rawMsg.toUserFriendlyErrorMessage()
                } finally {
                    isSubmitting = false
                }
            }
        }
    }

    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = stringResource(Res.string.logout),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(Res.string.logout_from_this_device))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        PlatformAnalyticsLogger.logEvent(
                            name = "user_logged_out_initial_dashboard_v3",
                            params = mapOf(
                                "screen_name" to "InitialDashboardV3",
                                "user_id" to effectiveUserId
                            )
                        )
                        coroutineScope.launch {
                            try {
                                sessionStore.saveValue(KeyValueConstants.LAST_SCREEN, "")
                                sessionStore.logout()
                            } catch (_: Exception) {}
                            onLogout()
                        }
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.logout),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = stringResource(Res.string.cancel))
                }
            }
        )
    }

    InitialDashboardContentV3(
        goals = InitialPresetGoalsV3,
        errorMessage = errorMessage,
        onNavigateToHelp = onNavigateToHelp,
        onLogoutClick = { showLogoutDialog = true },
        onGoalClick = handleGoalClick
    )

    if (isSubmitting) {
        LoadingScreen(text = stringResource(Res.string.processing))
    }
}

// ─── CONTENT COMPOSABLE ───────────────────────────────────────────────────────
@Composable
private fun InitialDashboardContentV3(
    goals: List<InvestmentGoal>,
    errorMessage: String?,
    onNavigateToHelp: () -> Unit,
    onLogoutClick: () -> Unit,
    onGoalClick: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmCreamBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. InitialDashboardScreenV3 Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Top Bar: Pyllar Money Logo, Language Button, Logout Button, Help
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Pyllar ",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0A2415),
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = "Money",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LuxuryGold,
                                letterSpacing = (-0.5).sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LanguageLetterButton(textColor = GreenDark)
                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(
                                onClick = onLogoutClick,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Logout,
                                    contentDescription = stringResource(Res.string.content_description_logout),
                                    tint = GreenDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = stringResource(Res.string.help),
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenDark
                                ),
                                modifier = Modifier
                                    .clickable(onClick = rememberDebouncedClick { onNavigateToHelp() })
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Account Setup Timeline Section
                    AccountSetupTimelineSection(
                        onClick = { onGoalClick("savings_plus") }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Error Banner if present
            if (errorMessage != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // 2. Explore Goals Section Divider (from InvestmentDashboardV2Screen)
            item {
                ExploreGoalsDividerV3()
            }

            // 3. The 3 Goal Cards (Styled like InvestmentDashboardV2Screen NextGoalCards)
            items(goals) { goal ->
                InitialNextGoalCardV3(
                    goal = goal,
                    onClick = { onGoalClick(goal.goalId) }
                )
            }

            // 4. Trust Footer
            item {
                DashboardTrustFooter()
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ─── ACCOUNT SETUP TIMELINE SECTION ──────────────────────────────────────────
@Composable
private fun AccountSetupTimelineSection(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cursiveFont = getCursiveFontFamily()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        // Tagline: SET UP YOUR ACCOUNT
        Text(
            text = "SET UP YOUR ACCOUNT",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B6B25),
                letterSpacing = 1.5.sp
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Heading: 3 steps to your
        Text(
            text = "3 steps to your",
            style = TextStyle(
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0A2415),
                letterSpacing = (-0.5).sp
            )
        )

        // Cursive: first daily SIP
        Text(
            text = "first daily SIP",
            style = TextStyle(
                fontFamily = cursiveFont,
                fontSize = 30.sp,
                fontWeight = FontWeight.Normal,
                color = LuxuryGold
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Progress Capsule Bar + "1 of 4"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(3.5.dp))
                    .background(Color(0xFFEDE8E1))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.25f)
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFE2B734),
                                    Color(0xFF9E7B26)
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "1 of 4",
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3E362E)
                )
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Timeline Card (clickable -> sends "savings_plus")
        AccountSetupTimelineCard(onClick = onClick)
    }
}

@Composable
private fun AccountSetupTimelineCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = rememberDebouncedClick { onClick() }),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEBE6DC)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            // Step 1: Sign up (Completed - Green checkmark, Green connecting line)
            TimelineStepItem(
                stepType = TimelineStepType.Completed,
                title = stringResource(Res.string.timeline_step_signup_title),
                subtitle = stringResource(Res.string.timeline_step_signup_subtitle),
                lineColor = Color(0xFF2E7D32),
                showLine = true
            )

            // Step 2: Set up your account (Current - Dark green with gold border & text "2", Light grey line)
            TimelineStepItem(
                stepType = TimelineStepType.Current(stepNumber = 2),
                title = stringResource(Res.string.timeline_step_setup_account_title),
                subtitle = stringResource(Res.string.timeline_step_setup_account_subtitle),
                lineColor = Color(0xFFEDE8E1),
                showLine = true
            )

            // Step 3: Link your bank (Upcoming - White with grey border & text "3", Light grey line)
            TimelineStepItem(
                stepType = TimelineStepType.Upcoming(stepNumber = 3),
                title = stringResource(Res.string.timeline_step_link_bank_title),
                subtitle = stringResource(Res.string.timeline_step_link_bank_subtitle),
                lineColor = Color(0xFFEDE8E1),
                showLine = true
            )

            // Step 4: Start your first SIP (Upcoming - White with grey border & text "4", No line)
            TimelineStepItem(
                stepType = TimelineStepType.Upcoming(stepNumber = 4),
                title = stringResource(Res.string.timeline_step_start_sip_title),
                subtitle = stringResource(Res.string.timeline_step_start_sip_subtitle),
                lineColor = Color.Transparent,
                showLine = false
            )
        }
    }
}

private sealed interface TimelineStepType {
    data object Completed : TimelineStepType
    data class Current(val stepNumber: Int) : TimelineStepType
    data class Upcoming(val stepNumber: Int) : TimelineStepType
}

@Composable
private fun TimelineStepItem(
    stepType: TimelineStepType,
    title: String,
    subtitle: String,
    lineColor: Color,
    showLine: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Indicator column (circle + vertical connecting line)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            when (stepType) {
                is TimelineStepType.Completed -> {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E7D32)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                is TimelineStepType.Current -> {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A2415))
                            .border(BorderStroke(2.dp, LuxuryGold), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${stepType.stepNumber}",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                }
                is TimelineStepType.Upcoming -> {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(BorderStroke(1.5.dp, Color(0xFFD6CEBF)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${stepType.stepNumber}",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF70675D)
                            )
                        )
                    }
                }
            }

            if (showLine) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(lineColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Text details column
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showLine) 16.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B2E20)
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF70675D)
                )
            )
        }
    }
}

// ─── EXPLORE GOALS SECTION DIVIDER (FROM INVESTMENT DASHBOARD V2) ────────────
@Composable
private fun ExploreGoalsDividerV3() {
    val titleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    val iconColor = Color(0xFF81C784)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.2.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, lineColor)
                    )
                )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(14.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = stringResource(Res.string.explore_more_goals),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            ),
            color = titleColor
        )

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(14.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.2.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(lineColor, Color.Transparent)
                    )
                )
        )
    }
}

// ─── NEXT GOAL CARD (INVESTMENT DASHBOARD V2 VISUAL STYLE) ────────────────────
@Composable
private fun InitialNextGoalCardV3(
    goal: InvestmentGoal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = goal.category.uppercase()
    val isSavingsPlus = category == "SAVINGS_PLUS"
    val isMarketExplorer = category == "MARKET_EXPLORER"

    val gradientColors = getGoalGradientColors(category)
    val borderColor = getDarkBorderColorForCategory(category)
    val correlationColor = getCorrelationColorForCategory(category)
    val correlationText = getCorrelationText(category)
    val cursiveFont = getCursiveFontFamily()

    var expanded by remember { mutableStateOf(false) }
    var showSavingsPlusInfo by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = rememberDebouncedClick { onClick() }),
        border = BorderStroke(2.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(colors = gradientColors),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                // Header: Icon and Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconBgColor = getIconBackgroundColorForCategory(category)
                    val iconText = goal.iconType.ifBlank { "🎯" }

                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = iconBgColor
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isSavingsPlus) {
                                Image(
                                    painter = painterResource(Res.drawable.savings_plus),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else if (category == "SILVER") {
                                Image(
                                    painter = painterResource(Res.drawable.silver_icon),
                                    contentDescription = goal.name,
                                    modifier = Modifier.size(18.dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Text(
                                    text = iconText,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }

                    // Goal Title Row
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSavingsPlus) {
                            Text(
                                text = buildAnnotatedString {
                                    append("Savings ")
                                    withStyle(style = SpanStyle(fontFamily = cursiveFont, fontWeight = FontWeight.Bold)) {
                                        append("Plus")
                                    }
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = correlationColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { showSavingsPlusInfo = true },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "Info",
                                    tint = correlationColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            // Instant Pill
                            Surface(
                                color = Color(0xFFFBF9F4),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC107),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Instant Redeem",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = correlationColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Expected Return and SIP Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: SIP starts with
                    Column(
                        modifier = Modifier.weight(0.38f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(Res.string.sip_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF424242),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (category) {
                                "MARKET_EXPLORER" -> "₹54 - ₹1000"
                                "SAVINGS_PLUS"    -> "₹54 - ₹500"
                                "SILVER"          -> "₹101 - ₹500"
                                else              -> "₹101 - ₹500"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF424242),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }

                    // Divider
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(50.dp)
                            .background(Color(0xFFE0E0E0))
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    // Right: Benefit / Corpus description
                    Column(
                        modifier = Modifier.weight(0.9f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = when (category) {
                                "SILVER" -> buildAnnotatedString {
                                    append("Investing ₹101 daily since Jan 2023 yields ")
                                    withStyle(SpanStyle(color = Color(0xFF616161), fontWeight = FontWeight.Bold)) {
                                        append("~1.24kg Silver")
                                    }
                                    append(" worth.")
                                }
                                "SAVINGS_PLUS" -> buildAnnotatedString {
                                    append("Investing ₹101 daily since Jan 2023 built a corpus of ~")
                                    withStyle(SpanStyle(color = Color(0xFF004D40), fontWeight = FontWeight.Bold)) {
                                        append("₹1.48 Lakhs")
                                    }
                                    append(".")
                                }
                                "MARKET_EXPLORER" -> buildAnnotatedString {
                                    append("Investing ₹101 daily since Jan 2023 in a flexi-cap fund built a corpus of ~")
                                    withStyle(SpanStyle(color = Color(0xFF0F6B5C), fontWeight = FontWeight.Bold)) {
                                        append("₹1.74 Lakhs")
                                    }
                                    append(".")
                                }
                                else -> buildAnnotatedString {
                                    append(goal.description)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF424242)
                        )
                    }
                }

                // Correlation & Theme Row
                Spacer(modifier = Modifier.height(10.dp))
                val dividerColor = when (category) {
                    "SAVINGS_PLUS"    -> Color(0xFF1B5E20)
                    "SILVER"          -> Color(0xFF7A8FA0)
                    else              -> Color(0xFF0F6B5C)
                }

                DashedDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = dividerColor.copy(alpha = 0.5f),
                    intervals = floatArrayOf(8f, 8f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isMarketExplorer) Modifier.clickable { expanded = !expanded } else Modifier)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = borderColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = correlationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = borderColor
                        )
                    }

                    if (isMarketExplorer) {
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = dividerColor,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(if (expanded) 180f else 0f)
                        )
                    }
                }

                if (expanded && isMarketExplorer) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Flexi-cap approach dynamically allocates across large, mid, and small-cap opportunities for balanced risk & growth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF555555),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }

    if (showSavingsPlusInfo) {
        AlertDialog(
            onDismissRequest = { showSavingsPlusInfo = false },
            title = {
                Text(
                    text = stringResource(Res.string.savings_plus_info_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.savings_plus_info_description),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showSavingsPlusInfo = false }) {
                    Text(stringResource(Res.string.ok))
                }
            }
        )
    }
}

// ─── DASHED DIVIDER COMPONENT ────────────────────────────────────────────────
@Composable
private fun DashedDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    phase: Float = 0f,
    intervals: FloatArray = floatArrayOf(10f, 10f)
) {
    Canvas(modifier = modifier.height(thickness * 3)) {
        val path = Path().apply {
            moveTo(0f, size.height / 2)
            lineTo(size.width, size.height / 2)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = thickness.toPx(),
                pathEffect = PathEffect.dashPathEffect(intervals, phase)
            )
        )
    }
}

// ─── HELPER COLOR AND TEXT FUNCTIONS ──────────────────────────────────────────
private fun getGoalGradientColors(category: String): List<Color> {
    return when (category.uppercase()) {
        "SILVER" -> listOf(
            Color(0xFFF8FBFD),
            Color(0xFFEEF4F8),
            Color(0xFFE2EDF4)
        )
        "SAVINGS_PLUS" -> listOf(
            Color(0xFFF1F8E9),
            Color(0xFFDCEDC8),
            Color(0xFFC5E1A5)
        )
        "MARKET_EXPLORER" -> listOf(
            Color(0xFFE4F3EE),
            Color(0xFFC7E7DD),
            Color(0xFFA5D8C9)
        )
        else -> listOf(
            Color(0xFFF9FBF7),
            Color(0xFFF1F8E9),
            Color(0xFFE8F5E9)
        )
    }
}

private fun getDarkBorderColorForCategory(category: String): Color {
    return when (category.uppercase()) {
        "SILVER"          -> Color(0xFF000000)
        "SAVINGS_PLUS"    -> Color(0xFF1B5E20)
        "MARKET_EXPLORER" -> Color(0xFF0F6B5C)
        else              -> Color(0xFF2E7D32)
    }
}

private fun getCorrelationColorForCategory(category: String): Color {
    return when (category.uppercase()) {
        "SILVER"          -> Color(0xFF000000)
        "SAVINGS_PLUS"    -> Color(0xFF1B5E20)
        "MARKET_EXPLORER" -> Color(0xFF0F6B5C)
        else              -> Color(0xFF2E7D32)
    }
}

private fun getCorrelationText(category: String): String {
    return when (category.uppercase()) {
        "SILVER"                   -> "Grows in line with silver price"
        "SAVINGS_PLUS", "SAVINGS"  -> "Expected growth up to 7%"
        "MARKET_EXPLORER"          -> "Growth through diversified equity investing"
        else                       -> "Grows with market performance"
    }
}

private fun getIconBackgroundColorForCategory(category: String): Color {
    return when (category.uppercase()) {
        "SILVER"          -> Color(0xFFF5F5F5)
        "SAVINGS_PLUS"    -> Color(0xFFE4F1D4)
        "MARKET_EXPLORER" -> Color(0xFFE3F1EC)
        else              -> Color(0xFFC8E6C9)
    }
}
