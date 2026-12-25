/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package components;
import java.awt.*;
import javax.swing.JPanel;

public class RoundedPanel extends JPanel {
    private int radius = 30;
    private boolean roundLeft = true;
    private boolean roundRight = true;

    public RoundedPanel() {
        setOpaque(false);
    }

    public RoundedPanel(int radius, boolean roundLeft, boolean roundRight) {
        this.radius = radius;
        this.roundLeft = roundLeft;
        this.roundRight = roundRight;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        int w = getWidth(), h = getHeight();
        g2.fillRoundRect(0, 0, w, h, radius * 2, radius * 2);
        if (!roundLeft)  g2.fillRect(0, 0, w / 2, h);
        if (!roundRight) g2.fillRect(w / 2, 0, w / 2, h);
        g2.dispose();
        super.paintComponent(g);
    }
}
