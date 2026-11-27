package com.perpustakaan.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.print.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * NAMA FILE : DialogCetakLaporan.java
 * FUNGSI    : Jendela pratinjau lembar cetak formal ukuran A4 (Kop Surat Resmi, Tabel, Tanda Tangan, dan Cetak ke Printer/PDF).
 */
public class DialogCetakLaporan extends JDialog implements Printable {

    private final String judulDokumen;
    private final String subJudul;
    private final String[] kolomHeader;
    private final int[] lebarKolom;
    private final List<String[]> barisData;
    private final String ringkasanTotal;
    private final boolean adaTandaTangan;

    private JPanel lembarKertasA4;

    public DialogCetakLaporan(Window parent, String judulDokumen, String subJudul,
                              String[] kolomHeader, int[] lebarKolom, List<String[]> barisData,
                              String ringkasanTotal, boolean adaTandaTangan) {
        super(parent, "Pratinjau Cetak Laporan Formal (A4)", ModalityType.APPLICATION_MODAL);
        this.judulDokumen = judulDokumen;
        this.subJudul = subJudul;
        this.kolomHeader = kolomHeader;
        this.lebarKolom = lebarKolom;
        this.barisData = barisData;
        this.ringkasanTotal = ringkasanTotal;
        this.adaTandaTangan = adaTandaTangan;

        setSize(900, 840);
        setLocationRelativeTo(parent);
        initUI();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(230, 235, 243));

