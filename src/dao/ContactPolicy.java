package dao;

import java.util.regex.Pattern;

/**
 * The one rule for the contact details of a volunteer. Controllers and DAOs use the same
 * methods, so a phone number that one of them accepts is never refused by another one.
 *
 * It is in the package dao, because a DAO must not depend on the package controller. It only
 * answers questions. It never changes or saves a phone number or a location.
 */
public final class ContactPolicy {

    /** The lengths of the columns volunteers.phone and volunteers.location. */
    public static final int MAX_PHONE_LENGTH = 20;
    public static final int MAX_LOCATION_LENGTH = 255;

    private static final Pattern NEPAL_MOBILE_PATTERN
            = Pattern.compile("^(?:\\+?977)?9[78]\\d{8}$");

    private ContactPolicy() {
    }

    /** True when phone and location are both valid. Both can be null. */
    public static boolean isComplete(String phone, String location) {
        return isValidPhone(phone) && isValidLocation(location);
    }

    /** A Nepal mobile number. Spaces, hyphens, brackets and the country code are allowed. */
    public static boolean isValidPhone(String phone) {
        return phone != null && hasLengthUpTo(phone, MAX_PHONE_LENGTH)
                && NEPAL_MOBILE_PATTERN.matcher(removeSeparators(phone)).matches();
    }

    public static boolean isValidLocation(String location) {
        return location != null && !location.trim().isEmpty()
                && hasLengthUpTo(location, MAX_LOCATION_LENGTH);
    }

    /**
     * Only for comparing two numbers, never for saving: "+977 984-1234567", "9779841234567"
     * and "9841234567" give the same text.
     */
    public static String toPhoneKey(String phone) {
        return phone == null ? "" : removeSeparators(phone)
                .replaceFirst("^\\+?977(?=9\\d{9}$)", "");
    }

    private static String removeSeparators(String phone) {
        return phone.replaceAll("[\\s()-]", "");
    }

    /** MySQL counts characters in the same way, also outside the basic letters. */
    private static boolean hasLengthUpTo(String text, int maxLength) {
        return text.codePointCount(0, text.length()) <= maxLength;
    }
}
