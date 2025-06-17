package FoSzal;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.JTextField;

class NaptarValaszt extends MouseAdapter{
    protected JTable list;
    KezeloFelulet FoAblak;
    Naptar naptar;
    JTextField BeviteliMezo;

    public NaptarValaszt(JTable l, KezeloFelulet fo, Naptar ablak, JTextField beviteliMezo) {
        list = l;
        FoAblak = fo;
        naptar = ablak;
        BeviteliMezo = beviteliMezo;
    }

@Override
    public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 1) {
            int ho = 0;
                for(int a = 0; a < naptar.months.length; a++) {
                    if(naptar.months[a].equals(naptar.lblMonth.getText())) {
                        ho = a +1;
                        a = naptar.months.length;
                        break;
                    }
                }
                
            BeviteliMezo.setText(naptar.cmbYear.getSelectedItem().toString()+"."+ho+"."+list.getValueAt(list.getSelectedRow(), list.getSelectedColumn()));
            naptar.dispose();
        }
    }
}