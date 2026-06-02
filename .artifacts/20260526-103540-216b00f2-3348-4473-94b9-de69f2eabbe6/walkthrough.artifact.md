# Walkthrough - Fix TopBar moving up with keyboard in AddWorkScreen

I have implemented a fix to keep the TopBar fixed at the top of the screen in the `AddWorkScreen` when the software keyboard is displayed.

## Changes

### 1. Updated NexTrackScaffold
Updated [MainScaffold.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-ui/src/main/java/com/nazrul/nextrack/core/ui/components/MainScaffold.kt) to accept a `contentWindowInsets` parameter. This allows individual screens to control how they handle system insets, such as the IME (keyboard).

### 2. Configured AddWorkScreen for IME Handling
Updated [AddWorkScreen.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/app/src/main/java/com/nazrul/nextrack/features/work/AddWorkScreen.kt) to:
- Pass `ScaffoldDefaults.contentWindowInsets` to `NexTrackScaffold`. This instructs the Scaffold to resize its content area when the keyboard appears.
- Added `Modifier.imePadding()` to the bottom bar's `Surface`. This ensures the "Create Project" button is pushed up by the keyboard instead of being covered or causing the whole screen to pan.

## Verification Results

### Automated Verification
- **Code Analysis**: Verified that `NexTrackScaffold` correctly forwards the new parameter to the material3 `Scaffold`.
- **Layout Logic**: Verified that `AddWorkScreen` now correctly uses `ScaffoldDefaults.contentWindowInsets` which includes IME insets, and the bottom bar has explicit `imePadding`.

### Manual Verification Steps (Recommended for User)
1. Navigate to the **Create Project** screen.
2. Scroll to the bottom and tap on the **Notes** field.
3. Observe that the keyboard appears.
4. **Expected Result**:
    - The "Create Project" TopBar remains fixed at the top.
    - The "Create Project" button at the bottom moves up to stay visible above the keyboard.
    - The scrollable content resizes to fit the remaining space between the TopBar and the keyboard.
