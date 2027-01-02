package MunkaKezeles.szakagi;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JInternalFrame;
import ui.theme.AppTheme;

/**
 * Korábbi külön szakági anyagablak. A fő út a közös Normák fa;
 * ez az ablak ugyanazt a kereső/szerkesztő panelt mutatja, ha külön kell.
 */
public class SzakagiAnyagAblak extends JInternalFrame {

    private final KezeloFelulet foAblak;
    private final SzakagiAnyagPanel panel;

    public SzakagiAnyagAblak(KezeloFelulet foAblak) {
        super("Szakági anyagok", true, true, true, true);
        this.foAblak = foAblak;
        this.panel = new SzakagiAnyagPanel(new SzakagiTarolo(foAblak.mysql), null);
        setName("SzakagiAnyagAblak");
        setSize(1100, 680);
        setPreferredSize(new Dimension(1100, 680));
        setLocation(60, 30);
        getContentPane().add(panel, BorderLayout.CENTER);
        AppTheme.styleFrameTree(this);
        beill();
    }

    public SzakagiAnyagPanel panel() {
        return panel;
    }

    private void beill() {
        AppTheme.makeInternalFrameFrameless(this);
        setBorder(BorderFactory.createEmptyBorder());
        if (foAblak != null && KezeloFelulet.ValtoAblak != null) {
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(true);
            }
            KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
            int idx = KezeloFelulet.ValtoAblak.getTabCount() - 1;
            KezeloFelulet.ValtoAblak.setSelectedIndex(idx);
        }
        setVisible(true);
    }
}
