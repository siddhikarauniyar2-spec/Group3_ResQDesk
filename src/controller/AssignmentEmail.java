package controller;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import model.EmailMessage;
import model.UserAccount;
import model.VolunteerAssignment;

/**
 * Writes the email about a new assignment. It sends nothing. All text from the database is
 * escaped, so it is never read as HTML.
 */
public final class AssignmentEmail {

    private static final String SUBJECT = "ResQDesk \u2014 New Volunteer Assignment";
    private static final String INTRODUCTION = "You have been assigned a new relief task.";
    private static final String INSTRUCTION = "Please sign in to ResQDesk to view your "
            + "assignment and update your task status.";
    private static final String SLOGAN = "Managing Disaster, Restoring Hope";
    private static final String NOTE
            = "This is an automatic message. Please do not reply to it.";
    private static final DateTimeFormatter DATE_FORMAT
            = DateTimeFormatter.ofPattern("EEEE, d MMMM uuuu", Locale.ENGLISH);

    /** The colors are written at each element, because many mail programs need it. */
    private static final String HTML_PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>%s</title>
            </head>
            <body style="margin:0;padding:0;background-color:#F1F5F0;">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" \
            style="background-color:#F1F5F0;font-family:'Segoe UI',Arial,sans-serif;">
            <tr><td align="center" style="padding:24px 12px;">
            <table role="presentation" width="560" cellpadding="0" cellspacing="0" border="0" \
            style="width:100%%;max-width:560px;background-color:#FFFFFF;\
            border:1px solid #D2DCD4;border-radius:12px;">
            <tr><td style="background-color:#195B40;border-radius:11px 11px 0 0;\
            padding:20px 28px;color:#FFFFFF;font-size:22px;font-weight:bold;">ResQDesk</td></tr>
            <tr><td style="padding:28px 28px 8px;color:#212121;font-size:15px;line-height:1.5;">
            <p style="margin:0 0 12px;">%s</p>
            <p style="margin:0 0 20px;">%s</p>
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" \
            style="background-color:#F4F7F1;border-radius:8px;">
            %s</table>
            <p style="margin:20px 0;">%s</p>
            </td></tr>
            <tr><td style="padding:16px 28px 20px;border-top:1px solid #D2DCD4;\
            color:#647069;font-size:12px;line-height:1.6;">
            <strong style="color:#195B40;">ResQDesk</strong><br>%s<br>%s
            </td></tr>
            </table>
            </td></tr>
            </table>
            </body>
            </html>
            """;

    private static final String HTML_ROW = """
            <tr>
            <td valign="top" width="110" style="padding:9px 8px 9px 16px;color:#647069;\
            font-size:14px;line-height:1.5;">%s</td>
            <td valign="top" style="padding:9px 16px 9px 8px;color:#212121;font-size:14px;\
            line-height:1.5;">%s</td>
            </tr>
            """;

    private AssignmentEmail() {
    }

    /**
     * @param volunteer  the account of the assigned volunteer as it is now in the database
     * @param assignment the saved assignment with the name of its time of day
     */
    public static EmailMessage create(UserAccount volunteer, VolunteerAssignment assignment) {
        String name = toLine(volunteer.getFullName());
        String greeting = name.isEmpty() ? "Hello," : "Hello " + name + ",";
        Map<String, String> details = collectDetails(assignment);
        return new EmailMessage(volunteer.getEmail(), SUBJECT,
                createPlainText(greeting, details), createHtml(greeting, details));
    }

    private static Map<String, String> collectDetails(VolunteerAssignment assignment) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Task", toLine(assignment.getTaskName()));
        String description = assignment.getDescription();
        if (description != null && !description.trim().isEmpty()) {
            details.put("Description", description.trim().replaceAll("\\R", "\n"));
        }
        details.put("Location", toLine(assignment.getLocation()));
        details.put("Date", assignment.getTaskDate().format(DATE_FORMAT));
        details.put("Time", toLine(assignment.getTimeName()));
        return details;
    }

    private static String createPlainText(String greeting, Map<String, String> details) {
        StringBuilder rows = new StringBuilder();
        for (Map.Entry<String, String> detail : details.entrySet()) {
            rows.append(String.format("%-13s%s\n", detail.getKey() + ":",
                    detail.getValue().replace("\n", "\n" + " ".repeat(13))));
        }
        return String.join("\n\n", greeting, INTRODUCTION, rows.toString().trim(),
                INSTRUCTION, "ResQDesk\n" + SLOGAN, NOTE) + "\n";
    }

    private static String createHtml(String greeting, Map<String, String> details) {
        StringBuilder rows = new StringBuilder();
        for (Map.Entry<String, String> detail : details.entrySet()) {
            rows.append(HTML_ROW.formatted(detail.getKey(), escape(detail.getValue())));
        }
        return HTML_PAGE.formatted(SUBJECT, escape(greeting), INTRODUCTION, rows,
                INSTRUCTION, SLOGAN, NOTE);
    }

    /** A name or a place is always one line. */
    private static String toLine(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;").replace("\n", "<br>");
    }
}
