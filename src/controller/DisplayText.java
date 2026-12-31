package controller;

import dao.VolunteerAssignmentDao;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.AvailabilityOption;
import model.Skill;

/**
 * Turns saved data into short text for both volunteer screens. It creates no components.
 */
final class DisplayText {

    private static final int DAYS_IN_WEEK = 7;
    private static final int SHORT_NAME_LENGTH = 16;
    private static final DateTimeFormatter DATE_FORMAT
            = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH);

    private DisplayText() {
    }

    static List<String> skillNames(List<Skill> skills) {
        List<String> names = new ArrayList<>();
        for (Skill skill : skills) {
            names.add(skill.getSkillName());
        }
        return names;
    }

    static List<String> optionNames(List<AvailabilityOption> options) {
        List<String> names = new ArrayList<>();
        for (AvailabilityOption option : options) {
            names.add(option.getOptionName());
        }
        return names;
    }

    /** Example: "First Aid, Driving +2". Long names are shortened, so the number stays visible. */
    static String shortList(List<String> names, int limit) {
        List<String> firstNames = new ArrayList<>();
        for (int i = 0; i < names.size() && i < limit; i++) {
            firstNames.add(shorten(names.get(i), SHORT_NAME_LENGTH));
        }

        String text = String.join(", ", firstNames);
        return names.size() > limit ? text + " +" + (names.size() - limit) : text;
    }

    /** Cuts long text and ends it with "...". */
    static String shorten(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.codePointCount(0, text.length()) <= maxLength) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, maxLength - 3)).trim() + "...";
    }

    /** "Daily", "Weekdays", "Weekends", or ranges such as "Mon-Wed, Sun". */
    static String daysSummary(List<AvailabilityOption> days) {
        boolean[] selected = markSelectedDays(days);
        int weekdays = 0;
        for (int day = 1; day <= 5; day++) {
            weekdays += selected[day] ? 1 : 0;
        }
        int weekendDays = (selected[6] ? 1 : 0) + (selected[7] ? 1 : 0);

        if (weekdays == 5 && weekendDays == 2) {
            return "Daily";
        }
        if (weekdays == 5 && weekendDays == 0) {
            return "Weekdays";
        }
        if (weekdays == 0 && weekendDays == 2) {
            return "Weekends";
        }
        return dayRanges(days);
    }

    /** Three or more days in a row become a range: "Mon-Fri", "Mon, Tue, Sun". */
    static String dayRanges(List<AvailabilityOption> days) {
        boolean[] selected = markSelectedDays(days);
        String[] names = new String[DAYS_IN_WEEK + 1];
        for (AvailabilityOption day : days) {
            if (isDayOfWeek(day)) {
                names[day.getOptionId()] = shortDayName(day.getOptionName());
            }
        }

        List<String> parts = new ArrayList<>();
        int day = 1;
        while (day <= DAYS_IN_WEEK) {
            if (!selected[day]) {
                day++;
                continue;
            }

            int end = day;
            while (end < DAYS_IN_WEEK && selected[end + 1]) {
                end++;
            }

            if (end - day >= 2) {
                parts.add(names[day] + "-" + names[end]);
            } else {
                for (int single = day; single <= end; single++) {
                    parts.add(names[single]);
                }
            }
            day = end + 1;
        }
        return String.join(", ", parts);
    }

    /** Example: "morning, afternoon and night". */
    static String timesSentence(List<AvailabilityOption> times) {
        List<String> names = new ArrayList<>();
        for (String name : optionNames(times)) {
            names.add(name.toLowerCase(Locale.ROOT));
        }

        if (names.size() < 2) {
            return String.join("", names);
        }
        int last = names.size() - 1;
        return String.join(", ", names.subList(0, last)) + " and " + names.get(last);
    }

    /** "Nirvik Acharya" gives "NA", "Nirvik" gives "N" and an empty name gives "?". */
    static String initials(String fullName) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) {
            return "?";
        }

        String[] words = name.split("\\s+");
        String initials = firstCharacter(words[0]);
        if (words.length > 1) {
            initials += firstCharacter(words[words.length - 1]);
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    /** Example: "30 Dec 2026". */
    static String date(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    /** The label of a value of volunteer_assignments.status. */
    static String assignmentStatus(String status) {
        if (VolunteerAssignmentDao.STATUS_ASSIGNED.equals(status)) {
            return "Assigned";
        }
        if (VolunteerAssignmentDao.STATUS_IN_PROGRESS.equals(status)) {
            return "On-site";
        }
        if (VolunteerAssignmentDao.STATUS_COMPLETED.equals(status)) {
            return "Completed";
        }
        if (VolunteerAssignmentDao.STATUS_CANCELLED.equals(status)) {
            return "Cancelled";
        }
        return "Unknown";
    }

    /** Makes text wrap inside a label or tooltip. The text itself is never read as HTML. */
    static String wrapped(String text, int width) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><div style='width:" + width + "px'>" + safe + "</div></html>";
    }

    private static String firstCharacter(String word) {
        return word.substring(0, word.offsetByCodePoints(0, 1));
    }

    private static String shortDayName(String dayName) {
        String name = dayName.trim();
        return name.length() <= 3 ? name : name.substring(0, 3);
    }

    private static boolean[] markSelectedDays(List<AvailabilityOption> days) {
        boolean[] selected = new boolean[DAYS_IN_WEEK + 1];
        for (AvailabilityOption day : days) {
            if (isDayOfWeek(day)) {
                selected[day.getOptionId()] = true;
            }
        }
        return selected;
    }

    private static boolean isDayOfWeek(AvailabilityOption day) {
        return day.getOptionId() >= 1 && day.getOptionId() <= DAYS_IN_WEEK;
    }
}
