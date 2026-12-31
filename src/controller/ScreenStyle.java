package controller;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.LocalDateTime;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTextFieldUI;

/** The shared colours and rounded shapes of Volunteer Home and Notifications. */
final class ScreenStyle {

    static final Color GREEN = new Color(0x195B40);
    static final Color LIGHT_GREEN = new Color(0xDEF0D8);
    static final Color GREEN_LINE = new Color(0x6D9E72);
    static final Color LINE = new Color(0xD1D5DB);
    static final Color CARD_LINE = new Color(0xDDE4DB);
    static final Color TEXT = new Color(30, 40, 35);
    static final Color MENU_TEXT = new Color(0x414B46);
    static final Color GREY = new Color(110, 120, 115);
    static final Color RED = new Color(185, 28, 28);

    private ScreenStyle() {
    }

    static void card(JPanel panel) {
        panel.setBorder(new RoundedBorder(CARD_LINE, 18, new Insets(0, 0, 0, 0)));
    }

    static void field(JTextField field) {
        field.setUI(new BasicTextFieldUI());
        field.setOpaque(false);
        field.setBorder(new RoundedBorder(LINE, 12, new Insets(6, 36, 6, 10)));
    }

    static void button(AbstractButton button, Color back, Color text, Color line, Insets space) {
        button.setUI(new RoundedButtonUI(line));
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setBackground(back);
        button.setForeground(text);
        button.setBorder(BorderFactory.createEmptyBorder(
                space.top, space.left, space.bottom, space.right));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    static void menuButton(AbstractButton button, boolean active) {
        button(button, active ? GREEN : Color.WHITE, active ? Color.WHITE : MENU_TEXT,
                null, new Insets(0, 46, 0, 6));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
    }

    /** A label with a round coloured background, used for the avatar, badge and status. */
    static void pill(JLabel label, Color back, Color text) {
        label.setUI(new PillUI());
        label.setOpaque(false);
        label.setBackground(back);
        label.setForeground(text);
        label.setHorizontalAlignment(SwingConstants.CENTER);
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel();
        plainText(label);
        label.setText(text);
        label.setToolTipText(DisplayText.wrapped(text, 260));
        label.setFont(new Font("Segoe UI", style, size));
        label.setForeground(color);
        return label;
    }

    /** Text from the database is never read as HTML. */
    static void plainText(JComponent component) {
        component.putClientProperty("html.disable", Boolean.TRUE);
    }

    static Icon colorIcon(Icon icon, Color color) {
        BufferedImage image = new BufferedImage(
                icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        icon.paintIcon(null, g, 0, 0);
        g.setComposite(AlphaComposite.SrcAtop);
        g.setColor(color);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.dispose();
        return new ImageIcon(image);
    }

    /** Examples: "Just now", "5 min ago", "2 hr ago", "30 Dec 2026". */
    static String timeAgo(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        long minutes = Math.max(0, Duration.between(time, LocalDateTime.now()).toMinutes());
        if (minutes < 1) {
            return "Just now";
        }
        if (minutes < 60) {
            return minutes + " min ago";
        }
        return minutes < 24 * 60 ? minutes / 60 + " hr ago"
                : DisplayText.date(time.toLocalDate());
    }

    static void scrollBar(JScrollBar bar) {
        bar.setUI(new ThinScrollBarUI());
        bar.setPreferredSize(new Dimension(8, 0));
        bar.setUnitIncrement(20);
    }

    private static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }

    private static class RoundedButtonUI extends BasicButtonUI {

        private final Color line;

        RoundedButtonUI(Color line) {
            this.line = line;
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            Color back = button.getBackground();
            if (button.isEnabled() && button.getModel().isRollover()) {
                back = back.equals(GREEN) ? new Color(0x2F6C53) : new Color(0xEDF4EC);
            }

            Graphics2D g = smooth(graphics);
            g.setColor(button.isEnabled() ? back : new Color(0xEEF1EE));
            g.fillRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, 12, 12);
            if (line != null || button.isFocusOwner()) {
                g.setColor(line == null ? GREEN_LINE : line);
                g.drawRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, 12, 12);
            }
            g.dispose();
            super.paint(graphics, component);
        }

        @Override
        protected void paintButtonPressed(Graphics graphics, AbstractButton button) {
            // The rounded background is already painted.
        }
    }

    private static class PillUI extends BasicLabelUI {

        @Override
        public void paint(Graphics graphics, JComponent component) {
            Graphics2D g = smooth(graphics);
            int height = component.getHeight();
            g.setColor(component.getBackground());
            g.fillRoundRect(0, 0, component.getWidth(), height, height, height);
            g.dispose();
            super.paint(graphics, component);
        }
    }

    private static class RoundedBorder extends AbstractBorder {

        private final Color line;
        private final int arc;
        private final Insets space;

        RoundedBorder(Color line, int arc, Insets space) {
            this.line = line;
            this.arc = arc;
            this.space = space;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(space.top, space.left, space.bottom, space.right);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics,
                                int x, int y, int width, int height) {
            Graphics2D g = smooth(graphics);
            java.awt.geom.Area corners = new java.awt.geom.Area(
                    new java.awt.Rectangle(x, y, width, height));
            corners.subtract(new java.awt.geom.Area(new java.awt.geom.RoundRectangle2D.Double(
                    x, y, width - 1, height - 1, arc, arc)));
            g.setColor(component.getParent().getBackground());
            g.fill(corners);
            g.setColor(line);
            g.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
            g.dispose();
        }
    }

    private static class ThinScrollBarUI extends BasicScrollBarUI {

        @Override
        protected javax.swing.JButton createIncreaseButton(int orientation) {
            return noButton();
        }

        @Override
        protected javax.swing.JButton createDecreaseButton(int orientation) {
            return noButton();
        }

        private javax.swing.JButton noButton() {
            javax.swing.JButton button = new javax.swing.JButton();
            button.setPreferredSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, java.awt.Rectangle area) {
            g.setColor(Color.WHITE);
            g.fillRect(area.x, area.y, area.width, area.height);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent c, java.awt.Rectangle area) {
            Graphics2D g = smooth(graphics);
            g.setColor(LINE);
            g.fillRoundRect(area.x, area.y, area.width - 1, area.height, 8, 8);
            g.dispose();
        }
    }
}
