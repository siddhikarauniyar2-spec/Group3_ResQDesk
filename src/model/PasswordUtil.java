package model;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordUtil {

    private PasswordUtil() { }

    public static String hash(char[] password) {
        return BCrypt.hashpw(new String(password), BCrypt.gensalt(12));
    }

    public static boolean verify(char[] password, String stored) {
        try {
            return BCrypt.checkpw(new String(password), stored);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
