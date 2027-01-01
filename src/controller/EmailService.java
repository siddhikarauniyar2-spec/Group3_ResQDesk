package controller;

import model.EmailMessage;

/**
 * Sends emails. Volunteer Management knows only this interface, so another implementation,
 * for example the email service of a teammate, can be used without changing that screen.
 */
public interface EmailService {

    /** What is known after one attempt. */
    enum Result {
        /** The mail server accepted the email. It does not prove that somebody has read it. */
        SENT,
        /** This computer has no sender account in its environment variables. */
        NOT_CONFIGURED,
        /** The mail server did not accept the sender account or its app password. */
        LOGIN_REFUSED,
        /** No secure connection was possible, or it broke before the email was handed over. */
        NO_CONNECTION,
        /** The address is not valid, or the mail server refused the recipient or the email. */
        REJECTED,
        /**
         * The connection broke after the whole email was handed over and before the server
         * answered. Nobody can say whether it was sent. Sending again can create a second one.
         */
        UNCERTAIN
    }

    /**
     * Sends one email and waits for the answer of the mail server. That can take many
     * seconds, so it must never run on the Event Dispatch Thread. It tries only once.
     */
    Result send(EmailMessage message);
}
