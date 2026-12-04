# UPI SMS Tracker (Android)

A self-contained Android app (Kotlin) that reads incoming bank SMS on the
device, detects UPI credit/debit notifications, and shows three reports:

- **Money In (UPI)** — total amount received via UPI, grouped by day
- **Money Out (UPI)** — total amount sent/paid via UPI, grouped by day
- **Balance** — In, Out and Balance (In − Out) side by side, grouped by day

Each of the first two reports has:
- A date-range picker (pick any "from" / "to" dates)
- A **grand total** for the selected range
- A day-by-day list of totals
- Tap any day to **drill down** into every individual transaction for that
  day (amount, time, counterparty/VPA, bank, UPI reference number)

The **Balance** tab shows the same, but with In/Out/Balance columns per day
and a combined drill-down (both directions, colour-coded) per day.

On top of that:
- **Voice announcement** — when a payment is received, the phone says
  "Payment received, ___ rupees" out loud (like a merchant "soundbox"
  device, but free, running on your own phone).
- **Background monitoring** — an optional always-on foreground service that
  keeps a persistent notification showing today's running In/Out totals,
  and hosts the voice announcer. You can turn this off if you're worried
  about battery.
- **Voice mute** — a separate switch to silence the voice alone (e.g. while
  the shop owner is carrying the phone outside), while background
  monitoring and totals keep working normally.
- **Duplicate protection across apps** — if the same real payment generates
  two SMS (e.g. a wallet/PSP app's instant "payment received" notice, then
  the bank's own settlement SMS arriving later, sometimes next day — common
  with Paytm-style flows), it's only counted **once**. See "How duplicate
  detection works" below.

Everything runs entirely on-device. No SMS content, amounts, or anything
else ever leaves the phone — there is no network code in the app itself.

## How it works

1. **`sms/UpiSmsParser.kt`** — a regex/keyword-based parser. It only
   considers SMS whose body contains "UPI", then classifies it as a
   credit (money in) or debit (money out) based on common bank wording
   ("credited", "debited", "received", "paid", "trf to", etc.), and
   extracts the amount, a UPI reference number (RRN), and a counterparty
   VPA if present.
2. **`sms/SmsReader.kt`** — on first launch (after permissions are
   granted), scans the existing SMS inbox once via `ContentResolver` and
   backfills any historical UPI messages. You can re-run this any time
   with the sync button (⟳) in the toolbar — it's safe to re-run.
3. **`sms/SmsReceiver.kt`** — a `BroadcastReceiver` for
   `SMS_RECEIVED_ACTION` that parses new SMS the moment they arrive, and
   (if monitoring is on) tells `UpiMonitorService` about it.
4. **`data/`** — a Room database (`transactions` table) with queries that
   group by local calendar day for the report screens, plus per-day and
   combined (In+Out) queries for the drill-downs.
5. **`ui/`** — `ReportFragment` (Money In / Money Out tabs),
   `BalanceReportFragment` (Balance tab), their adapters, and the two
   drill-down bottom sheets.
6. **`service/UpiMonitorService.kt`** — the optional foreground service:
   owns the `TextToSpeech` engine, speaks on CREDIT, and keeps the
   notification's today-totals up to date.

## How duplicate detection works

Every UPI transaction has one **reference number (RRN)** that stays the
same across every SMS about it — whether it's the paying app/PSP's instant
notification or the bank's own (sometimes next-day) settlement SMS. Before
inserting a new transaction, the app checks: *is there already a row with
this same UPI reference number and direction?* If yes, it's skipped as a
duplicate (`TransactionRepository.insertDeduped`). Whichever SMS arrives
**first** is the one that's counted and voice-announced; a later SMS about
the same payment is silently ignored.

This also means: if your bank's own settlement SMS doesn't mention "UPI" at
all (some don't), it's already excluded by the parser anyway — so you won't
get a double-count from that side regardless. The practical effect is that
money gets counted (and announced) at the moment it's *reported* as
received via UPI, which may be slightly before it's reflected in your
actual bank balance if your settlement is T+1 (common with wallet/PSP
flows). The drill-down keeps the original SMS text, so you can always
double check exactly which message a figure came from.

## Building it

### Option A — Android Studio (recommended for first build)

1. Open the `UpiSmsTracker` folder in Android Studio (Giraffe/Koala or
   newer) as an existing project — it will prompt to sync Gradle and
   regenerate the Gradle wrapper jar automatically.
2. Let Gradle sync (needs internet the first time, to download Room,
   Material, AndroidX, Kotlin, etc.).
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)** gives you an
   installable `app-debug.apk` under `app/build/outputs/apk/debug/`.
