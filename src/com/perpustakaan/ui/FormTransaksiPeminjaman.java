package com.perpustakaan.ui;

import com.perpustakaan.dao.AnggotaDAO;
import com.perpustakaan.dao.BukuDAO;
import com.perpustakaan.model.Anggota;
import com.perpustakaan.model.Buku;
import com.perpustakaan.model.Peminjaman;
import com.perpustakaan.service.LayananAutentikasi;
import com.perpustakaan.service.LayananSirkulasi;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * NAMA FILE : FormTransaksiPeminjaman.java
 * FUNGSI    : Tampilan pemrosesan transaksi peminjaman buku, pencarian cepat anggota & buku (lookup dialog), serta cetak struk bukti pinjam.
 */
public class FormTransaksiPeminjaman extends JPanel {
    private final LayananSirkulasi layananSirkulasi = new LayananSirkulasi();
    private final AnggotaDAO anggotaDAO = new AnggotaDAO();
    private final BukuDAO bukuDAO = new BukuDAO();

    private JComboBox<Anggota> cbAnggota;
    private JComboBox<Buku> cbBuku;
    private JSpinner spDurasi;
    private JLabel lblTglPinjam;
    private JLabel lblTglTempo;
    private JTextArea txtCatatan;

    private JTable tblKeranjang;
    private DefaultTableModel tableModel;
    private final List<Buku> keranjangBuku = new ArrayList<>();

    public FormTransaksiPeminjaman() {
        setLayout(new BorderLayout(15, 15));
        setBackground(UIConstants.BG_LIGHT);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initUI();
        loadDropdownData();
    }

    private void initUI() {
        // Top Header
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        JLabel lblTitle = new JLabel("Sirkulasi: Transaksi Peminjaman Buku");
        lblTitle.setFont(UIConstants.FONT_TITLE);
        topPanel.add(lblTitle, BorderLayout.WEST);

        JButton btnReload = UIConstants.createStyledButton("Segarkan Data", UIConstants.PRIMARY_COLOR, Color.WHITE);
        btnReload.addActionListener(e -> loadDropdownData());
        topPanel.add(btnReload, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Center Content Split
        JPanel contentPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        contentPanel.setOpaque(false);

        // Left: Form Peminjaman (Rata Atas, Anti-Potong, Tombol Cari Selalu Terlihat)
        JPanel formCard = new JPanel(new BorderLayout(0, 12));
        formCard.setBackground(UIConstants.CARD_BG);
        formCard.setBorder(UIConstants.createCardBorder());

        JLabel lblFormTitle = new JLabel("Form Data Peminjaman");
        lblFormTitle.setFont(UIConstants.FONT_HEADER);
        lblFormTitle.setForeground(UIConstants.TEXT_PRIMARY);
        formCard.add(lblFormTitle, BorderLayout.NORTH);

        JPanel formBody = new JPanel();
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));
        formBody.setOpaque(false);

        // 1. Pilih Personel Kemhan
        JLabel lblAnggota = new JLabel("1. Personel Peminjam (NIP / Nama / Satker)");
        lblAnggota.setFont(UIConstants.FONT_BOLD);
        lblAnggota.setForeground(UIConstants.GOLD);
        lblAnggota.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel panelPilihAnggota = new JPanel(new BorderLayout(8, 0));
        panelPilihAnggota.setOpaque(false);
        panelPilihAnggota.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        panelPilihAnggota.setAlignmentX(Component.LEFT_ALIGNMENT);

        cbAnggota = new JComboBox<>();
        cbAnggota.setPreferredSize(new Dimension(10, 34));
        cbAnggota.setMinimumSize(new Dimension(10, 34));
        JButton btnCariAnggota = UIConstants.createStyledButton("Cari Personel", UIConstants.PRIMARY_COLOR, Color.WHITE);
        btnCariAnggota.setPreferredSize(new Dimension(125, 34));
        panelPilihAnggota.add(cbAnggota, BorderLayout.CENTER);
        panelPilihAnggota.add(btnCariAnggota, BorderLayout.EAST);

