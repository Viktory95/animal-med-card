# Медицинские карты животных

Android-приложение на Kotlin для ведения медицинских карт животных.

## Возможности

- Список животных и карточка с видом, кличкой, породой, возрастом и хозяином.
- Несколько прививок, обработок от блох и гельминтов, обследований на одно животное.
- Обследования с текстовым заключением и прикреплённым снимком.
- Расписание будущих прививок и обработок.
- Приём лекарств с ежедневным напоминанием.
- Уведомления через AlarmManager и восстановление напоминаний после перезагрузки.
- Внутренняя SQLite-база и файловое хранилище во внутренней памяти приложения.

## Сборка

Требования:

- JDK 17
- Android SDK Platform 34 и Build Tools 34.0.0
- Maven 3.8+

Укажите путь к Android SDK одним из способов:

```bash
export ANDROID_HOME=/path/to/android-sdk
```

или создайте файл `local.properties`:

```properties
sdk.dir=/path/to/android-sdk
```

Сборка APK:

```bash
mvn clean package
```

Готовый файл появится в `target/animal-med-card-1.0.0.apk`.

## Структура

- `src/main/kotlin` — исходный код на Kotlin.
- `src/main/res` — разметка и ресурсы.
- `src/main/AndroidManifest.xml` — манифест приложения.

## Примечания

На Android 12+ для точных напоминаний может потребоваться разрешение на точные будильники. На Android 13+ приложение запрашивает разрешение на уведомления при первом запуске. Если точные будильники недоступны, используется отложенное напоминание.


## Запуск в Android Studio через Gradle

В проект добавлена параллельная Gradle-сборка. Maven-сборка при этом сохранена.

1. Откройте корневую папку `animal-med-card` в Android Studio через **File → Open**.
2. Дождитесь Gradle Sync.
3. Выберите эмулятор или подключённый телефон.
4. Нажмите **Run 'app'** или **Debug 'app'**.

Gradle использует существующие исходники из `src/main/kotlin` и ресурсы из `src/main/res`. Для Gradle создан отдельный манифест `gradle/AndroidManifest.xml` без атрибута `package`, так как namespace задаётся в `app/build.gradle.kts`.

Если Gradle Wrapper не срабатывает из-за отсутствующего `gradle-wrapper.jar`, выполните один раз командой установленного Gradle:

```bash
gradle wrapper --gradle-version 8.7
```

Либо в Android Studio выберите локальную установку Gradle в **Settings → Build, Execution, Deployment → Build Tools → Gradle**.

Требования Gradle-сборки:

- Android Studio Koala или новее
- JDK 17
- Android SDK Platform 34
- Gradle 8.7
