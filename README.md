# Workout Log: Java coursework (Programming Principles, UNWE)

**Aleksandar Gekov, Student ID 24180127**

A Swing desktop application that keeps a gym training diary in an **MS SQL Server** table, using **JDBC**.

## Coursework requirements and where to find them

| Requirement | In the application | In the code (`src/WorkoutLog.java`) |
|---|---|---|
| GUI application that communicates with a database | Swing window + JDBC → MS SQL Server | `showMainWindow()`, `getConnection()` |
| Own topic, database different from the template | Gym workouts instead of books | `database/create_database.sql` |
| One table in MS SQL Server | `gymlog.dbo.workouts` | SQL script |
| Project title, name and student ID shown in the UI | Header of the main window, window title, Help → About | `PROJECT_TITLE`, `STUDENT_NAME`, `STUDENT_ID` |
| Menu for choosing between options | **File / Workouts / Help** menu + right-click menu | `createMenuBar()`, `createPopupMenu()` |
| Interface for entering data (INSERT) | Workouts → *Add new workout* (Ctrl+N) | `createNew()`, `insertData()` |
| Interface for outputting data (SELECT) | The table in the main window, *Refresh* (F5) | `selectData()`, `refreshTable()` |
| Option to delete data (DELETE) | Workouts → *Delete selected workout* (Del), with confirmation | `deleteRow()`, `deleteData()` |
| **Optional:** editing data (UPDATE) | Workouts → *Edit selected workout* (Ctrl+E) or double-click a row | `editRow()`, `updateData()` |
| Uploaded to GitHub | See "Uploading to GitHub" below | |

Extras: search box, sorting by clicking a column header, status bar with total training volume, input validation, CHECK constraints in the database.

## Project structure

```
WorkoutLog/
├── src/WorkoutLog.java              the application (one class, like the course's SampleCoursework)
├── database/create_database.sql     creates the database, the table and 12 sample rows
├── lib/                             Microsoft JDBC driver for SQL Server (.jar)
├── db.properties.example            template for your own connection settings
├── .vscode/settings.json            tells VS Code where src/ and lib/ are, enables AWT/Swing types
├── .gitignore                       keeps bin/ and db.properties out of GitHub
├── run.bat                          optional: compile + run without VS Code
└── README.md
```

## Connection settings: where the app connects

- **Without a `db.properties` file**, the app connects to the **university hall server** (`INF-2067-01`, user `sa`). That's the default in the code, so the project runs on a classroom computer right after you download it from GitHub.
- **With a `db.properties` file** in the project folder, the app uses the values from that file. Use this on your own laptop:
  1. Copy `db.properties.example` and rename the copy to `db.properties`.
  2. Set `server` to the server name you type in SSMS. A backslash must be written twice: `server=localhost\\SQLEXPRESS`.
  3. Set your `sa` password.

`db.properties` is listed in `.gitignore`, so **your own password is never uploaded to GitHub**. The About dialog and every connection error show which server the app is using.

## Setup

1. **Create the database.** In SSMS, open `database/create_database.sql` and press **Execute (F5)**. This creates the `gymlog` database with the `workouts` table and 12 sample rows. It is safe to run again: it won't delete anything. Run it on every server you'll use (your PC and/or the classroom server).
2. **JDBC driver:** already included as `lib/mssql-jdbc-12.6.4.jre11.jar` (Microsoft JDBC Driver for SQL Server, MIT license; needs Java 11 or newer). `.vscode/settings.json` references every jar in `lib/`, so you don't need the "+ Referenced Libraries" step.
3. **Open the project.** In VS Code: *File → Open Folder… →* `WorkoutLog`. You need the *Extension Pack for Java*. The settings file already does what *"Enable AWT Development"* does.
4. **Connection:** on your laptop, create `db.properties` (see above). On a classroom PC, skip this step.
5. **Run it.** Open `WorkoutLog.java` and click **Run** above `main`. Alternatively, double-click `run.bat`.

## Uploading to GitHub

The lecturer wants the project on GitHub **under your university email**. Either sign up on github.com with your university email, or add it to your existing account under *Settings → Emails* and make it the primary address.

**1. Create the local repository.** Open a terminal in the `WorkoutLog` folder:

```bash
git init
git config user.name "Aleksandar Gekov"
git config user.email "your-university-email"     # only for this repository
git add .
git status        # check the list: db.properties must NOT be there; the .jar in lib/ should be
git commit -m "Workout Log - coursework project"
```

**2. Create an empty repository on GitHub.** Click *New repository*, name it `workout-log` and make it **Public**. Don't tick "Add a README" or ".gitignore", because the project already has them. Then click *Create repository*.

**3. Push:**

```bash
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/workout-log.git
git push -u origin main
```

*VS Code shortcut:* after step 1, use *Source Control → Publish Branch → Publish to GitHub (public)*. It creates the repository and pushes in one go.

