# MoneyTrack

**MoneyTrack** is an offline-first personal finance management Android application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. It helps users track income and expenses, set monthly general and category-based budgets with tiered alerts, manage custom categories, and analyze spending patterns with interactive charts—storing all data privately and locally on the device.

> [!NOTE]
> The current in-app UI copy, formatting (`es-CO` locale), and pre-seeded default categories are in Spanish.

---

## Features

### Dashboard
- **Financial Overview**: Displays all-time total balance, monthly net balance, monthly income, and monthly expenses.
- **Quick Actions**: One-tap shortcuts to record a new income or expense transaction.
- **Visual Expense Summary**: Interactive donut chart breaking down the top 4 expense categories for the current month.
- **Budget Alerts**: Highlights active monthly budget warnings (`80%`, `90%`, `100%+`) and displays up to 3 prioritized budget progress cards.
- **Recent Activity**: Shows the latest 5 transactions with quick navigation to edit entries or view the full ledger.

### Transactions & Add/Edit Form
- **Search & Multi-Filter Ledger**: Real-time search across descriptions, categories, and notes, combined with filters by transaction type (*All*, *Income*, *Expense*), category, specific calendar date (`DatePickerDialog`), or month/year.
- **Sorting**: Sort by newest first, oldest first, highest amount, or lowest amount.
- **Dynamic Summary**: Displays filtered income, expense, and balance totals for the active query/filter combination.
- **Validated Entry Form**:
  - Amount sanitization (up to 12 integer digits and 2 decimal places, maximum `999,999,999,999.99`).
  - Description validation (2–80 characters) and optional notes (up to 250 characters).
  - Type-filtered category selection, calendar date picker, and confirmation dialog for deletion.

### Monthly Budgets
- **Monthly Navigation**: Browse budgets month by month or jump straight to the current month.
- **General & Category Budgets**: Configure a single general monthly spending cap alongside individual per-category limits (enforced by a unique `(category_id, month, year)` database index).
- **Tiered Alert System**: Animated progress bars with automatic status levels:
  - **Normal**: `< 80%`
  - **Warning (`80%`)**: Early spending alert
  - **Critical Alert (`90%`)**: Approaching limit
  - **Exceeded (`100%+`)**: Budget limit reached or exceeded

### Statistics & Analytics
- **Flexible Time Ranges**: *This Month*, *Last 3 Months*, *Last 6 Months*, *This Year*, and *All Time* (bounded up to 24 months).
- **Month-over-Month Comparison**: Period totals, net balance, and percentage expense change compared to the previous month.
- **Interactive Charts**:
  - **Income vs. Expense**: Grouped bar chart powered by **Vico**.
  - **Expense Evolution**: Area/line chart powered by **Vico** (weekly breakdown for *This Month*, monthly series for multi-month ranges).
  - **Category Distribution**: Custom Compose `Canvas` donut chart and ranked category spending breakdown.
  - **Monthly Detail List**: Historical income, expense, and net balance per period bucket.

### Categories Management
- **Pre-Seeded Categories**: Automatically initialized on first launch with 14 default categories (9 expense categories and 5 income categories).
- **Custom Categories**: Create and edit categories with duplicate-name protection per type, 21 Material icon options, and 12 color swatches.
- **Safe Deletion**: Default categories are protected from deletion; deleting a custom category that has existing transactions prompts the user to reassign those transactions to another category of the same type before removal.

### Settings, Appearance & Privacy
- **Multi-Currency Support**: Switch between `COP` (Colombian Peso, default), `USD` (US Dollar), and `EUR` (Euro) with currency-specific formatting.
- **Theming**: Supports *System* (default), *Light*, and *Dark* modes with a custom Material 3 palette and semantic financial colors (`FinanceColors`).
- **Adaptive Layout**: Switches automatically between a bottom `NavigationBar` on compact screens (`< 600.dp`) and a side `NavigationRail` on expanded screens (`>= 600.dp`), with a `860.dp` maximum content width.
- **Local Data Reset**: Clear all transactions, budgets, and custom categories in a single database transaction while preserving/restoring default categories.
- **Offline & Private**: Requires zero network permissions (`AndroidManifest.xml`); all records reside strictly on the device.

---

## Architecture & Tech Stack

MoneyTrack follows **MVVM + Repository** architecture with unidirectional data flow (`StateFlow` + reactive Room `Flow`s) and manual dependency injection via `AppContainer` (`DefaultAppContainer`) and `MoneyTrackViewModelFactory`.

### Local Persistence
- **Room (`moneytrack.db`, v1)**:
  - `categories` (`CategoryEntity`)
  - `transactions` (`TransactionEntity`, foreign key to `categories` with `ON DELETE RESTRICT`, indexed on `category_id`, `date_millis`, and `type`)
  - `budgets` (`BudgetEntity`, nullable foreign key to `categories` with `ON DELETE CASCADE`, unique index on `(category_id, month, year)`)
