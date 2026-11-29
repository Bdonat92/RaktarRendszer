package EmailKezeles;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JEditorPane;
import javax.swing.text.Caret;
import javax.swing.text.DefaultCaret;
import org.fit.cssbox.swingbox.SwingBoxEditorKit;
import org.fit.net.DataURLHandler;

/**
 * CSSBox/SwingBox alapú HTML előnézet emailhez.
 * A stock SwingBox BrowserPane Java 9+ alatt elhasal (elavult SSL provider),
 * ezért közvetlen JEditorPane + saját init + base64 data-URL betöltés.
 */
final class EmailHtmlPreviewPane extends JEditorPane {

    private static final long serialVersionUID = 1L;
    private static final Logger logger = Logger.getLogger(EmailHtmlPreviewPane.class.getName());

    EmailHtmlPreviewPane() {
        super();
        init();
    }

    private void init() {
        // Ne töltsük be a SwingBox BrowserPane SSL/system-property hackjeit.
        setEditable(false);
        setEditorKit(new SwingBoxEditorKit());
        setContentType("text/html");
        Caret caret = getCaret();
        if (caret instanceof DefaultCaret) {
            ((DefaultCaret) caret).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        }
    }

    @Override
    public void setText(String t) {
        if (t == null) {
            t = "";
        }
        try {
            // A setPage aszinkron lehet; ne maradjon közben az előző levél nem üres
            // dokumentuma, mert azt a hívó tévesen sikeres új rendernek látná.
            setDocument(getEditorKit().createDefaultDocument());
            String b64 = Base64.getEncoder().encodeToString(t.getBytes(StandardCharsets.UTF_8));
            URL url = DataURLHandler.createURL(null, "data:text/html;charset=utf-8;base64," + b64);
            setPage(url);
        } catch (IOException | RuntimeException ex) {
            logger.log(Level.FINE, "SwingBox setText sikertelen", ex);
            throw new IllegalStateException("SwingBox HTML betöltés sikertelen", ex);
        }
    }

    /** Üres / használhatatlan dokumentum (fehér képernyő elkerülése). */
    boolean uresVagyHasznalhatatlan() {
        try {
            javax.swing.text.Document doc = getDocument();
            if (doc == null) {
                return true;
            }
            int len = doc.getLength();
            if (len <= 0) {
                return true;
            }
            String txt = doc.getText(0, Math.min(len, 80)).trim();
            return txt.isEmpty();
        } catch (Exception ex) {
            return true;
        }
    }
}
