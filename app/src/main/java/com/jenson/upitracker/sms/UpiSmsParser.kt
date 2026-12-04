package com.jenson.upitracker.sms

import com.jenson.upitracker.data.Transaction
import com.jenson.upitracker.data.TxnType

/**
 * Heuristic, regex-based parser for Indian bank UPI notification SMS.
 *
 * Bank SMS formats are not standardized, so this covers the common wording
 * used by major banks (SBI, HDFC, ICICI, Axis, Kotak, PNB, BoB, Union Bank,
 * Yes Bank, IDFC, Paytm Payments Bank, etc). Every match keeps the full raw
 * message in [Transaction.rawMessage] so results can always be verified and
 * the keyword/regex lists extended later without losing data already parsed.
 *
 * A message is only considered if it mentions "UPI" at all — this keeps out
 * card transactions, salary/NEFT/IMPS credits that aren't UPI, OTPs, etc.
 */
object UpiSmsParser {

    private val CREDIT_KEYWORDS = listOf(
        "credited", "credit of", "credit with", "received rs", "received inr",
        "you have received", "a/c credited"
    )

    private val DEBIT_KEYWORDS = listOf(
        "debited", "debit of", "debit with", "withdrawn", "paid rs", "paid inr",
        "you have paid", "a/c debited", "sent rs", "sent inr", "trf to", "payment of rs"
    )

    // Matches "Rs.1,234.50", "Rs 1234", "INR1234.00", "Rs. 1234/-" etc.
    private val AMOUNT_REGEX = Regex(
        """(?:rs\.?|inr)\s*\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    // Matches "UPI Ref No 123456789012", "UPI/P2A/123456789012/...", "Ref No: 123456789012"
    private val UPI_REF_REGEX = Regex(
        """(?:upi(?:\s*ref)?(?:\s*no\.?)?|ref(?:\s*no\.?)?)[^0-9a-zA-Z]{0,10}([0-9]{8,16})""",
        RegexOption.IGNORE_CASE
    )

    // Matches a UPI VPA like "jenson@okhdfcbank" or "9876543210@ybl"
    private val VPA_REGEX = Regex("""([a-zA-Z0-9.\-_]{2,})@[a-zA-Z]{2,}""")

    /**
     * Returns a [Transaction] (with [Transaction.uniqueKey] left blank for the
     * caller to fill in) if [body] looks like a UPI credit/debit SMS, or null
     * if it doesn't match (not UPI-related, no amount found, ambiguous, etc).
     */
    fun parse(body: String, sender: String, smsTimestamp: Long): Transaction? {
        if (body.isBlank()) return null
        val lower = body.lowercase()

        if (!lower.contains("upi")) return null

        val type = when {
            CREDIT_KEYWORDS.any { lower.contains(it) } -> TxnType.CREDIT
            DEBIT_KEYWORDS.any { lower.contains(it) } -> TxnType.DEBIT
            else -> return null
        }

        val amountMatch = AMOUNT_REGEX.find(body) ?: return null
        val amount = amountMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val upiRef = UPI_REF_REGEX.find(body)?.groupValues?.get(1)
        val vpa = VPA_REGEX.find(body)?.value

        return Transaction(
            uniqueKey = "",
            type = type,
            amount = amount,
            timestamp = smsTimestamp,
            counterparty = vpa,
            upiRef = upiRef,
            bank = guessBank(sender),
            rawMessage = body,
            sender = sender
        )
    }

    /**
     * Returns a friendly bank name when the sender ID matches a known bank,
     * or null when it doesn't. Returning null (rather than echoing the raw
     * sender ID back) matters: the UI falls back to showing the raw sender
     * only once, in the "bank" line — if this returned the sender itself,
     * the unrecognized sender ID would end up displayed twice on the same
     * row (once as the "counterparty" fallback, once as the "bank" line),
     * which looks like a duplicated/glitched entry even though it's really
     * just one transaction from an unrecognized sender.
     */
    private fun guessBank(sender: String): String? {
        val s = sender.uppercase()
        return when {
            s.contains("HDFC") -> "HDFC Bank"
            s.contains("ICICI") -> "ICICI Bank"
            s.contains("SBI") || s.contains("SBIN") -> "State Bank of India"
            s.contains("AXIS") -> "Axis Bank"
            s.contains("KOTAK") -> "Kotak Mahindra Bank"
            s.contains("PNB") -> "Punjab National Bank"
            s.contains("BOB") || s.contains("BARODA") -> "Bank of Baroda"
            s.contains("UNION") -> "Union Bank of India"
            s.contains("YESBNK") || s.contains("YES") -> "Yes Bank"
            s.contains("IDFC") -> "IDFC First Bank"
            s.contains("CANBNK") || s.contains("CANARA") -> "Canara Bank"
            s.contains("INDUS") -> "IndusInd Bank"
            s.contains("PAYTM") -> "Paytm Payments Bank"
            s.contains("FEDBNK") || s.contains("FEDERAL") -> "Federal Bank"
            s.contains("ESAF") -> "ESAF Small Finance Bank"
            s.contains("AUBANK") || s.contains("AU BANK") || s.contains("AUSFB") -> "AU Small Finance Bank"
            s.contains("EQUITAS") -> "Equitas Small Finance Bank"
            s.contains("UJJIVAN") -> "Ujjivan Small Finance Bank"
            s.contains("DBS") -> "DBS Bank"
            s.contains("RBLBNK") || s.contains("RBL") -> "RBL Bank"
            s.contains("SCBL") || s.contains("STANCHART") -> "Standard Chartered Bank"
            s.contains("HSBC") -> "HSBC"
            s.contains("BOI") -> "Bank of India"
            s.contains("CENTBK") || s.contains("CENTRAL") -> "Central Bank of India"
            s.contains("INDBNK") || s.contains("INDIAN BANK") -> "Indian Bank"
            else -> null
        }
    }
}
