package controller;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.util.List;
import javax.swing.ImageIcon;

// Draws the report on A4 paper. Print and Download both use it.
public class ReportPage implements Printable {

    // Comes with Windows and shows both English and Nepali letters.
    static final String FONT = "Nirmala UI";

    private static final Color GREEN = new Color(24, 94, 60);
    private static final Color LIGHT = new Color(236, 241, 235);
    private static final Color LINE = new Color(205, 212, 205);
    private static final Color GREY = new Color(98, 104, 98);

    private static final int ROW = 21;
    private static final int FOOTER = 26;
    private static final int SIGN_SPACE = 70;

    private final String title;
    private final String[][] info;
    private final String[] summaryColumns;
    private final List<String[]> summary;
    private final String[] detailColumns;
    private final List<String[]> details;

    // These change while the pages are being drawn.
    private Graphics2D g;
    private int width;
    private int height;
    private int y;
    private int page;
    private int wantedPage;

    public ReportPage(String title, String[][] info,
            String[] summaryColumns, List<String[]> summary,
            String[] detailColumns, List<String[]> details) {

        this.title = title;
        this.info = info;
        this.summaryColumns = summaryColumns;
        this.summary = summary;
        this.detailColumns = detailColumns;
        this.details = details;
    }

    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        g = (Graphics2D) graphics.create();
        g.translate(format.getImageableX(), format.getImageableY());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        width = (int) format.getImageableWidth();
        height = (int) format.getImageableHeight();

        // The first pass draws nothing. It only counts the pages.
        wantedPage = -1;
        int pages = layout();

        if (pageIndex < pages) {
            wantedPage = pageIndex;
            layout();
            drawFooter(pageIndex + 1, pages);
        }

        g.dispose();
        return pageIndex < pages ? PAGE_EXISTS : NO_SUCH_PAGE;
    }

    // Goes down the paper from top to bottom and returns the page count.
    private int layout() {
        page = 0;
        y = 0;

        drawHeader();
        drawInfo();
        drawTable("Summary", summaryColumns, summary);
        drawTable("All records (" + details.size() + ")",
                detailColumns, details);
        drawSignatures();

        return page + 1;
    }

    private boolean drawing() {
        return page == wantedPage;
    }

    private void needSpace(int space) {
        if (y + space > height - FOOTER) {
            page++;
            y = 0;
        }
    }

    private void drawHeader() {
        if (drawing()) {
            ImageIcon logo = new ImageIcon(
                    getClass().getResource("/images/report-logo.png"));
            g.drawImage(logo.getImage(), 0, 0, 52, 55, null);

            text("ResQDesk", 64, 24, Font.BOLD, 20, GREEN);
            text("Disaster Relief Resource Management",
                    64, 42, Font.PLAIN, 10, GREY);

            g.setColor(GREEN);
            g.fillRect(0, 64, width, 3);

            text(title + " Report", 0, 94, Font.BOLD, 17, Color.BLACK);
        }

        y = 106;
    }

    private void drawInfo() {
        int boxHeight = info.length * 17 + 12;

        if (drawing()) {
            g.setColor(LIGHT);
            g.fillRect(0, y, width, boxHeight);

            for (int i = 0; i < info.length; i++) {
                int line = y + 20 + i * 17;
                text(info[i][0], 12, line, Font.BOLD, 10, GREEN);
                text(info[i][1], 120, line, Font.PLAIN, 10, Color.BLACK);
            }
        }

        y += boxHeight + 14;
    }

    private void drawTable(String heading, String[] columns,
            List<String[]> rows) {

        int[] widths = columnWidths(columns, rows);

        // Keep the heading together with at least one row.
        needSpace(24 + ROW * 2);

        if (drawing()) {
            text(heading, 0, y + 13, Font.BOLD, 12, GREEN);
        }

        y += 22;
        drawRow(columns, widths, true, false, false);

        for (int i = 0; i < rows.size(); i++) {
            int pageBefore = page;
            needSpace(ROW);

            // Repeat the column names on a new page.
            if (page != pageBefore) {
                drawRow(columns, widths, true, false, false);
            }

            boolean total = rows.get(i)[0].equals("Total");
            drawRow(rows.get(i), widths, false, total, i % 2 == 1);
        }

        y += 18;
    }

    private void drawRow(String[] cells, int[] widths,
            boolean header, boolean total, boolean shaded) {

        if (drawing()) {
            if (header || total || shaded) {
                g.setColor(header ? GREEN : LIGHT);
                g.fillRect(0, y, width, ROW);
            }

            g.setColor(LINE);
            g.setStroke(new BasicStroke(0.5f));
            g.drawRect(0, y, width, ROW);

            int x = 0;

            for (int i = 0; i < cells.length; i++) {
                int style = header || total ? Font.BOLD : Font.PLAIN;
                g.setFont(new Font(FONT, style, 9));
                text(shorten(cells[i], widths[i] - 10), x + 6, y + 14,
                        style, 9, header ? Color.WHITE : Color.BLACK);
                x += widths[i];
            }
        }

        y += ROW;
    }

    // Wide text gets a wide column, and all columns fill the page.
    private int[] columnWidths(String[] columns, List<String[]> rows) {
        FontMetrics font = g.getFontMetrics(
                new Font(FONT, Font.BOLD, 9));

        int[] widths = new int[columns.length];
        int sum = 0;

        for (int i = 0; i < columns.length; i++) {
            widths[i] = font.stringWidth(columns[i]);

            for (String[] row : rows) {
                widths[i] = Math.max(
                        widths[i], font.stringWidth(row[i]));
            }

            widths[i] = Math.min(widths[i], 170) + 16;
            sum += widths[i];
        }

        for (int i = 0; i < widths.length; i++) {
            widths[i] = widths[i] * width / sum;
        }

        return widths;
    }

    private String shorten(String value, int space) {
        FontMetrics font = g.getFontMetrics();

        if (font.stringWidth(value) <= space) {
            return value;
        }

        while (!value.isEmpty()
                && font.stringWidth(value + "...") > space) {
            value = value.substring(0, value.length() - 1);
        }

        return value + "...";
    }

    private void drawSignatures() {
        needSpace(SIGN_SPACE);

        if (drawing()) {
            int line = height - FOOTER - 24;
            g.setColor(GREY);
            g.drawLine(0, line, 170, line);
            g.drawLine(width - 170, line, width, line);
            text("Prepared by", 0, line + 14, Font.PLAIN, 9, GREY);
            text("Approved by", width - 170, line + 14,
                    Font.PLAIN, 9, GREY);
        }
    }

    private void drawFooter(int number, int pages) {
        g.setColor(LINE);
        g.drawLine(0, height - 18, width, height - 18);
        text("Generated by ResQDesk", 0, height - 5, Font.PLAIN, 8, GREY);
        text("Page " + number + " of " + pages,
                width - 50, height - 5, Font.PLAIN, 8, GREY);
    }

    private void text(String value, int x, int baseline,
            int style, int size, Color color) {

        g.setFont(new Font(FONT, style, size));
        g.setColor(color);
        g.drawString(value, x, baseline);
    }
}