        // 2. Pilih Buku + Tambah
        JLabel lblBuku = new JLabel("2. Pilih Koleksi Buku (Maksimal 3 Buku Aktif)");
        lblBuku.setFont(UIConstants.FONT_BOLD);
        lblBuku.setForeground(UIConstants.GOLD);
        lblBuku.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel panelPilihBuku = new JPanel(new BorderLayout(8, 0));
        panelPilihBuku.setOpaque(false);
        panelPilihBuku.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        panelPilihBuku.setAlignmentX(Component.LEFT_ALIGNMENT);

        cbBuku = new JComboBox<>();
        cbBuku.setPreferredSize(new Dimension(10, 34));
        cbBuku.setMinimumSize(new Dimension(10, 34));
        JButton btnCariBuku = UIConstants.createStyledButton("Cari Buku", UIConstants.ACCENT_ORANGE, Color.WHITE);
        btnCariBuku.setPreferredSize(new Dimension(125, 34));
        panelPilihBuku.add(cbBuku, BorderLayout.CENTER);
        panelPilihBuku.add(btnCariBuku, BorderLayout.EAST);

        JButton btnTambahBuku = UIConstants.createStyledButton("+ Tambahkan Buku Terpilih ke Daftar Pinjam", UIConstants.PRIMARY_DARK, Color.WHITE);
        btnTambahBuku.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnTambahBuku.setPreferredSize(new Dimension(200, 36));
        btnTambahBuku.setAlignmentX(Component.LEFT_ALIGNMENT);

        // 3. Durasi, Tanggal Pinjam, & Jatuh Tempo (1 Baris 3 Kolom Ringkas)
        JPanel metaGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        metaGrid.setOpaque(false);
        metaGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        metaGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel colDurasi = new JPanel(new BorderLayout(0, 4));
        colDurasi.setOpaque(false);
        JLabel lblDurasi = new JLabel("Durasi (Hari)");
        lblDurasi.setFont(UIConstants.FONT_SMALL);
        lblDurasi.setForeground(UIConstants.TEXT_MUTED);
        spDurasi = new JSpinner(new SpinnerNumberModel(7, 1, 30, 1));
        spDurasi.setPreferredSize(new Dimension(80, 32));
        spDurasi.addChangeListener(e -> updateTanggalTempo());
        colDurasi.add(lblDurasi, BorderLayout.NORTH);
        colDurasi.add(spDurasi, BorderLayout.CENTER);

        JPanel colPinjam = new JPanel(new BorderLayout(0, 4));
        colPinjam.setOpaque(false);
        JLabel lblPinjamCap = new JLabel("Tanggal Pinjam");
        lblPinjamCap.setFont(UIConstants.FONT_SMALL);
        lblPinjamCap.setForeground(UIConstants.TEXT_MUTED);
        lblTglPinjam = new JLabel(LocalDate.now().toString());
        lblTglPinjam.setFont(UIConstants.FONT_BOLD);
        lblTglPinjam.setForeground(UIConstants.TEXT_PRIMARY);
        colPinjam.add(lblPinjamCap, BorderLayout.NORTH);
        colPinjam.add(lblTglPinjam, BorderLayout.CENTER);

        JPanel colTempo = new JPanel(new BorderLayout(0, 4));
        colTempo.setOpaque(false);
        JLabel lblTempoCap = new JLabel("Jatuh Tempo");
        lblTempoCap.setFont(UIConstants.FONT_SMALL);
        lblTempoCap.setForeground(UIConstants.TEXT_MUTED);
        lblTglTempo = new JLabel(LocalDate.now().plusDays(7).toString());
        lblTglTempo.setFont(UIConstants.FONT_BOLD);
        lblTglTempo.setForeground(UIConstants.TEXT_AMBER);
        colTempo.add(lblTempoCap, BorderLayout.NORTH);
        colTempo.add(lblTglTempo, BorderLayout.CENTER);

        metaGrid.add(colDurasi);
        metaGrid.add(colPinjam);
        metaGrid.add(colTempo);

