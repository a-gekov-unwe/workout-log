import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Workout Log - coursework for "Programming Principles" (UNWE).
 *
 * A Swing GUI application that keeps a gym training diary in an
 * MS SQL Server table (database "gymlog", table "workouts") using JDBC.
 *
 * Features:
 *   - Main menu for choosing between the different options
 *   - SELECT : all workouts are shown in a sortable, searchable table
 *   - INSERT : a form for adding a new workout
 *   - DELETE : deletes the selected workout (after confirmation)
 *   - UPDATE : edits the selected workout (the optional task)
 *
 * @author Aleksandar Gekov
 */
public class WorkoutLog {

    // ------------------------------------------------------------------
    //  Project information - shown in the window (required by the course)
    // ------------------------------------------------------------------
    static final String PROJECT_TITLE = "Workout Log - Gym Training Diary";
    static final String STUDENT_NAME  = "Aleksandar Gekov";
    static final String STUDENT_ID    = "24180127";

    // ------------------------------------------------------------------
    //  Connection settings
    // ------------------------------------------------------------------
    //  By default the application connects to the SQL Server in the
    //  university hall (the settings from Task UI 5 and 6).
    //
    //  To use another server - e.g. SQL Server Express on your own PC -
    //  create a file "db.properties" in the project folder (copy
    //  "db.properties.example"). The values in that file replace the
    //  defaults below. db.properties is NOT uploaded to GitHub, so your
    //  own password stays private.
    static final String DEFAULT_SERVER   = "INF-2067-01";
    static final String DEFAULT_DATABASE = "gymlog";
    static final String DEFAULT_USER     = "sa";
    static final String DEFAULT_PASSWORD = "infdb@dm1n";

    String serverInfo;                          // shown in error messages
    String connectionUrl = buildConnectionUrl();

    /** Options for the "Muscle group" drop-down list. */
    static final String[] MUSCLE_GROUPS = {
        "Chest", "Back", "Shoulders", "Arms", "Legs", "Core", "Full body"
    };

    /** Column titles of the JTable. */
    static final String[] COLUMN_NAMES = {
        "ID", "Date", "Exercise", "Muscle group", "Sets", "Reps",
        "Weight (kg)", "Volume (kg)", "Notes"
    };

    /** Java type of every column - lets the table sort numbers and dates correctly. */
    static final Class<?>[] COLUMN_TYPES = {
        Integer.class, LocalDate.class, String.class, String.class, Integer.class,
        Integer.class, Double.class, Double.class, String.class
    };

    /** Preferred width (in pixels) of every column. */
    static final int[] COLUMN_WIDTHS = { 40, 90, 170, 95, 45, 45, 80, 85, 190 };

    // Column indexes in the table model
    static final int COL_ID = 0, COL_DATE = 1, COL_EXERCISE = 2, COL_MUSCLE = 3, COL_SETS = 4,
                     COL_REPS = 5, COL_WEIGHT = 6, COL_VOLUME = 7, COL_NOTES = 8;

    // GUI components used by several methods
    JFrame frame;
    JTable table;
    DefaultTableModel tableModel;
    TableRowSorter<DefaultTableModel> sorter;
    JTextField tfSearch;
    JLabel lblStatus;

    /** One row of the "workouts" table. */
    static class Workout {
        int id;
        LocalDate date;
        String exercise;
        String muscleGroup;
        int sets;
        int reps;
        double weightKg;
        String notes;        // optional - can be null

        /** Training volume = sets x reps x weight. */
        double volume() {
            return sets * reps * weightKg;
        }
    }

    /**
     * Builds the JDBC connection string from db.properties (if the file exists)
     * or from the default settings.
     */
    private String buildConnectionUrl() {
        Properties settings = new Properties();
        boolean fromFile = false;
        try (FileInputStream in = new FileInputStream("db.properties")) {
            settings.load(in);
            fromFile = true;
        } catch (IOException ex) {
            // there is no db.properties file - the default settings are used
        }

        String server   = settings.getProperty("server", DEFAULT_SERVER).trim();
        String database = settings.getProperty("database", DEFAULT_DATABASE).trim();
        String user     = settings.getProperty("user", DEFAULT_USER).trim();
        String password = settings.getProperty("password", DEFAULT_PASSWORD);

        serverInfo = "server \"" + server + "\", database \"" + database + "\""
                   + (fromFile ? " (from db.properties)" : " (default settings)");

        return "jdbc:sqlserver://" + server + ";"
             + "DatabaseName=" + database + ";encrypt=true;"
             + "trustServerCertificate=true;user=" + user + ";password=" + password;
    }

