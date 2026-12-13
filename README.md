# Лабораторна робота №5 — Інтероперабельність Java 25 LTS та Kotlin

**Дисципліна:** Технології розробки на платформі Java (КПІ ім. Ігоря Сікорського)  
**Виконав:** Антон Зайцев ІО-46  
**Пакети:** `ua.kpi.comsys.polyglot.java`, `ua.kpi.comsys.polyglot.kotlin`, `ua.kpi.comsys.java`

---

## 1. Опис проєкту

Проєкт демонструє двосторонню бінарну та синтаксичну інтероперабельність (ABI) між **Java 25 LTS** та **Kotlin 2.3** на прикладі мультивалютного банківського агрегатора та оцінки ризиків:

* **Java-модуль (`ua.kpi.comsys.polyglot.java`):**
  * `package-info.java` з анотацією `@NullMarked` (стандарт **JSpecify**), що встановлює non-null контракт за замовчуванням для всього пакета.
  * Незмінні типи `record` (`ConversionRequest`, `RateFeePolicy`) із компактними конструкторами валідації.
  * `JavaRateRepository` із методом `findExchangeRate(String from, String to)`, позначеним `@Nullable`, який імітує блокуючий запит до БД (150–250 мс) та повертає `null` для невідомих валютних пар.
* **Kotlin-модуль (`ua.kpi.comsys.polyglot.kotlin`):**
  * Extension-функція `JavaRateRepository.formattedHeader()` у файлі `RateRepositoryExtensions.kt` (`@file:JvmName("RateRepositoryExtensionsKt")`) для статичного виклику з Java.
  * `CurrencyRiskProcessor` із корутин-диспетчером `LoomDispatcher` поверх віртуальних потоків Java 25 (`Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`), паралельною обробкою пакету запитів через `coroutineScope` + `async` + `awaitAll()`, обробкою `null`-курсів через оператор Елвіса (`?: fallbackRate`) та Java-friendly фасадом `convertBatchAsync(...)` з анотаціями `@JvmOverloads`, `@Throws(IllegalArgumentException::class)` і `@JvmStatic`.
* **Java-клієнт (`ua.kpi.comsys.java.HybridApp`):**
  * Демонструє створення репозиторію, виклик Kotlin extension-функції через `RateRepositoryExtensionsKt`, ініціалізацію Kotlin-сервісу та виклик асинхронного фасаду `convertBatchAsync` з аргументами за замовчуванням.

---

## 2. Розрахунок варіанта

Згідно з методичними вказівками, варіант визначається остачею від ділення номера залікової книжки на 3:

$$V = N \bmod 3$$

де $N = 4602$ — номер залікової книжки студента групи ІО-46:

$$V = 4602 \bmod 3 = 0$$

**Обраний варіант:** **V = 0 — Мультивалютний банківський агрегатор та оцінка ризиків**.

---

## 3. Структура проєкту

```text
├── build.gradle.kts
├── settings.gradle.kts
├── README.md
├── gradle
│   ├── libs.versions.toml
│   └── wrapper
│       └── gradle-wrapper.properties
└── src
    ├── main
    │   ├── java/ua/kpi/comsys
    │   │   ├── java/HybridApp.java
    │   │   └── polyglot/java
    │   │       ├── package-info.java
    │   │       ├── ConversionRequest.java
    │   │       ├── RateFeePolicy.java
    │   │       └── JavaRateRepository.java
    │   └── kotlin/ua/kpi/comsys/polyglot/kotlin
    │       ├── RateRepositoryExtensions.kt
    │       └── CurrencyRiskProcessor.kt
    └── test/java/ua/kpi/comsys/polyglot
        ├── JavaRateRepositoryAndRecordTest.java
        └── CurrencyRiskProcessorInteropTest.java
```

---

## 4. Інструкція із запуску тестів, додатка та перевірки байткоду

### Вимоги
* **JDK 25 LTS**
* **Gradle 9.9+** (або Gradle Wrapper `./gradlew`)

### Ініціалізація Gradle Wrapper

```bash
gradle wrapper
```

### Збірка та запуск юніт-тестів (JUnit 5)

```bash
./gradlew test
```

### Запуск Java-клієнта `HybridApp`

```bash
./gradlew run
```

### Верифікація версії байткоду Java 25 (`major version: 69`)

```bash
./gradlew build
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```
