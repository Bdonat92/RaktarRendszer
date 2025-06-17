package FoSzal;

import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

/*import java.io.UnsupportedEncodingException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
//import javax.activation.*;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;


public class EmailKuldes {
    private static final Logger logger = Logger.getLogger(EmailKuldes.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet FoAblak = null;

    
    public EmailKuldes(KezeloFelulet ablak) {
        FoAblak = ablak;
        
        
        final String username = "info@borotakft.hu";
        final String password = "Borota12";

        Properties props = new Properties();
        props.put("mail.smtp.auth", true);
        props.put("mail.smtp.starttls.enable", true);
        props.put("mail.smtp.host", "mail.borotakft.hu");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props,
                new javax.mail.Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                });

        try {

            Message message = new MimeMessage(session);
            try {
                message.setFrom(new InternetAddress("info@borotakft.hu","Borota KFT"));
            } catch (UnsupportedEncodingException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            message.setRecipients(Message.RecipientType.TO,
                    InternetAddress.parse("borotadonat@gmail.com"));
            message.setSubject("HELLO");
            message.setText("ASDFSDF");

            MimeBodyPart messageBodyPart = new MimeBodyPart();

            Multipart multipart = new MimeMultipart();

            messageBodyPart = new MimeBodyPart();
            String file = "c:\\teszt.xlsx";
            String fileName = "teszt.xlsx";
            DataSource source = new FileDataSource(file);
            messageBodyPart.setDataHandler(new DataHandler(source));
            messageBodyPart.setFileName(fileName);
            multipart.addBodyPart(messageBodyPart);

            message.setContent(multipart);

            logger.info("Sending");

            Transport.send(message);

            logger.info("Done");

        } catch (MessagingException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
        
        
    }
}
*/