
package model;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

public class PillRenderer extends DefaultTableCellRenderer {

    private Color bg;
    private Color fg;

    public PillRenderer() {
        setOpaque(false);
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v,
            boolean sel, boolean foc, int r, int c) {
        super.getTableCellRendererComponent(t, v, false, false, r, c);

        String s = (v == null) ? "" : v.toString();

        switch (s) {
            case "Urgent":
            case "Full":
                bg = new Color(0xFBE3E0);
                fg = new Color(0xC83C2D);
                break;

            case "Normal":
            case "In Progress":
            case "Nearly Full":
                bg = new Color(0xFDF0CD);
                fg = new Color(0x9A6B00);
                break;

            case "Low":
            case "Completed":
            case "Available":
                bg = new Color(0xE8F4DE);
                fg = new Color(0x2E7D32);
                break;

            case "Approved":
                bg = new Color(0xDCE8F8);
                fg = new Color(0x2B5FA8);
                break;

            case "Pending":
            default:
                bg = new Color(0xECEEEC);
                fg = new Color(0x4A554F);
                break;
        }

        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();

        String s = getText();
        int w = fm.stringWidth(s) + 24;
        int h = 22;
        int y = (getHeight() - h) / 2;

        g2.setColor(bg);
        g2.fillRoundRect(4, y, w, h, h, h);

        g2.setColor(fg);
        g2.drawString(
                s,
                16,
                y + (h - fm.getHeight()) / 2 + fm.getAscent()
        );

        g2.dispose();
    }
}
