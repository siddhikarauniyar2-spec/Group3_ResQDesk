package model;

/** One email to one person, as plain text and as HTML with the same content. */
public class EmailMessage {

    private final String recipient;
    private final String subject;
    private final String plainText;
    private final String html;

    public EmailMessage(String recipient, String subject, String plainText, String html) {
        this.recipient = recipient;
        this.subject = subject;
        this.plainText = plainText;
        this.html = html;
    }

    /** One email address, without a name. */
    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getPlainText() {
        return plainText;
    }

    public String getHtml() {
        return html;
    }
}
