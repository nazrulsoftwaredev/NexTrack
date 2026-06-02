# Fix TopBar moving up with keyboard in AddWorkScreen

The goal is to keep the TopBar fixed at the top of the screen when the keyboard appears in the `AddWorkScreen`. Currently, the entire screen pans up to show focused bottom fields, pushing the TopBar out of view.

## Proposed Changes

The issue is caused by the window panning instead of resizing. In Compose apps using `enableEdgeToEdge`, we should use window insets to handle the IME (keyboard) and ensure the `Scaffold` content resizes correctly.

### [core-ui Component]

#### [MainScaffold.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-ui/src/main/java/com/nazrul/nextrack/core/ui/components/MainScaffold.kt)

- Update `NexTrackScaffold` to accept an optional `contentWindowInsets` parameter. This allows individual screens to opt-in to IME handling while maintaining the current default (`0` insets) for other screens.

```kotlin
@Composable
fun NexTrackScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0), // New parameter
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        containerColor = NexTheme.colors.background,
        contentWindowInsets = contentWindowInsets,
        content = content
    )
}
```

---

### [Features Component]

#### [AddWorkScreen.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/app/src/main/java/com/nazrul/nextrack/features/work/AddWorkScreen.kt)

- Update `NexTrackScaffold` to use `ScaffoldDefaults.contentWindowInsets`. This will include `ime` (keyboard) insets in the `PaddingValues` passed to the content.
- Add `Modifier.imePadding()` to the `bottomBar`'s `Surface` to ensure the "Create Project" button stays visible above the keyboard.
- The `Column` in the content already uses `padding(padding)`, so it will automatically resize its scrollable area to account for the keyboard, preventing the system from panning the whole window.

## Verification Plan

### Automated Tests
- I will run a Compose Preview for `AddWorkScreen` to ensure the layout still looks correct in its default state.
- `gradle_build("app:assembleDebug")` to ensure no compilation errors.

### Manual Verification
- Deploy the app to a device/emulator.
- Navigate to "Create Project".
- Tap on the "Notes" field (bottom of the screen).
- Verify that:
    1. The keyboard appears.
    2. The "Create Project" TopBar stays fixed at the top.
    3. The "Create Project" button at the bottom moves up above the keyboard.
    4. The content remains scrollable and the "Notes" field is visible.
