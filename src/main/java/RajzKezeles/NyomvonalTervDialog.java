package RajzKezeles;

import FoSzal.Mysql;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Előnézet, csoportszűrés, kötés- és kábel-szerkesztés.
 */
public final class NyomvonalTervDialog {

    private NyomvonalTervDialog() {
    }

    public static void mutat(Tervezo alap, NyomvonalTerv terv) {
        JDialog dlg = new JDialog(alap.FoAblak, "Nyomvonal tervezése — helyiségenként", false);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        DefaultTreeModel model = new DefaultTreeModel(epitFa(terv));
        JTree tree = new JTree(model);
        tree.setRootVisible(true);
        bontKi(tree);
        tree.addTreeSelectionListener((TreeSelectionEvent e) -> {
            TreePath p = tree.getSelectionPath();
            terv.kivalasztottCsoport = null;
            terv.kivalasztottEl = null;
            if (p != null) {
                DefaultMutableTreeNode n = (DefaultMutableTreeNode) p.getLastPathComponent();
                Object uo = n.getUserObject();
                if (uo instanceof NyomvonalCsoport g) {
                    terv.kivalasztottCsoport = g;
                } else if (uo instanceof NyomvonalEl el) {
                    terv.kivalasztottEl = el;
                    Object pu = ((DefaultMutableTreeNode) n.getParent()).getUserObject();
                    if (pu instanceof NyomvonalCsoport g) {
                        terv.kivalasztottCsoport = g;
                    }
                } else if (n.getParent() instanceof DefaultMutableTreeNode szulo
                        && szulo.getUserObject() instanceof NyomvonalCsoport g) {
                    terv.kivalasztottCsoport = g;
                    String s = String.valueOf(uo);
                    if (s.startsWith("Táp:")) {
                        terv.kivalasztottEl = keresTapEl(g, terv);
                        if (terv.kivalasztottEl != null) {
                            for (NyomvonalCsoport m : terv.csoportok) {
                                if (m.elek.contains(terv.kivalasztottEl)) {
                                    terv.kivalasztottCsoport = m;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            alap.TervRajzLabel.repaint();
        });
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mutatMenu(e, tree, model, alap, terv);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                mutatMenu(e, tree, model, alap, terv);
            }
        });
        JPanel gombok = new JPanel();
        JButton alkalmaz = new JButton("Alkalmaz a rajzra (csak a végén)");
        JButton megse = new JButton("Mégsem");
        alkalmaz.setEnabled(false);
        alkalmaz.setToolTipText("A helyiségek között csak előnézet van. A nyomvonal akkor kerül a rajzra, ha minden helyiség kész, és itt megnyomod.");
        alkalmaz.addActionListener(e -> {
            int db = NyomvonalRajzolasService.alkalmaz(alap, terv);
            ((TervRajz) alap.TervRajzLabel).nyomvonalTerv = null;
            alap.TervRajzLabel.repaint();
            alap.frissitAllapotUzenet("Nyomvonal-terv alkalmazva (" + db + " szakasz).");
            dlg.dispose();
        });
        megse.addActionListener(e -> {
            ((TervRajz) alap.TervRajzLabel).nyomvonalTerv = null;
            alap.TervRajzLabel.repaint();
            dlg.dispose();
        });
        dlg.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                terv.szerelvenyValasztasMod = false;
                terv.szerelvenyKattintas = null;
                if (alap.TervRajzLabel instanceof TervRajz r && r.nyomvonalTerv == terv) {
                    r.nyomvonalTerv = null;
                    r.repaint();
                }
            }
        });
        gombok.add(alkalmaz);
        gombok.add(megse);
        gombok.add(new JLabel("A helyiségek között csak előnézet van; a rajzra a végén kerül rá."));
        int[] lepes = {0};
        JPanel varazslo = epitVarazslo(alap, terv, tree, model, lepes, alkalmaz);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Helyiségenként", varazslo);
        JPanel halado = new JPanel(new BorderLayout());
        long doboz = terv.osszesCsomopont.stream().filter(c -> c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ).count();
        long eloszto = terv.osszesCsomopont.stream().filter(c -> c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ).count();
        String inf = "<html>Haladó nézet: kattints egy mappára. Jobb klikk: táp, kötés, kábel, szabályok. "
                + terv.helyisegek.size() + " helyiség, " + doboz + " kötődoboz, "
                + eloszto + " lakáselosztó.</html>";
        halado.add(new JLabel(inf), BorderLayout.NORTH);
        halado.add(new JScrollPane(tree), BorderLayout.CENTER);
        tabs.addTab("Haladó (összes csoport)", halado);
        tabs.addChangeListener(ev -> {
            if (tabs.getSelectedIndex() == 0) {
                terv.kivalasztottCsoport = null;
                terv.kivalasztottEl = null;
                tree.clearSelection();
                if (terv.helyisegek.isEmpty()) {
                    terv.aktivHelyisegId = 0;
                    terv.tapVarazsloLepes = false;
                } else if (lepes[0] >= terv.helyisegek.size()) {
                    terv.tapVarazsloLepes = true;
                    terv.aktivHelyisegId = 0;
                } else {
                    terv.tapVarazsloLepes = false;
                    terv.aktivHelyisegId = terv.helyisegek.get(lepes[0]).id;
                }
            } else {
                terv.aktivHelyisegId = 0;
                terv.tapVarazsloLepes = false;
                terv.szerelvenyValasztasMod = false;
            }
            alap.TervRajzLabel.repaint();
        });
        dlg.getContentPane().add(tabs, BorderLayout.CENTER);
        dlg.getContentPane().add(gombok, BorderLayout.SOUTH);
        dlg.setPreferredSize(new Dimension(680, 640));
        dlg.pack();
        dlg.setLocationRelativeTo(alap);
        if (!terv.helyisegek.isEmpty()) {
            Helyiseg elso = terv.helyisegek.get(0);
            JOptionPane.showMessageDialog(dlg,
                    "Felismertem " + terv.helyisegek.size() + " helyiséget.\n"
                            + "Most az elsőt nézzük: " + elso.nev + ".\n\n"
                            + "A rajzon a helyiség ki van jelölve. A tévesen ide sorolt szerelvényt vedd ki, "
                            + "hiányzót az alaprajzon kattintva rendelj ide. A helyiséget a lakáselosztó "
                            + "Ha kész a helyiség, lépj a következőre — a rajzra csak a végén, egyszer kerül rá.",
                    "Helyiség felismerve", JOptionPane.INFORMATION_MESSAGE);
        }
        dlg.setVisible(true);
    }

