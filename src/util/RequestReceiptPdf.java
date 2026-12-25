package util;

import java.awt.*;
import java.awt.font.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.text.AttributedString;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import model.AidRequest;
import model.Citizen;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;

/** Creates a local, printable request acknowledgement; it does not send or approve relief. */
public final class RequestReceiptPdf {
    private static final int W = 595;
    private static final int H = 842;
    private static final Color GREEN = new Color(24, 94, 60);
    private static final Color GRAY = new Color(98, 110, 101);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private RequestReceiptPdf() {}

    public static void save(Path destination, Citizen citizen, AidRequest request, boolean overwrite) throws IOException {
        if (citizen.citizenId() != request.citizenId()) throw new IllegalArgumentException("Request does not belong to this citizen.");
        Path target = destination.toAbsolutePath().normalize();
        Path parent = target.getParent();
        if (parent == null || !Files.isDirectory(parent)) throw new IOException("Choose an existing destination folder.");
        if (!overwrite && Files.exists(target)) throw new FileAlreadyExistsException(target.toString());
        Path temporary = Files.createTempFile(parent, ".resqdesk-receipt-", ".pdf");
        try {
            BufferedImage receipt = render(citizen, request);
            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                document.getDocumentInformation().setTitle("ResQDesk Aid Request " + reference(request.requestId()));
                document.getDocumentInformation().setSubject(citizen.demo() ? "Classroom demo acknowledgement" : "Aid request acknowledgement");
                document.getDocumentInformation().setAuthor("ResQDesk");
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.drawImage(LosslessFactory.createFromImage(document, receipt),
                            0, 0, PDRectangle.A4.getWidth(), PDRectangle.A4.getHeight());
                }
                document.save(temporary.toFile());
            }
            if (overwrite) Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static BufferedImage render(Citizen citizen, AidRequest request) {
        int scale = 3;
        BufferedImage image = new BufferedImage(W * scale, H * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE); g.fillRect(0, 0, W, H);
            g.setColor(GREEN); g.fillRect(0, 0, W, 108);
            g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
            g.drawString("ResQDesk", 35, 46);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.drawString("DISASTER RELIEF RESOURCE MANAGEMENT", 36, 72);

            g.setColor(GREEN); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
            g.drawString("Aid Request Acknowledgement", 35, 146);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.setColor(GRAY); g.drawString("Reference: " + reference(request.requestId()), 35, 173);

            int y = 195;
            if (citizen.demo()) {
                g.setColor(new Color(253, 233, 229)); g.fillRoundRect(35, y, 525, 31, 10, 10);
                g.setColor(new Color(163, 40, 30)); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                g.drawString("CLASSROOM DEMO - NOT A REAL RELIEF CLAIM", 48, y + 20);
                y += 47;
            }
            y = row(g, "Citizen", citizen.fullName(), y);
            y = row(g, "Aid type", request.requestType(), y);
            y = row(g, "Ward", "Ward " + request.wardNo(), y);
            y = row(g, "People affected", Integer.toString(request.peopleCount()), y);
            y = row(g, "Submitted", request.submittedAt().format(TIME), y);
            y = row(g, "Urgency", display(request.urgency()), y);
            y = row(g, "Current status", display(request.status()), y);

            g.setColor(new Color(238, 242, 236)); g.fillRoundRect(35, y + 16, 525, 88, 12, 12);
            g.setColor(GREEN); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            g.drawString("Important", 49, y + 37);
            drawWrapped(g, "This receipt confirms that an aid request record exists in ResQDesk. "
                    + "It does not confirm approval, relief delivery, payment, or emergency dispatch.",
                    49, y + 54, 495, new Font(Font.SANS_SERIF, Font.PLAIN, 11), GRAY);
            g.setColor(new Color(215, 224, 214)); g.drawLine(35, 771, 560, 771);
            g.setColor(GRAY); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g.drawString("Generated: " + LocalDateTime.now().format(TIME) + " (local time)", 35, 794);
            g.drawString("ResQDesk | Aid request acknowledgement", 35, 810);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static int row(Graphics2D g, String label, String value, int top) {
        g.setColor(GRAY); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.drawString(label, 35, top + 16);
        int bottom = drawWrapped(g, value, 200, top + 16, 355,
                new Font(Font.SANS_SERIF, Font.PLAIN, 13), new Color(36, 44, 41));
        int next = Math.max(top + 38, bottom + 8);
        g.setColor(new Color(219, 227, 218)); g.drawLine(35, next - 4, 560, next - 4);
        return next;
    }

    private static int drawWrapped(Graphics2D g, String value, int x, int baseline, int width, Font font, Color color) {
        String text = (value == null || value.isBlank()) ? "-" : value.replaceAll("\\s+", " ");
        AttributedString styled = new AttributedString(text);
        styled.addAttribute(TextAttribute.FONT, font);
        LineBreakMeasurer measure = new LineBreakMeasurer(styled.getIterator(), g.getFontRenderContext());
        g.setColor(color);
        float y = baseline;
        while (measure.getPosition() < text.length()) {
            TextLayout line = measure.nextLayout(width);
            line.draw(g, x, y);
            y += line.getAscent() + line.getDescent() + line.getLeading() + 2;
        }
        return (int)Math.ceil(y);
    }

    private static String reference(int id) { return String.format(Locale.ROOT, "AR-%03d", id); }
    private static String display(String status) {
        String value = status.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
