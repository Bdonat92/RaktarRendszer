package TermekKezeles;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;

public final class MennyisegiEgysegek {
    private static final String[] EGYSEGEK = {
        "Darab",
        "<html>m<sup>2</sup></html>",
        "Fm",
        "Szál",
        "Zsák",
        "Csomag",
        "Köteg",
        "Doboz",
        "Tábla",
        "Vödör",
        "Kg",
        "<html>m<sup>3</sup></html>"
    };

    private MennyisegiEgysegek() {
    }

    public static DefaultComboBoxModel<String> model() {
        return new DefaultComboBoxModel<>(EGYSEGEK.clone());
    }

    public static DefaultComboBoxModel<String> modelNincsElemmel() {
        String[] egysegek = new String[EGYSEGEK.length + 1];
        egysegek[0] = "Nincs";
        System.arraycopy(EGYSEGEK, 0, egysegek, 1, EGYSEGEK.length);
        return new DefaultComboBoxModel<>(egysegek);
    }

    public static void biztositValaszthatoErteket(JComboBox comboBox, String ertek) {
        if (ertek == null || ertek.isEmpty()) {
            return;
        }
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            if (ertek.equals(comboBox.getItemAt(i))) {
                return;
            }
        }
        comboBox.addItem(ertek);
    }
}
