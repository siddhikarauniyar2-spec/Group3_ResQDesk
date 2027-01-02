package controller;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.HiDPIUtils;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.DefaultButtonModel;
import javax.swing.Icon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;
import org.netbeans.lib.awtextra.AbsoluteConstraints;
import view.LandingPage;

/**
 * Gives the Landing Page its final look: rounded shapes, sharp pictures and icons, fonts and
 * the window size. The design in the View stays as it is, everything happens when the page is
 * opened. Sign In and Register have no action yet. Get Help and Volunteer with us are text
 * fields that only look like buttons.
 */
public class LandingPageController {

    private static final Logger LOGGER
            = Logger.getLogger(LandingPageController.class.getName());

    private static final int PAGE_WIDTH = 1280;
    private static final int PAGE_HEIGHT = 800;
    // The Register button ends at 1256 and the last card at 738. The rest is background, so
    // a smaller window cuts off nothing until here.
    private static final int NEEDED_WIDTH = 1260;
    private static final int NEEDED_HEIGHT = 754;
    private static final int SCROLL_STEP = 16;
    private static final int SCROLL_BAR_WIDTH = 10;

    private static final String SANS_FONT = "Segoe UI";
    private static final String SERIF_FONT = "Georgia";
    private static final int BUTTON_TEXT_SIZE = 15;

    private static final int BUTTON_ARC = 20;
    private static final int CARD_ARC = 16;
    /** A little more than in the picture, whose own corners are black. */
    private static final int HERO_ARC = 44;
    private static final int CIRCLE_SIZE = 40;
    private static final int BUTTON_ICON_GAP = 8;

    // Measured in Figma.
    private static final Color GREEN = new Color(0x185E3C);
    private static final Color BADGE_COLOR = new Color(0xD1EDC7);
    private static final Color FEATURE_CIRCLE_COLOR = new Color(0xF4FAF0);
    private static final Color ROLE_CIRCLE_COLOR = new Color(0xF7E7BF);
    // From the design in the View.
    private static final Color LINE_COLOR = new Color(228, 224, 214);
    private static final Color GREY_TEXT_COLOR = new Color(105, 102, 96);
    // The scroll bar of the Volunteer screens.
    private static final Color SCROLL_COLOR = new Color(0xC9D2CB);

    private static final String IMAGE_FOLDER = "/images/";
    private static final String SVG_FOLDER = "/images/svg/";

    private final LandingPage landingPage;
    private boolean styled = false;

    public LandingPageController(LandingPage landingPage) {
        this.landingPage = landingPage;
    }

