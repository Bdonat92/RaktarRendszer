package EmailKezeles;

import com.sun.mail.imap.IMAPFolder;
import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.LocalAiApiServer;
import FoSzal.MunkaValasztoDialog;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.activation.DataHandler;
import javax.mail.Address;
import javax.mail.Authenticator;
import javax.mail.BodyPart;
import javax.mail.FetchProfile;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.FolderClosedException;
import javax.mail.MessagingException;
import javax.mail.Message;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.StoreClosedException;
import javax.mail.Transport;
import javax.mail.util.ByteArrayDataSource;
import javax.mail.event.MessageCountAdapter;
import javax.mail.event.MessageCountEvent;
import javax.mail.internet.ContentType;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JEditorPane;
import javax.swing.ImageIcon;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.TableColumn;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JList;
import javax.swing.DefaultListModel;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JWindow;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.HyperlinkEvent;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.CardLayout;
import ui.theme.AppTheme;
import javax.mail.UIDFolder;

/**
 * Bejövő levelek listája, munkához rendelés, mellékletek másolása, válasz (SMTP).
 * Beállítások: {@code beallitasok} tábla ({@code email_*} kulcsok).
 */
public class EmailKezelo extends JInternalFrame {

    private static final Logger logger = Logger.getLogger(EmailKezelo.class.getName());
    private static final int EMAIL_SYNC_WINDOW = 800;
    /** Egy IMAP FETCH-csomag mérete — kisebb batch kevesebb Lost folder-t okoz. */
    private static final int IMAP_SYNC_BATCH = 25;
    /** Mappa-szintű újrapróbálások száma kapcsolat megszakadásakor. */
    private static final int IMAP_SYNC_MAX_RETRY = 5;
    private static final long IMAP_SYNC_RETRY_SLEEP_MS = 900L;
    /** Ennyi batch után NOOP keepalive (1 = minden batch után). */
    private static final int IMAP_NOOP_EVERY_BATCHES = 1;

    /** Folytatható IMAP mappa-szinkron állapot (újracsatlakozás után resume). */
    private static final class ImapSyncProgress {
        final Set<String> szerverUidok = new LinkedHashSet<>();
        long minUid = Long.MAX_VALUE;
        int total = -1;
        int fromMsg = 1;
        int nextStart = -1;
        boolean finished;
    }

    public static final class IdleWatchHandle {
        private volatile boolean running = true;
        private volatile Thread worker;
        private volatile Store store;
        private volatile Folder folder;

        private void attach(Thread worker) {
            this.worker = worker;
        }

        private boolean running() {
            return running;
        }

        private void bind(Store store, Folder folder) {
            this.store = store;
            this.folder = folder;
        }

        private void clearConnection(Store store, Folder folder) {
            if (this.folder == folder) {
                this.folder = null;
            }
            if (this.store == store) {
                this.store = null;
            }
        }

        private void closeQuietly() {
            Folder localFolder = folder;
            folder = null;
            if (localFolder != null) {
                try {
                    if (localFolder.isOpen()) {
                        localFolder.close(false);
                    }
                } catch (Exception ignored) {
                }
            }
            Store localStore = store;
            store = null;
            if (localStore != null) {
                try {
                    if (localStore.isConnected()) {
                        localStore.close();
                    }
                } catch (Exception ignored) {
                }
            }
        }

        public void stop() {
            running = false;
            closeQuietly();
            Thread localWorker = worker;
            if (localWorker != null) {
                localWorker.interrupt();
            }
        }
    }

    /** Jobb alsó, gomb nélküli értesítés — ugyanaz a stílus, mint az „új levél” toaszt. */
    private enum EmailErtesitesTipus {
        INFO(AppTheme.ACCENT, AppTheme.ACCENT),
        SIKER(new Color(22, 163, 74), new Color(21, 128, 61)),
        HIBA(new Color(185, 28, 28), new Color(153, 27, 27)),
        FIGYELMEZTETES(new Color(180, 83, 9), new Color(146, 64, 14));

        final Color szegely;
        final Color cimSzin;

        EmailErtesitesTipus(Color szegely, Color cimSzin) {
            this.szegely = szegely;
            this.cimSzin = cimSzin;
        }
    }

    private final KezeloFelulet fo;

    /** {@code true}: bejövő lista; {@code false}: elküldött. */
    private boolean nezetBejovo = true;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"id", "Dátum", "Feladó", "Tárgy", "Munka"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(tableModel);
    private final List<RowRef> sorok = new ArrayList<>();

    private final JTextField metaFelado = new JTextField();
    private final JTextField metaDatum = new JTextField();
    private final JTextField metaTargy = new JTextField();
    /** CSSBox/SwingBox előnézet; null, ha a konstruktor elhasalt. */
    private final EmailHtmlPreviewPane levelTorzsCssbox = createCssboxPane();
    /** Klasszikus JEditorPane fallback (üres / hibás CSSBox render esetén). */
    private final JEditorPane levelTorzsFallback = new JEditorPane();
    private final CardLayout levelTorzsKartya = new CardLayout();
    private final JPanel levelTorzsPanel = new JPanel(levelTorzsKartya);
    private static final String TORZS_CARD_CSSBOX = "cssbox";
    private static final String TORZS_CARD_FALLBACK = "fallback";
    /** Megakadályozza, hogy egy korábbi aszinkron CSSBox-betöltés felülírja az új előnézetet. */
    private int levelTorzsRenderAzonosito;
    private final JPanel mellekletPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final List<File> mellekletTempFajlok = new ArrayList<>();
    private final JLabel kivalasBtn = new JLabel();
    private final JLabel bezarBtn = new JLabel();
    private Border eredetiBorder = null;

    /** IMAP szinkron + lista frissítés (3 percenként), új levél toast. */
    private Timer emailPollTimer;

    private static final class RowRef {
        final int dbId;
        final String folder;
        final String uid;
        boolean seen;
        /** Ha a levélhez tartozik munka, a válaszban gyors fájlválasztás. */
        final Integer munkaId;

        RowRef(int dbId, String folder, String uid, boolean seen, Integer munkaId) {
            this.dbId = dbId;
            this.folder = folder;
            this.uid = uid;
            this.seen = seen;
            this.munkaId = munkaId;
        }
    }

    /** Válasz előkészítéshez IMAP-ból (SMTP küldés előtt). */
    private static final class PrepReply {
        final InternetAddress[] cimzettek;
        final String targy;
        final Integer munkaId;
        /** SMTP válasz láncolás — eredeti levél Message-ID és References fejléce. */
        final String eredetiMessageIdFejlec;
        final String eredetiReferencesFejlec;
        final String eredetiFelado;
        final String eredetiTargy;
        final String eredetiTorzs;

        PrepReply(InternetAddress[] cimzettek, String targy, Integer munkaId,
                String eredetiMessageIdFejlec, String eredetiReferencesFejlec,
                String eredetiFelado, String eredetiTargy, String eredetiTorzs) {
            this.cimzettek = cimzettek;
            this.targy = targy;
            this.munkaId = munkaId;
            this.eredetiMessageIdFejlec = eredetiMessageIdFejlec;
            this.eredetiReferencesFejlec = eredetiReferencesFejlec;
            this.eredetiFelado = eredetiFelado;
            this.eredetiTargy = eredetiTargy;
            this.eredetiTorzs = eredetiTorzs;
        }
    }

