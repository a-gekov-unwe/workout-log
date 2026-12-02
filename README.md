# Workout Log - Gym Training Diary

Course project for *Programming Principles* (UNWE)
**Aleksandar Gekov, Student ID 24180127**

A Java Swing desktop application for keeping a gym training diary. The workouts are stored in an MS SQL Server table and managed through JDBC.

## Coursework requirements

| Requirement | In the application | In the code (`src/WorkoutLog.java`) |
|---|---|---|
| GUI application that communicates with a database | Swing window + JDBC → MS SQL Server | `showMainWindow()`, `getConnection()` |
| Own topic, database different from the template | Gym workouts | `database/create_database.sql` |
| One table in MS SQL Server | `gymlog.dbo.workouts` | SQL script |
| Project title, name and student ID shown in the UI | Main window header, window title, Help → About | `PROJECT_TITLE`, `STUDENT_NAME`, `STUDENT_ID` |
| Menu for choosing between options | File / Workouts / Help menu, right-click menu | `createMenuBar()`, `createPopupMenu()` |
| Entering data (INSERT) | Workouts → Add new workout (Ctrl+N) | `createNew()`, `insertData()` |
| Showing data (SELECT) | The table in the main window, Refresh (F5) | `selectData()`, `refreshTable()` |
| Deleting data (DELETE) | Workouts → Delete selected workout (Del), with confirmation | `deleteRow()`, `deleteData()` |
| Editing data (UPDATE, optional) | Workouts → Edit selected workout (Ctrl+E) or double-click a row | `editRow()`, `updateData()` |

Also: search box, sorting by clicking a column header, status bar with the total training volume, input validation in the form and CHECK constraints in the database.

## Technologies

Java 11+ (Swing, JDBC), MS SQL Server, Microsoft JDBC Driver for SQL Server 12.6 (included in `lib/`, MIT license).

## Project structure

```
workout-log/
├── src/WorkoutLog.java              the application
├── database/create_database.sql     creates the database, the table and 12 sample rows
├── lib/                             Microsoft JDBC driver for SQL Server
├── db.properties.example            template for custom connection settings
├── .vscode/settings.json            VS Code settings (source folder, libraries)
├── run.bat                          compiles and runs the project without VS Code
└── README.md
```

## Running the project

1. **Create the database.** Open `database/create_database.sql` in SSMS and execute it (F5). It creates the `gymlog` database with the `workouts` table and 12 sample rows. Running it again does not delete anything.
2. **Choose the server.** By default the application connects to the university server `INF-2067-01`. To use a different server, copy `db.properties.example` to `db.properties` and set the values. A backslash in the server name must be written twice, for example `server=localhost\\SQLEXPRESS`. `db.properties` is excluded from git.
3. **Run it.** Open the folder in VS Code (Extension Pack for Java) and run `src/WorkoutLog.java`, or double-click `run.bat`.

## Troubleshooting

The error dialog shows which server and database the application tried to use.

| Error message | Fix |
|---|---|
| `No suitable driver found` | VS Code has not loaded the driver from `lib/`. Run *Java: Clean Java Language Server Workspace* from the command palette, or start the project with `run.bat`. |
| `Login failed for user 'sa'` | Check the password in `db.properties`. The server must use *SQL Server and Windows Authentication mode* with the `sa` login enabled. |
| `The TCP/IP connection to the host ... has failed` | In SQL Server Configuration Manager, enable TCP/IP for the instance, start the SQL Server Browser service (needed for named instances like `SQLEXPRESS`) and restart SQL Server. |
| `Cannot open database "gymlog"` | Run `create_database.sql` on that server. |
