package controller;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import view.HomeCitizen;

/** Maps GUI Builder component names to their controls without adding business code to the View. */
final class CitizenHomeComponents {
    private final Map<String, JComponent> components = new HashMap<>();

    CitizenHomeComponents(HomeCitizen view) {
        collect(view.getContentPane());
    }

    private void collect(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JComponent component && component.getName() != null) {
                if (components.putIfAbsent(component.getName(), component) != null) {
                    throw new IllegalStateException("Duplicate component name: " + component.getName());
                }
            }
            if (child instanceof Container container) collect(container);
        }
    }

    <T extends JComponent> T get(String name, Class<T> type) {
        JComponent component = components.get(name);
        if (!type.isInstance(component)) {
            throw new IllegalStateException("Missing or incorrect Citizen view component: " + name);
        }
        return type.cast(component);
    }

    JLabel label(String name) { return get(name, JLabel.class); }
    JButton button(String name) { return get(name, JButton.class); }
    JTextField field(String name) { return get(name, JTextField.class); }

    void action(String name, Runnable action) {
        button(name).addActionListener(e -> action.run());
    }

    void click(String name, Runnable action) {
        attachClick(get(name, JComponent.class), action);
    }

    private void attachClick(JComponent component, Runnable action) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && component.isEnabled()) action.run();
            }
        });
        if (component instanceof JPanel) {
            for (Component child : component.getComponents()) {
                if (child instanceof JComponent item) attachClick(item, action);
            }
        }
    }
}
