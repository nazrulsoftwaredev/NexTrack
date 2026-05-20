# NexTrack Improvement Plan

## Dashboard
- [ ] Due section → navigates to Dues page on tap
- [ ] Projects section → navigates to Projects page on tap
- [ ] Wallets section → navigates to Wallets page on tap
- [ ] Recent Activity items → show more info on tap (expand or modal with full details)
- [ ] Weekly Schedule: tap a project → open project details directly (not modal)
- [ ] Weekly Schedule: redesign calendar — show bold/colored indicator on dates that have work

## Wallets
- [ ] Physical wallet must be auto-created by default and non-deletable
- [ ] Redesign Wallet Details page to match other pages' design (same background, card style, spacing)
- [ ] Tap a transaction item → show more info (amount, category, note, date, wallet, linked project)
- [ ] All Activity screen: fix filter — currently not working
- [ ] All Activity screen: show more information when item is tapped

## SMS Detection
- [ ] Fix Dutch-Bangla Bank (DBBL) SMS detection — currently not parsing
- [ ] bKash and BRAC Bank: show latest transaction info (currently detecting but not displaying recent ones)

## Calendar
- [ ] Tap a work item → open project details directly (remove the intermediate modal)
- [ ] Show bold/colored dots on dates with scheduled work

## Network
- [ ] Top summary card: require a long swipe (top to bottom) to reveal, not a small swipe
- [ ] Prevent accidental reveals with short swipes

## Timeline
- [ ] Fix filter chips — some text wraps to 2 lines (truncate or reduce font)
- [ ] Tap an item → show more detailed information (full note, linked entities, timestamps)

## Analytics
- [ ] Revenue Trends: add more interactivity (tap data points for details, show year selector)
- [ ] Work Classification: add a pie chart visualization

## Projects (WorkScreen)
- [ ] Long-press a project item → show context menu with Edit and Quick Status Change options
- [ ] Quick Status: allow changing status directly from the list (Pending → Confirmed, etc.)

## Project Details
- [ ] A project can only be finished ONCE — hide/disable Finish button after completion
- [ ] Workflow steps are sequential: user can only check the NEXT unchecked step (not skip ahead or uncheck previous)
- [ ] Call button → open phone dialer with client number
- [ ] Message button → open SMS/messaging app with client number
- [ ] Add Milestone dialog: redesign to match other bottom sheet modals (not AlertDialog)
- [ ] Prevent re-finishing a completed project

## Workflow Settings (Add/Edit Modals)
- [ ] Fix keyboard overlap — text fields go under keyboard when editing steps
- [ ] Add `imePadding()` and proper scroll behavior to the form sheet

---

## Priority Order (Suggested)

### High Priority (Bugs & Broken Features)
1. DBBL SMS detection fix
2. Wallet Activity filter fix
3. Timeline filter text overflow fix
4. Workflow modal keyboard overlap fix
5. Sequential workflow step enforcement
6. One-time project finish enforcement

### Medium Priority (UX Improvements)
7. Dashboard navigation (due/projects/wallets tap)
8. Calendar direct navigation to project details
9. Project long-press context menu
10. Network card swipe threshold
11. Call/Message buttons functional
12. Add Milestone redesign to bottom sheet

### Lower Priority (Enhancements)
13. Weekly schedule bold dates
14. Wallet details page redesign
15. Revenue trends interactivity + year
16. Pie chart for work classification
17. More info on item taps (activity, timeline, wallet transactions)
18. SMS show latest transaction info
