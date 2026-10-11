package RajzKezeles;

import FoSzal.Mysql;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;

/**
 * Egyszerű nyomvonal-csoport szerkesztő: csoportok összerakása, több kábel, hub, előnézet.
 * Táp / helyiség-felismerő varázsló nélkül (azokat a helyiség-rajzolás intézi).
 */
public final class NyomvonalTervDialog {

    private NyomvonalTervDialog() {
    }

    public static void mutat(Tervezo alap, NyomvonalTerv terv) {
        JDialog dlg = new JDialog(alap.FoAblak, "Nyomvonal csoportok", false);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        DefaultListModel<NyomvonalCsoport> csoportModel = new DefaultListModel<>();
        for (NyomvonalCsoport g : terv.csoportok) {
            if (!g.kihagy || !g.csomopontok.isEmpty()) {
                csoportModel.addElement(g);
            }
        }
        JList<NyomvonalCsoport> csoportLista = new JList<>(csoportModel);
        csoportLista.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        DefaultListModel<NyomvonalCsomopont> tagModel = new DefaultListModel<>();
        JList<NyomvonalCsomopont> tagLista = new JList<>(tagModel);
        JLabel hubLbl = new JLabel("Hub: —");
        JLabel kabelLbl = new JLabel("Kábelek: —");
        JTextField cimkeMezo = new JTextField();
        JCheckBox kihagyCb = new JCheckBox("Kihagyva (ne rajzolja)");
        JCheckBox csillagCb = new JCheckBox("Csillag (ne láncold a dugaljakat)");
        JLabel elonezetLbl = new JLabel(" ");
        elonezetLbl.setFont(elonezetLbl.getFont().deriveFont(Font.ITALIC));

        Runnable frissitReszletek = () -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            terv.kivalasztottCsoport = g;
            terv.kivalasztottEl = null;
            tagModel.clear();
            if (g == null) {
                hubLbl.setText("Hub: —");
                kabelLbl.setText("Kábelek: —");
                cimkeMezo.setText("");
                kihagyCb.setSelected(false);
                csillagCb.setSelected(false);
                alap.TervRajzLabel.repaint();
                return;
            }
            for (NyomvonalCsomopont c : g.csomopontok) {
                tagModel.addElement(c);
            }
            hubLbl.setText("Hub: " + (g.hub != null ? g.hub.rovidNev() : "(nincs — válassz)"));
            String kab = g.kabelOsszegzes();
            kabelLbl.setText("Kábelek: " + (kab.isBlank() ? "(nincs)" : kab));
            cimkeMezo.setText(g.cimke == null ? "" : g.cimke);
            kihagyCb.setSelected(g.kihagy);
            csillagCb.setSelected(g.neLancolj);
            alap.TervRajzLabel.repaint();
        };