**Commit the JDBC driver .jar too.** It's open source (MIT license). With it included, the project runs right after cloning on any computer.

## Demonstration

- **On your laptop:** have `db.properties` pointing to your SQL Server, run the app and show the GitHub page.
- **On a classroom PC:** `git clone https://github.com/YOUR-USERNAME/workout-log.git` (or *Code → Download ZIP*), open the folder in VS Code and run. With no `db.properties`, it connects to `INF-2067-01` automatically. Run `create_database.sql` on that server in SSMS first.

## If it doesn't connect

The error dialog shows which server and database the app tried.

| The error message contains | Fix |
|---|---|
| `No suitable driver found` | The driver .jar is not in `lib/`. |
| `Login failed for user 'sa'` | Wrong password in `db.properties`, or `sa` is disabled. Enable the `sa` login, set *SQL Server and Windows Authentication mode* and restart the SQL Server service (*SQL Server settings* PDF, Fig. 2–4). |
| `The TCP/IP connection to the host ... port 1433 has failed` | *SQL Server Configuration Manager → SQL Server Network Configuration → Protocols for SQLEXPRESS* → enable **TCP/IP**, then restart the SQL Server service. With `SQLEXPRESS`, either use `server=localhost\\SQLEXPRESS` and start the **SQL Server Browser** service, or open *TCP/IP → IP Addresses → IPAll*, set **TCP Port = 1433**, clear *TCP Dynamic Ports*, restart and use `server=localhost`. |
| `Cannot open database "gymlog"` | `create_database.sql` wasn't run on that server. |
| `Invalid object name 'workouts'` | The table was created in another database. Run the script again (it starts with `USE gymlog`). |
| It connects to `INF-2067-01` at home | `db.properties` is missing or is not in the project folder (next to `README.md`). |

If your password contains a `;`, wrap it in braces: `password={my;pass}`.

## How it works (notes for the defense)

- **Same structure as the course template (Task UI 6):** `createMenuBar()` → `createContentPane()` → `selectData()` / `refreshTable()` → `createNew()` / `insertData()` → `deleteRow()`, plus `editRow()` / `updateData()` for the UPDATE task.
- **The 5 JDBC steps** are commented in `selectData()`: Connection → Statement → executeQuery → loop over `rset.next()` → close. Closing happens automatically with **try-with-resources**.
- **PreparedStatement with `?`** is used for INSERT, UPDATE and DELETE. The values are sent separately from the SQL text, which prevents SQL injection and avoids broken quotes in names like *Farmer's walk*.
- **`id` is an `IDENTITY` column**, so SQL Server generates it. `getGeneratedKeys()` returns the new id, and the app selects the new row in the table.
- **Validation happens in two places:** `readForm()` shows friendly messages, and **CHECK constraints** in the table protect the data even when someone types into SSMS directly.
- **One modal `JDialog` handles both Add and Edit:** `showWorkoutForm(null)` means INSERT, `showWorkoutForm(workout)` means UPDATE with the fields pre-filled.
- **Sorting and searching use a `TableRowSorter`.** Because of that, the row number on screen can differ from the row number in the model, so `getSelectedWorkout()` calls `convertRowIndexToModel()`.
- **Column types (`getColumnClass`):** numbers are stored as `Integer`/`Double`, not `String`, so they sort numerically (25 < 100) and align right.
- **Settings outside the code:** `buildConnectionUrl()` reads `db.properties` with `java.util.Properties`. The real password stays out of the code and out of GitHub, and the same code runs at home and in the classroom.
- **Threads:** `main()` starts the GUI with `SwingUtilities.invokeLater` on the Event Dispatch Thread (Task UI 4).
- **Look and feel:** the app uses the system look and feel, so it looks like a native Windows app (Task UI 3).
- **Separation:** the data methods (`selectData`, `insertData`, `updateData`, `deleteData`) only talk to the database and throw `SQLException`. The GUI methods catch it and show a dialog.

**Improvements over the sample coursework** (worth mentioning if you're asked):
- Delete and edit act on the correct row after sorting. The sample uses the view row as the model row, so after sorting it can delete the wrong record.
- Delete asks for confirmation and handles "no row selected" instead of throwing an exception.
- The sample mixes the AWT `Button` into Swing, which Task UI 4 says not to do. This app uses only `JButton`.
- If the database is unreachable, the app shows an error dialog. In the sample, `selectData()` returns `null` and `new JTable(null)` crashes.

## Short demo (2 minutes)

1. Start the app. The header shows the project title, name and student ID. Click the *Weight (kg)* header to sort.
2. **Ctrl+N** opens the add form. Enter Sets = 0 to show the validation message, fix it, then click **Insert**. The new row appears selected.
3. **Double-click** the new row, change the reps and click **Save changes**.
4. Type `press` in **Search**.
5. Select a row and press **Delete**, then confirm.
6. In SSMS, run `SELECT * FROM gymlog.dbo.workouts` to show that the database has the same data.
7. Show the repository on GitHub.
