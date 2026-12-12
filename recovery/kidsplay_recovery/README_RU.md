# KidsPlay APK — технический отчёт восстановления

## Что подтверждено анализом APK

- Исходный пакет: `kidsplay.apk`, сохранён без изменений.
- Размер APK: 20,288,844 байт.
- SHA-256 APK: `166c99d4f6c7f68f22b509c3d5e28f0841df0fbd93817cbda76cd05831c4e8aa`.
- Application package по DEX: `com.agon.app`.
- Количество DEX: 10 (classes.dex, classes10.dex, classes3.dex, classes8.dex, classes9.dex, classes2.dex, classes4.dex, classes5.dex, classes6.dex, classes7.dex).
- Классы приложения, обнаруженные в DEX: 370.
- Android Gradle Plugin из `META-INF/com/android/build/gradle/app-metadata.properties`: `8.10.1`.
- Используется Kotlin и Jetpack Compose (по классам и библиотечным метаданным).
- Нативные библиотеки: lib/arm64-v8a/libandroidx.graphics.path.so, lib/armeabi-v7a/libandroidx.graphics.path.so, lib/x86/libandroidx.graphics.path.so, lib/x86_64/libandroidx.graphics.path.so.
- Файлов APK: 164.

## Ключевые классы приложения

### KidsActivity
- `com.agon.app.KidsActivity`
- `com.agon.app.KidsActivity$$ExternalSyntheticLambda0`
- `com.agon.app.KidsActivity$WindowSettings$1$1`
- `com.agon.app.KidsActivity$WindowSettings$2$1`

### KidsApp
- `com.agon.app.KidsApp`
- `com.agon.app.KidsApp$$ExternalSyntheticLambda0`
- `com.agon.app.KidsApp$$ExternalSyntheticLambda1`
- `com.agon.app.KidsApp$$ExternalSyntheticLambda2`
- `com.agon.app.KidsApp$$ExternalSyntheticLambda3`

### MainActivity
- `com.agon.app.MainActivity`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda0`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda1`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda10`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda11`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda12`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda13`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda14`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda2`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda3`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda4`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda5`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda6`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda7`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda8`
- `com.agon.app.MainActivity$$ExternalSyntheticLambda9`
- `com.agon.app.MainActivity$Companion`
- `com.agon.app.MainActivity$KidsPlay$2$1`

### ParentActivity
- `com.agon.app.ParentActivity`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda0`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda1`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda2`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda3`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda4`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda5`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda6`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda7`
- `com.agon.app.ParentActivity$$ExternalSyntheticLambda8`
- `com.agon.app.ParentActivity$WhenMappings`
- `com.agon.app.ParentActivity$onCreate$1$1$1$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$1$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$10$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$11$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$12$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$3$1$1`
- `com.agon.app.ParentActivity$onCreate$1$1$3$1$4$1`

### BootReceiver
- `com.agon.app.parental.BootReceiver`

### ScreenClock
- `com.agon.app.parental.ScreenClock`
- `com.agon.app.parental.ScreenClock$1`
- `com.agon.app.parental.ScreenClock$2`

### PlaybackService
- `com.agon.app.player.PlaybackService`
- `com.agon.app.player.PlaybackService$$ExternalSyntheticLambda0`
- `com.agon.app.player.PlaybackService$$ExternalSyntheticLambda1`
- `com.agon.app.player.PlaybackService$$ExternalSyntheticLambda2`
- `com.agon.app.player.PlaybackService$Local`
- `com.agon.app.player.PlaybackService$load$1`
- `com.agon.app.player.PlaybackService$load$1$$ExternalSyntheticLambda0`
- `com.agon.app.player.PlaybackService$load$1$$ExternalSyntheticLambda1`
- `com.agon.app.player.PlaybackService$load$1$$ExternalSyntheticLambda2`
- `com.agon.app.player.PlaybackService$load$1$$ExternalSyntheticLambda3`
- `com.agon.app.player.PlaybackService$load$1$1`
- `com.agon.app.player.PlaybackService$load$1$6`
- `com.agon.app.player.PlaybackService$receiver$1`
- `com.agon.app.player.PlaybackService$startReady$1`
- `com.agon.app.player.PlaybackService$unsupported$1`

