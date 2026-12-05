package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.data.normalizeIndianPhone
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private data class OnboardingSlide(
    val stepTitle: String,
    val stepSubtitle: String,
    val previewTitle: String,
    val previewSubtitle: String,
    val previewBadge: String,
    val isPositive: Boolean
)

/**
 * Screen 1: Welcome & 3-Step Onboarding
 */
@Composable
fun WelcomeOnboardingScreen(
    onFinishOnboarding: () -> Unit
) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                stepTitle = "1. Group banao — Trip, flat, ya office chai",
                stepSubtitle = "Create a group in seconds and add friends using only their name and +91 mobile number — Hisaab auto-detects if they are registered or creates an auto-linking placeholder.",
                previewTitle = "Goa Trip 2026",
                previewSubtitle = "4 members • Auto-linked +91 accounts",
                previewBadge = "Milna hai · +₹1,850",
                isPositive = true
            ),
            OnboardingSlide(
                stepTitle = "2. Kharch jodo — Equally, Exact, %, ya Shares",
                stepSubtitle = "Split any bill with 4 flexible modes and live tabular-nums rupee validation so nobody argues over the math.",
                previewTitle = "Beach Shack Dinner",
                previewSubtitle = "Paid ₹4,800 • Split equally (₹1,200/each)",
                previewBadge = "Milna hai · +₹3,600",
                isPositive = true
            ),
            OnboardingSlide(
                stepTitle = "3. Direct UPI se settle karo — Bina jhagde ke",
                stepSubtitle = "Simplify group debts automatically, ask Buddy AI on your live Firestore ledger, and pay directly via any Android UPI app.",
                previewTitle = "Flat 4B Utilities",
                previewSubtitle = "Simplified debt: Direct UPI intent",
                previewBadge = "Dena hai · −₹820",
                isPositive = false
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val slide = slides[currentIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Header + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Hisaab",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Hisaab kitaab, bina jhagde ke",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Center Live Preview Card + Value Prop
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLowest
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (currentIndex == 0) Icons.Default.FlightTakeoff
                                    else if (currentIndex == 1) Icons.Default.Restaurant
                                    else Icons.Default.Home,
                                    contentDescription = "Preview Icon",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = slide.previewTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = slide.previewSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "REAL MULTI-USER LEDGER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Auto placeholder linking • Tabular ₹ accuracy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (slide.isPositive) HisaabColors.successContainer
                                    else HisaabColors.errorContainer
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = slide.previewBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (slide.isPositive) HisaabColors.success else HisaabColors.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.indices.forEach { idx ->
                    val isSelected = idx == currentIndex
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (isSelected) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                            .clickable { currentIndex = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = slide.stepTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = slide.stepSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Bottom Next CTA
        Button(
            onClick = {
                if (currentIndex < slides.lastIndex) {
                    currentIndex += 1
                } else {
                    onFinishOnboarding()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_next_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = if (currentIndex < slides.lastIndex) "Next" else "Get started · Shuru karein",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Next"
            )
        }
    }
}

/**
 * Screen 2: Real Firebase Phone OTP Authentication + Google Sign-In via Credential Manager
 * (Zero hardcoded dummy OTP bypass)
 */
@Composable
fun OtpLoginScreen(
    onPhoneAuthCompleted: (phone: String, name: String, upiId: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var userUpiId by remember { mutableStateOf("") }

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(context)
    }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000)
            resendSeconds -= 1
        }
    }

    fun triggerRealPhoneOtp(forceResend: Boolean = false) {
        val normalizedPhone = normalizeIndianPhone(phoneNumber)
        if (normalizedPhone == null) {
            onShowMessage("Enter a valid 10-digit +91 Indian mobile number")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onShowMessage("Activity context unavailable for Phone Auth")
            return
        }

        isSendingOtp = true
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                isSendingOtp = false
                isVerifyingOtp = true
                coroutineScope.launch {
                    try {
                        FirebaseAuth.getInstance().signInWithCredential(credential).await()
                        isVerifyingOtp = false
                        onPhoneAuthCompleted(normalizedPhone, userName, userUpiId)
                    } catch (e: Exception) {
                        isVerifyingOtp = false
                        onShowMessage("Auto-verification sign-in failed: ${e.localizedMessage}")
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isSendingOtp = false
                onShowMessage("SMS OTP verification failed: ${e.localizedMessage ?: "Use Google Sign-In below"}")
            }

            override fun onCodeSent(
                verifId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                isSendingOtp = false
                verificationId = verifId
                resendToken = token
                resendSeconds = 30
                onShowMessage("6-digit SMS OTP sent to $normalizedPhone")
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
            .setPhoneNumber(normalizedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (forceResend && resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken!!)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "₹",
                    fontFamily = FiraCodeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Welcome to Hisaab",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Sign in with your +91 mobile number or Google account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Step 1: Mobile Number Input Card (Real Firebase Phone Auth)
        HisaabCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "INDIAN MOBILE NUMBER (+91 E.164)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🇮🇳 +91",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { input ->
                            phoneNumber = input.filter { it.isDigit() || it == ' ' }.take(12)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("phone_number_input"),
                        singleLine = true,
                        placeholder = { Text("10-digit mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                OutlinedButton(
                    onClick = { triggerRealPhoneOtp(forceResend = false) },
                    enabled = !isSendingOtp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_otp_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    if (isSendingOtp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sending SMS OTP...",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = "Send OTP",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (verificationId != null) "OTP Sent via Firebase SMS" else "Send SMS OTP",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Step 2: 6-Digit OTP Verification & User Profile Setup
        HisaabCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "6-DIGIT SMS OTP VERIFICATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (verificationId != null) {
                        Text(
                            text = if (resendSeconds > 0) "Resend in 00:${resendSeconds.toString().padStart(2, '0')}" else "Resend OTP",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.clickable(enabled = resendSeconds == 0 && !isSendingOtp) {
                                triggerRealPhoneOtp(forceResend = true)
                            }
                        )
                    }
                }

                // 6-Digit Visual Boxes
                val digits = otpCode.padEnd(6, ' ').take(6)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    digits.forEachIndexed { idx, ch ->
                        val isActive = idx == otpCode.length.coerceAtMost(5)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.surfaceContainerLow)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.toString().trim(),
                                style = HisaabMonoTextStyles.CardAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { newOtp ->
                        otpCode = newOtp.filter { it.isDigit() }.take(6)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_code_input"),
                    label = { Text("Enter 6-digit SMS OTP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(8.dp)
                )

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "YOUR HISAAB PROFILE (AUTO-LINKS EXISTING GROUPS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it.take(40) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_name_input"),
                    label = { Text("Your full name (Aapka naam)") },
                    placeholder = { Text("e.g. Rohan Kulkarni") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Name"
                        )
                    },
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = userUpiId,
                    onValueChange = { userUpiId = it.trim().take(50) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_upi_input"),
                    label = { Text("Your UPI ID (optional, e.g. name@okicici)") },
                    placeholder = { Text("name@okicici") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.CurrencyRupee,
                            contentDescription = "UPI ID"
                        )
                    },
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        val normPhone = normalizeIndianPhone(phoneNumber)
                        if (normPhone == null) {
                            onShowMessage("Enter a valid 10-digit +91 mobile number first")
                            return@Button
                        }
                        val currentVerifId = verificationId
                        if (currentVerifId.isNullOrBlank()) {
                            onShowMessage("Tap 'Send SMS OTP' first to receive your verification code")
                            return@Button
                        }
                        if (otpCode.length != 6) {
                            onShowMessage("Enter the 6-digit SMS OTP sent to $normPhone")
                            return@Button
                        }
                        if (userName.isBlank()) {
                            onShowMessage("Enter your full name")
                            return@Button
                        }
                        isVerifyingOtp = true
                        coroutineScope.launch {
                            try {
                                val credential = PhoneAuthProvider.getCredential(currentVerifId, otpCode)
                                FirebaseAuth.getInstance().signInWithCredential(credential).await()
                                isVerifyingOtp = false
                                onPhoneAuthCompleted(normPhone, userName.trim(), userUpiId.trim())
                            } catch (e: Exception) {
                                isVerifyingOtp = false
                                onShowMessage("Invalid OTP or verification failed: ${e.localizedMessage ?: "Try again"}")
                            }
                        }
                    },
                    enabled = !isVerifyingOtp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("verify_continue_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isVerifyingOtp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verifying OTP...",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Verify",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verify OTP & Continue",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Google Sign-In via Jetpack Credential Manager
        HisaabCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = HisaabColors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = "Google Sign-In",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Instant Sign-In with Google",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "Sign in with Google and link your +91 mobile number on the next step to automatically claim any groups or balances friends added for you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        if (!isGoogleLoading) {
                            isGoogleLoading = true
                            coroutineScope.launch {
                                val ok = onGoogleSignInClicked(context) { err ->
                                    onShowMessage(err)
                                }
                                isGoogleLoading = false
                                if (ok) {
                                    onShowMessage("Signed in with Google!")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Google Sign-In",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Text(
            text = "By continuing, you agree to Hisaab's Terms of Service & Privacy Policy. Built for Indian groups & UPI.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Mandatory Post-Auth Profile Setup (+91 Mobile Number & UPI ID)
 * Triggered right after first Google Sign-In (or when phone/name is missing) so automatic
 * placeholder-to-real account linking (`placeholder_+91XXXXXXXXXX` -> `realUid`) runs immediately.
 */
@Composable
fun CompleteProfileSetupScreen(
    currentProfile: UserProfile,
    onCompleteProfile: (name: String, phone: String, upiId: String) -> Unit
) {
    var name by remember(currentProfile.name) { mutableStateOf(currentProfile.name) }
    var phone by remember(currentProfile.phone) {
        mutableStateOf(currentProfile.phone.removePrefix("+91").trim())
    }
    var upiId by remember(currentProfile.upiId) { mutableStateOf(currentProfile.upiId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = "Link +91 Account",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Link Your +91 Mobile & UPI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Auto-claims any groups & splits friends created with your number",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HisaabCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "COMPLETE YOUR HISAAB PROFILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_profile_name_input"),
                    label = { Text("Your Full Name *") },
                    placeholder = { Text("e.g. Aarav Mehta") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🇮🇳 +91",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            phone = input.filter { it.isDigit() }.take(10)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("complete_profile_phone_input"),
                        label = { Text("10-Digit Mobile Number *") },
                        placeholder = { Text("9876543210") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.trim().take(50) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_profile_upi_input"),
                    label = { Text("Your UPI ID (for receiving settlements)") },
                    placeholder = { Text("e.g. aarav@okicici") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceContainerLow)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "When you tap Save & Link below, Hisaab automatically searches all Firestore groups for placeholder_+91${phone.filter { it.isDigit() }} and links your real account while preserving every ₹ of historical balances.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        onCompleteProfile(name, "+91$phone", upiId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("complete_profile_submit_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Save & Link"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save Profile & Auto-Link Groups",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
