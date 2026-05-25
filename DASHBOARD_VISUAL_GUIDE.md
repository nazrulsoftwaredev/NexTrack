# Dashboard Redesign - Visual Reference Guide

## Component Hierarchy & Layout

### Top Section
```
┌─────────────────────────────────────┐
│  Dashboard          [Sync Status]   │  ← DashboardHeader
└─────────────────────────────────────┘
```

### Hero Balance Card
```
┌─────────────────────────────────────┐
│  Total Net Worth        [👁️ Toggle] │
│                                     │
│  ৳ 1,234,567                        │
│                                     │
│  ↑ +৳ 45,000 this month  [50% saved]│
│  ─────────────────────────────────  │
│  [📥 ৳ 100,000]  [📤 ৳ 55,000]     │
└─────────────────────────────────────┘
```

### Due Warning Chip
```
┌─────────────────────────────────────┐
│  [⚠️]  You have pending dues        │
│       ৳ 25,000                      │
└─────────────────────────────────────┘
```

### Quick Actions (4 Buttons)
```
┌──────┬──────┬──────┬──────┐
│ 📈   │ 📉   │ 🔄   │ 🚩   │
│Income│Expns │Trans │ Due  │
└──────┴──────┴──────┴──────┘
```

### Insight Cards (2x2 Grid)
```
┌──────────────┬──────────────┐
│ Income       │ Expense      │
│ ৳ 100,000    │ ৳ 55,000     │
├──────────────┼──────────────┤
│ Receivable   │ Payable      │
│ ৳ 15,000     │ ৳ 25,000     │
└──────────────┴──────────────┘
```

### Weekly Schedule
```
┌─────────────────────────────────────┐
│ Weekly Schedule              View All│
│                                     │
│ [Mon] [Tue] [Wed] [Thu] [Fri] ...  │
│                                     │
│ [🏢] Project Meeting                │
│      Design Team                    │
│                                     │
│ [🏢] Client Call                    │
│      Sales                          │
└─────────────────────────────────────┘
```

### Spending Chart
```
┌─────────────────────────────────────┐
│ Weekly Spending              Expense│
│ ৳ 8,500                    7 days  │
│                                     │
│     ╱╲                              │
│    ╱  ╲    ╱╲                       │
│   ╱    ╲  ╱  ╲                      │
│  ╱      ╲╱    ╲                     │
│ ╱──────────────────────────────────  │
│ Mon Tue Wed Thu Fri Sat Sun         │
└─────────────────────────────────────┘
```

### Recent Activity
```
┌─────────────────────────────────────┐
│ Recent Activity              See All │
│                                     │
│ [📥] Income • Salary        +৳ 50K  │
│      May 25 • 2:30 PM               │
│                                     │
│ [📤] Expense • Groceries    -৳ 2.5K │
│      May 25 • 1:15 PM               │
│                                     │
│ [🔄] Transfer • To Savings  -৳ 10K  │
│      May 24 • 11:00 AM              │
└─────────────────────────────────────┘
```

### Savings Goals
```
┌─────────────────────────────────────┐
│ Savings Goals               View all │
│ 3 active targets                    │
│                                     │
│ ┌───────────────────────────────┐   │
│ │ 🚩 Target Goal                │   │
│ │                               │   │
│ │ Emergency Fund                │   │
│ │ Target ৳ 500,000              │   │
│ │                               │   │
│ │ ████████░░░░░░░░░░░░░░░░░░░░ │   │
│ │ Remaining ৳ 250,000      60%  │   │
│ └───────────────────────────────┘   │
│                                     │
│ ● ○ ○                              │
└─────────────────────────────────────┘
```

## Color Coding

- **Income**: Green (#4CAF50)
- **Expense**: Red (#FF5252)
- **Primary/Transfer**: Blue (Primary Color)
- **Warning/Due**: Orange/Yellow (Warning Color)
- **Success**: Green (Success Color)

## Spacing System

- **xs**: 4dp
- **sm**: 8dp
- **md**: 12dp
- **lg**: 16dp
- **xl**: 24dp
- **screenPadding**: 16dp
- **cardPadding**: 16dp
- **sectionGap**: 24dp

## Typography Hierarchy

1. **Headlines**: `headlineMedium` (28sp, Bold)
2. **Titles**: `titleLarge` (22sp, Bold) / `titleMedium` (16sp, Bold)
3. **Body**: `bodyMedium` (14sp, Normal) / `bodySmall` (12sp, Normal)
4. **Labels**: `labelMedium` (12sp, Medium) / `labelSmall` (11sp, Medium)

## Shadow Elevation

- **Cards**: 2dp
- **Hero Card**: 8dp
- **Floating Elements**: 4dp

## Border Radius

- **Small**: 8dp
- **Medium**: 12dp
- **Large**: 16dp
- **Extra Large**: 24dp

## Animation Specs

- **Content Entrance**: 50ms delay, staggered
- **Balance Animation**: Spring (Medium Bouncy)
- **Chart Reveal**: 1000ms tween
- **Goal Progress**: 1000ms tween (FastOutSlowIn)
- **Day Selection**: Spring (No Bouncy)

## Key Design Principles Applied

1. **Visual Hierarchy**: Clear distinction between primary and secondary information
2. **Consistency**: Unified spacing, colors, and typography throughout
3. **Accessibility**: Sufficient contrast, touch-friendly sizes (44dp minimum)
4. **Modern Design**: Subtle shadows, rounded corners, smooth animations
5. **Performance**: Efficient state management and recomposition prevention
6. **Responsiveness**: Adaptive layouts that work on different screen sizes