### PlayState
- `com.agon.app.player.PlayState`

### PlayerLink
- `com.agon.app.player.PlayerLink`
- `com.agon.app.player.PlayerLink$open$link$1`

### KidPrefs
- `com.agon.app.settings.KidPrefs`
- `com.agon.app.settings.KidPrefs$Value`

### FolderScreenKt
- `com.agon.app.ui.screens.ComposableSingletons$FolderScreenKt$$ExternalSyntheticLambda0`
- `com.agon.app.ui.screens.FolderScreenKt`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda0`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda1`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda10`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda11`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda12`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda13`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda14`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda15`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda16`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda17`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda18`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda19`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda2`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda20`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda3`
- `com.agon.app.ui.screens.FolderScreenKt$$ExternalSyntheticLambda4`

### SettingsScreenKt
- `com.agon.app.ui.screens.ComposableSingletons$SettingsScreenKt$$ExternalSyntheticLambda0`
- `com.agon.app.ui.screens.SettingsScreenKt`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda0`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda1`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda10`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda11`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda12`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda13`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda14`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda15`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda16`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda17`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda18`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda19`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda2`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda20`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda21`
- `com.agon.app.ui.screens.SettingsScreenKt$$ExternalSyntheticLambda22`

### Pictures
- `com.agon.app.gallery.Pictures`
- `com.agon.app.gallery.Pictures$read$2`
- `com.agon.app.gallery.Pictures$thumbnails$1`

### Library
- `com.agon.app.library.Library`
- `com.agon.app.library.Library$$ExternalSyntheticLambda0`
- `com.agon.app.library.Library$$ExternalSyntheticLambda1`
- `com.agon.app.library.Library$$ExternalSyntheticLambda2`
- `com.agon.app.library.Library$$ExternalSyntheticLambda3`
- `com.agon.app.library.Library$$ExternalSyntheticLambda4`
- `com.agon.app.library.Library$transaction$1`
- `com.agon.app.library.Library$transaction$1$result$1`

### Scanner
- `com.agon.app.library.Scanner`

### Catalog
- `com.agon.app.library.Catalog`
- `com.agon.app.library.Catalog$albums$lambda$0$$inlined$compareBy$1`

## Что это говорит о приложении

По именам классов приложение имеет детскую часть, родительскую часть, настройки детского режима, галерею/каталог медиа и воспроизведение через отдельный PlaybackService. В APK присутствуют ресурсы с темами `magic` и `space`, а также локальные данные приложения.

## Что пока НЕ восстановлено

- Читаемый Kotlin/Java исходный код: DEX пока не декомпилирован.
- Декодированный XML-манифест: исходный `AndroidManifest.xml` в APK бинарный AXML.
- Полный Gradle-проект, который можно собрать: пока не создан, потому что нельзя надёжно восстановить зависимости, версии SDK и исходные файлы только по одному APK без декомпиляции.
- Оригинальные имена файлов/комментарии/история проекта: в APK их нет.

## Следующий технический этап

1. Прогнать все DEX через JADX и сохранить Kotlin/Java-подобный результат.
2. Декодировать манифест и таблицу ресурсов через APKTool или эквивалент.
3. Проверить разрешения, Activity, Service, Receiver, SDK и версии библиотек.
4. Сформировать Android Studio проект с Gradle, затем исправить ошибки компиляции вручную.
5. Установить собранный APK на тестовое устройство и сравнить поведение с оригиналом.

**Важно:** декомпиляция не возвращает исходный проект один-в-один. Compose/Kotlin-код может быть частично восстановлен с потерей исходных имён, комментариев и структуры.
