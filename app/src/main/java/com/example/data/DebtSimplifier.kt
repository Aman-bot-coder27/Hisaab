package com.example.data

import kotlin.math.abs
import kotlin.math.min

/**
 * Calculates net balances per member and simplified/unsimplified debt settlements for a group.
 * Net Balance > 0 means "Milna hai" (member is owed money).
 * Net Balance < 0 means "Dena hai" (member owes money).
 */
object DebtSimplifier {

    fun formatRupees(amount: Long): String {
        return com.example.data.formatRupees(abs(amount), showSign = false)
    }

    fun formatRupeesDecimal(amount: Double, alwaysShowDecimals: Boolean = false): String {
        return com.example.data.formatRupeesDecimal(abs(amount), alwaysShowDecimals = alwaysShowDecimals)
    }

    fun enforceMinOneRupeeShares(rawShares: List<Double>, totalExpenseAmount: Double): List<Double> {
        return com.example.data.enforceMinOneRupeeShares(rawShares, totalExpenseAmount)
    }

    fun formatSignedRupees(amount: Long): String {
        return com.example.data.formatRupees(amount, showSign = true)
    }

    fun initialsFor(name: String): String {
        val clean = name.substringBefore("(").trim()
        val parts = clean.split(" ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "HM"
        }
    }

    fun computeMemberNetBalances(
        group: HisaabGroup,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>
    ): List<MemberNetBalance> {
        val members = group.parsedMembers()
        val map = calculateMemberNetBalances(members, expenses, settlements)
        return members.map { m ->
            MemberNetBalance(
                member = m,
                netAmount = (map[m.id] ?: 0).toLong()
            )
        }
    }

    fun computeSimplifiedDebts(
        netBalances: List<MemberNetBalance>,
        currentUserId: String = ""
    ): List<SuggestedSettlement> {
        val creditors = mutableListOf<Pair<GroupMember, Long>>()
        val debtors = mutableListOf<Pair<GroupMember, Long>>()

        for (item in netBalances) {
            if (item.netAmount > 0L) {
                creditors.add(item.member to item.netAmount)
            } else if (item.netAmount < 0L) {
                debtors.add(item.member to -item.netAmount)
            }
        }

        creditors.sortByDescending { it.second }
        debtors.sortByDescending { it.second }

        val result = mutableListOf<SuggestedSettlement>()
        var i = 0
        var j = 0

        while (i < debtors.size && j < creditors.size) {
            val (debtor, debtAmt) = debtors[i]
            val (creditor, credAmt) = creditors[j]
            val settled = min(debtAmt, credAmt)

            if (settled > 0L) {
                result.add(
                    SuggestedSettlement(
                        fromMember = debtor,
                        toMember = creditor,
                        amount = settled
                    )
                )
            }

            val newDebt = debtAmt - settled
            val newCred = credAmt - settled
            debtors[i] = debtor to newDebt
            creditors[j] = creditor to newCred

            if (newDebt == 0L) i++
            if (newCred == 0L) j++
        }

        return result.sortedWith(
            compareByDescending<SuggestedSettlement> { it.involvesUser(currentUserId) }
                .thenByDescending { it.amount }
        )
    }

    fun computePairwiseDebts(
        group: HisaabGroup,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>,
        currentUserId: String = ""
    ): List<SuggestedSettlement> {
        val memberMap = group.parsedMembers().associateBy { it.id }
        return calculateDirectPairwiseDebts(memberMap, expenses, settlements, currentUserId)
    }

    fun calculateMemberNetBalances(
        members: List<GroupMember>,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>
    ): Map<String, Int> {
        val balances = mutableMapOf<String, Int>()
        for (m in members) {
            balances[m.id] = 0
        }

        for (exp in expenses) {
            val totalPaid = exp.amount.toInt()
            val payerId = exp.paidById.ifBlank { exp.paidByMemberId }
            balances[payerId] = (balances[payerId] ?: 0) + totalPaid
            val splits = exp.parsedSplits()
            for ((memberId, share) in splits) {
                balances[memberId] = (balances[memberId] ?: 0) - share
            }
        }

        // Only VERIFIED settlements reduce group balances (PENDING_VERIFICATION & DISPUTED do not)
        for (set in settlements.filter { it.isVerifiedSettlement }) {
            val amt = set.amount.toInt()
            balances[set.fromMemberId] = (balances[set.fromMemberId] ?: 0) + amt
            balances[set.toMemberId] = (balances[set.toMemberId] ?: 0) - amt
        }

        return balances
    }

