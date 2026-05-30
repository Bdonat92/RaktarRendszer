package ui.components;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import ui.theme.AppTheme;

/**
 * Szegmentált gombsor a munka adatlap táblanézeteinek választásához; a logika továbbra is egy rejtett {@link JComboBox}-on fut.
 */
public final class MunkaAdatlapNezetValaszto extends JPanel {

    private final JComboBox<?> combo;
    private final List<JToggleButton> buttons = new ArrayList<>();
    private ButtonGroup group = new ButtonGroup();
    private boolean syncingFromCombo;

    public MunkaAdatlapNezetValaszto(JComboBox<?> combo) {
        this.combo = combo;
        setOpaque(false);
        FlowLayout fl = new FlowLayout(FlowLayout.LEFT, 6, 2);
        fl.setAlignOnBaseline(true);
        setLayout(fl);
        rebuild();
        combo.addActionListener(e -> {
            if (!syncingFromCombo) {
                syncButtonsFromCombo();
            }
        });
    }

    /** Újraépíti a gombokat (pl. dinamikus „Ház paraméterei” elem után). */
    public void rebuild() {
        removeAll();
        buttons.clear();
        group = new ButtonGroup();

        int n = combo.getItemCount();
        for (int i = 0; i < n; i++) {
            Object item = combo.getItemAt(i);
            String label = item != null ? item.toString() : "";
            JToggleButton tb = new JToggleButton(label);
            tb.setFont(AppTheme.FONT_NORMAL);
            tb.setFocusPainted(false);
            tb.setOpaque(true);
            tb.setBorderPainted(true);
            tb.setMargin(new Insets(7, 12, 7, 12));
            tb.setToolTipText(label);
            final int idx = i;
            tb.addActionListener(e -> {
                if (tb.isSelected()) {
                    syncingFromCombo = true;
                    combo.setSelectedIndex(idx);
                    syncingFromCombo = false;
                    refreshStyles();
                }
            });
            tb.getModel().addChangeListener(e -> styleButton(tb));
            group.add(tb);
            add(tb);
            buttons.add(tb);
        }
        syncButtonsFromCombo();
        revalidate();
        repaint();
    }

    private void syncButtonsFromCombo() {
        int sel = combo.getSelectedIndex();
        if (sel < 0 && !buttons.isEmpty()) {
            sel = 0;
        }
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setSelected(i == sel);
        }
        refreshStyles();
    }

    private void refreshStyles() {
        for (JToggleButton b : buttons) {
            styleButton(b);
        }
    }

    private void styleButton(JToggleButton b) {
        boolean on = b.isSelected();
        if (on) {
            b.setBackground(AppTheme.ACCENT);
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.ACCENT, 1),
                new EmptyBorder(6, 11, 6, 11)));
        } else {
            b.setBackground(AppTheme.BG_CARD);
            b.setForeground(AppTheme.TEXT_PRIMARY);
            b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.BORDER, 1),
                new EmptyBorder(6, 11, 6, 11)));
        }
    }
}
