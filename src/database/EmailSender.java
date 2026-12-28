package database;

import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailSender {

    private static final String FROM = System.getenv("RESQDESK_EMAIL");
    private static final String APP_PASSWORD = System.getenv("RESQDESK_APP_PASSWORD");

    public static void sendResetEmail(String to, String token) throws MessagingException {
        if (FROM == null || APP_PASSWORD == null) {
    throw new IllegalStateException(
        "Email credentials are missing. Check Windows environment variables."
    );
}
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(FROM, APP_PASSWORD);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(FROM));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject("ResQDesk - Password Reset");
        message.setText("Your ResQDesk verification code is:\n\n" + token
                + "\n\nThis code expires in 15 minutes."
                + "\nIf you did not request this, please ignore this email.");

        Transport.send(message);
    }
}
