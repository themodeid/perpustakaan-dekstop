package com.perpustakaan.ui;

import com.perpustakaan.dao.PeminjamanDAO;
import com.perpustakaan.model.DetailPeminjaman;
import com.perpustakaan.model.Peminjaman;
import com.perpustakaan.service.LayananAutentikasi;
import com.perpustakaan.service.LayananSirkulasi;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Date;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * NAMA FILE : FormTransaksiPengembalian.java
 * FUNGSI    : Tampilan pemrosesan pengembalian buku pinjaman dan kalkulasi denda keterlambatan secara otomatis.
 */
public class FormTransaksiPengembalian extends JPanel {
    private final PeminjamanDAO peminjamanDAO = new PeminjamanDAO();
    private final LayananSirkulasi layananSirkulasi = new LayananSirkulasi();

    private JTable tableAktif;
    private DefaultTableModel tableModel;
    private JTextField txtSearchKode;

    // Info Section
    private JLabel lblKode;
    private JLabel lblPeminjam;
    private JLabel lblTglTempo;
    private JLabel lblTglKembali;
    private JLabel lblStatusTelat;
    private JLabel lblTotalDenda;
    private JTextArea txtCatatan;
    private JButton btnProsesKembali;

    // Tabel Rincian Buku dengan Checkbox (Pengembalian Parsial V6)
    private JTable tblDetailBuku;
    private DefaultTableModel detailTableModel;
    private List<DetailPeminjaman> currentDetailList = new ArrayList<>();

    private Peminjaman selectedPeminjaman;
    private BigDecimal currentDenda = BigDecimal.ZERO;
    private List<Peminjaman> daftarAktif = new ArrayList<>();

    public FormTransaksiPengembalian() {
        setLayout(new BorderLayout(15, 15));
        setBackground(UIConstants.BG_LIGHT);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initUI();
        loadDataAktif();
    }

