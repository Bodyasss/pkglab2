package org.example.lab2;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;

public class SwingApp extends JFrame {

    private final JTextField folderField;
    private final JButton chooseButton;
    private final JButton scanButton;
    private final JLabel statusLabel;
    private final JTable table;
    private final ImageInfoTableModel tableModel;

    public SwingApp() {
        super("Lab2: чтение информации из графических файлов");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        folderField = new JTextField();
        chooseButton = new JButton("Выбрать папку/архив...");
        scanButton = new JButton("Сканировать");

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonsPanel.add(chooseButton);
        buttonsPanel.add(scanButton);

        topPanel.add(new JLabel("Папка или zip-архив с изображениями:"), BorderLayout.WEST);
        topPanel.add(folderField, BorderLayout.CENTER);
        topPanel.add(buttonsPanel, BorderLayout.EAST);

        tableModel = new ImageInfoTableModel();
        table = new JTable(tableModel);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // ---- ВАЖНО: добавляем сортировщик ----
        TableRowSorter<ImageInfoTableModel> sorter = new TableRowSorter<ImageInfoTableModel>(tableModel);

        // 0: Имя файла — обычная строковая сортировка без учёта регистра
        sorter.setComparator(0, new Comparator<String>() {
            @Override
            public int compare(String o1, String o2) {
                if (o1 == null) o1 = "";
                if (o2 == null) o2 = "";
                return o1.compareToIgnoreCase(o2);
            }
        });

        // 1: Формат
        sorter.setComparator(1, new Comparator<String>() {
            @Override
            public int compare(String o1, String o2) {
                if (o1 == null) o1 = "";
                if (o2 == null) o2 = "";
                return o1.compareToIgnoreCase(o2);
            }
        });

        // 2: Размер (пикс.) — парсим "W x H", сортируем по площади
        sorter.setComparator(2, new Comparator<String>() {
            @Override
            public int compare(String s1, String s2) {
                long a = parseArea(s1);
                long b = parseArea(s2);
                return Long.compare(a, b);
            }

            private long parseArea(String s) {
                if (s == null) return -1;
                s = s.trim();
                if (s.equals("-") || s.isEmpty()) return -1;
                String[] parts = s.split("x");
                if (parts.length != 2) parts = s.split("X");
                if (parts.length != 2) return -1;
                try {
                    int w = Integer.parseInt(parts[0].trim());
                    int h = Integer.parseInt(parts[1].trim());
                    if (w <= 0 || h <= 0) return -1;
                    return (long) w * (long) h;
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        });

        // 3: DPI — берём первое число
        sorter.setComparator(3, new Comparator<String>() {
            @Override
            public int compare(String s1, String s2) {
                int a = parseFirstInt(s1);
                int b = parseFirstInt(s2);
                return Integer.compare(a, b);
            }

            private int parseFirstInt(String s) {
                if (s == null) return -1;
                s = s.trim();
                if (s.equals("-") || s.isEmpty()) return -1;
                // может быть "300" или "300 x 300"
                String[] parts = s.split("[ xX]");
                if (parts.length == 0) return -1;
                try {
                    return Integer.parseInt(parts[0].trim());
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        });

        // 4: Глубина цвета — парсим число до пробела
        sorter.setComparator(4, new Comparator<String>() {
            @Override
            public int compare(String s1, String s2) {
                int a = parseBits(s1);
                int b = parseBits(s2);
                return Integer.compare(a, b);
            }

            private int parseBits(String s) {
                if (s == null) return -1;
                s = s.trim();
                if (s.equals("-") || s.isEmpty()) return -1;
                String[] parts = s.split("\\s+");
                if (parts.length == 0) return -1;
                try {
                    return Integer.parseInt(parts[0].trim());
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        });

        // 5: Сжатие — парсим число перед %
        sorter.setComparator(5, new Comparator<String>() {
            @Override
            public int compare(String s1, String s2) {
                double a = parsePercent(s1);
                double b = parsePercent(s2);
                return Double.compare(a, b);
            }

            private double parsePercent(String s) {
                if (s == null) return -1.0;
                s = s.trim();
                if (s.equals("-") || s.isEmpty()) return -1.0;
                if (s.endsWith("%")) {
                    s = s.substring(0, s.length() - 1).trim();
                }
                try {
                    return Double.parseDouble(s);
                } catch (NumberFormatException e) {
                    return -1.0;
                }
            }
        });

        table.setRowSorter(sorter);
        // ---- конец настройки сортировщика ----

        JScrollPane scrollPane = new JScrollPane(table);

        statusLabel = new JLabel("Выберите папку или zip-архив и нажмите \"Сканировать\".");
        statusLabel.setBorder(new EmptyBorder(5, 10, 5, 10));

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(topPanel, BorderLayout.NORTH);
        getContentPane().add(scrollPane, BorderLayout.CENTER);
        getContentPane().add(statusLabel, BorderLayout.SOUTH);

        chooseButton.addActionListener(e -> choosePath());
        scanButton.addActionListener(e -> scanPath());
    }

    private void choosePath() {
        JFileChooser chooser = new JFileChooser();
        // можно выбирать и папки, и файлы (архивы)
        chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        chooser.setDialogTitle("Выбор папки или zip-архива с изображениями");
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            folderField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void scanPath() {
        String pathStr = folderField.getText().trim();
        if (pathStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Сначала укажите папку или zip-архив.",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        final Path path = Paths.get(pathStr);
        scanButton.setEnabled(false);
        chooseButton.setEnabled(false);
        statusLabel.setText("Сканирование...");

        SwingWorker<List<ImageInfo>, Void> worker = new SwingWorker<List<ImageInfo>, Void>() {
            long startTime;

            @Override
            protected List<ImageInfo> doInBackground() throws Exception {
                startTime = System.currentTimeMillis();
                return ImageScanner.scanPath(path);
            }

            @Override
            protected void done() {
                try {
                    List<ImageInfo> infos = get();
                    tableModel.setData(infos);
                    long duration = System.currentTimeMillis() - startTime;
                    statusLabel.setText("Файлов: " + infos.size() + ", время обработки: " + duration + " мс");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SwingApp.this,
                            "Ошибка при сканировании:\n" + ex.getMessage(),
                            "Ошибка",
                            JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("Ошибка при сканировании.");
                } finally {
                    scanButton.setEnabled(true);
                    chooseButton.setEnabled(true);
                }
            }
        };

        worker.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                SwingApp app = new SwingApp();
                app.setVisible(true);
            }
        });
    }
}
