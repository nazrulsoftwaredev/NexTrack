# NexTrack Implementation Plan — Step by Step

Based on `plan.md`, organized by priority with specific files to modify and implementation details.

---

## Phase 1: High Priority — Bugs & Broken Features

### Step 1: Fix DBBL SMS Detection
**Files:**
- `core-automation/src/main/java/.../sms/BankSmsParser.kt`
- `core-automation/src/main/java/.../sms/BankSmsConfig.kt`
- `core-automation/src/test/java/.../sms/BankSmsParserTest.kt`

**Tasks:**
1. Review `DBBL.txt` sample SMS formats
2. Add/fix DBBL regex patterns in `BankSmsConfig.kt`
3. Update `BankSmsParser.kt` to handle DBBL message structure
4. Add/fix unit tests in `BankSmsParserTest.kt`
5. Run `./gradlew :core-automation:test` to verify

---

### Step 2: Fix Wallet Activity Filter
**Files:**
- `app/.../features/wallet/WalletActivityScreen.kt`
- `app/.../features/wallet/WalletViewModel.kt` (or a dedicated activity VM)

**Tasks:**
1. Read `WalletActivityScreen.kt` to identify filter logic
2. Debug why filter chips/selections don't apply to the list
3. Fix the filter state flow — ensure selected filter triggers recomposition with filtered data
4. Test all filter options (by type, date range, wallet)

---

### Step 3: Fix Timeline Filter Text Overflow
**Files:**
- `app/.../features/timeline/TimelineScreen.kt`

**Tasks:**
1. Locate filter chip composables in `TimelineScreen.kt`
2. Add `maxLines = 1`, `overflow = TextOverflow.Ellipsis` to chip text
3. Optionally reduce font size or use `Modifier.widthIn(max = ...)` to constrain chip width
4. Verify no text wraps to 2 lines

---

### Step 4: Fix Workflow Modal Keyboard Overlap
**Files:**
- `app/.../features/work/workflow/` (workflow settings modals)
- `app/.../features/common/Modals.kt`

**Tasks:**
1. Identify the Add/Edit workflow step modal composable
2. Add `Modifier.imePadding()` to the modal content
3. Wrap form content in a `verticalScroll(rememberScrollState())` if not already
4. Add `WindowCompat.setDecorFitsSystemWindows(window, false)` if needed in `MainActivity.kt`
5. Test with keyboard open — fields should remain visible

---

### Step 5: Sequential Workflow Step Enforcement
**Files:**
- `app/.../features/work/details/` (project details screen)
- `core-domain/` (WorkProject model or use case)

**Tasks:**
1. Read the project details screen to find workflow step checkboxes
2. Add logic: only the first unchecked step is clickable (enabled)
3. Disable unchecking previously completed steps
4. Update the checkbox `enabled` parameter based on step index vs first-unchecked index
5. Test: can only check next step, cannot skip or uncheck

---

### Step 6: One-Time Project Finish Enforcement
**Files:**
- `app/.../features/work/details/` (project details screen)
- `app/.../features/work/WorkViewModel.kt` or details VM

**Tasks:**
1. Locate the "Finish" button in project details
2. Check if the project's status is already "Finished/Completed"
3. If finished: hide or disable the Finish button
4. Prevent the finish action from executing if already completed
5. Optionally show a "Completed on [date]" label instead

---

## Phase 2: Medium Priority — UX Improvements

### Step 7: Dashboard Navigation (Due/Projects/Wallets Tap)
**Files:**
- `app/.../features/dashboard/DashboardScreen.kt`
- `app/.../features/dashboard/components/` (section composables)
- `app/.../navigation/Screen.kt`

**Tasks:**
1. Add `onClick` / `Modifier.clickable` to the Due section header → navigate to Dues screen
2. Add `onClick` to Projects section header → navigate to Work/Projects screen
3. Add `onClick` to Wallets section header → navigate to Wallets screen
4. Pass `navController` or navigation lambda to dashboard section components
5. Verify navigation works from each section

---

### Step 8: Calendar Direct Navigation to Project Details
**Files:**
- `app/.../features/calendar/CalendarScreen.kt`
- `app/.../navigation/Screen.kt`

**Tasks:**
1. Find where tapping a work item shows a modal/dialog
2. Replace modal with direct navigation to project details screen
3. Pass project ID as nav argument
4. Remove the intermediate modal composable (or keep for other uses)

---

### Step 9: Project Long-Press Context Menu
**Files:**
- `app/.../features/work/WorkScreen.kt`
- `app/.../features/work/WorkViewModel.kt`

**Tasks:**
1. Add `combinedClickable(onLongClick = {...})` to project list items
2. Show a `DropdownMenu` with "Edit" and "Quick Status Change" options
3. "Edit" → navigate to edit screen or open edit modal
4. "Quick Status Change" → show status options (Pending, Confirmed, In Progress, etc.)
5. On status selection, update project via ViewModel

---

### Step 10: Network Card Swipe Threshold
**Files:**
- `app/.../features/network/NetworkScreen.kt`

**Tasks:**
1. Find the swipe-to-reveal summary card logic (likely `SwipeToDismiss` or custom gesture)
2. Increase the swipe distance threshold — require a full top-to-bottom swipe
3. Add velocity threshold to prevent accidental short swipes
4. Test: short swipes should not reveal the card

---

