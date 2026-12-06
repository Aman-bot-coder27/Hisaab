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

        for (set in settlements) {
            val amt = set.amount.toInt()
            balances[set.fromMemberId] = (balances[set.fromMemberId] ?: 0) + amt
            balances[set.toMemberId] = (balances[set.toMemberId] ?: 0) - amt
        }

        return balances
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

        for (set in settlements) {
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