        // Toolbar Atas
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        toolbar.setBackground(new Color(15, 23, 42));
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, UIConstants.GOLD));

        JButton btnPrint = UIConstants.createStyledButton("Cetak Dokumen / Print (Ctrl+P)", UIConstants.PRIMARY_COLOR, Color.WHITE);
        btnPrint.setFont(UIConstants.FONT_BOLD);
        btnPrint.setPreferredSize(new Dimension(240, 36));

        JButton btnTutup = UIConstants.createStyledButton("Tutup Pratinjau", UIConstants.BTN_NEUTRAL, Color.WHITE);
        btnTutup.setPreferredSize(new Dimension(135, 36));

        toolbar.add(btnPrint);
        toolbar.add(btnTutup);
        root.add(toolbar, BorderLayout.NORTH);

        // Kertas A4 Dokumen di Area Scroll
        JPanel backgroundArea = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        backgroundArea.setBackground(new Color(203, 213, 225));

        lembarKertasA4 = new JPanel();
        lembarKertasA4.setLayout(new BoxLayout(lembarKertasA4, BoxLayout.Y_AXIS));
        lembarKertasA4.setBackground(Color.WHITE);
        int extraSummaryH = (ringkasanTotal != null) ? (ringkasanTotal.split("\n").length * 20) : 0;
        lembarKertasA4.setPreferredSize(new Dimension(760, Math.max(980, 320 + (barisData.size() * 28) + extraSummaryH + 180)));
        lembarKertasA4.setBorder(new CompoundBorder(
                new LineBorder(new Color(148, 163, 184), 1),
                new EmptyBorder(32, 36, 32, 36)
        ));

        bangunDokumenKertas();
        backgroundArea.add(lembarKertasA4);

        JScrollPane scrollPane = new JScrollPane(backgroundArea);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        root.add(scrollPane, BorderLayout.CENTER);

        add(root);

        // Action Handlers
        btnPrint.addActionListener(e -> cetakDokumenKePrinter());
        btnTutup.addActionListener(e -> dispose());
    }

    private void bangunDokumenKertas() {
        lembarKertasA4.removeAll();

        // 1. KOP SURAT RESMI KEMHAN RI (Logo Kiri + Teks Tengah, Rapat & Anti-Stretching)
        JPanel kopPanel = new JPanel(new BorderLayout(12, 0));
        kopPanel.setOpaque(false);

        ImageIcon logoKop = UIConstants.loadLogoKemhanIcon(56, 56);
        if (logoKop != null) {
            JLabel lblLogo = new JLabel(logoKop);
            lblLogo.setVerticalAlignment(SwingConstants.CENTER);
            kopPanel.add(lblLogo, BorderLayout.WEST);

            JPanel rightSpacer = new JPanel();
            rightSpacer.setOpaque(false);
            rightSpacer.setPreferredSize(new Dimension(56, 56));
            kopPanel.add(rightSpacer, BorderLayout.EAST);
        }

        JPanel kopTextPanel = new JPanel();
        kopTextPanel.setLayout(new BoxLayout(kopTextPanel, BoxLayout.Y_AXIS));
        kopTextPanel.setOpaque(false);

        final Color INK_DARK = new Color(15, 23, 42);
        final Color INK_MUTED = new Color(51, 65, 85);
        final Color NAVY_DINAS = new Color(15, 36, 74);

        JLabel lblKop0 = new JLabel("KEMENTERIAN PERTAHANAN REPUBLIK INDONESIA", SwingConstants.CENTER);
        lblKop0.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblKop0.setForeground(INK_DARK);
        lblKop0.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblKop1 = new JLabel("PERPUSTAKAAN KEMENTERIAN PERTAHANAN RI", SwingConstants.CENTER);
        lblKop1.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblKop1.setForeground(NAVY_DINAS);
        lblKop1.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblKop2 = new JLabel("Jl. Medan Merdeka Barat No. 13-14, Jakarta Pusat 10110 | Telp: (021) 3829460", SwingConstants.CENTER);
        lblKop2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblKop2.setForeground(INK_MUTED);
        lblKop2.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblKop3 = new JLabel("Laman Resmi: www.kemhan.go.id | Email: perpustakaan@kemhan.go.id", SwingConstants.CENTER);
        lblKop3.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblKop3.setForeground(INK_MUTED);
        lblKop3.setAlignmentX(Component.CENTER_ALIGNMENT);

        kopTextPanel.add(lblKop0);
        kopTextPanel.add(Box.createVerticalStrut(2));
        kopTextPanel.add(lblKop1);
        kopTextPanel.add(Box.createVerticalStrut(2));
        kopTextPanel.add(lblKop2);
        kopTextPanel.add(Box.createVerticalStrut(1));
        kopTextPanel.add(lblKop3);

        kopPanel.add(kopTextPanel, BorderLayout.CENTER);
        kopPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        lembarKertasA4.add(kopPanel);

        // Garis Ganda Pemisah Kop (Hitam Tebal + Emas Dinas)
        lembarKertasA4.add(Box.createVerticalStrut(8));
        JPanel line1 = new JPanel();
        line1.setBackground(INK_DARK);
        line1.setPreferredSize(new Dimension(10, 2));
        line1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        lembarKertasA4.add(line1);
        lembarKertasA4.add(Box.createVerticalStrut(2));

        JPanel line2 = new JPanel();
        line2.setBackground(new Color(184, 134, 28));
        line2.setPreferredSize(new Dimension(10, 1));
        line2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        lembarKertasA4.add(line2);
        lembarKertasA4.add(Box.createVerticalStrut(16));

        // 2. JUDUL DOKUMEN & SUB-JUDUL (Hitam Pekat & Auto-Wrap)
        JLabel lblJudul = new JLabel(judulDokumen, SwingConstants.CENTER);
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblJudul.setForeground(INK_DARK);
        lblJudul.setAlignmentX(Component.CENTER_ALIGNMENT);
        lembarKertasA4.add(lblJudul);

        if (subJudul != null && !subJudul.isEmpty()) {
            lembarKertasA4.add(Box.createVerticalStrut(4));
            String safeSub = subJudul.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            JLabel lblSub = new JLabel("<html><div style='text-align:center; width:540px;'>" + safeSub + "</div></html>", SwingConstants.CENTER);
            lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lblSub.setForeground(INK_MUTED);
            lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);
            lembarKertasA4.add(lblSub);
        }
        lembarKertasA4.add(Box.createVerticalStrut(14));

        // 3. TABEL DATA RESMI (Header Navy + Teks Putih, Baris Zebra Hitam Pekat)
        JPanel tablePanel = new JPanel();
        tablePanel.setLayout(new BoxLayout(tablePanel, BoxLayout.Y_AXIS));
        tablePanel.setOpaque(false);

        // Header Tabel
        JPanel headerRow = new JPanel(new GridBagLayout());
        headerRow.setBackground(NAVY_DINAS);
        headerRow.setBorder(BorderFactory.createLineBorder(NAVY_DINAS, 1));
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(5, 6, 5, 6);

        for (int i = 0; i < kolomHeader.length; i++) {
            gbc.gridx = i;
            gbc.weightx = (lebarKolom != null && i < lebarKolom.length) ? lebarKolom[i] : 1.0;
            JLabel th = new JLabel(kolomHeader[i]);
            th.setFont(new Font("Segoe UI", Font.BOLD, 10));
            th.setForeground(Color.WHITE);
            if (i == 0 || kolomHeader[i].equalsIgnoreCase("Rak") || kolomHeader[i].equalsIgnoreCase("Stok") || kolomHeader[i].equalsIgnoreCase("Status")) {
                th.setHorizontalAlignment(SwingConstants.CENTER);
            } else if (kolomHeader[i].toLowerCase().contains("denda")) {
                th.setHorizontalAlignment(SwingConstants.RIGHT);
            }
            headerRow.add(th, gbc);
        }
        tablePanel.add(headerRow);

        // Baris Data Tabel
        for (int r = 0; r < barisData.size(); r++) {
            String[] rowVals = barisData.get(r);
            JPanel rowPanel = new JPanel(new GridBagLayout());
            rowPanel.setBackground(r % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            rowPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
            rowPanel.setBorder(BorderFactory.createMatteBorder(0, 1, 1, 1, new Color(203, 213, 225)));

            for (int c = 0; c < rowVals.length; c++) {
                gbc.gridx = c;
                gbc.weightx = (lebarKolom != null && c < lebarKolom.length) ? lebarKolom[c] : 1.0;
                JLabel td = new JLabel(rowVals[c] != null ? rowVals[c] : "-");
                td.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                td.setForeground(INK_DARK);
                if (c == 0 || (kolomHeader.length > c && (kolomHeader[c].equalsIgnoreCase("Rak") || kolomHeader[c].equalsIgnoreCase("Stok") || kolomHeader[c].equalsIgnoreCase("Status")))) {
                    td.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (kolomHeader.length > c && kolomHeader[c].toLowerCase().contains("denda")) {
                    td.setHorizontalAlignment(SwingConstants.RIGHT);
                }
                rowPanel.add(td, gbc);
            }
            tablePanel.add(rowPanel);
        }

        tablePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30 + (barisData.size() * 26)));
        lembarKertasA4.add(tablePanel);

        // 4. RINGKASAN TOTAL (Multi-baris Auto-Wrap, Anti-Potong)
        if (ringkasanTotal != null && !ringkasanTotal.isEmpty()) {
            lembarKertasA4.add(Box.createVerticalStrut(12));
            JPanel summaryPanel = new JPanel(new BorderLayout());
            summaryPanel.setBackground(new Color(241, 245, 249));
            summaryPanel.setBorder(new CompoundBorder(
                    new LineBorder(new Color(148, 163, 184), 1),
                    new EmptyBorder(8, 12, 8, 12)
            ));

            JTextArea txtSum = new JTextArea(ringkasanTotal);
            txtSum.setFont(new Font("Segoe UI", Font.BOLD, 10));
            txtSum.setForeground(INK_DARK);
            txtSum.setOpaque(false);
            txtSum.setEditable(false);
            txtSum.setFocusable(false);
            txtSum.setLineWrap(true);
            txtSum.setWrapStyleWord(true);
            txtSum.setBorder(BorderFactory.createEmptyBorder());
            summaryPanel.add(txtSum, BorderLayout.CENTER);
            int lineCount = Math.max(1, ringkasanTotal.split("\n").length + 1);
            summaryPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(36, lineCount * 22)));
            lembarKertasA4.add(summaryPanel);
        }

        // Spacer fleksibel: Menyerap seluruh sisa ruang vertikal kertas
        lembarKertasA4.add(Box.createVerticalGlue());
        lembarKertasA4.add(Box.createVerticalStrut(20));

        // 5. TANDA TANGAN FORMAL (Hitam Pekat Tajam)
        if (adaTandaTangan) {
            JPanel ttdContainer = new JPanel(new BorderLayout());
            ttdContainer.setOpaque(false);
            ttdContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

            SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy", Locale.of("id", "ID"));
            String tglCetak = sdf.format(new Date());

            // Tanda Tangan Kiri: Petugas Perpustakaan
            JPanel ttdKiri = new JPanel();
            ttdKiri.setLayout(new BoxLayout(ttdKiri, BoxLayout.Y_AXIS));
            ttdKiri.setOpaque(false);
            ttdKiri.setPreferredSize(new Dimension(260, 120));

            JLabel lblPetugas = new JLabel("Petugas Perpustakaan,", SwingConstants.CENTER);
            lblPetugas.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblPetugas.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblPetugas.setForeground(INK_DARK);
            lblPetugas.setBorder(new EmptyBorder(0, 6, 0, 6));

            JLabel lblGarisKiri = new JLabel("______________________", SwingConstants.CENTER);
            lblGarisKiri.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblGarisKiri.setForeground(INK_DARK);

            JLabel lblNamaKiri = new JLabel("( Staf Pelayanan )", SwingConstants.CENTER);
            lblNamaKiri.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblNamaKiri.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblNamaKiri.setForeground(INK_DARK);
            lblNamaKiri.setBorder(new EmptyBorder(0, 6, 0, 6));

            ttdKiri.add(Box.createVerticalStrut(16));
            ttdKiri.add(lblPetugas);
            ttdKiri.add(Box.createVerticalStrut(42));
            ttdKiri.add(lblGarisKiri);
            ttdKiri.add(Box.createVerticalStrut(4));
            ttdKiri.add(lblNamaKiri);

            // Tanda Tangan Kanan: Kepala Perpustakaan
            JPanel ttdKanan = new JPanel();
            ttdKanan.setLayout(new BoxLayout(ttdKanan, BoxLayout.Y_AXIS));
            ttdKanan.setOpaque(false);
            ttdKanan.setPreferredSize(new Dimension(260, 115));

            JLabel lblTgl = new JLabel("Jakarta, " + tglCetak, SwingConstants.CENTER);
            lblTgl.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblTgl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblTgl.setForeground(INK_DARK);

            JLabel lblKepala = new JLabel("Mengetahui, Kepala Perpustakaan Kemhan RI", SwingConstants.CENTER);
            lblKepala.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblKepala.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblKepala.setForeground(INK_DARK);

            JLabel lblGarisKanan = new JLabel("<html><u>Kolonel Inf. Dr. Suryanto, M.Si.</u></html>", SwingConstants.CENTER);
            lblGarisKanan.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblGarisKanan.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblGarisKanan.setForeground(INK_DARK);

            JLabel lblNip = new JLabel("NIP. 19750812 200003 1 001", SwingConstants.CENTER);
            lblNip.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblNip.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            lblNip.setForeground(INK_MUTED);

            ttdKanan.add(lblTgl);
            ttdKanan.add(Box.createVerticalStrut(2));
            ttdKanan.add(lblKepala);
            ttdKanan.add(Box.createVerticalStrut(38));
            ttdKanan.add(lblGarisKanan);
            ttdKanan.add(Box.createVerticalStrut(4));
            ttdKanan.add(lblNip);

            ttdContainer.add(ttdKiri, BorderLayout.WEST);
            ttdContainer.add(ttdKanan, BorderLayout.EAST);
            lembarKertasA4.add(ttdContainer);
        }
    }

    private void cetakDokumenKePrinter() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(this);

        boolean ok = job.printDialog();
        if (ok) {
            try {
                job.print();
                JOptionPane.showMessageDialog(this, "Perintah cetak berhasil dikirim ke printer/PDF!", "Cetak Sukses", JOptionPane.INFORMATION_MESSAGE);
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak: " + ex.getMessage(), "Kesalahan Pencetakan", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public int print(Graphics g, PageFormat pf, int pageIndex) throws PrinterException {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }

        Graphics2D g2d = (Graphics2D) g;
        g2d.translate(pf.getImageableX(), pf.getImageableY());

        // Skala agar pas di batas cetak halaman A4
        double panelWidth = lembarKertasA4.getWidth();
        double panelHeight = lembarKertasA4.getHeight();
        double pageWidth = pf.getImageableWidth();
        double pageHeight = pf.getImageableHeight();

        double scaleX = pageWidth / panelWidth;
        double scaleY = pageHeight / panelHeight;
        double scale = Math.min(scaleX, scaleY);

        g2d.scale(scale, scale);
        lembarKertasA4.printAll(g2d);

        return PAGE_EXISTS;
    }
}
