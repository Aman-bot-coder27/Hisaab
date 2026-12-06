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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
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
 * Structured Minimal Card with 1.dp outlineVariant border, 8.dp corners, and 0.dp elevation.
 */
@Composable
fun HisaabCard(
    modifier: Modifier = Modifier,
    containerColor: Color = HisaabColors.surfaceContainerLowest,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(content = content)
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
        modifier = modifier
    )
}

/**
 * Semantic balance pill badge ("You are owed / Aapko Milna Hai / आपको मिलना है +₹1,850", etc.).
 */
@Composable
fun SemanticBalanceBadge(
    netAmount: Long,
    modifier: Modifier = Modifier,
    showAmount: Boolean = true
) {
    val strings = com.example.ui.theme.LocalHisaabStrings.current
    val (bgColor, textColor, label) = when {
        netAmount > 0L -> Triple(
            HisaabColors.successContainer,
            HisaabColors.success,
            if (showAmount) "${strings.youAreOwedLabel} · ${DebtSimplifier.formatSignedRupees(netAmount)}" else strings.youAreOwedLabel
        )
        netAmount < 0L -> Triple(
            HisaabColors.errorContainer,
            HisaabColors.error,
            if (showAmount) "${strings.youOweLabel} · ${DebtSimplifier.formatSignedRupees(netAmount)}" else strings.youOweLabel
        )
        else -> Triple(
            HisaabColors.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            if (showAmount) "${strings.settledLabel} · ₹0" else strings.settledLabel
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor
        )
    }
}

/**
 * Circular initials avatar with distinct Sunlit Terracotta / Coastal Teal palette accents.
 */
@Composable
fun MemberAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    isPlaceholder: Boolean = false,
    accentIndex: Int = 0
) {
    val bgColors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        HisaabColors.warningContainer,
        HisaabColors.surfaceContainerHigh
    )
    val fgColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        HisaabColors.warning,
        MaterialTheme.colorScheme.onSurfaceVariant
    )
    val idx = if (isPlaceholder) 3 else (kotlin.math.abs(initials.hashCode() + accentIndex) % 3)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColors[idx])
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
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
        else -> Icons.Default.Groups
    }
}

/**
 * Maps expense category string to Material Icon.
 */
fun categoryIconForName(category: String): ImageVector {
    return when (category) {
        "Food" -> Icons.Default.Restaurant
        "Travel" -> Icons.Default.TwoWheeler
        "Stay" -> Icons.Default.Hotel
        "Shopping" -> Icons.Default.ShoppingBag
        else -> Icons.Default.ReceiptLong
    }
}

/**
 * Standard top app bar with back button, title, optional subtitle, and trailing actions.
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
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            } else {
                Spacer(modifier = Modifier.width(4.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = trailingContent
            )
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * 3-tab bottom navigation bar (Groups, Activity, Profile) with zero drop shadow & 1.dp top border.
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
            .background(HisaabColors.surfaceContainerLowest)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = strings.groupsTab,
                selected = selectedTab == 0,
                selectedIcon = Icons.Filled.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                testTag = "nav_tab_groups",
                onClick = { onSelectTab(0) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.activityTab,
                selected = selectedTab == 1,
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_tab_activity",
                onClick = { onSelectTab(1) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.profileTab,
                selected = selectedTab == 2,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_tab_profile",
                onClick = { onSelectTab(2) },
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
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent
                )
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor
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