        // 4. Catatan
        JLabel lblCatatan = new JLabel("Catatan Petugas (Opsional)");
        lblCatatan.setFont(UIConstants.FONT_BOLD);
        lblCatatan.setForeground(UIConstants.TEXT_MUTED);
        lblCatatan.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtCatatan = new JTextArea(4, 15);
        txtCatatan.setLineWrap(true);
        txtCatatan.setWrapStyleWord(true);
        txtCatatan.setBorder(BorderFactory.createLineBorder(UIConstants.BORDER_COLOR));
        JScrollPane catatanScroll = new JScrollPane(txtCatatan);
        catatanScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        catatanScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        formBody.add(lblAnggota);
        formBody.add(Box.createVerticalStrut(6));
        formBody.add(panelPilihAnggota);
        formBody.add(Box.createVerticalStrut(16));
        formBody.add(lblBuku);
        formBody.add(Box.createVerticalStrut(6));
        formBody.add(panelPilihBuku);
        formBody.add(Box.createVerticalStrut(8));
        formBody.add(btnTambahBuku);
        formBody.add(Box.createVerticalStrut(18));
        formBody.add(metaGrid);
        formBody.add(Box.createVerticalStrut(16));
        formBody.add(lblCatatan);
        formBody.add(Box.createVerticalStrut(6));
        formBody.add(catatanScroll);
        formBody.add(Box.createVerticalGlue());

        formCard.add(formBody, BorderLayout.CENTER);
        contentPanel.add(formCard);

        // Right: Daftar Buku yang akan dipinjam (Keranjang)
        JPanel cartCard = new JPanel(new BorderLayout(0, 10));
        cartCard.setBackground(UIConstants.CARD_BG);
        cartCard.setBorder(UIConstants.createCardBorder());

        JPanel cartHeader = new JPanel(new BorderLayout());
        cartHeader.setOpaque(false);
        JLabel lblCartTitle = new JLabel("Daftar Buku yang Dipinjam (Maks 3 Buku)");
        lblCartTitle.setFont(UIConstants.FONT_HEADER);
        JButton btnHapusBuku = UIConstants.createStyledButton("Hapus Pilihan", UIConstants.ACCENT_RED, Color.WHITE);
        cartHeader.add(lblCartTitle, BorderLayout.WEST);
        cartHeader.add(btnHapusBuku, BorderLayout.EAST);
        cartCard.add(cartHeader, BorderLayout.NORTH);

