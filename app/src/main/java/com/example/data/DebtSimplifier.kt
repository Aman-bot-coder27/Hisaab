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
            val payers = exp.parsedPayers()
            for ((payerId, paidAmt) in payers) {
                balances[payerId] = (balances[payerId] ?: 0) + paidAmt.toInt()
            }
            val splits = exp.parsedSplits()
            for ((memberId, share) in splits) {
                balances[memberId] = (balances[memberId] ?: 0) - share
            }
        }

        // VERIFIED and UNVERIFIED_PLACEHOLDER settlements reduce group balances (PENDING_VERIFICATION & DISPUTED do not)
        for (set in settlements.filter { it.countsTowardBalance }) {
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
        val expenseIdSet = expenses.map { it.id }.toSet()

        // Track confirmed settlements: first match explicit expenseId settlements to their target expense,
        // and pool general settlements (or any surplus) per directional pair (fromMemberId -> toMemberId).
        val explicitExpensePool = mutableMapOf<Triple<String, String, String>, Long>()
        val verifiedPairPool = mutableMapOf<Pair<String, String>, Long>()
        for (set in settlements.filter { it.countsTowardBalance }) {
            if (set.fromMemberId != set.toMemberId && set.amount > 0L) {
                if (set.expenseId.isNotBlank() && set.expenseId in expenseIdSet) {
                    val tKey = Triple(set.expenseId, set.fromMemberId, set.toMemberId)
                    explicitExpensePool[tKey] = (explicitExpensePool[tKey] ?: 0L) + set.amount
                } else {
                    val key = set.fromMemberId to set.toMemberId
                    verifiedPairPool[key] = (verifiedPairPool[key] ?: 0L) + set.amount
                }
            }
        }

        val chronologicalExpenses = expenses.sortedBy { it.createdAt }

        // First pass: apply explicit expense-linked settlements and move any surplus to verifiedPairPool
        val remainingObligationsPerExpense = mutableMapOf<String, List<Triple<String, String, Long>>>()
        for (exp in chronologicalExpenses) {
            val obligations = exp.computeExpensePairwiseObligations()
            val afterExplicit = mutableListOf<Triple<String, String, Long>>()
            for ((debtorId, creditorId, rawShare) in obligations) {
                if (debtorId == creditorId || rawShare <= 0L) continue
                val tKey = Triple(exp.id, debtorId, creditorId)
                val explicitAvail = explicitExpensePool[tKey] ?: 0L
                val appliedExplicit = min(rawShare, explicitAvail)
                val remAfterExplicit = rawShare - appliedExplicit
                val leftoverExplicit = explicitAvail - appliedExplicit
                explicitExpensePool[tKey] = 0L
                if (leftoverExplicit > 0L) {
                    val pKey = debtorId to creditorId
                    verifiedPairPool[pKey] = (verifiedPairPool[pKey] ?: 0L) + leftoverExplicit
                }
                if (remAfterExplicit > 0L) {
                    afterExplicit.add(Triple(debtorId, creditorId, remAfterExplicit))
                }
            }
            remainingObligationsPerExpense[exp.id] = afterExplicit
        }
        // Any explicit settlement whose pair didn't match an obligation on that expense goes to general pair pool
        for ((tKey, leftover) in explicitExpensePool) {
            if (leftover > 0L) {
                val pKey = tKey.second to tKey.third
                verifiedPairPool[pKey] = (verifiedPairPool[pKey] ?: 0L) + leftover
            }
        }

        val unsettledItems = mutableListOf<UnsettledExpenseItem>()

        // Second pass: apply general verified settlements FIFO from oldest expense to newest expense
        for (exp in chronologicalExpenses) {
            val obligations = remainingObligationsPerExpense[exp.id].orEmpty()
            for ((memberId, payerId, remShare) in obligations) {
                val key = memberId to payerId
                val availableSettled = verifiedPairPool[key] ?: 0L
                val applied = min(remShare, availableSettled)
                val remainingOnBill = remShare - applied
                verifiedPairPool[key] = availableSettled - applied

                if (remainingOnBill > 0L) {
                    val creditorMember = memberMap[payerId]
                        ?: GroupMember(
                            id = payerId,
                            name = exp.paidByName.ifBlank { "Member" },
                            avatarInitials = initialsFor(exp.paidByName.ifBlank { "Member" })
                        )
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
        val activeSettlements = settlements.filter { it.countsTowardBalance }

        // Direct signed pairwise obligation: how much fromMemberId owes toMemberId
        var fromOwesTo = 0L
        var toOwesFrom = 0L

        for (exp in expenses) {
            for ((debtorId, creditorId, share) in exp.computeExpensePairwiseObligations()) {
                if (debtorId == fromMemberId && creditorId == toMemberId && share > 0L) {
                    fromOwesTo += share
                } else if (debtorId == toMemberId && creditorId == fromMemberId && share > 0L) {
                    toOwesFrom += share
                }
            }
        }

        for (set in activeSettlements) {
            if (set.fromMemberId == fromMemberId && set.toMemberId == toMemberId) {
                fromOwesTo -= set.amount
            } else if (set.fromMemberId == toMemberId && set.toMemberId == fromMemberId) {
                toOwesFrom -= set.amount
            }
        }

        val signedPairwise = fromOwesTo - toOwesFrom

        if (group.simplifyDebts) {
            val netBalances = computeMemberNetBalances(group, expenses, activeSettlements)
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
            for ((debtorId, creditorId, share) in exp.computeExpensePairwiseObligations()) {
                if (debtorId != creditorId && share > 0L) {
                    val key = debtorId to creditorId
                    pairwise[key] = (pairwise[key] ?: 0L) + share
                }
            }
        }

        for (set in settlements.filter { it.countsTowardBalance }) {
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