### Step 11: Call/Message Buttons Functional
**Files:**
- `app/.../features/work/details/` (project details screen)

**Tasks:**
1. Locate Call and Message buttons in project details
2. On Call tap: create `Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))` and launch
3. On Message tap: create `Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber"))` and launch
4. Get client phone number from the project/member data
5. Handle case where phone number is missing (disable buttons or show toast)

---

### Step 12: Add Milestone Redesign to Bottom Sheet
**Files:**
- `app/.../features/work/details/` (project details)
- `app/.../features/common/Modals.kt`

**Tasks:**
1. Find the current AlertDialog for "Add Milestone"
2. Replace with `ModalBottomSheet` composable (matching other sheets in the app)
3. Keep the same form fields (title, description, date, etc.)
4. Style to match existing bottom sheet modals in the app
5. Test open/close behavior and form submission

---

## Phase 3: Lower Priority — Enhancements

### Step 13: Weekly Schedule Bold Dates (Dashboard + Calendar)
**Files:**
- `app/.../features/dashboard/components/` (weekly schedule component)
- `app/.../features/calendar/CalendarScreen.kt`
- `app/.../features/calendar/CalendarViewModel.kt`

**Tasks:**
1. Query work items grouped by date from ViewModel
2. In the calendar/date cells, check if that date has work entries
3. If yes: show a colored dot indicator below the date number, or bold the text
4. Apply same logic to dashboard weekly schedule section

---

### Step 14: Wallet Details Page Redesign
**Files:**
- `app/.../features/wallet/detail/` (wallet detail screen)

**Tasks:**
1. Compare wallet details page design with other detail pages (goals, dues)
2. Match background color, card elevation, spacing, and typography
3. Use same `Surface`/`Card` patterns as other pages
4. Ensure consistent padding and section headers

---

### Step 15: Revenue Trends Interactivity + Year Selector
**Files:**
- `app/.../features/analytics/AnalyticsScreen.kt`
- `app/.../features/analytics/components/`
- `app/.../features/analytics/AnalyticsViewModel.kt`

**Tasks:**
1. Add tap gesture to chart data points → show tooltip/popup with details
2. Add a year selector (dropdown or horizontal chip row) above the chart
3. Filter trend data by selected year in ViewModel
4. Animate chart transitions when year changes

---

### Step 16: Pie Chart for Work Classification
**Files:**
- `app/.../features/analytics/AnalyticsScreen.kt`
- `app/.../features/analytics/components/` (new composable)

**Tasks:**
1. Create a `WorkClassificationPieChart` composable using Canvas or a chart library
2. Get work classification data from ViewModel (status counts or category breakdown)
3. Draw pie segments with colors and labels
4. Add legend below the chart
5. Place in the analytics screen in the appropriate section

---

### Step 17: More Info on Item Taps (Activity, Timeline, Wallet Transactions)
**Files:**
- `app/.../features/wallet/WalletActivityScreen.kt`
- `app/.../features/timeline/TimelineScreen.kt`
- `app/.../features/dashboard/DashboardScreen.kt` (recent activity)

**Tasks:**
1. For each list item, add `onClick` that expands the item or shows a detail modal
2. Show: amount, category, note, date, wallet, linked project/member
3. Use expandable card pattern or a bottom sheet for details
4. Ensure consistent behavior across all three screens

---

### Step 18: SMS Show Latest Transaction Info
**Files:**
- `core-automation/src/main/java/.../sms/BankSmsParser.kt`
- `core-automation/src/main/java/.../sms/SmsTransactionImporter.kt`
- `app/.../features/dashboard/DashboardViewModel.kt` (or wherever SMS status is shown)

**Tasks:**
1. Ensure bKash and BRAC Bank parsers capture the most recent SMS correctly
2. Check if the importer is filtering out recent messages (timestamp issue?)
3. Surface latest parsed transaction in the UI (dashboard or a dedicated SMS status section)
4. Verify with sample SMS data that recent transactions appear

---

## Implementation Order Summary

| Phase | Step | Task | Est. Complexity |
|-------|------|------|-----------------|
| 1 | 1 | DBBL SMS fix | Medium |
| 1 | 2 | Wallet Activity filter fix | Medium |
| 1 | 3 | Timeline filter text overflow | Low |
| 1 | 4 | Keyboard overlap fix | Low |
| 1 | 5 | Sequential workflow steps | Medium |
| 1 | 6 | One-time project finish | Low |
| 2 | 7 | Dashboard navigation | Low |
| 2 | 8 | Calendar direct nav | Low |
| 2 | 9 | Project long-press menu | Medium |
| 2 | 10 | Network swipe threshold | Low |
| 2 | 11 | Call/Message buttons | Low |
| 2 | 12 | Milestone bottom sheet | Medium |
| 3 | 13 | Bold dates indicator | Medium |
| 3 | 14 | Wallet details redesign | Medium |
| 3 | 15 | Revenue trends interactivity | High |
| 3 | 16 | Pie chart | High |
| 3 | 17 | Item tap details | Medium |
| 3 | 18 | SMS latest transaction | Medium |

---

## Notes

- Start each step by reading the relevant files to understand current implementation
- Run `./gradlew assembleDebug` after each phase to catch compile errors early
- Test on device after completing each phase
- Phase 1 should be completed first as it fixes broken functionality
- Phases 2 and 3 can be parallelized if working with multiple developers
