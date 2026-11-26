package pe.viaresiliente.desktop;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Diseño y componentes visuales de las pantallas Swing. */
final class DesktopDesign {
    static final Color NAVY = new Color(15, 40, 55);
    static final Color TEAL = new Color(0, 128, 119);
    static final Color BACKGROUND = new Color(239, 245, 248);

    private DesktopDesign() {}

    static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 25));
        label.setForeground(NAVY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static JLabel line(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 15));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static void primaryButton(JButton button) {
        button.setBackground(TEAL); button.setForeground(Color.WHITE); roundedButton(button);
        button.setBorderPainted(false); button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBorder(new EmptyBorder(12, 16, 12, 16));
        hover(button, TEAL, new Color(0, 101, 96));
    }

    static void roundedButton(JButton button) {
        button.setOpaque(false); button.setContentAreaFilled(false); button.setBorderPainted(false);
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics graphics, JComponent component) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(component.isEnabled() ? component.getBackground() : component.getBackground().darker());
                g.fillRoundRect(0, 0, component.getWidth(), component.getHeight(), 16, 16); g.dispose();
                super.paint(graphics, component);
            }
        });
    }

    static JPanel card() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.WHITE); g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18);
                g.setColor(new Color(219, 230, 234)); g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18);
                g.dispose(); super.paintComponent(graphics);
            }
        };
        panel.setOpaque(false); panel.setBorder(new EmptyBorder(18, 18, 18, 18)); return panel;
    }

    static void hover(JButton button, Color normal, Color rollover) {
        button.setBackground(normal);
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) { if (button.isEnabled()) button.setBackground(rollover); }
            @Override public void mouseExited(MouseEvent event) { button.setBackground(normal); }
        });
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}
