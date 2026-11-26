package ui;

import dao.*;
import model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainFrame extends JFrame {

    private final DompetDAO dompetDAO = new DompetDAO();
    private final KategoriDAO kategoriDAO = new KategoriDAO();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final NumberFormat rupiah = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));

    private final JComboBox<Dompet> cbDompet = new JComboBox<>();
    private final JComboBox<Kategori> cbKategori = new JComboBox<>();
    private final JTextField tfJumlah = new JTextField(10);
    private final JTextField tfKeterangan = new JTextField(16);
    private final JTextField tfTanggal = new JTextField(LocalDate.now().toString(), 10);

    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnUbah = new JButton("Ubah");
    private final JButton btnHapus = new JButton("Hapus");
    private final JButton btnBersihkan = new JButton("Bersihkan");
    private final JButton btnTransfer = new JButton("Transfer");
    private final JButton btnRefresh = new JButton("Muat Ulang");
    private final JButton[] tombol = {btnSimpan, btnUbah, btnHapus, btnBersihkan, btnTransfer, btnRefresh};

    private final JLabel lblSaldo = new JLabel("Memuat saldo...");
    private final JLabel lblStatus = new JLabel("Memuat data...");

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Tanggal", "Dompet", "Kategori", "Tipe", "Jumlah", "Keterangan"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabel = new JTable(model);

    private List<Dompet> daftarDompet = List.of();
    private List<Transaksi> daftarTransaksi = List.of();
    private int idTerpilih = -1;

    private static class Data {
        final List<Dompet> dompet;
        final List<Kategori> kategori;
        final List<Transaksi> transaksi;
        Data(List<Dompet> d, List<Kategori> k, List<Transaksi> t) {
            dompet = d; kategori = k; transaksi = t;
        }
    }

    public MainFrame() {
        super("Catatan Keuangan Pribadi");
        Theme.apply();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { pool.shutdown(); }
        });

        susunTampilan();
        pasangAksi();
        jalankan("Memuat data...", "Siap", this::muatSemua);

        setMinimumSize(new Dimension(980, 620));
        setSize(1120, 700);
        setLocationRelativeTo(null);
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 16, 24));

        root.add(buatHeader(), BorderLayout.NORTH);

        JPanel konten = new JPanel();
        konten.setOpaque(false);
        konten.setLayout(new BoxLayout(konten, BoxLayout.Y_AXIS));
        konten.add(buatPanelSaldo());
        konten.add(Box.createVerticalStrut(14));
        konten.add(buatPanelForm());
        konten.add(Box.createVerticalStrut(14));
        konten.add(buatPanelTabel());

        root.add(konten, BorderLayout.CENTER);
        root.add(buatFooter(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 2, 2, 2));

        JPanel teks = new JPanel();
        teks.setOpaque(false);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        JLabel judul = new JLabel("Catatan Keuangan Pribadi");
        judul.setFont(Theme.FONT_TITLE);
        judul.setForeground(Theme.PRIMARY_DARK);
        JLabel subjudul = new JLabel("Kelola pemasukan, pengeluaran, dan saldo dompetmu dengan lebih mudah.");
        subjudul.setFont(Theme.FONT_SMALL);
        subjudul.setForeground(Theme.TEXT_MUTED);
        teks.add(judul);
        teks.add(Box.createVerticalStrut(4));
        teks.add(subjudul);
        header.add(teks, BorderLayout.WEST);
        return header;
    }

    private JPanel buatPanelSaldo() {
        JPanel panel = new JPanel(new BorderLayout(12, 4));
        panel.setBackground(Theme.PRIMARY_DARK);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_DARK),
                BorderFactory.createEmptyBorder(17, 20, 17, 20)));

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        JLabel label = new JLabel("RINGKASAN SALDO DOMPET");
        label.setFont(Theme.FONT_SMALL);
        label.setForeground(Theme.PRIMARY_LIGHT);
        lblSaldo.setFont(Theme.FONT_SALDO);
        lblSaldo.setForeground(Theme.WHITE);
        isi.add(label);
        isi.add(Box.createVerticalStrut(8));
        isi.add(lblSaldo);
        panel.add(isi, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatPanelForm() {
        JPanel panel = new JPanel(new BorderLayout(0, 13));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.PANEL_BORDER);

        JLabel judul = new JLabel("Input Transaksi");
        judul.setFont(Theme.FONT_MEDIUM);
        judul.setForeground(Theme.PRIMARY_DARK);
        panel.add(judul, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 0, 12);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        tambahField(fields, c, 0, "Dompet", cbDompet);
        tambahField(fields, c, 1, "Kategori", cbKategori);
        tambahField(fields, c, 2, "Jumlah (Rp)", tfJumlah);
        tambahField(fields, c, 3, "Keterangan", tfKeterangan);
        tambahField(fields, c, 4, "Tanggal (yyyy-MM-dd)", tfTanggal);
        panel.add(fields, BorderLayout.CENTER);

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        aksi.setOpaque(false);
        Theme.styleButton(btnSimpan, Theme.PRIMARY, Theme.WHITE);
        Theme.styleButton(btnUbah, Theme.PRIMARY_LIGHT, Theme.PRIMARY_DARK);
        Theme.styleButton(btnHapus, Theme.DANGER, Theme.WHITE);
        Theme.styleButton(btnBersihkan, Theme.SURFACE_ALT, Theme.TEXT);
        Theme.styleButton(btnTransfer, Theme.SUCCESS, Theme.WHITE);
        Theme.styleButton(btnRefresh, Theme.SURFACE_ALT, Theme.PRIMARY_DARK);
        for (JButton b : tombol) aksi.add(b);
        panel.add(aksi, BorderLayout.SOUTH);
        return panel;
    }

    private void tambahField(JPanel panel, GridBagConstraints c, int x, String nama, JComponent input) {
        JPanel kolom = new JPanel();
        kolom.setOpaque(false);
        kolom.setLayout(new BoxLayout(kolom, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(nama);
        label.setFont(Theme.FONT_SMALL);
        label.setForeground(Theme.TEXT_MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        kolom.add(label);
        if (input instanceof JTextField) Theme.styleField((JTextField) input);
        if (input instanceof JComboBox) Theme.styleCombo((JComboBox<?>) input);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        kolom.add(input);
        c.gridx = x;
        c.gridy = 0;
        panel.add(kolom, c);
    }

    private JPanel buatPanelTabel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.PANEL_BORDER);

        JPanel judulPanel = new JPanel(new BorderLayout());
        judulPanel.setOpaque(false);
        JLabel judul = new JLabel("Riwayat Transaksi");
        judul.setFont(Theme.FONT_MEDIUM);
        judul.setForeground(Theme.PRIMARY_DARK);
        JLabel petunjuk = new JLabel("Pilih salah satu baris untuk mengubah atau menghapus transaksi.");
        petunjuk.setFont(Theme.FONT_SMALL);
        petunjuk.setForeground(Theme.TEXT_MUTED);
        judulPanel.add(judul, BorderLayout.WEST);
        judulPanel.add(petunjuk, BorderLayout.EAST);
        panel.add(judulPanel, BorderLayout.NORTH);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setAutoCreateRowSorter(false);
        tabel.setFillsViewportHeight(true);
        Theme.styleTable(tabel);
        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 2));
        JLabel label = new JLabel("STATUS");
        label.setFont(Theme.FONT_SMALL);
        label.setForeground(Theme.TEXT_MUTED);
        lblStatus.setFont(Theme.FONT_SMALL);
        lblStatus.setForeground(Theme.PRIMARY_DARK);
        footer.add(label, BorderLayout.WEST);
        footer.add(lblStatus, BorderLayout.CENTER);
        return footer;
    }

    private void pasangAksi() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) isiFormDariBaris();
        });

        btnSimpan.addActionListener(e -> {
            Transaksi t = bacaForm();
            if (t == null) return;
            jalankan("Menyimpan data...", "Data tersimpan", () -> {
                transaksiDAO.insert(t);
                return muatSemua();
            });
        });

        btnUbah.addActionListener(e -> {
            if (idTerpilih < 0) { peringatan("Pilih dulu baris yang akan diubah."); return; }
            Transaksi t = bacaForm();
            if (t == null) return;
            t.setId(idTerpilih);
            jalankan("Memperbarui data...", "Data diperbarui", () -> {
                transaksiDAO.update(t);
                return muatSemua();
            });
        });

        btnHapus.addActionListener(e -> {
            if (idTerpilih < 0) { peringatan("Pilih dulu baris yang akan dihapus."); return; }
            int ya = JOptionPane.showConfirmDialog(this, "Hapus transaksi ini? Saldo akan dikembalikan.",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (ya != JOptionPane.YES_OPTION) return;
            final int id = idTerpilih;
            jalankan("Menghapus data...", "Data dihapus", () -> {
                transaksiDAO.delete(id);
                return muatSemua();
            });
        });

        btnTransfer.addActionListener(e -> dialogTransfer());
        btnBersihkan.addActionListener(e -> bersihkanForm());
        btnRefresh.addActionListener(e -> jalankan("Memuat ulang data...", "Data dimuat", this::muatSemua));
    }

    private void jalankan(String pesanProses, String pesanSukses, Callable<Data> kerja) {
        setSibuk(true, pesanProses);
        pool.submit(() -> {
            try {
                Data hasil = kerja.call();
                SwingUtilities.invokeLater(() -> {
                    tampilkan(hasil);
                    setSibuk(false, pesanSukses);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setSibuk(false, "Gagal: " + ex.getMessage());
                    JOptionPane.showMessageDialog(this, ex.getMessage(),
                            "Terjadi kesalahan", JOptionPane.ERROR_MESSAGE);
                });
            }
        });
    }

    private void setSibuk(boolean sibuk, String pesan) {
        for (JButton b : tombol) b.setEnabled(!sibuk);
        lblStatus.setText(pesan);
    }

    private Data muatSemua() throws SQLException {
        return new Data(dompetDAO.findAll(), kategoriDAO.findAll(), transaksiDAO.findAll());
    }

    private void tampilkan(Data d) {
        daftarDompet = d.dompet;
        daftarTransaksi = d.transaksi;

        if (cbDompet.getItemCount() == 0) d.dompet.forEach(cbDompet::addItem);
        if (cbKategori.getItemCount() == 0) d.kategori.forEach(cbKategori::addItem);

        model.setRowCount(0);
        for (Transaksi t : d.transaksi) {
            model.addRow(new Object[]{
                    t.getId(), t.getTanggal(), t.getNamaDompet(), t.getNamaKategori(),
                    t.getTipe(), rupiah.format(t.getJumlah()), t.getKeterangan()});
        }

        StringBuilder sb = new StringBuilder();
        BigDecimal total = BigDecimal.ZERO;
        for (Dompet dp : d.dompet) {
            sb.append(dp.getNama()).append(": Rp ").append(rupiah.format(dp.getSaldo())).append("     |     ");
            total = total.add(dp.getSaldo());
        }
        sb.append("Total: Rp ").append(rupiah.format(total));
        lblSaldo.setText(sb.toString());
        bersihkanForm();
    }

    private Transaksi bacaForm() {
        Dompet d = (Dompet) cbDompet.getSelectedItem();
        Kategori k = (Kategori) cbKategori.getSelectedItem();
        if (d == null || k == null) { peringatan("Data dompet/kategori belum termuat."); return null; }
        try {
            BigDecimal jumlah = new BigDecimal(tfJumlah.getText().trim());
            if (jumlah.signum() <= 0) throw new NumberFormatException();
            LocalDate tgl = LocalDate.parse(tfTanggal.getText().trim());
            return new Transaksi(d.getId(), k.getId(), jumlah, tfKeterangan.getText().trim(), tgl);
        } catch (NumberFormatException ex) {
            peringatan("Jumlah harus berupa angka positif, contoh: 15000");
        } catch (DateTimeParseException ex) {
            peringatan("Tanggal harus berformat yyyy-MM-dd, contoh: 2026-11-27");
        }
        return null;
    }

    private void isiFormDariBaris() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= daftarTransaksi.size()) { idTerpilih = -1; return; }
        Transaksi t = daftarTransaksi.get(baris);
        idTerpilih = t.getId();
        for (int i = 0; i < cbDompet.getItemCount(); i++)
            if (cbDompet.getItemAt(i).getId() == t.getDompetId()) cbDompet.setSelectedIndex(i);
        for (int i = 0; i < cbKategori.getItemCount(); i++)
            if (cbKategori.getItemAt(i).getId() == t.getKategoriId()) cbKategori.setSelectedIndex(i);
        tfJumlah.setText(t.getJumlah().toPlainString());
        tfKeterangan.setText(t.getKeterangan() == null ? "" : t.getKeterangan());
        tfTanggal.setText(t.getTanggal().toString());
    }

    private void bersihkanForm() {
        tabel.clearSelection();
        idTerpilih = -1;
        tfJumlah.setText("");
        tfKeterangan.setText("");
        tfTanggal.setText(LocalDate.now().toString());
    }

    private void dialogTransfer() {
        if (daftarDompet.size() < 2) { peringatan("Dibutuhkan minimal dua dompet."); return; }

        JComboBox<Dompet> dari = new JComboBox<>(daftarDompet.toArray(new Dompet[0]));
        JComboBox<Dompet> ke = new JComboBox<>(daftarDompet.toArray(new Dompet[0]));
        ke.setSelectedIndex(1);
        JTextField tfJml = new JTextField(10);
        Theme.styleCombo(dari);
        Theme.styleCombo(ke);
        Theme.styleField(tfJml);

        JPanel p = new JPanel(new GridLayout(0, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(new JLabel("Dari dompet:")); p.add(dari);
        p.add(new JLabel("Ke dompet:")); p.add(ke);
        p.add(new JLabel("Jumlah (Rp):")); p.add(tfJml);

        int pilihan = JOptionPane.showConfirmDialog(this, p, "Transfer Antar Dompet",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) return;

        try {
            Dompet a = (Dompet) dari.getSelectedItem();
            Dompet b = (Dompet) ke.getSelectedItem();
            BigDecimal jumlah = new BigDecimal(tfJml.getText().trim());
            if (jumlah.signum() <= 0) throw new NumberFormatException();
            if (a.getId() == b.getId()) { peringatan("Dompet asal dan tujuan tidak boleh sama."); return; }

            jalankan("Melakukan transfer...", "Transfer berhasil", () -> {
                transaksiDAO.transfer(a.getId(), b.getId(), jumlah, LocalDate.now());
                return muatSemua();
            });
        } catch (NumberFormatException ex) {
            peringatan("Jumlah harus berupa angka positif.");
        }
    }

    private void peringatan(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }
}
