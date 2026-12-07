package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HisaabPdfAndNotificationHelper {

    const val NOTIFICATION_CHANNEL_ID = "hisaab_updates"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Hisaab Ledger & Settlement Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time notifications for expense edits, settlements, and group updates"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showSystemNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        return try {
            ensureNotificationChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(notificationId, notif)
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Generates a clean, human-readable WhatsApp bullet summary (NO raw CSV commas)
     * for either a single group or all-time app history.
     */
    fun buildCleanWhatsAppSummary(
        profile: UserProfile,
        groups: List<HisaabGroup>,
        expenses: List<HisaabExpense>,
        settlements: List<HisaabSettlement>,
        targetGroupId: String? = null
    ): String {
        val selectedGroups = if (targetGroupId != null) {
            groups.filter { it.id == targetGroupId }
        } else {
            groups
        }
        val dateStamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val sb = StringBuilder()
        val scopeTitle = if (targetGroupId != null && selectedGroups.isNotEmpty()) {
            "Group Statement: ${selectedGroups.first().name}"
        } else {
            "All-Time Complete History (${selectedGroups.size} Groups)"
        }

        sb.appendLine("*HISAAB STATEMENT — Bina Jhagde Ke*")
        sb.appendLine("• Scope: $scopeTitle")
        sb.appendLine("• Member: ${profile.name.ifBlank { "Hisaab User" }} (${formatIndianPhoneDisplay(profile.phone)})")
        sb.appendLine("• Generated: $dateStamp")
        sb.appendLine("────────────────────────")

        if (selectedGroups.isEmpty()) {
            sb.appendLine("• No groups or expenses recorded yet.")
            return sb.toString().trim()
        }

        selectedGroups.forEach { grp ->
            val grpExpenses = expenses.filter { it.groupId == grp.id }.sortedByDescending { it.createdAt }
            val grpSettlements = settlements.filter { it.groupId == grp.id }.sortedByDescending { it.settledAt }
            val totalSpend = grpExpenses.sumOf { it.amount }
            val memberBalances = DebtSimplifier.computeMemberNetBalances(grp, grpExpenses, grpSettlements)
            val (userBreakdown, _) = DebtSimplifier.computeUserBalanceAndUnsettledExpenses(
                group = grp,
                expenses = grpExpenses,
                settlements = grpSettlements,
                currentUserId = profile.id
            )

            sb.appendLine()
            sb.appendLine("*Group: ${grp.name}* (${grp.type} • Code: ${grp.sixCharInviteCode})")
            sb.appendLine("• Total Group Spend: ${DebtSimplifier.formatRupees(totalSpend)}")
            sb.appendLine("• Aapko Milna Hai: +${DebtSimplifier.formatRupees(userBreakdown.milnaHaiTotal)}")
            sb.appendLine("• Aapko Dena Hai: −${DebtSimplifier.formatRupees(userBreakdown.denaHaiTotal)}")

            sb.appendLine("• *Member Net Balances:*")
            memberBalances.forEach { mb ->
                val statusStr = when {
                    mb.netAmount > 0L -> "Gets back +${DebtSimplifier.formatRupees(mb.netAmount)}"
                    mb.netAmount < 0L -> "Owes −${DebtSimplifier.formatRupees(kotlin.math.abs(mb.netAmount))}"
                    else -> "Settled ₹0 ✓"
                }
                sb.appendLine("   ◦ ${mb.member.name}: $statusStr")
            }

            if (grpExpenses.isNotEmpty()) {
                sb.appendLine("• *Expenses (${grpExpenses.size}):*")
                grpExpenses.forEach { exp ->
                    sb.appendLine("   ◦ [${exp.dateLabel}] ${exp.title} — ${DebtSimplifier.formatRupees(exp.amount)} (Paid by ${exp.paidByName}, ${exp.splitType} split)")
                    if (exp.editHistory.size > 1) {
                        exp.editHistory.forEach { audit ->
                            sb.appendLine("      ↳ Audit: $audit")
                        }
                    }
                }
            } else {
                sb.appendLine("• *Expenses:* None recorded")
            }

            if (grpSettlements.isNotEmpty()) {
                sb.appendLine("• *Settlements (${grpSettlements.size}):*")
                grpSettlements.forEach { set ->
                    sb.appendLine("   ◦ [${set.timestampLabel}] ${set.fromMemberName} → ${set.toMemberName}: ${DebtSimplifier.formatRupees(set.amount)} via ${set.method} (${set.effectiveStatus})")
                }
            }
            sb.appendLine("────────────────────────")
        }

        return sb.toString().trim()
    }

    private fun renderBrandedPdfDocument(
        profile: UserProfile,
        selectedGroups: List<HisaabGroup>,
        expenses: List<HisaabExpense>,
        settlements: List<HisaabSettlement>,
        targetGroupId: String?
    ): PdfDocument {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 width in points
        val pageHeight = 842 // A4 height in points
        val margin = 36f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(155, 47, 0) // Sunlit Terracotta #9B2F00
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 106, 97) // Deep Teal #006A61
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(70, 70, 70)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 35, 35)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val auditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 100, 100)
            textSize = 9f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 215, 208)
            strokeWidth = 1f
        }
        val bannerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(247, 243, 237)
        }

        var pageNumber = 1
        var currentPage = pdfDocument.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas: Canvas = currentPage.canvas
        var y = margin

        fun drawFooter(c: Canvas, pageNum: Int) {
            c.drawLine(margin, pageHeight - 34f, pageWidth - margin, pageHeight - 34f, dividerPaint)
            c.drawText(
                "Hisaab — Hisaab kitaab, bina jhagde ke • Page $pageNum",
                margin,
                pageHeight - 18f,
                auditPaint
            )
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 48f) {
                drawFooter(canvas, pageNumber)
                pdfDocument.finishPage(currentPage)
                pageNumber++
                currentPage = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = currentPage.canvas
                y = margin
            }
        }

        // Header Banner
        canvas.drawRect(margin, y, pageWidth - margin, y + 68f, bannerBgPaint)
        canvas.drawText("HISAAB OFFICIAL LEDGER STATEMENT", margin + 12f, y + 22f, titlePaint)
        val dateStamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val scopeLabel = if (targetGroupId != null && selectedGroups.isNotEmpty()) {
            "Single Group Statement: ${selectedGroups.first().name}"
        } else {
            "All-Time Complete History (${selectedGroups.size} Groups)"
        }
        canvas.drawText(scopeLabel, margin + 12f, y + 40f, sectionPaint)
        canvas.drawText(
            "Generated for: ${profile.name.ifBlank { "Hisaab Member" }} (${formatIndianPhoneDisplay(profile.phone)}) • $dateStamp",
            margin + 12f,
            y + 56f,
            bodyPaint
        )
        y += 84f

        if (selectedGroups.isEmpty()) {
            canvas.drawText("No groups or ledger records found.", margin, y, bodyPaint)
            y += 20f
        }

        selectedGroups.forEach { grp ->
            ensureSpace(90f)
            val grpExpenses = expenses.filter { it.groupId == grp.id }.sortedByDescending { it.createdAt }
            val grpSettlements = settlements.filter { it.groupId == grp.id }.sortedByDescending { it.settledAt }
            val totalSpend = grpExpenses.sumOf { it.amount }
            val memberBalances = DebtSimplifier.computeMemberNetBalances(grp, grpExpenses, grpSettlements)
            val (userBreakdown, unsettledList) = DebtSimplifier.computeUserBalanceAndUnsettledExpenses(
                group = grp,
                expenses = grpExpenses,
                settlements = grpSettlements,
                currentUserId = profile.id
            )
            val isGroupSettled = memberBalances.all { it.netAmount == 0L } && unsettledList.isEmpty()

            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 16f
            canvas.drawText(
                "GROUP: ${grp.name.uppercase(Locale.US)} (${grp.type} • Code: ${grp.sixCharInviteCode})",
                margin,
                y,
                subHeaderPaint
            )
            y += 16f
            canvas.drawText(
                "Total Spend: ${DebtSimplifier.formatRupees(totalSpend)}   |   Receivables: +${DebtSimplifier.formatRupees(userBreakdown.milnaHaiTotal)}   |   Payables: -${DebtSimplifier.formatRupees(userBreakdown.denaHaiTotal)}",
                margin,
                y,
                sectionPaint
            )
            y += 18f

            // Member Net Balances
            canvas.drawText("Member Net Balances (${grp.parsedMembers().size} members):", margin, y, sectionPaint)
            y += 14f
            memberBalances.forEach { mb ->
                ensureSpace(16f)
                val netStr = when {
                    mb.netAmount > 0L -> "+${DebtSimplifier.formatRupees(mb.netAmount)} (Owed)"
                    mb.netAmount < 0L -> "-${DebtSimplifier.formatRupees(kotlin.math.abs(mb.netAmount))} (Owes)"
                    else -> "Settled ₹0 ✓"
                }
                canvas.drawText("  • ${mb.member.name}: $netStr", margin + 6f, y, bodyPaint)
                y += 14f
            }
            y += 6f

            // Expenses & Audit History
            ensureSpace(24f)
            canvas.drawText("Expense Ledger & Audit Log (${grpExpenses.size}):", margin, y, sectionPaint)
            y += 14f
            if (grpExpenses.isEmpty()) {
                canvas.drawText("  • No expenses recorded in this group.", margin + 6f, y, bodyPaint)
                y += 16f
            } else {
                grpExpenses.forEach { exp ->
                    ensureSpace(34f)
                    val isExpSettled = !exp.isSoloPersonalExpense && (
                        isGroupSettled ||
                            grpSettlements.any { it.isVerifiedSettlement && it.expenseId == exp.id } ||
                            unsettledList.none { it.expense.id == exp.id }
                        )
                    val settledTag = when {
                        exp.isSoloPersonalExpense -> " [PERSONAL · NO SPLIT]"
                        isExpSettled -> " [✓ SETTLED]"
                        else -> ""
                    }
                    canvas.drawText(
                        "  • [${exp.dateLabel}] ${exp.title} — ${DebtSimplifier.formatRupees(exp.amount)} | Paid by ${exp.paidByName} (${exp.splitType})$settledTag",
                        margin + 6f,
                        y,
                        bodyPaint
                    )
                    y += 13f
                    val splitSummary = exp.splits.joinToString(", ") { sp ->
                        val mName = grp.parsedMembers().find { it.id == sp.memberId }?.name ?: sp.memberName
                        "$mName: ${DebtSimplifier.formatRupees(sp.amount)}"
                    }
                    if (splitSummary.isNotBlank()) {
                        ensureSpace(14f)
                        canvas.drawText("      Splits: ${splitSummary.take(95)}", margin + 12f, y, auditPaint)
                        y += 12f
                    }
                    val auditList = if (exp.editHistory.isNotEmpty()) {
                        exp.editHistory
                    } else {
                        listOf("${exp.dateLabel} • Created by ${exp.paidByName} (${DebtSimplifier.formatRupees(exp.amount)})")
                    }
                    auditList.forEach { auditEntry ->
                        ensureSpace(13f)
                        canvas.drawText("      Audit: ${auditEntry.take(95)}", margin + 12f, y, auditPaint)
                        y += 12f
                    }
                    y += 4f
                }
            }

            // Settlements History
            y += 4f
            ensureSpace(24f)
            canvas.drawText("Settlement Records (${grpSettlements.size}):", margin, y, sectionPaint)
            y += 14f
            if (grpSettlements.isEmpty()) {
                canvas.drawText("  • No settlements recorded yet.", margin + 6f, y, bodyPaint)
                y += 16f
            } else {
                grpSettlements.forEach { set ->
                    ensureSpace(16f)
                    canvas.drawText(
                        "  • [${set.timestampLabel}] ${set.fromMemberName} -> ${set.toMemberName}: ${DebtSimplifier.formatRupees(set.amount)} (${set.method} • ${set.effectiveStatus} • Ref: ${set.cleanUtr})",
                        margin + 6f,
                        y,
                        bodyPaint
                    )
                    y += 14f
                }
            }
            y += 10f
        }

        drawFooter(canvas, pageNumber)
        pdfDocument.finishPage(currentPage)
        return pdfDocument
    }

    /**
     * Generates a real multi-page branded PDF using `PdfDocument` and saves it directly
     * into the device's public `Downloads` folder (`MediaStore.Downloads` / `Environment.DIRECTORY_DOWNLOADS`),
     * returning the saved `Uri` and filename for the "Saved to Downloads" + "Open" snackbar action.
     */
    fun downloadBrandedPdfToDownloads(
        context: Context,
        profile: UserProfile,
        groups: List<HisaabGroup>,
        expenses: List<HisaabExpense>,
        settlements: List<HisaabSettlement>,
        targetGroupId: String? = null,
        onSavedToDownloads: (uri: Uri, fileName: String) -> Unit = { _, _ -> },
        onError: (String) -> Unit = {}
    ) {
        try {
            val selectedGroups = if (targetGroupId != null) {
                groups.filter { it.id == targetGroupId }
            } else {
                groups
            }
            val safeFileSlug = if (targetGroupId != null && selectedGroups.isNotEmpty()) {
                selectedGroups.first().name.filter { it.isLetterOrDigit() }.ifBlank { "Group" }
            } else {
                "All_History"
            }
            val timestampSuffix = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val fileName = "Hisaab_Statement_${safeFileSlug}_$timestampSuffix.pdf"

            val pdfDocument = renderBrandedPdfDocument(
                profile = profile,
                selectedGroups = selectedGroups,
                expenses = expenses,
                settlements = settlements,
                targetGroupId = targetGroupId
            )

            // Also keep a cache copy for FileProvider fallback opening
            val cacheFile = File(context.cacheDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                pdfDocument.writeTo(out)
            }
            val fallbackProviderUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            var downloadsUri: Uri? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val insertedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (insertedUri != null) {
                    resolver.openOutputStream(insertedUri)?.use { outStream ->
                        pdfDocument.writeTo(outStream)
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(insertedUri, contentValues, null, null)
                    downloadsUri = insertedUri
                }
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (downloadsDir != null && (downloadsDir.exists() || downloadsDir.mkdirs())) {
                    val outFile = File(downloadsDir, fileName)
                    FileOutputStream(outFile).use { outStream ->
                        pdfDocument.writeTo(outStream)
                    }
                }
            }

            pdfDocument.close()
            onSavedToDownloads(downloadsUri ?: fallbackProviderUri, fileName)
        } catch (e: Exception) {
            onError("Could not save PDF to Downloads: ${e.localizedMessage ?: "error"}")
        }
    }

    fun openPdfUri(
        context: Context,
        uri: Uri,
        onError: (String) -> Unit = {}
    ) {
        try {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Open Branded PDF Statement"))
        } catch (e: Exception) {
            onError("No PDF viewer app found to open statement.")
        }
    }

    /**
     * Generates an actual multi-page branded PDF document using Android's native `PdfDocument`
     * saved to `context.cacheDir`, and launches an Android chooser to view or share the `.pdf` via `FileProvider`.
     */
    fun generateAndShareBrandedPdf(
        context: Context,
        profile: UserProfile,
        groups: List<HisaabGroup>,
        expenses: List<HisaabExpense>,
        settlements: List<HisaabSettlement>,
        targetGroupId: String? = null,
        onError: (String) -> Unit = {}
    ) {
        try {
            val selectedGroups = if (targetGroupId != null) {
                groups.filter { it.id == targetGroupId }
            } else {
                groups
            }
            val pdfDocument = renderBrandedPdfDocument(
                profile = profile,
                selectedGroups = selectedGroups,
                expenses = expenses,
                settlements = settlements,
                targetGroupId = targetGroupId
            )

            val safeFileSlug = if (targetGroupId != null && selectedGroups.isNotEmpty()) {
                selectedGroups.first().name.filter { it.isLetterOrDigit() }.ifBlank { "Group" }
            } else {
                "All_History"
            }
            val pdfFile = File(context.cacheDir, "Hisaab_Statement_${safeFileSlug}.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            val pdfUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                putExtra(Intent.EXTRA_SUBJECT, "Hisaab PDF Statement - $safeFileSlug")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Branded PDF (.pdf)"))
        } catch (e: Exception) {
            onError("Could not generate PDF statement: ${e.localizedMessage ?: "error"}")
        }
    }
}