    /**
     * Computes:
     * 1. Two separate totals for currentUserId in the group:
     *    - milnaHaiTotal (+₹X): bills you paid that others still owe you
     *    - denaHaiTotal (−₹Y): bills others paid that you still owe
     * 2. Individual unsettled bills list so each bill can be settled individually.
     */
    fun computeUserBalanceAndUnsettledExpenses(
        group: HisaabGroup,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>,
        currentUserId: String
    ): Pair<UserGroupBalanceBreakdown, List<UnsettledExpenseItem>> {
        val members = group.parsedMembers()
        val memberMap = members.associateBy { it.id }

        // Trackverified settlements pool per directional pair (fromMemberId -> toMemberId)
        val verifiedPairPool = mutableMapOf<Pair<String, String>, Long>()
        for (set in settlements.filter { it.isVerifiedSettlement }) {
            if (set.fromMemberId != set.toMemberId && set.amount > 0L) {
                val key = set.fromMemberId to set.toMemberId
                verifiedPairPool[key] = (verifiedPairPool[key] ?: 0L) + set.amount
            }
        }

        val unsettledItems = mutableListOf<UnsettledExpenseItem>()

        // Apply verified settlements FIFO from oldest expense to newest expense
        val chronologicalExpenses = expenses.sortedBy { it.createdAt }
        for (exp in chronologicalExpenses) {
            val payerId = exp.paidById.ifBlank { exp.paidByMemberId }
            val creditorMember = memberMap[payerId]
                ?: GroupMember(
                    id = payerId,
                    name = exp.paidByName.ifBlank { "Member" },
                    avatarInitials = initialsFor(exp.paidByName.ifBlank { "Member" })
                )

            for ((memberId, rawShareInt) in exp.parsedSplits()) {
                val rawShare = rawShareInt.toLong()
                if (memberId == payerId || rawShare <= 0L) continue

                val key = memberId to payerId
                val availableSettled = verifiedPairPool[key] ?: 0L
                val applied = min(rawShare, availableSettled)
                val remainingOnBill = rawShare - applied
                verifiedPairPool[key] = availableSettled - applied

                if (remainingOnBill > 0L) {
                    val debtorMember = memberMap[memberId]
                        ?: GroupMember(
                            id = memberId,
                            name = "Member",
                            avatarInitials = "GM"
                        )
                    unsettledItems.add(
                        UnsettledExpenseItem(
                            expense = exp,
                            debtorMember = debtorMember,
                            creditorMember = creditorMember,
                            unsettledAmount = remainingOnBill,
                            isCurrentUserCreditor = payerId == currentUserId,
                            isCurrentUserDebtor = memberId == currentUserId
                        )
                    )
                }
            }
        }

        val milnaHaiTotal = unsettledItems
            .filter { it.isCurrentUserCreditor }
            .sumOf { it.unsettledAmount }

        val denaHaiTotal = unsettledItems
            .filter { it.isCurrentUserDebtor }
            .sumOf { it.unsettledAmount }

        val netBalances = computeMemberNetBalances(group, expenses, settlements)
        val myNet = netBalances.find { it.member.id == currentUserId }?.netAmount
            ?: (milnaHaiTotal - denaHaiTotal)

        val sortedUnsettled = unsettledItems.sortedWith(
            compareByDescending<UnsettledExpenseItem> {
                it.isCurrentUserDebtor || it.isCurrentUserCreditor
            }.thenByDescending { it.expense.createdAt }
        )

        return UserGroupBalanceBreakdown(
            milnaHaiTotal = milnaHaiTotal,
            denaHaiTotal = denaHaiTotal,
            netBalance = myNet
        ) to sortedUnsettled
    }

