package dicepos.common;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import java.util.Enumeration;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

// 화면 공통 모양 (④ 박준영)
public class Theme {
    public static final Color BRAND = new Color(0x333333);
    public static final Color BRAND_DARK = new Color(0x222222);
    public static final Color ADMIN = new Color(0xEEEEEE);
    public static final Color ADMIN_DARK = new Color(0x999999);
    public static final Color BRAND_SOFT = new Color(0xD6DCE4);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color BG = new Color(0xEEEEEE);
    public static final Color SURFACE = Color.WHITE;
    public static final Color LINE = new Color(0xB8B8B8);
    public static final Color STRIPE = Color.WHITE;
    public static final Color TEXT = Color.BLACK;
    public static final Color MUTED = new Color(0x666666);

    public static final int FONT_SIZE = 16;
    public static final int ROW_HEIGHT = 28;
    static final String family = Font.DIALOG;

    // 화면을 만들기 전에 한 번 부른다
    public static void apply() {
        // 모든 OS에서 자바 기본 모양(Metal)
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // 바꾸지 못하면 원래 모양 그대로
        }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) {
                Font f = (Font) value;
                UIManager.put(key, new FontUIResource(family, f.getStyle() == Font.BOLD ? Font.BOLD : Font.PLAIN, FONT_SIZE));
            }
        }
        UIManager.put("Table.rowHeight", ROW_HEIGHT);
        UIManager.put("TableHeader.background", new ColorUIResource(new Color(0xD9D9D9)));
        UIManager.put("TableHeader.font", new FontUIResource(family, Font.BOLD, FONT_SIZE - 1));
        UIManager.put("Table.selectionBackground", new ColorUIResource(BRAND_SOFT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
    }

    public static Font font(int style, float size) {
        return new Font(family, style, Math.round(size));
    }

    public static <T extends AbstractButton> T primary(T b) {
        watch(b);
        b.putClientProperty("theme.kind", "primary");
        paintKind(b);
        return b;
    }

    public static <T extends AbstractButton> T danger(T b) {
        watch(b);
        b.putClientProperty("theme.kind", "danger");
        paintKind(b);
        return b;
    }

    static void watch(AbstractButton b) {
        if (b.getClientProperty("theme.watch") != null) return;
        b.putClientProperty("theme.watch", Boolean.TRUE);
        b.addPropertyChangeListener("theme.kind", e -> paintKind(b));
    }

    static void paintKind(AbstractButton b) {
        Object kind = b.getClientProperty("theme.kind");
        if ("danger".equals(kind)) {
            b.setBackground(DANGER);
            b.setForeground(Color.WHITE);
        } else if ("primary".equals(kind)) {
            b.setBackground(BRAND_SOFT);
            b.setForeground(TEXT);
        } else {
            b.setBackground(UIManager.getColor("Button.background"));
            b.setForeground(UIManager.getColor("Button.foreground"));
        }
    }

    public static JButton big(String text, float size) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, size));
        return b;
    }

    public static <T extends AbstractButton> T compact(T b, int padV, int padH) {
        b.setMargin(new Insets(padV, padH, padV, padH));
        return b;
    }

    public static void card(JComponent c, int pad) {
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(pad, pad, pad, pad)));
    }

    public static JPanel titledCard(String title, JComponent body) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 8));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, FONT_SIZE + 1));
        p.add(t, java.awt.BorderLayout.NORTH);
        p.add(body, java.awt.BorderLayout.CENTER);
        card(p, 10);
        return p;
    }

    public static JPanel logoBar(String logo, String sub, JComponent right) {
        return logoBar(logo, sub, null, right);
    }

    public static JPanel logoBar(String logo, String sub, JComponent middle, JComponent right) {
        JLabel l = new JLabel(logo);
        l.setFont(font(Font.BOLD, 26f));
        JLabel s = new JLabel(sub);
        s.setForeground(MUTED);
        s.setVerticalAlignment(SwingConstants.BOTTOM);
        JPanel left = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        left.add(l);
        left.add(s);

        JPanel bar = new JPanel(new java.awt.BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        bar.add(left, java.awt.BorderLayout.WEST);
        if (right != null) bar.add(right, java.awt.BorderLayout.EAST);
        if (middle != null) bar.add(middle, java.awt.BorderLayout.CENTER);
        darkText(bar);
        return bar;
    }

    static void darkText(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JLabel && Color.WHITE.equals(x.getForeground())) x.setForeground(TEXT);
            if (x instanceof JPanel) ((JPanel) x).setOpaque(false);
            if (x instanceof Container && !(x instanceof AbstractButton)) darkText((Container) x);
        }
    }

    public static JComponent icon(String kind, int size, Color color) {
        JComponent c = new JComponent() { };
        c.setPreferredSize(new Dimension(0, 0));
        return c;
    }

    public static class ShadowBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            g.setColor(LINE);
            g.drawRect(x, y, w - 1, h - 1);
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1, 1);
        }
    }
}