4. Run on a device or emulator with **minSdk 24 (Android 7.0)** or
   higher. **SMS reading only works on a real phone or an emulator that
   actually has SMS messages** — Play Store emulators can receive test
   SMS via `adb emu sms send <number> <text>`.
5. On first launch, grant the SMS (and, on Android 13+, notification)
   permission prompts. The app then does a one-time scan of your inbox
   for any UPI messages already there.

### Option B — GitHub Actions (no Android Studio needed)

A ready-made workflow is included at
`.github/workflows/build-apk.yml`. Once this project is pushed to a
GitHub repo, every push to `main`/`master` (or a manual "Run workflow"
click under the Actions tab) builds a debug APK on GitHub's own servers
and attaches it to the run as a downloadable artifact — handy since this
project was built in an environment with no Android SDK or internet
access to Google's Maven repos.

## Turning on background monitoring + voice

Below the tabs there are two switches:
- **Background monitoring** — turns on a persistent notification + keeps
  the app alive in the background more reliably. Turning this on will
  also prompt you to exempt the app from battery optimization — accept
  that (choose "Don't optimize" / "Allow background activity") so OEM
  battery-savers don't kill it.
- **Voice announcements** — independent of the above; mute this alone if
  you don't want the phone talking out loud (e.g. carrying it outside the
  shop) while keeping monitoring + totals running.

Basic SMS capture into the database (and the reports themselves) keeps
working **even with both switches off** — these two only control the
extra always-on layer and the voice.

### Phone-specific background reliability tips

Some OEMs (Xiaomi/MIUI, Oppo/ColorOS, Vivo/FuntouchOS, some Huawei) kill
background apps aggressively even after "ignore battery optimizations" is
granted. On those phones, also check:
- **Settings → Apps → UPI SMS Tracker → Battery** → set to "No
  restrictions" / "Allow background activity".
- **Autostart / Auto-launch** permission (Xiaomi Security app, Oppo/Vivo
  Phone Manager) — enable it for this app.
- Some phones also have a separate "Lock app in recents" (swipe down on
  the app card in the recent-apps view) which further protects it from
  being swept away.

## Important notes

- **Permissions**: `READ_SMS` / `RECEIVE_SMS` are "sensitive" permissions
  that Google Play restricts to apps whose *core* function is SMS (e.g.
  default SMS handlers). Since this app's core function genuinely *is*
  reading SMS for UPI tracking, that's consistent with Play policy, but
  if you ever publish it on the Play Store you'll need to complete
  Google's Permissions Declaration Form. For personal/sideloaded use
  (installing the APK directly on your own phone, e.g. to give to a shop)
  this is not an issue at all.
- **Parsing accuracy**: Bank SMS wording isn't standardized across banks.
  `UpiSmsParser.kt` covers the common patterns (SBI, HDFC, ICICI, Axis,
  Kotak, PNB, Bank of Baroda, Union Bank, Yes Bank, IDFC First, Canara,
  IndusInd, Federal Bank, Paytm Payments Bank) but you will likely want
  to tune the keyword lists / regexes after seeing your own real SMS —
  every parsed transaction keeps the full original SMS text, so you can
  always check what was (or wasn't) picked up and adjust the parser.
- **Day grouping timezone**: days are grouped using the phone's current
  local timezone.
- **iPhone / iOS**: not possible the same way — iOS has no API for a
  third-party app to read SMS. A workaround (Shortcuts automation
  forwarding SMS text to a small backend that runs the same parsing
  logic, with a shared web dashboard) is a separate project, not part of
  this Android app.
- **No notification/runtime-permission nagging loop**: if permissions are
  denied, the app simply shows a message — it does not force-close or
  repeatedly prompt.

## Extending it

- Add a "This Month" / "Last 7 Days" quick-filter chip row above the
  date-range button.
- Add CSV/Excel export of the drill-down list (handy for reconciling
  with your actual bank statement).
- Tighten `UpiSmsParser` per-bank if you get false positives/negatives —
  the raw SMS is always stored, so nothing is ever silently lost.
- Add a signed release build (keystore) if this is going to be installed
  on shop-owner phones beyond your own test devices.