    public EmailKezelo(KezeloFelulet fo) {
        super("E-mailek kezelése", true, true, true, true);
        this.fo = fo;
        setSize(1040, 700);
        setLocation(40, 40);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JButton btnBeallitas = new JButton("Beállítások");
        JButton btnFrissit = new JButton("Szinkron");
        JButton btnOlvasott = new JButton("Olvasott");
        JButton btnOlvasatlan = new JButton("Olvasatlan");
        JButton btnOsszesOlvasott = new JButton("Összes olvasott");
        JButton btnMunka = new JButton("Munkához rendelés…");
        JButton btnMelleklet = new JButton("Mellékletek…");
        JButton btnValasz = new JButton("Válasz…");
        JButton btnTorol = new JButton("Törlés…");

        btnBeallitas.addActionListener(e -> beallitasokAblak());
        btnFrissit.addActionListener(e -> imapSzinkron(true));
        btnOlvasott.addActionListener(e -> emailAllapotJeloles(true));
        btnOlvasatlan.addActionListener(e -> emailAllapotJeloles(false));
        btnOsszesOlvasott.addActionListener(e -> osszesOlvasottJeloles());
        btnMunka.addActionListener(e -> munkahozRendeles());
        btnMelleklet.addActionListener(e -> mellekletekMentese());
        btnValasz.addActionListener(e -> valaszAblak());
        btnTorol.addActionListener(e -> emailTorles());

        beallitToolbarIkon(btnBeallitas, "/Kepek/Application.png", "Levelezési beállítások");
        beallitToolbarIkon(btnFrissit, "/Kepek/Database.png", "IMAP szinkron indítása");
        beallitToolbarIkon(btnOlvasott, "/Kepek/Clipboard.png", "A kijelölt levél olvasottnak jelölése");
        beallitToolbarIkon(btnOlvasatlan, "/Kepek/find.png", "A kijelölt levél olvasatlannak jelölése");
        beallitToolbarIkon(btnOsszesOlvasott, "/Kepek/Clipboard.png", "Az összes bejövő levél olvasottnak jelölése");
        beallitToolbarIkon(btnMunka, "/Kepek/munkak.png", "Kijelölt levél munkához rendelése");
        beallitToolbarIkon(btnMelleklet, "/Kepek/Menu/page_2_copy.png", "Mellékletek mentése");
        beallitToolbarIkon(btnValasz, "/Kepek/Modify.png", "Válasz írása");
        beallitToolbarIkon(btnTorol, "/Kepek/torol.png", "Kijelölt e-mail törlése");

        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        tb.setBackground(AppTheme.BG_MENU);
        tb.add(btnBeallitas);
        tb.add(btnFrissit);
        tb.addSeparator();
        tb.add(btnOlvasott);
        tb.add(btnOlvasatlan);
        tb.add(btnOsszesOlvasott);
        tb.addSeparator();
        tb.add(btnMunka);
        tb.add(btnMelleklet);
        tb.add(btnValasz);
        tb.add(btnTorol);
        tb.add(Box.createHorizontalGlue());

        kivalasBtn.setIcon(new ImageIcon(getClass().getResource("/Kepek/kival.png")));
        kivalasBtn.setName("Kiválás");
        kivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        kivalasBtn.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        kivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if ("Kiválás".equals(kivalasBtn.getName())) {
                    Kivalas();
                    bezarBtn.setVisible(false);
                } else {
                    kivalasBtn.setName("Kiválás");
                    Beill();
                    bezarBtn.setVisible(true);
                }
            }
        });

        bezarBtn.setIcon(new ImageIcon(getClass().getResource("/Kepek/bezaro.png")));
        bezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bezarBtn.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        bezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                bezaras();
            }
        });
        tb.add(kivalasBtn);
        tb.add(bezarBtn);

        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setRowHeight(26);
        telepitListaPopupMenu();
        tabla.setFillsViewportHeight(true);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(AppTheme.BORDER);
        tabla.setSelectionBackground(AppTheme.TABLE_SELECTION);
        tabla.setSelectionForeground(AppTheme.TEXT_PRIMARY);
        tabla.setFont(AppTheme.FONT_NORMAL);
        tabla.setBackground(AppTheme.BG_CARD);
        JTableHeader th = tabla.getTableHeader();
        th.setFont(AppTheme.FONT_STRONG);
        th.setBackground(AppTheme.TABLE_HEADER);
        th.setForeground(AppTheme.TEXT_PRIMARY);
        DefaultTableCellRenderer tabRenderer = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                boolean olvasatlan = row < sorok.size() && !sorok.get(row).seen;
                if (olvasatlan && !isSelected && column >= 1 && column <= 3) {
                    c.setFont(AppTheme.FONT_STRONG);
                } else {
                    c.setFont(AppTheme.FONT_NORMAL);
                }
                if (!isSelected) {
                    c.setForeground(AppTheme.TEXT_PRIMARY);
                    c.setBackground(row % 2 == 0 ? AppTheme.BG_CARD : new Color(250, 252, 255));
                }
                return c;
            }
        };
        tabRenderer.setHorizontalAlignment(JLabel.LEFT);
        for (int i = 0; i < tabla.getColumnModel().getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(tabRenderer);
        }

        metaFelado.setEditable(false);
        metaDatum.setEditable(false);
        metaTargy.setEditable(false);
        for (JTextField tf : new JTextField[]{metaFelado, metaDatum, metaTargy}) {
            tf.setFont(AppTheme.FONT_NORMAL);
            tf.setForeground(AppTheme.TEXT_PRIMARY);
            tf.setBackground(AppTheme.BG_CARD);
            tf.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                    BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        }

        levelTorzsFallback.setEditable(false);
        levelTorzsFallback.setOpaque(false);
        levelTorzsFallback.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        levelTorzsFallback.setFont(AppTheme.FONT_NORMAL);
        levelTorzsFallback.setEditorKit(new HTMLEditorKit());
        levelTorzsFallback.setContentType("text/html");
        levelTorzsFallback.addHyperlinkListener(this::kezelesHyperlink);
        levelTorzsPanel.setOpaque(false);
        if (levelTorzsCssbox != null) {
            levelTorzsCssbox.setOpaque(true);
            levelTorzsCssbox.setBackground(Color.WHITE);
            levelTorzsCssbox.addHyperlinkListener(this::kezelesHyperlink);
            levelTorzsPanel.add(levelTorzsCssbox, TORZS_CARD_CSSBOX);
        }
        levelTorzsPanel.add(levelTorzsFallback, TORZS_CARD_FALLBACK);
        mutatLevelTorzsHtml(uresElonezetHtml());

        JPanel metaPanel = new JPanel(new GridBagLayout());
        metaPanel.setBackground(AppTheme.BG_CARD);
        metaPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 0, 4, 10);
        gc.anchor = GridBagConstraints.WEST;
        JLabel l1 = cimke("Feladó");
        JLabel l2 = cimke("Dátum");
        JLabel l3 = cimke("Tárgy");
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 0;
        metaPanel.add(l1, gc);
        gc.gridy = 1;
        metaPanel.add(l2, gc);
        gc.gridy = 2;
        metaPanel.add(l3, gc);
        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridy = 0;
        metaPanel.add(metaFelado, gc);
        gc.gridy = 1;
        metaPanel.add(metaDatum, gc);
        gc.gridy = 2;
        metaPanel.add(metaTargy, gc);

        mellekletPanel.setBackground(new Color(248, 250, 253));
        mellekletPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        JPanel previewWrap = new JPanel(new BorderLayout(0, 0));
        previewWrap.setBackground(AppTheme.BG_APP);
        previewWrap.add(metaPanel, BorderLayout.NORTH);
        JPanel torzsEsMelleklet = new JPanel(new BorderLayout(0, 0));
        torzsEsMelleklet.setBackground(AppTheme.BG_APP);
        torzsEsMelleklet.add(mellekletPanel, BorderLayout.NORTH);
        JScrollPane spTorzs = new JScrollPane(levelTorzsPanel);
        spTorzs.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        spTorzs.getViewport().setBackground(Color.WHITE);
        torzsEsMelleklet.add(spTorzs, BorderLayout.CENTER);
        previewWrap.add(torzsEsMelleklet, BorderLayout.CENTER);

        JScrollPane spTabla = new JScrollPane(tabla);
        spTabla.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));

        JPanel tablaPanel = new JPanel(new BorderLayout(0, 6));
        tablaPanel.setOpaque(false);
        JPanel nezetSor = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        nezetSor.setOpaque(false);
        JLabel nezetCimke = new JLabel("Nézet:");
        nezetCimke.setFont(AppTheme.FONT_STRONG);
        nezetCimke.setForeground(AppTheme.TEXT_SECONDARY);
        JToggleButton btnNezetBejovo = new JToggleButton("Bejövő", true);
        JToggleButton btnNezetKuldott = new JToggleButton("Elküldött");
        btnNezetBejovo.setFont(AppTheme.FONT_NORMAL);
        btnNezetKuldott.setFont(AppTheme.FONT_NORMAL);
        ButtonGroup nezetCsoport = new ButtonGroup();
        nezetCsoport.add(btnNezetBejovo);
        nezetCsoport.add(btnNezetKuldott);
        btnNezetBejovo.addActionListener(e -> {
            if (btnNezetBejovo.isSelected()) {
                nezetBejovo = true;
                tablaAdatokBetoltese();
            }
        });
        btnNezetKuldott.addActionListener(e -> {
            if (btnNezetKuldott.isSelected()) {
                nezetBejovo = false;
                tablaAdatokBetoltese();
            }
        });
        nezetSor.add(nezetCimke);
        nezetSor.add(btnNezetBejovo);
        nezetSor.add(btnNezetKuldott);
        tablaPanel.add(nezetSor, BorderLayout.NORTH);
        tablaPanel.add(spTabla, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tablaPanel, previewWrap);
        split.setResizeWeight(0.38);
        split.setDividerSize(6);
        split.setContinuousLayout(true);
        split.setBorder(BorderFactory.createEmptyBorder());

        JPanel gyoker = new JPanel(new BorderLayout(0, 0));
        gyoker.setBackground(AppTheme.BG_APP);
        gyoker.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        gyoker.add(tb, BorderLayout.NORTH);
        gyoker.add(split, BorderLayout.CENTER);

        JLabel hint = new JLabel("  IMAP/SMTP a Beállításokban. „Bejövő” / „Elküldött” között válthat. Levélhez válassz sort.");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(AppTheme.TEXT_SECONDARY);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 12, 0, 8));
        gyoker.add(hint, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(gyoker, BorderLayout.CENTER);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                torzsBetoltKivalasztott();
            }
        });

        tablahozAllit();
        tablaAdatokBetoltese();
        Beill();

        emailPollTimer = new Timer(180_000, e -> imapSzinkron(false));
        emailPollTimer.setRepeats(true);
        addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameOpened(InternalFrameEvent e) {
                emailPollTimer.start();
            }

            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                takaritasBezarashoz();
            }
        });
        SwingUtilities.invokeLater(() -> {
            if (isShowing()) {
                emailPollTimer.start();
            }
            if (split.getHeight() > 0) {
                split.setDividerLocation(0.38);
            }
        });
    }

    public static int lekerOlvasatlanEmailDarab(KezeloFelulet fo) {
        String userName = aktualisFelhasznaloNev(fo);
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM email_cache e "
                        + "LEFT JOIN email_user_seen eus ON eus.email_id = e.id AND eus.user_name = ? "
                        + "WHERE eus.email_id IS NULL AND COALESCE(e.is_outbound,0) = 0")) {
            ps.setString(1, userName);
            try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "olvasatlan email count", ex);
        }
        return 0;
    }

    private static String aktualisFelhasznaloNev(KezeloFelulet fo) {
        if (fo == null) {
            return "";
        }
        String nev = fo.getAktualisFelhasznaloNev();
        return nev == null ? "" : nev.trim();
    }

    private String aktualisFelhasznaloNev() {
        return aktualisFelhasznaloNev(fo);
    }

    private void beallitToolbarIkon(JButton button, String resourcePath, String tooltip) {
        if (button == null) {
            return;
        }
        if (resourcePath != null && !resourcePath.isEmpty()) {
            try {
                java.net.URL url = getClass().getResource(resourcePath);
                if (url != null) {
                    button.setIcon(new ImageIcon(url));
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "toolbar ikon", ex);
            }
        }
        button.setFocusPainted(false);
        button.setIconTextGap(6);
        if (tooltip != null && !tooltip.isEmpty()) {
            button.setToolTipText(tooltip);
        }
    }

    private static void jelolOlvasottnak(KezeloFelulet fo, int emailId) {
        String userName = aktualisFelhasznaloNev(fo);
        if (userName.isEmpty() || emailId <= 0) {
            return;
        }
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO email_user_seen(email_id, user_name, seen_at) VALUES(?,?,NOW()) "
                        + "ON DUPLICATE KEY UPDATE seen_at=VALUES(seen_at)")) {
            ps.setInt(1, emailId);
            ps.setString(2, userName);
            ps.executeUpdate();
        } catch (Exception ex) {
            logger.log(Level.FINE, "email olvasottsag mentese", ex);
        }
    }

    /** Az összes bejövő, még olvasatlan levél olvasottnak jelölése az aktuális felhasználónál. */
    private static int jelolOsszesOlvasottnak(KezeloFelulet fo) {
        String userName = aktualisFelhasznaloNev(fo);
        if (userName.isEmpty()) {
            return 0;
        }
        String sql = "INSERT INTO email_user_seen(email_id, user_name, seen_at) "
                + "SELECT e.id, ?, NOW() FROM email_cache e "
                + "LEFT JOIN email_user_seen eus ON eus.email_id = e.id AND eus.user_name = ? "
                + "WHERE eus.email_id IS NULL AND COALESCE(e.is_outbound,0) = 0";
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userName);
            ps.setString(2, userName);
            return ps.executeUpdate();
        } catch (Exception ex) {
            logger.log(Level.WARNING, "osszes email olvasottsag mentese", ex);
            return 0;
        }
    }

    private static void torolOlvasottsagot(KezeloFelulet fo, int emailId) {
        String userName = aktualisFelhasznaloNev(fo);
        if (userName.isEmpty() || emailId <= 0) {
            return;
        }
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM email_user_seen WHERE email_id=? AND user_name=?")) {
            ps.setInt(1, emailId);
            ps.setString(2, userName);
            ps.executeUpdate();
        } catch (Exception ex) {
            logger.log(Level.FINE, "email olvasottsag torlese", ex);
        }
    }

    public static IdleWatchHandle inditEmailIdleFigyelo(KezeloFelulet fo, Runnable valtozasCallback) {
        IdleWatchHandle handle = new IdleWatchHandle();
        Thread worker = new Thread(() -> futtatEmailIdleFigyelot(fo, handle, valtozasCallback), "email-imap-idle");
        worker.setDaemon(true);
        handle.attach(worker);
        worker.start();
        return handle;
    }

    private static void futtatEmailIdleFigyelot(KezeloFelulet fo, IdleWatchHandle handle, Runnable valtozasCallback) {
        while (handle.running()) {
            String host = getBeallitas(fo, "email_imap_host");
            String user = getBeallitas(fo, "email_imap_user");
            String pass = getBeallitas(fo, "email_imap_password");
            if (host.isEmpty() || user.isEmpty()) {
                alvas(30_000L);
                continue;
            }

            Store store = null;
            Folder inbox = null;
            try {
                Session session = Session.getInstance(imapKapcsolatProps());
                String portStr = getBeallitas(fo, "email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                store = session.getStore("imaps");
                store.connect(host, port, user, pass);
                inbox = store.getFolder("INBOX");
                if (inbox == null || !inbox.exists()) {
                    throw new MessagingException("Az INBOX mappa nem érhető el IMAP IDLE figyeléshez.");
                }
                inbox.open(Folder.READ_ONLY);
                if (!(inbox instanceof IMAPFolder)) {
                    throw new MessagingException("Az IMAP kiszolgáló nem támogatja az IDLE figyelést.");
                }
                IMAPFolder imapFolder = (IMAPFolder) inbox;
                handle.bind(store, inbox);
                final long[] utolsoJelzes = {0L};
                inbox.addMessageCountListener(new MessageCountAdapter() {
                    private void jelzes() {
                        long most = System.currentTimeMillis();
                        if (most - utolsoJelzes[0] < 1500) {
                            return;
                        }
                        utolsoJelzes[0] = most;
                        if (valtozasCallback != null) {
                            SwingUtilities.invokeLater(valtozasCallback);
                        }
                    }

                    @Override
                    public void messagesAdded(MessageCountEvent e) {
                        jelzes();
                    }

                    @Override
                    public void messagesRemoved(MessageCountEvent e) {
                        jelzes();
                    }
                });

                while (handle.running() && store.isConnected() && inbox.isOpen()) {
                    imapFolder.idle();
                }
            } catch (Exception ex) {
                if (handle.running()) {
                    logger.log(Level.FINE, "IMAP IDLE figyelő", ex);
                }
            } finally {
                handle.clearConnection(store, inbox);
                if (inbox != null) {
                    try {
                        if (inbox.isOpen()) {
                            inbox.close(false);
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (store != null) {
                    try {
                        if (store.isConnected()) {
                            store.close();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            alvas(10_000L);
        }
    }

    private static void alvas(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private static Properties imapKapcsolatProps() {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.partialfetch", "false");
        props.put("mail.imaps.fetchsize", "262144");
        props.put("mail.imaps.connectiontimeout", "25000");
        props.put("mail.imaps.timeout", "90000");
        props.put("mail.imaps.writetimeout", "45000");
        props.put("mail.imaps.connectionpoolsize", "1");
        props.put("mail.mime.base64.ignoreerrors", "true");
        return props;
    }

    private static boolean imapKapcsolatMegszakadt(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof FolderClosedException || cur instanceof StoreClosedException) {
                return true;
            }
            String msg = cur.getMessage();
            if (msg != null) {
                String m = msg.toLowerCase(Locale.ROOT);
                if (m.contains("connection dropped")
                        || m.contains("folder is not open")
                        || m.contains("lost connection")
                        || m.contains("bye javamail")
                        || m.contains("* bye")) {
                    return true;
                }
            }
            cur = cur.getCause();
        }
        return false;
    }

    private static String imapHibaFelhasznaloi(Throwable ex) {
        Throwable r = ex;
        while (r.getCause() != null) {
            r = r.getCause();
        }
        if (imapKapcsolatMegszakadt(ex)) {
            return "Az IMAP kapcsolat megszakadt. A többi mappa szinkronja folytatódik; próbálja újra később.";
        }
        String msg = r.getMessage();
        return (msg == null || msg.isBlank()) ? r.getClass().getSimpleName() : msg;
    }

    private static void csendbenBezarFolder(Folder folder) {
        if (folder == null) {
            return;
        }
        try {
            if (folder.isOpen()) {
                folder.close(false);
            }
        } catch (Exception ignored) {
        }
    }

    private static void csendbenBezarStore(Store store) {
        if (store == null) {
            return;
        }
        try {
            if (store.isConnected()) {
                store.close();
            }
        } catch (Exception ignored) {
        }
    }

    private static void imapNoop(Folder folder) {
        if (!(folder instanceof IMAPFolder) || !folder.isOpen()) {
            return;
        }
        try {
            ((IMAPFolder) folder).doCommand(protocol -> {
                protocol.simpleCommand("NOOP", null);
                return null;
            });
        } catch (Exception ex) {
            logger.log(Level.FINE, "IMAP NOOP", ex);
        }
    }

    private static Store imapUjraKapcsolodik(Session session, Store regi, String host, int port,
            String user, String pass) throws MessagingException {
        csendbenBezarStore(regi);
        Store store = session.getStore("imaps");
        store.connect(host, port, user, pass);
        return store;
    }

    /**
     * Mappa szinkron újrapróbálással; kapcsolatvesztéskor store újracsatlakozás
     * és a megszakadt batch pozíciótól folytatás (ne essen szét teljesen).
     * Nem dob kivételt a hívónak — a hibát {@code hibak}-ba írja.
     */
    private static Store szinkronizalMappaBiztosan(KezeloFelulet fo, Session session, Store store,
            String host, int port, String user, String pass, String folderName, boolean kimen,
            List<String> hibak) {
        Exception last = null;
        ImapSyncProgress progress = new ImapSyncProgress();
        for (int attempt = 1; attempt <= IMAP_SYNC_MAX_RETRY + 1; attempt++) {
            try {
                if (store == null || !store.isConnected()) {
                    store = imapUjraKapcsolodik(session, store, host, port, user, pass);
                }
                szinkronizalMappaStatikusan(fo, store, folderName, kimen, progress);
                return store;
            } catch (Exception ex) {
                last = ex;
                boolean kapcsolat = imapKapcsolatMegszakadt(ex);
                String shortMsg = ex.getClass().getSimpleName()
                        + (ex.getMessage() == null || ex.getMessage().isBlank() ? "" : ": " + ex.getMessage());
                if (kapcsolat) {
                    // Ne spam-eljük a stack trace-t Lost folder esetén.
                    logger.warning("IMAP szinkron hiba (" + folderName + "), próba " + attempt
                            + "/" + (IMAP_SYNC_MAX_RETRY + 1) + " — " + shortMsg
                            + (progress.nextStart > 0
                                    ? "; folytatás msg#" + progress.nextStart + "-tól újracsatlakozás után"
                                    : ""));
                } else {
                    logger.log(Level.SEVERE, "IMAP szinkron hiba (" + folderName + "), próba " + attempt
                            + " — " + shortMsg, ex);
                }
                if (!kapcsolat || attempt > IMAP_SYNC_MAX_RETRY) {
                    break;
                }
                csendbenBezarStore(store);
                store = null;
                alvas(IMAP_SYNC_RETRY_SLEEP_MS * attempt);
            }
        }
        // Részleges progress mentése: ha voltak UID-k, legalább a cache törlés ne legyen teljes.
        if (!progress.finished && !progress.szerverUidok.isEmpty()) {
            try {
                torolHianyzokCachebolStatikusan(fo, folderName, kimen, progress.szerverUidok,
                        progress.minUid == Long.MAX_VALUE ? 0L : progress.minUid,
                        progress.total > 0 && progress.total <= EMAIL_SYNC_WINDOW);
            } catch (Exception cleanupEx) {
                logger.log(Level.FINE, "IMAP részleges cache cleanup", cleanupEx);
            }
        }
        if (last != null && hibak != null) {
            hibak.add(folderName + ": " + imapHibaFelhasznaloi(last));
        }
        return store;
    }

    public static void inditHatterEmailSzinkron(KezeloFelulet fo, Runnable keszCallback) {
        String host = getBeallitas(fo, "email_imap_host");
        String user = getBeallitas(fo, "email_imap_user");
        String pass = getBeallitas(fo, "email_imap_password");
        if (host.isEmpty() || user.isEmpty()) {
            if (keszCallback != null) {
                SwingUtilities.invokeLater(keszCallback);
            }
            return;
        }
        SwingWorker<Void, Void> w = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Session session = Session.getInstance(imapKapcsolatProps());
                String portStr = getBeallitas(fo, "email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                Store store = null;
                List<String> hibak = new ArrayList<>();
                try {
                    store = session.getStore("imaps");
                    store.connect(host, port, user, pass);
                    store = szinkronizalMappaBiztosan(fo, session, store, host, port, user, pass,
                            "INBOX", false, hibak);
                    String sentNev = null;
                    try {
                        if (store != null && store.isConnected()) {
                            sentNev = felderitElkuldottMappaStatikusan(fo, store);
                        }
                    } catch (Exception ex) {
                        logger.log(Level.WARNING, "Elküldött mappa felderítés", ex);
                    }
                    if (sentNev != null) {
                        store = szinkronizalMappaBiztosan(fo, session, store, host, port, user, pass,
                                sentNev, true, hibak);
                    }
                    try (Connection c = fo.mysql.getConnection()) {
                        propagalMunkaKapcsolatokStatikusan(c);
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "Hatter email szinkron", ex);
                } finally {
                    csendbenBezarStore(store);
                }
                if (!hibak.isEmpty()) {
                    logger.log(Level.WARNING, "Hatter IMAP részleges hiba: " + String.join(" | ", hibak));
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    logger.log(Level.FINE, "Hatter email szinkron", ex);
                } finally {
                    if (keszCallback != null) {
                        SwingUtilities.invokeLater(keszCallback);
                    }
                }
            }
        };
        w.execute();
    }

    private static String getBeallitas(KezeloFelulet fo, String kulcs) {
        String esc = kulcs.replace("'", "''");
        String v = fo.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='" + esc + "'");
        return v == null ? "" : v.trim();
    }

    private static void szinkronizalMappaStatikusan(KezeloFelulet fo, Store store, String folderName, boolean kimen,
            ImapSyncProgress progress) throws Exception {
        if (store == null || !store.isConnected()) {
            throw new StoreClosedException(store, "IMAP store nincs kapcsolódva");
        }
        Folder folder = null;
        try {
            folder = store.getFolder(folderName);
            if (!folder.exists()) {
                progress.finished = true;
                return;
            }
            folder.open(Folder.READ_ONLY);
            imapNoop(folder);
            UIDFolder uf = (UIDFolder) folder;
            int total = folder.getMessageCount();
            if (total < 1) {
                torolHianyzokCachebolStatikusan(fo, folderName, kimen, Collections.emptySet(), 0L, true);
                progress.finished = true;
                return;
            }
            if (progress.total < 0) {
                progress.total = total;
                progress.fromMsg = Math.max(1, total - EMAIL_SYNC_WINDOW + 1);
                progress.nextStart = progress.fromMsg;
            } else if (total != progress.total) {
                // Mappa mérete változott — biztonságosabb az ablak újraszámolása, de a már begyűjtött UID-k megmaradnak.
                progress.total = total;
                int newFrom = Math.max(1, total - EMAIL_SYNC_WINDOW + 1);
                if (progress.nextStart < newFrom) {
                    progress.nextStart = newFrom;
                }
                progress.fromMsg = newFrom;
            }
            FetchProfile fp = new FetchProfile();
            fp.add(FetchProfile.Item.ENVELOPE);
            fp.add(FetchProfile.Item.FLAGS);
            fp.add(UIDFolder.FetchProfileItem.UID);
            fp.add("Message-ID");
            fp.add("In-Reply-To");
            fp.add("References");
            int batchIndex = 0;
            for (int start = Math.max(progress.fromMsg, progress.nextStart); start <= progress.total; start += IMAP_SYNC_BATCH) {
                progress.nextStart = start;
                if (!folder.isOpen() || !store.isConnected()) {
                    throw new FolderClosedException(folder, "Lost folder connection");
                }
                int end = Math.min(progress.total, start + IMAP_SYNC_BATCH - 1);
                Message[] messages = folder.getMessages(start, end);
                folder.fetch(messages, fp);
                for (Message m : messages) {
                    long uid = uf.getUID(m);
                    String uidStr = Long.toString(uid);
                    progress.szerverUidok.add(uidStr);
                    if (uid > 0 && uid < progress.minUid) {
                        progress.minUid = uid;
                    }
                    String subj = MessageExtra.targy(m);
                    String fromA = MessageExtra.felado(m);
                    Date sent = m.getSentDate() != null ? m.getSentDate() : m.getReceivedDate();
                    String prv = "";
                    try {
                        prv = MessageExtra.preview(m);
                    } catch (Exception previewEx) {
                        logger.log(Level.FINE, "IMAP preview kihagyva uid=" + uidStr, previewEx);
                    }
                    boolean seen = m.isSet(Flags.Flag.SEEN);
                    String midN = MessageExtra.normalizaltMessageId(MessageExtra.fejlecElső(m, "Message-ID"));
                    String irtN = MessageExtra.elsoInReplyToNormalizalt(m);
                    String refS = MessageExtra.referencesSor(m);
                    upsertCacheStatikusan(fo, folderName, uidStr, subj, fromA, sent, prv, seen, midN, irtN, refS, kimen);
                }
                // Sikeres batch után a következő start-ra léptetünk (reconnect innen folytat).
                progress.nextStart = end + 1;
                batchIndex++;
                if (batchIndex % IMAP_NOOP_EVERY_BATCHES == 0) {
                    imapNoop(folder);
                }
            }
            torolHianyzokCachebolStatikusan(fo, folderName, kimen, progress.szerverUidok,
                    progress.minUid == Long.MAX_VALUE ? 0L : progress.minUid,
                    progress.total <= EMAIL_SYNC_WINDOW);
            progress.finished = true;
        } finally {
            csendbenBezarFolder(folder);
        }
    }

    private static void torolHianyzokCachebolStatikusan(KezeloFelulet fo, String folderName, boolean kimen,
            Set<String> szerverUidok, long minUid, boolean teljesMappa) {
        String base = "DELETE FROM email_cache WHERE folder_name=? AND COALESCE(is_outbound,0)=?";
        try (Connection c = fo.mysql.getConnection()) {
            int torolt = 0;
            if (szerverUidok == null || szerverUidok.isEmpty()) {
                if (!teljesMappa) {
                    return;
                }
                try (PreparedStatement ps = c.prepareStatement(base)) {
                    ps.setString(1, folderName);
                    ps.setInt(2, kimen ? 1 : 0);
                    torolt = ps.executeUpdate();
                }
                if (torolt > 0) {
                    try (PreparedStatement cleanup = c.prepareStatement(
                            "DELETE eus FROM email_user_seen eus LEFT JOIN email_cache ec ON ec.id = eus.email_id WHERE ec.id IS NULL")) {
                        cleanup.executeUpdate();
                    }
                }
                return;
            }
            StringBuilder sql = new StringBuilder(base);
            if (!teljesMappa && minUid > 0) {
                sql.append(" AND CAST(msg_uid AS UNSIGNED) >= ?");
            }
            sql.append(" AND msg_uid NOT IN (");
            for (int i = 0; i < szerverUidok.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
            }
            sql.append(')');
            try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
                int idx = 1;
                ps.setString(idx++, folderName);
                ps.setInt(idx++, kimen ? 1 : 0);
                if (!teljesMappa && minUid > 0) {
                    ps.setLong(idx++, minUid);
                }
                for (String uid : szerverUidok) {
                    ps.setString(idx++, uid);
                }
                torolt = ps.executeUpdate();
            }
            if (torolt > 0) {
                try (PreparedStatement cleanup = c.prepareStatement(
                        "DELETE eus FROM email_user_seen eus LEFT JOIN email_cache ec ON ec.id = eus.email_id WHERE ec.id IS NULL")) {
                    cleanup.executeUpdate();
                }
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "cache torles hianyzo szerver email miatt", ex);
        }
    }

    private static void upsertCacheStatikusan(KezeloFelulet fo, String folder, String uid, String subj, String fromA,
            Date datum, String preview, boolean seenSzerver, String msgIdNorm, String inReplyToNorm,
            String referencesRaw, boolean kimenő) throws Exception {
        String sql = "INSERT INTO email_cache(folder_name, msg_uid, msg_subject, msg_from, msg_date, preview, is_seen, "
                + "msg_message_id, msg_in_reply_to, msg_references, is_outbound) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "msg_subject=VALUES(msg_subject), msg_from=VALUES(msg_from), msg_date=VALUES(msg_date), "
                + "preview=VALUES(preview), "
                + "is_seen=GREATEST(COALESCE(email_cache.is_seen,0), VALUES(is_seen)), "
                + "msg_message_id=VALUES(msg_message_id), msg_in_reply_to=VALUES(msg_in_reply_to), "
                + "msg_references=VALUES(msg_references), is_outbound=VALUES(is_outbound)";
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folder);
            ps.setString(2, uid);
            ps.setString(3, subj == null ? "" : subj);
            ps.setString(4, fromA == null ? "" : fromA);
            if (datum != null) {
                ps.setTimestamp(5, new Timestamp(datum.getTime()));
            } else {
                ps.setNull(5, java.sql.Types.TIMESTAMP);
            }
            ps.setString(6, preview == null ? "" : preview);
            ps.setInt(7, seenSzerver ? 1 : 0);
            ps.setString(8, msgIdNorm == null ? "" : msgIdNorm);
            ps.setString(9, inReplyToNorm == null ? "" : inReplyToNorm);
            ps.setString(10, referencesRaw == null ? "" : referencesRaw);
            ps.setInt(11, kimenő ? 1 : 0);
            ps.executeUpdate();
        }
    }

    private static String felderitElkuldottMappaStatikusan(KezeloFelulet fo, Store store) {
        String manual = getBeallitas(fo, "email_imap_sent_folder").trim();
        if (!manual.isEmpty()) {
            try {
                Folder f = store.getFolder(manual);
                if (f.exists()) {
                    return manual;
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "email_imap_sent_folder", ex);
            }
        }
        String[] probak = {"Sent", "Sent Items", "INBOX.Sent", "[Gmail]/Sent Mail", "[Gmail]/Sent Messages",
                "Elküldött elemek", "Kimenő", "OUTBOX"};
        for (String p : probak) {
            try {
                Folder f = store.getFolder(p);
                if (f.exists()) {
                    return p;
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "sent try " + p, ex);
            }
        }
        try {
            List<String> talalt = new ArrayList<>();
            Folder root = store.getDefaultFolder();
            gyujtSentNevekRekurzivStatikusan(root, talalt, 0);
            Collections.sort(talalt, Comparator.comparingInt(String::length));
            for (String path : talalt) {
                try {
                    Folder tryF = store.getFolder(path);
                    if (tryF.exists() && (tryF.getType() & Folder.HOLDS_MESSAGES) != 0) {
                        return path;
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "sent pick " + path, ex);
                }
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "IMAP elküldött mappa keresés", ex);
        }
        return null;
    }

    private static void gyujtSentNevekRekurzivStatikusan(Folder folder, List<String> talalt, int depth)
            throws MessagingException {
        if (depth > 18 || folder == null) {
            return;
        }
        String full = folder.getFullName();
        if (full != null && !full.isEmpty()) {
            String lower = full.toLowerCase(Locale.ROOT);
            if (lower.contains("sent") || lower.contains("elküld") || lower.contains("kimen")) {
                talalt.add(full);
            }
        }
        if (!folder.exists()) {
            return;
        }
        if ((folder.getType() & Folder.HOLDS_FOLDERS) == 0) {
            return;
        }
        Folder[] subs = folder.list("*");
        if (subs == null) {
            return;
        }
        for (Folder sub : subs) {
            try {
                gyujtSentNevekRekurzivStatikusan(sub, talalt, depth + 1);
            } catch (MessagingException ex) {
                logger.log(Level.FINE, "mappa rekurzió", ex);
            }
        }
    }

    private static void propagalMunkaKapcsolatokStatikusan(java.sql.Connection c) throws java.sql.SQLException {
        for (int k = 0; k < 20; k++) {
            int frissitett;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE email_cache e INNER JOIN email_cache p "
                            + "ON e.msg_in_reply_to <> '' AND e.msg_in_reply_to = p.msg_message_id "
                            + "AND p.msg_message_id <> '' SET e.munka_id = p.munka_id "
                            + "WHERE e.munka_id IS NULL AND p.munka_id IS NOT NULL")) {
                frissitett = ps.executeUpdate();
            }
            if (frissitett == 0) {
                break;
            }
        }
        referencesAlapuMunkaToltesStatikusan(c);
        for (int k = 0; k < 12; k++) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE email_cache e INNER JOIN email_cache p "
                            + "ON e.msg_in_reply_to <> '' AND e.msg_in_reply_to = p.msg_message_id "
                            + "AND p.msg_message_id <> '' SET e.munka_id = p.munka_id "
                            + "WHERE e.munka_id IS NULL AND p.munka_id IS NOT NULL")) {
                if (ps.executeUpdate() == 0) {
                    break;
                }
            }
        }
    }

    private static void referencesAlapuMunkaToltesStatikusan(java.sql.Connection c) throws java.sql.SQLException {
        try (PreparedStatement sel = c.prepareStatement(
                "SELECT id, msg_references FROM email_cache WHERE munka_id IS NULL "
                        + "AND msg_references IS NOT NULL AND CHAR_LENGTH(TRIM(msg_references)) > 0");
                ResultSet rs = sel.executeQuery()) {
            while (rs.next()) {
                int sorId = rs.getInt(1);
                String refs = rs.getString(2);
                Integer mid = munkaAzReferencesSzovegbolStatikusan(c, refs);
                if (mid != null) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE email_cache SET munka_id=? WHERE id=?")) {
                        up.setInt(1, mid);
                        up.setInt(2, sorId);
                        up.executeUpdate();
                    }
                }
            }
        }
    }

    private static Integer munkaAzReferencesSzovegbolStatikusan(java.sql.Connection c, String refs)
            throws java.sql.SQLException {
        if (refs == null || refs.trim().isEmpty()) {
            return null;
        }
        Matcher mat = Pattern.compile("<([^<>]+@[^<>]+)>").matcher(refs);
        List<String> tokenek = new ArrayList<>();
        while (mat.find()) {
            tokenek.add(MessageExtra.normalizaltMessageId("<" + mat.group(1) + ">"));
        }
        for (int i = tokenek.size() - 1; i >= 0; i--) {
            Integer m = lekerMunkaMessageIdAlapjanStatikusan(c, tokenek.get(i));
            if (m != null) {
                return m;
            }
        }
        return null;
    }

    private static Integer lekerMunkaMessageIdAlapjanStatikusan(java.sql.Connection c, String normId)
            throws java.sql.SQLException {
        if (normId == null || normId.isEmpty()) {
            return null;
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT munka_id FROM email_cache WHERE msg_message_id = ? AND munka_id IS NOT NULL LIMIT 1")) {
            ps.setString(1, normId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int v = rs.getInt(1);
                    if (!rs.wasNull()) {
                        return v;
                    }
                }
            }
        }
        return null;
    }

    private static JLabel cimke(String szoveg) {
        JLabel l = new JLabel(szoveg);
        l.setFont(AppTheme.FONT_STRONG);
        l.setForeground(AppTheme.TEXT_SECONDARY);
        return l;
    }

    private static String uresElonezetHtml() {
        return "<html><head><style>"
                + "body{font-family:Segoe UI;font-size:13px;color:#4b5563;margin:24px;text-align:left;}"
                + "</style></head><body>"
                + "<p>Válassz egy levelet a fenti listából.</p>"
                + "<p style='font-size:12px;color:#94a3b8'>A levél törzse az IMAP szerverről töltődik be.</p>"
                + "</body></html>";
    }

    private static EmailHtmlPreviewPane createCssboxPane() {
        try {
            return new EmailHtmlPreviewPane();
        } catch (Throwable t) {
            logger.log(Level.WARNING, "CSSBox/SwingBox nem indítható — JEditorPane fallback", t);
            return null;
        }
    }

    private void kezelesHyperlink(HyperlinkEvent ev) {
        if (ev.getEventType() != HyperlinkEvent.EventType.ACTIVATED || ev.getURL() == null) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(ev.getURL().toURI());
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "email link megnyitas", ex);
        }
    }

    /**
     * HTML előnézet: a biztosan szinkron JEditorPane fallback azonnal látható, a
     * CSSBox csak a saját aszinkron dokumentumbetöltésének ellenőrzése után veszi át.
     */
    private void mutatLevelTorzsHtml(String html) {
        mutatLevelTorzsHtml(html, html);
    }

    private void mutatLevelTorzsHtml(String html, String fallbackHtml) {
        String safe = MessageExtra.elokeszitBiztonsagosEmailHtml(html);
        String fallbackSafe = MessageExtra.elokeszitBiztonsagosEmailHtml(fallbackHtml);
        int renderAzonosito = ++levelTorzsRenderAzonosito;

        // A SwingBox setPage aszinkron: az azonnali dokumentumellenőrzés még az előző
        // levelet látta, majd egy későbbi sikertelen load fehér kártyát hagyhatott.
        levelTorzsFallback.setContentType("text/html");
        levelTorzsFallback.setText(fallbackSafe);
        levelTorzsFallback.setCaretPosition(0);
        levelTorzsKartya.show(levelTorzsPanel, TORZS_CARD_FALLBACK);

        if (levelTorzsCssbox != null) {
            try {
                levelTorzsCssbox.setText(safe);
                final int[] probalkozas = {0};
                Timer ellenorzes = new Timer(250, null);
                ellenorzes.addActionListener(ev -> {
                    if (renderAzonosito != levelTorzsRenderAzonosito) {
                        ellenorzes.stop();
                        return;
                    }
                    probalkozas[0]++;
                    if (!levelTorzsCssbox.uresVagyHasznalhatatlan()) {
                        levelTorzsKartya.show(levelTorzsPanel, TORZS_CARD_CSSBOX);
                        levelTorzsCssbox.setCaretPosition(0);
                        ellenorzes.stop();
                    } else if (probalkozas[0] >= 4) {
                        logger.info("CSSBox dokumentum betöltés után is üres — JEditorPane fallback marad");
                        ellenorzes.stop();
                    }
                });
                ellenorzes.start();
            } catch (Exception ex) {
                logger.log(Level.FINE, "CSSBox render sikertelen — JEditorPane fallback", ex);
            }
        }
    }

    private static String decodeHeader(String raw) {
        return MessageExtra.decodeRfc2047Header(raw);
    }

    private void torzsBetoltTorolMellekletekUi() {
        mellekletPanel.removeAll();
        for (File f : mellekletTempFajlok) {
            try {
                Files.deleteIfExists(f.toPath());
            } catch (Exception ignored) {
            }
        }
        mellekletTempFajlok.clear();
        mellekletPanel.revalidate();
        mellekletPanel.repaint();
    }

    private void torzsBetoltKivalasztott() {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            metaFelado.setText("");
            metaDatum.setText("");
            metaTargy.setText("");
            mutatLevelTorzsHtml(uresElonezetHtml());
            torzsBetoltTorolMellekletekUi();
            return;
        }
        String datum = tableModel.getValueAt(r, 1) != null ? tableModel.getValueAt(r, 1).toString() : "";
        String felado = tableModel.getValueAt(r, 2) != null ? tableModel.getValueAt(r, 2).toString() : "";
        String targy = tableModel.getValueAt(r, 3) != null ? tableModel.getValueAt(r, 3).toString() : "";
        metaFelado.setText(decodeHeader(felado));
        metaDatum.setText(datum);
        metaTargy.setText(decodeHeader(targy));

        RowRef rr = sorok.get(r);
        torzsBetoltTorolMellekletekUi();
        mutatLevelTorzsHtml("<html><head><style>body{font-family:Segoe UI;color:#64748b;margin:16px;text-align:left}</style></head>"
                + "<body>Betöltés…</body></html>");

        SwingWorker<MessageExtra.PreviewPackage, Void> w = new SwingWorker<MessageExtra.PreviewPackage, Void>() {
            @Override
            protected MessageExtra.PreviewPackage doInBackground() throws Exception {
                Session ses = imapSessionOlvas();
                Store store = ses.getStore("imaps");
                String host = getBeallitas("email_imap_host");
                String user = getBeallitas("email_imap_user");
                String pass = getBeallitas("email_imap_password");
                String portStr = getBeallitas("email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                store.connect(host, port, user, pass);
                Folder inbox = store.getFolder(rr.folder != null ? rr.folder : "INBOX");
                try {
                    inbox.open(Folder.READ_WRITE);
                } catch (Exception ex) {
                    inbox.open(Folder.READ_ONLY);
                }
                UIDFolder uf = (UIDFolder) inbox;
                Message msg = uf.getMessageByUID(Long.parseLong(rr.uid));
                if (msg == null) {
                    throw new MessagingException("A kiválasztott levél nem található az IMAP mappában.");
                }
                MessageExtra.elokeszitTeljesUzenet(msg);
                MessageExtra.ExtractResult body = MessageExtra.extractMailBody(msg);
                if (body == null || body.text == null || body.text.trim().isEmpty()) {
                    logger.log(Level.INFO, "Üres levél törzs megjelenítéskor; folder="
                            + rr.folder + " uid=" + rr.uid + " ctype="
                            + MessageExtra.biztonsagosContentType(msg));
                } else {
                    logger.log(Level.INFO, "Levél törzs kinyerve; folder=" + rr.folder
                            + " uid=" + rr.uid + " ctype=" + MessageExtra.biztonsagosContentType(msg)
                            + " format=" + (body.html ? "html" : "plain")
                            + " chars=" + body.text.length());
                }
                String html = MessageExtra.toDisplayHtml(body);
                String fallbackHtml = MessageExtra.toFallbackDisplayHtml(body);

                File tempDir = Files.createTempDirectory("borota_email_").toFile();
                List<MessageExtra.CsomagoltMelleklet> mellek = MessageExtra.mellekletekIdeiglenes(msg, tempDir);

                try {
                    msg.setFlag(Flags.Flag.SEEN, true);
                } catch (Exception ex) {
                    logger.fine("SEEN flag: " + ex.getMessage());
                }
                try {
                    inbox.close(true);
                } catch (Exception ex) {
                    inbox.close(false);
                }
                store.close();
                return new MessageExtra.PreviewPackage(html, fallbackHtml, mellek);
            }

            @Override
            protected void done() {
                try {
                    MessageExtra.PreviewPackage pkg = get();
                    mutatLevelTorzsHtml(pkg.html, pkg.fallbackHtml);

                    JLabel fej = new JLabel("Mellékletek:");
                    fej.setFont(AppTheme.FONT_STRONG);
                    fej.setForeground(AppTheme.TEXT_SECONDARY);
                    mellekletPanel.add(fej);
                    for (MessageExtra.CsomagoltMelleklet cm : pkg.mellekletek) {
                        mellekletTempFajlok.add(cm.fajl);
                        JButton btn = new JButton(cm.nev);
                        btn.setFont(AppTheme.FONT_NORMAL);
                        File megnyitando = cm.fajl;
                        btn.addActionListener(ev -> megnyitMelleklet(megnyitando));
                        mellekletPanel.add(btn);
                    }
                    if (pkg.mellekletek.isEmpty()) {
                        JLabel ures = new JLabel("(nincs fájlmelléklet)");
                        ures.setFont(AppTheme.FONT_NORMAL);
                        ures.setForeground(AppTheme.TEXT_SECONDARY);
                        mellekletPanel.add(ures);
                    }
                    mellekletPanel.revalidate();
                    mellekletPanel.repaint();

                    megjelolveMegtekintett(rr);
                    fo.frissitEmailMenuJelzes();
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "levél törzs", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatLevelTorzsHtml("<html><body style='font-family:Segoe UI;padding:16px;color:#b91c1c'>"
                            + "Nem sikerült betölteni a levelet:<br><span style='font-size:12px'>"
                            + escapeHtml(t.getMessage()) + "</span></body></html>");
                }
            }
        };
        w.execute();
    }

    private void megnyitMelleklet(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(f);
            }
        } catch (Exception ex) {
            mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Melléklet",
                    "Megnyitás sikertelen: " + ex.getMessage());
        }
    }

    private void megjelolveMegtekintett(RowRef rr) {
        rr.seen = true;
        jelolOlvasottnak(fo, rr.dbId);
        tabla.repaint();
        fo.frissitEmailMenuJelzes();
    }

    private void emailAllapotJeloles(boolean olvasott) {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés", "Válasszon egy sort a táblázatból.");
            return;
        }
        RowRef rr = sorok.get(r);
        if (olvasott) {
            jelolOlvasottnak(fo, rr.dbId);
            rr.seen = true;
            mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Levelezés", "A levél olvasottnak jelölve.");
        } else {
            torolOlvasottsagot(fo, rr.dbId);
            rr.seen = false;
            mutatEmailErtesites(EmailErtesitesTipus.INFO, "Levelezés", "A levél olvasatlannak jelölve.");
        }
        tabla.repaint();
        fo.frissitEmailMenuJelzes();
    }

    private void telepitListaPopupMenu() {
        JPopupMenu popup = new JPopupMenu();
        JMenuItem miOlvasott = new JMenuItem("Kijelölt olvasottnak");
        JMenuItem miOlvasatlan = new JMenuItem("Kijelölt olvasatlannak");
        JMenuItem miOsszes = new JMenuItem("Összes olvasottnak jelölése");
        miOlvasott.addActionListener(e -> emailAllapotJeloles(true));
        miOlvasatlan.addActionListener(e -> emailAllapotJeloles(false));
        miOsszes.addActionListener(e -> osszesOlvasottJeloles());
        popup.add(miOlvasott);
        popup.add(miOlvasatlan);
        popup.addSeparator();
        popup.add(miOsszes);
        tabla.setComponentPopupMenu(popup);
    }

    private void osszesOlvasottJeloles() {
        int olvasatlan = 0;
        for (RowRef rr : sorok) {
            if (!rr.seen) {
                olvasatlan++;
            }
        }
        if (olvasatlan == 0 && lekerOlvasatlanEmailDarab(fo) == 0) {
            mutatEmailErtesites(EmailErtesitesTipus.INFO, "Levelezés", "Nincs olvasatlan bejövő levél.");
            return;
        }
        int valasz = JOptionPane.showConfirmDialog(this,
                "Az összes bejövő levelet olvasottnak jelöli?\n"
                        + "(A kijelölt levél egyenkénti jelölése változatlanul működik.)",
                "Összes olvasott",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (valasz != JOptionPane.YES_OPTION) {
            return;
        }
        int db = jelolOsszesOlvasottnak(fo);
        for (RowRef rr : sorok) {
            rr.seen = true;
        }
        tabla.repaint();
        fo.frissitEmailMenuJelzes();
        mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Levelezés",
                db > 0 ? (db + " levél olvasottnak jelölve.") : "Az összes bejövő levél már olvasott volt.");
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private void tablahozAllit() {
        if (tabla.getColumnModel().getColumnCount() < 5) {
            return;
        }
        TableColumn idCol = tabla.getColumnModel().getColumn(0);
        idCol.setMinWidth(0);
        idCol.setMaxWidth(0);
        idCol.setPreferredWidth(0);
        idCol.setWidth(0);

        // Dátum: fixebb, Feladó / Tárgy / Munka arányosan osztozik
        TableColumn datumCol = tabla.getColumnModel().getColumn(1);
        datumCol.setMinWidth(110);
        datumCol.setMaxWidth(160);
        datumCol.setPreferredWidth(130);

        TableColumn feladoCol = tabla.getColumnModel().getColumn(2);
        feladoCol.setMinWidth(120);
        feladoCol.setPreferredWidth(220);

        TableColumn targyCol = tabla.getColumnModel().getColumn(3);
        targyCol.setMinWidth(180);
        targyCol.setPreferredWidth(420);

        TableColumn munkaCol = tabla.getColumnModel().getColumn(4);
        munkaCol.setMinWidth(100);
        munkaCol.setPreferredWidth(180);

        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
    }

    public void Kivalas() {
        kivalasBtn.setName("Beillesztés");
        kivalasBtn.setIcon(new ImageIcon(getClass().getResource("/Kepek/beill.png")));
        fo.mdIFrameLebegore(this, eredetiBorder);
        if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
            KezeloFelulet.ValtoAblak.setVisible(false);
        }
        setSize(getPreferredSize().width, getPreferredSize().height);
        fo.repaint();
    }

    public void Beill() {
        kivalasBtn.setIcon(new ImageIcon(getClass().getResource("/Kepek/kival.png")));
        eredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
            KezeloFelulet.ValtoAblak.setVisible(true);
        }
        KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
        KezeloFelulet.ValtoAblak.setSelectedIndex(KezeloFelulet.ValtoAblak.getTabCount() - 1);
        bezarBtn.setVisible(true);
        fo.frissitEmailMenuJelzes();
        fo.repaint();
    }

    private void bezaras() {
        if (getParent() == KezeloFelulet.ValtoAblak) {
            KezeloFelulet.ValtoAblak.remove(this);
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(false);
            }
        }
        takaritasBezarashoz();
        dispose();
        fo.repaint();
    }

    private void takaritasBezarashoz() {
        if (emailPollTimer != null) {
            emailPollTimer.stop();
        }
        torzsBetoltTorolMellekletekUi();
    }

    private String getBeallitas(String kulcs) {
        String esc = kulcs.replace("'", "''");
        // Leker NULL esetén null-t adhat — UI mezőknek mindig String kell
        return text(fo.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='" + esc + "'"));
    }

    /** SMTP „From” személyes része — ha üres a tábla, Borota KFT. */
    private String getEmailSenderDisplayName() {
        String s = getBeallitas("email_sender_display_name");
        if (s == null || s.trim().isEmpty()) {
            return "Borota KFT";
        }
        return s.trim();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String lekerMunkaNev(Integer munkaId) {
        if (munkaId == null) {
            return "";
        }
        String esc = String.valueOf(munkaId).replace("'", "''");
        return text(fo.mysql.Leker("munkak", "munkanev", "WHERE id='" + esc + "'"));
    }

    private String elsoCimzettNev(InternetAddress[] cimzettek) {
        if (cimzettek == null) {
            return "";
        }
        for (InternetAddress ia : cimzettek) {
            if (ia == null) {
                continue;
            }
            String personal = ia.getPersonal();
            if (personal != null && !personal.trim().isEmpty()) {
                return MessageExtra.decodeRfc2047Header(personal).trim();
            }
        }
        return "";
    }

    /**
     * Mentés a {@code beallitasok} táblába. Fontos: a sor létezését COUNT-tal nézzük,
     * nem az érték ürességével — különben üres {@code ertek} után az új érték INSERT-je
     * (pl. Gemini API kulcs) UNIQUE hibán elbukik, és a mező soha nem frissül.
     */
    private void putBeallitas(String kulcs, String ertek) {
        if (kulcs == null || kulcs.isBlank()) {
            return;
        }
        String safe = ertek == null ? "" : ertek;
        try (Connection c = fo.mysql.getConnection()) {
            try (PreparedStatement upd = c.prepareStatement(
                    "UPDATE beallitasok SET ertek=? WHERE megnevezes=?")) {
                upd.setString(1, safe);
                upd.setString(2, kulcs);
                if (upd.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO beallitasok(megnevezes, ertek) VALUES(?,?)")) {
                ins.setString(1, kulcs);
                ins.setString(2, safe);
                ins.executeUpdate();
            } catch (Exception insertEx) {
                // Párhuzamos insert / UNIQUE ütközés: frissítsünk újra
                try (PreparedStatement upd2 = c.prepareStatement(
                        "UPDATE beallitasok SET ertek=? WHERE megnevezes=?")) {
                    upd2.setString(1, safe);
                    upd2.setString(2, kulcs);
                    upd2.executeUpdate();
                }
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "putBeallitas hiba kulcs=" + kulcs, ex);
        }
    }

    private void tablaAdatokBetoltese() {
        tableModel.setRowCount(0);
        sorok.clear();
        String userName = aktualisFelhasznaloNev();
        String iranyFeltetel = nezetBejovo
                ? "COALESCE(e.is_outbound,0) = 0"
                : "COALESCE(e.is_outbound,0) = 1";
        String sql = "SELECT e.id, e.folder_name, e.msg_uid, e.msg_date, e.msg_from, e.msg_subject, "
                + "CASE WHEN eus.email_id IS NULL THEN 0 ELSE 1 END AS user_seen, "
                + "e.munka_id, m.munkanev FROM email_cache e "
                + "LEFT JOIN email_user_seen eus ON eus.email_id = e.id AND eus.user_name = ? "
                + "LEFT JOIN munkak m ON e.munka_id = m.id "
                + "WHERE " + iranyFeltetel + " "
                + "ORDER BY e.msg_date DESC LIMIT 800";
        try (Connection conn = fo.mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userName);
            try (ResultSet rs = ps.executeQuery()) {
                SimpleDateFormat df = new SimpleDateFormat("yyyy.MM.dd HH:mm");
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String folder = rs.getString("folder_name");
                    String uid = rs.getString("msg_uid");
                    Date d = rs.getTimestamp("msg_date");
                    String ds = d != null ? df.format(d) : "";
                    String from = decodeHeader(rs.getString("msg_from"));
                    String subj = decodeHeader(rs.getString("msg_subject"));
                    String munka = rs.getString("munkanev");
                    if (munka == null) {
                        munka = "";
                    }
                    boolean seen = rs.getInt("user_seen") != 0;
                    int mid = rs.getInt("munka_id");
                    Integer munkaId = rs.wasNull() ? null : mid;
                    sorok.add(new RowRef(id, folder, uid, seen, munkaId));
                    tableModel.addRow(new Object[]{id, ds, from, subj, munka});
                }
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "tabla betöltés", ex);
            mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Levelezés",
                    "A táblázat nem töltődött be: " + ex.getMessage());
        }
        tablahozAllit();
    }

    public void frissitListaKivulrol() {
        SwingUtilities.invokeLater(() -> {
            String kivalasztottUid = null;
            String kivalasztottMappa = null;
            int sr = tabla.getSelectedRow();
            if (sr >= 0 && sr < sorok.size()) {
                kivalasztottUid = sorok.get(sr).uid;
                kivalasztottMappa = sorok.get(sr).folder;
            }
            tablaAdatokBetoltese();
            if (kivalasztottUid != null) {
                for (int i = 0; i < sorok.size(); i++) {
                    RowRef rr = sorok.get(i);
                    boolean mappaOk = kivalasztottMappa == null || kivalasztottMappa.equals(rr.folder);
                    if (mappaOk && kivalasztottUid.equals(rr.uid)) {
                        tabla.setRowSelectionInterval(i, i);
                        tabla.scrollRectToVisible(tabla.getCellRect(i, 1, true));
                        return;
                    }
                }
                tabla.clearSelection();
                torzsBetoltKivalasztott();
            }
        });
    }

    private void torolEmailCacheSor(int dbId) throws Exception {
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement psSeen = c.prepareStatement("DELETE FROM email_user_seen WHERE email_id=?");
                PreparedStatement ps = c.prepareStatement("DELETE FROM email_cache WHERE id=?")) {
            psSeen.setInt(1, dbId);
            psSeen.executeUpdate();
            ps.setInt(1, dbId);
            ps.executeUpdate();
        }
    }

    private void beallitasokAblak() {
        JTextField imapHost = new JTextField(getBeallitas("email_imap_host"), 28);
        JTextField imapPort = new JTextField(getBeallitas("email_imap_port").isEmpty() ? "993" : getBeallitas("email_imap_port"), 8);
        JTextField imapUser = new JTextField(getBeallitas("email_imap_user"), 28);
        JPasswordField imapPass = new JPasswordField(getBeallitas("email_imap_password"), 28);
        JTextField smtpHost = new JTextField(getBeallitas("email_smtp_host"), 28);
        JTextField smtpPort = new JTextField(getBeallitas("email_smtp_port").isEmpty() ? "587" : getBeallitas("email_smtp_port"), 8);
        JTextField smtpUser = new JTextField(getBeallitas("email_smtp_user").isEmpty() ? getBeallitas("email_imap_user") : getBeallitas("email_smtp_user"), 28);
        JPasswordField smtpPass = new JPasswordField(
                getBeallitas("email_smtp_password").isEmpty() ? getBeallitas("email_imap_password") : getBeallitas("email_smtp_password"), 28);
        JTextField senderNev = new JTextField(getEmailSenderDisplayName(), 28);
        JTextField sentMappa = new JTextField(getBeallitas("email_imap_sent_folder"), 28);
        String geminiKeySaved = getBeallitas("email_ai_gemini_key");
        String groqKeySaved = getBeallitas("email_ai_groq_key");
        JPasswordField geminiKey = new JPasswordField(28);
        geminiKey.setText(geminiKeySaved);
        String geminiModelSaved = getBeallitas("email_ai_gemini_model");
        String geminiModelResolved = LocalAiApiServer.resolveValidGeminiEmailModel(geminiModelSaved);
        if (!geminiModelSaved.isEmpty()
                && !geminiModelSaved.trim().equalsIgnoreCase(geminiModelResolved)) {
            putBeallitas("email_ai_gemini_model", geminiModelResolved);
        }
        JTextField geminiModel = new JTextField(geminiModelResolved, 28);
        JPasswordField groqKey = new JPasswordField(28);
        groqKey.setText(groqKeySaved);

        JPanel p = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
        p.add(new JLabel("IMAP kiszolgáló:"));
        p.add(imapHost);
        p.add(new JLabel("IMAP port:"));
        p.add(imapPort);
        p.add(new JLabel("IMAP felhasználó:"));
        p.add(imapUser);
        p.add(new JLabel("IMAP jelszó:"));
        p.add(imapPass);
        p.add(new JLabel("SMTP kiszolgáló:"));
        p.add(smtpHost);
        p.add(new JLabel("SMTP port:"));
        p.add(smtpPort);
        p.add(new JLabel("SMTP felhasználó:"));
        p.add(smtpUser);
        p.add(new JLabel("SMTP jelszó:"));
        p.add(smtpPass);
        p.add(new JLabel("Feladó megjelenített neve:"));
        p.add(senderNev);
        p.add(new JLabel("IMAP elküldött mappa (üres = automatikus):"));
        p.add(sentMappa);
        p.add(new JLabel("Gemini API kulcs (ingyenes AI válasz):"));
        p.add(geminiKey);
        p.add(new JLabel("Gemini modell:"));
        p.add(geminiModel);
        p.add(new JLabel("Groq API kulcs (opcionális):"));
        p.add(groqKey);

        int ok = JOptionPane.showConfirmDialog(this, p, "Mentés", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            putBeallitas("email_imap_host", imapHost.getText().trim());
            putBeallitas("email_imap_port", imapPort.getText().trim());
            putBeallitas("email_imap_user", imapUser.getText().trim());
            putBeallitas("email_imap_password", new String(imapPass.getPassword()));
            putBeallitas("email_smtp_host", smtpHost.getText().trim());
            putBeallitas("email_smtp_port", smtpPort.getText().trim());
            putBeallitas("email_smtp_user", smtpUser.getText().trim());
            putBeallitas("email_smtp_password", new String(smtpPass.getPassword()));
            putBeallitas("email_sender_display_name", senderNev.getText().trim());
            putBeallitas("email_imap_sent_folder", sentMappa.getText().trim());
            putBeallitas("email_ai_gemini_key", new String(geminiKey.getPassword()).trim());
            putBeallitas("email_ai_gemini_model",
                    LocalAiApiServer.resolveValidGeminiEmailModel(geminiModel.getText()));
            putBeallitas("email_ai_groq_key", new String(groqKey.getPassword()).trim());
            mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Levelezés", "A beállítások elmentve.");
        }
    }

    private int lekerMaxEmailCacheId() {
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT COALESCE(MAX(id),0) FROM email_cache");
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "max id", ex);
        }
        return 0;
    }

    private int szamolUjLevelek(int regiMaxId) {
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM email_cache WHERE id > ? AND COALESCE(is_outbound,0) = 0")) {
            ps.setInt(1, regiMaxId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "uj count", ex);
        }
        return 0;
    }

    /**
     * @param hangosUzenet felhasználó kattintott-e — akkor info sor is megy.
     */
    private void imapSzinkron(boolean hangosUzenet) {
        String host = getBeallitas("email_imap_host");
        String user = getBeallitas("email_imap_user");
        String pass = getBeallitas("email_imap_password");
        if (host.isEmpty() || user.isEmpty()) {
            if (hangosUzenet) {
                mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés",
                        "Előbb állítsa be az IMAP adatokat a Beállításokban.");
            }
            return;
        }
        if (hangosUzenet) {
            mutatEmailErtesites(EmailErtesitesTipus.INFO, "Szinkronizálás",
                    "A levelek letöltése folyamatban…", null, 4200);
        }
        final boolean[] elkuldottMappaMegvan = {false};
        final int maxIdElotte = lekerMaxEmailCacheId();
        final String kivalasztottUid;
        final String kivalasztottMappa;
        int sr = tabla.getSelectedRow();
        if (sr >= 0 && sr < sorok.size()) {
            kivalasztottUid = sorok.get(sr).uid;
            kivalasztottMappa = sorok.get(sr).folder;
        } else {
            kivalasztottUid = null;
            kivalasztottMappa = null;
        }

        final List<String> syncHibak = new ArrayList<>();
        SwingWorker<Void, Void> w = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Session session = Session.getInstance(imapKapcsolatProps());
                String portStr = getBeallitas("email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                Store store = null;
                try {
                    store = session.getStore("imaps");
                    store.connect(host, port, user, pass);
                    store = szinkronizalMappaBiztosan(fo, session, store, host, port, user, pass,
                            "INBOX", false, syncHibak);
                    String sentNev = null;
                    try {
                        if (store != null && store.isConnected()) {
                            sentNev = felderitElkuldottMappa(store);
                        }
                    } catch (Exception ex) {
                        logger.log(Level.WARNING, "Elküldött mappa felderítés", ex);
                        if (imapKapcsolatMegszakadt(ex)) {
                            try {
                                store = imapUjraKapcsolodik(session, store, host, port, user, pass);
                                sentNev = felderitElkuldottMappa(store);
                            } catch (Exception ex2) {
                                logger.log(Level.WARNING, "Elküldött mappa felderítés újra", ex2);
                            }
                        }
                    }
                    elkuldottMappaMegvan[0] = sentNev != null;
                    if (sentNev != null) {
                        store = szinkronizalMappaBiztosan(fo, session, store, host, port, user, pass,
                                sentNev, true, syncHibak);
                    }
                    try (Connection c = fo.mysql.getConnection()) {
                        propagalMunkaKapcsolatok(c);
                    }
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "IMAP", ex);
                    syncHibak.add(imapHibaFelhasznaloi(ex));
                } finally {
                    csendbenBezarStore(store);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "IMAP", ex);
                    if (hangosUzenet) {
                        mutatEmailErtesites(EmailErtesitesTipus.HIBA, "IMAP", imapHibaFelhasznaloi(ex));
                    }
                    return;
                }
                tablaAdatokBetoltese();
                fo.frissitEmailMenuJelzes();
                boolean visszaallitasSikerult = false;
                if (kivalasztottUid != null) {
                    for (int i = 0; i < sorok.size(); i++) {
                        RowRef rr = sorok.get(i);
                        boolean mappaOk = kivalasztottMappa == null
                                || kivalasztottMappa.equals(rr.folder);
                        if (mappaOk && kivalasztottUid.equals(rr.uid)) {
                            tabla.setRowSelectionInterval(i, i);
                            tabla.scrollRectToVisible(tabla.getCellRect(i, 1, true));
                            visszaallitasSikerult = true;
                            break;
                        }
                    }
                    if (!visszaallitasSikerult) {
                        tabla.clearSelection();
                        torzsBetoltKivalasztott();
                    }
                }
                int ujDb = szamolUjLevelek(maxIdElotte);
                if (ujDb > 0) {
                    mutatUjLevelekToast(ujDb);
                }
                if (hangosUzenet) {
                    if (syncHibak.isEmpty()) {
                        mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Szinkronizálás",
                                "A levelek szinkronizálva lettek.");
                    } else {
                        mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Szinkronizálás",
                                "A szinkron részben sikerült.",
                                String.join("\n", syncHibak), 9000);
                    }
                    if (!elkuldottMappaMegvan[0]) {
                        mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Elküldött levelek",
                                "Nem található elküldött mappa az IMAP-on.",
                                "Adja meg kézzel a „IMAP elküldött mappa” mezőt a Beállításokban (pl. Sent, [Gmail]/Sent Mail).",
                                9000);
                    }
                } else if (!syncHibak.isEmpty()) {
                    logger.log(Level.WARNING, "IMAP csendes szinkron hibák: " + String.join(" | ", syncHibak));
                }
            }
        };
        w.execute();
    }

    private String htmlUzenetSorok(String s) {
        if (s == null) {
            return "";
        }
        return escapeHtml(s).replace("\n", "<br>");
    }

    /**
     * Gomb nélküli, jobb alsó értesítés (mint az „új levél” toaszt).
     *
     * @param millis automatikus bezárás (ms)
     */
    private void mutatEmailErtesites(EmailErtesitesTipus tipus, String cim, String torzs, String alcim, int millis) {
        SwingUtilities.invokeLater(() -> {
            java.awt.Window parent = SwingUtilities.getWindowAncestor(EmailKezelo.this);
            JWindow w = new JWindow(parent);
            JPanel keret = new JPanel(new BorderLayout());
            keret.setOpaque(true);
            keret.setBackground(AppTheme.BG_CARD);
            keret.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(tipus.szegely, 2),
                    BorderFactory.createEmptyBorder(16, 20, 16, 20)));
            String cimHex = String.format("#%02x%02x%02x", tipus.cimSzin.getRed(), tipus.cimSzin.getGreen(),
                    tipus.cimSzin.getBlue());
            StringBuilder sb = new StringBuilder();
            sb.append("<html><div style='width:300px;font-family:Segoe UI;text-align:left'>");
            sb.append("<span style='font-size:16px;font-weight:bold;color:").append(cimHex).append("'>");
            sb.append(escapeHtml(cim != null ? cim : "")).append("</span><br><br>");
            sb.append("<span style='font-size:14px;color:#334155'>").append(htmlUzenetSorok(torzs)).append("</span>");
            if (alcim != null && !alcim.isEmpty()) {
                sb.append("<br><span style='font-size:12px;color:#94a3b8'>").append(htmlUzenetSorok(alcim))
                        .append("</span>");
            }
            sb.append("</div></html>");
            keret.add(new JLabel(sb.toString()), BorderLayout.CENTER);
            w.setContentPane(keret);
            w.pack();
            if (parent != null && parent.isShowing()) {
                int px = parent.getX() + parent.getWidth() - w.getWidth() - 24;
                int py = parent.getY() + parent.getHeight() - w.getHeight() - 48;
                w.setLocation(Math.max(parent.getX(), px), Math.max(parent.getY(), py));
            } else {
                java.awt.Toolkit tk = java.awt.Toolkit.getDefaultToolkit();
                java.awt.Dimension dim = tk.getScreenSize();
                w.setLocation(dim.width - w.getWidth() - 24, dim.height - w.getHeight() - 48);
            }
            w.setVisible(true);
            Timer bezar = new Timer(millis, ev -> w.dispose());
            bezar.setRepeats(false);
            bezar.start();
        });
    }

    private void mutatEmailErtesites(EmailErtesitesTipus tipus, String cim, String torzs, String alcim) {
        int ms = tipus == EmailErtesitesTipus.HIBA ? 9000 : 6000;
        mutatEmailErtesites(tipus, cim, torzs, alcim, ms);
    }

    private void mutatEmailErtesites(EmailErtesitesTipus tipus, String cim, String torzs) {
        mutatEmailErtesites(tipus, cim, torzs, (String) null);
    }

    private void mutatUjLevelekToast(int darab) {
        mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Új levelek", darab + " új üzenet érkezett.",
                "A lista frissült.", 5500);
    }

    private void upsertCache(String folder, String uid, String subj, String fromA, Date datum, String preview,
            boolean seenSzerver, String msgIdNorm, String inReplyToNorm, String referencesRaw, boolean kimenő)
            throws Exception {
        String sql = "INSERT INTO email_cache(folder_name, msg_uid, msg_subject, msg_from, msg_date, preview, is_seen, "
                + "msg_message_id, msg_in_reply_to, msg_references, is_outbound) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "msg_subject=VALUES(msg_subject), msg_from=VALUES(msg_from), msg_date=VALUES(msg_date), "
                + "preview=VALUES(preview), "
                + "is_seen=GREATEST(COALESCE(email_cache.is_seen,0), VALUES(is_seen)), "
                + "msg_message_id=VALUES(msg_message_id), msg_in_reply_to=VALUES(msg_in_reply_to), "
                + "msg_references=VALUES(msg_references), is_outbound=VALUES(is_outbound)";
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folder);
            ps.setString(2, uid);
            ps.setString(3, subj == null ? "" : subj);
            ps.setString(4, fromA == null ? "" : fromA);
            if (datum != null) {
                ps.setTimestamp(5, new Timestamp(datum.getTime()));
            } else {
                ps.setNull(5, java.sql.Types.TIMESTAMP);
            }
            ps.setString(6, preview == null ? "" : preview);
            ps.setInt(7, seenSzerver ? 1 : 0);
            ps.setString(8, msgIdNorm == null ? "" : msgIdNorm);
            ps.setString(9, inReplyToNorm == null ? "" : inReplyToNorm);
            ps.setString(10, referencesRaw == null ? "" : referencesRaw);
            ps.setInt(11, kimenő ? 1 : 0);
            ps.executeUpdate();
        }
    }

    private void szinkronizalMappa(Store store, String folderName, boolean kimen) throws Exception {
        szinkronizalMappaStatikusan(fo, store, folderName, kimen, new ImapSyncProgress());
    }

    /**
     * Gyakori IMAP „Elküldött” mappa nevek; opcionálisan {@code email_imap_sent_folder} beállítás.
     */
    private String felderitElkuldottMappa(Store store) {
        String manual = getBeallitas("email_imap_sent_folder").trim();
        if (!manual.isEmpty()) {
            try {
                Folder f = store.getFolder(manual);
                if (f.exists()) {
                    return manual;
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "email_imap_sent_folder", ex);
            }
        }
        String[] probak = {"Sent", "Sent Items", "INBOX.Sent", "[Gmail]/Sent Mail", "[Gmail]/Sent Messages",
                "Elküldött elemek", "Kimenő", "OUTBOX"};
        for (String p : probak) {
            try {
                Folder f = store.getFolder(p);
                if (f.exists()) {
                    return p;
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "sent try " + p, ex);
            }
        }
        try {
            List<String> talalt = new ArrayList<>();
            Folder root = store.getDefaultFolder();
            gyujtSentNevekRekurziv(root, talalt, 0);
            Collections.sort(talalt, Comparator.comparingInt(String::length));
            for (String path : talalt) {
                try {
                    Folder tryF = store.getFolder(path);
                    if (tryF.exists() && (tryF.getType() & Folder.HOLDS_MESSAGES) != 0) {
                        return path;
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "sent pick " + path, ex);
                }
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "IMAP elküldött mappa keresés", ex);
        }
        return null;
    }

    /** „sent”, „elküld”, „kimen” alú névű almappák — hierarchikus szerverekhez. */
    private void gyujtSentNevekRekurziv(Folder folder, List<String> talalt, int depth) throws MessagingException {
        if (depth > 18 || folder == null) {
            return;
        }
        String full = folder.getFullName();
        if (full != null && !full.isEmpty()) {
            String lower = full.toLowerCase(Locale.ROOT);
            if (lower.contains("sent") || lower.contains("elküld") || lower.contains("kimen")) {
                talalt.add(full);
            }
        }
        if (!folder.exists()) {
            return;
        }
        if ((folder.getType() & Folder.HOLDS_FOLDERS) == 0) {
            return;
        }
        Folder[] subs = folder.list("*");
        if (subs == null) {
            return;
        }
        for (Folder sub : subs) {
            try {
                gyujtSentNevekRekurziv(sub, talalt, depth + 1);
            } catch (MessagingException ex) {
                logger.log(Level.FINE, "mappa rekurzió", ex);
            }
        }
    }

    /** In-Reply-To / References alapján ugyanahhoz a munkához kötjük a válaszlánc minden tagját. */
    private void propagalMunkaKapcsolatok(java.sql.Connection c) throws java.sql.SQLException {
        for (int k = 0; k < 20; k++) {
            int frissitett;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE email_cache e INNER JOIN email_cache p "
                            + "ON e.msg_in_reply_to <> '' AND e.msg_in_reply_to = p.msg_message_id "
                            + "AND p.msg_message_id <> '' SET e.munka_id = p.munka_id "
                            + "WHERE e.munka_id IS NULL AND p.munka_id IS NOT NULL")) {
                frissitett = ps.executeUpdate();
            }
            if (frissitett == 0) {
                break;
            }
        }
        referencesAlapuMunkaToltes(c);
        for (int k = 0; k < 12; k++) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE email_cache e INNER JOIN email_cache p "
                            + "ON e.msg_in_reply_to <> '' AND e.msg_in_reply_to = p.msg_message_id "
                            + "AND p.msg_message_id <> '' SET e.munka_id = p.munka_id "
                            + "WHERE e.munka_id IS NULL AND p.munka_id IS NOT NULL")) {
                if (ps.executeUpdate() == 0) {
                    break;
                }
            }
        }
    }

    private void referencesAlapuMunkaToltes(java.sql.Connection c) throws java.sql.SQLException {
        try (PreparedStatement sel = c.prepareStatement(
                "SELECT id, msg_references FROM email_cache WHERE munka_id IS NULL "
                        + "AND msg_references IS NOT NULL AND CHAR_LENGTH(TRIM(msg_references)) > 0");
                ResultSet rs = sel.executeQuery()) {
            while (rs.next()) {
                int sorId = rs.getInt(1);
                String refs = rs.getString(2);
                Integer mid = munkaAzReferencesSzovegbol(c, refs);
                if (mid != null) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE email_cache SET munka_id=? WHERE id=?")) {
                        up.setInt(1, mid);
                        up.setInt(2, sorId);
                        up.executeUpdate();
                    }
                }
            }
        }
    }

    private Integer munkaAzReferencesSzovegbol(java.sql.Connection c, String refs) throws java.sql.SQLException {
        if (refs == null || refs.trim().isEmpty()) {
            return null;
        }
        Matcher mat = Pattern.compile("<([^<>]+@[^<>]+)>").matcher(refs);
        List<String> tokenek = new ArrayList<>();
        while (mat.find()) {
            tokenek.add(MessageExtra.normalizaltMessageId("<" + mat.group(1) + ">"));
        }
        for (int i = tokenek.size() - 1; i >= 0; i--) {
            Integer m = lekerMunkaMessageIdAlapjan(c, tokenek.get(i));
            if (m != null) {
                return m;
            }
        }
        return null;
    }

    private Integer lekerMunkaMessageIdAlapjan(java.sql.Connection c, String normId) throws java.sql.SQLException {
        if (normId == null || normId.isEmpty()) {
            return null;
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT munka_id FROM email_cache WHERE msg_message_id = ? AND munka_id IS NOT NULL LIMIT 1")) {
            ps.setString(1, normId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int v = rs.getInt(1);
                    if (!rs.wasNull()) {
                        return v;
                    }
                }
            }
        }
        return null;
    }

    private void munkahozRendeles() {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés", "Válasszon egy sort a táblázatból.");
            return;
        }
        RowRef rr = sorok.get(r);
        String mid = MunkaValasztoDialog.showDialog(SwingUtilities.getWindowAncestor(this), fo,
                "allapot='2'", "Munka párosítása");
        if (mid == null || mid.isEmpty()) {
            return;
        }
        try (Connection c = fo.mysql.getConnection();
                PreparedStatement ps = c.prepareStatement("UPDATE email_cache SET munka_id=? WHERE id=?")) {
            ps.setInt(1, Integer.parseInt(mid));
            ps.setInt(2, rr.dbId);
            ps.executeUpdate();
        } catch (Exception ex) {
            logger.log(Level.WARNING, "munka rendelés", ex);
            mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Levelezés", ex.getMessage());
            return;
        }
        try (Connection c = fo.mysql.getConnection()) {
            propagalMunkaKapcsolatok(c);
        } catch (Exception ex) {
            logger.log(Level.WARNING, "munka propagálás", ex);
        }
        tablaAdatokBetoltese();
    }

    private void mellekletekMentese() {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés", "Válasszon egy sort a táblázatból.");
            return;
        }
        RowRef rr = sorok.get(r);
        String mid = MunkaValasztoDialog.showDialog(SwingUtilities.getWindowAncestor(this), fo,
                "allapot='2'", "Munka mappa — mellékletek");
        if (mid == null || mid.isEmpty()) {
            return;
        }
        String gyoker = Funkciok.munkaGyokerMappa(fo, mid);
        if (gyoker == null) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Mellékletek",
                    "Nem található munka mappa (egyedi meghajtó / adatok).");
            return;
        }
        File dir = new File(gyoker + "Email_mellekletek");
        try {
            Files.createDirectories(dir.toPath());
        } catch (Exception ex) {
            mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Mellékletek", ex.getMessage());
            return;
        }

        SwingWorker<Void, Void> w = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                Session ses = imapSessionOlvas();
                Store store = ses.getStore("imaps");
                String host = getBeallitas("email_imap_host");
                String user = getBeallitas("email_imap_user");
                String pass = getBeallitas("email_imap_password");
                String portStr = getBeallitas("email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                store.connect(host, port, user, pass);
                Folder inbox = store.getFolder(rr.folder != null ? rr.folder : "INBOX");
                inbox.open(Folder.READ_ONLY);
                UIDFolder uf = (UIDFolder) inbox;
                long uid = Long.parseLong(rr.uid);
                Message msg = uf.getMessageByUID(uid);
                MessageExtra.saveAttachments(msg, dir);
                inbox.close(false);
                store.close();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Mellékletek",
                            "A fájlok mentve lettek.", dir.getAbsolutePath());
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "melléklet", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Mellékletek", t.getMessage());
                }
            }
        };
        w.execute();
    }

    private void emailTorles() {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés", "Válasszon egy sort a táblázatból.");
            return;
        }
        RowRef rr = sorok.get(r);
        String targy = tableModel.getValueAt(r, 3) != null ? tableModel.getValueAt(r, 3).toString() : "";
        int ok = JOptionPane.showConfirmDialog(this,
                "Törli a kiválasztott e-mailt a szerverről és a helyi listából?\n\n" + targy,
                "E-mail törlése", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }

        SwingWorker<Void, Void> w = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                Session ses = imapSessionOlvas();
                try (Store store = ses.getStore("imaps")) {
                    String host = getBeallitas("email_imap_host");
                    String user = getBeallitas("email_imap_user");
                    String pass = getBeallitas("email_imap_password");
                    String portStr = getBeallitas("email_imap_port");
                    int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                    store.connect(host, port, user, pass);
                    Folder folder = store.getFolder(rr.folder != null ? rr.folder : "INBOX");
                    if (!folder.exists()) {
                        torolEmailCacheSor(rr.dbId);
                        return null;
                    }
                    folder.open(Folder.READ_WRITE);
                    try {
                        UIDFolder uf = (UIDFolder) folder;
                        Message msg = uf.getMessageByUID(Long.parseLong(rr.uid));
                        if (msg != null) {
                            msg.setFlag(Flags.Flag.DELETED, true);
                        }
                    } finally {
                        folder.close(true);
                    }
                }
                torolEmailCacheSor(rr.dbId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    tabla.clearSelection();
                    tablaAdatokBetoltese();
                    torzsBetoltKivalasztott();
                    fo.frissitEmailMenuJelzes();
                    mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Levelezés", "Az e-mail törölve lett.");
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "email torles", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Levelezés",
                            "A törlés nem sikerült: " + t.getMessage());
                }
            }
        };
        w.execute();
    }

    private Session imapSessionOlvas() {
        return Session.getInstance(imapKapcsolatProps());
    }

    private void valaszAblak() {
        int r = tabla.getSelectedRow();
        if (r < 0 || r >= sorok.size()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Levelezés", "Válasszon egy sort a táblázatból.");
            return;
        }
        RowRef rr = sorok.get(r);
        mutatEmailErtesites(EmailErtesitesTipus.INFO, "Válasz", "A válasz adatok betöltése…", null, 3800);
        SwingWorker<PrepReply, Void> prep = new SwingWorker<PrepReply, Void>() {
            @Override
            protected PrepReply doInBackground() throws Exception {
                Session is = imapSessionOlvas();
                Store store = is.getStore("imaps");
                String host = getBeallitas("email_imap_host");
                String user = getBeallitas("email_imap_user");
                String pass = getBeallitas("email_imap_password");
                String portStr = getBeallitas("email_imap_port");
                int port = portStr.isEmpty() ? 993 : Integer.parseInt(portStr);
                store.connect(host, port, user, pass);
                Folder inbox = null;
                try {
                    inbox = store.getFolder(rr.folder != null ? rr.folder : "INBOX");
                    inbox.open(Folder.READ_ONLY);
                    UIDFolder uf = (UIDFolder) inbox;
                    MimeMessage orig = (MimeMessage) uf.getMessageByUID(Long.parseLong(rr.uid));
                    if (orig == null) {
                        throw new MessagingException("A kiválasztott levél nem található az IMAP mappában.");
                    }
                    MessageExtra.elokeszitTeljesUzenet(orig);

                    Address[] replyTo = orig.getReplyTo();
                    if (replyTo == null || replyTo.length == 0) {
                        replyTo = orig.getFrom();
                    }
                    InternetAddress[] cim = new InternetAddress[replyTo.length];
                    for (int i = 0; i < replyTo.length; i++) {
                        cim[i] = new InternetAddress(replyTo[i].toString());
                    }
                    String eredetiFelado = MessageExtra.felado(orig);
                    String eredetiTargy = MessageExtra.targy(orig);
                    MessageExtra.ExtractResult eredetiBody = MessageExtra.extractMailBody(orig);
                    String eredetiTorzs = MessageExtra.rovid(MessageExtra.aiPlainText(eredetiBody), 4000);
                    if (eredetiTorzs.isEmpty()) {
                        logger.log(Level.INFO, "Üres eredeti törzs AI/válasz előkészítéskor; folder="
                                + rr.folder + " uid=" + rr.uid + " ctype="
                                + MessageExtra.biztonsagosContentType(orig));
                    }
                    String ujTargy = EmailKezelo.reTargy(eredetiTargy);
                    String midFej = MessageExtra.fejlecElső(orig, "Message-ID");
                    String refFej = MessageExtra.referencesSor(orig);
                    return new PrepReply(cim, ujTargy, rr.munkaId, midFej, refFej,
                            eredetiFelado, eredetiTargy, eredetiTorzs);
                } finally {
                    csendbenBezarFolder(inbox);
                    csendbenBezarStore(store);
                }
            }

            @Override
            protected void done() {
                try {
                    PrepReply pr = get();
                    valaszFeluletMegjelenit(pr);
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "válasz prep", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatEmailErtesites(EmailErtesitesTipus.HIBA, "Válasz", "IMAP hiba: " + t.getMessage());
                }
            }
        };
        prep.execute();
    }

    private void aiValaszVazlat(PrepReply pr, JTextField tfTargy, JTextArea taSzoveg,
            JTextField tfAiUtasitas, JButton btnAiVazlat) {
        LocalAiApiServer aiServer = fo.getLocalAiApiServer();
        if (aiServer == null) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "AI vázlat",
                    "A helyi AI szolgáltatás nem érhető el.");
            return;
        }
        final String eredetiGombSzoveg = btnAiVazlat.getText();
        btnAiVazlat.setEnabled(false);
        btnAiVazlat.setText("AI dolgozik...");
        mutatEmailErtesites(EmailErtesitesTipus.INFO, "AI vázlat",
                "A választervezet készül…", "Az AI kérés mező tartalma iránymutatásként számít.", 3600);

        SwingWorker<Map<String, Object>, Void> aiWorker = new SwingWorker<Map<String, Object>, Void>() {
            @Override
            protected Map<String, Object> doInBackground() {
                Map<String, Object> payload = new HashMap<>();
                payload.put("reply_subject", tfTargy.getText().trim());
                payload.put("original_subject", pr.eredetiTargy);
                payload.put("original_from", pr.eredetiFelado);
                String eredetiTorzs = pr.eredetiTorzs != null ? pr.eredetiTorzs.trim() : "";
                if (eredetiTorzs.isEmpty()) {
                    logger.log(Level.WARNING, "AI vázlat üres original_body-val indul; subject="
                            + pr.eredetiTargy);
                }
                payload.put("original_body", eredetiTorzs);
                payload.put("recipient_name", elsoCimzettNev(pr.cimzettek));
                payload.put("sender_name", getEmailSenderDisplayName());
                payload.put("company_name", "Borota KFT");
                payload.put("job_name", lekerMunkaNev(pr.munkaId));
                payload.put("instruction", tfAiUtasitas.getText().trim());
                return aiServer.draftEmail(payload);
            }

            @Override
            protected void done() {
                btnAiVazlat.setEnabled(true);
                btnAiVazlat.setText(eredetiGombSzoveg);
                try {
                    Map<String, Object> draft = get();
                    String ujTargy = text(draft.get("subject"));
                    String ujTorzs = text(draft.get("body"));
                    String aiSource = text(draft.get("ai_source"));
                    String note = text(draft.get("note"));
                    if (ujTargy.isEmpty() && ujTorzs.isEmpty()) {
                        mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "AI vázlat",
                                "Nem érkezett használható választervezet.",
                                note.isEmpty() ? LocalAiApiServer.EMAIL_AI_KEY_HINT_HU : note, 8000);
                        return;
                    }
                    if (!ujTargy.isEmpty()) {
                        tfTargy.setText(ujTargy);
                    }
                    if (!ujTorzs.isEmpty()) {
                        taSzoveg.setText(ujTorzs);
                        taSzoveg.setCaretPosition(0);
                    }
                    if ("fallback-email".equals(aiSource)) {
                        mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "AI vázlat",
                                "Sablon válasz készült (felhős AI nélkül).",
                                note.isEmpty() ? LocalAiApiServer.EMAIL_AI_KEY_HINT_HU : note, 9000);
                    } else {
                        mutatEmailErtesites(EmailErtesitesTipus.SIKER, "AI vázlat",
                                "A választervezet elkészült.", aiSource, 4200);
                    }
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "AI email vázlat", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatEmailErtesites(EmailErtesitesTipus.HIBA, "AI vázlat",
                            "Nem sikerült elkészíteni a tervezetet: " + text(t.getMessage()));
                }
            }
        };
        aiWorker.execute();
    }

    private void valaszFeluletMegjelenit(PrepReply pr) {
        java.awt.Window win = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(win, "Válasz levél", java.awt.Dialog.ModalityType.APPLICATION_MODAL);

        String smtpUserStr = getBeallitas("email_smtp_user");
        if (smtpUserStr.isEmpty()) {
            smtpUserStr = getBeallitas("email_imap_user");
        }
        JLabel feladoSor = new JLabel();
        feladoSor.setFont(AppTheme.FONT_NORMAL);
        feladoSor.setForeground(AppTheme.TEXT_SECONDARY);
        feladoSor.setText("Feladó: " + getEmailSenderDisplayName() + " <" + smtpUserStr + ">");

        JTextField tfCim = new JTextField();
        for (InternetAddress ia : pr.cimzettek) {
            String egy = ia.toUnicodeString();
            tfCim.setText(tfCim.getText().isEmpty() ? egy : tfCim.getText() + ", " + egy);
        }
        tfCim.setEditable(false);
        tfCim.setFont(AppTheme.FONT_NORMAL);
        tfCim.setBackground(AppTheme.BG_CARD);
        tfCim.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        JTextField tfTargy = new JTextField(pr.targy, 48);
        tfTargy.setFont(AppTheme.FONT_NORMAL);

        JTextField tfAiUtasitas = new JTextField();
        tfAiUtasitas.setFont(AppTheme.FONT_NORMAL);
        tfAiUtasitas.setToolTipText("Példa: írj rövid, udvarias választ és kérj visszajelzést a határidőről.");

        JTextArea taSzoveg = new JTextArea(12, 52);
        taSzoveg.setLineWrap(true);
        taSzoveg.setWrapStyleWord(true);
        taSzoveg.setFont(AppTheme.FONT_NORMAL);
        taSzoveg.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        List<File> mellekletek = new ArrayList<>();
        DefaultListModel<String> mellekModel = new DefaultListModel<>();
        JList<String> mellekLista = new JList<>(mellekModel);
        mellekLista.setVisibleRowCount(4);
        mellekLista.setFont(AppTheme.FONT_NORMAL);
        Runnable mellekFrissit = () -> {
            mellekModel.clear();
            for (File f : mellekletek) {
                mellekModel.addElement(f.getName());
            }
        };

        JButton btnMellek = new JButton("Melléklet…");
        JButton btnMunkaFajl = new JButton("Munka fájlok…");
        btnMunkaFajl.setEnabled(pr.munkaId != null);
        JButton btnMellekTorol = new JButton("Melléklet eltávolítása");
        JPanel mellekGombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        mellekGombok.setOpaque(false);
        mellekGombok.add(btnMellek);
        mellekGombok.add(btnMunkaFajl);
        mellekGombok.add(btnMellekTorol);

        btnMellek.addActionListener(e -> {
            JFileChooser ch = new JFileChooser();
            ch.setMultiSelectionEnabled(true);
            ch.setDialogTitle("Mellékletek kiválasztása");
            if (ch.showOpenDialog(dlg) == JFileChooser.APPROVE_OPTION) {
                File[] sel = ch.getSelectedFiles();
                for (File f : sel) {
                    if (f != null && f.isFile()) {
                        mellekletek.add(f);
                    }
                }
                mellekFrissit.run();
            }
        });
        btnMunkaFajl.addActionListener(e -> {
            if (pr.munkaId == null) {
                return;
            }
            valaszMunkaFajlValaszto(dlg, pr.munkaId, mellekletek, mellekFrissit);
        });
        btnMellekTorol.addActionListener(e -> {
            int i = mellekLista.getSelectedIndex();
            if (i >= 0 && i < mellekletek.size()) {
                mellekletek.remove(i);
                mellekFrissit.run();
            }
        });

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.BG_APP);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        form.add(feladoSor, g);
        g.gridy = 1;
        g.gridwidth = 1;
        g.weightx = 0;
        JLabel lc = new JLabel("Címzett");
        lc.setFont(AppTheme.FONT_STRONG);
        form.add(lc, g);
        g.gridx = 1;
        g.weightx = 1;
        form.add(tfCim, g);
        g.gridy = 2;
        g.gridx = 0;
        g.weightx = 0;
        JLabel lt = new JLabel("Tárgy");
        lt.setFont(AppTheme.FONT_STRONG);
        form.add(lt, g);
        g.gridx = 1;
        g.weightx = 1;
        form.add(tfTargy, g);
        g.gridy = 3;
        g.gridx = 0;
        g.weightx = 0;
        JLabel lai = new JLabel("AI kérés");
        lai.setFont(AppTheme.FONT_STRONG);
        form.add(lai, g);
        g.gridx = 1;
        g.weightx = 1;
        form.add(tfAiUtasitas, g);
        g.gridy = 4;
        g.gridx = 0;
        g.gridwidth = 2;
        JLabel lm = new JLabel("Mellékletek");
        lm.setFont(AppTheme.FONT_STRONG);
        form.add(lm, g);
        g.gridy = 5;
        form.add(mellekGombok, g);
        g.gridy = 6;
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 0.3;
        form.add(new JScrollPane(mellekLista), g);
        g.gridy = 7;
        g.weighty = 1;
        form.add(new JScrollPane(taSzoveg), g);

        JButton btnAiVazlat = new JButton("AI vázlat");
        btnAiVazlat.setToolTipText("Az AI kérés mezőben adhatsz plusz utasítást a tervezethez.");
        JButton btnKuld = new JButton("Küldés");
        JButton btnMegse = new JButton("Mégse");
        JPanel also = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        also.setOpaque(false);
        also.add(btnAiVazlat);
        also.add(btnMegse);
        also.add(btnKuld);

        JPanel gy = new JPanel(new BorderLayout(8, 8));
        gy.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        gy.setBackground(AppTheme.BG_APP);
        gy.add(form, BorderLayout.CENTER);
        gy.add(also, BorderLayout.SOUTH);
        dlg.setContentPane(gy);
        dlg.pack();
        dlg.setMinimumSize(dlg.getSize());
        dlg.setLocationRelativeTo(win);

        btnMegse.addActionListener(e -> dlg.dispose());
        btnAiVazlat.addActionListener(e -> aiValaszVazlat(pr, tfTargy, taSzoveg, tfAiUtasitas, btnAiVazlat));
        btnKuld.addActionListener(e -> {
            String szoveg = taSzoveg.getText();
            if (szoveg.trim().isEmpty()) {
                mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Válasz", "Írjon szöveget a válaszhoz.");
                return;
            }
            String targyKuld = tfTargy.getText().trim();
            dlg.dispose();
            valaszKuldesSmtp(pr.cimzettek, targyKuld, szoveg, mellekletek,
                    pr.eredetiMessageIdFejlec, pr.eredetiReferencesFejlec);
        });
        dlg.setVisible(true);
    }

    /**
     * A munka OneDrive alatti mappájából több fájl kiválasztása (ugyanaz a szerkezet, mint a munka adatlapon).
     */
    private void valaszMunkaFajlValaszto(JDialog szulo, int munkaId, List<File> celLista, Runnable listaFrissit) {
        File gyoker = munkaGyokerKonyvtar(munkaId);
        if (gyoker == null || !gyoker.isDirectory()) {
            mutatEmailErtesites(EmailErtesitesTipus.FIGYELMEZTETES, "Munka fájlok",
                    "Ehhez a munkához nem található dokumentummappa (egyedi meghajtó / munka adatok).");
            return;
        }
        List<File> osszes = new ArrayList<>();
        List<String> cimkek = new ArrayList<>();
        gyujtFajlokMunkabol(gyoker, gyoker, osszes, cimkek, 0);
        if (osszes.isEmpty()) {
            mutatEmailErtesites(EmailErtesitesTipus.INFO, "Munka fájlok", "A munka mappájában nincs fájl.");
            return;
        }
        JDialog vd = new JDialog(szulo, "Munka fájlok hozzáadása", true);
        DefaultListModel<String> mod = new DefaultListModel<>();
        for (String c : cimkek) {
            mod.addElement(c);
        }
        JList<String> lst = new JList<>(mod);
        lst.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        vd.add(new JScrollPane(lst), BorderLayout.CENTER);
        JPanel vp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("Hozzáadás");
        JButton megse = new JButton("Mégse");
        vp.add(megse);
        vp.add(ok);
        vd.add(vp, BorderLayout.SOUTH);
        vd.pack();
        vd.setMinimumSize(vd.getSize());
        vd.setLocationRelativeTo(szulo);
        megse.addActionListener(e -> vd.dispose());
        ok.addActionListener(e -> {
            int[] ix = lst.getSelectedIndices();
            for (int idx : ix) {
                if (idx >= 0 && idx < osszes.size()) {
                    File f = osszes.get(idx);
                    boolean van = false;
                    for (File v : celLista) {
                        if (v != null && f.getAbsolutePath().equals(v.getAbsolutePath())) {
                            van = true;
                            break;
                        }
                    }
                    if (!van) {
                        celLista.add(f);
                    }
                }
            }
            listaFrissit.run();
            vd.dispose();
        });
        vd.setVisible(true);
    }

    private File munkaGyokerKonyvtar(int munkaId) {
        String od = fo.one_drive;
        if (od == null || od.isEmpty()) {
            return null;
        }
        String esc = String.valueOf(munkaId).replace("'", "''");
        String mappaNev = fo.mysql.Leker("munkak", "mappa_nev", "WHERE id='" + esc + "'");
        String genId = fo.mysql.Leker("munkak", "general", "WHERE id='" + esc + "'");
        if (mappaNev == null || mappaNev.isEmpty() || genId == null || genId.isEmpty()) {
            return null;
        }
        String genMappa = fo.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='" + genId.replace("'", "''") + "'");
        if (genMappa == null || genMappa.isEmpty()) {
            return null;
        }
        if (!od.endsWith(File.separator)) {
            od = od + File.separator;
        }
        return new File(od + "Munkák" + File.separator + genMappa + File.separator + mappaNev);
    }

    private static void gyujtFajlokMunkabol(File gyoker, File dir, List<File> fajlok, List<String> cimkek, int melyseg) {
        if (melyseg > 24) {
            return;
        }
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        File[] lista = dir.listFiles();
        if (lista == null) {
            return;
        }
        for (File f : lista) {
            if (f == null) {
                continue;
            }
            if ("desktop.ini".equalsIgnoreCase(f.getName())) {
                continue;
            }
            if (f.isDirectory()) {
                gyujtFajlokMunkabol(gyoker, f, fajlok, cimkek, melyseg + 1);
            } else if (f.isFile()) {
                fajlok.add(f);
                String rel = gyoker.toPath().relativize(f.toPath()).toString().replace('\\', '/');
                cimkek.add(rel);
            }
        }
    }

    private void valaszKuldesSmtp(InternetAddress[] cimzettek, String targy, String szoveg, List<File> mellekletek,
            String eredetiMessageIdFejlec, String eredetiReferencesFejlec) {
        SwingWorker<Void, Void> w = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                String user = getBeallitas("email_imap_user");
                String pass = getBeallitas("email_imap_password");

                String shost = getBeallitas("email_smtp_host");
                if (shost == null || shost.trim().isEmpty()) {
                    throw new IllegalStateException("SMTP kiszolgáló nincs beállítva (Levelezés beállítások).");
                }
                String smtpUserStr = getBeallitas("email_smtp_user");
                if (smtpUserStr.isEmpty()) {
                    smtpUserStr = user;
                }
                String smtpPassStr = getBeallitas("email_smtp_password");
                if (smtpPassStr.isEmpty()) {
                    smtpPassStr = pass;
                }
                final String authUser = smtpUserStr;
                final String authPass = smtpPassStr;
                String spPortStr = getBeallitas("email_smtp_port");
                int sport = spPortStr.isEmpty() ? 587 : Integer.parseInt(spPortStr);

                Properties sprops = new Properties();
                sprops.put("mail.smtp.host", shost);
                sprops.put("mail.smtp.port", String.valueOf(sport));
                sprops.put("mail.smtp.auth", "true");
                smtpKapcsolatJelleg(sprops, sport, shost);
                Session ss = Session.getInstance(sprops, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(authUser, authPass);
                    }
                });
                String displayNev = getEmailSenderDisplayName();
                InternetAddress fromAddr;
                try {
                    fromAddr = new InternetAddress(authUser, displayNev, "UTF-8");
                } catch (Exception ex) {
                    fromAddr = new InternetAddress(authUser);
                }
                MimeMessage out = new MimeMessage(ss);
                out.setFrom(fromAddr);
                out.setRecipients(Message.RecipientType.TO, cimzettek);
                out.setSubject(targy == null ? "" : targy, "UTF-8");
                if (eredetiMessageIdFejlec != null && !eredetiMessageIdFejlec.trim().isEmpty()) {
                    String parentId = MessageExtra.messageIdZarojelekkel(eredetiMessageIdFejlec.trim());
                    out.setHeader("In-Reply-To", parentId);
                    StringBuilder refs = new StringBuilder();
                    if (eredetiReferencesFejlec != null && !eredetiReferencesFejlec.trim().isEmpty()) {
                        refs.append(eredetiReferencesFejlec.trim()).append(' ');
                    }
                    refs.append(parentId);
                    out.setHeader("References", refs.toString().trim());
                }
                if (mellekletek == null || mellekletek.isEmpty()) {
                    out.setText(szoveg, "UTF-8", "plain");
                } else {
                    MimeMultipart mp = new MimeMultipart();
                    MimeBodyPart szovegResz = new MimeBodyPart();
                    szovegResz.setText(szoveg, "UTF-8");
                    mp.addBodyPart(szovegResz);
                    for (File f : mellekletek) {
                        if (f == null || !f.isFile()) {
                            continue;
                        }
                        MimeBodyPart att = new MimeBodyPart();
                        att.attachFile(f);
                        att.setFileName(MimeUtility.encodeText(f.getName(), "UTF-8", null));
                        mp.addBodyPart(att);
                    }
                    out.setContent(mp);
                }
                Transport.send(out);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    mutatEmailErtesites(EmailErtesitesTipus.SIKER, "Levelezés", "A válasz elküldve.");
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "válasz smtp", ex);
                    Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                    mutatEmailErtesites(EmailErtesitesTipus.HIBA, "SMTP", t.getMessage());
                }
            }
        };
        w.execute();
    }

    /**
     * 465: SSL már a kapcsolatfelvételnél (implicit TLS). 587: STARTTLS után.
     */
    private static void smtpKapcsolatJelleg(Properties p, int port, String host) {
        if (port == 465) {
            p.put("mail.smtp.ssl.enable", "true");
            p.put("mail.smtp.starttls.enable", "false");
            if (host != null && !host.isEmpty()) {
                p.put("mail.smtp.ssl.trust", host);
            }
        } else {
            p.put("mail.smtp.starttls.enable", "true");
            p.put("mail.smtp.ssl.enable", "false");
        }
    }

    private static String reTargy(String subj) {
        if (subj == null || subj.trim().isEmpty()) {
            return "Re: ";
        }
        String s = MessageExtra.decodeRfc2047Header(subj.trim());
        if (s.regionMatches(true, 0, "re:", 0, 3)) {
            return s;
        }
        return "Re: " + s;
    }

    /** Segédosztály üzenet szövegéhez és mellékletekhez. */
    static final class MessageExtra {

        static String fejlecElső(Message m, String nev) throws MessagingException {
            String[] h = m.getHeader(nev);
            if (h == null || h.length == 0 || h[0] == null) {
                return "";
            }
            return h[0].trim();
        }

        /** RFC Message-ID összehasonlításra: szögletes zárójel nélkül, kisbetű. */
        static String normalizaltMessageId(String raw) {
            if (raw == null || raw.isEmpty()) {
                return "";
            }
            String s = raw.trim();
            int a = s.indexOf('<');
            int b = s.lastIndexOf('>');
            if (a >= 0 && b > a) {
                s = s.substring(a + 1, b);
            }
            return s.trim().toLowerCase(Locale.ROOT);
        }

        static String messageIdZarojelekkel(String raw) {
            if (raw == null || raw.isEmpty()) {
                return "";
            }
            String s = raw.trim();
            if (!s.startsWith("<")) {
                return "<" + s + ">";
            }
            return s;
        }

        static String elsoInReplyToNormalizalt(Message m) throws MessagingException {
            String irt = fejlecElső(m, "In-Reply-To");
            if (irt.isEmpty()) {
                return "";
            }
            Matcher mat = Pattern.compile("<([^>]+)>").matcher(irt);
            if (mat.find()) {
                return normalizaltMessageId("<" + mat.group(1) + ">");
            }
            return normalizaltMessageId(irt);
        }

        static String referencesSor(Message m) throws MessagingException {
            String[] h = m.getHeader("References");
            if (h == null || h.length == 0) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (String s : h) {
                if (s != null && !s.trim().isEmpty()) {
                    if (sb.length() > 0) {
                        sb.append(' ');
                    }
                    sb.append(s.trim());
                }
            }
            return sb.toString();
        }

        static final class ExtractResult {
            final boolean html;
            final String text;

            ExtractResult(boolean html, String text) {
                this.html = html;
                this.text = text != null ? text : "";
            }
        }

        static final class CsomagoltMelleklet {
            final File fajl;
            final String nev;

            CsomagoltMelleklet(File fajl, String nev) {
                this.fajl = fajl;
                this.nev = nev;
            }
        }

        static final class PreviewPackage {
            final String html;
            final String fallbackHtml;
            final List<CsomagoltMelleklet> mellekletek;

            PreviewPackage(String html, String fallbackHtml, List<CsomagoltMelleklet> mellekletek) {
                this.html = html;
                this.fallbackHtml = fallbackHtml;
                this.mellekletek = mellekletek != null ? mellekletek : Collections.emptyList();
            }
        }

        /** RFC 2047 encoded-word: {@code =?charset?[BbQq]?…?=}, B és Q encoding. */
        private static final Pattern RFC2047_ENCODED_WORD = Pattern.compile(
                "=\\?([^?\\s]+)\\?([bBqQ])\\?([^?]*)\\?=");

        /**
         * Fejléc (tárgy, feladó) RFC 2047 dekódolása — működik ragasztott encoded-wordnél is
         * (pl. {@code El=?UTF-8?B?w6lyaGV0…?=}).
         */
        static String decodeRfc2047Header(String raw) {
            if (raw == null || raw.isEmpty()) {
                return "";
            }
            String cur = raw.trim();
            // Szomszédos encoded-wordök közötti whitespace összevonása (RFC 2047)
            cur = cur.replaceAll("(\\?=)\\s+(=\\?)", "$1$2");
            for (int pass = 0; pass < 8; pass++) {
                Matcher m = RFC2047_ENCODED_WORD.matcher(cur);
                if (!m.find()) {
                    break;
                }
                StringBuffer sb = new StringBuffer();
                m.reset();
                boolean any = false;
                while (m.find()) {
                    String word = m.group(0);
                    String decoded = word;
                    try {
                        decoded = MimeUtility.decodeWord(word);
                    } catch (Exception ex1) {
                        try {
                            decoded = MimeUtility.decodeText(word);
                        } catch (Exception ex2) {
                            decoded = word;
                        }
                    }
                    if (!decoded.equals(word)) {
                        any = true;
                    }
                    m.appendReplacement(sb, Matcher.quoteReplacement(decoded));
                }
                m.appendTail(sb);
                String next = sb.toString();
                if (!any || next.equals(cur)) {
                    cur = next;
                    break;
                }
                cur = next;
            }
            try {
                String viaMime = MimeUtility.decodeText(cur);
                if (viaMime != null && !viaMime.isEmpty()) {
                    cur = viaMime;
                }
            } catch (Exception ignored) {
            }
            try {
                cur = dekodoltEncodedWordLanc(cur);
            } catch (Exception ignored) {
            }
            return cur;
        }

        static String targy(Message m) throws Exception {
            String s = m.getSubject();
            if (s == null) {
                return "";
            }
            return decodeRfc2047Header(s);
        }

        static String felado(Message m) throws Exception {
            Address[] a = m.getFrom();
            if (a == null || a.length == 0) {
                return "";
            }
            if (a[0] instanceof InternetAddress) {
                InternetAddress ia = (InternetAddress) a[0];
                String personal = ia.getPersonal();
                String addr = ia.getAddress();
                if (personal != null && !personal.isEmpty()) {
                    personal = decodeRfc2047Header(personal);
                    return personal + " <" + (addr != null ? addr : "") + ">";
                }
                return addr != null ? addr : ia.toString();
            }
            return decodeRfc2047Header(a[0].toString());
        }

        /** Outlook / Word HTML gyakran üresen jelenik meg JEditorPane-ben; ha van plain alternatíva, azt olvassuk. */
        static boolean outlookHtmlInkabbPlainnel(String htmlSzoveg) {
            if (htmlSzoveg == null || htmlSzoveg.length() < 80) {
                return false;
            }
            String h = htmlSzoveg.toLowerCase(Locale.ROOT);
            return h.contains("xmlns:v=\"urn:schemas-microsoft-com:vml\"")
                    || h.contains("xmlns:v='urn:schemas-microsoft-com:vml'")
                    || h.contains("urn:schemas-microsoft-com:office:office")
                    || h.contains("urn:schemas-microsoft-com:word")
                    || h.contains("generator\" content=\"microsoft word")
                    || h.contains("generator' content='microsoft word")
                    || h.contains("generator\" content=\"microsoft outlook");
        }

        private static int darab(String szoveg, String reszlet) {
            if (szoveg == null || szoveg.isEmpty() || reszlet == null || reszlet.isEmpty()) {
                return 0;
            }
            int count = 0;
            int from = 0;
            while (true) {
                int idx = szoveg.indexOf(reszlet, from);
                if (idx < 0) {
                    return count;
                }
                count++;
                from = idx + reszlet.length();
            }
        }

        /**
         * Több szolgáltató számlás / értesítős HTML-je technikailag szabályos, de a Swing HTML renderer
         * nem jeleníti meg stabilan. Ha van egyszerű plain-text alternatíva, azt érdemes preferálni.
         */
        static boolean templateHtmlInkabbPlainnel(String htmlSzoveg, String plainSzoveg) {
            if (htmlSzoveg == null || htmlSzoveg.length() < 120 || plainSzoveg == null || plainSzoveg.trim().isEmpty()) {
                return false;
            }
            String h = htmlSzoveg.toLowerCase(Locale.ROOT);
            int tableDb = darab(h, "<table");
            boolean transitionalDoctype = h.contains("xhtml 1.0 transitional");
            boolean sablonLayout = h.contains("background-color:#fafafa")
                    || h.contains("mc:edit")
                    || h.contains("width=\"600\"")
                    || h.contains("width='600'")
                    || h.contains("display: inline-block")
                    || h.contains("class=\"m_")
                    || h.contains("class='m_");
            boolean plainLenyegesenRovidebb = htmlSzoveg.length() > plainSzoveg.length() * 2;
            return plainLenyegesenRovidebb && (tableDb >= 4 || transitionalDoctype || sablonLayout);
        }

        static Charset charsetFromContentType(String rawCtype) {
            Charset alap = StandardCharsets.UTF_8;
            if (rawCtype == null) {
                return alap;
            }
            try {
                ContentType ct = new ContentType(rawCtype);
                String csName = ct.getParameter("charset");
                if (csName == null || csName.trim().isEmpty()) {
                    return alap;
                }
                String n = csName.trim().replace("\"", "");
                try {
                    return Charset.forName(n);
                } catch (Exception ex1) {
                    if ("iso-8859-2".equalsIgnoreCase(n) || "iso8859-2".equalsIgnoreCase(n)) {
                        return Charset.forName("ISO-8859-2");
                    }
                    return StandardCharsets.ISO_8859_1;
                }
            } catch (Exception ex) {
                return alap;
            }
        }

        static String biztonsagosContentType(Part p) {
            try {
                String ct = p != null ? p.getContentType() : null;
                return ct != null ? ct : "(null)";
            } catch (Exception ex) {
                return "(hiba: " + ex.getMessage() + ")";
            }
        }

        /** IMAP partial fetch / lazy load elkerülése megjelenítés és AI előtt. */
        static void elokeszitTeljesUzenet(Message msg) {
            if (msg == null) {
                return;
            }
            try {
                if (msg instanceof com.sun.mail.imap.IMAPMessage) {
                    ((com.sun.mail.imap.IMAPMessage) msg).setPeek(true);
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "IMAP peek", ex);
            }
            try {
                // Fejléc + méret kényszerítése; a tartalmat a későbbi extract tölti.
                msg.getContentType();
                msg.getSize();
            } catch (Exception ex) {
                logger.log(Level.FINE, "üzenet előkészítés", ex);
            }
        }

        static boolean mimeJelleg(Part p, String tipus) {
            try {
                if (p.isMimeType(tipus)) {
                    return true;
                }
            } catch (Exception ignored) {
            }
            try {
                String ct = p.getContentType();
                if (ct == null) {
                    return false;
                }
                String lower = ct.toLowerCase(Locale.ROOT);
                String elvart = tipus.toLowerCase(Locale.ROOT);
                if (elvart.endsWith("/*")) {
                    return lower.startsWith(elvart.substring(0, elvart.length() - 1));
                }
                return lower.startsWith(elvart);
            } catch (Exception ex) {
                return false;
            }
        }

        /** boundary="=_…" (Mozilla) idézőjelezése — unquoted =_ gyakran 0 részhez vezet. */
        static String normalizeMultipartContentType(String ct) {
            if (ct == null || ct.isBlank()) {
                return "multipart/mixed";
            }
            Matcher m = Pattern.compile("(?i)boundary\\s*=\\s*\"?([^\"\\s;]+)\"?").matcher(ct);
            if (!m.find()) {
                return ct;
            }
            String boundary = m.group(1).trim();
            if (boundary.isEmpty()) {
                return ct;
            }
            int semi = ct.indexOf(';');
            String media = (semi > 0 ? ct.substring(0, semi) : ct).trim();
            if (media.isEmpty()) {
                media = "multipart/mixed";
            }
            return media + "; boundary=\"" + boundary + "\"";
        }

        static String boundaryFromContentType(String ct) {
            if (ct == null) {
                return "";
            }
            try {
                String boundary = new ContentType(ct).getParameter("boundary");
                if (boundary != null && !boundary.trim().isEmpty()) {
                    return boundary.trim();
                }
            } catch (Exception ignored) {
            }
            Matcher m = Pattern.compile("(?is)boundary\\s*=\\s*(?:\"([^\"]+)\"|([^;\\r\\n\\s]+))").matcher(ct);
            if (!m.find()) {
                return "";
            }
            String boundary = m.group(1) != null ? m.group(1) : m.group(2);
            return boundary != null ? boundary.trim() : "";
        }

        static Multipart asMultipart(Part p) throws Exception {
            try {
                Object c = p.getContent();
                if (c instanceof Multipart) {
                    Multipart mp = (Multipart) c;
                    if (mp.getCount() > 0) {
                        return mp;
                    }
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "multipart getContent sikertelen, DataSource fallback", ex);
            }
            byte[] bytes;
            DataHandler dh = p.getDataHandler();
            if (dh != null && dh.getDataSource() != null) {
                try {
                    String fixedCt = normalizeMultipartContentType(
                            dh.getContentType() != null ? dh.getContentType() : p.getContentType());
                    try (InputStream dsIn = dh.getInputStream()) {
                        byte[] dsBytes = dsIn != null ? dsIn.readAllBytes() : new byte[0];
                        Multipart fromDs = new MimeMultipart(new ByteArrayDataSource(dsBytes, fixedCt));
                        if (fromDs.getCount() > 0) {
                            return fromDs;
                        }
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "MimeMultipart(DataSource) sikertelen", ex);
                }
            }
            try (InputStream is = p.getInputStream()) {
                bytes = is != null ? is.readAllBytes() : new byte[0];
            }
            String ct = normalizeMultipartContentType(p.getContentType());
            return new MimeMultipart(new ByteArrayDataSource(bytes, ct));
        }

        /**
         * Explicit attachment disposition → ne legyen levél törzs.
         * A Content-Type {@code name=} önmagában (disposition nélkül) gyakran a HTML törzs,
         * ezért azt nem tekintjük mellékletnek.
         */
        static boolean valodiMellekletResz(Part p) {
            if (p == null) {
                return false;
            }
            try {
                if (mimeJelleg(p, "multipart/*") || mimeJelleg(p, "message/rfc822")) {
                    return false;
                }
                String disp = null;
                try {
                    disp = p.getDisposition();
                } catch (Exception ignored) {
                }
                if (disp != null && disp.equalsIgnoreCase(Part.ATTACHMENT)) {
                    return true;
                }
            } catch (Exception ignored) {
            }
            return false;
        }

        static String mimeHeaderErtek(String headers, String name) {
            if (headers == null || name == null) {
                return null;
            }
            Matcher m = Pattern.compile("(?im)^" + Pattern.quote(name)
                    + "\\s*:\\s*([^\\r\\n]*(?:\\r?\\n[ \\t]+[^\\r\\n]*)*)")
                    .matcher(headers);
            if (!m.find()) {
                return null;
            }
            return m.group(1).replaceAll("\\r?\\n[ \\t]+", " ").trim();
        }

        static byte[] decodeTransferEncoding(byte[] raw, String encoding) {
            if (raw == null) {
                return new byte[0];
            }
            if (encoding == null || encoding.isBlank()) {
                return raw;
            }
            try {
                return MimeUtility.decode(new java.io.ByteArrayInputStream(raw), encoding.trim())
                        .readAllBytes();
            } catch (Exception ex) {
                return raw;
            }
        }

        static final class ManualMimeStats {
            int partCount;
            boolean rawFallbackSikeres;
            final Set<String> contentTypes = new LinkedHashSet<>();

            String rovidLeiras() {
                return "parts=" + partCount + ", contentTypes=" + contentTypes
                        + ", rawFallbackSikeres=" + rawFallbackSikeres;
            }
        }

        static int mimeHeaderVege(String raw) {
            int crlf = raw.indexOf("\r\n\r\n");
            int lf = raw.indexOf("\n\n");
            if (crlf >= 0 && (lf < 0 || crlf <= lf)) {
                return crlf + 4;
            }
            return lf >= 0 ? lf + 2 : -1;
        }

        static String mediaType(String contentType) {
            if (contentType == null || contentType.isBlank()) {
                return "text/plain";
            }
            try {
                return new ContentType(contentType).getBaseType().toLowerCase(Locale.ROOT);
            } catch (Exception ex) {
                int semi = contentType.indexOf(';');
                return (semi >= 0 ? contentType.substring(0, semi) : contentType)
                        .trim().toLowerCase(Locale.ROOT);
            }
        }

        static String trimMimePart(String part) {
            int start = 0;
            if (part.startsWith("\r\n")) {
                start = 2;
            } else if (part.startsWith("\n")) {
                start = 1;
            }
            int end = part.length();
            if (end >= start + 2 && part.substring(start, end).endsWith("\r\n")) {
                end -= 2;
            } else if (end > start && part.charAt(end - 1) == '\n') {
                end--;
            }
            return part.substring(start, end);
        }

        /**
         * Nyers MIME-entitás rekurzív feldolgozása. A {@code =_} boundary nem speciális
         * szintaxis, de több küldőnél a JavaMail lazy multipart parse 0 részt ad rá,
         * ezért itt pontos, sor eleji delimiterként kezeljük.
         */
        static void gyujtSzovegReszekRawEntity(byte[] raw, String inheritedContentType,
                List<String> plain, List<String> html, ManualMimeStats stats, int depth) {
            if (raw == null || raw.length == 0 || depth > 30) {
                return;
            }
            String entity = new String(raw, StandardCharsets.ISO_8859_1);
            int headerEnd = mimeHeaderVege(entity);
            String headers = "";
            String body = entity;
            if (headerEnd >= 0) {
                String candidate = entity.substring(0, headerEnd);
                if (Pattern.compile("(?im)^(?:content-type|content-transfer-encoding|content-disposition|mime-version)\\s*:")
                        .matcher(candidate).find()) {
                    headers = candidate;
                    body = entity.substring(headerEnd);
                }
            }

            String ownCt = mimeHeaderErtek(headers, "Content-Type");
            String contentType = ownCt != null && !ownCt.isBlank() ? ownCt : inheritedContentType;
            String type = mediaType(contentType);
            String disposition = mimeHeaderErtek(headers, "Content-Disposition");
            String encoding = mimeHeaderErtek(headers, "Content-Transfer-Encoding");
            stats.partCount++;
            stats.contentTypes.add(type);
            if (disposition != null
                    && disposition.toLowerCase(Locale.ROOT).contains("attachment")) {
                return;
            }

            byte[] bodyBytes = body.getBytes(StandardCharsets.ISO_8859_1);
            if (type.startsWith("multipart/")) {
                String boundary = boundaryFromContentType(contentType);
                if (boundary.isEmpty()) {
                    return;
                }
                Pattern delimiter = Pattern.compile("(?m)^--" + Pattern.quote(boundary)
                        + "(--)?[ \\t]*\\r?$");
                Matcher matcher = delimiter.matcher(body);
                int previousEnd = -1;
                boolean previousClosing = false;
                while (matcher.find()) {
                    if (previousEnd >= 0 && !previousClosing) {
                        String child = trimMimePart(body.substring(previousEnd, matcher.start()));
                        if (!child.isEmpty()) {
                            gyujtSzovegReszekRawEntity(
                                    child.getBytes(StandardCharsets.ISO_8859_1), null,
                                    plain, html, stats, depth + 1);
                        }
                    }
                    previousEnd = matcher.end();
                    previousClosing = matcher.group(1) != null;
                    if (previousClosing) {
                        break;
                    }
                }
                // Hibás, záró "--" nélküli leveleknél az utolsó rész se vesszen el.
                if (previousEnd >= 0 && !previousClosing && previousEnd < body.length()) {
                    String child = trimMimePart(body.substring(previousEnd));
                    if (!child.isEmpty()) {
                        gyujtSzovegReszekRawEntity(
                                child.getBytes(StandardCharsets.ISO_8859_1), null,
                                plain, html, stats, depth + 1);
                    }
                }
                return;
            }

            byte[] decoded = decodeTransferEncoding(bodyBytes, encoding);
            if ("message/rfc822".equals(type)) {
                gyujtSzovegReszekRawEntity(decoded, null, plain, html, stats, depth + 1);
                return;
            }
            if (!type.startsWith("text/") || "text/calendar".equals(type)) {
                return;
            }
            String text = new String(decoded, charsetFromContentType(contentType)).trim();
            if (text.isEmpty()) {
                return;
            }
            if ("text/html".equals(type)) {
                html.add(text);
            } else if ("text/plain".equals(type)) {
                plain.add(text);
            }
        }

        static void gyujtSzovegReszekManual(byte[] raw, String contentType,
                List<String> plain, List<String> html, ManualMimeStats stats) {
            int before = plain.size() + html.size();
            gyujtSzovegReszekRawEntity(raw, contentType, plain, html, stats, 0);
            stats.rawFallbackSikeres |= plain.size() + html.size() > before;
        }

        static byte[] teljesNyersMime(Part p) throws Exception {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (p instanceof MimeMessage) {
                ((MimeMessage) p).writeTo(out);
                return out.toByteArray();
            }
            if (p instanceof MimeBodyPart) {
                ((MimeBodyPart) p).writeTo(out);
                return out.toByteArray();
            }
            try (InputStream is = p.getInputStream()) {
                return is != null ? is.readAllBytes() : new byte[0];
            }
        }

        /** Szöveg/rész stream charset szerint — getContent üres/null esetén InputStream fallback. */
        static String readPartAsString(Part p) throws Exception {
            if (p == null) {
                return "";
            }
            Charset cs = charsetFromContentType(p.getContentType());
            try {
                Object c = p.getContent();
                if (c instanceof String) {
                    String s = (String) c;
                    if (s != null && !s.isEmpty()) {
                        return s;
                    }
                } else if (c instanceof InputStream) {
                    try (InputStream is = (InputStream) c) {
                        String s = new String(is.readAllBytes(), cs);
                        if (!s.isEmpty()) {
                            return s;
                        }
                    }
                } else if (c instanceof byte[]) {
                    String s = new String((byte[]) c, cs);
                    if (!s.isEmpty()) {
                        return s;
                    }
                } else if (c != null && !(c instanceof Multipart) && !(c instanceof Part)) {
                    String s = c.toString();
                    if (s != null && !s.isEmpty()) {
                        return s;
                    }
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "getContent szöveg olvasás", ex);
            }
            try (InputStream is = p.getInputStream()) {
                if (is != null) {
                    String s = new String(is.readAllBytes(), cs);
                    if (!s.isEmpty()) {
                        return s;
                    }
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "getInputStream szöveg olvasás", ex);
            }
            try {
                InputStream raw = null;
                String enc = null;
                if (p instanceof MimeBodyPart) {
                    MimeBodyPart mbp = (MimeBodyPart) p;
                    raw = mbp.getRawInputStream();
                    enc = mbp.getEncoding();
                } else if (p instanceof MimeMessage) {
                    MimeMessage mm = (MimeMessage) p;
                    raw = mm.getRawInputStream();
                    enc = mm.getEncoding();
                }
                if (raw != null) {
                    try (InputStream decoded = (enc != null && !enc.isBlank())
                            ? MimeUtility.decode(raw, enc) : raw) {
                        return new String(decoded.readAllBytes(), cs);
                    }
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "raw stream szöveg olvasás", ex);
            }
            return "";
        }

        /**
         * Összegyűjti a levél szöveges részeit (attachment / inline kép kihagyva).
         * Nested multipart/alternative és multipart/mixed (boundary="=_…") bejárva.
         */
        static void gyujtSzovegReszek(Part p, List<String> plain, List<String> html) throws Exception {
            if (p == null) {
                return;
            }
            if (mimeJelleg(p, "text/calendar")) {
                return;
            }
            if (mimeJelleg(p, "multipart/*")) {
                int beforePlain = plain.size();
                int beforeHtml = html.size();
                try {
                    Multipart mp = asMultipart(p);
                    for (int i = 0; i < mp.getCount(); i++) {
                        try {
                            gyujtSzovegReszek(mp.getBodyPart(i), plain, html);
                        } catch (Exception ex) {
                            logger.log(Level.FINE, "MIME rész kihagyva (szöveg)", ex);
                        }
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "multipart bejárás sikertelen", ex);
                }
                if (plain.size() == beforePlain && html.size() == beforeHtml) {
                    try {
                        byte[] raw;
                        try (InputStream is = p.getInputStream()) {
                            raw = is != null ? is.readAllBytes() : new byte[0];
                        }
                        gyujtSzovegReszekManual(raw, p.getContentType(), plain, html,
                                new ManualMimeStats());
                    } catch (Exception ex) {
                        logger.log(Level.FINE, "manual multipart bejárás", ex);
                    }
                }
                return;
            }
            if (mimeJelleg(p, "message/rfc822")) {
                try {
                    Object inner = p.getContent();
                    if (inner instanceof Part) {
                        gyujtSzovegReszek((Part) inner, plain, html);
                    } else if (inner instanceof InputStream) {
                        try (InputStream is = (InputStream) inner) {
                            MimeMessage nested = new MimeMessage(Session.getDefaultInstance(new Properties()), is);
                            gyujtSzovegReszek(nested, plain, html);
                        }
                    }
                } catch (Exception ex) {
                    logger.log(Level.FINE, "message/rfc822 kibontás", ex);
                }
                return;
            }
            if (valodiMellekletResz(p)) {
                return;
            }
            if (mimeJelleg(p, "text/html")) {
                String s = readPartAsString(p);
                if (!s.isEmpty()) {
                    html.add(s);
                }
                return;
            }
            if (mimeJelleg(p, "text/plain") || mimeJelleg(p, "text/*")) {
                String s = readPartAsString(p);
                if (!s.isEmpty()) {
                    if (mimeJelleg(p, "text/html")) {
                        html.add(s);
                    } else {
                        plain.add(s);
                    }
                }
            }
        }

        static ExtractResult extractMailBody(Part p) throws Exception {
            if (p == null) {
                return new ExtractResult(false, "");
            }
            List<String> plain = new ArrayList<>();
            List<String> html = new ArrayList<>();
            ManualMimeStats rawStats = new ManualMimeStats();
            try {
                gyujtSzovegReszek(p, plain, html);
            } catch (Exception ex) {
                logger.log(Level.WARNING, "Levél törzs gyűjtés hiba; ctype=" + biztonsagosContentType(p), ex);
            }
            if (plain.isEmpty() && html.isEmpty()) {
                try {
                    // A teljes writeTo stream őrzi meg a gyökér fejléceket és az eredeti
                    // base64/quoted-printable tartalmat; getInputStream ezt már dekódolhatja.
                    byte[] raw = teljesNyersMime(p);
                    gyujtSzovegReszekManual(raw, p.getContentType(), plain, html, rawStats);
                } catch (Exception ex) {
                    logger.log(Level.FINE, "extractMailBody manual fallback", ex);
                }
            }
            String plainSzoveg = plain.isEmpty() ? "" : String.join("\n\n", plain).trim();
            String htmlSzoveg = html.isEmpty() ? "" : html.get(html.size() - 1);
            // Plain preferált (megjelenítés + AI). HTML csak ha a plain üres / használhatatlan.
            if (!plainSzoveg.isEmpty()) {
                boolean plainTulRovid = plainSzoveg.length() < 40;
                boolean htmlErdemes = !htmlSzoveg.isEmpty() && htmlSzoveg.length() > 200
                        && !outlookHtmlInkabbPlainnel(htmlSzoveg)
                        && !templateHtmlInkabbPlainnel(htmlSzoveg, plainSzoveg);
                if (plainTulRovid && htmlErdemes) {
                    return new ExtractResult(true, htmlSzoveg);
                }
                return new ExtractResult(false, plainSzoveg);
            }
            if (!htmlSzoveg.isEmpty()) {
                return new ExtractResult(true, htmlSzoveg);
            }
            try {
                if (mimeJelleg(p, "text/html")) {
                    String s = readPartAsString(p);
                    if (!s.isEmpty()) {
                        return new ExtractResult(true, s);
                    }
                }
                if (mimeJelleg(p, "text/plain") || mimeJelleg(p, "text/*")) {
                    String s = readPartAsString(p);
                    if (!s.isEmpty()) {
                        return new ExtractResult(false, s);
                    }
                }
            } catch (Exception ex) {
                logger.log(Level.FINE, "extractMailBody közvetlen szöveg", ex);
            }
            logger.log(Level.INFO, "Üres levél törzs kinyerés után; Content-Type="
                    + biztonsagosContentType(p) + "; " + rawStats.rovidLeiras());
            return new ExtractResult(false, "");
        }

        /** Beágyazott HTML levél: középre igazítás felülírása olvasható bal szélével. */
        static String balraIgazitottTeljesHtml(String t) {
            if (t == null || t.isEmpty()) {
                return t;
            }
            String inj = "<style type=\"text/css\">html,body{margin:0;padding:12px;text-align:left !important;}"
                    + "body,body td,body th,body div,body p,body span{text-align:left !important;}"
                    + "table{margin-left:0 !important;margin-right:auto !important;}</style>";
            String lower = t.toLowerCase();
            int headEnd = lower.indexOf("</head>");
            if (headEnd >= 0) {
                return t.substring(0, headEnd) + inj + t.substring(headEnd);
            }
            int ihead = lower.indexOf("<head");
            if (ihead >= 0) {
                int gt = t.indexOf('>', ihead);
                if (gt > 0) {
                    return t.substring(0, gt + 1) + inj + t.substring(gt + 1);
                }
            }
            int ihtml = lower.indexOf("<html");
            if (ihtml >= 0) {
                int gt = t.indexOf('>', ihtml);
                if (gt > 0) {
                    return t.substring(0, gt + 1) + "<head><meta charset=\"UTF-8\"/>" + inj + "</head>" + t.substring(gt + 1);
                }
            }
            return "<html><head><meta charset=\"UTF-8\"/>" + inj + "</head><body style=\"text-align:left\">" + t
                    + "</body></html>";
        }

        /**
         * Avast sig-email / „Vírusmentes.www.avast.com” és Microsoft/clid
         * {@code <#m_…DAB4FAD8-…>} szemét eltávolítása a megjelenítendő törzsből.
         */
        static String tisztitLevelSzemet(String text) {
            if (text == null || text.isEmpty()) {
                return text == null ? "" : text;
            }
            String s = text;
            // HTML komment / bare Microsoft Outlook / clid jelölők
            s = s.replaceAll("(?is)<!--\\s*#?m_[^>]*DAB4FAD8[^>]*-->", " ");
            s = s.replaceAll("(?is)<#m_[^>\\s]*DAB4FAD8[^>]*>", " ");
            s = s.replaceAll("(?is)<#m_[0-9A-Fa-f\\-]{16,}[^>]*>", " ");
            s = s.replaceAll("(?is)\\{#m_[^}]*DAB4FAD8[^}]*\\}", " ");
            // Avast aláírás-linkek és szöveg
            s = s.replaceAll("(?is)<a\\b[^>]*avast\\.com/sig-email[^>]*>.*?</a>", " ");
            s = s.replaceAll("(?is)<[^>]+avast\\.com/sig-email[^>]*>", " ");
            s = s.replaceAll("(?is)https?://[^\\s\"'<>]*avast\\.com/sig-email[^\\s\"'<>]*", " ");
            s = s.replaceAll("(?is)\\b(?:Virus[- ]?free|V[ií]rusmentes)\\.?\\s*www\\.avast\\.com\\b[^\\s<>]*", " ");
            s = s.replaceAll("(?is)\\bV[ií]rusmentes\\.www\\.avast\\.com\\b[^\\s<>]*", " ");
            s = s.replaceAll("(?is)www\\.avast\\.com/sig-email[^\\s\"'<>]*", " ");
            // Maradék üres sorok
            s = s.replaceAll("[ \\t]+\\r?\\n", "\n");
            s = s.replaceAll("\\n{3,}", "\n\n");
            return s.trim();
        }

        static String toDisplayHtml(ExtractResult body) {
            if (body == null || body.text.isEmpty()) {
                return "<html><head><style>body{font-family:Segoe UI;padding:20px;color:#64748b;text-align:left;}"
                        + "</style></head>"
                        + "<body style=\"text-align:left\">(Nincs szöveges törzs.)</body></html>";
            }
            if (body.html) {
                String t = tisztitLevelSzemet(body.text.trim());
                if (t.toLowerCase().contains("<html")) {
                    return balraIgazitottTeljesHtml(t);
                }
                return "<html><head><meta charset='UTF-8'><style>"
                        + "body{font-family:Segoe UI,Helvetica,sans-serif;font-size:14px;line-height:1.5;margin:12px;"
                        + "color:#182029;text-align:left !important;}"
                        + "img,table{max-width:100%%;height:auto;}"
                        + "</style></head><body style=\"text-align:left\">" + t + "</body></html>";
            }
            String plain = linkifyEscapedPlainText(EmailKezelo.escapeHtml(normalizaltPlainMegjelenites(body.text)));
            return "<html><head><style>"
                    + "body{font-family:Segoe UI,Helvetica,sans-serif;font-size:14px;margin:16px;color:#182029;text-align:left;line-height:1.55;}"
                    + "a{color:#2563eb;text-decoration:none;}"
                    + "a:hover{text-decoration:underline;}"
                    + ".plain{white-space:normal;word-wrap:break-word;text-align:left;}"
                    + "</style></head><body style=\"text-align:left\"><div class='plain'>"
                    + plain.replace("\n", "<br>") + "</div></body></html>";
        }

        /**
         * Rendererhiba esetére egyszerű, saját stílusú változat. HTML levélnél is
         * szöveggé alakít, ezért küldői CSS nem tudja fehérre vagy rejtettre tenni.
         */
        static String toFallbackDisplayHtml(ExtractResult body) {
            if (body == null || body.text == null || body.text.trim().isEmpty()) {
                return toDisplayHtml(body);
            }
            String plain = body.html ? aiPlainText(body) : body.text;
            return toDisplayHtml(new ExtractResult(false, plain));
        }

        /**
         * Email HTML előkészítés rendererhez: charset/wrapper, script kikapcsolás,
         * távoli kép/CSS erőforrások blokkolása (ne töltsön agresszívan).
         */
        static String elokeszitBiztonsagosEmailHtml(String html) {
            if (html == null || html.isEmpty()) {
                return "<html><head><meta charset=\"UTF-8\"/></head><body></body></html>";
            }
            String s = html;
            s = s.replaceAll("(?is)<script[^>]*>.*?</script>", "");
            s = s.replaceAll("(?is)<script[^>]*/?>", "");
            s = s.replaceAll("(?is)<iframe[^>]*>.*?</iframe>", "");
            s = s.replaceAll("(?is)<iframe[^>]*/?>", "");
            s = s.replaceAll("(?is)<object[^>]*>.*?</object>", "");
            s = s.replaceAll("(?is)<embed[^>]*/?>", "");
            s = s.replaceAll("(?is)<link[^>]+rel\\s*=\\s*[\"']?stylesheet[^>]*>", "");
            s = s.replaceAll("(?is)\\s+on[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)", "");
            s = s.replaceAll("(?is)javascript:", "");
            // Távoli képek / háttér URL-ek — ne kérjen le hálózati erőforrást
            s = s.replaceAll("(?is)(<img\\b[^>]*\\bsrc\\s*=\\s*)([\"'])https?://[^\"']*\\2", "$1$2$2");
            s = s.replaceAll("(?is)(<img\\b[^>]*\\bsrc\\s*=\\s*)(https?://[^\\s>]+)", "$1\"\"");
            s = s.replaceAll("(?is)url\\(\\s*['\"]?https?://[^)'\"]+['\"]?\\s*\\)", "url()");
            s = s.replaceAll("(?is)@import\\s+[^;]+;", "");
            String lower = s.toLowerCase(Locale.ROOT);
            if (!lower.contains("<html")) {
                s = "<html><head><meta charset=\"UTF-8\"/><style>"
                        + "body{font-family:Segoe UI,Helvetica,sans-serif;font-size:14px;line-height:1.5;"
                        + "margin:12px;color:#182029;text-align:left;}</style></head><body>"
                        + s + "</body></html>";
            } else if (!lower.contains("charset")) {
                int head = lower.indexOf("<head");
                if (head >= 0) {
                    int gt = s.indexOf('>', head);
                    if (gt > 0) {
                        s = s.substring(0, gt + 1) + "<meta charset=\"UTF-8\"/>" + s.substring(gt + 1);
                    }
                }
            }
            return s;
        }

        static String normalizaltPlainMegjelenites(String text) {
            if (text == null || text.trim().isEmpty()) {
                return "";
            }
            String s = tisztitLevelSzemet(text).replace('\u00A0', ' ')
                    .replace("\r\n", "\n")
                    .replace('\r', '\n')
                    .replaceAll("[ \t]+\n", "\n")
                    .replaceAll("\n[ \t]+", "\n");
            String[] bekezdesek = s.trim().split("\\n\\s*\\n");
            List<String> out = new ArrayList<>();
            for (String bekezdes : bekezdesek) {
                String joined = bekezdes.replaceAll("\\n+", " ")
                        .replaceAll("[ \t]{2,}", " ")
                        .trim();
                if (!joined.isEmpty()) {
                    out.add(joined);
                }
            }
            return String.join("\n\n", out);
        }

        static String linkifyEscapedPlainText(String escaped) {
            if (escaped == null || escaped.isEmpty()) {
                return "";
            }
            String out = escaped.replaceAll("&lt;((?:https?|mailto):[^\\s&<>]+)&gt;", "<a href=\"$1\">$1</a>");
            out = out.replaceAll("&lt;(www\\.[^\\s&<>]+)&gt;", "<a href=\"https://$1\">$1</a>");
            return out;
        }

        static String aiPlainText(ExtractResult body) {
            if (body == null || body.text == null || body.text.trim().isEmpty()) {
                return "";
            }
            String s = tisztitLevelSzemet(body.text);
            if (body.html) {
                s = s.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
                s = s.replaceAll("(?i)<br\\s*/?>", "\n");
                s = s.replaceAll("(?i)</p\\s*>", "\n\n");
                s = s.replaceAll("(?i)</div\\s*>", "\n");
                s = s.replaceAll("(?i)</li\\s*>", "\n");
                s = s.replaceAll("(?s)<[^>]+>", " ");
                s = s.replace("&nbsp;", " ");
                s = s.replace("&amp;", "&");
                s = s.replace("&lt;", "<");
                s = s.replace("&gt;", ">");
                s = s.replace("&quot;", "\"");
                s = s.replace("&#39;", "'");
            }
            return s.replace("\r", "")
                    .replaceAll("[ \t]+\n", "\n")
                    .replaceAll("\n[ \t]+", "\n")
                    .replaceAll("[ \t]{2,}", " ")
                    .replaceAll("\n{3,}", "\n\n")
                    .trim();
        }

        static List<CsomagoltMelleklet> mellekletekIdeiglenes(Message msg, File tempRoot) throws Exception {
            List<CsomagoltMelleklet> out = new ArrayList<>();
            gyujtMellekletek(msg, tempRoot, out);
            return out;
        }

        static void gyujtMellekletek(Part p, File tempRoot, List<CsomagoltMelleklet> out) throws Exception {
            if (p.isMimeType("multipart/*")) {
                Multipart mp = (Multipart) p.getContent();
                for (int i = 0; i < mp.getCount(); i++) {
                    gyujtMellekletek(mp.getBodyPart(i), tempRoot, out);
                }
                return;
            }
            if (p.isMimeType("text/plain") || p.isMimeType("text/html")) {
                return;
            }
            String rawFn = p.getFileName();
            String megjel = mellekletFajlnevDekodolt(p);
            if (megjel.isEmpty() && rawFn != null && !rawFn.trim().isEmpty()) {
                megjel = dekodoltEncodedWordLanc(MimeUtility.decodeText(rawFn.trim()));
                megjel = csakFajlnev(megjel);
            }
            if (megjel.isEmpty()) {
                return;
            }
            File cel = ujFajl(tempRoot, megjel);
            try (InputStream is = p.getInputStream()) {
                Files.copy(is, cel.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            out.add(new CsomagoltMelleklet(cel, megjel));
        }

        static String preview(Message m) throws Exception {
            ExtractResult er = extractMailBody(m);
            if (er.text.isEmpty()) {
                return "";
            }
            String s = tisztitLevelSzemet(er.text);
            if (er.html) {
                s = s.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
                s = s.replaceAll("(?s)<[^>]+>", " ");
                s = s.replace("&nbsp;", " ").replace("&amp;", "&")
                        .replace("&lt;", "<").replace("&gt;", ">")
                        .replace("&quot;", "\"");
            }
            s = decodeRfc2047Header(s.replace("\r", " ").replace("\n", " ").replaceAll("\\s+", " ").trim());
            return rovid(s, 600);
        }

        static String rovid(String s, int max) {
            if (s == null) {
                return "";
            }
            String t = s.trim();
            return t.length() <= max ? t : t.substring(0, max) + "…";
        }

        static void saveAttachments(Part p, File celMappa) throws Exception {
            if (p.isMimeType("multipart/*")) {
                Multipart mp = (Multipart) p.getContent();
                for (int i = 0; i < mp.getCount(); i++) {
                    BodyPart bp = mp.getBodyPart(i);
                    String rawFn = bp.getFileName();
                    String megjel = mellekletFajlnevDekodolt(bp);
                    if (megjel.isEmpty() && rawFn != null && !rawFn.trim().isEmpty()) {
                        megjel = dekodoltEncodedWordLanc(MimeUtility.decodeText(rawFn.trim()));
                        megjel = csakFajlnev(megjel);
                    }
                    if (!megjel.isEmpty()) {
                        File out = ujFajl(celMappa, megjel);
                        try (InputStream is = bp.getInputStream()) {
                            Files.copy(is, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                    } else if (bp.isMimeType("multipart/*")) {
                        saveAttachments(bp, celMappa);
                    }
                }
            }
        }

        /**
         * RFC 2047 encoded-word, RFC 2231 {@code filename*}, és a Content-Disposition {@code filename=} egységes dekódolása.
         */
        static String mellekletFajlnevDekodolt(Part p) throws MessagingException {
            String raw = p.getFileName();
            String best = "";
            if (raw != null && !raw.trim().isEmpty()) {
                try {
                    best = dekodoltEncodedWordLanc(MimeUtility.decodeText(raw.trim()));
                } catch (Exception ex) {
                    best = raw.trim();
                }
            }
            String[] cdHeaders = p.getHeader("Content-Disposition");
            if (cdHeaders != null && cdHeaders.length > 0) {
                String joined = String.join(" ", cdHeaders);
                String star = kinyerFilenameCsillag(joined);
                if (star != null && !star.isEmpty()) {
                    return csakFajlnev(star);
                }
                String fnSim = kinyerFilenameSimaval(joined);
                if (fnSim != null && !fnSim.isEmpty()) {
                    try {
                        return csakFajlnev(dekodoltEncodedWordLanc(MimeUtility.decodeText(fnSim)));
                    } catch (Exception ex) {
                        return csakFajlnev(fnSim);
                    }
                }
            }
            return csakFajlnev(best);
        }

        static String csakFajlnev(String path) {
            if (path == null || path.isEmpty()) {
                return "";
            }
            int a = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
            return a >= 0 && a < path.length() - 1 ? path.substring(a + 1).trim() : path.trim();
        }

        static String dekodoltEncodedWordLanc(String s) throws Exception {
            if (s == null) {
                return "";
            }
            String cur = s;
            for (int i = 0; i < 12 && cur.contains("=?"); i++) {
                String next = MimeUtility.decodeText(cur);
                if (next.equals(cur)) {
                    break;
                }
                cur = next;
            }
            return cur;
        }

        /** RFC 2231 / RFC 5987: {@code filename*=charset'lang'percent-encoded}. */
        static String kinyerFilenameCsillag(String disposition) {
            Matcher m = Pattern.compile("filename\\*\\s*=\\s*([^;]+)", Pattern.CASE_INSENSITIVE).matcher(disposition);
            if (!m.find()) {
                return null;
            }
            String val = m.group(1).trim().replaceAll("^[\"]+|[\"]+$", "");
            int dq = val.indexOf("''");
            if (dq >= 0) {
                String charsetMeta = val.substring(0, dq).trim();
                String enc = val.substring(dq + 2).trim().replaceAll("^[\"]+|[\"]+$", "");
                int sq = charsetMeta.indexOf('\'');
                String charsetName = sq >= 0 ? charsetMeta.substring(0, sq).trim() : charsetMeta.trim();
                if (charsetName.isEmpty()) {
                    charsetName = "UTF-8";
                }
                charsetName = charsetName.replace("\"", "");
                try {
                    Charset cs = Charset.forName(charsetName);
                    String pct = enc.replace("+", "%20");
                    return URLDecoder.decode(pct, cs);
                } catch (Exception ex1) {
                    try {
                        return URLDecoder.decode(enc, StandardCharsets.UTF_8);
                    } catch (Exception ex2) {
                        return enc;
                    }
                }
            }
            try {
                return MimeUtility.decodeText(val);
            } catch (Exception ex) {
                return val;
            }
        }

        /** Sima {@code filename="..."} vagy {@code filename=token} — nem illeszkedik a {@code filename*}-ra. */
        static String kinyerFilenameSimaval(String disposition) {
            Matcher m = Pattern.compile("(?<!\\*)filename\\s*=\\s*(\"([^\"]*)\"|([^;\\s]+))", Pattern.CASE_INSENSITIVE)
                    .matcher(disposition);
            if (!m.find()) {
                return null;
            }
            if (m.group(2) != null) {
                return m.group(2);
            }
            return m.group(3);
        }

        /**
         * Windows (és egyéb rendszerek) számára érvényes fájlnév — levélben gyakori „Retek 12840:3.pdf” típusú nevek.
         */
        static String biztonsagosFajlnev(String nev) {
            if (nev == null || nev.trim().isEmpty()) {
                return "melleklet.bin";
            }
            String s = nev.trim();
            int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
            if (slash >= 0 && slash < s.length() - 1) {
                s = s.substring(slash + 1);
            }
            StringBuilder sb = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c < 32 || "<>:\"/\\|?*".indexOf(c) >= 0) {
                    sb.append('_');
                } else {
                    sb.append(c);
                }
            }
            String out = sb.toString().replaceAll("[\\. ]+$", "").trim();
            if (out.isEmpty()) {
                return "melleklet.bin";
            }
            int dot = out.lastIndexOf('.');
            String base = dot > 0 ? out.substring(0, dot) : out;
            String ext = dot > 0 ? out.substring(dot) : "";
            String ub = base.toUpperCase(Locale.ROOT);
            if ("CON".equals(ub) || "PRN".equals(ub) || "AUX".equals(ub) || "NUL".equals(ub)
                    || ub.matches("COM[1-9]") || ub.matches("LPT[1-9]")) {
                base = base + "_";
            }
            return base + ext;
        }

        static File ujFajl(File dir, String nev) {
            String tiszta = biztonsagosFajlnev(nev);
            File f = new File(dir, tiszta);
            int n = 1;
            int dot = tiszta.lastIndexOf('.');
            String base = dot > 0 ? tiszta.substring(0, dot) : tiszta;
            String ext = dot > 0 ? tiszta.substring(dot) : "";
            while (f.exists()) {
                f = new File(dir, base + "_" + n + ext);
                n++;
            }
            return f;
        }
    }
}
