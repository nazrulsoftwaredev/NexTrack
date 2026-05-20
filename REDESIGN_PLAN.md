# NexTrack Full UI Redesign Plan

## Design Philosophy
- **Glassmorphism + Depth**: Layered surfaces with subtle transparency
- **Motion-first**: Every interaction has spring-based feedback
- **Information density**: Show more data in less space without clutter
- **Touch-first**: Large tap targets, swipe gestures, haptic feedback
- **Consistent rhythm**: 8dp grid, 40ms stagger, 0.82 damping springs

## Priority Order (by user frequency)

### Phase 1: Core Flow (Dashboard → Transactions → Wallets)
1. ✅ WalletDetailScreen — Already redesigned
2. ✅ Animations system — Already overhauled
3. DashboardScreen — Hero card, quick actions, recent activity
4. WalletScreen — Wallet carousel, balance overview
5. AddTransactionScreen — Streamlined input flow

### Phase 2: Due System (Most complex)
6. ✅ DueScreen — Already optimized with groups
7. ✅ DueDetailsScreen — Already has quick-add items
8. PersonDuesScreen — Needs polish

### Phase 3: Work & Calendar
9. WorkScreen — Project list with status indicators
10. CalendarScreen — Week view with work dots
11. ProjectDetailsScreen — Progress tracking
12. AddWorkScreen — Form redesign

### Phase 4: Network & Goals
13. NetworkScreen — Already has pager tabs
14. GoalsScreen — Progress rings
15. GoalDetailsScreen — Contribution timeline

### Phase 5: Secondary Screens
16. AnalyticsScreen — Charts and insights
17. TimelineScreen — Activity feed
18. TransferScreen — Quick transfer flow
19. BackupScreen — Simple actions
20. ProfileScreen — Settings

## Design Tokens (Already Established)
- Background: Neutral900 (#070B14)
- Surface: Neutral850 (#0C1220)
- Cards: Neutral800 (#0F172A) with 0.04 white border
- Primary: Muted Indigo (#5B5BD6)
- Success: Emerald (#10B981)
- Error: Rose (#F43F5E)
- Radius: 20-24dp for cards, 10-14dp for chips
- Spacing: 20dp screen padding, 12dp item gap

## Current Status
- Theme system: ✅ Complete
- Animation system: ✅ Complete
- Component library: ✅ 43 components
- Screens needing redesign: ~12 remaining