    /**
     * Computes the exact directional amount that `fromMemberId` (Payer) owes `toMemberId` (Recipient).
     * NEVER uses abs() across directions: if `toMemberId` owes `fromMemberId`, then `fromMemberId -> toMemberId`
     * returns 0L.
     */
    fun computeDirectionalOwedAmount(
        group: HisaabGroup,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>,
        fromMemberId: String,
        toMemberId: String
    ): Long {
        if (fromMemberId.isBlank() || toMemberId.isBlank() || fromMemberId == toMemberId) {
            return 0L
        }
        val verifiedSettlements = settlements.filter { it.isVerifiedSettlement }

        // Direct signed pairwise obligation: how much fromMemberId owes toMemberId
        var fromOwesTo = 0L
        var toOwesFrom = 0L

        for (exp in expenses) {
            val payer = exp.paidById.ifBlank { exp.paidByMemberId }
            val splits = exp.parsedSplits()
            if (payer == toMemberId) {
                val share = (splits[fromMemberId] ?: 0).toLong()
                if (share > 0L) fromOwesTo += share
            } else if (payer == fromMemberId) {
                val share = (splits[toMemberId] ?: 0).toLong()
                if (share > 0L) toOwesFrom += share
            }
        }

        for (set in verifiedSettlements) {
            if (set.fromMemberId == fromMemberId && set.toMemberId == toMemberId) {
                fromOwesTo -= set.amount
            } else if (set.fromMemberId == toMemberId && set.toMemberId == fromMemberId) {
                toOwesFrom -= set.amount
            }
        }

        val signedPairwise = fromOwesTo - toOwesFrom

        if (group.simplifyDebts) {
            val netBalances = computeMemberNetBalances(group, expenses, verifiedSettlements)
            val simplified = computeSimplifiedDebts(netBalances, fromMemberId)
            val simplifiedDirectional = simplified
                .find { it.fromMember.id == fromMemberId && it.toMember.id == toMemberId }
                ?.amount
            if (simplifiedDirectional != null && simplifiedDirectional > 0L) {
                return simplifiedDirectional
            }
            val reverseSimplified = simplified
                .find { it.fromMember.id == toMemberId && it.toMember.id == fromMemberId }
                ?.amount ?: 0L
            if (reverseSimplified > 0L) {
                return 0L
            }
        }

        return signedPairwise.coerceAtLeast(0L)
    }

    private fun calculateDirectPairwiseDebts(
        memberMap: Map<String, GroupMember>,
        expenses: List<ExpenseItem>,
        settlements: List<SettlementRecord>,
        currentUserId: String
    ): List<SuggestedSettlement> {
        val pairwise = mutableMapOf<Pair<String, String>, Long>()

        for (exp in expenses) {
            val payer = exp.paidById.ifBlank { exp.paidByMemberId }
            for ((memberId, share) in exp.parsedSplits()) {
                if (memberId != payer && share > 0) {
                    val key = memberId to payer
                    pairwise[key] = (pairwise[key] ?: 0L) + share.toLong()
                }
            }
        }

        for (set in settlements.filter { it.isVerifiedSettlement }) {
            val key = set.fromMemberId to set.toMemberId
            pairwise[key] = (pairwise[key] ?: 0L) - set.amount
        }

        val result = mutableListOf<SuggestedSettlement>()
        val visited = mutableSetOf<Pair<String, String>>()

        for ((pair, amt1) in pairwise) {
            val (a, b) = pair
            if ((a to b) in visited || (b to a) in visited) continue
            visited.add(a to b)
            val amt2 = pairwise[b to a] ?: 0L
            val net = amt1 - amt2
            if (net > 0L) {
                val fromM = memberMap[a] ?: GroupMember(id = a, name = a)
                val toM = memberMap[b] ?: GroupMember(id = b, name = b)
                result.add(SuggestedSettlement(fromM, toM, net))
            } else if (net < 0L) {
                val fromM = memberMap[b] ?: GroupMember(id = b, name = b)
                val toM = memberMap[a] ?: GroupMember(id = a, name = a)
                result.add(SuggestedSettlement(fromM, toM, -net))
            }
        }

        return result.sortedByDescending { it.involvesUser(currentUserId) }
    }
}
