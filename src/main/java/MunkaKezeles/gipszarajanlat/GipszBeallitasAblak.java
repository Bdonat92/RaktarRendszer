package MunkaKezeles.gipszarajanlat;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Közös gipszkarton számítási beállítások (óradíj, létszám, haszonkulcs, pótlékok, hulladékelszállítás, ÁFA).
 * Mentés a {@code gipsz_beallitas} táblába.
 */
public class GipszBeallitasAblak extends JDialog {

    private final KezeloFelulet foAblak;
    private final Runnable mentve;

    private GipszTarolo tarolo;
    private GipszBeallitas beallitas;

    private final JTextField oradijMezo = new JTextField(10);
    private final JTextField magViszonyMezo = new JTextField(8);
    private final JTextField magPotlekMezo = new JTextField(8);
    private final JTextField magPlafonMezo = new JTextField(8);
    private final JTextField tavViszonyMezo = new JTextField(8);
    private final JTextField tavPotlekMezo = new JTextField(8);
    private final JTextField tavPlafonMezo = new JTextField(8);
    private final JTextField emeletPotlekMezo = new JTextField(8);
    private final JTextField sebessegMezo = new JTextField(8);
    private final JTextField ingyenesUtazasMezo = new JTextField(8);
    private final JTextField napiOraMezo = new JTextField(8);
    private final JTextField letszamMezo = new JTextField(8);
    private final JTextField haszonMezo = new JTextField(8);
    private final JTextField haszonAlacsonyMezo = new JTextField(8);
    private final JTextField haszonMagasMezo = new JTextField(8);
    private final JTextField haszonC0Mezo = new JTextField(8);
    private final JTextField haszonPMezo = new JTextField(8);
    private final GipszHaszonGorbePanel gorbePanel = new GipszHaszonGorbePanel();
    private final JTextField hulladekMezo = new JTextField(8);
    private final JTextField kontenerM3Mezo = new JTextField(8);
    private final JTextField kontenerFtMezo = new JTextField(8);
    private final JTextField pakolasMezo = new JTextField(8);
    private final JTextField elszallitasMezo = new JTextField(8);
    private final JTextField afaMezo = new JTextField(8);

    public GipszBeallitasAblak(Window szulo, KezeloFelulet foAblak, Runnable mentve) {
        super(szulo, "Gipszkarton beállítások", ModalityType.APPLICATION_MODAL);
        this.foAblak = foAblak;
        this.mentve = mentve;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        felepit();
        betolt();
        pack();
        setMinimumSize(new Dimension(920, 560));
        setSize(1020, 720);
        setLocationRelativeTo(szulo != null ? szulo : foAblak);
    }

