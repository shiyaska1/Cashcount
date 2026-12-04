# UPI SMS Tracker (Android)

A self-contained Android app (Kotlin) that reads incoming bank SMS on the
device, detects UPI credit/debit notifications, and shows two reports:

- **Money In (UPI)** — total amount received via UPI, grouped by day
- **Money Out (UPI)** — total amount sent/paid via UPI, grouped by day

Each report has:
- A date-range picker (pick any "from" / "to" dates)
- A **grand total** for the selected range
- A day-by-day list of totals
- Tap any day to **drill down** into every individual transaction for that
  day (amount, time, counterparty/VPA, bank, UPI reference number)

Everything runs entirely on-device. No SMS content, amounts, or anything
else ever leaves the phone — there is no network code in this app at all.

## How it works

1. **`sms/UpiSmsParser.kt`** — a regex/keyword-based parser. It only
   considers SMS whose body contains "UPI", then classifies it as a
   credit (money in) or debit (money out) based on common bank wording
   ("credited", "debited", "received", "paid", "trf to", etc.), and
   extracts the amount, a UPI reference number, and a counterparty
   VPA if present.
2. **`sms/SmsReader.kt`** — on first launch (after permissions are
   granted), scans the existing SMS inbox once via `ContentResolver` and
   backfills any historical UPI messages. You can re-run this any time
   with the sync button (⟳) in the toolbar — it's safe to re-run, since
   every row is deduplicated against the SMS's own `_id`.
3. **`sms/SmsReceiver.kt`** — a `BroadcastReceiver` for
   `SMS_RECEIVED_ACTION` that parses new SMS the moment they arrive.
4. **`data/`** — a Room database (`transactions` table) with queries that
   group by local calendar day (`SUM`/`COUNT`/`GROUP BY`) for the report
   screens, and a per-day query for the drill-down.
5. **`ui/`** — `ReportFragment` (one instance per tab, parameterized by
   CREDIT/DEBIT), `DailyTotalAdapter`, and `DrillDownBottomSheet` (a
   bottom-sheet dialog showing every transaction for the tapped day).

## Building it

1. Open the `UpiSmsTracker` folder in Android Studio (Giraffe/Koala or
   newer) as an existing project — it will prompt to sync Gradle and
   regenerate the Gradle wrapper jar automatically.
2. Let Gradle sync (needs internet the first time, to download Room,
   Material, AndroidX, Kotlin, etc.).
3. Run on a device or emulator with **minSdk 24 (Android 7.0)** or
   higher. **SMS reading only works on a real phone or an emulator that
   actually has SMS messages** — Play Store emulators can receive test
   SMS via `adb emu sms send <number> <text>`.
4. On first launch, grant the **READ_SMS** and **RECEIVE_SMS** permission
   prompt. The app then does a one-time scan of your inbox for any UPI
   messages already there.

## Important notes

- **Permissions**: `READ_SMS` / `RECEIVE_SMS` are "sensitive" permissions
  that Google Play restricts to apps whose *core* function is SMS (e.g.
  default SMS handlers). Since this app's core function genuinely *is*
  reading SMS for UPI tracking, that's consistent with Play policy, but
  if you ever publish it on the Play Store you'll need to complete
  Google's Permissions Declaration Form. For personal/sideloaded use
  (installing the APK directly on your own phone) this is not an issue
  at all.
- **Parsing accuracy**: Bank SMS wording isn't standardized across banks.
  `UpiSmsParser.kt` covers the common patterns (SBI, HDFC, ICICI, Axis,
  Kotak, PNB, Bank of Baroda, Union Bank, Yes Bank, IDFC First, Canara,
  IndusInd, Federal Bank, Paytm Payments Bank) but you will likely want
  to tune the keyword lists / regexes after seeing your own real SMS —
  every parsed transaction keeps the full original SMS text, so you can
  always check what was (or wasn't) picked up and adjust the parser.
- **Day grouping timezone**: days are grouped using the phone's current
  local timezone (matches Asia/Dubai if that's the phone's set timezone).
- **No notification/runtime-permission nagging loop**: if permissions are
  denied, the app simply shows a message — it does not force-close or
  repeatedly prompt.

## Extending it

- Add a "This Month" / "Last 7 Days" quick-filter chip row above the
  date-range button.
- Add CSV/Excel export of the drill-down list (handy for reconciling
  with your actual bank statement).
- Add a combined "Net" tab (Money In − Money Out) if you want a single
  cash-flow view.
- Tighten `UpiSmsParser` per-bank if you get false positives/negatives —
  the raw SMS is always stored, so nothing is ever silently lost.
