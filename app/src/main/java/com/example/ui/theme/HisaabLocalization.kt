package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage {
    ENGLISH,
    HINGLISH,
    HINDI
}

fun appLanguageFromCode(language: String): AppLanguage {
    return when {
        language.equals("English", ignoreCase = true) || language.equals("ENGLISH", ignoreCase = true) -> AppLanguage.ENGLISH
        language.equals("Hindi", ignoreCase = true) || language.equals("HINDI", ignoreCase = true) || language.contains("हिं") -> AppLanguage.HINDI
        else -> AppLanguage.HINGLISH
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.HINGLISH }

data class HisaabStringTable(
    val language: AppLanguage,
    val languageCode: String,
    val tagline: String,
    val totalMilnaHai: String,
    val totalDenaHai: String,
    val netHisaabSummary: String,
    val youAreOwedLabel: String,
    val youOweLabel: String,
    val settledLabel: String,
    val settleUpLabel: String,
    val splitBreakdownLabel: String,
    val yourShareLabel: String,
    val settleThisExpenseLabel: String,
    val amountToSettleLabel: String,
    val groupsTab: String,
    val activityTab: String,
    val buddyAiTab: String,
    val profileTab: String,
    val searchGroupsPlaceholder: String,
    val filterAll: String,
    val filterUnsettled: String,
    val filterMilnaHai: String,
    val filterDenaHai: String,
    val filterSettled: String,
    val emptyGroupsTitle: String,
    val emptyGroupsSubtitle: String,
    val createFirstGroupCta: String,
    val joinGroupViaCodeCta: String,
    val newGroupFabLabel: String,
    val createGroupTitle: String,
    val createGroupSubtitle: String,
    val addMembersTitle: String,
    val addMemberSectionTitle: String,
    val friendNameLabel: String,
    val mobileNumberLabel: String,
    val addMemberButton: String,
    val autoDetectHelperText: String,
    val duplicateMemberSnackbar: String,
    val finishAndOpenGroup: String,
    val activityFeedTitle: String,
    val activityFeedSubtitle: String,
    val emptyActivityText: String,
    val buddyHeaderTitle: String,
    val buddyHeaderSubtitle: String,
    val buddyInputPlaceholder: String,
    val profileAndSettingsTitle: String,
    val profileAndSettingsSubtitle: String,
    val paymentAndUpiSection: String,
    val appPreferencesSection: String,
    val appLanguageLabel: String,
    val darkModeLabel: String,
    val signOutButton: String,
    val deleteAccountButton: String
) {
    fun tr(en: String, hinglish: String, hi: String): String {
        return when (language) {
            AppLanguage.ENGLISH -> en
            AppLanguage.HINGLISH -> hinglish
            AppLanguage.HINDI -> hi
        }
    }
}

@Composable
fun trText(en: String, hinglish: String, hi: String): String {
    return LocalHisaabStrings.current.tr(en = en, hinglish = hinglish, hi = hi)
}

val EnglishStrings = HisaabStringTable(
    language = AppLanguage.ENGLISH,
    languageCode = "English",
    tagline = "Split group expenses effortlessly, with zero awkwardness.",
    totalMilnaHai = "You are owed",
    totalDenaHai = "You owe",
    netHisaabSummary = "OVERALL BALANCE SUMMARY",
    youAreOwedLabel = "You are owed",
    youOweLabel = "You owe",
    settledLabel = "Settled",
    settleUpLabel = "Settle Up",
    splitBreakdownLabel = "Split Breakdown",
    yourShareLabel = "Your share",
    settleThisExpenseLabel = "Settle This Expense",
    amountToSettleLabel = "Amount to Settle",
    groupsTab = "Groups",
    activityTab = "Activity",
    buddyAiTab = "Buddy AI",
    profileTab = "Profile",
    searchGroupsPlaceholder = "Search groups by name or category...",
    filterAll = "All",
    filterUnsettled = "Unsettled",
    filterMilnaHai = "You are owed",
    filterDenaHai = "You owe",
    filterSettled = "Settled",
    emptyGroupsTitle = "No pending groups yet!",
    emptyGroupsSubtitle = "Create your first group and add friends by their +91 mobile number to start splitting expenses.",
    createFirstGroupCta = "Create First Group",
    joinGroupViaCodeCta = "Join Group via 6-Digit Code",
    newGroupFabLabel = "New Group",
    createGroupTitle = "Create New Group",
    createGroupSubtitle = "Set up a new shared ledger",
    addMembersTitle = "Add Members & Invite",
    addMemberSectionTitle = "ADD FRIEND BY +91 NUMBER",
    friendNameLabel = "Friend's Name (e.g. Rohan)",
    mobileNumberLabel = "+91 Mobile Number (10 digits)",
    addMemberButton = "Add Member to Group",
    autoDetectHelperText = "Hisaab automatically detects registered users by phone number or creates a placeholder that auto-links when they sign up.",
    duplicateMemberSnackbar = "This member is already in the group",
    finishAndOpenGroup = "Done · Open Group",
    activityFeedTitle = "Activity Feed",
    activityFeedSubtitle = "Real-time chronological multi-user ledger",
    emptyActivityText = "No activity recorded yet. Create a group and add your first expense!",
    buddyHeaderTitle = "Buddy · AI Expense Assistant",
    buddyHeaderSubtitle = "Live Firestore Ledger · Real-Time Balance AI",
    buddyInputPlaceholder = "Ask Buddy about your group balances or draft an expense...",
    profileAndSettingsTitle = "Profile & Settings",
    profileAndSettingsSubtitle = "UPI ID, Theme, Language & Account Controls",
    paymentAndUpiSection = "PAYMENT & UPI SETTINGS",
    appPreferencesSection = "APP PREFERENCES",
    appLanguageLabel = "App Language",
    darkModeLabel = "Dark Mode (Warm Obsidian)",
    signOutButton = "Sign Out",
    deleteAccountButton = "Delete Account Permanently"
)

val HinglishStrings = HisaabStringTable(
    language = AppLanguage.HINGLISH,
    languageCode = "Hinglish",
    tagline = "Hisaab kitaab, bina jhagde ke.",
    totalMilnaHai = "Aapko Milna Hai",
    totalDenaHai = "Aapko Dena Hai",
    netHisaabSummary = "OVERALL HISAAB SUMMARY",
    youAreOwedLabel = "Aapko Milna Hai",
    youOweLabel = "Aapko Dena Hai",
    settledLabel = "Settled",
    settleUpLabel = "Hisaab Chukayein",
    splitBreakdownLabel = "Split Breakdown",
    yourShareLabel = "Aapka Hissa",
    settleThisExpenseLabel = "Is Expense Ko Settle Karein",
    amountToSettleLabel = "Settle Karne Ka Amount",
    groupsTab = "Groups",
    activityTab = "Activity",
    buddyAiTab = "Buddy AI",
    profileTab = "Profile",
    searchGroupsPlaceholder = "Groups search karein (Goa, Flat, Chai...)",
    filterAll = "Sabhi",
    filterUnsettled = "Baaki Hai",
    filterMilnaHai = "Milna Hai",
    filterDenaHai = "Dena Hai",
    filterSettled = "Settled",
    emptyGroupsTitle = "Koi hisaab pending nahi!",
    emptyGroupsSubtitle = "Apna pehla group banayein — doston ka naam aur +91 number daal kar turant kharcha split karein.",
    createFirstGroupCta = "Pehla Group Banayein",
    joinGroupViaCodeCta = "6-Digit Code Se Group Join Karein",
    newGroupFabLabel = "Naya Group",
    createGroupTitle = "Naya Group Banayein",
    createGroupSubtitle = "Doston ke saath hisaab shuru karein",
    addMembersTitle = "Members Jodein & Invite Karein",
    addMemberSectionTitle = "+91 NUMBER SE DOST JODEIN",
    friendNameLabel = "Dost Ka Naam (e.g. Rohan)",
    mobileNumberLabel = "+91 Mobile Number (10 digits)",
    addMemberButton = "Group Mein Member Jodein",
    autoDetectHelperText = "Hisaab apne-aap detect karta hai agar aapka dost registered hai. Agar app par nahi hai toh placeholder banega aur join karte hi auto-link ho jayega!",
    duplicateMemberSnackbar = "Yeh member pehle se group mein hai",
    finishAndOpenGroup = "Done · Group Kholein",
    activityFeedTitle = "Activity Feed",
    activityFeedSubtitle = "Live multi-user hisaab updates",
    emptyActivityText = "Abhi tak koi activity nahi hai. Group banayein aur kharcha add karein!",
    buddyHeaderTitle = "Buddy · AI Hisaab Assistant",
    buddyHeaderSubtitle = "Live Firestore Ledger · Hinglish + ₹ Aware",
    buddyInputPlaceholder = "Buddy se Hinglish mein hisaab poochein...",
    profileAndSettingsTitle = "Profile & Settings",
    profileAndSettingsSubtitle = "UPI ID, Theme, Bhasha & Account Controls",
    paymentAndUpiSection = "PAYMENT & UPI SETTINGS",
    appPreferencesSection = "APP PREFERENCES",
    appLanguageLabel = "App Bhasha (Language)",
    darkModeLabel = "Dark Mode (Warm Obsidian)",
    signOutButton = "Sign Out Karein",
    deleteAccountButton = "Account Hamesha Ke Liye Delete Karein"
)

val HindiStrings = HisaabStringTable(
    language = AppLanguage.HINDI,
    languageCode = "Hindi",
    tagline = "हिसाब किताब, बिना झगड़े के।",
    totalMilnaHai = "आपको मिलना है",
    totalDenaHai = "आपको देना है",
    netHisaabSummary = "कुल हिसाब सारांश",
    youAreOwedLabel = "आपको मिलना है",
    youOweLabel = "आपको देना है",
    settledLabel = "बराबर",
    settleUpLabel = "हिसाब चुकाएं",
    splitBreakdownLabel = "खर्च का बंटवारा",
    yourShareLabel = "आपका हिस्सा",
    settleThisExpenseLabel = "इस खर्च का हिसाब करें",
    amountToSettleLabel = "चुकाने की राशि",
    groupsTab = "ग्रुप्स",
    activityTab = "गतिविधि",
    buddyAiTab = "बडी एआई",
    profileTab = "प्रोफ़ाइल",
    searchGroupsPlaceholder = "ग्रुप खोजें (गोवा, फ्लैट, चाय...)",
    filterAll = "सभी",
    filterUnsettled = "बाकी हिसाब",
    filterMilnaHai = "आपको मिलना है",
    filterDenaHai = "आपको देना है",
    filterSettled = "बराबर",
    emptyGroupsTitle = "कोई हिसाब बाकी नहीं!",
    emptyGroupsSubtitle = "अपना पहला ग्रुप बनाएं — दोस्तों का नाम और +91 नंबर डालकर तुरंत खर्चा बांटें।",
    createFirstGroupCta = "पहला ग्रुप बनाएं",
    joinGroupViaCodeCta = "6-अंकों के कोड से ग्रुप से जुड़ें",
    newGroupFabLabel = "नया ग्रुप",
    createGroupTitle = "नया ग्रुप बनाएं",
    createGroupSubtitle = "दोस्तों के साथ साझा खाता शुरू करें",
    addMembersTitle = "सदस्य जोड़ें और आमंत्रित करें",
    addMemberSectionTitle = "+91 नंबर से दोस्त जोड़ें",
    friendNameLabel = "दोस्त का नाम (उदा. रोहन)",
    mobileNumberLabel = "+91 मोबाइल नंबर (10 अंक)",
    addMemberButton = "ग्रुप में सदस्य जोड़ें",
    autoDetectHelperText = "हिसाब अपने-आप पता लगाता है कि आपका दोस्त ऐप पर है या नहीं। ऐप जॉइन करते ही पुराना हिसाब अपने-आप जुड़ जाएगा!",
    duplicateMemberSnackbar = "यह सदस्य पहले से ग्रुप में है",
    finishAndOpenGroup = "पूरा हुआ · ग्रुप खोलें",
    activityFeedTitle = "गतिविधि फ़ीड",
    activityFeedSubtitle = "रीयल-टाइम साझा खाता अपडेट",
    emptyActivityText = "अभी तक कोई गतिविधि नहीं है। नया ग्रुप बनाएं और खर्चा जोड़ें!",
    buddyHeaderTitle = "बडी · एआई हिसाब सहायक",
    buddyHeaderSubtitle = "लाइव खाता · ₹ सहायक",
    buddyInputPlaceholder = "बडी से अपने ग्रुप के हिसाब के बारे में पूछें...",
    profileAndSettingsTitle = "प्रोफ़ाइल और सेटिंग्स",
    profileAndSettingsSubtitle = "यूपीआई आईडी, थीम, भाषा और खाता नियंत्रण",
    paymentAndUpiSection = "भुगतान और यूपीआई सेटिंग्स",
    appPreferencesSection = "ऐप प्राथमिकताएं",
    appLanguageLabel = "ऐप की भाषा",
    darkModeLabel = "डार्क मोड",
    signOutButton = "साइन आउट करें",
    deleteAccountButton = "खाता हमेशा के लिए हटाएं"
)

fun stringsForLanguage(language: String): HisaabStringTable {
    return when (appLanguageFromCode(language)) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.HINDI -> HindiStrings
        AppLanguage.HINGLISH -> HinglishStrings
    }
}

val LocalHisaabStrings = staticCompositionLocalOf { HinglishStrings }