    private void felepit() {
        JPanel mezoPanel = new JPanel(new GridBagLayout());
        int y = 0;
        y = sor(mezoPanel, y, "Alap óradíj (Ft/óra)", oradijMezo);
        y = sor(mezoPanel, y, "Munkamagasság viszonyítás (m)", magViszonyMezo);
        y = sor(mezoPanel, y, "Munkamagasság pótlék (% / m)", magPotlekMezo);
        y = sor(mezoPanel, y, "Munkamagasság plafon (m)", magPlafonMezo);
        y = sor(mezoPanel, y, "Ingyenes vízszintes hordás (m)", tavViszonyMezo);
        y = sor(mezoPanel, y, "Vízszintes hordás pótlék (% / 10 m)", tavPotlekMezo);
        y = sor(mezoPanel, y, "Vízszintes hordás plafon (m)", tavPlafonMezo);
        y = sor(mezoPanel, y, "Emeletenkénti időpótlék (%)", emeletPotlekMezo);
        y = sor(mezoPanel, y, "Ingyenes utazás (km)", ingyenesUtazasMezo);
        y = sor(mezoPanel, y, "Utazási sebesség (km/h)", sebessegMezo);
        y = sor(mezoPanel, y, "Napi munkaóra", napiOraMezo);
        y = sor(mezoPanel, y, "Hányan végzik", letszamMezo);
        y = sor(mezoPanel, y, "Haszonkulcs %", haszonMezo);
        haszonMezo.setToolTipText("Kézi haszonkulcs, ha az ajánlaton az automatikus görbe ki van kapcsolva.");
        y = sor(mezoPanel, y, "Alacsony egységár haszonkulcsa (min)", haszonAlacsonyMezo);
        haszonAlacsonyMezo.setToolTipText("Régi mező, a mentésben megmarad. Az automatikus haszonkulcsot a diagram adja.");
        y = sor(mezoPanel, y, "Magas egységár haszonkulcsa (max)", haszonMagasMezo);
        haszonMagasMezo.setToolTipText("Régi mező, a mentésben megmarad. Az automatikus haszonkulcsot a diagram adja.");
        y = sor(mezoPanel, y, "Középköltség C0 (Ft)", haszonC0Mezo);
        haszonC0Mezo.setToolTipText("Régi mező, a mentésben megmarad. Az automatikus haszonkulcsot a diagram adja.");
        y = sor(mezoPanel, y, "Meredekség p", haszonPMezo);
        haszonPMezo.setToolTipText("Régi mező, a mentésben megmarad. Az automatikus haszonkulcsot a diagram adja.");
        y = megjegyzes(mezoPanel, y, "Az automatikus haszonkulcsot a jobb oldali diagram számolja.");
        y = sor(mezoPanel, y, "Alap hulladék %", hulladekMezo);
        y = sor(mezoPanel, y, "Konténer m3", kontenerM3Mezo);
        y = sor(mezoPanel, y, "Konténer Ft/db", kontenerFtMezo);
        y = sor(mezoPanel, y, "Pakolás óra/m3", pakolasMezo);
        y = sor(mezoPanel, y, "Elszállítás Ft/m3", elszallitasMezo);
        sor(mezoPanel, y, "Alap ÁFA %", afaMezo);

        JPanel belso = new JPanel(new BorderLayout());
        belso.add(mezoPanel, BorderLayout.NORTH);
        JScrollPane gorgeto = new JScrollPane(belso);
        gorgeto.setBorder(BorderFactory.createEmptyBorder());
        gorgeto.getVerticalScrollBar().setUnitIncrement(16);

        JPanel tart = new JPanel(new BorderLayout(8, 0));
        tart.setBorder(BorderFactory.createTitledBorder("Közös beállítás"));
        tart.add(gorgeto, BorderLayout.CENTER);
        tart.add(gorbePanel.keret(), BorderLayout.EAST);

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton mentesGomb = new JButton("Mentés");
        mentesGomb.addActionListener(e -> mentes());
        JButton bezarGomb = new JButton("Bezárás");
        bezarGomb.addActionListener(e -> dispose());
        gombok.add(mentesGomb);
        gombok.add(bezarGomb);

        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));
        gyoker.add(tart, BorderLayout.CENTER);
        gyoker.add(gombok, BorderLayout.SOUTH);
        setContentPane(gyoker);
    }

    private void betolt() {
        try {
            tarolo = new GipszTarolo(foAblak.mysql);
            tarolo.biztositTablakEsAlapadatok();
            beallitas = tarolo.beallitas();
        } catch (Exception ex) {
            hiba(ex);
        }
        if (beallitas == null) {
            beallitas = new GipszBeallitas();
        }
        mezoKitolt();
    }

    private void mezoKitolt() {
        oradijMezo.setText(GipszArajanlatAblak.szam(beallitas.oradij));
        magViszonyMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagViszonyitasM));
        magPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagPotlek * 100d));
        magPlafonMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagPlafonM));
        tavViszonyMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagViszonyitasM));
        tavPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagPotlek * 100d));
        tavPlafonMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagPlafonM));
        emeletPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.emeletPotlek * 100d));
        sebessegMezo.setText(GipszArajanlatAblak.szam(beallitas.utazasKmPerOra));
        ingyenesUtazasMezo.setText(GipszArajanlatAblak.szam(beallitas.ingyenesUtazasKm));
        napiOraMezo.setText(GipszArajanlatAblak.szam(beallitas.napiOra > 0 ? beallitas.napiOra : 8));
        letszamMezo.setText(Integer.toString(beallitas.letszam < 1 ? 2 : beallitas.letszam));
        haszonMezo.setText(GipszArajanlatAblak.szam(beallitas.haszonSzazalek));
        haszonAlacsonyMezo.setText(GipszArajanlatAblak.szam(beallitas.haszonAlacsony));
        haszonMagasMezo.setText(GipszArajanlatAblak.szam(beallitas.haszonMagas));
        haszonC0Mezo.setText(GipszArajanlatAblak.szam(beallitas.haszonC0));
        haszonPMezo.setText(GipszArajanlatAblak.szam(beallitas.haszonP));
        gorbePanel.beallit(beallitas.haszonGorbe);
        hulladekMezo.setText(GipszArajanlatAblak.szam(beallitas.hulladek * 100d));
        kontenerM3Mezo.setText(GipszArajanlatAblak.szam(beallitas.kontenerM3));
        kontenerFtMezo.setText(GipszArajanlatAblak.szam(beallitas.kontenerFt));
        pakolasMezo.setText(GipszArajanlatAblak.szam(beallitas.pakolasOraPerM3));
        elszallitasMezo.setText(GipszArajanlatAblak.szam(beallitas.elszallitasFtPerM3));
        afaMezo.setText(GipszArajanlatAblak.szam(beallitas.afaSzazalek));
    }

    private void mentes() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        try {
            beallitasOlvas();
            tarolo.mentesBeallitas(beallitas);
            info("Beállítások mentve.");
            if (mentve != null) {
                mentve.run();
            }
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void beallitasOlvas() {
        beallitas.oradij = kotelezo(oradijMezo, "Alap óradíj");
        beallitas.magassagViszonyitasM = kotelezo(magViszonyMezo, "Munkamagasság viszonyítás");
        beallitas.magassagPotlek = kotelezo(magPotlekMezo, "Munkamagasság pótlék") / 100d;
        beallitas.magassagPlafonM = kotelezo(magPlafonMezo, "Munkamagasság plafon");
        beallitas.tavolsagViszonyitasM = kotelezo(tavViszonyMezo, "Ingyenes vízszintes hordás");
        beallitas.tavolsagPotlek = kotelezo(tavPotlekMezo, "Vízszintes hordás pótlék") / 100d;
        beallitas.tavolsagPlafonM = kotelezo(tavPlafonMezo, "Vízszintes hordás plafon");
        beallitas.emeletPotlek = kotelezo(emeletPotlekMezo, "Emeletenkénti időpótlék") / 100d;
        beallitas.ingyenesUtazasKm = kotelezo(ingyenesUtazasMezo, "Ingyenes utazás");
        beallitas.utazasKmPerOra = kotelezo(sebessegMezo, "Utazási sebesség");
        beallitas.napiOra = kotelezo(napiOraMezo, "Napi munkaóra");
        int fo = (int) Math.round(kotelezo(letszamMezo, "Hányan végzik"));
        beallitas.letszam = fo < 1 ? 1 : fo;
        beallitas.haszonSzazalek = kotelezo(haszonMezo, "Haszonkulcs %");
        beallitas.haszonAlacsony = kotelezo(haszonAlacsonyMezo, "Alacsony egységár haszonkulcsa (min)");
        beallitas.haszonMagas = kotelezo(haszonMagasMezo, "Magas egységár haszonkulcsa (max)");
        beallitas.haszonC0 = kotelezo(haszonC0Mezo, "Középköltség C0 (Ft)");
        beallitas.haszonP = kotelezo(haszonPMezo, "Meredekség p");
        beallitas.haszonGorbe = gorbePanel.szoveg();
        beallitas.hulladek = kotelezo(hulladekMezo, "Alap hulladék") / 100d;
        beallitas.kontenerM3 = kotelezo(kontenerM3Mezo, "Konténer m3");
        beallitas.kontenerFt = kotelezo(kontenerFtMezo, "Konténer Ft/db");
        beallitas.pakolasOraPerM3 = kotelezo(pakolasMezo, "Pakolás óra/m3");
        beallitas.elszallitasFtPerM3 = kotelezo(elszallitasMezo, "Elszállítás Ft/m3");
        beallitas.afaSzazalek = kotelezo(afaMezo, "Alap ÁFA");
    }

    private double kotelezo(JTextField mezo, String cim) {
        Double v = GipszArajanlatAblak.olvas(mezo.getText());
        if (v == null) {
            throw new IllegalArgumentException("Hiányzó vagy hibás szám: " + cim);
        }
        return v;
    }

    private void hiba(Exception ex) {
        hiba(hibaSzoveg(ex));
    }

    private void hiba(String uzenet) {
        JOptionPane.showMessageDialog(this, uzenet, "Hiba", JOptionPane.ERROR_MESSAGE);
    }

    private void info(String uzenet) {
        JOptionPane.showMessageDialog(this, uzenet, "Gipszkarton beállítások", JOptionPane.INFORMATION_MESSAGE);
    }

    private static String hibaSzoveg(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        sb.append(ex.getClass().getSimpleName());
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            sb.append(": ").append(ex.getMessage());
        }
        Throwable ok = ex.getCause();
        if (ok != null && ok.getMessage() != null && !ok.getMessage().isBlank()) {
            sb.append("\n").append(ok.getMessage());
        }
        return sb.toString();
    }

    private static int sor(JPanel panel, int y, String cim, JComponent mezo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 8, 3, 8);
        c.weightx = 0;
        panel.add(new JLabel(cim), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(mezo, c);
        return y + 1;
    }

    private static int megjegyzes(JPanel panel, int y, String szoveg) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 8, 8, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel(szoveg), c);
        return y + 1;
    }

    /** Megnyitás az árajánlat ablakból. */
    public static void megnyit(Component szulo, KezeloFelulet foAblak, Runnable mentve) {
        Window window = szulo == null ? null : SwingUtilities.getWindowAncestor(szulo);
        if (window == null && foAblak != null) {
            window = SwingUtilities.getWindowAncestor(foAblak);
        }
        GipszBeallitasAblak ablak = new GipszBeallitasAblak(window, foAblak, mentve);
        ablak.setVisible(true);
    }
}
