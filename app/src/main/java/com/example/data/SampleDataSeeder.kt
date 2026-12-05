package com.example.data

/**
 * Production clean state helper (0 fake pre-loaded demo groups).
 * Every newly registered user starts with 0 groups ("Koi hisaab pending nahi!").
 */
object SampleDataSeeder {
    fun emptyProfile(uid: String = ""): UserProfile = UserProfile(
        id = uid,
        name = "",
        phone = "",
        upiId = "",
        language = "Hinglish",
        darkMode = false,
        updatedAt = System.currentTimeMillis()
    )
}
