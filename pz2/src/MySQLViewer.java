import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

// Завдання: розробити графічний додаток на Java Swing
// для перегляду даних з таблиці бази даних MySQL
// Оврас Арсен

public class MySQLViewer extends JFrame {

    // Параметри підключення до бази даних
    // (можна змінити прямо у вікні програми без перезапуску)
    private static final String DB_URL  = "jdbc:mysql://localhost:3306/mydb";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";
    private static final String TABLE   = "cities";

    // Основні компоненти інтерфейсу
    private JTable            table;       // таблиця для відображення даних
    private DefaultTableModel tableModel;  // модель даних таблиці
    private JTextField        tfUrl, tfUser, tfPass, tfTable; // поля введення
    private JLabel            lblStatus;   // рядок статусу (помилки, успіх)

    // Конструктор — створює вікно і запускає інтерфейс
    public MySQLViewer() {
        super("View Data From DB");
        buildUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(750, 550);
        setLocationRelativeTo(null); // відкрити по центру екрану
        setVisible(true);
    }

    // Метод будує весь графічний інтерфейс
    private void buildUI() {
        setLayout(new BorderLayout(5, 5));

        // --- Верхня панель: поля для підключення до БД ---
        JPanel pnlConn = new JPanel(new GridBagLayout());
        pnlConn.setBorder(BorderFactory.createTitledBorder("Підключення до MySQL"));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 5, 3, 5);
        gc.fill   = GridBagConstraints.HORIZONTAL;

        // Ініціалізуємо поля зі значеннями за замовчуванням
        tfUrl   = new JTextField(DB_URL,  30);
        tfUser  = new JTextField(DB_USER, 10);
        tfPass  = new JPasswordField(DB_PASS, 10);
        tfTable = new JTextField(TABLE,   10);

        // Розміщуємо мітки і поля у сітці GridBagLayout
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        pnlConn.add(new JLabel("URL:"), gc);
        gc.gridx = 1; gc.weightx = 1;
        pnlConn.add(tfUrl, gc);
        gc.gridx = 2; gc.weightx = 0;
        pnlConn.add(new JLabel("Користувач:"), gc);
        gc.gridx = 3; gc.weightx = 0.3;
        pnlConn.add(tfUser, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0;
        pnlConn.add(new JLabel("Пароль:"), gc);
        gc.gridx = 1; gc.weightx = 0.3;
        pnlConn.add(tfPass, gc);
        gc.gridx = 2; gc.weightx = 0;
        pnlConn.add(new JLabel("Таблиця:"), gc);
        gc.gridx = 3; gc.weightx = 0.3;
        pnlConn.add(tfTable, gc);

        add(pnlConn, BorderLayout.NORTH);

        // --- Центральна частина: таблиця з даними ---
        tableModel = new DefaultTableModel();
        table = new JTable(tableModel);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(Color.LIGHT_GRAY);
        table.getTableHeader().setBackground(new Color(200, 220, 240));

        // JScrollPane дозволяє прокручувати таблицю якщо рядків багато
        add(new JScrollPane(table), BorderLayout.CENTER);

        // --- Нижня панель: кнопки і рядок статусу ---
        JPanel pnlBtn = new JPanel(new BorderLayout(5, 0));
        pnlBtn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JButton btnClear = new JButton("Clear");
        JButton btnRead  = new JButton("Read");
        lblStatus = new JLabel(" ");
        lblStatus.setForeground(Color.DARK_GRAY);

        JPanel pnlBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlBtns.add(btnClear);
        pnlBtns.add(btnRead);

        pnlBtn.add(lblStatus, BorderLayout.CENTER);
        pnlBtn.add(pnlBtns,   BorderLayout.EAST);
        add(pnlBtn, BorderLayout.SOUTH);

        // Підключаємо обробники подій до кнопок
        btnRead.addActionListener(e -> loadData());
        btnClear.addActionListener(e -> clearTable());
    }

    // Метод завантажує дані з MySQL і відображає їх у таблиці
    private void loadData() {
        // Зчитуємо параметри підключення з полів форми
        String url  = tfUrl.getText().trim();
        String user = tfUser.getText().trim();
        String pass = ((JPasswordField) tfPass).getText();
        String tbl  = tfTable.getText().trim();

        // Перевірка що всі поля заповнені
        if (url.isEmpty() || user.isEmpty() || tbl.isEmpty()) {
            setStatus("Будь ласка, заповніть усі поля підключення.", Color.RED);
            return;
        }

        clearTable();
        setStatus("Підключення до бази даних…", Color.BLUE);

        // SwingWorker виконує запит у фоновому потоці
        // щоб не заморожувати графічний інтерфейс під час очікування
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                // try-with-resources — автоматично закриває з'єднання після виконання
                try (Connection conn = DriverManager.getConnection(url, user, pass);
                     Statement  stmt = conn.createStatement();
                     ResultSet  rs   = stmt.executeQuery("SELECT * FROM " + tbl)) {

                    // ResultSetMetaData дає інформацію про стовпці (назви, кількість)
                    ResultSetMetaData meta = rs.getMetaData();
                    int colCount = meta.getColumnCount();

                    // Отримуємо назви стовпців для заголовків таблиці
                    String[] cols = new String[colCount];
                    for (int i = 1; i <= colCount; i++) {
                        cols[i - 1] = meta.getColumnLabel(i);
                    }

                    // Створюємо модель таблиці (комірки не редагуються)
                    DefaultTableModel mdl = new DefaultTableModel(cols, 0) {
                        @Override
                        public boolean isCellEditable(int r, int c) { return false; }
                    };

                    // Зчитуємо рядки з результату запиту
                    while (rs.next()) {
                        Object[] row = new Object[colCount];
                        for (int i = 1; i <= colCount; i++) {
                            row[i - 1] = rs.getObject(i);
                        }
                        mdl.addRow(row);
                    }

                    // Оновлення UI відбувається в головному потоці (EDT)
                    SwingUtilities.invokeLater(() -> {
                        tableModel = mdl;
                        table.setModel(tableModel);
                        setStatus("Завантажено рядків: " + mdl.getRowCount(), new Color(0, 128, 0));
                    });

                } catch (SQLException ex) {
                    // Виводимо повідомлення про помилку підключення або запиту
                    SwingUtilities.invokeLater(() ->
                            setStatus("Помилка: " + ex.getMessage(), Color.RED));
                }
                return null;
            }
        };
        worker.execute();
    }

    // Очищає таблицю і скидає рядок статусу
    private void clearTable() {
        tableModel.setColumnCount(0);
        tableModel.setRowCount(0);
        table.setModel(tableModel);
        setStatus(" ", Color.DARK_GRAY);
    }

    // Допоміжний метод для зміни тексту і кольору статусу
    private void setStatus(String msg, Color color) {
        lblStatus.setText(msg);
        lblStatus.setForeground(color);
    }

    // Точка входу в програму
    public static void main(String[] args) {
        // Встановлюємо системний вигляд (щоб виглядало як звичайне Windows-вікно)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Запускаємо GUI у потоці EDT (Event Dispatch Thread) — так правильно в Swing
        SwingUtilities.invokeLater(MySQLViewer::new);
    }
}