    private static JPanel epitVarazslo(Tervezo alap, NyomvonalTerv terv, JTree tree,
            DefaultTreeModel model, int[] lepes, JButton alkalmaz) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JLabel cim = new JLabel();
        cim.setFont(cim.getFont().deriveFont(Font.BOLD, 14f));
        JTextArea leiras = new JTextArea(5, 40);
        leiras.setEditable(false);
        leiras.setLineWrap(true);
        leiras.setWrapStyleWord(true);
        leiras.setOpaque(false);
        JTextField nevMezo = new JTextField();
        JComboBox<AramkorListaElem> kismeg = new JComboBox<>();
        boolean[] toltKor = {false};
        DefaultListModel<NyomvonalCsomopont> listaModel = new DefaultListModel<>();
        JList<NyomvonalCsomopont> lista = new JList<>(listaModel);
        lista.setCellRenderer(new CsomopontListaRenderer());
        JComboBox<NyomvonalCsomopont> hianyzok = new JComboBox<>();
        hianyzok.setRenderer(new CsomopontListaRenderer());
        JComboBox<NyomvonalSzabalyCsoport> szabCsop = new JComboBox<>();
        JTextArea szabMagy = new JTextArea(6, 40);
        szabMagy.setEditable(false);
        szabMagy.setLineWrap(true);
        szabMagy.setWrapStyleWord(true);
        JButton hozzaad = new JButton("Szerelvény a listából ide");
        JButton kivesz = new JButton("Kivesz a helyiségből");
        JButton alaprajzrol = new JButton("Kiválasztás az alaprajzról");
        JButton szabalyokGomb = new JButton("Szabályok ehhez a helyiséghez…");
        JButton general = new JButton("Nyomvonal generálása erre a helyiségre");
        JButton kovetkezo = new JButton("Kész, következő helyiség");
        Runnable toltSzabCsop = () -> {
            szabCsop.removeAllItems();
            if (terv.szabalyRendszer != null) {
                for (NyomvonalSzabalyCsoport sc : terv.szabalyRendszer.csoportok) {
                    szabCsop.addItem(sc);
                }
            }
        };
        toltSzabCsop.run();
        Runnable frissitSzabMagy = () -> {
            if (!(szabCsop.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc)) {
                szabMagy.setText("");
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(sc.nev).append('\n');
            if (sc.tap) {
                sb.append("Ez a tápkötés (kötődoboz → lakáselosztó) szabálycsomagja. "
                        + "A helyiségen belüli kábelekre a világítás/dugalj csoportot használd.\n\n");
            } else {
                sb.append("Ezekkel a súlyokkal fut a nyomvonal ebben a helyiségben.\n\n");
            }
            for (NyomvonalSzabaly s : sc.szabalyok) {
                if (s.kod == null) {
                    continue;
                }
                sb.append("• ").append(s.kod.cimke).append(" (").append(s.tipus).append(", ")
                        .append(s.suly).append("): ").append(s.kod.magyarazat).append("\n\n");
            }
            szabMagy.setText(sb.toString());
            szabMagy.setCaretPosition(0);
        };
        szabCsop.addActionListener(ev -> frissitSzabMagy.run());
        frissitSzabMagy.run();
        Runnable frissit = () -> {
            boolean tapLepes = !terv.helyisegek.isEmpty() && lepes[0] >= terv.helyisegek.size();
            terv.kivalasztottCsoport = null;
            terv.kivalasztottEl = null;
            tree.clearSelection();
            listaModel.clear();
            hianyzok.removeAllItems();
            terv.kivalasztottCsomopont = null;
            if (alkalmaz != null) {
                alkalmaz.setEnabled(false);
            }
            if (terv.helyisegek.isEmpty()) {
                terv.aktivHelyisegId = 0;
                terv.tapVarazsloLepes = false;
                cim.setText("Nincs zárt helyiség a falvonalakból.");
                leiras.setText("Rajzold körbe a szobákat falvonallal, majd nyisd újra a nyomvonal-tervezőt.");
                nevMezo.setEnabled(false);
                general.setEnabled(false);
                kovetkezo.setEnabled(false);
                kivesz.setEnabled(false);
                alaprajzrol.setEnabled(false);
                kismeg.setEnabled(false);
                terv.szerelvenyValasztasMod = false;
                alap.TervRajzLabel.repaint();
                return;
            }
            if (tapLepes) {
                terv.tapVarazsloLepes = true;
                terv.aktivHelyisegId = 0;
                cim.setText("Lakásszintű táp: kötődobozok → lakáselosztó");
                leiras.setText("A helyiségek belső nyomvonalai megvannak. Most a kötődobozok "
                        + "lakáselosztóra kötése készül. A rajzon a tápkötések és a dobozok látszanak. "
                        + "A szabályoknál a „Táp” csoportot használd (folyosó/ajtó, 0 faláttörés).");
                nevMezo.setText("");
                nevMezo.setEnabled(false);
                hozzaad.setEnabled(false);
                kivesz.setEnabled(false);
                alaprajzrol.setEnabled(false);
                kismeg.setEnabled(false);
                terv.szerelvenyValasztasMod = false;
                alaprajzrol.setText("Kiválasztás az alaprajzról");
                general.setText("Tápnyomvonal generálása");
                kovetkezo.setText("Nincs további helyiség");
                kovetkezo.setEnabled(false);
                for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                    if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ || c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ) {
                        listaModel.addElement(c);
                    }
                }
                valasszSzabalyCsoportot(szabCsop, "tap");
                if (alkalmaz != null) {
                    alkalmaz.setEnabled(true);
                }
            } else {
                Helyiseg h = terv.helyisegek.get(lepes[0]);
                terv.tapVarazsloLepes = false;
                terv.aktivHelyisegId = h.id;
                int sorszam = lepes[0] + 1;
                cim.setText("Felismertem egy helyiséget: " + h.nev
                        + "  (" + sorszam + "/" + terv.helyisegek.size() + ")");
                NyomvonalCsomopont hub = terv.kotodobozAHelyisegben(h.id);
                String hubSzoveg = hub == null
                        ? "Kötődoboz: még nincs felismerve ebben a helyiségben — húzz ide egyet, vagy tedd falra."
                        : "Kötődoboz: " + hub.rovidNev() + " (zöld KD a rajzon).";
                leiras.setText("A rajzon ez a helyiség van kijelölve. A listában kattints egy szerelvényre: "
                        + "a rajzon sárga-piros kör jelöli, melyik az. Téveset: Kivesz. Hiányzót: Kiválasztás az "
                        + "alaprajzról. A helyiséget a lakáselosztó kismegszakítójával azonosítsd. "
                        + "Ha kész, lépj a következő helyiségre — a rajzra csak a végén, egyszer kerül rá. "
                        + hubSzoveg);
                nevMezo.setEnabled(true);
                nevMezo.setText(h.nev);
                hozzaad.setEnabled(true);
                kivesz.setEnabled(true);
                alaprajzrol.setEnabled(true);
                kismeg.setEnabled(true);
                toltKismegCombo(kismeg, terv, h, toltKor);
                alaprajzrol.setText(terv.szerelvenyValasztasMod
                        ? "Alaprajzi választás BE (kattints a szerelvényre)"
                        : "Kiválasztás az alaprajzról");
                general.setText("Nyomvonal generálása erre a helyiségre");
                kovetkezo.setText(lepes[0] + 1 >= terv.helyisegek.size()
                        ? "Kész, tovább a tápkötésre"
                        : "Kész, következő helyiség");
                kovetkezo.setEnabled(true);
                for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                    if (c.helyisegId == h.id) {
                        listaModel.addElement(c);
                    } else if (c.osztaly != SzerelvenyOsztaly.ELÓSZTÓ) {
                        hianyzok.addItem(c);
                    }
                }
                valasszSzabalyCsoportot(szabCsop, "vilagitas");
            }
            alap.TervRajzLabel.repaint();
        };
        lista.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            terv.kivalasztottCsomopont = lista.getSelectedValue();
            alap.TervRajzLabel.repaint();
        });
        hozzaad.addActionListener(e -> {
            if (lepes[0] >= terv.helyisegek.size()) {
                return;
            }
            Object v = hianyzok.getSelectedItem();
            if (!(v instanceof NyomvonalCsomopont c)) {
                JOptionPane.showMessageDialog(panel, "Válassz egy szerelvényt, amit ide rendelsz.");
                return;
            }
            NyomvonalTervezoService.hozzarendelSzerelvenyt(terv, c, terv.helyisegek.get(lepes[0]).id);
            ujraFa(tree, model, terv);
            frissit.run();
        });
        kivesz.addActionListener(e -> {
            if (lepes[0] >= terv.helyisegek.size()) {
                return;
            }
            NyomvonalCsomopont c = lista.getSelectedValue();
            if (c == null) {
                JOptionPane.showMessageDialog(panel, "Jelöld ki a listában a szerelvényt, amit ki akarsz venni.");
                return;
            }
            NyomvonalTervezoService.kiveszSzerelvenyt(terv, c);
            ujraFa(tree, model, terv);
            frissit.run();
        });
        alaprajzrol.addActionListener(e -> {
            if (lepes[0] >= terv.helyisegek.size()) {
                return;
            }
            terv.szerelvenyValasztasMod = !terv.szerelvenyValasztasMod;
            if (terv.szerelvenyValasztasMod) {
                alap.frissitAllapotUzenet("Kattints a szerelvényre az alaprajzon: hozzáadja ehhez a helyiséghez "
                        + "(ha már ide tartozik, kiveszi).");
            }
            frissit.run();
        });
        kismeg.addActionListener(e -> {
            if (toltKor[0] || lepes[0] >= terv.helyisegek.size()) {
                return;
            }
            Helyiseg h = terv.helyisegek.get(lepes[0]);
            if (kismeg.getSelectedItem() instanceof AramkorListaElem a) {
                h.aramkorId = a.id;
                if (a.id > 0) {
                    h.nev = a.cimke;
                    nevMezo.setText(h.nev);
                }
            }
        });
        terv.szerelvenyKattintas = c -> {
            if (lepes[0] >= terv.helyisegek.size()) {
                return;
            }
            int hid = terv.helyisegek.get(lepes[0]).id;
            if (c.helyisegId == hid) {
                NyomvonalTervezoService.kiveszSzerelvenyt(terv, c);
            } else {
                NyomvonalTervezoService.hozzarendelSzerelvenyt(terv, c, hid);
            }
            ujraFa(tree, model, terv);
            frissit.run();
        };
        szabalyokGomb.addActionListener(e -> {
            if (szabalyok(alap, terv)) {
                toltSzabCsop.run();
                frissitSzabMagy.run();
                if (lepes[0] < terv.helyisegek.size()
                        && szabCsop.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc
                        && !sc.tap) {
                    int hid = terv.helyisegek.get(lepes[0]).id;
                    for (NyomvonalCsoport g : terv.csoportok) {
                        if (g.helyisegId == hid) {
                            g.szabalyCsoportKulcs = sc.kulcs;
                        }
                    }
                }
            }
        });
        general.addActionListener(e -> {
            if (!terv.helyisegek.isEmpty() && lepes[0] < terv.helyisegek.size()) {
                Helyiseg h = terv.helyisegek.get(lepes[0]);
                String n = nevMezo.getText();
                if (n != null && !n.isBlank()) {
                    h.nev = n.trim();
                }
                if (szabCsop.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc && !sc.tap) {
                    for (NyomvonalCsoport g : terv.csoportok) {
                        if (g.helyisegId == h.id) {
                            g.szabalyCsoportKulcs = sc.kulcs;
                        }
                    }
                }
                NyomvonalTervezoService.generalHelyiseget(alap, terv, h.id);
            } else {
                NyomvonalTervezoService.generalTapot(alap, terv);
            }
            ujraFa(tree, model, terv);
            frissit.run();
        });
        kovetkezo.addActionListener(e -> {
            terv.szerelvenyValasztasMod = false;
            terv.kivalasztottCsomopont = null;
            if (lepes[0] < terv.helyisegek.size()) {
                Helyiseg h = terv.helyisegek.get(lepes[0]);
                String n = nevMezo.getText();
                if (n != null && !n.isBlank()) {
                    h.nev = n.trim();
                }
                if (!terv.keszHelyisegek.contains(h.id)) {
                    NyomvonalTervezoService.generalHelyiseget(alap, terv, h.id);
                    ujraFa(tree, model, terv);
                }
                lepes[0]++;
            }
            frissit.run();
        });
        JPanel kozep = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        gc.gridx = 0;
        gc.gridy = 0;
        kozep.add(new JLabel("Helyiség neve:"), gc);
        gc.gridx = 1;
        kozep.add(nevMezo, gc);
        gc.gridx = 0;
        gc.gridy = 1;
        gc.gridwidth = 1;
        kozep.add(new JLabel("Lakáselosztó kismegszakító:"), gc);
        gc.gridx = 1;
        kozep.add(kismeg, gc);
        gc.gridx = 0;
        gc.gridy = 2;
        gc.gridwidth = 2;
        kozep.add(new JLabel("Szerelvények ebben a helyiségben:"), gc);
        gc.gridy = 3;
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 0.4;
        kozep.add(new JScrollPane(lista), gc);
        gc.gridy = 4;
        gc.weighty = 0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        kozep.add(kivesz, gc);
        gc.gridy = 5;
        kozep.add(alaprajzrol, gc);
        gc.gridy = 6;
        kozep.add(new JLabel("Vagy listából (ha nem az alaprajzon választasz):"), gc);
        gc.gridy = 7;
        kozep.add(hianyzok, gc);
        gc.gridy = 8;
        kozep.add(hozzaad, gc);
        gc.gridy = 9;
        kozep.add(new JLabel("Szabálycsoport (magyarázat alább):"), gc);
        gc.gridy = 10;
        kozep.add(szabCsop, gc);
        gc.gridy = 11;
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 0.5;
        kozep.add(new JScrollPane(szabMagy), gc);
        JPanel also = new JPanel();
        also.add(szabalyokGomb);
        also.add(general);
        also.add(kovetkezo);
        panel.add(cim, BorderLayout.NORTH);
        JPanel kozepCsomag = new JPanel(new BorderLayout(4, 4));
        kozepCsomag.add(new JScrollPane(leiras), BorderLayout.NORTH);
        kozepCsomag.add(kozep, BorderLayout.CENTER);
        panel.add(kozepCsomag, BorderLayout.CENTER);
        panel.add(also, BorderLayout.SOUTH);
        frissit.run();
        return panel;
    }

    private static void valasszSzabalyCsoportot(JComboBox<NyomvonalSzabalyCsoport> cb, String kulcs) {
        for (int i = 0; i < cb.getItemCount(); i++) {
            NyomvonalSzabalyCsoport sc = cb.getItemAt(i);
            if (sc != null && kulcs.equals(sc.kulcs)) {
                cb.setSelectedIndex(i);
                return;
            }
        }
    }

    private static void toltKismegCombo(JComboBox<AramkorListaElem> kismeg, NyomvonalTerv terv,
            Helyiseg h, boolean[] toltKor) {
        toltKor[0] = true;
        kismeg.removeAllItems();
        kismeg.addItem(new AramkorListaElem(0, "— nincs kismegszakító —"));
        AramkorListaElem valasztott = null;
        for (var e : terv.aramkorCimkek.entrySet()) {
            AramkorListaElem item = new AramkorListaElem(e.getKey(), e.getValue());
            kismeg.addItem(item);
            if (h != null && h.aramkorId == e.getKey()) {
                valasztott = item;
            }
        }
        if (valasztott != null) {
            kismeg.setSelectedItem(valasztott);
        } else {
            kismeg.setSelectedIndex(0);
        }
        toltKor[0] = false;
    }

    private static void bontKi(JTree tree) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
    }

    private static DefaultMutableTreeNode epitFa(NyomvonalTerv terv) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Összes csoport (kattints egy mappára)");
        for (Helyiseg h : terv.helyisegek) {
            DefaultMutableTreeNode sz = new DefaultMutableTreeNode(h.nev);
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId == h.id) {
                    sz.add(csoportNode(g));
                }
            }
            if (sz.getChildCount() > 0) {
                gyoker.add(sz);
            }
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            boolean van = false;
            for (int i = 0; i < gyoker.getChildCount(); i++) {
                DefaultMutableTreeNode n = (DefaultMutableTreeNode) gyoker.getChildAt(i);
                for (int j = 0; j < n.getChildCount(); j++) {
                    if (((DefaultMutableTreeNode) n.getChildAt(j)).getUserObject() == g) {
                        van = true;
                    }
                }
            }
            if (!van) {
                gyoker.add(csoportNode(g));
            }
        }
        return gyoker;
    }

    static NyomvonalEl keresTapEl(NyomvonalCsoport g, NyomvonalTerv terv) {
        for (NyomvonalEl el : g.elek) {
            if (el.szerep == NyomvonalElSzerep.TAP) {
                return el;
            }
        }
        if (g.hub == null) {
            return null;
        }
        for (NyomvonalCsoport m : terv.csoportok) {
            for (NyomvonalEl el : m.elek) {
                if (el.szerep != NyomvonalElSzerep.TAP) {
                    continue;
                }
                if (el.aIndex < 0 || el.bIndex < 0
                        || el.aIndex >= m.csomopontok.size() || el.bIndex >= m.csomopontok.size()) {
                    continue;
                }
                NyomvonalCsomopont ca = m.csomopontok.get(el.aIndex);
                NyomvonalCsomopont cb = m.csomopontok.get(el.bIndex);
                if (ca == g.hub || cb == g.hub) {
                    return el;
                }
            }
        }
        return null;
    }

    private static DefaultMutableTreeNode csoportNode(NyomvonalCsoport g) {
        DefaultMutableTreeNode n = new DefaultMutableTreeNode(g);
        if (g.hub != null) {
            n.add(new DefaultMutableTreeNode("Kötődoboz: " + g.hub.rovidNev()));
        }
        n.add(new DefaultMutableTreeNode(g.tapLeiras()));
        for (NyomvonalEl el : g.elek) {
            n.add(new DefaultMutableTreeNode(el));
        }
        if (g.elek.isEmpty()) {
            n.add(new DefaultMutableTreeNode("(nincs kötés)"));
        }
        return n;
    }

    private static void mutatMenu(MouseEvent e, JTree tree, DefaultTreeModel model,
            Tervezo alap, NyomvonalTerv terv) {
        if (!e.isPopupTrigger()) {
            return;
        }
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }
        tree.setSelectionPath(path);
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        Object uo = node.getUserObject();
        JPopupMenu pop = new JPopupMenu();
        if (uo instanceof NyomvonalCsoport g) {
            csoportMenu(pop, g, tree, model, alap, terv);
        } else if (uo instanceof NyomvonalEl el) {
            Object pu = ((DefaultMutableTreeNode) node.getParent()).getUserObject();
            if (pu instanceof NyomvonalCsoport g) {
                elMenu(pop, g, el, tree, model, alap, terv);
            }
        }
        if (pop.getComponentCount() > 0) {
            pop.show(tree, e.getX(), e.getY());
        }
    }

    private static void csoportMenu(JPopupMenu pop, NyomvonalCsoport g, JTree tree, DefaultTreeModel model,
            Tervezo alap, NyomvonalTerv terv) {
        JMenuItem kihagy = new JMenuItem(g.kihagy ? "Vedd vissza a kihagyást" : "Hagyja ki");
        kihagy.addActionListener(ev -> {
            g.kihagy = !g.kihagy;
            NyomvonalTervezoService.frissitGeometriat(alap, terv);
            ujraFa(tree, model, terv);
        });
        JMenuItem neLanc = new JMenuItem(g.neLancolj ? "Láncold a dugaljakat" : "Ne láncold, kösd a dobozhoz");
        neLanc.addActionListener(ev -> {
            g.neLancolj = !g.neLancolj;
            g.keziTopologia = false;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            ujraFa(tree, model, terv);
        });
        JMenuItem tap = new JMenuItem("Táp / összekötés…");
        tap.addActionListener(ev -> tapBeallitas(g, alap, terv, tree, model));
        JMenuItem ujKotes = new JMenuItem("Új kötés…");
        ujKotes.addActionListener(ev -> ujKotes(g, alap, terv, tree, model));
        JMenuItem kabel = new JMenuItem("Csoport kábele…");
        kabel.addActionListener(ev -> {
            Tervezo.TobbEszkozNyomvonalNode fa = valasztKabelt(alap, g.kabelFa, g.osztaly);
            if (fa != null) {
                g.kabelFa = fa;
                for (NyomvonalEl el : g.elek) {
                    if (el.kabelFa == null) {
                        el.kabelFa = fa.masolat();
                    }
                }
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        JMenuItem auto = new JMenuItem("Automatikus kötések újra (zároltak maradnak)");
        auto.addActionListener(ev -> {
            g.keziTopologia = false;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            ujraFa(tree, model, terv);
        });
        JMenuItem szabaly = new JMenuItem("Nyomvonal szabályok…");
        szabaly.addActionListener(ev -> {
            if (szabalyok(alap, terv)) {
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        JMenuItem szabalyRend = new JMenuItem("Szabálycsoport ehhez…");
        szabalyRend.addActionListener(ev -> {
            if (terv.szabalyRendszer == null) {
                terv.szabalyRendszer = NyomvonalSzabalyRendszer.alapertelmezett();
            }
            JComboBox<NyomvonalSzabalyCsoport> cb = new JComboBox<>(
                    terv.szabalyRendszer.csoportok.toArray(NyomvonalSzabalyCsoport[]::new));
            cb.setSelectedItem(terv.szabalyRendszer.byKulcs(g.szabalyCsoportKulcs));
            int ok = JOptionPane.showConfirmDialog(alap, cb, "Szabálycsoport", JOptionPane.OK_CANCEL_OPTION);
            if (ok == JOptionPane.OK_OPTION && cb.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc) {
                g.szabalyCsoportKulcs = sc.kulcs;
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        pop.add(kihagy);
        pop.add(neLanc);
        pop.add(tap);
        pop.add(ujKotes);
        pop.add(kabel);
        pop.add(auto);
        pop.add(szabaly);
        pop.add(szabalyRend);
    }

    private static void elMenu(JPopupMenu pop, NyomvonalCsoport g, NyomvonalEl el, JTree tree,
            DefaultTreeModel model, Tervezo alap, NyomvonalTerv terv) {
        JMenuItem kabel = new JMenuItem("Kábel / eszköz…");
        kabel.addActionListener(ev -> {
            Tervezo.TobbEszkozNyomvonalNode fa = valasztKabelt(alap, el.kabelFa, g.osztaly);
            if (fa != null) {
                el.kabelFa = fa;
                if (el.szerep == NyomvonalElSzerep.TAP) {
                    g.tapKabelFa = fa;
                }
                g.keziTopologia = el.szerep != NyomvonalElSzerep.TAP;
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        JMenuItem torol = new JMenuItem("Kötés törlése");
        torol.addActionListener(ev -> {
            g.elek.remove(el);
            if (el.szerep == NyomvonalElSzerep.TAP) {
                g.tapMod = NyomvonalTapMod.NINCS;
            } else {
                g.keziTopologia = true;
            }
            NyomvonalTervezoService.frissitGeometriat(alap, terv);
            if (el.szerep == NyomvonalElSzerep.TAP) {
                NyomvonalTervezoService.ujraszamol(alap, terv);
            }
            ujraFa(tree, model, terv);
        });
        pop.add(kabel);
        pop.add(torol);
        JMenuItem zar = new JMenuItem(el.kezi || el.allapot == NyomvonalKotesAllapot.LOCKED
                ? "Zárolás feloldása" : "Zárolás (ne írja felül)");
        zar.addActionListener(ev -> {
            if (el.kezi || el.allapot == NyomvonalKotesAllapot.LOCKED) {
                el.kezi = false;
                el.allapot = NyomvonalKotesAllapot.AUTO;
            } else {
                el.kezi = true;
                el.allapot = NyomvonalKotesAllapot.LOCKED;
            }
            ujraFa(tree, model, terv);
        });
        pop.add(zar);
        if (el.utEredmeny != null) {
            JMenuItem miert = new JMenuItem("Miért ezt az útvonalat?");
            miert.addActionListener(ev -> JOptionPane.showMessageDialog(alap,
                    el.utEredmeny.indoklas + (el.utEredmeny.alternativak.isEmpty() ? ""
                            : "\n\nAlternatívák:\n"
                            + el.utEredmeny.alternativak.stream()
                                    .map(a -> "• " + a.indoklas)
                                    .reduce((x, y) -> x + "\n" + y).orElse("")),
                    "Útvonal indoklása", JOptionPane.INFORMATION_MESSAGE));
            pop.add(miert);
        }
    }

    private static void ujKotes(NyomvonalCsoport g, Tervezo alap, NyomvonalTerv terv,
            JTree tree, DefaultTreeModel model) {
        java.util.List<NyomvonalCsomopont> mind = new java.util.ArrayList<>(terv.osszesCsomopont);
        for (NyomvonalCsomopont c : g.csomopontok) {
            if (!mind.contains(c)) {
                mind.add(c);
            }
        }
        if (mind.size() < 2) {
            JOptionPane.showMessageDialog(alap, "Nincs elég szerelvény a kötéshez.");
            return;
        }
        JComboBox<NyomvonalCsomopont> a = new JComboBox<>(mind.toArray(NyomvonalCsomopont[]::new));
        JComboBox<NyomvonalCsomopont> b = new JComboBox<>(mind.toArray(NyomvonalCsomopont[]::new));
        if (g.hub != null) {
            a.setSelectedItem(g.hub);
        }
        if (b.getItemCount() > 1) {
            b.setSelectedIndex(1);
        }
        a.setRenderer(new CsomopontListaRenderer());
        b.setRenderer(new CsomopontListaRenderer());
        JPanel p = new JPanel();
        p.add(new JLabel("Honnan:"));
        p.add(a);
        p.add(new JLabel("Hova:"));
        p.add(b);
        int ok = JOptionPane.showConfirmDialog(alap, p, "Új kötés", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        NyomvonalCsomopont ca = (NyomvonalCsomopont) a.getSelectedItem();
        NyomvonalCsomopont cb = (NyomvonalCsomopont) b.getSelectedItem();
        if (ca == null || cb == null || ca == cb) {
            return;
        }
        int ia = TopologiaOptimalizalo.biztositCsomopont(g, ca);
        int ib = TopologiaOptimalizalo.biztositCsomopont(g, cb);
        double d = terv.graf != null
                ? terv.graf.tavolsagCm(ca.falElemId, ca.alongCm, cb.falElemId, cb.alongCm)
                : 0;
        NyomvonalElSzerep sz;
        if (ca.osztaly == SzerelvenyOsztaly.ELÓSZTÓ || cb.osztaly == SzerelvenyOsztaly.ELÓSZTÓ) {
            g.tapMod = NyomvonalTapMod.ESZKOZ;
            g.tapEszkoz = ca.osztaly == SzerelvenyOsztaly.ELÓSZTÓ ? ca : cb;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            ujraFa(tree, model, terv);
            return;
        } else if (ca.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ
                || cb.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
            sz = NyomvonalElSzerep.HUB_AG;
        } else {
            sz = NyomvonalElSzerep.LANC;
        }
        Tervezo.TobbEszkozNyomvonalNode fa = g.kabelFa != null ? g.kabelFa.masolat() : null;
        NyomvonalEl uj = new NyomvonalEl(ia, ib, sz, d, ca.rovidNev() + " → " + cb.rovidNev(), fa);
        uj.kezi = true;
        uj.allapot = NyomvonalKotesAllapot.MANUAL;
        g.elek.add(uj);
        g.keziTopologia = true;
        NyomvonalTervezoService.frissitGeometriat(alap, terv);
        ujraFa(tree, model, terv);
    }

    private static void tapBeallitas(NyomvonalCsoport g, Tervezo alap, NyomvonalTerv terv,
            JTree tree, DefaultTreeModel model) {
        JComboBox<NyomvonalTapMod> mod = new JComboBox<>(NyomvonalTapMod.values());
        mod.setSelectedItem(g.tapMod);
        JComboBox<Object> cel = new JComboBox<>();
        cel.setRenderer(new TapCelRenderer());
        Mysql mysql = alap.FoAblak.mysql;
        java.util.List<String> nevek = KabelSzabalyMotor.eszkozNevek(mysql);
        JComboBox<String> kabel = new JComboBox<>(nevek.toArray(String[]::new));
        if (g.tapKabelFa != null && g.tapKabelFa.nev != null) {
            kabel.setSelectedItem(g.tapKabelFa.nev);
        } else {
            Tervezo.TobbEszkozNyomvonalNode s = KabelSzabalyMotor.sablon(mysql, SzerelvenyOsztaly.ELÓSZTÓ);
            if (s != null) {
                kabel.setSelectedItem(s.nev);
            }
        }
        Runnable tolt = () -> {
            cel.removeAllItems();
            NyomvonalTapMod m = (NyomvonalTapMod) mod.getSelectedItem();
            if (m == NyomvonalTapMod.ESZKOZ) {
                for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                    if (c != g.hub) {
                        cel.addItem(c);
                    }
                }
                if (g.tapEszkoz != null) {
                    cel.setSelectedItem(g.tapEszkoz);
                }
                cel.setEnabled(cel.getItemCount() > 0);
            } else if (m == NyomvonalTapMod.CSOPORT) {
                for (NyomvonalCsoport masik : terv.csoportok) {
                    if (masik != g) {
                        cel.addItem(masik);
                    }
                }
                if (g.tapCsoportKulcs != null) {
                    for (int i = 0; i < cel.getItemCount(); i++) {
                        if (cel.getItemAt(i) instanceof NyomvonalCsoport mg
                                && g.tapCsoportKulcs.equals(mg.kulcs)) {
                            cel.setSelectedIndex(i);
                            break;
                        }
                    }
                }
                cel.setEnabled(cel.getItemCount() > 0);
            } else {
                cel.setEnabled(false);
            }
        };
        mod.addActionListener(ev -> tolt.run());
        tolt.run();
        JPanel p = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        p.add(new JLabel("Hova kössük a kötődobozt:"));
        p.add(mod);
        p.add(new JLabel("Cél (eszköz vagy csoport):"));
        p.add(cel);
        p.add(new JLabel("Milyen eszközzel:"));
        p.add(kabel);
        int ok = JOptionPane.showConfirmDialog(alap, p, "Táp / összekötés",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        NyomvonalTapMod val = (NyomvonalTapMod) mod.getSelectedItem();
        g.tapMod = val != null ? val : NyomvonalTapMod.ELOSZTO;
        Object c = cel.getSelectedItem();
        if (g.tapMod == NyomvonalTapMod.ESZKOZ && c instanceof NyomvonalCsomopont cs) {
            g.tapEszkoz = cs;
        } else if (g.tapMod == NyomvonalTapMod.CSOPORT && c instanceof NyomvonalCsoport mg) {
            g.tapCsoportKulcs = mg.kulcs;
        }
        Object kn = kabel.getSelectedItem();
        if (kn != null) {
            g.tapKabelFa = KabelSzabalyMotor.egyEszkozbol(mysql, String.valueOf(kn));
        }
        NyomvonalTervezoService.ujraszamol(alap, terv);
        ujraFa(tree, model, terv);
    }

    private static Tervezo.TobbEszkozNyomvonalNode valasztKabelt(Tervezo alap,
            Tervezo.TobbEszkozNyomvonalNode jelen, SzerelvenyOsztaly osztaly) {
        Mysql mysql = alap.FoAblak.mysql;
        List<String> nevek = KabelSzabalyMotor.eszkozNevek(mysql);
        if (nevek.isEmpty()) {
            JOptionPane.showMessageDialog(alap, "Nincs Egyenes típusú eszköz a katalógusban.");
            return jelen;
        }
        JComboBox<String> cb = new JComboBox<>(nevek.toArray(String[]::new));
        if (jelen != null && jelen.nev != null) {
            cb.setSelectedItem(jelen.nev);
        } else {
            Tervezo.TobbEszkozNyomvonalNode s = KabelSzabalyMotor.sablon(mysql, osztaly);
            if (s != null) {
                cb.setSelectedItem(s.nev);
            }
        }
        int ok = JOptionPane.showConfirmDialog(alap, cb, "Milyen eszközzel kössük?",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        Object v = cb.getSelectedItem();
        if (v == null) {
            return null;
        }
        return KabelSzabalyMotor.egyEszkozbol(mysql, String.valueOf(v));
    }

    private static boolean szabalyok(Tervezo alap, NyomvonalTerv terv) {
        if (terv.szabalyRendszer == null || terv.szabalyRendszer.csoportok.isEmpty()) {
            terv.szabalyRendszer = NyomvonalSzabalyRendszer.alapertelmezett();
        }
        NyomvonalSzabalyRendszer r = terv.szabalyRendszer;
        JComboBox<NyomvonalSzabalyCsoport> csoportok = new JComboBox<>(
                r.csoportok.toArray(NyomvonalSzabalyCsoport[]::new));
        JComboBox<NyomvonalSzabaly> szab = new JComboBox<>();
        JComboBox<NyomvonalSzabalyKod> katalogus = new JComboBox<>(NyomvonalSzabalyKod.values());
        JSpinner suly = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 5000.0, 5.0));
        JComboBox<NyomvonalSzabalyTipus> tipus = new JComboBox<>(NyomvonalSzabalyTipus.values());
        JTextArea magyarazat = new JTextArea(7, 36);
        magyarazat.setEditable(false);
        magyarazat.setLineWrap(true);
        magyarazat.setWrapStyleWord(true);
        Runnable irMagyarazatot = () -> {
            StringBuilder sb = new StringBuilder();
            if (katalogus.getSelectedItem() instanceof NyomvonalSzabalyKod kod) {
                sb.append(kod.cimke).append('\n').append(kod.magyarazat).append("\n\n");
            }
            if (tipus.getSelectedItem() instanceof NyomvonalSzabalyTipus t) {
                sb.append("Típus — ").append(t.cimke).append(": ").append(t.magyarazat).append("\n\n");
            }
            if (szab.getSelectedItem() instanceof NyomvonalSzabaly s && s.kod != null) {
                sb.append("Kiválasztott szabály a csoportban: ").append(s.kod.cimke)
                        .append(", súly ").append(s.suly).append(". ").append(s.kod.magyarazat);
            }
            magyarazat.setText(sb.toString());
            magyarazat.setCaretPosition(0);
        };
        Runnable toltSzab = () -> {
            szab.removeAllItems();
            if (csoportok.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc) {
                for (NyomvonalSzabaly s : sc.szabalyok) {
                    szab.addItem(s);
                }
            }
        };
        csoportok.addActionListener(ev -> {
            toltSzab.run();
            irMagyarazatot.run();
        });
        szab.addActionListener(ev -> {
            if (szab.getSelectedItem() instanceof NyomvonalSzabaly s) {
                suly.setValue(s.suly);
                tipus.setSelectedItem(s.tipus);
            }
            irMagyarazatot.run();
        });
        katalogus.addActionListener(ev -> irMagyarazatot.run());
        tipus.addActionListener(ev -> irMagyarazatot.run());
        toltSzab.run();
        irMagyarazatot.run();
        JButton ujCsop = new JButton("Új csoport");
        ujCsop.addActionListener(ev -> {
            String nev = JOptionPane.showInputDialog(alap, "Csoport neve:", "Új szabálycsoport",
                    JOptionPane.PLAIN_MESSAGE);
            if (nev == null || nev.isBlank()) {
                return;
            }
            NyomvonalSzabalyCsoport n = r.ujCsoport(nev.trim());
            csoportok.addItem(n);
            csoportok.setSelectedItem(n);
        });
        JButton hozzaad = new JButton("Szabály hozzáadása");
        hozzaad.addActionListener(ev -> {
            if (!(csoportok.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc)) {
                return;
            }
            NyomvonalSzabalyKod kod = (NyomvonalSzabalyKod) katalogus.getSelectedItem();
            if (kod == null) {
                return;
            }
            sc.szabalyok.add(new NyomvonalSzabaly(kod));
            toltSzab.run();
        });
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Szabálycsoport:"));
        panel.add(csoportok);
        panel.add(new JLabel(""));
        panel.add(ujCsop);
        panel.add(new JLabel("Szabály a csoportban:"));
        panel.add(szab);
        panel.add(new JLabel("Típus (hard/soft/előny):"));
        panel.add(tipus);
        panel.add(new JLabel("Súly / büntetés:"));
        panel.add(suly);
        panel.add(new JLabel("Katalógus:"));
        panel.add(katalogus);
        panel.add(new JLabel(""));
        panel.add(hozzaad);
        panel.add(new JLabel("Mit jelent:"));
        panel.add(new JScrollPane(magyarazat));
        int ok = JOptionPane.showConfirmDialog(alap, panel, "Összerakható nyomvonal-szabályrendszer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return false;
        }
        if (szab.getSelectedItem() instanceof NyomvonalSzabaly s) {
            s.suly = ((Number) suly.getValue()).doubleValue();
            if (tipus.getSelectedItem() instanceof NyomvonalSzabalyTipus t) {
                s.tipus = t;
            }
        }
        if (csoportok.getSelectedItem() instanceof NyomvonalSzabalyCsoport sc) {
            terv.profil = sc.profil();
            if (terv.kivalasztottCsoport != null) {
                terv.kivalasztottCsoport.szabalyCsoportKulcs = sc.kulcs;
            } else if (terv.aktivHelyisegId > 0 && !sc.tap) {
                for (NyomvonalCsoport g : terv.csoportok) {
                    if (g.helyisegId == terv.aktivHelyisegId) {
                        g.szabalyCsoportKulcs = sc.kulcs;
                    }
                }
            }
        }
        terv.routingVilag = NyomvonalRoutingVilag.bolTerv(terv);
        return true;
    }

    private static void ujraFa(JTree tree, DefaultTreeModel model, NyomvonalTerv terv) {
        model.setRoot(epitFa(terv));
        bontKi(tree);
    }

    private static final class AramkorListaElem {
        final int id;
        final String cimke;

        AramkorListaElem(int id, String cimke) {
            this.id = id;
            this.cimke = cimke;
        }

        @Override
        public String toString() {
            return cimke;
        }
    }

    private static final class CsomopontListaRenderer extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof NyomvonalCsomopont c) {
                setText(c.rovidNev());
            }
            return this;
        }
    }

    private static final class TapCelRenderer extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof NyomvonalCsomopont c) {
                setText(c.rovidNev());
            } else if (value instanceof NyomvonalCsoport g) {
                setText(g.cimke);
            }
            return this;
        }
    }
}
