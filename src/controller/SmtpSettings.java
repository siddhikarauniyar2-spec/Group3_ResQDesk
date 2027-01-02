package controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The sender account. Everything comes from environment variables of this computer, as the
 * database password does. The user name and the password have no default value, and the
 * password is never written anywhere.
 */
public class SmtpSettings {

    public static final String USERNAME = "RESQDESK_SMTP_USERNAME";
    public static final String PASSWORD = "RESQDESK_SMTP_PASSWORD";
    /** These three are optional. */
    public static final String SENDER_NAME = "RESQDESK_SMTP_SENDER_NAME";
    public static final String HOST = "RESQDESK_SMTP_HOST";
    public static final String PORT = "RESQDESK_SMTP_PORT";

    private static final String DEFAULT_SENDER_NAME = "ResQDesk Notifications";
    private static final String DEFAULT_HOST = "smtp.gmail.com";
    private static final int DEFAULT_PORT = 587;
    private static final int HIGHEST_PORT = 65535;
    private static final int NOT_A_PORT = 0;

    private final String username;
    private final String password;
    private final String senderName;
    private final String host;
    private final int port;

    /** variables is System.getenv(), or a map with the same names in a test. */
    public SmtpSettings(Map<String, String> variables) {
        username = read(variables, USERNAME, "");
        senderName = read(variables, SENDER_NAME, DEFAULT_SENDER_NAME);
        host = read(variables, HOST, DEFAULT_HOST);
        port = readPort(read(variables, PORT, String.valueOf(DEFAULT_PORT)));
        // Google shows an app password in four groups. The spaces do not belong to it.
        String savedPassword = read(variables, PASSWORD, "");
        password = host.equalsIgnoreCase(DEFAULT_HOST)
                ? savedPassword.replace(" ", "") : savedPassword;
    }

    /** The names, never the values, of the variables that are missing or not usable. */
    public List<String> findProblems() {
        List<String> names = new ArrayList<>();
        if (!username.contains("@")) {
            names.add(USERNAME);
        }
        if (password.isEmpty()) {
            names.add(PASSWORD);
        }
        if (port == NOT_A_PORT) {
            names.add(PORT);
        }
        return names;
    }

    /** The full email address of the sender account. */
    public String getUsername() {
        return username;
    }

    String getPassword() {
        return password;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    private static String read(Map<String, String> variables, String name,
                               String defaultValue) {
        String value = variables.get(name);
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    private static int readPort(String text) {
        try {
            int number = Integer.parseInt(text);
            return number > 0 && number <= HIGHEST_PORT ? number : NOT_A_PORT;
        } catch (NumberFormatException e) {
            return NOT_A_PORT;
        }
    }
}
