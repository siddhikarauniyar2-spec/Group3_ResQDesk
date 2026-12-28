package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Draws the two dashboard tables like the Figma design: grey header, thin
 * lines, and coloured pills in the last column.
 *
 * @author Nirjala
 */
public class DashboardTableStyle {

    private static final Color GREEN = new Color(24, 94, 60);
    private static final Color DARK = new Color(33, 37, 41);
    private static final Color LINE = new Color(222, 228, 222);

    /**
     * Styles one table. The widths are the column widths, from left to right.
     */
    public static void apply(JTable table, int... widths) {
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowSelectionAllowed(false);
        table.setFocusable(false);
        table.setBackground(Color.WHITE);

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());

        int last = table.getColumnCount() - 1;
        for (int i = 0; i <= last; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setCellRenderer(
                    i == last ? new PillRenderer() : new TextRenderer());
        }
    }

    private static int leftSpace(int column) {
        return column == 0 ? 24 : 4;
    }

    /** The grey title row. */
    private static class HeaderRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(new Color(90, 98, 93));
            setBackground(new Color(244, 247, 241));
            setBorder(BorderFactory.createEmptyBorder(0, leftSpace(column), 0, 0));
            return this;
        }
    }

    /** A normal cell with a thin line under it. */
    private static class TextRenderer extends DefaultTableCellRenderer {

        protected int column;
        private int lastColumn;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            this.column = column;
            this.lastColumn = table.getColumnCount() - 1;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(column == 0 ? DARK : GREEN);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(0, leftSpace(column), 0, 0));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int start = column == 0 ? 14 : 0;
            int end = column == lastColumn ? getWidth() - 14 : getWidth();
            g.setColor(LINE);
            g.fillRect(start, getHeight() - 1, end - start, 1);
        }
    }

    /** The coloured pill: red for Urgent and Full, yellow for Nearly Full. */
    private static class PillRenderer extends TextRenderer {

        private String pillText = "";

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, selected, focus, row, column);
            pillText = value == null ? "" : value.toString();
            label.setText("");
            return label;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (pillText.isEmpty()) {
                return;
            }
            Color back = new Color(222, 243, 214);
            Color text = GREEN;
            if (pillText.equals("Urgent") || pillText.equals("Full")) {
                back = new Color(253, 226, 224);
                text = new Color(198, 40, 40);
            } else if (pillText.equals("Inactive")) {
                back = new Color(236, 238, 236);
                text = new Color(98, 110, 101);
            } else if (pillText.equals("Nearly Full")) {
                back = new Color(253, 238, 204);
                text = new Color(150, 92, 16);
            }

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            FontMetrics size = g2.getFontMetrics();
            int width = size.stringWidth(pillText) + 20;
            int height = 26;
            int top = (getHeight() - height) / 2;
            g2.setColor(back);
            g2.fillRoundRect(0, top, width, height, height, height);
            g2.setColor(text);
            g2.drawString(pillText, 10, top + (height - size.getHeight()) / 2 + size.getAscent());
            g2.dispose();
        }
    }
}
