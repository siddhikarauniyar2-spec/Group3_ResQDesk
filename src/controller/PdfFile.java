package controller;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DeflaterOutputStream;

// Saves printed pages as a PDF file. Each page is stored as one sharp image,
// so no printer and no extra jar is needed.
public class PdfFile {

    // A4 paper in points. 72 points are one inch.
    private static final int WIDTH = 595;
    private static final int HEIGHT = 842;
    private static final int MARGIN = 43;

    // Three pixels for each point, about 216 dots per inch.
    private static final int SCALE = 3;

    private final ByteArrayOutputStream pdf = new ByteArrayOutputStream();
    private final List<Integer> positions = new ArrayList<>();

    public static void save(Printable report, File file)
            throws IOException, PrinterException {

        Files.write(file.toPath(), new PdfFile().create(report));
    }

    private byte[] create(Printable report)
            throws IOException, PrinterException {

        write("%PDF-1.4\n");

        // Objects 1 and 2 are the catalog and the page list.
        // Every page then uses three objects: page, drawing and image.
        List<byte[]> pages = new ArrayList<>();
        byte[] image = drawPage(report, 0);

        while (image != null) {
            pages.add(image);
            image = drawPage(report, pages.size());
        }

        StringBuilder kids = new StringBuilder();

        for (int i = 0; i < pages.size(); i++) {
            kids.append(3 + i * 3).append(" 0 R ");
        }

        addObject("<< /Type /Catalog /Pages 2 0 R >>", null);
        addObject("<< /Type /Pages /Count " + pages.size()
                + " /Kids [" + kids + "] >>", null);

        for (int i = 0; i < pages.size(); i++) {
            int id = 3 + i * 3;

            addObject("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + WIDTH + " " + HEIGHT + "] /Contents " + (id + 1)
                    + " 0 R /Resources << /XObject << /Page "
                    + (id + 2) + " 0 R >> >> >>", null);

            byte[] drawing = (WIDTH + " 0 0 " + HEIGHT + " 0 0 cm /Page Do")
                    .getBytes(StandardCharsets.US_ASCII);

            addObject("<< /Length " + drawing.length + " >>", drawing);

            addObject("<< /Type /XObject /Subtype /Image /Width "
                    + WIDTH * SCALE + " /Height " + HEIGHT * SCALE
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                    + " /Filter /FlateDecode /Length "
                    + pages.get(i).length + " >>", pages.get(i));
        }

        // The end of a PDF lists where every object starts.
        int tableStart = pdf.size();
        int count = positions.size() + 1;

        write("xref\n0 " + count + "\n0000000000 65535 f \n");

        for (int position : positions) {
            write(String.format("%010d 00000 n \n", position));
        }

        write("trailer\n<< /Size " + count + " /Root 1 0 R >>\n"
                + "startxref\n" + tableStart + "\n%%EOF\n");

        return pdf.toByteArray();
    }

    // Returns the compressed colours of one page, or null after the last page.
    private byte[] drawPage(Printable report, int number)
            throws IOException, PrinterException {

        Paper paper = new Paper();
        paper.setSize(WIDTH, HEIGHT);
        paper.setImageableArea(MARGIN, MARGIN,
                WIDTH - 2 * MARGIN, HEIGHT - 2 * MARGIN);

        PageFormat format = new PageFormat();
        format.setPaper(paper);

        BufferedImage image = new BufferedImage(
                WIDTH * SCALE, HEIGHT * SCALE, BufferedImage.TYPE_INT_RGB);

        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.scale(SCALE, SCALE);

        int result = report.print(g, format, number);
        g.dispose();

        if (result == Printable.NO_SUCH_PAGE) {
            return null;
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (DeflaterOutputStream out = new DeflaterOutputStream(bytes)) {
            byte[] row = new byte[image.getWidth() * 3];

            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int colour = image.getRGB(x, y);
                    row[x * 3] = (byte) (colour >> 16);
                    row[x * 3 + 1] = (byte) (colour >> 8);
                    row[x * 3 + 2] = (byte) colour;
                }

                out.write(row);
            }
        }

        return bytes.toByteArray();
    }

    private void addObject(String details, byte[] stream) throws IOException {
        positions.add(pdf.size());
        write(positions.size() + " 0 obj\n" + details + "\n");

        if (stream != null) {
            write("stream\n");
            pdf.write(stream);
            write("\nendstream\n");
        }

        write("endobj\n");
    }

    private void write(String text) throws IOException {
        pdf.write(text.getBytes(StandardCharsets.US_ASCII));
    }
}
