import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

// Lab 8 - Database Connection - JDBC Transaction
// Inserts students into the swing_lab database and demonstrates commit / rollback.
public class StudentTransactionApp extends JFrame {
    private static final long serialVersionUID = 1L;

    // Connection settings (matches the swing_lab database from setup.sql)
    private final JTextField hostField = new JTextField("localhost", 12);
    private final JTextField portField = new JTextField("3306", 6);
    private final JTextField databaseField = new JTextField("swing_lab", 12);
    private final JTextField userField = new JTextField("root", 12);
    private final JPasswordField passwordField = new JPasswordField(12);

    // Student input fields
    private final JTextField idField = new JTextField(12);
    private final JTextField nameField = new JTextField(18);
    private final JTextField gradeField = new JTextField(6);

    private final JTextArea outputArea = new JTextArea(9, 50);
    private Connection connection;

    public StudentTransactionApp() {
        super("Lab 8 - JDBC Transaction (Commit / Rollback)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        outputArea.setEditable(false);
        add(createFormPanel(), BorderLayout.CENTER);
        add(new JScrollPane(outputArea), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addField(panel, gbc, row++, "Host", hostField, "Port", portField);
        addField(panel, gbc, row++, "Database", databaseField, "User", userField);
        addField(panel, gbc, row++, "Password", passwordField, "", new JLabel(""));
        addField(panel, gbc, row++, "ID", idField, "Name", nameField);
        addField(panel, gbc, row++, "Grade", gradeField, "", new JLabel(""));

        JPanel buttonPanel = new JPanel();
        JButton connectButton = new JButton("Connect");
        JButton insertButton = new JButton("Insert");
        JButton simulateErrorButton = new JButton("Simulate Error");
        JButton clearButton = new JButton("Clear");

        connectButton.addActionListener(event -> connectToDatabase());
        insertButton.addActionListener(event -> insertStudent());
        simulateErrorButton.addActionListener(event -> simulateError());
        clearButton.addActionListener(event -> clearStudentFields());

        buttonPanel.add(connectButton);
        buttonPanel.add(insertButton);
        buttonPanel.add(simulateErrorButton);
        buttonPanel.add(clearButton);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(buttonPanel, gbc);

        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int row, String label1, java.awt.Component field1,
            String label2, java.awt.Component field2) {
        gbc.gridy = row;
        gbc.gridwidth = 1;

        gbc.gridx = 0;
        panel.add(new JLabel(label1), gbc);
        gbc.gridx = 1;
        panel.add(field1, gbc);

        gbc.gridx = 2;
        panel.add(new JLabel(label2), gbc);
        gbc.gridx = 3;
        panel.add(field2, gbc);
    }

    private void connectToDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            closeConnection();

            String url = "jdbc:mysql://" + hostField.getText().trim() + ":" + portField.getText().trim() + "/"
                    + databaseField.getText().trim()
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

            connection = DriverManager.getConnection(url, userField.getText().trim(),
                    new String(passwordField.getPassword()));

            // Disable auto-commit so we control commit / rollback ourselves.
            connection.setAutoCommit(false);

            showMessage("Connected to MySQL database " + databaseField.getText().trim()
                    + " (auto-commit disabled).");
        } catch (ClassNotFoundException ex) {
            showError("MySQL Connector/J driver was not found. Add mysql-connector-j-9.7.0.jar to the build path.");
        } catch (SQLException ex) {
            showError(ex.getMessage());
        }
    }

    // Insert click: insert the student then COMMIT the transaction.
    private void insertStudent() {
        String sql = "INSERT INTO students (id, name, grade) VALUES (?, ?, ?)";

        try {
            ensureConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, getStudentId());
                statement.setString(2, getRequiredText(nameField, "Name"));
                statement.setString(3, getRequiredText(gradeField, "Grade"));

                int rows = statement.executeUpdate();
                connection.commit();
                showMessage(rows + " student record inserted and COMMITTED.");
            }
        } catch (SQLException ex) {
            rollback();
            showError("Insert failed: " + ex.getMessage());
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // Simulate Error click: insert the student, throw an exception, then ROLLBACK.
    private void simulateError() {
        String sql = "INSERT INTO students (id, name, grade) VALUES (?, ?, ?)";

        try {
            ensureConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, getStudentId());
                statement.setString(2, getRequiredText(nameField, "Name"));
                statement.setString(3, getRequiredText(gradeField, "Grade"));

                statement.executeUpdate();
                showMessage("Student data inserted (not yet committed).");

                // Throw a simulated exception before committing.
                throw new SQLException("Simulated error - transaction will be rolled back.");
            }
        } catch (SQLException ex) {
            rollback();
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void rollback() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.rollback();
                showMessage("Transaction ROLLED BACK - no data was saved.");
            }
        } catch (SQLException ex) {
            showMessage("Rollback failed: " + ex.getMessage());
        }
    }

    private void ensureConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            throw new SQLException("Connect to MySQL first.");
        }
    }

    private int getStudentId() {
        String value = idField.getText().trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("ID is required.");
        }
        return Integer.parseInt(value);
    }

    private String getRequiredText(JTextField field, String label) {
        String value = field.getText().trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value;
    }

    private void clearStudentFields() {
        idField.setText("");
        nameField.setText("");
        gradeField.setText("");
        showMessage("Student fields cleared.");
    }

    private void showMessage(String message) {
        outputArea.append(message + System.lineSeparator());
    }

    private void showError(String message) {
        outputArea.append("ERROR: " + message + System.lineSeparator());
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ex) {
                showMessage("Could not close previous connection: " + ex.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudentTransactionApp().setVisible(true));
    }
}
