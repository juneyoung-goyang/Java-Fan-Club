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

/** 화면 공통 설정 (④ 박준영) */
public class Theme {
    // 색: 검정·회색과 빨강(지우기·경고)만 쓴다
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
    private static final String family = Font.DIALOG;

    /** 프로그램을 켤 때 화면을 만들기 전에 한 번 부른다 */
    public static void apply() {
        // 윈도우·맥 모두 자바 기본 모양(Metal)
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // 바꾸지 못하면 원래 모양 그대로 쓴다
        }
        // 모든 글자를 16으로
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

    /** 지금 고른 버튼 (왼쪽 메뉴의 현재 화면 등): 옅은 회색 바탕 */
    public static <T extends AbstractButton> T primary(T b) {
        watch(b);
        b.putClientProperty("theme.kind", "primary");
        paintKind(b);
        return b;
    }

    /** 빨간 버튼 (삭제, X, 전체 취소처럼 지우는 버튼) */
    public static <T extends AbstractButton> T danger(T b) {
        watch(b);
        b.putClientProperty("theme.kind", "danger");
        paintKind(b);
        return b;
    }

    /** "theme.kind" 값에 맞춰 버튼 색을 바꾼다 */
    private static void watch(AbstractButton b) {
        if (b.getClientProperty("theme.watch") != null) return;
        b.putClientProperty("theme.watch", Boolean.TRUE);
        b.addPropertyChangeListener("theme.kind", e -> paintKind(b));
    }

    private static void paintKind(AbstractButton b) {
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

    /** 글자 크기를 바꾼 버튼 */
    public static JButton big(String text, float size) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, size));
        return b;
    }

    /** 작은 버튼(-, +, X 등)의 안쪽 여백을 줄인다 */
    public static <T extends AbstractButton> T compact(T b, int padV, int padH) {
        b.setMargin(new Insets(padV, padH, padV, padH));
        return b;
    }

    /** 묶음 구분: 얇은 회색 테두리 + 안쪽 여백 */
    public static void card(JComponent c, int pad) {
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(pad, pad, pad, pad)));
    }

    /** 위쪽에 굵은 제목을 단 묶음 */
    public static JPanel titledCard(String title, JComponent body) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 8));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, FONT_SIZE + 1));
        p.add(t, java.awt.BorderLayout.NORTH);
        p.add(body, java.awt.BorderLayout.CENTER);
        card(p, 10);
        return p;
    }

    /** 맨 위 제목 줄 */
    public static JPanel logoBar(String logo, String sub, JComponent right) {
        return logoBar(logo, sub, null, right);
    }

    /** 제목 줄 가운데에도 무언가(예: 조리중 주문 버튼)를 둘 때 */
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

    /** 제목 줄 안의 흰 글자를 검은 글자로 바꾼다 */
    private static void darkText(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JLabel && Color.WHITE.equals(x.getForeground())) x.setForeground(TEXT);
            if (x instanceof JPanel) ((JPanel) x).setOpaque(false);
            if (x instanceof Container && !(x instanceof AbstractButton)) darkText((Container) x);
        }
    }

    /** 아이콘은 쓰지 않는다 (자리만 차지하는 빈 칸) */
    public static JComponent icon(String kind, int size, Color color) {
        JComponent c = new JComponent() { };
        c.setPreferredSize(new Dimension(0, 0));
        return c;
    }

    /** 테이블 카드 테두리: 얇은 회색 선 */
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
