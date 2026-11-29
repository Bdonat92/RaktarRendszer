package EmailKezeles;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.text.Caret;
import javax.swing.text.DefaultCaret;
import org.fit.cssbox.swingbox.BrowserPane;
import org.fit.cssbox.swingbox.SwingBoxEditorKit;
import org.fit.net.DataURLHandler;

/**
 * CSSBox/SwingBox alapú HTML előnézet emailhez.
 * A stock {@link BrowserPane#init()} Java 9+ alatt elhasal (elavult SSL provider),
 * ezért saját init + base64 data-URL betöltés.
 */
final class EmailHtmlPreviewPane extends BrowserPane {

    private static final long serialVersionUID = 1L;
    private static final Logger logger = Logger.getLogger(EmailHtmlPreviewPane.class.getName());

    EmailHtmlPreviewPane() {
        super();
    }

    @Override
    protected void init() {
        // Ne hívjuk a szülő SSL/system-property hackjeit (Java 26-on ClassNotFound).
        setEditable(false);
        setEditorKit(new SwingBoxEditorKit());
        setContentType("text/html");
        activateTooltip(true);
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
