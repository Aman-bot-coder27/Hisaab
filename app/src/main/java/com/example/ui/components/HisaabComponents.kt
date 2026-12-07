package com.example.ui.components

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.DebtSimplifier
import com.example.ui.theme.BrushedGoldBottomSheen
import com.example.ui.theme.BrushedGoldOnPrimary
import com.example.ui.theme.BrushedGoldPrimary
import com.example.ui.theme.BrushedGoldTopSheen
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RecessedSurface
import com.example.ui.theme.SpecularHighlight
import com.example.ui.theme.TitaniumOutline
import com.example.ui.theme.TitaniumSurface
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Brushed Dark-Titanium Card (#151820) with a 1.dp top inner specular highlight (#2C3240),
 * subtle 1.dp outline (#242936), and optional chamfered gold corner accents.
 */
@Composable
fun HisaabCard(
    modifier: Modifier = Modifier,
    containerColor: Color = TitaniumSurface,
    borderColor: Color = TitaniumOutline,
    cornerRadius: Dp = 16.dp,
    showGoldCornerChamfers: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val specularColor = SpecularHighlight
    val goldChamferColor = BrushedGoldPrimary.copy(alpha = 0.65f)

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                val insetPx = cornerRadius.toPx().coerceAtMost(size.width * 0.2f)
                // 1.dp top inner specular highlight (#2C3240)
                drawLine(
                    color = specularColor,
                    start = Offset(insetPx * 0.5f, strokePx * 0.5f),
                    end = Offset(size.width - insetPx * 0.5f, strokePx * 0.5f),
                    strokeWidth = strokePx
                )
                if (showGoldCornerChamfers) {
                    val chamferLen = 16.dp.toPx()
                    val cStroke = 1.5.dp.toPx()
                    // Top-left gold corner accent
                    drawLine(
                        color = goldChamferColor,
                        start = Offset(0f, cStroke * 0.5f),
                        end = Offset(chamferLen, cStroke * 0.5f),
                        strokeWidth = cStroke
                    )
                    drawLine(
                        color = goldChamferColor,
                        start = Offset(cStroke * 0.5f, 0f),
                        end = Offset(cStroke * 0.5f, chamferLen),
                        strokeWidth = cStroke
                    )
                    // Top-right gold corner accent
                    drawLine(
                        color = goldChamferColor,
                        start = Offset(size.width - chamferLen, cStroke * 0.5f),
                        end = Offset(size.width, cStroke * 0.5f),
                        strokeWidth = cStroke
                    )
                    drawLine(
                        color = goldChamferColor,
                        start = Offset(size.width - cStroke * 0.5f, 0f),
                        end = Offset(size.width - cStroke * 0.5f, chamferLen),
                        strokeWidth = cStroke
                    )
                }
            },
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(content = content)
    }
}

/**
 * Recessed Inner Well (#0F1218) milled into titanium cards for metric tiles and inputs.
 */