- **Jetpack DataStore (`moneytrack_preferences`)**: Stores selected currency (`CurrencyCode`) and theme mode (`ThemeMode`).

### Libraries & Tooling

| Category | Technology / Version |
| :--- | :--- |
| **Language** | Kotlin `2.3.20` |
| **UI & Design** | Jetpack Compose (BOM `2026.03.01`), Material 3, Material Icons Extended |
| **Navigation** | Navigation Compose `2.9.7` (type-safe routes via `kotlinx-serialization-json` `1.13.0`) |
| **Lifecycle & Async** | AndroidX Lifecycle `2.10.0`, Kotlin Coroutines `1.10.2` |
| **Database & Storage** | Room `2.8.5` (via KSP `2.3.14`), DataStore Preferences `1.3.0` |
| **Charts** | Vico `3.0.3` (`vico-compose-m3`), Compose `Canvas` |
| **Build Configuration** | Gradle `9.1.0`, AGP `9.0.1`, JVM Toolchain `17`, `minSdk 26`, `compileSdk 37`, `targetSdk 37` |

---

## Project Structure

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── kotlin/com/moneytrack/app/
│   │   ├── MainActivity.kt                  # Edge-to-edge host, theme & nav setup
│   │   ├── MoneyTrackApp.kt                 # Application class & default category seeding
│   │   ├── data/
│   │   │   ├── local/
│   │   │   │   ├── MoneyTrackDatabase.kt    # Room database definition & onCreate seeder
│   │   │   │   ├── DatabaseConfig.kt        # DB name and version constants
│   │   │   │   ├── converter/               # Room TypeConverters
│   │   │   │   ├── dao/                     # CategoryDao, TransactionDao, BudgetDao
│   │   │   │   ├── entity/                  # CategoryEntity, TransactionEntity, BudgetEntity
│   │   │   │   ├── relation/                # TransactionWithCategory, BudgetWithCategory
│   │   │   │   └── seed/                    # DefaultCategoriesSeeder
│   │   │   ├── mapper/                      # Entity <-> Domain <-> UI model mappers
│   │   │   ├── preferences/                 # DataStore PreferencesRepository & config
│   │   │   └── repository/                  # AppContainer & Room-backed repositories
│   │   ├── domain/model/                    # Transaction, Category, Budget, FinanceEnums
│   │   └── ui/
│   │       ├── MoneyTrackViewModelFactory.kt
│   │       ├── navigation/                  # Type-safe routes & responsive NavHost
│   │       ├── theme/                       # Material 3 colors, FinanceColors, typography
│   │       ├── model/                       # UI models, formatters, icon mapper
│   │       ├── components/                  # Reusable cards, badges & Vico/Canvas charts
│   │       ├── dashboard/                   # DashboardScreen & DashboardViewModel
│   │       ├── transactions/                # TransactionsScreen, AddEditTransactionScreen & VMs
│   │       ├── budgets/                     # BudgetsScreen & BudgetsViewModel
│   │       ├── statistics/                  # StatisticsScreen & StatisticsViewModel
│   │       ├── categories/                  # CategoriesScreen & CategoriesViewModel
│   │       └── settings/                    # SettingsScreen & SettingsViewModel
│   └── res/                                 # App icons, XML backup rules, strings & themes
├── test/kotlin/com/moneytrack/app/          # JVM unit tests
└── androidTest/kotlin/com/moneytrack/app/   # Room & Compose UI instrumented tests
```

---

## Getting Started

### Prerequisites
- **Android Studio** compatible with **Android Gradle Plugin 9.0.1** and **Gradle 9.1.0**
- **JDK 17**
- **Android SDK Platform 37** (`compileSdk = 37`, `minSdk = 26`)

### Build & Run

1. **Clone the repository:**
   ```bash
   git clone https://github.com/jorge-gch/MoneyTrack.git
   cd MoneyTrack
   ```

2. **Open in Android Studio** (recommended) and let Gradle sync, **or build from the command line:**
   ```bash
   ./gradlew assembleDebug
   ```

3. **Install on a connected device or emulator:**
   ```bash
   ./gradlew installDebug
   ```

---

## Testing

The project includes both JVM unit tests and Android instrumented tests:

- **Unit Tests** (`app/src/test/kotlin/com/moneytrack/app/`):
  - `MoneyTrackSetupTest`
  - `DatabaseModelsAndMappersTest`
  - `DashboardModuleTest`
  - `TransactionsModuleTest`
  - `BudgetsModuleTest`
  - `CategoriesModuleTest`
  - `StatisticsModuleTest`
  - `SettingsModuleTest`

  ```bash
  ./gradlew testDebugUnitTest
  ```

- **Instrumented Tests** (`app/src/androidTest/kotlin/com/moneytrack/app/`):
  - `MoneyTrackDatabaseTest` — In-memory Room DAO, relation, and repository verification
  - `MoneyTrackUiAndNavigationTest` — Jetpack Compose chart states and adaptive navigation verification

  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
