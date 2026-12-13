package gui;

import dao.MahasiswaDAO;
import model.Mahasiswa;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;

// Tugas kelas ini hanya: menangani event, memvalidasi input, lalu MENYERAHKAN pekerjaan
// database ke MahasiswaDAO. Seluruh pekerjaan database dijalankan di thread terpisah

public class MainFrame extends JFrame {

    /** Jeda buatan agar label "Saving..." sempat terlihat saat demo. Isi 0 untuk mematikan. */
    private static final int SIMULATED_DELAY_MS = 900;

    private final MahasiswaDAO dao = new MahasiswaDAO();

    /** Satu thread khusus database (daemon agar tidak menahan program saat jendela ditutup). */
    private final ExecutorService dbWorker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "db-worker");
        t.setDaemon(true);
        return t;
    });

    private final JTextField tfNim = new JTextField();
    private final JTextField tfNama = new JTextField();
    private final JTextField tfKelas = new JTextField();
    private final JTextField tfCari = new JTextField();

    private final NebulaButton btnSimpan = new NebulaButton("Simpan", new Color(0x0EA5E9));
    private final NebulaButton btnUbah = new NebulaButton("Ubah", new Color(0x8B5CF6));
    private final NebulaButton btnHapus = new NebulaButton("Hapus", new Color(0xEF4444));
    private final NebulaButton btnBaru = new NebulaButton("Baru", new Color(0x475569));
    private final NebulaButton btnMuat = new NebulaButton("Muat ulang", new Color(0x14B8A6));
    private final NebulaButton btnContoh = new NebulaButton("Data contoh", new Color(0x6366F1));

    private final DefaultTableModel model = new DefaultTableModel(new String[]{"NIM", "Nama", "Kelas"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);

    private final JLabel statusLabel = new JLabel("Siap.");
    private final JLabel countLabel = new JLabel("Jumlah mahasiswa: 0");
    private final JLabel badge = new JLabel("\u25CF Menghubungkan...");
    private final JProgressBar progress = new JProgressBar();
    private final JTextArea logArea = new JTextArea(4, 40);

    private boolean busy;

    public MainFrame() {
        super("Nebula Data Mahasiswa - JDBC + DAO + Thread");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Backdrop root = new Backdrop(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(18, 22, 16, 22));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(buildFormCard(), BorderLayout.NORTH);
        center.add(buildTableCard(), BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        root.add(buildFooter(), BorderLayout.SOUTH);

        wireEvents();
        updateButtonStates();

        setMinimumSize(new Dimension(860, 660));
        setSize(980, 760);
        setLocationRelativeTo(null);

        // Muat data awal di background thread (tidak memblokir tampilnya jendela).
        runAsync("Loading...", dao::getAll, this::showRows, "Data berhasil dimuat");
    }

    // =====================================================================
    //  MEMBANGUN TAMPILAN
    // =====================================================================

    private JComponent buildHeader() {
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Nebula Data Mahasiswa");
        title.setFont(Theme.font(Font.BOLD, 28f));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("JDBC \u00B7 DAO \u00B7 PreparedStatement \u00B7 Transaction \u00B7 Thread \u00B7 invokeLater");
        subtitle.setFont(Theme.font(Font.PLAIN, 13f));
        subtitle.setForeground(Theme.CYAN);

        left.add(title);
        left.add(Box.createVerticalStrut(2));
        left.add(subtitle);

        badge.setFont(Theme.font(Font.BOLD, 12f));
        badge.setForeground(Theme.AMBER);
        Card pill = new Card(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pill.setBorder(new EmptyBorder(7, 14, 7, 14));
        pill.add(badge);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        right.setOpaque(false);
        right.add(pill);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JComponent buildFormCard() {
        Card card = new Card(new BorderLayout(0, 14));

        styleField(tfNim);
        styleField(tfNama);
        styleField(tfKelas);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        addRow(grid, 0, "NIM", tfNim);
        addRow(grid, 1, "Nama", tfNama);
        addRow(grid, 2, "Kelas", tfKelas);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setOpaque(false);
        buttons.add(btnSimpan);
        buttons.add(btnUbah);
        buttons.add(btnHapus);
        buttons.add(btnBaru);
        buttons.add(btnMuat);
        buttons.add(btnContoh);

        card.add(grid, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildTableCard() {
        Card card = new Card(new BorderLayout(0, 12));

        JLabel heading = new JLabel("Daftar Mahasiswa");
        heading.setFont(Theme.font(Font.BOLD, 16f));
        heading.setForeground(Theme.TEXT);

        JLabel cari = new JLabel("Cari");
        cari.setFont(Theme.font(Font.PLAIN, 13f));
        cari.setForeground(Theme.MUTED);
        styleField(tfCari);
        tfCari.setPreferredSize(new Dimension(220, 34));

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(cari);
        searchBox.add(tfCari);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.WEST);
        top.add(searchBox, BorderLayout.EAST);

        styleTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(Theme.LINE, 1, true));
        scroll.getViewport().setBackground(Theme.ROW_A);
        scroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        scroll.setPreferredSize(new Dimension(100, 200));

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildFooter() {
        // --- log thread ---
        Card logCard = new Card(new BorderLayout(0, 6));
        logCard.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel logTitle = new JLabel("Thread log  (bukti pola: UI thread \u2192 db-worker \u2192 invokeLater \u2192 UI thread)");
        logTitle.setFont(Theme.font(Font.BOLD, 12f));
        logTitle.setForeground(Theme.MUTED);

        logArea.setEditable(false);
        logArea.setFont(Theme.mono(12f));
        logArea.setBackground(Theme.FIELD);
        logArea.setForeground(new Color(0x9AE6B4));
        logArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(new LineBorder(Theme.LINE, 1, true));
        logScroll.setPreferredSize(new Dimension(100, 92));
        logScroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        logScroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));

        logCard.add(logTitle, BorderLayout.NORTH);
        logCard.add(logScroll, BorderLayout.CENTER);

        // --- status bar ---
        statusLabel.setFont(Theme.font(Font.BOLD, 14f));
        statusLabel.setForeground(Theme.MUTED);

        countLabel.setFont(Theme.font(Font.PLAIN, 13f));
        countLabel.setForeground(Theme.MUTED);

        progress.setIndeterminate(true);
        progress.setBorderPainted(false);
        progress.setBackground(Theme.FIELD);
        progress.setForeground(Theme.CYAN);
        progress.setPreferredSize(new Dimension(130, 6));
        progress.setVisible(false);

        JPanel statusRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        statusRight.setOpaque(false);
        statusRight.add(progress);
        statusRight.add(countLabel);

        JPanel status = new JPanel(new BorderLayout());
        status.setOpaque(false);
        status.setBorder(new EmptyBorder(2, 4, 0, 4));
        status.add(statusLabel, BorderLayout.WEST);
        status.add(statusRight, BorderLayout.EAST);

        JPanel footer = new JPanel(new BorderLayout(0, 10));
        footer.setOpaque(false);
        footer.add(logCard, BorderLayout.NORTH);
        footer.add(status, BorderLayout.SOUTH);
        return footer;
    }

    private void addRow(JPanel grid, int row, String label, JTextField field) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 13f));
        l.setForeground(Theme.MUTED);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = row;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(5, 0, 5, 18);
        gc.ipadx = 20;
        grid.add(l, gc);

        gc = new GridBagConstraints();
        gc.gridx = 1;
        gc.gridy = row;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(5, 0, 5, 0);
        grid.add(field, gc);
    }

    private void styleField(JTextField f) {
        f.setFont(Theme.font(Font.PLAIN, 14f));
        f.setBackground(Theme.FIELD);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.CYAN);
        f.setBorder(fieldBorder(new Color(255, 255, 255, 45)));
        f.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                f.setBorder(fieldBorder(Theme.CYAN));
            }

            @Override
            public void focusLost(FocusEvent e) {
                f.setBorder(fieldBorder(new Color(255, 255, 255, 45)));
            }
        });
    }

    private static CompoundBorder fieldBorder(Color line) {
        return new CompoundBorder(new LineBorder(line, 1, true), new EmptyBorder(7, 11, 7, 11));
    }

    private void styleTable() {
        table.setFont(Theme.font(Font.PLAIN, 14f));
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setBackground(Theme.ROW_A);
        table.setForeground(Theme.TEXT);
        table.setSelectionBackground(Theme.SELECTION);
        table.setSelectionForeground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter);
        table.setDefaultRenderer(Object.class, new CellRenderer());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(100, 36));

        table.getColumnModel().getColumn(0).setPreferredWidth(170);
        table.getColumnModel().getColumn(1).setPreferredWidth(520);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
    }

    // =====================================================================
    //  EVENT
    // =====================================================================

    private void wireEvents() {
        btnSimpan.addActionListener(e -> onSimpan());
        btnUbah.addActionListener(e -> onUbah());
        btnHapus.addActionListener(e -> onHapus());
        btnBaru.addActionListener(e -> onBaru());
        btnMuat.addActionListener(e -> onMuat());
        btnContoh.addActionListener(e -> onContoh());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectionChanged();
            }
        });

        tfCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
    }

    private void onSimpan() {
        Mahasiswa m = readForm();
        if (m == null) {
            return;
        }
        // Label wajib "Saving..."
        runAsync("Saving...",
                () -> {
                    dao.insert(m);
                    return dao.getAll();
                },
                this::showRows,
                "Saved \u2713  " + m.getNim() + " berhasil disimpan");
    }

    private void onUbah() {
        Mahasiswa m = readForm();
        if (m == null) {
            return;
        }
        runAsync("Updating...",
                () -> {
                    if (dao.update(m) == 0) {
                        throw new SQLException("Data dengan NIM " + m.getNim() + " tidak ditemukan.");
                    }
                    return dao.getAll();
                },
                this::showRows,
                "Updated \u2713  " + m.getNim() + " berhasil diubah");
    }

    private void onHapus() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            setStatus("Pilih dulu satu baris di tabel untuk dihapus.", Theme.RED);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String nim = (String) model.getValueAt(modelRow, 0);
        String nama = (String) model.getValueAt(modelRow, 1);

        int ok = JOptionPane.showConfirmDialog(this,
                "Hapus data " + nim + " - " + nama + " ?",
                "Konfirmasi hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        runAsync("Deleting...",
                () -> {
                    dao.delete(nim);
                    return dao.getAll();
                },
                this::showRows,
                "Deleted \u2713  " + nim + " berhasil dihapus");
    }

    private void onBaru() {
        clearForm();
        tfNim.requestFocusInWindow();
        setStatus("Form dikosongkan. Silakan isi data baru.", Theme.MUTED);
    }

    private void onMuat() {
        runAsync("Loading...", dao::getAll, this::showRows, "Data berhasil dimuat ulang");
    }

    private void onContoh() {
        List<Mahasiswa> contoh = Arrays.asList(
                new Mahasiswa("DEMO001", "Aurora Nebula", "3D"),
                new Mahasiswa("DEMO002", "Orion Kusuma", "3D"),
                new Mahasiswa("DEMO003", "Lyra Pratama", "3D"));
        runAsync("Importing...",
                () -> {
                    dao.insertBatch(contoh);
                    return dao.getAll();
                },
                this::showRows,
                "Imported \u2713  3 data contoh disimpan dalam 1 transaksi");
    }

    private void onSelectionChanged() {
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int r = table.convertRowIndexToModel(viewRow);
            tfNim.setText((String) model.getValueAt(r, 0));
            tfNama.setText((String) model.getValueAt(r, 1));
            tfKelas.setText((String) model.getValueAt(r, 2));
            lockNim(true);
        } else {
            lockNim(false);
        }
        updateButtonStates();
    }

    private void applyFilter() {
        String q = tfCari.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
    }

    // ==============================================================
    //  POLA UTAMA TUGAS:  DB di thread  >  invokeLater  >  UI/GUI
    // ==============================================================

    private <T> void runAsync(String busyMsg, Callable<T> work, Consumer<T> onSuccess, String okMsg) {
        // --- 1) Masih di UI thread (event handler): disable tombol + tampilkan label ---
        setBusy(true);
        setStatus(busyMsg, Theme.AMBER);
        log("handler klik -> tombol dinonaktifkan, label \"" + busyMsg + "\"");

        // --- 2) Pindah ke thread background untuk pekerjaan database ---
        dbWorker.execute(() -> {
            log("mulai pekerjaan database (di luar UI thread)");
            try {
                if (SIMULATED_DELAY_MS > 0) {
                    Thread.sleep(SIMULATED_DELAY_MS);
                }
                T result = work.call();
                log("query selesai -> kirim hasil ke UI dengan invokeLater");

                // --- 3) Kembali ke UI thread untuk memperbarui tampilan ---
                SwingUtilities.invokeLater(() -> {
                    log("memperbarui UI, tombol diaktifkan kembali");
                    onSuccess.accept(result);
                    setConnected(true);
                    setBusy(false);
                    setStatus(okMsg, Theme.GREEN);
                });
            } catch (Exception ex) {
                log("GAGAL: " + ex.getMessage());
                SwingUtilities.invokeLater(() -> {
                    setBusy(false);
                    String pesan = friendly(ex);
                    setStatus("Gagal: " + pesan, Theme.RED);
                    if (isConnectionProblem(ex)) {
                        setConnected(false);
                    }
                    JOptionPane.showMessageDialog(MainFrame.this, pesan,
                            "Operasi gagal", JOptionPane.ERROR_MESSAGE);
                });
            }
        });
    }

    // ======================================================
    //  PEMBARUAN UI (hanya boleh dipanggil dari UI thread)
    // ======================================================

    private void showRows(List<Mahasiswa> rows) {
        model.setRowCount(0);
        for (Mahasiswa m : rows) {
            model.addRow(new Object[]{m.getNim(), m.getNama(), m.getKelas()});
        }
        countLabel.setText("Jumlah mahasiswa: " + rows.size());
        clearForm();
    }

    private void setBusy(boolean b) {
        busy = b;
        progress.setVisible(b);
        setCursor(b ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR)
                : java.awt.Cursor.getDefaultCursor());
        updateButtonStates();
    }

    private void updateButtonStates() {
        boolean selected = table.getSelectedRow() >= 0;
        btnSimpan.setEnabled(!busy && !selected);
        btnUbah.setEnabled(!busy && selected);
        btnHapus.setEnabled(!busy && selected);
        btnBaru.setEnabled(!busy);
        btnMuat.setEnabled(!busy);
        btnContoh.setEnabled(!busy);
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    private void setConnected(boolean ok) {
        badge.setText(ok ? "\u25CF Terhubung ke MySQL" : "\u25CF Terputus");
        badge.setForeground(ok ? Theme.GREEN : Theme.RED);
    }

    private void clearForm() {
        table.clearSelection();
        tfNim.setText("");
        tfNama.setText("");
        tfKelas.setText("");
        lockNim(false);
    }

    /** NIM adalah primary key, jadi dikunci saat mengubah data. */
    private void lockNim(boolean lock) {
        tfNim.setEditable(!lock);
        tfNim.setForeground(lock ? Theme.CYAN : Theme.TEXT);
    }

    /** Menulis ke konsol DAN ke panel log. Nama thread pemanggil ikut dicatat. */
    private void log(String message) {
        String line = "[" + Thread.currentThread().getName() + "] " + message;
        System.out.println(line);
        SwingUtilities.invokeLater(() -> {
            logArea.append(line + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // =========================
    //  VALIDASI & PESAN ERROR
    // =========================

    private Mahasiswa readForm() {
        String nim = tfNim.getText().trim();
        String nama = tfNama.getText().trim();
        String kelas = tfKelas.getText().trim();

        if (nim.isEmpty() || nama.isEmpty() || kelas.isEmpty()) {
            setStatus("NIM, Nama, dan Kelas wajib diisi.", Theme.RED);
            (nim.isEmpty() ? tfNim : nama.isEmpty() ? tfNama : tfKelas).requestFocusInWindow();
            return null;
        }
        if (nim.length() > 20 || nama.length() > 100 || kelas.length() > 10) {
            setStatus("Data terlalu panjang (NIM maks 20, Nama maks 100, Kelas maks 10 karakter).", Theme.RED);
            return null;
        }
        return new Mahasiswa(nim, nama, kelas);
    }

    private static boolean isConnectionProblem(Throwable ex) {
        if (ex instanceof SQLException) {
            String state = ((SQLException) ex).getSQLState();
            return state != null && state.startsWith("08");
        }
        return false;
    }

    private static String friendly(Throwable ex) {
        if (ex instanceof SQLException) {
            SQLException se = (SQLException) ex;
            String state = se.getSQLState() == null ? "" : se.getSQLState();
            if (state.startsWith("23")) {
                return "NIM sudah terdaftar. Transaksi dibatalkan (ROLLBACK), tidak ada data yang berubah.";
            }
            if (state.startsWith("08")) {
                return "Tidak bisa terhubung ke MySQL. Pastikan MySQL sudah di-Start di XAMPP.";
            }
        }
        return ex.getMessage() == null ? ex.toString() : ex.getMessage();
    }

    // =================
    //  RENDERER TABEL
    // =================

    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            setBackground(selected ? Theme.SELECTION : (row % 2 == 0 ? Theme.ROW_A : Theme.ROW_B));
            setForeground(selected ? Color.WHITE : Theme.TEXT);
            return this;
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, false, false, row, column);
            setBackground(Theme.HEADER);
            setForeground(Theme.CYAN);
            setFont(Theme.font(Font.BOLD, 13f));
            setBorder(new CompoundBorder(
                    new MatteBorder(0, 0, 2, 0, Theme.VIOLET),
                    new EmptyBorder(0, 14, 0, 14)));
            return this;
        }
    }

    // =======
    //  MAIN
    // =======

    public static void main(String[] args) {
        Theme.install();
        // Seluruh pembuatan GUI Swing harus di Event Dispatch Thread.
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