@Composable
fun HisaabRecessedWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    borderColor: Color = TitaniumOutline,
    containerColor: Color = RecessedSurface,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                // Subtle inner top shadow
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = Offset(0f, 1.dp.toPx() * 0.5f),
                    end = Offset(size.width, 1.dp.toPx() * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Warm Brushed-Gold Primary Action Button (#F0B94E -> #D99B2B gradient with #1F1400 onPrimary text).
 */
@Composable
fun BrushedGoldButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPill: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = if (isPill) RoundedCornerShape(999.dp) else RoundedCornerShape(12.dp)
    val brush = if (enabled) {
        Brush.verticalGradient(listOf(BrushedGoldTopSheen, BrushedGoldBottomSheen))
    } else {
        Brush.verticalGradient(listOf(HisaabColors.surfaceElevated, HisaabColors.surfaceElevated))
    }
    val textColor = if (enabled) BrushedGoldOnPrimary else HisaabColors.surfaceMuted

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .border(
                width = 1.dp,
                color = if (enabled) Color(0x73FFF0C8) else TitaniumOutline,
                shape = shape
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun BrushedGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val taggedModifier = if (!testTag.isNullOrBlank()) {
        modifier.height(height).testTag(testTag)
    } else {
        modifier.height(height)
    }
    BrushedGoldButton(
        onClick = onClick,
        modifier = taggedModifier,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Monospace tabular-nums currency text for ₹ values.
 */
@Composable
fun RupeeText(
    amount: Long,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    style: androidx.compose.ui.text.TextStyle = HisaabMonoTextStyles.CardAmount,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val formatted = if (signed) {
        DebtSimplifier.formatSignedRupees(amount)
    } else {
        DebtSimplifier.formatRupees(amount)
    }
    Text(
        text = formatted,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

/**
 * Semantic balance pill badge ("Aapko Milna Hai +₹3,181", etc.) using Mint Emerald / Coral Red tokens.
 */
@Composable
fun SemanticBalanceBadge(
    netAmount: Long,
    modifier: Modifier = Modifier,
    showAmount: Boolean = true
) {
    val strings = com.example.ui.theme.LocalHisaabStrings.current
    val (bgColor, borderColor, textColor, label) = when {
        netAmount > 0L -> Quad(
            HisaabColors.receivableContainer,
            HisaabColors.receivable.copy(alpha = 0.35f),
            HisaabColors.receivable,
            if (showAmount) "${strings.youAreOwedLabel} · ${DebtSimplifier.formatSignedRupees(netAmount)}" else strings.youAreOwedLabel
        )
        netAmount < 0L -> Quad(
            HisaabColors.payableContainer,
            HisaabColors.payable.copy(alpha = 0.35f),
            HisaabColors.payable,
            if (showAmount) "${strings.youOweLabel} · ${DebtSimplifier.formatSignedRupees(netAmount)}" else strings.youOweLabel
        )
        else -> Quad(
            HisaabColors.surfaceRecessed,
            TitaniumOutline,
            HisaabColors.surfaceMuted,
            if (showAmount) "${strings.settledLabel} · ₹0" else strings.settledLabel
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Circular or rounded initials avatar with Tactile Obsidian & Brushed Gold ring accents.
 */
@Composable
fun MemberAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    isPlaceholder: Boolean = false,
    accentIndex: Int = 0,
    hasGoldRing: Boolean = false,
    cornerRadius: Dp = 999.dp,
    fontSizeSp: Int? = null
) {
    val shape = if (cornerRadius >= 100.dp) CircleShape else RoundedCornerShape(cornerRadius)
    val bgColors = listOf(
        HisaabColors.primaryContainer,
        HisaabColors.surfaceElevated,
        HisaabColors.receivableContainer,
        HisaabColors.surfaceRecessed
    )
    val fgColors = listOf(
        HisaabColors.primary,
        MaterialTheme.colorScheme.onSurface,
        HisaabColors.receivable,
        HisaabColors.surfaceMuted
    )
    val idx = if (isPlaceholder) 3 else (kotlin.math.abs(initials.hashCode() + accentIndex) % 3)
    val ringColor = when {
        hasGoldRing || idx == 0 -> BrushedGoldPrimary
        isPlaceholder -> TitaniumOutline
        else -> SpecularHighlight
    }
    val ringWidth = if (hasGoldRing || idx == 0) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColors[idx])
            .border(ringWidth, ringColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp?.sp ?: (size.value * 0.36f).sp
            ),
            color = fgColors[idx]
        )
    }
}

/**
 * Maps group icon string to Material Icon.
 */
fun groupIconForName(iconName: String): ImageVector {
    return when (iconName) {
        "flight_takeoff" -> Icons.Default.FlightTakeoff
        "home" -> Icons.Default.Home
        "local_cafe" -> Icons.Default.LocalCafe
        "celebration" -> Icons.Default.Celebration
        "directions_car" -> Icons.Default.DirectionsCar
        "landscape" -> Icons.Default.Landscape
        "work" -> Icons.Default.Work
        else -> Icons.Default.Groups
    }
}

/**
 * Maps expense category string to Material Icon.
 */
fun categoryIconForName(category: String): ImageVector {
    return when (category) {
        "Food" -> Icons.Default.Restaurant
        "Travel" -> Icons.Default.DirectionsCar
        "Stay" -> Icons.Default.Hotel
        "Shopping" -> Icons.Default.ShoppingBag
        else -> Icons.Default.ReceiptLong
    }
}

/**
 * Contextual top app bar with square brushed-titanium back button, title, optional subtitle, and trailing actions.
 */
@Composable
fun HisaabTopBar(
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TitaniumSurface)
                        .border(1.dp, TitaniumOutline, RoundedCornerShape(10.dp))
                        .clickable(onClick = onBackClick)
                        .testTag("back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = trailingContent
            )
        }
    }
}

/**
 * Square 40.dp brushed-titanium icon button used in top bars.
 */
@Composable
fun TitaniumIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = tint,
    testTag: String? = null
) {
    val taggedModifier = if (!testTag.isNullOrBlank()) {
        modifier.testTag(testTag)
    } else {
        modifier
    }
    Box(
        modifier = taggedModifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TitaniumSurface)
            .border(1.dp, TitaniumOutline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 4-tab frosted dark obsidian bottom navigation bar (Home, Groups, Activity, Profile)
 * with 1.dp #242936 top border and brushed-gold active indicator.
 */
@Composable
fun HisaabBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val strings = com.example.ui.theme.LocalHisaabStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBackground.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = TitaniumOutline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = strings.tr("Home", "Home", "होम"),
                selected = selectedTab == 0,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_tab_home",
                onClick = { onSelectTab(0) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.groupsTab,
                selected = selectedTab == 1,
                selectedIcon = Icons.Filled.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                testTag = "nav_tab_groups",
                onClick = { onSelectTab(1) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.activityTab,
                selected = selectedTab == 2,
                selectedIcon = Icons.Filled.ReceiptLong,
                unselectedIcon = Icons.Outlined.ReceiptLong,
                testTag = "nav_tab_activity",
                onClick = { onSelectTab(2) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.profileTab,
                selected = selectedTab == 3,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_tab_profile",
                onClick = { onSelectTab(3) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) {
        BrushedGoldPrimary
    } else {
        HisaabColors.surfaceMuted
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

// ------------------------------------------------------------------------
// Jetpack Credential Manager Google Sign-In Helpers
// ------------------------------------------------------------------------

private const val AUTH_TAG = "HisaabGoogleAuth"

private suspend fun authenticateWithOption(context: Context, option: androidx.credentials.CredentialOption): Boolean {
    val credentialManager = CredentialManager.create(context)
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()

    val result = credentialManager.getCredential(context, request)
    val credential = result.credential

    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
        return true
    }
    return false
}

private fun resolveWebClientIdSafely(context: Context): String {
    return try {
        val direct = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        if (!direct.isNullOrBlank()) {
            direct
        } else {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else ""
        }
    } catch (t: Throwable) {
        Log.e(AUTH_TAG, "Failed to resolve default_web_client_id safely", t)
        ""
    }
}

suspend fun attemptAutoSignIn(context: Context): Boolean {
    return try {
        val webClientId = resolveWebClientIdSafely(context)
        if (webClientId.isBlank()) {
            Log.w(AUTH_TAG, "default_web_client_id is blank; skipping silent sign-in.")
            return false
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .build()

        authenticateWithOption(context, googleIdOption)
    } catch (e: NoCredentialException) {
        false
    } catch (e: GetCredentialCancellationException) {
        false
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Log.e(AUTH_TAG, "Silent sign-in failed", t)
        false
    }
}

suspend fun onGoogleSignInClicked(context: Context, onError: (String) -> Unit = {}): Boolean {
    return try {
        val webClientId = resolveWebClientIdSafely(context)
        if (webClientId.isBlank()) {
            onError("Google Sign-In client ID (default_web_client_id) is unavailable.")
            return false
        }
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        authenticateWithOption(context, signInWithGoogleOption)
    } catch (e: GetCredentialCancellationException) {
        false
    } catch (e: NoCredentialException) {
        Log.e(AUTH_TAG, "No Google accounts available on device", e)
        onError("No Google account found on this device. Add a Google account in device settings.")
        false
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Log.e(AUTH_TAG, "Interactive Google Sign-In failed", t)
        onError("Google Sign-In failed: ${t.localizedMessage ?: "Check Google account settings"}")
        false
    }
}

suspend fun signOutGoogleAndFirebase(context: Context) {
    withContext(NonCancellable) {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (t: Throwable) {
            Log.e(AUTH_TAG, "Failed to sign out FirebaseAuth", t)
        }
        try {
            val credentialManager = CredentialManager.create(context)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (t: Throwable) {
            Log.e(AUTH_TAG, "Failed to clear credential manager state", t)
        }
    }
}