    // ==================================================================
    //  Building the window
    // ==================================================================

    /**
     * Creates the main menu with the options of the application.
     */
    public JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu menu;
        JMenuItem menuItem;

        // ---- "File" menu ----
        menu = new JMenu("File");
        menu.setMnemonic(KeyEvent.VK_F);

        menuItem = new JMenuItem("Exit", KeyEvent.VK_X);
        menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        menuItem.addActionListener(e -> System.exit(0));
        menu.add(menuItem);
        menuBar.add(menu);

        // ---- "Workouts" menu - the database operations ----
        menu = new JMenu("Workouts");
        menu.setMnemonic(KeyEvent.VK_W);

        menuItem = new JMenuItem("Add new workout...", KeyEvent.VK_A);           // INSERT
        menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        menuItem.addActionListener(e -> createNew());
        menu.add(menuItem);

        menuItem = new JMenuItem("Edit selected workout...", KeyEvent.VK_E);     // UPDATE
        menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        menuItem.addActionListener(e -> editRow());
        menu.add(menuItem);

        menuItem = new JMenuItem("Delete selected workout", KeyEvent.VK_D);      // DELETE
        menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));
        menuItem.addActionListener(e -> deleteRow());
        menu.add(menuItem);

        menu.addSeparator();

        menuItem = new JMenuItem("Refresh table", KeyEvent.VK_R);                // SELECT
        menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        menuItem.addActionListener(e -> refreshTable());
        menu.add(menuItem);
        menuBar.add(menu);

        // ---- "Help" menu ----
        menu = new JMenu("Help");
        menu.setMnemonic(KeyEvent.VK_H);

        menuItem = new JMenuItem("About", KeyEvent.VK_A);
        menuItem.addActionListener(e -> showAbout());
        menu.add(menuItem);
        menuBar.add(menu);

        return menuBar;
    }

    /**
     * Creates the content of the main window: search box, table and status bar.
     */
    public Container createContentPane() {
        JPanel contentPane = new JPanel(new BorderLayout(0, 6));
        contentPane.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ---- Top: project title, student name and student ID ----
        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Separator.foreground")),
                BorderFactory.createEmptyBorder(2, 4, 8, 4)));
        JLabel lblTitle = new JLabel(PROJECT_TITLE);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, lblTitle.getFont().getSize2D() + 6));
        JLabel lblStudent = new JLabel(STUDENT_NAME + "   |   Student ID: " + STUDENT_ID);
        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblStudent, BorderLayout.EAST);

        // ---- Below it: search box that filters the table while you type ----
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchPanel.add(new JLabel("Search:"));
        tfSearch = new JTextField(25);
        tfSearch.setToolTipText("Shows only the rows that contain this text, e.g. \"bench\" or \"2026-11\"");
        tfSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        searchPanel.add(tfSearch);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(header, BorderLayout.NORTH);
        top.add(searchPanel, BorderLayout.CENTER);
        contentPane.add(top, BorderLayout.NORTH);

        // ---- Bottom: status bar ----
        lblStatus = new JLabel(" ");
        contentPane.add(lblStatus, BorderLayout.SOUTH);

        // ---- Center: the table with all workouts ----
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;   // editing is done through the "Edit" form
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return COLUMN_TYPES[column];
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setPreferredScrollableViewportSize(new Dimension(840, 320));
        table.setFillsViewportHeight(true);
        table.setRowHeight(22);
        table.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(COLUMN_WIDTHS[i]);
        }

        // The sorter sorts the rows when a column header is clicked and filters them for the search box
        sorter = new TableRowSorter<>(tableModel);
        sorter.addRowSorterListener(e -> updateStatus());
        table.setRowSorter(sorter);

        // Right-click menu and double-click on a row
        JPopupMenu popupMenu = createPopupMenu();
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { showPopupIfNeeded(e); }

            @Override
            public void mouseReleased(MouseEvent e) { showPopupIfNeeded(e); }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)
                        && table.rowAtPoint(e.getPoint()) >= 0) {
                    editRow();
                }
            }

            private void showPopupIfNeeded(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        table.setRowSelectionInterval(row, row);   // select the row under the mouse
                        popupMenu.show(e.getComponent(), e.getX(), e.getY());
                    }
                }
            }
        });

        contentPane.add(new JScrollPane(table), BorderLayout.CENTER);
        return contentPane;
    }

    /**
     * Creates the context menu shown on right-click over a row.
     */
    private JPopupMenu createPopupMenu() {
        JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem menuItem;

        menuItem = new JMenuItem("Edit workout...");
        menuItem.addActionListener(e -> editRow());
        popupMenu.add(menuItem);

        menuItem = new JMenuItem("Delete workout");
        menuItem.addActionListener(e -> deleteRow());
        popupMenu.add(menuItem);

        popupMenu.addSeparator();

        menuItem = new JMenuItem("Add new workout...");
        menuItem.addActionListener(e -> createNew());
        popupMenu.add(menuItem);

        return popupMenu;
    }

    // ==================================================================
    //  SELECT - output the data from the table
    // ==================================================================

    /**
     * Reads all workouts from the database.
     */
    private List<Workout> selectData() throws SQLException {
        List<Workout> workouts = new ArrayList<>();
        String strSelect = "select id, workout_date, exercise, muscle_group, sets, reps, weight_kg, notes"
                         + " from workouts order by workout_date desc, id desc";

        // Step 1: Construct a database 'Connection' object called 'conn'
        // Step 2: Construct a 'Statement' object called 'stmt' inside the Connection
        // Step 3: Execute the SQL query. The result is returned in a 'ResultSet' called 'rset'
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rset = stmt.executeQuery(strSelect)) {

            // Step 4: Process the 'ResultSet' - rset.next() moves the cursor to the next row
            while (rset.next()) {
                Workout w = new Workout();
                w.id = rset.getInt("id");
                w.date = rset.getDate("workout_date").toLocalDate();
                w.exercise = rset.getString("exercise");
                w.muscleGroup = rset.getString("muscle_group");
                w.sets = rset.getInt("sets");
                w.reps = rset.getInt("reps");
                w.weightKg = rset.getDouble("weight_kg");
                w.notes = rset.getString("notes");
                workouts.add(w);
            }
        }
        // Step 5: Close conn, stmt and rset - done automatically by try-with-resources
        return workouts;
    }

    /**
     * Loads the data from the database again and shows it in the table.
     */
    private void refreshTable() {
        tableModel.setRowCount(0);   // remove the old rows
        try {
            for (Workout w : selectData()) {
                tableModel.addRow(new Object[] {
                    w.id, w.date, w.exercise, w.muscleGroup, w.sets, w.reps, w.weightKg, w.volume(), w.notes
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            updateStatus();   // before the dialog, so the status bar is not stale while it is open
            showError(frame, "Could not load the workouts from the database.\n"
                    + "Connecting to " + serverInfo + ".\n"
                    + "Check that SQL Server is running, that the connection settings (db.properties) "
                    + "are correct and that the JDBC driver (.jar) is in the lib folder.", ex);
        }
    }

    // ==================================================================
    //  INSERT - enter data into the table
    // ==================================================================

    /**
     * Opens the form for adding a new workout.
     */
    private void createNew() {
        showWorkoutForm(null);
    }

    /**
     * Inserts a new row in the table.
     *
     * @return the id that SQL Server generated for the new row
     */
    private int insertData(Workout w) throws SQLException {
        String sqlInsert = "insert into workouts (workout_date, exercise, muscle_group, sets, reps, weight_kg, notes)"
                         + " values (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {

            setWorkoutParameters(pstmt, w);
            pstmt.executeUpdate();

            // Read the id generated by the IDENTITY column
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    // ==================================================================
    //  UPDATE - edit data in the table (optional task)
    // ==================================================================

    /**
     * Opens the form for editing the selected workout.
     */
    private void editRow() {
        Workout selected = getSelectedWorkout();
        if (selected != null) {
            showWorkoutForm(selected);
        }
    }

    /**
     * Updates an existing row in the table.
     *
     * @return the number of updated rows (0 if the row no longer exists)
     */
    private int updateData(Workout w) throws SQLException {
        String sqlUpdate = "update workouts set workout_date = ?, exercise = ?, muscle_group = ?,"
                         + " sets = ?, reps = ?, weight_kg = ?, notes = ? where id = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sqlUpdate)) {

            setWorkoutParameters(pstmt, w);
            pstmt.setInt(8, w.id);
            return pstmt.executeUpdate();
        }
    }

    // ==================================================================
    //  DELETE - delete data from the table
    // ==================================================================

    /**
     * Deletes the selected workout after the user confirms.
     */
    private void deleteRow() {
        Workout selected = getSelectedWorkout();
        if (selected == null) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(frame,
                "Delete workout #" + selected.id + " - " + selected.exercise + " (" + selected.date + ")?",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (deleteData(selected.id) == 0) {
                JOptionPane.showMessageDialog(frame, "This workout was already deleted.");
            }
        } catch (SQLException ex) {
            showError(frame, "Could not delete the workout.", ex);
        }
        refreshTable();
    }

    /**
     * Deletes the row with the given id from the table.
     *
     * @return the number of deleted rows (0 if the row no longer exists)
     */
    private int deleteData(int id) throws SQLException {
        String sqlDelete = "delete from workouts where id = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sqlDelete)) {

            pstmt.setInt(1, id);
            return pstmt.executeUpdate();
        }
    }

    // ==================================================================
    //  The form for adding / editing a workout
    // ==================================================================

    /**
     * Shows the form. If 'existing' is null the form adds a new workout (INSERT),
     * otherwise it edits the given workout (UPDATE).
     */
    private void showWorkoutForm(Workout existing) {
        boolean isEdit = existing != null;

        // 1. Create the dialog. "Modal" means the main window waits until it is closed.
        JDialog dialog = new JDialog(frame, isEdit ? "Edit workout #" + existing.id : "Add new workout", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        // 2. Create the input fields (filled with the current values when editing)
        JTextField tfExercise = new JTextField(isEdit ? existing.exercise : "", 20);
        DefaultComboBoxModel<String> muscleGroups = new DefaultComboBoxModel<>(MUSCLE_GROUPS);
        JComboBox<String> cbMuscleGroup = new JComboBox<>(muscleGroups);
        JTextField tfSets = new JTextField(isEdit ? String.valueOf(existing.sets) : "", 5);
        JTextField tfReps = new JTextField(isEdit ? String.valueOf(existing.reps) : "", 5);
        JTextField tfWeight = new JTextField(isEdit ? formatWeight(existing.weightKg) : "", 7);
        JTextField tfDate = new JTextField(isEdit ? existing.date.toString() : LocalDate.now().toString(), 10);
        JTextField tfNotes = new JTextField(isEdit && existing.notes != null ? existing.notes : "", 20);

        if (isEdit) {
            // a value that is not in the list (e.g. typed directly in SSMS) is added to it
            if (muscleGroups.getIndexOf(existing.muscleGroup) < 0) {
                muscleGroups.addElement(existing.muscleGroup);
            }
            cbMuscleGroup.setSelectedItem(existing.muscleGroup);
        }

        // 3. Put labels and fields in a two-column grid
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
        form.add(new JLabel("Exercise:"));
        form.add(tfExercise);
        form.add(new JLabel("Muscle group:"));
        form.add(cbMuscleGroup);
        form.add(new JLabel("Sets (1-50):"));
        form.add(tfSets);
        form.add(new JLabel("Reps (1-500):"));
        form.add(tfReps);
        form.add(new JLabel("Weight in kg (0 = bodyweight):"));
        form.add(tfWeight);
        form.add(new JLabel("Date (yyyy-mm-dd):"));
        form.add(tfDate);
        form.add(new JLabel("Notes (optional):"));
        form.add(tfNotes);

        // 4. Buttons
        JButton bSave = new JButton(isEdit ? "Save changes" : "Insert");
        JButton bCancel = new JButton("Cancel");

        bSave.addActionListener(e -> {
            // a) Read and validate the input
            Workout w;
            try {
                w = readForm(tfExercise, cbMuscleGroup, tfSets, tfReps, tfWeight, tfDate, tfNotes);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Please check the data",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            // b) Save it in the database
            try {
                int idToSelect;
                if (isEdit) {
                    w.id = existing.id;
                    if (updateData(w) == 0) {
                        JOptionPane.showMessageDialog(dialog, "This workout no longer exists - it was deleted.");
                    }
                    idToSelect = w.id;
                } else {
                    idToSelect = insertData(w);
                }
                dialog.dispose();
                refreshTable();
                selectRowById(idToSelect);
            } catch (SQLException ex) {
                showError(dialog, isEdit ? "Could not save the changes." : "Could not add the workout.", ex);
            }
        });

        bCancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(bSave);
        buttons.add(bCancel);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(bSave);   // Enter = Save

        // 5. Size the dialog and show it
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    /**
     * Reads the values from the form fields and checks them.
     *
     * @throws IllegalArgumentException with a user-friendly message if a value is not valid
     */
    private Workout readForm(JTextField tfExercise, JComboBox<String> cbMuscleGroup, JTextField tfSets,
                             JTextField tfReps, JTextField tfWeight, JTextField tfDate, JTextField tfNotes) {
        Workout w = new Workout();

        w.exercise = tfExercise.getText().trim();
        if (w.exercise.isEmpty()) {
            throw new IllegalArgumentException("Please enter the name of the exercise.");
        }
        if (w.exercise.length() > 100) {
            throw new IllegalArgumentException("The exercise name can be at most 100 characters.");
        }

        w.muscleGroup = (String) cbMuscleGroup.getSelectedItem();
        w.sets = parseWholeNumber(tfSets.getText(), "Sets", 1, 50);
        w.reps = parseWholeNumber(tfReps.getText(), "Reps", 1, 500);
        w.weightKg = parseWeight(tfWeight.getText());

        try {
            w.date = LocalDate.parse(tfDate.getText().trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("The date must be in the format yyyy-mm-dd, for example "
                    + LocalDate.now() + ".");
        }
        if (w.date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The date cannot be in the future.");
        }

        String notes = tfNotes.getText().trim();
        if (notes.length() > 200) {
            throw new IllegalArgumentException("The notes can be at most 200 characters.");
        }
        w.notes = notes.isEmpty() ? null : notes;   // empty notes are saved as NULL

        return w;
    }

    /** Converts text to a whole number between min and max. */
    static int parseWholeNumber(String text, String fieldName, int min, int max) {
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    /** Converts text to a weight in kg. Accepts both "82.5" and "82,5"; empty means 0 (bodyweight). */
    static double parseWeight(String text) {
        String t = text.trim().replace(',', '.');
        if (t.isEmpty()) {
            return 0;
        }
        double value;
        try {
            value = Double.parseDouble(t);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Weight must be a number, for example 82.5 (use 0 for bodyweight).");
        }
        if (Double.isNaN(value) || value < 0 || value > 1000) {
            throw new IllegalArgumentException("Weight must be between 0 and 1000 kg.");
        }
        return Math.round(value * 100) / 100.0;   // the column keeps 2 decimal places
    }

    // ==================================================================
    //  Helper methods
    // ==================================================================

    /** Opens a new connection to the database. */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(connectionUrl);
    }

    /** Fills the 7 common parameters of the INSERT and UPDATE statements. */
    private void setWorkoutParameters(PreparedStatement pstmt, Workout w) throws SQLException {
        pstmt.setDate(1, java.sql.Date.valueOf(w.date));
        pstmt.setString(2, w.exercise);
        pstmt.setString(3, w.muscleGroup);
        pstmt.setInt(4, w.sets);
        pstmt.setInt(5, w.reps);
        pstmt.setDouble(6, w.weightKg);
        if (w.notes == null) {
            pstmt.setNull(7, Types.NVARCHAR);
        } else {
            pstmt.setString(7, w.notes);
        }
    }

    /**
     * Returns the workout selected in the table, or null (with a message) if no row is selected.
     */
    private Workout getSelectedWorkout() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(frame, "Please select a workout in the table first.",
                    "No workout selected", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }

        // The table can be sorted and filtered, so the row number on the screen (view)
        // can be different from the row number in the model - convert it.
        int row = table.convertRowIndexToModel(viewRow);

        Workout w = new Workout();
        w.id = (Integer) tableModel.getValueAt(row, COL_ID);
        w.date = (LocalDate) tableModel.getValueAt(row, COL_DATE);
        w.exercise = (String) tableModel.getValueAt(row, COL_EXERCISE);
        w.muscleGroup = (String) tableModel.getValueAt(row, COL_MUSCLE);
        w.sets = (Integer) tableModel.getValueAt(row, COL_SETS);
        w.reps = (Integer) tableModel.getValueAt(row, COL_REPS);
        w.weightKg = (Double) tableModel.getValueAt(row, COL_WEIGHT);
        w.notes = (String) tableModel.getValueAt(row, COL_NOTES);
        return w;
    }

    /** Selects the row with the given id and scrolls to it (used after insert/update). */
    private void selectRowById(int id) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (((Integer) tableModel.getValueAt(row, COL_ID)) == id) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {   // -1 means the row is hidden by the search filter
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    /** Shows only the rows that contain the text from the search box (case-insensitive). */
    private void applyFilter() {
        String text = tfSearch.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
        }
    }

    /** Updates the status bar: number of shown rows and their total volume. */
    private void updateStatus() {
        double totalVolume = 0;
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            totalVolume += (Double) tableModel.getValueAt(table.convertRowIndexToModel(viewRow), COL_VOLUME);
        }
        lblStatus.setText(String.format("Showing %d of %d workouts    |    Total volume: %,.0f kg",
                table.getRowCount(), tableModel.getRowCount(), totalVolume));
    }

    /** 80.0 -> "80", 82.5 -> "82.5" */
    static String formatWeight(double weight) {
        return weight == Math.rint(weight) ? String.valueOf((long) weight) : String.valueOf(weight);
    }

    /** Shows a database error in a dialog (instead of ex.printStackTrace()). */
    private static void showError(Component parent, String message, SQLException ex) {
        // the driver's message can contain the connection string - hide the password
        String details = String.valueOf(ex.getMessage()).replaceAll("(?i)password=[^;]*", "password=*****");
        String text = escapeHtml(message).replace("\n", "<br>")
                + "<br><br><b>Details:</b> " + escapeHtml(details);
        // HTML with a fixed width makes long messages wrap instead of creating a huge dialog
        JOptionPane.showMessageDialog(parent, "<html><body style='width: 380px'>" + text + "</body></html>",
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Shows information about the application. */
    private void showAbout() {
        JOptionPane.showMessageDialog(frame,
                PROJECT_TITLE + "\n\n"
              + "Coursework - Programming Principles, UNWE\n"
              + "Author: " + STUDENT_NAME + "\n"
              + "Student ID: " + STUDENT_ID + "\n\n"
              + "Java Swing + JDBC + MS SQL Server\n"
              + "Database: " + serverInfo,
                "About", JOptionPane.INFORMATION_MESSAGE);
    }

    // ==================================================================
    //  Start of the application
    // ==================================================================

    /**
     * Builds the main window, shows it and loads the data.
     */
    void showMainWindow() {
        frame = new JFrame(PROJECT_TITLE + "  -  " + STUDENT_NAME + ", " + STUDENT_ID);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(createMenuBar());
        frame.setContentPane(createContentPane());
        frame.pack();
        frame.setMinimumSize(new Dimension(640, 300));
        frame.setLocationRelativeTo(null);   // center of the screen
        frame.setVisible(true);

        refreshTable();   // SELECT the data after the window is visible, so errors appear on top of it
    }

    /**
     * Create the GUI and show it. For thread safety,
     * this method should be invoked from the event-dispatching thread.
     */
    private static void createAndShowGUI() {
        // Use the look of the operating system (Windows buttons on Windows, etc.)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default Java look is used
        }
        new WorkoutLog().showMainWindow();
    }

    public static void main(String[] args) {
        // Schedule a job for the event-dispatching thread:
        // creating and showing this application's GUI.
        SwingUtilities.invokeLater(WorkoutLog::createAndShowGUI);
    }
}
