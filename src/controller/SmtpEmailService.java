
package controller;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.EmailMessage;

/**
 * Sends real emails through an SMTP server with Jakarta Mail. The connection must become
 * encrypted (STARTTLS) before the login, and the certificate must belong to the server.
 * Otherwise neither the password nor the email is sent.
 */
public class SmtpEmailService implements EmailService {

    private static final Logger LOGGER = Logger.getLogger(SmtpEmailService.class.getName());

    /** The numbers at the beginning of an answer of the mail server. */
    private static final Pattern SERVER_ANSWER_PATTERN
            = Pattern.compile("[2-5]\\d\\d(?:[ -]\\d\\.\\d{1,3}\\.\\d{1,3})?(?!\\d)");

    private static final String CHARSET = "UTF-8";
    private static final String CONNECT_MILLISECONDS = "10000";
    private static final String ANSWER_MILLISECONDS = "20000";

    private final SmtpSettings settings;

    /** Uses the sender account in the environment variables of this computer. */
    public SmtpEmailService() {
        this(new SmtpSettings(System.getenv()));
    }

    public SmtpEmailService(SmtpSettings settings) {
        this.settings = settings;
    }

    @Override
    public Result send(EmailMessage message) {
        List<String> problems = settings.findProblems();
        if (!problems.isEmpty()) {
            LOGGER.log(Level.WARNING, "No email was sent. These environment variables are "
                    + "missing or not usable: {0}", problems);
            return Result.NOT_CONFIGURED;
        }

        TrackedMail mail = null;
        Result result;
        try {
            Session session = Session.getInstance(createProperties());
            mail = createMail(session, message);
            deliver(session, mail);
            result = Result.SENT;
        } catch (MessagingException | UnsupportedEncodingException
                | RuntimeException | LinkageError e) {
            result = explain(e, mail);
            LOGGER.log(Level.WARNING, "Result of sending the email: {0}. {1}",
                    new Object[]{result, describe(e)});
        }
        return result;
    }

    private Properties createProperties() {
        Properties properties = new Properties();
        properties.setProperty("mail.smtp.auth", "true");
        properties.setProperty("mail.smtp.starttls.enable", "true");
        properties.setProperty("mail.smtp.starttls.required", "true");
        properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        properties.setProperty("mail.smtp.ssl.protocols", "TLSv1.3 TLSv1.2");
        properties.setProperty("mail.smtp.connectiontimeout", CONNECT_MILLISECONDS);
        properties.setProperty("mail.smtp.timeout", ANSWER_MILLISECONDS);
        properties.setProperty("mail.smtp.writetimeout", ANSWER_MILLISECONDS);
        // Without this, the Message-ID would contain the name of this computer.
        properties.setProperty("mail.from", settings.getUsername());
        return properties;
    }

    private TrackedMail createMail(Session session, EmailMessage message)
            throws MessagingException, UnsupportedEncodingException {
        MimeBodyPart plainText = new MimeBodyPart();
        plainText.setText(message.getPlainText(), CHARSET);
        MimeBodyPart html = new MimeBodyPart();
        html.setText(message.getHtml(), CHARSET, "html");

        TrackedMail mail = new TrackedMail(session);
        mail.setFrom(new InternetAddress(
                settings.getUsername(), settings.getSenderName(), CHARSET));
        mail.setRecipient(Message.RecipientType.TO,
                new InternetAddress(message.getRecipient(), true));
        mail.setSubject(message.getSubject(), CHARSET);
        mail.setSentDate(new Date());
        mail.setHeader("Auto-Submitted", "auto-generated");
        // A mail program shows the last part that it understands.
        mail.setContent(new MimeMultipart("alternative", plainText, html));
        mail.saveChanges();
        return mail;
    }

    private void deliver(Session session, TrackedMail mail) throws MessagingException {
        Transport transport = session.getTransport("smtp");
        try {
            transport.connect(settings.getHost(), settings.getPort(),
                    settings.getUsername(), settings.getPassword());
            transport.sendMessage(mail, mail.getAllRecipients());
        } finally {
            close(transport);
        }
    }

    /** The server has already answered, so a problem while closing changes no result. */
    private void close(Transport transport) {
        try {
            transport.close();
        } catch (MessagingException e) {
            LOGGER.log(Level.FINE, "Could not close the mail connection. {0}", describe(e));
        }
    }

    /**
     * The error for the log. The exception itself is never logged: a mail server can repeat in
     * its answer what it received, for example the login or the address of a volunteer. So
     * only the numbers of an answer are kept, for example 535 5.7.8.
     */
    private String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) {
            text.append(current == error ? "" : ", caused by ")
                    .append(current.getClass().getSimpleName())
                    .append(" (").append(hideAnswer(current.getMessage())).append(")");
        }
        return text.toString();
    }

    private String hideAnswer(String message) {
        Matcher answer = SERVER_ANSWER_PATTERN.matcher(
                String.valueOf(message));

        return answer.lookingAt()
                ? answer.group()
                : "Details withheld";
    }

    /** mail is null when not even the email could be created. */
    private static Result explain(Throwable error, TrackedMail mail) {
        if (error instanceof AuthenticationFailedException && hasErrorCode(error)) {
            return Result.LOGIN_REFUSED;
        }
        if (isEmailRefused(error) || error instanceof AddressException) {
            return Result.REJECTED;
        }
        if (mail != null && mail.isHandedOver()) {
            return Result.UNCERTAIN;
        }
        // Anything that is not a mail problem is a problem of the installation, for example
        // a library that is missing in the folder lib.
        return error instanceof MessagingException
                ? Result.NO_CONNECTION : Result.NOT_CONFIGURED;
    }

    /** The library keeps the answer about the recipient in the next exception of the chain. */
    private static boolean isEmailRefused(Throwable error) {
        Throwable current = error;
        while (current instanceof MessagingException) {
            if (current instanceof SendFailedException && hasErrorCode(current)) {
                return true;
            }
            current = ((MessagingException) current).getNextException();
        }
        return false;
    }

    /**
     * True when the server itself said no: then its answer starts with a number such as 535 or
     * 550. Without a number, the connection broke and nobody refused anything.
     */
    private static boolean hasErrorCode(Throwable error) {
        return String.valueOf(error.getMessage()).matches("(?s)[45]\\d\\d.*");
    }

    /**
     * Knows whether its whole content was given to the connection. If the connection breaks
     * after that, only the server knows whether it accepted the email.
     */
    private static class TrackedMail extends MimeMessage {

        private boolean handedOver;

        TrackedMail(Session session) {
            super(session);
        }

        boolean isHandedOver() {
            return handedOver;
        }

        @Override
        public void writeTo(OutputStream output, String[] ignoredHeaders)
                throws IOException, MessagingException {
            super.writeTo(output, ignoredHeaders);
            handedOver = true;
        }
    }
}