        csoportLista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                frissitReszletek.run();
            }
        });

        JPanel bal = new JPanel(new BorderLayout(6, 6));
        bal.setBorder(new EmptyBorder(8, 8, 8, 4));
        bal.add(new JLabel("<html><b>Csoportok</b> — jelöld ki, egyesítsd, állítsd a kábeleket</html>"),
                BorderLayout.NORTH);
        bal.add(new JScrollPane(csoportLista), BorderLayout.CENTER);
        JPanel balGombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JButton ujCsop = new JButton("Új csoport");
        JButton egyesit = new JButton("Egyesít");
        JButton torolUres = new JButton("Üres törlése");
        balGombok.add(ujCsop);
        balGombok.add(egyesit);
        balGombok.add(torolUres);
        bal.add(balGombok, BorderLayout.SOUTH);

        JPanel jobb = new JPanel(new BorderLayout(6, 6));
        jobb.setBorder(new EmptyBorder(8, 4, 8, 8));
        JPanel fejlec = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(2, 2, 2, 6);
        fejlec.add(new JLabel("Név:"), gc);
        gc.gridx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        fejlec.add(cimkeMezo, gc);
        gc.gridx = 0;
        gc.gridy = 1;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        fejlec.add(hubLbl, gc);
        gc.gridx = 1;
        fejlec.add(kabelLbl, gc);
        gc.gridx = 0;
        gc.gridy = 2;
        gc.gridwidth = 2;
        fejlec.add(kihagyCb, gc);
        gc.gridy = 3;
        fejlec.add(csillagCb, gc);
        jobb.add(fejlec, BorderLayout.NORTH);

        JPanel kozep = new JPanel(new BorderLayout(4, 4));
        kozep.add(new JLabel("Tagok (szerelvények a csoportban):"), BorderLayout.NORTH);
        kozep.add(new JScrollPane(tagLista), BorderLayout.CENTER);
        JPanel tagGombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JButton tagHozzaad = new JButton("Tag a rajzról…");
        JButton tagKivesz = new JButton("Tag ki");
        JButton hubValaszt = new JButton("Hub (KD)…");
        JButton kabelOssze = new JButton("Kábelek összerakása…");
        tagGombok.add(tagHozzaad);
        tagGombok.add(tagKivesz);
        tagGombok.add(hubValaszt);
        tagGombok.add(kabelOssze);
        kozep.add(tagGombok, BorderLayout.SOUTH);
        jobb.add(kozep, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bal, jobb);
        split.setResizeWeight(0.42);
        split.setDividerLocation(280);

        JPanel also = new JPanel(new BorderLayout());
        JPanel alsoGombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton general = new JButton("Előnézet frissítése");
        JButton alkalmaz = new JButton("Alkalmaz a rajzra");
        JButton megse = new JButton("Mégsem");
        alsoGombok.add(general);
        alsoGombok.add(alkalmaz);
        alsoGombok.add(megse);
        also.add(elonezetLbl, BorderLayout.WEST);
        also.add(alsoGombok, BorderLayout.EAST);

        JPanel gyoker = new JPanel(new BorderLayout());
        gyoker.add(new JLabel("<html>Állítsd össze a nyomvonal-csoportokat (pl. kapcsoló + lámpák), "
                + "rakj össze több kábelt egy útvonalra. "
                + "A táp és az internet aljzat <b>nem</b> része ennek a tervezőnek.</html>"),
                BorderLayout.NORTH);
        gyoker.add(split, BorderLayout.CENTER);
        gyoker.add(also, BorderLayout.SOUTH);
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));

        Runnable listaFrissit = () -> {
            NyomvonalCsoport sel = csoportLista.getSelectedValue();
            csoportModel.clear();
            for (NyomvonalCsoport g : terv.csoportok) {
                csoportModel.addElement(g);
            }
            if (sel != null) {
                csoportLista.setSelectedValue(sel, true);
            }
            frissitReszletek.run();
        };

        cimkeMezo.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g != null) {
                g.cimke = cimkeMezo.getText().trim();
                listaFrissit.run();
            }
        });
        kihagyCb.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g != null) {
                g.kihagy = kihagyCb.isSelected();
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                listaFrissit.run();
            }
        });
        csillagCb.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g != null) {
                g.neLancolj = csillagCb.isSelected();
                g.keziTopologia = false;
                NyomvonalTervezoService.ujraszamol(alap, terv);
                listaFrissit.run();
            }
        });

        ujCsop.addActionListener(e -> {
            String[] tipusok = {"Világítás (kapcsoló / lámpa)", "Dugaljak"};
            Object tip = JOptionPane.showInputDialog(dlg, "Csoport típusa:", "Új csoport",
                    JOptionPane.QUESTION_MESSAGE, null, tipusok, tipusok[0]);
            if (tip == null) {
                return;
            }
            SzerelvenyOsztaly o = tipusok[1].equals(tip) ? SzerelvenyOsztaly.DUGALJ : SzerelvenyOsztaly.KAPCSOLÓ;
            String nev = JOptionPane.showInputDialog(dlg, "Csoport neve:", "Új csoport", JOptionPane.PLAIN_MESSAGE);
            NyomvonalCsoport g = NyomvonalTervezoService.ujCsoport(terv, nev, o);
            if (g != null) {
                g.kabelFa = KabelSzabalyMotor.sablon(alap.FoAblak.mysql, o);
                listaFrissit.run();
                csoportLista.setSelectedValue(g, true);
            }
        });

        egyesit.addActionListener(e -> {
            List<NyomvonalCsoport> sel = csoportLista.getSelectedValuesList();
            if (sel.size() < 2) {
                JOptionPane.showMessageDialog(dlg, "Jelölj ki legalább két csoportot az egyesítéshez.");
                return;
            }
            NyomvonalCsoport cel = NyomvonalTervezoService.egyesitCsoportokat(terv, sel);
            if (cel != null) {
                NyomvonalTervezoService.ujraszamol(alap, terv);
                listaFrissit.run();
                csoportLista.setSelectedValue(cel, true);
            }
        });

        torolUres.addActionListener(e -> {
            terv.csoportok.removeIf(g -> g.csomopontok.isEmpty() && g.hub == null);
            listaFrissit.run();
        });

        tagHozzaad.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g == null) {
                JOptionPane.showMessageDialog(dlg, "Előbb válassz egy csoportot.");
                return;
            }
            JOptionPane.showMessageDialog(dlg,
                    "Kattints az alaprajzon egy szerelvény jelölőjére.\n"
                            + "A kiválasztott csoportba kerül. ESC / Mégsem a dialógusban: kész.");
            terv.szerelvenyValasztasMod = true;
            terv.kivalasztottCsoport = g;
            terv.szerelvenyKattintas = c -> {
                if (InternetAljzatNyomvonalService.isInternetAljzat(c.cimke, c.cimke)) {
                    alap.frissitAllapotUzenet("Internet aljzatot a tervező nem vesz fel.");
                    return;
                }
                NyomvonalTervezoService.atmozgatCsomopontot(terv, c, g);
                NyomvonalTervezoService.ujraszamol(alap, terv);
                listaFrissit.run();
                alap.frissitAllapotUzenet("Hozzáadva: " + c.rovidNev() + " → " + g.cimke);
            };
            alap.frissitAllapotUzenet("Nyomvonal: kattints szerelvényre a „" + g.cimke + "” csoporthoz.");
        });

        tagKivesz.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            NyomvonalCsomopont c = tagLista.getSelectedValue();
            if (g == null || c == null) {
                return;
            }
            NyomvonalTervezoService.kiveszSzerelvenyt(terv, c);
            NyomvonalTervezoService.ujraszamol(alap, terv);
            listaFrissit.run();
        });

        hubValaszt.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g == null) {
                return;
            }
            List<NyomvonalCsomopont> dobozok = terv.kotodobozok();
            if (dobozok.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Nincs kötődoboz a rajzon.");
                return;
            }
            Object v = JOptionPane.showInputDialog(dlg, "Hub (kötődoboz) a csoporthoz:",
                    "Hub", JOptionPane.QUESTION_MESSAGE, null, dobozok.toArray(),
                    g.hub != null ? g.hub : dobozok.get(0));
            if (v instanceof NyomvonalCsomopont hub) {
                g.hub = hub;
                g.javasoltKotodoboz = null;
                g.keziTopologia = false;
                NyomvonalTervezoService.ujraszamol(alap, terv);
                listaFrissit.run();
            }
        });

        kabelOssze.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g == null) {
                return;
            }
            Tervezo.TobbEszkozNyomvonalNode fa = osszerakKabelt(dlg, alap, g.kabelFa, g.osztaly);
            if (fa != null) {
                g.kabelFa = fa;
                for (NyomvonalEl el : g.elek) {
                    el.kabelFa = fa.masolat();
                }
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                listaFrissit.run();
            }
        });

        general.addActionListener(e -> {
            NyomvonalCsoport g = csoportLista.getSelectedValue();
            if (g != null && !cimkeMezo.getText().isBlank()) {
                g.cimke = cimkeMezo.getText().trim();
            }
            NyomvonalTervezoService.generalElonezet(alap, terv);
            int elek = 0;
            for (NyomvonalCsoport cg : terv.csoportok) {
                if (!cg.kihagy) {
                    elek += cg.elek.size();
                }
            }
            elonezetLbl.setText(" Előnézet: " + elek + " kötés, " + terv.geometria.size() + " szakasz");
            listaFrissit.run();
        });

        alkalmaz.addActionListener(e -> {
            NyomvonalTervezoService.generalElonezet(alap, terv);
            int db = NyomvonalRajzolasService.alkalmaz(alap, terv);
            ((TervRajz) alap.TervRajzLabel).nyomvonalTerv = null;
            alap.TervRajzLabel.repaint();
            alap.frissitAllapotUzenet("Nyomvonal-csoportok alkalmazva (" + db + " szakasz).");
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

        dlg.getContentPane().add(gyoker);
        dlg.setPreferredSize(new Dimension(820, 560));
        dlg.pack();
        dlg.setLocationRelativeTo(alap);
        if (!csoportModel.isEmpty()) {
            csoportLista.setSelectedIndex(0);
        }
        frissitReszletek.run();
        dlg.setVisible(true);
    }

    /**
     * Több kábel összerakása egy nyomvonalra (első = fő, többi = vele együtt rajzolt).
     * Pl. kapcsolóhoz 3 kábel.
     */
    static Tervezo.TobbEszkozNyomvonalNode osszerakKabelt(java.awt.Component parent, Tervezo alap,
            Tervezo.TobbEszkozNyomvonalNode jelen, SzerelvenyOsztaly osztaly) {
        Mysql mysql = alap.FoAblak.mysql;
        List<String> katalogus = KabelSzabalyMotor.eszkozNevek(mysql);
        if (katalogus.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Nincs eszköz a „" + KabelSzabalyMotor.KABEL_KATEGORIA + "” mappában.");
            return null;
        }
        DefaultListModel<String> model = new DefaultListModel<>();
        if (jelen != null && jelen.nev != null && !jelen.nev.isBlank()) {
            model.addElement(jelen.nev);
            if (jelen.gyerekek != null) {
                for (Tervezo.TobbEszkozNyomvonalNode gy : jelen.gyerekek) {
                    if (gy != null && gy.nev != null && !gy.nev.isBlank()) {
                        model.addElement(gy.nev);
                    }
                }
            }
        } else {
            Tervezo.TobbEszkozNyomvonalNode s = KabelSzabalyMotor.sablon(mysql, osztaly);
            if (s != null) {
                model.addElement(s.nev);
                if (s.gyerekek != null) {
                    for (Tervezo.TobbEszkozNyomvonalNode gy : s.gyerekek) {
                        if (gy != null && gy.nev != null) {
                            model.addElement(gy.nev);
                        }
                    }
                }
            }
        }
        JList<String> lista = new JList<>(model);
        JComboBox<String> valaszt = new JComboBox<>(katalogus.toArray(String[]::new));
        JButton hozzaad = new JButton("Hozzáad");
        JButton torol = new JButton("Töröl");
        JButton fel = new JButton("↑");
        JButton le = new JButton("↓");
        hozzaad.addActionListener(e -> {
            Object v = valaszt.getSelectedItem();
            if (v != null) {
                model.addElement(String.valueOf(v));
            }
        });
        torol.addActionListener(e -> {
            int i = lista.getSelectedIndex();
            if (i >= 0) {
                model.remove(i);
            }
        });
        fel.addActionListener(e -> {
            int i = lista.getSelectedIndex();
            if (i > 0) {
                String a = model.get(i - 1);
                model.set(i - 1, model.get(i));
                model.set(i, a);
                lista.setSelectedIndex(i - 1);
            }
        });
        le.addActionListener(e -> {
            int i = lista.getSelectedIndex();
            if (i >= 0 && i < model.size() - 1) {
                String a = model.get(i + 1);
                model.set(i + 1, model.get(i));
                model.set(i, a);
                lista.setSelectedIndex(i + 1);
            }
        });
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT));
        gombok.add(valaszt);
        gombok.add(hozzaad);
        gombok.add(torol);
        gombok.add(fel);
        gombok.add(le);
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JLabel("<html>Rakd össze a kábeleket (pl. 3 db a kapcsolóhoz).<br>"
                + "Az első a fő kábel, a többi vele együtt rajzolódik ugyanarra a nyomvonalra.</html>"),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(lista), BorderLayout.CENTER);
        panel.add(gombok, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(420, 280));
        int ok = JOptionPane.showConfirmDialog(parent, panel, "Kábelek összerakása",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION || model.isEmpty()) {
            return null;
        }
        String fo = model.get(0);
        List<Tervezo.TobbEszkozNyomvonalNode> gyerekek = new ArrayList<>();
        for (int i = 1; i < model.size(); i++) {
            gyerekek.add(new Tervezo.TobbEszkozNyomvonalNode(model.get(i), List.of()));
        }
        return new Tervezo.TobbEszkozNyomvonalNode(fo, gyerekek);
    }
}
