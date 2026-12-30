package MunkaKezeles.gipszarajanlat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class GipszKoltsegvetesOszlopDialogTest {

    @Test
    void setValueAtNemRekurzivHaAFrissitesUjraHivja() {
        GipszKoltsegvetesOlvaso.OszlopKep kep = kep(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár"));
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        GipszKoltsegvetesOszlopDialog.SzerepModell modell =
                new GipszKoltsegvetesOszlopDialog.SzerepModell(kep, mapping);
        AtomicInteger hivas = new AtomicInteger();
        modell.setFrissit(() -> {
            int db = hivas.incrementAndGet();
            if (db > 8) {
                fail("A szerep beállítása rekurzívan újrahívta a frissítést.");
            }
            modell.setValueAt(GipszKoltsegvetesOszlop.Szerep.MENNYISEG, 1, 2);
        });
        modell.setValueAt(GipszKoltsegvetesOszlop.Szerep.MEGNEVEZES, 0, 2);
        assertEquals(1, hivas.get());
        assertEquals(GipszKoltsegvetesOszlop.Szerep.MEGNEVEZES, mapping.szerep(0));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.MENNYISEG, mapping.szerep(1));
        assertTrue(mapping.kezi);
        assertTrue(mapping.folytathato());
    }

    @Test
    void tablaSzerkesztesLezarasNemOmlikOssze() {
        GipszKoltsegvetesOlvaso.OszlopKep kep = kep(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár", "Egységár"));
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        mapping.fejlecCimkek = new java.util.ArrayList<>(kep.fejlecCimkek);
        assertFalse(mapping.folytathato());
        GipszKoltsegvetesOszlopDialog.SzerepModell modell =
                new GipszKoltsegvetesOszlopDialog.SzerepModell(kep, mapping);
        JTable tabla = new JTable(modell);
        JComboBox<GipszKoltsegvetesOszlop.Szerep> combo =
                new JComboBox<>(GipszKoltsegvetesOszlop.Szerep.values());
        tabla.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(combo));
        AtomicInteger hivas = new AtomicInteger();
        modell.setFrissit(() -> {
            int db = hivas.incrementAndGet();
            if (db > 8) {
                fail("A tábla szerkesztésének lezárása rekurzívan újrahívta a frissítést.");
            }
            if (!modell.alkalmazasFolyamatban()
                    && tabla.isEditing() && tabla.getCellEditor() != null) {
                tabla.getCellEditor().stopCellEditing();
            }
        });
        modell.addTableModelListener(new TableModelListener() {
            @Override
            public void tableChanged(TableModelEvent e) {
                if (e.getFirstRow() == TableModelEvent.HEADER_ROW) {
                    fail("A szerepváltás nem küldhet teljes tábla-adatváltozást.");
                }
            }
        });
        assertTrue(tabla.editCellAt(3, 2));
        combo.setSelectedItem(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR);
        if (tabla.isEditing() && tabla.getCellEditor() != null) {
            assertTrue(tabla.getCellEditor().stopCellEditing());
        }
        assertEquals(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR, mapping.szerep(3));
        assertEquals(-1, mapping.egysegar);
        assertTrue(mapping.kezi);
        assertTrue(mapping.folytathato());
        modell.setValueAt(GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR, 4, 2);
        assertEquals(GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR, mapping.szerep(4));
        assertTrue(mapping.folytathato());
        assertTrue(hivas.get() >= 1);
        assertTrue(hivas.get() <= 8);
    }

    @Test
    void egyOszlopEgySzerepKeziFelulirassal() {
        GipszKoltsegvetesOlvaso.OszlopKep kep = kep(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár"));
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        GipszKoltsegvetesOszlopDialog.SzerepModell modell =
                new GipszKoltsegvetesOszlopDialog.SzerepModell(kep, mapping);
        modell.setValueAt(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR, 3, 2);
        modell.setValueAt(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR, 2, 2);
        assertEquals(2, mapping.anyagEgysegar);
        assertEquals(-1, mapping.egysegar);
        assertEquals(GipszKoltsegvetesOszlop.Szerep.NINCS, mapping.szerep(3));
        assertEquals(-1, mapping.egyseg);
        assertTrue(mapping.kezi);
        assertTrue(mapping.folytathato());
    }

    @Test
    void ketEgysegarKeziValasztasNelkulNemFolytathato() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár", "Egységár"));
        mapping.fejlecCimkek = new java.util.ArrayList<>(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár", "Egységár"));
        assertTrue(mapping.bizonytalan);
        assertEquals(-1, mapping.egysegar);
        assertFalse(mapping.folytathato());
        mapping.oszlopSzerep(3, GipszKoltsegvetesOszlop.Szerep.EGYSEGAR);
        assertTrue(mapping.kezi);
        assertEquals(3, mapping.egysegar);
        assertTrue(mapping.folytathato());
    }

    @Test
    void megnevezesEsMennyisegElegATovabbhoz() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység"));
        mapping.fejlecCimkek = new java.util.ArrayList<>(List.of(
                "Megnevezés", "Mennyiség", "Egység"));
        assertEquals(0, mapping.megnevezes);
        assertEquals(1, mapping.mennyiseg);
        assertFalse(mapping.vanEgysegarOszlop());
        assertTrue(mapping.folytathato());
    }

    private static GipszKoltsegvetesOlvaso.OszlopKep kep(List<String> cimkek) {
        return new GipszKoltsegvetesOlvaso.OszlopKep(
                "Költségvetés", 0, 0, 1, cimkek, List.of(), List.of(), "");
    }
}
