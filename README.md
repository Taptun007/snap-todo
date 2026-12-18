# Snap Todo

Android app (Kotlin + Jetpack Compose) that turns any image into a to-do list using a **free OpenRouter vision model**, then shows it in home-screen and lock-screen widgets.

## What it does

1. Tap **+** → take a photo or pick from gallery.
2. The image goes to a free OpenRouter vision model, which extracts the important tasks as JSON (title, time, emoji, priority).
3. Review/edit the tasks, hit **Save**.
4. Tasks appear in the app and in the widgets. Ticking a checkbox in the widget updates the app too.

## Setup

1. Open the `TodoFromImage` folder in **Android Studio** (Ladybug or newer, JDK 17).
2. Let Gradle sync (wrapper is pinned to Gradle 8.9).
3. Run on a device/emulator with Android 8.0+ (API 26+). Lock-screen widget needs Android 14+.
4. In the app → **Settings**:
   - Paste an OpenRouter API key (free at https://openrouter.ai/keys).
   - Tap **Load free models** — only models with `prompt = 0` and `completion = 0` **and** image input are listed. Pick one.
   - Pick a **theme** template (5 palettes). It applies to both app and widgets.
5. Add the widget: long-press home screen → Widgets → **Snap Todo**.
   Lock screen (Android 14+): lock screen customization → add **Snap Todo Lock Screen** (2×2, shows up to 3 tasks).

## Theme templates

Midnight Mint (default, matches the navy + lime/cyan/pink design), Ember, Deep Ocean, Rose Noir, Paper Light.

## Project layout

```
app/src/main/java/com/example/todofromimage/
  TodoApp.kt                 Application + DB/repo singletons
  MainActivity.kt            Compose host + simple screen switching
  data/Db.kt                 Room entity/dao/db + repository (refreshes widgets)
  data/SettingsRepository.kt DataStore: API key, model, theme
  ai/OpenRouter.kt           Free-model listing + image → JSON tasks
  theme/Palette.kt           5 palette templates + Material theme
  ui/                        Home, Add-from-image, Settings, ViewModel
  widget/TodoWidget.kt       Glance home + lock-screen widgets
app/src/main/res/xml/        Widget provider info
```

## Notes / limits

- Free models on OpenRouter are rate-limited and can be retired; use **Load free models** to pick a current one.
- The AI prompt caps output at 10 tasks per image and only accepts times it can see (`HH:mm`).
- No API key is bundled — the key lives only in local DataStore on the device.
- Images are downscaled to max 1024px JPEG before upload.
