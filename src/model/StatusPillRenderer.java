/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.TableCellRenderer;

public class StatusPillRenderer implements TableCellRenderer {

    // ready-made colour pairs
    public static final Color[] RED    = {new Color(0xFBDDDA), new Color(0xB3382C)};
    public static final Color[] GREEN  = {new Color(0xDCEFD8), new Color(0x2D5F43)};
    public static final Color[] YELLOW = {new Color(0xFCEBC8), new Color(0x9A6A00)};
    public static final Color[] BLUE   = {new Color(0xDCE8FA), new Color(0x2457A6)};
    public static final Color[] GREY   = {new Color(0xE6E8E6), new Color(0x555555)};

    private final Map<String, Color[]> colours = new HashMap<>();
    private Color[] fallback = GREY;

    private final JPanel panel = new JPanel(new GridBagLayout());
    private final Pill pill = new Pill();

    public StatusPillRenderer() {
        panel.setOpaque(true);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        panel.add(pill, gc);
    }

    // add one word and its colours, e.g. map("Urgent", RED); returns this so you can chain
    public StatusPillRenderer map(String text, Color[] pair) {
        colours.put(text.trim().toLowerCase(), pair);
        return this;
    }

    // colour used for any word that is not mapped
    public StatusPillRenderer fallback(Color[] pair) {
        this.fallback = pair;
        return this;
    }

    // the Inventory set-up: Low Stock red, In Stock green
    public static StatusPillRenderer forStock() {
        return new StatusPillRenderer().map("Low Stock", RED).map("In Stock", GREEN);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        String text = value == null ? "" : value.toString().trim();
        Color[] pair = colours.getOrDefault(text.toLowerCase(), fallback);

        pill.setText(text);
        pill.setForeground(pair[1]);
        pill.fill = pair[0];
        panel.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        return panel;
    }

    private static class Pill extends JLabel {
        Color fill = GREEN[0];

        Pill() {
            setOpaque(false);
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}