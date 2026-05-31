package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.DefaultListModel;
import javax.swing.plaf.basic.BasicInternalFrameUI;

/**
 * Kedvencek dock panel – gyors eszközválasztás (külön az Eszköztártól).
 */
public class KedvencekTar extends javax.swing.JInternalFrame {

    private final KezeloFelulet foAblak;
    private final Tervezo alAblak;
    private final DefaultListModel<String> kedvencekModel = new DefaultListModel<>();
    private final JList<String> kedvencekLista = new JList<>();

    public KedvencekTar(KezeloFelulet foAblak, Tervezo alAblak) {
        this.foAblak = foAblak;
        this.alAblak = alAblak;
        setTitle("Kedvencek");
        JPanel tartalom = new JPanel(new BorderLayout(6, 6));
        tartalom.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JLabel fejlec = new JLabel("<html><b>Kedvencek</b> – dupla kattintás: eszköz kiválasztása</html>");
        tartalom.add(fejlec, BorderLayout.NORTH);

        kedvencekLista.setModel(kedvencekModel);
        kedvencekLista.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        kedvencekLista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String nev = kedvencekLista.getSelectedValue();
                    if (nev != null && alAblak != null && alAblak.EszkozTarAblak != null) {
                        alAblak.EszkozTarAblak.alkalmazEszkozValasztas(nev);
                    }
                }
            }
        });
        JScrollPane gorgeto = new JScrollPane(kedvencekLista);
        gorgeto.setPreferredSize(new Dimension(200, 220));
        tartalom.add(gorgeto, BorderLayout.CENTER);

        JPanel gombok = new JPanel(new java.awt.GridLayout(2, 1, 4, 4));
        JButton btnHozzaad = new JButton("Aktuális hozzáadása (Eszköztárból)");
        btnHozzaad.addActionListener(e -> hozzaadKijeloltEszkozt());
        JButton btnTorol = new JButton("Kijelölt törlése");
        btnTorol.addActionListener(e -> torolKijelolt());
        gombok.add(btnHozzaad);
        gombok.add(btnTorol);
        tartalom.add(gombok, BorderLayout.SOUTH);

        getContentPane().add(tartalom, BorderLayout.CENTER);
        setPreferredSize(new Dimension(220, 320));
        setLocation(240, 120);
        BasicInternalFrameUI ui = (BasicInternalFrameUI) getUI();
        if (ui != null) {
            ui.setNorthPane(null);
        }
    }

    private void hozzaadKijeloltEszkozt() {
        if (alAblak == null || alAblak.EszkozTarAblak == null || foAblak == null) {
            return;
        }
        String eszkozNev = alAblak.EszkozTarAblak.kivalasztottEszkozNev();
        if (eszkozNev == null || eszkozNev.isEmpty()) {
            return;
        }
        if (foAblak.mysql.LekerSzam("eszkozok", "WHERE nev='" + eszkozNev.replace("'", "''") + "'") == 0) {
            return;
        }
        if (!kedvencekModel.contains(eszkozNev)) {
            kedvencekModel.addElement(eszkozNev);
        }
    }

    private void torolKijelolt() {
        String kivalasztott = kedvencekLista.getSelectedValue();
        if (kivalasztott != null) {
            kedvencekModel.removeElement(kivalasztott);
        }
    }
}