    /** Opens the page, or brings it to the front. It can be called from any thread. */
    public void open() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::open);
            return;
        }

        if (!styled) {
            styled = true;
            styleHeader();
            styleHero();
            styleFeatures();
            styleRoles();
            fitWindow();
        }
        landingPage.setVisible(true);
        landingPage.toFront();
        clearFirstFocus();
    }

    /** Closes the page, for example when another screen was opened. */
    public void close() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::close);
            return;
        }
        landingPage.dispose();
    }

    /** Otherwise Sign In would look chosen directly after opening. */
    private void clearFirstFocus() {
        landingPage.getRootPane().setFocusable(true);
        landingPage.getRootPane().requestFocusInWindow();
    }

    // ----- Window -----

    /**
     * The design counts 1280 x 800 for the page alone, but the title bar and the taskbar need
     * room as well. So the window gets a little lower when the screen needs it. On a very
     * small screen it is maximized, and the page can be scrolled.
     */
    private void fitWindow() {
        JScrollPane scrollPane = new JScrollPane(
                new PageArea(landingPage.getMainPanel(), landingPage.getHeaderPanel()));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setPreferredSize(new Dimension(PAGE_WIDTH, PAGE_HEIGHT));
        styleScrollBar(scrollPane.getVerticalScrollBar());
        styleScrollBar(scrollPane.getHorizontalScrollBar());
        landingPage.setContentPane(scrollPane);
        landingPage.pack();

        GraphicsConfiguration screen = landingPage.getGraphicsConfiguration();
        Rectangle free = screen.getBounds();
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        free.x += taskbar.left;
        free.y += taskbar.top;
        free.width -= taskbar.left + taskbar.right;
        free.height -= taskbar.top + taskbar.bottom;

        int width = Math.min(landingPage.getWidth(), free.width);
        int height = Math.min(landingPage.getHeight(), free.height);
        landingPage.setBounds(free.x + (free.width - width) / 2,
                free.y + (free.height - height) / 2, width, height);

        Insets frame = landingPage.getInsets();
        if (width - frame.left - frame.right < NEEDED_WIDTH
                || height - frame.top - frame.bottom < NEEDED_HEIGHT) {
            landingPage.setExtendedState(Frame.MAXIMIZED_BOTH);
        }
    }

    private void styleScrollBar(JScrollBar bar) {
        bar.setUI(new ThinScrollBarUI());
        bar.setBackground(landingPage.getMainPanel().getBackground());
        bar.setPreferredSize(new Dimension(SCROLL_BAR_WIDTH, SCROLL_BAR_WIDTH));
        bar.setUnitIncrement(SCROLL_STEP);
    }

    /** Keeps the page in the middle of a larger window and continues its white header. */
    private static class PageArea extends JPanel {

        private static final long serialVersionUID = 1L;

        private final JPanel page;
        private final JPanel header;

        PageArea(JPanel page, JPanel header) {
            super(null);
            this.page = page;
            this.header = header;
            setBackground(page.getBackground());
            add(page);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(NEEDED_WIDTH, NEEDED_HEIGHT);
        }

        @Override
        public void doLayout() {
            page.setBounds(Math.max(0, (getWidth() - PAGE_WIDTH) / 2), 0,
                    PAGE_WIDTH, getHeight());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(header.getBackground());
            g.fillRect(0, 0, getWidth(), header.getHeight());
            g.setColor(LINE_COLOR);
            g.fillRect(0, header.getHeight() - 1, getWidth(), 1);
        }
    }

    // ----- Header and hero -----

    private void styleHeader() {
        landingPage.getHeaderPanel().setBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE_COLOR));

        JLabel logo = landingPage.getLogoLabel();
        move(logo, 35, 4, 80, 68);
        showPicture(logo, "Landing_Logo_264x243.png", 80, 68, 0);

        styleButton(landingPage.getSignInButton(), false);
        styleButton(landingPage.getRegisterButton(), true);
    }

    private void styleHero() {
        // The picture has other proportions than its place in the design. It keeps the height
        // and ends at the right edge of the cards, as in Figma.
        JLabel picture = landingPage.getHeroImageLabel();
        move(picture, 818, 112, 406, 312);
        showPicture(picture, "Landing_Hero_1320x1014.png", 406, 312, HERO_ARC);

        styleBadge();

        // Figma has more room between these two lines than the font itself.
        JLabel title = landingPage.getHeroTitleLabel();
        title.setText(title.getText().replace("<br>", "<p style='margin-top: 6'>"));
        styleText(title, createFont(SERIF_FONT, Font.PLAIN, 32), GREEN);

        JLabel subtitle = landingPage.getHeroSubtitleLabel();
        move(subtitle, 56, 262, 540, 48);
        styleText(subtitle, createFont(SANS_FONT, Font.PLAIN, 14), GREY_TEXT_COLOR);

        styleField(landingPage.getGetHelpField(), true, loadSvg("GetHelp.svg"));
        styleField(landingPage.getVolunteerWithUsField(), false, null);
    }

    /** The design has two labels for it: the text with the background, and the leaf on it. */
    private void styleBadge() {
        JLabel badge = landingPage.getBadgeLabel();
        badge.setUI(new PillLabelUI());
        badge.setOpaque(false);
        badge.setBackground(BADGE_COLOR);
        badge.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 0));
        badge.setHorizontalAlignment(SwingConstants.LEFT);
        styleText(badge, createFont(SANS_FONT, Font.PLAIN, 11), GREEN);

        JLabel leaf = landingPage.getBadgeIconLabel();
        Icon icon = loadSvg("leaf.svg");
        if (icon != null) {
            leaf.setIcon(icon);
        }
        move(leaf, 66, 117, 14, 14);
    }

    // ----- Cards -----

    /**
     * Two files have names that do not fit their drawing: RequestAid.svg shows a tent, and
     * FindShelter.svg shows a hand with a heart. The same is true for the old PNG icons.
     */
    private void styleFeatures() {
        styleText(landingPage.getFeaturesTitleLabel(),
                createFont(SANS_FONT, Font.BOLD, 24), GREEN);
        styleText(landingPage.getFeaturesSubtitleLabel(),
                createFont(SANS_FONT, Font.PLAIN, 13), GREY_TEXT_COLOR);

        Icon oldHand = landingPage.getFindSheltersIconLabel().getIcon();
        Icon oldTent = landingPage.getRequestAidIconLabel().getIcon();

        landingPage.getFindSheltersDescriptionLabel().setText(
                "<html>See which shelters have space<br>available right now.</html>");
        styleFeatureCard(landingPage.getFindSheltersPanel(),
                landingPage.getFindSheltersTitleLabel(),
                landingPage.getFindSheltersDescriptionLabel());
        showCircleIcon(landingPage.getFindSheltersIconLabel(), "RequestAid.svg", oldTent,
                FEATURE_CIRCLE_COLOR);

        landingPage.getRequestAidDescriptionLabel().setText(
                "<html>Ask for food, water, medicine or<br>shelter in a few taps.</html>");
        styleFeatureCard(landingPage.getRequestAidPanel(),
                landingPage.getRequestAidTitleLabel(),
                landingPage.getRequestAidDescriptionLabel());
        showCircleIcon(landingPage.getRequestAidIconLabel(), "FindShelter.svg", oldHand,
                FEATURE_CIRCLE_COLOR);

        styleFeatureCard(landingPage.getManageResourcesPanel(),
                landingPage.getManageResourcesTitleLabel(),
                landingPage.getManageResourcesDescriptionLabel());
        showCircleIcon(landingPage.getManageResourcesIconLabel(), "ManageResources.svg",
                landingPage.getManageResourcesIconLabel().getIcon(), FEATURE_CIRCLE_COLOR);

        styleFeatureCard(landingPage.getCoordinateVolunteersPanel(),
                landingPage.getCoordinateVolunteersTitleLabel(),
                landingPage.getCoordinateVolunteersDescriptionLabel());
        showCircleIcon(landingPage.getCoordinateVolunteersIconLabel(), "Coordinate.svg",
                landingPage.getCoordinateVolunteersIconLabel().getIcon(),
                FEATURE_CIRCLE_COLOR);

        move(landingPage.getFindSheltersIconLabel(), 16, 9, CIRCLE_SIZE, CIRCLE_SIZE);
        move(landingPage.getRequestAidIconLabel(), 16, 9, CIRCLE_SIZE, CIRCLE_SIZE);
        move(landingPage.getManageResourcesIconLabel(), 16, 9, CIRCLE_SIZE, CIRCLE_SIZE);
        move(landingPage.getCoordinateVolunteersIconLabel(), 16, 9, CIRCLE_SIZE, CIRCLE_SIZE);
    }

    private void styleFeatureCard(JPanel card, JLabel title, JLabel description) {
        styleCard(card, title);
        styleText(description, createFont(SANS_FONT, Font.PLAIN, 12), GREY_TEXT_COLOR);
        // A little higher, so that the last line does not touch the edge of the card.
        move(title, 16, 50, 239, 22);
        move(description, 16, 71, 239, 34);
    }

    private void styleRoles() {
        JLabel title = landingPage.getRolesTitleLabel();
        title.setText("Built for Everyone");
        styleText(title, createFont(SANS_FONT, Font.BOLD, 24), GREEN);

        landingPage.getVolunteersDescriptionLabel().setText("Join relief tasks near you");

        styleRoleCard(landingPage.getCitizensPanel(), landingPage.getCitizensTitleLabel(),
                landingPage.getCitizensDescriptionLabel(),
                landingPage.getCitizensIconLabel(), "Citizens.svg");
        styleRoleCard(landingPage.getVolunteersPanel(), landingPage.getVolunteersTitleLabel(),
                landingPage.getVolunteersDescriptionLabel(),
                landingPage.getVolunteersIconLabel(), "Volunteers.svg");
        styleRoleCard(landingPage.getCoordinatorsPanel(),
                landingPage.getCoordinatorsTitleLabel(),
                landingPage.getCoordinatorsDescriptionLabel(),
                landingPage.getCoordinatorsIconLabel(), "Coordinators.svg");
        styleRoleCard(landingPage.getAdminsPanel(), landingPage.getAdminsTitleLabel(),
                landingPage.getAdminsDescriptionLabel(),
                landingPage.getAdminsIconLabel(), "Admins.svg");
    }

    private void styleRoleCard(JPanel card, JLabel title, JLabel description, JLabel icon,
                               String svgFile) {
        styleCard(card, title);
        styleText(description, createFont(SANS_FONT, Font.PLAIN, 13), GREY_TEXT_COLOR);
        move(description, 68, 35, 185, 20);
        showCircleIcon(icon, svgFile, icon.getIcon(), ROLE_CIRCLE_COLOR);
        move(icon, 16, 13, CIRCLE_SIZE, CIRCLE_SIZE);
    }

    private void styleCard(JPanel card, JLabel title) {
        card.setOpaque(false);
        card.setBorder(new CardBorder());
        styleText(title, createFont(SANS_FONT, Font.BOLD, 15), GREEN);
    }

    /** The old PNG icon stays in use when the SVG is missing. */
    private void showCircleIcon(JLabel label, String svgFile, Icon oldIcon, Color color) {
        Icon svg = loadSvg(svgFile);
        label.setText(null);
        label.setIcon(new CircleIcon(svg == null ? oldIcon : svg, color));
    }

    // ----- Small helpers -----

    private void styleText(JLabel label, Font font, Color color) {
        label.setFont(font);
        label.setForeground(color);
    }

    /**
     * On Windows, Java draws letters only in whole pixel sizes, but it keeps the exact
     * distance between them. With 125 percent scaling, size 11 is 13.75 pixels: the letters
     * would be drawn with 13 and stand too far apart. The nearest whole size prevents that.
     */
    private Font createFont(String family, int style, int size) {
        Font font = new Font(family, style, size);
        if (Font.DIALOG.equals(font.getFamily())) {
            // This computer does not have the font.
            font = new Font(SERIF_FONT.equals(family) ? Font.SERIF : Font.SANS_SERIF,
                    style, size);
        }
        double scale = landingPage.getGraphicsConfiguration()
                .getDefaultTransform().getScaleY();
        long pixels = Math.round(size * scale);
        // A very small addition, because Java cuts off the decimals.
        return pixels == size * scale
                ? font : font.deriveFont((float) ((pixels + 0.01) / scale));
    }

    /** Moves a designed component at runtime. Its order in the panel does not change. */
    private void move(Component component, int x, int y, int width, int height) {
        Container panel = component.getParent();
        ((LayoutManager2) panel.getLayout()).addLayoutComponent(
                component, new AbsoluteConstraints(x, y, width, height));
        panel.revalidate();
    }

    /** Null when the file is missing or damaged. FlatLaf itself would show a red box then. */
    private Icon loadSvg(String fileName) {
        URL url = LandingPageController.class.getResource(SVG_FOLDER + fileName);
        try {
            FlatSVGIcon icon = url == null ? null : new FlatSVGIcon(url);
            if (icon != null && icon.hasFound() && icon.getIconWidth() > 0) {
                return icon;
            }
            LOGGER.log(Level.WARNING, "SVG icon missing or damaged: {0}{1}",
                    new Object[]{SVG_FOLDER, fileName});
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not read the SVG icon " + fileName, e);
        }
        return null;
    }

    /** Null when the file is missing or damaged. */
    private BufferedImage loadPicture(String fileName) {
        try (InputStream stream = LandingPageController.class
                .getResourceAsStream(IMAGE_FOLDER + fileName)) {
            BufferedImage picture = stream == null ? null : ImageIO.read(stream);
            if (picture == null) {
                LOGGER.log(Level.WARNING, "Picture missing or damaged: {0}{1}",
                        new Object[]{IMAGE_FOLDER, fileName});
            }
            return picture;
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not read the picture " + fileName, e);
            return null;
        }
    }

    /**
     * Shows the large picture as big as it fits into the place, with its own proportions. The
     * old picture stays when the large one cannot be used.
     */
    private void showPicture(JLabel label, String fileName, int maxWidth, int maxHeight,
                             int arc) {
        label.setText(null);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        BufferedImage picture = loadPicture(fileName);
        if (picture != null) {
            label.setIcon(new PictureIcon(picture, maxWidth, maxHeight, arc));
        }
    }

    private void styleButton(JToggleButton button, boolean filled) {
        // The model of a toggle button stays selected after a click. This one does not.
        button.setModel(new DefaultButtonModel());
        InputMap keys = SwingUtilities.getUIInputMap(button, JComponent.WHEN_FOCUSED);
        button.setUI(new RoundedButtonUI(filled));

        button.setBorder(BorderFactory.createEmptyBorder());
        button.setForeground(filled ? Color.WHITE : GREEN);
        button.setFont(createFont(SANS_FONT, Font.BOLD, BUTTON_TEXT_SIZE));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // The line for the keyboard focus must not stay after a click with the mouse.
        button.setRequestFocusEnabled(false);
        if (SwingUtilities.getUIInputMap(button, JComponent.WHEN_FOCUSED) == null) {
            // Nimbus keeps the keys in its own UI, for example the space bar.
            SwingUtilities.replaceUIInputMap(button, JComponent.WHEN_FOCUSED, keys);
        }
    }

    /**
     * For the two text fields that only look like buttons. They cannot be edited, selected or
     * reached with the keyboard. A text field has no setIcon(), so its UI paints the icon.
     */
    private void styleField(JTextField field, boolean filled, Icon icon) {
        field.setUI(new RoundedFieldUI(filled, icon));
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder());
        field.setForeground(filled ? Color.WHITE : GREEN);
        field.setFont(createFont(SANS_FONT, Font.BOLD, BUTTON_TEXT_SIZE));
        field.setEditable(false);
        field.setFocusable(false);
        field.setCursor(Cursor.getDefaultCursor());

        // Swing's own listeners would select the text after a double click or while dragging.
        for (MouseListener listener : field.getMouseListeners()) {
            field.removeMouseListener(listener);
        }
        for (MouseMotionListener listener : field.getMouseMotionListeners()) {
            field.removeMouseMotionListener(listener);
        }
    }

    // ----- Painting -----

    // With a Windows scaling of 125 or 150 percent, one unit of Swing is not a whole number
    // of pixels. HiDPIUtils.paintAtScale1x() gives the painter real pixels instead.

    private static Graphics2D createSmoothGraphics(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Object textHints = Toolkit.getDefaultToolkit()
                .getDesktopProperty("awt.font.desktophints");
        if (textHints instanceof Map) {
            g2.addRenderingHints((Map<?, ?>) textHints);
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    /** Paints a rounded area and its outline. line is null for no outline. */
    private static void paintShape(Graphics g, Rectangle area, int arc, Color fill,
                                   Color line) {
        Graphics2D g2 = createSmoothGraphics(g);
        HiDPIUtils.paintAtScale1x(g2, area.x, area.y, area.width, area.height,
                (pixels, x, y, width, height, scale) -> {
                    // 1 pixel up to 199 percent scaling, then 2. The middle of the outline
                    // is half a line inside the area.
                    int thickness = line == null ? 0 : Math.max(1, (int) scale);
                    double edge = thickness / 2.0;
                    double pixelArc = arc * scale - thickness;
                    RoundRectangle2D shape = new RoundRectangle2D.Double(x + edge, y + edge,
                            width - thickness, height - thickness, pixelArc, pixelArc);
                    if (fill != null) {
                        pixels.setColor(fill);
                        pixels.fill(shape);
                    }
                    if (line != null) {
                        pixels.setColor(line);
                        pixels.setStroke(new BasicStroke(thickness));
                        pixels.draw(shape);
                    }
                });
        g2.dispose();
    }

    /** An icon and a text next to each other, together in the middle. icon can be null. */
    private static void paintIconAndText(Graphics g, JComponent component, Icon icon,
                                         String text) {
        Graphics2D g2 = createSmoothGraphics(g);
        g2.setFont(component.getFont());
        g2.setColor(component.getForeground());

        int textLeft = icon == null ? 0 : icon.getIconWidth() + BUTTON_ICON_GAP;
        int textWidth = g2.getFontMetrics().stringWidth(text);
        int left = (component.getWidth() - textLeft - textWidth) / 2;
        if (icon != null) {
            icon.paintIcon(component, g2, left,
                    (component.getHeight() - icon.getIconHeight()) / 2);
        }
        g2.drawString(text, left + textLeft, getCenteredBaseline(g2, component.getHeight()));
        g2.dispose();
    }

    /** The height at which capital letters lie exactly in the middle. */
    private static float getCenteredBaseline(Graphics2D g2, int height) {
        Rectangle2D letter = g2.getFont()
                .createGlyphVector(g2.getFontRenderContext(), "H").getVisualBounds();
        return (float) ((height - letter.getHeight()) / 2 - letter.getY());
    }

    /** share is the part of the second color, from 0 to 1. */
    private static Color mix(Color first, Color second, double share) {
        return new Color(
                (int) Math.round(first.getRed() * (1 - share) + second.getRed() * share),
                (int) Math.round(first.getGreen() * (1 - share) + second.getGreen() * share),
                (int) Math.round(first.getBlue() * (1 - share) + second.getBlue() * share));
    }

    /** The white area and the thin line of a card. */
    private static class CardBorder extends AbstractBorder {

        private static final long serialVersionUID = 1L;

        @Override
        public void paintBorder(Component component, Graphics g, int x, int y, int width,
                                int height) {
            paintShape(g, new Rectangle(x, y, width, height), CARD_ARC,
                    component.getBackground(), LINE_COLOR);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }
    }

    /** A label on a background with completely round ends. */
    private static class PillLabelUI extends BasicLabelUI {

        @Override
        public void paint(Graphics g, JComponent component) {
            paintShape(g, new Rectangle(component.getSize()), component.getHeight(),
                    component.getBackground(), null);
            super.paint(g, component);
        }

        @Override
        protected void paintEnabledText(JLabel label, Graphics g, String text, int x, int y) {
            Graphics2D g2 = createSmoothGraphics(g);
            g2.setFont(label.getFont());
            g2.setColor(label.getForeground());
            // text can already be shortened with dots. The pill has room for all of it.
            g2.drawString(label.getText(), x, getCenteredBaseline(g2, label.getHeight()));
            g2.dispose();
        }
    }

    /** Only a thin rounded bar without arrows, as on the other screens. */
    private static class ThinScrollBarUI extends BasicScrollBarUI {

        @Override
        protected void installDefaults() {
            super.installDefaults();
            // Nimbus lets the bar overlap its arrows. Here there are none.
            decrGap = 0;
            incrGap = 0;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createEmptyButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createEmptyButton();
        }

        private JButton createEmptyButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(SCROLL_BAR_WIDTH, SCROLL_BAR_WIDTH);
        }

        @Override
        protected void paintTrack(Graphics g, JComponent component, Rectangle area) {
            g.setColor(component.getBackground());
            g.fillRect(area.x, area.y, area.width, area.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent component, Rectangle area) {
            paintShape(g, new Rectangle(
                    area.x + 2, area.y + 2, area.width - 4, area.height - 4),
                    SCROLL_BAR_WIDTH, SCROLL_COLOR, null);
        }
    }

    /** A rounded button: green with white text, or white with a green outline. */
    private static class RoundedButtonUI extends BasicButtonUI {

        private final boolean filled;

        RoundedButtonUI(boolean filled) {
            this.filled = filled;
        }

        @Override
        protected void installDefaults(AbstractButton button) {
            super.installDefaults(button);
            button.setOpaque(false);
            button.setRolloverEnabled(true);
        }

        @Override
        public void paint(Graphics g, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            Color fill = filled ? GREEN : Color.WHITE;
            if (button.getModel().isArmed() && button.getModel().isPressed()) {
                fill = filled ? mix(GREEN, Color.BLACK, 0.2) : mix(Color.WHITE, GREEN, 0.18);
            } else if (button.getModel().isRollover()) {
                fill = filled ? mix(GREEN, Color.WHITE, 0.12) : mix(Color.WHITE, GREEN, 0.07);
            }
            int width = button.getWidth();
            int height = button.getHeight();
            paintShape(g, new Rectangle(width, height), BUTTON_ARC, fill,
                    filled ? null : GREEN);
            if (button.isFocusOwner()) {
                paintShape(g, new Rectangle(3, 3, width - 6, height - 6), BUTTON_ARC - 6,
                        null, mix(fill, button.getForeground(), 0.6));
            }
            paintIconAndText(g, button, button.getIcon(), button.getText());
        }
    }

    /** Looks like RoundedButtonUI, but never changes. It paints no caret and no selection. */
    private static class RoundedFieldUI extends BasicTextFieldUI {

        private final boolean filled;
        private final Icon icon;

        RoundedFieldUI(boolean filled, Icon icon) {
            this.filled = filled;
            this.icon = icon;
        }

        @Override
        protected void paintSafely(Graphics g) {
            JTextComponent field = getComponent();
            paintShape(g, new Rectangle(field.getSize()), BUTTON_ARC,
                    filled ? GREEN : Color.WHITE, filled ? null : GREEN);
            paintIconAndText(g, field, icon, field.getText());
        }
    }

    /** An icon in its own size in the middle of a colored circle. icon can be null. */
    private static class CircleIcon implements Icon {

        private final Icon icon;
        private final Color color;

        CircleIcon(Icon icon, Color color) {
            this.icon = icon;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return CIRCLE_SIZE;
        }

        @Override
        public int getIconHeight() {
            return CIRCLE_SIZE;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {
            Graphics2D g2 = createSmoothGraphics(g);
            HiDPIUtils.paintAtScale1x(g2, x, y, CIRCLE_SIZE, CIRCLE_SIZE,
                    (pixels, left, top, width, height, scale) -> {
                        pixels.setColor(color);
                        pixels.fill(new Ellipse2D.Double(left, top, width, height));
                        if (icon != null) {
                            pixels.translate(
                                    left + (width - icon.getIconWidth() * scale) / 2,
                                    top + (height - icon.getIconHeight() * scale) / 2);
                            pixels.scale(scale, scale);
                            icon.paintIcon(component, pixels, 0, 0);
                        }
                    });
            g2.dispose();
        }
    }

    /**
     * A large picture, reduced to exactly the pixels that it has on this screen. It is
     * calculated only once for each size.
     */
    private static class PictureIcon implements Icon {

        private final BufferedImage source;
        private final int width;
        private final int height;
        private final int arc;
        private BufferedImage fitted;

        PictureIcon(BufferedImage source, int maxWidth, int maxHeight, int arc) {
            double factor = Math.min((double) maxWidth / source.getWidth(),
                    (double) maxHeight / source.getHeight());
            this.source = source;
            this.width = (int) Math.round(source.getWidth() * factor);
            this.height = (int) Math.round(source.getHeight() * factor);
            this.arc = arc;
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {
            HiDPIUtils.paintAtScale1x((Graphics2D) g, x, y, width, height,
                    (pixels, left, top, pixelWidth, pixelHeight, scale) -> {
                        if (fitted == null || fitted.getWidth() != pixelWidth
                                || fitted.getHeight() != pixelHeight) {
                            fitted = createFittedPicture(pixelWidth, pixelHeight, scale);
                        }
                        pixels.drawImage(fitted, left, top, null);
                    });
        }

        /**
         * Java blurs or breaks fine lines when it reduces a picture a lot in one step. So it
         * is halved first, as often as possible. The rounded corners are cut in the end.
         */
        private BufferedImage createFittedPicture(int toWidth, int toHeight, double scale) {
            BufferedImage picture = source;
            while (picture.getWidth() >= toWidth * 2 && picture.getHeight() >= toHeight * 2) {
                picture = resize(picture, picture.getWidth() / 2, picture.getHeight() / 2,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            }
            picture = resize(picture, toWidth, toHeight,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);

            BufferedImage result = new BufferedImage(
                    toWidth, toHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = result.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.fill(new RoundRectangle2D.Double(
                    0, 0, toWidth, toHeight, arc * scale, arc * scale));
            g2.setComposite(AlphaComposite.SrcIn);
            g2.drawImage(picture, 0, 0, null);
            g2.dispose();
            return result;
        }

        private static BufferedImage resize(BufferedImage picture, int toWidth, int toHeight,
                                            Object interpolation) {
            BufferedImage result = new BufferedImage(
                    toWidth, toHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = result.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(picture, 0, 0, toWidth, toHeight, null);
            g2.dispose();
            return result;
        }
    }
}