    private void initUI() {
        // Header
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        JLabel lblTitle = new JLabel("Sirkulasi: Pengembalian Buku & Hitung Denda");
        lblTitle.setFont(UIConstants.FONT_TITLE);
        topPanel.add(lblTitle, BorderLayout.WEST);

        JButton btnRefresh = UIConstants.createStyledButton("Segarkan Data", UIConstants.PRIMARY_COLOR, Color.WHITE);
        btnRefresh.addActionListener(e -> loadDataAktif());
        topPanel.add(btnRefresh, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Content Split
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.55);
        splitPane.setDividerSize(6);

        // Left Panel: Table Transaksi Dipinjam Aktif
        JPanel leftCard = new JPanel(new BorderLayout(0, 10));
        leftCard.setBackground(UIConstants.CARD_BG);
        leftCard.setBorder(UIConstants.createCardBorder());

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Cari Kode / NIP / Nama:"));
        txtSearchKode = new JTextField(18);
        txtSearchKode.setPreferredSize(new Dimension(180, 30));
        JButton btnCari = UIConstants.createStyledButton("Cari", UIConstants.PRIMARY_DARK, Color.WHITE);
        searchBar.add(txtSearchKode);
        searchBar.add(btnCari);
        leftCard.add(searchBar, BorderLayout.NORTH);

        String[] cols = {"ID", "Kode Transaksi", "NIP / NRP", "Nama Personel", "Tgl Pinjam", "Jatuh Tempo", "Buku"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tableAktif = new JTable(tableModel);
        tableAktif.setRowHeight(30);
        tableAktif.setFont(UIConstants.FONT_REGULAR);
        tableAktif.getTableHeader().setFont(UIConstants.FONT_BOLD);
        tableAktif.getTableHeader().setBackground(UIConstants.TABLE_HEADER_BG);
        tableAktif.getTableHeader().setForeground(UIConstants.TEXT_PRIMARY);

        DefaultTableCellRenderer cr = new DefaultTableCellRenderer();
        cr.setHorizontalAlignment(SwingConstants.CENTER);
        tableAktif.getColumnModel().getColumn(0).setPreferredWidth(30);
        tableAktif.getColumnModel().getColumn(0).setCellRenderer(cr);
        tableAktif.getColumnModel().getColumn(4).setCellRenderer(cr);
        tableAktif.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                String text = val != null ? val.toString() : "";
                if (text.contains("TELAT")) {
                    lbl.setForeground(sel ? Color.WHITE : UIConstants.TEXT_RED);
                    lbl.setFont(UIConstants.FONT_BOLD);
                } else {
                    lbl.setForeground(sel ? Color.WHITE : UIConstants.TEXT_PRIMARY);
                    lbl.setFont(UIConstants.FONT_REGULAR);
                }
                return lbl;
            }
        });
        tableAktif.getColumnModel().getColumn(6).setCellRenderer(cr);

        leftCard.add(new JScrollPane(tableAktif), BorderLayout.CENTER);
        splitPane.setLeftComponent(leftCard);

        // Right Panel: Detail Pengembalian & Kalkulasi Denda
        JPanel rightCard = new JPanel(new BorderLayout(0, 15));
        rightCard.setBackground(UIConstants.CARD_BG);
        rightCard.setBorder(UIConstants.createCardBorder());

        JLabel lblDetailTitle = new JLabel("Verifikasi Pengembalian & Denda");
        lblDetailTitle.setFont(UIConstants.FONT_HEADER);
        rightCard.add(lblDetailTitle, BorderLayout.NORTH);

        JPanel detailGrid = new JPanel(new GridBagLayout());
        detailGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 8, 8, 8);

        lblKode = new JLabel("-");
        lblPeminjam = new JLabel("-");
        lblTglTempo = new JLabel("-");
        lblTglKembali = new JLabel(LocalDate.now().toString());
        lblStatusTelat = new JLabel("-");
        lblTotalDenda = new JLabel("Rp 0");
        lblTotalDenda.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTotalDenda.setForeground(UIConstants.TEXT_RED);
        txtCatatan = new JTextArea(3, 15);
        txtCatatan.setBorder(BorderFactory.createLineBorder(UIConstants.BORDER_COLOR));

        int r = 0;
        addDetailRow(detailGrid, gbc, r++, "Kode Transaksi:", lblKode);
        addDetailRow(detailGrid, gbc, r++, "Personel Peminjam:", lblPeminjam);
        addDetailRow(detailGrid, gbc, r++, "Jatuh Tempo:", lblTglTempo);
        addDetailRow(detailGrid, gbc, r++, "Tanggal Pengembalian:", lblTglKembali);
        addDetailRow(detailGrid, gbc, r++, "Status Keterlambatan:", lblStatusTelat);
        addDetailRow(detailGrid, gbc, r++, "Denda Hari Ini:", lblTotalDenda);
        addDetailRow(detailGrid, gbc, r++, "Catatan Petugas:", new JScrollPane(txtCatatan));

        // Panel Rincian Buku + Checkbox Pengembalian Parsial
        JPanel detailBukuPanel = new JPanel(new BorderLayout(0, 6));
        detailBukuPanel.setOpaque(false);
        JLabel lblChecklistTitle = new JLabel("Centang Buku Fisik yang Dikembalikan (Mendukung Pengembalian Parsial):");
        lblChecklistTitle.setFont(UIConstants.FONT_BOLD);
        lblChecklistTitle.setForeground(UIConstants.GOLD);
        detailBukuPanel.add(lblChecklistTitle, BorderLayout.NORTH);

        String[] detailCols = {"Pilih", "Judul Buku", "Status"};
        detailTableModel = new DefaultTableModel(detailCols, 0) {
            @Override
            public Class<?> getColumnClass(int col) {
                return col == 0 ? Boolean.class : String.class;
            }
            @Override
            public boolean isCellEditable(int row, int col) {
                if (col != 0 || row < 0 || row >= currentDetailList.size()) return false;
                return !currentDetailList.get(row).isSudahKembali();
            }
        };
        tblDetailBuku = new JTable(detailTableModel);
        tblDetailBuku.setRowHeight(28);
        tblDetailBuku.setFont(UIConstants.FONT_REGULAR);
        tblDetailBuku.getTableHeader().setFont(UIConstants.FONT_BOLD);
        tblDetailBuku.getTableHeader().setBackground(UIConstants.TABLE_HEADER_BG);
        tblDetailBuku.getTableHeader().setForeground(UIConstants.TEXT_PRIMARY);
        tblDetailBuku.getColumnModel().getColumn(0).setMaxWidth(50);
        tblDetailBuku.getColumnModel().getColumn(2).setPreferredWidth(120);
        tblDetailBuku.getColumnModel().getColumn(2).setMaxWidth(150);

        detailTableModel.addTableModelListener(e -> {
            if (e.getColumn() == 0) {
                updateKalkulasiParsial();
            }
        });

        JScrollPane detailScroll = new JScrollPane(tblDetailBuku);
        detailScroll.setPreferredSize(new Dimension(200, 120));
        detailBukuPanel.add(detailScroll, BorderLayout.CENTER);

        JPanel rightCenter = new JPanel(new BorderLayout(0, 10));
        rightCenter.setOpaque(false);
        rightCenter.add(detailGrid, BorderLayout.NORTH);
        rightCenter.add(detailBukuPanel, BorderLayout.CENTER);

        rightCard.add(rightCenter, BorderLayout.CENTER);

        JPanel actionBtnPanel = new JPanel(new GridLayout(2, 1, 0, 8));
        actionBtnPanel.setOpaque(false);

        btnProsesKembali = UIConstants.createStyledButton("Konfirmasi Pengembalian Buku", UIConstants.ACCENT_GREEN, Color.WHITE);
        btnProsesKembali.setFont(UIConstants.FONT_HEADER);
        btnProsesKembali.setPreferredSize(new Dimension(200, 42));
        btnProsesKembali.setEnabled(false);

        JButton btnCetakBuktiManual = UIConstants.createStyledButton("🧾 Cetak Struk Bukti Pengembalian", UIConstants.PRIMARY_COLOR, Color.WHITE);
        btnCetakBuktiManual.setFont(UIConstants.FONT_BOLD);
        btnCetakBuktiManual.setPreferredSize(new Dimension(200, 36));

        actionBtnPanel.add(btnProsesKembali);
        actionBtnPanel.add(btnCetakBuktiManual);
        rightCard.add(actionBtnPanel, BorderLayout.SOUTH);

        splitPane.setRightComponent(rightCard);
        add(splitPane, BorderLayout.CENTER);

        // Listeners
        tableAktif.getSelectionModel().addListSelectionListener(e -> {
            int row = tableAktif.getSelectedRow();
            if (row != -1) {
                String kode = (String) tableModel.getValueAt(row, 1);
                loadPeminjamanDetail(kode);
            }
        });

        btnCari.addActionListener(e -> {
            String query = txtSearchKode.getText().trim();
            filterTabelAktif(query);
            if (tableModel.getRowCount() == 1) {
                tableAktif.setRowSelectionInterval(0, 0);
            } else if (tableModel.getRowCount() == 0 && !query.isEmpty()) {
                loadPeminjamanDetail(query);
            }
        });

        txtSearchKode.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterTabelAktif(txtSearchKode.getText()); }
            @Override public void removeUpdate(DocumentEvent e) { filterTabelAktif(txtSearchKode.getText()); }
            @Override public void changedUpdate(DocumentEvent e) { filterTabelAktif(txtSearchKode.getText()); }
        });

        btnCetakBuktiManual.addActionListener(e -> {
            if (selectedPeminjaman == null) {
                JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu untuk mencetak bukti pengembalian!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Date today = Date.valueOf(LocalDate.now());
            cetakBuktiPengembalian(selectedPeminjaman, today, currentDenda);
        });

        btnProsesKembali.addActionListener(e -> {
            if (selectedPeminjaman == null) return;

            List<Integer> detailIdsDipilih = getSelectedDetailIds();
            if (detailIdsDipilih.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Centang minimal 1 buku fisik yang dikembalikan!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int totalBelumKembali = countBelumKembali();
            boolean isParsial = detailIdsDipilih.size() < totalBelumKembali;
            String modeLabel = isParsial
                    ? "PENGEMBALIAN PARSIAL (" + detailIdsDipilih.size() + " dari " + totalBelumKembali + " buku aktif)"
                    : "PENGEMBALIAN LUNAS (" + detailIdsDipilih.size() + " buku)";

            int conf = JOptionPane.showConfirmDialog(this,
                    "Konfirmasi " + modeLabel + " untuk transaksi " + selectedPeminjaman.getKodeTransaksi() + "?\n" +
                    "Peminjam       : " + selectedPeminjaman.getNamaAnggota() + " (" + selectedPeminjaman.getNimAnggota() + ")\n" +
                    "Denda Hari Ini : " + lblTotalDenda.getText() +
                    (isParsial ? "\n\n* Sisa " + (totalBelumKembali - detailIdsDipilih.size()) + " buku tetap berstatus DIPINJAM dengan argo denda berjalan." : ""),
                    "Konfirmasi Pengembalian", JOptionPane.YES_NO_OPTION);

            if (conf == JOptionPane.YES_OPTION) {
                try {
                    Date today = Date.valueOf(LocalDate.now());
                    String catatan = txtCatatan.getText().trim();
                    String kodeTrx = selectedPeminjaman.getKodeTransaksi();
                    BigDecimal dendaSalinan = currentDenda;

                    String statusBaru = layananSirkulasi.prosesPengembalianParsial(selectedPeminjaman, detailIdsDipilih, today, catatan);
                    Peminjaman peminjamanTerbaru = peminjamanDAO.getByKode(kodeTrx);
                    if (peminjamanTerbaru == null) peminjamanTerbaru = selectedPeminjaman;

                    String statusInfo = "kembali".equalsIgnoreCase(statusBaru)
                            ? "STATUS: LUNAS / SEMUA BUKU KEMBALI"
                            : "STATUS: KEMBALI SEBAGIAN (Masih ada buku tanggungan)";

                    int tanyaCetak = JOptionPane.showConfirmDialog(this,
                            "Pengembalian " + detailIdsDipilih.size() + " buku berhasil diproses dan stok rak dipulihkan!\n" +
                            statusInfo + "\n\n" +
                            "Kode Transaksi : " + peminjamanTerbaru.getKodeTransaksi() + "\n" +
                            "Peminjam       : " + peminjamanTerbaru.getNamaAnggota() + " (" + peminjamanTerbaru.getNimAnggota() + ")\n" +
                            "Denda Dibayar  : " + NumberFormat.getCurrencyInstance(Locale.of("id", "ID")).format(dendaSalinan) + "\n\n" +
                            "Cetak Struk Bukti Pengembalian sekarang?",
                            "Pengembalian Sukses - Cetak Bukti?", JOptionPane.YES_NO_OPTION);

                    if (tanyaCetak == JOptionPane.YES_OPTION) {
                        cetakBuktiPengembalian(peminjamanTerbaru, today, dendaSalinan);
                    }

                    resetDetail();
                    loadDataAktif();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Gagal memproses pengembalian: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void addDetailRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.4;
        JLabel l = new JLabel(label);
        l.setFont(UIConstants.FONT_BOLD);
        p.add(l, gbc);

        gbc.gridx = 1; gbc.weightx = 0.6;
        p.add(comp, gbc);
    }

    public void loadDataAktif() {
        try {
            daftarAktif = peminjamanDAO.getAktifPinjam();
            filterTabelAktif(txtSearchKode != null ? txtSearchKode.getText() : "");
        } catch (Exception ex) {
            System.err.println("Gagal memuat transaksi aktif: " + ex.getMessage());
        }
    }

    private void filterTabelAktif(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        LocalDate today = LocalDate.now();
        tableModel.setRowCount(0);
        for (Peminjaman p : daftarAktif) {
            String kode = p.getKodeTransaksi() != null ? p.getKodeTransaksi() : "";
            String nip = p.getNimAnggota() != null ? p.getNimAnggota() : "";
            String nama = p.getNamaAnggota() != null ? p.getNamaAnggota() : "";
            if (!q.isEmpty() && !kode.toLowerCase().contains(q) && !nip.toLowerCase().contains(q) && !nama.toLowerCase().contains(q)) {
                continue;
            }
            int totalBuku = p.getDetailList() != null ? p.getDetailList().size() : 0;
            int sisaDipinjam = 0;
            if (p.getDetailList() != null) {
                for (DetailPeminjaman dp : p.getDetailList()) {
                    if (!dp.isSudahKembali()) sisaDipinjam++;
                }
            }
            String bukuLabel = (sisaDipinjam < totalBuku)
                    ? sisaDipinjam + "/" + totalBuku + " aktif"
                    : totalBuku + " buku";
            String tempoStr = p.getTanggalJatuhTempo() != null ? p.getTanggalJatuhTempo().toString() : "-";
            if (p.getTanggalJatuhTempo() != null && today.isAfter(p.getTanggalJatuhTempo().toLocalDate())) {
                tempoStr += " (TELAT)";
            }
            tableModel.addRow(new Object[]{
                    p.getId(),
                    kode,
                    nip,
                    nama,
                    p.getTanggalPinjam(),
                    tempoStr,
                    bukuLabel
            });
        }
    }

    private void loadPeminjamanDetail(String kodeTransaksi) {
        try {
            selectedPeminjaman = peminjamanDAO.getByKode(kodeTransaksi);
            if (selectedPeminjaman == null) {
                JOptionPane.showMessageDialog(this, "Transaksi '" + kodeTransaksi + "' tidak ditemukan atau sudah selesai!");
                resetDetail();
                return;
            }

            lblKode.setText(selectedPeminjaman.getKodeTransaksi());
            lblPeminjam.setText(selectedPeminjaman.getNamaAnggota() + " (" + selectedPeminjaman.getNimAnggota() + ")");
            lblTglTempo.setText(selectedPeminjaman.getTanggalJatuhTempo().toString());
            lblTglKembali.setText(LocalDate.now().toString());
            txtCatatan.setText(selectedPeminjaman.getCatatan() != null ? selectedPeminjaman.getCatatan() : "");

            // Isi tabel checklist buku (pengembalian parsial)
            currentDetailList = selectedPeminjaman.getDetailList() != null
                    ? new ArrayList<>(selectedPeminjaman.getDetailList())
                    : new ArrayList<>();
            detailTableModel.setRowCount(0);
            for (DetailPeminjaman dp : currentDetailList) {
                boolean sudahKembali = dp.isSudahKembali();
                String statusStr = sudahKembali
                        ? "KEMBALI" + (dp.getTanggalKembaliRiil() != null ? " (" + dp.getTanggalKembaliRiil() + ")" : "")
                        : "DIPINJAM";
                detailTableModel.addRow(new Object[]{
                        !sudahKembali, // Default tercentang untuk buku yang masih dipinjam
                        dp.getJudulBuku(),
                        statusStr
                });
            }

            updateKalkulasiParsial();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private List<Integer> getSelectedDetailIds() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < detailTableModel.getRowCount() && i < currentDetailList.size(); i++) {
            Boolean checked = (Boolean) detailTableModel.getValueAt(i, 0);
            if (Boolean.TRUE.equals(checked) && !currentDetailList.get(i).isSudahKembali()) {
                ids.add(currentDetailList.get(i).getId());
            }
        }
        return ids;
    }

    private int countBelumKembali() {
        int count = 0;
        for (DetailPeminjaman dp : currentDetailList) {
            if (!dp.isSudahKembali()) count++;
        }
        return count;
    }

    private void updateKalkulasiParsial() {
        if (selectedPeminjaman == null) return;
        Date today = Date.valueOf(LocalDate.now());
        int dipilih = getSelectedDetailIds().size();
        long telat = layananSirkulasi.hitungHariKeterlambatan(selectedPeminjaman.getTanggalJatuhTempo(), today);
        currentDenda = dipilih > 0
                ? layananSirkulasi.kalkulasiDenda(selectedPeminjaman.getTanggalJatuhTempo(), today, dipilih)
                : BigDecimal.ZERO;

        if (dipilih == 0) {
            lblStatusTelat.setText("Centang minimal 1 buku yang dikembalikan");
            lblStatusTelat.setForeground(UIConstants.TEXT_AMBER);
            lblStatusTelat.setFont(UIConstants.FONT_BOLD);
        } else if (telat > 0) {
            lblStatusTelat.setText("TERLAMBAT " + telat + " HARI (" + dipilih + " buku dipilih)");
            lblStatusTelat.setForeground(UIConstants.TEXT_RED);
            lblStatusTelat.setFont(UIConstants.FONT_BOLD);
        } else {
            lblStatusTelat.setText("Tepat Waktu (" + dipilih + " buku, Bebas Denda)");
            lblStatusTelat.setForeground(UIConstants.TEXT_GREEN);
            lblStatusTelat.setFont(UIConstants.FONT_BOLD);
        }

        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.of("id", "ID"));
        lblTotalDenda.setText(nf.format(currentDenda));
        btnProsesKembali.setEnabled(dipilih > 0);
        btnProsesKembali.setText(dipilih > 0 ? "Konfirmasi Pengembalian (" + dipilih + " Buku)" : "Konfirmasi Pengembalian Buku");
    }

    private void resetDetail() {
        selectedPeminjaman = null;
        currentDenda = BigDecimal.ZERO;
        currentDetailList.clear();
        if (detailTableModel != null) detailTableModel.setRowCount(0);
        lblKode.setText("-");
        lblPeminjam.setText("-");
        lblTglTempo.setText("-");
        lblStatusTelat.setText("-");
        lblTotalDenda.setText("Rp 0");
        txtCatatan.setText("");
        btnProsesKembali.setText("Konfirmasi Pengembalian Buku");
        btnProsesKembali.setEnabled(false);
        tableAktif.clearSelection();
    }

    private void cetakBuktiPengembalian(Peminjaman p, Date tglKembali, BigDecimal denda) {
        if (p == null) return;
        String namaPetugas = LayananAutentikasi.getInstance().getCurrentUser() != null ?
                LayananAutentikasi.getInstance().getCurrentUser().getNamaLengkap() : "Petugas Layanan Kemhan";

        String[] headers = {"No", "Judul Koleksi Buku", "Pengarang", "Status Pengembalian"};
        int[] weights = {1, 8, 4, 3};
        List<String[]> rows = new ArrayList<>();
        int no = 1;
        int sisaBelumKembali = 0;
        if (p.getDetailList() != null && !p.getDetailList().isEmpty()) {
            for (DetailPeminjaman dp : p.getDetailList()) {
                String statusItem = dp.isSudahKembali()
                        ? "Diterima Baik" + (dp.getTanggalKembaliRiil() != null ? " (" + dp.getTanggalKembaliRiil() + ")" : "")
                        : "MASIH DIPINJAM (Tanggungan)";
                if (!dp.isSudahKembali()) sisaBelumKembali++;
                rows.add(new String[]{String.valueOf(no++), dp.getJudulBuku(), dp.getPengarangBuku() != null ? dp.getPengarangBuku() : "-", statusItem});
            }
        } else {
            rows.add(new String[]{"1", "Koleksi Buku Perpustakaan Kemhan", "Kemhan RI", "Diterima Baik (Rak)"});
        }

        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.of("id", "ID"));
        String dendaStr = nf.format(denda);
        String statusTrxStr = sisaBelumKembali > 0
                ? "KEMBALI SEBAGIAN (Sisa " + sisaBelumKembali + " buku masih dipinjam — argo denda Rp 2.000/hari tetap berjalan)"
                : "LUNAS / SELESAI (Seluruh buku telah kembali ke rak)";
        String subJudul = "No. Transaksi: " + p.getKodeTransaksi() + "  |  Personel: " + p.getNamaAnggota() + " (NIP/NRP: " + p.getNimAnggota() + ")";
        String summary = "Tgl Pinjam: " + p.getTanggalPinjam() + "  |  Batas Tempo: " + p.getTanggalJatuhTempo() + "  |  Tgl Pengembalian: " + tglKembali +
                         "\nStatus Transaksi: " + statusTrxStr +
                         "\nDenda Dibayar Hari Ini: " + (denda.compareTo(BigDecimal.ZERO) > 0 ? dendaStr + " (LUNAS)" : "Rp 0 (TEPAT WAKTU)") +
                         "\nPetugas Penerima: " + namaPetugas +
                         "\n* Tanda terima sah pengembalian buku kedinasan Perpustakaan Kemhan RI.";

        DialogCetakLaporan dialog = new DialogCetakLaporan(
                SwingUtilities.getWindowAncestor(this),
                "BUKTI RESMI PENGEMBALIAN BUKU & PELUNASAN KEMHAN RI",
                subJudul,
                headers, weights, rows, summary, true
        );
        dialog.setVisible(true);
    }
}
