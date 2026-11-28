# Saving Group (बचत गट)

An offline-first Android application built with Kotlin, Jetpack Compose, Material 3, and Room Database for managing Self Help Group (बचत गट) finances.

## Features
- **Multiple Saving Groups**: Create, configure, and switch between multiple groups from a single app.
- **Period Summary**: View total group corpus, cash in hand, bank balance, outstanding loans, and cash flow breakdown across This Month, Last 3 Months, This Year, or All Time.
- **Complete SHG Ledger**: Record monthly savings, loans disbursed, loan repayments, loan interest, late fees, bank deposits/withdrawals, and other expenses/income.
- **Member Passbooks**: Track each member's total savings, active loan balance, interest paid, and personal transaction history.
- **Offline First**: Powered by local SQLite via Room Database and DataStore—no internet connection required.
- **Export Reports**: Generate and save formatted PDF statements (`PdfDocument`) and multi-sheet Excel (`.xls`) workbooks, or share PDF reports directly.
- **Bilingual Localization**: Instant switching between English and Marathi (मराठी).
- **Backup & Restore**: Export and restore full JSON backups of all groups, members, and transactions.