        String[] columns = {"ID Buku", "Judul Buku", "Pengarang"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblKeranjang = new JTable(tableModel);
        tblKeranjang.setRowHeight(30);
        tblKeranjang.setFont(UIConstants.FONT_REGULAR);
        tblKeranjang.getTableHeader().setFont(UIConstants.FONT_BOLD);
        tblKeranjang.getTableHeader().setBackground(UIConstants.TABLE_HEADER_BG);
        tblKeranjang.getTableHeader().setForeground(UIConstants.TEXT_PRIMARY);
        tblKeranjang.getColumnModel().getColumn(0).setMaxWidth(70);
        cartCard.add(new JScrollPane(tblKeranjang), BorderLayout.CENTER);

        // Bottom Action Button
        JPanel cartBottom = new JPanel(new BorderLayout());
        cartBottom.setOpaque(false);
        JButton btnSimpanPeminjaman = UIConstants.createStyledButton("Simpan Transaksi Peminjaman", UIConstants.ACCENT_GREEN, Color.WHITE);
        btnSimpanPeminjaman.setFont(UIConstants.FONT_HEADER);
        btnSimpanPeminjaman.setPreferredSize(new Dimension(200, 42));
        cartBottom.add(btnSimpanPeminjaman, BorderLayout.CENTER);
        cartCard.add(cartBottom, BorderLayout.SOUTH);

        contentPanel.add(cartCard);
        add(contentPanel, BorderLayout.CENTER);

        // ================= ACTION LISTENERS =================

        // 1. Tombol Cari Anggota
        btnCariAnggota.addActionListener(e -> {
            DialogPilihAnggota dialog = new DialogPilihAnggota(SwingUtilities.getWindowAncestor(this));
            dialog.setVisible(true);
            Anggota terpilih = dialog.getSelectedAnggota();
            if (terpilih != null) {
                pilihAnggotaDiCombo(terpilih);
            }
        });

        // 2. Tombol Cari Buku
        btnCariBuku.addActionListener(e -> {
            DialogPilihBuku dialog = new DialogPilihBuku(SwingUtilities.getWindowAncestor(this));
            dialog.setVisible(true);
            Buku terpilih = dialog.getSelectedBuku();
            if (terpilih != null) {
                pilihBukuDiCombo(terpilih);
                tambahBukuKeKeranjang(terpilih);
            }
        });

        // 3. Tombol Tambah Buku Manual dari Dropdown
        btnTambahBuku.addActionListener(e -> {
            Buku selectedBuku = (Buku) cbBuku.getSelectedItem();
            tambahBukuKeKeranjang(selectedBuku);
        });

        // 4. Tombol Hapus Buku dari Keranjang
        btnHapusBuku.addActionListener(e -> {
            int row = tblKeranjang.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Pilih baris buku di daftar yang ingin dihapus!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            keranjangBuku.remove(row);
            refreshKeranjangTable();
        });

        // 5. Tombol Simpan Transaksi Peminjaman
        btnSimpanPeminjaman.addActionListener(e -> {
            Anggota anggota = (Anggota) cbAnggota.getSelectedItem();
            if (anggota == null) {
                JOptionPane.showMessageDialog(this, "Pilih anggota peminjam terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (keranjangBuku.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Daftar buku yang dipinjam masih kosong!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int durasi = (int) spDurasi.getValue();
            String catatan = txtCatatan.getText().trim();
            List<Integer> bukuIds = new ArrayList<>();
            List<Buku> bukuDipinjamSalinan = new ArrayList<>(keranjangBuku);
            for (Buku b : keranjangBuku) {
                bukuIds.add(b.getId());
            }

            try {
                Peminjaman p = layananSirkulasi.buatPeminjaman(anggota.getId(), bukuIds, durasi, catatan);
                
                int tanyaCetak = JOptionPane.showConfirmDialog(this,
                        "Transaksi Peminjaman Berhasil Disimpan!\n\n" +
                        "Kode Transaksi : " + p.getKodeTransaksi() + "\n" +
                        "Peminjam       : " + anggota.getNama() + " (NIP/NRP: " + anggota.getNim() + ")\n" +
                        "Satker         : " + anggota.getJurusan() + "\n" +
                        "Jumlah Buku    : " + bukuIds.size() + " buku\n" +
                        "Jatuh Tempo    : " + p.getTanggalJatuhTempo() + "\n\n" +
                        "Apakah Anda ingin langsung mencetak Bukti Peminjaman (Struk) sekarang?\n" +
                        "(Dapat dicetak fisik atau disimpan ke PDF untuk diberikan ke peminjam)",
                        "Transaksi Sukses - Cetak Bukti?", JOptionPane.YES_NO_OPTION);

                if (tanyaCetak == JOptionPane.YES_OPTION) {
                    cetakBuktiPeminjaman(p, anggota, bukuDipinjamSalinan);
                }

                // Reset Form
                keranjangBuku.clear();
                refreshKeranjangTable();
                txtCatatan.setText("");
                loadDropdownData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal memproses peminjaman:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void pilihAnggotaDiCombo(Anggota terpilih) {
        if (terpilih == null) return;
        for (int i = 0; i < cbAnggota.getItemCount(); i++) {
            Anggota a = cbAnggota.getItemAt(i);
            if (a.getId() == terpilih.getId()) {
                cbAnggota.setSelectedIndex(i);
                return;
            }
        }
        cbAnggota.addItem(terpilih);
        cbAnggota.setSelectedItem(terpilih);
    }

    private void pilihBukuDiCombo(Buku terpilih) {
        if (terpilih == null) return;
        for (int i = 0; i < cbBuku.getItemCount(); i++) {
            Buku b = cbBuku.getItemAt(i);
            if (b.getId() == terpilih.getId()) {
                cbBuku.setSelectedIndex(i);
                return;
            }
        }
        cbBuku.addItem(terpilih);
        cbBuku.setSelectedItem(terpilih);
    }

    private boolean tambahBukuKeKeranjang(Buku selectedBuku) {
        if (selectedBuku == null) {
            JOptionPane.showMessageDialog(this, "Pilih buku terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (keranjangBuku.size() >= LayananSirkulasi.MAX_BUKU_PINJAM) {
            JOptionPane.showMessageDialog(this, "Maksimal peminjaman sekaligus adalah " + LayananSirkulasi.MAX_BUKU_PINJAM + " buku!", "Batas Maksimal", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        for (Buku b : keranjangBuku) {
            if (b.getId() == selectedBuku.getId()) {
                JOptionPane.showMessageDialog(this, "Buku '" + b.getJudul() + "' sudah ada di dalam daftar pinjam!", "Duplikasi", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        }
        keranjangBuku.add(selectedBuku);
        refreshKeranjangTable();
        return true;
    }

    private void cetakBuktiPeminjaman(Peminjaman p, Anggota anggota, List<Buku> bukuList) {
        String namaPetugas = LayananAutentikasi.getInstance().getCurrentUser() != null ?
                LayananAutentikasi.getInstance().getCurrentUser().getNamaLengkap() : "Petugas";

        String[] headers = {"No", "Judul Buku", "Pengarang"};
        int[] weights = {1, 9, 5};
        List<String[]> rows = new ArrayList<>();
        int no = 1;
        for (Buku b : bukuList) {
            rows.add(new String[]{String.valueOf(no++), b.getJudul(), b.getPengarang()});
        }

        String subJudul = "No. Transaksi: " + p.getKodeTransaksi() + "  |  Peminjam: " + anggota.getNama() + " (NIP/NRP: " + anggota.getNim() + " - " + anggota.getJurusan() + ")";
        String summary = "Tgl Pinjam: " + p.getTanggalPinjam() + "  |  Batas Jatuh Tempo: " + p.getTanggalJatuhTempo() + "  |  Petugas Layanan: " + namaPetugas +
                         "\n* Tanda terima sah peminjaman buku kedinasan Perpustakaan Kemhan RI. Harap simpan bukti ini dan kembalikan tepat waktu.\n* Ketentuan: Denda keterlambatan Rp 2.000 / hari / buku.";

        DialogCetakLaporan dialog = new DialogCetakLaporan(
                SwingUtilities.getWindowAncestor(this),
                "BUKTI RESMI PEMINJAMAN BUKU PERPUSTAKAAN KEMHAN RI",
                subJudul,
                headers, weights, rows, summary, true
        );
        dialog.setVisible(true);
    }

    private void updateTanggalTempo() {
        int durasi = (int) spDurasi.getValue();
        lblTglTempo.setText(LocalDate.now().plusDays(durasi).toString());
    }

    private void refreshKeranjangTable() {
        tableModel.setRowCount(0);
        for (Buku b : keranjangBuku) {
            tableModel.addRow(new Object[]{b.getId(), b.getJudul(), b.getPengarang()});
        }
    }

    public void loadDropdownData() {
        try {
            // Load Anggota Aktif
            List<Anggota> anggotaList = anggotaDAO.getAktifOnly();
            cbAnggota.removeAllItems();
            for (Anggota a : anggotaList) {
                cbAnggota.addItem(a);
            }

            // Load Buku yang stoknya > 0
            List<Buku> bukuList = bukuDAO.getAll();
            cbBuku.removeAllItems();
            for (Buku b : bukuList) {
                if (b.getStokTersedia() > 0) {
                    cbBuku.addItem(b);
                }
            }
        } catch (Exception ex) {
            System.err.println("Gagal memuat dropdown: " + ex.getMessage());
        }
    }
}
