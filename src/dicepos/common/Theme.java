package dicepos.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Enumeration;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * 터치 화면용 모양 (④ 박준영). 프로그램을 켤 때 apply()를 한 번 부르면
 * 모든 화면의 버튼이 손가락으로 누르기 좋게 커지고, 버튼·카드·표에 음영이 들어간다.
 * 각 화면 코드는 고치지 않아도 된다. 특별한 버튼만 primary(), danger()로 색을 바꾼다.
 */
public class Theme {
    // 색 (보드게임 카페의 초록 펠트 느낌)
    public static final Color BRAND = new Color(0x1F6F5C);        // 로고·강조 버튼
    public static final Color BRAND_DARK = new Color(0x15503F);
    public static final Color ADMIN = new Color(0x2C3E66);        // 관리자 창 로고 줄 (남색)
    public static final Color ADMIN_DARK = new Color(0x1C2944);
    public static final Color BRAND_SOFT = new Color(0xDCEFE9);   // 선택된 줄, 강조 배경
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color BG = new Color(0xEEF2F0);           // 창 바탕
    public static final Color SURFACE = Color.WHITE;              // 카드·표 바탕
    public static final Color LINE = new Color(0xC9D3CF);         // 테두리
    public static final Color STRIPE = new Color(0xF4F7F6);       // 표 줄무늬
    public static final Color TEXT = new Color(0x1E2B27);
    public static final Color MUTED = new Color(0x5E6E69);
    private static final Color SHADOW = new Color(0, 0, 0);

    public static final int FONT_SIZE = 16;     // 기본 글자 크기
    public static final int ROW_HEIGHT = 34;    // 표 한 줄 높이
    // 글꼴은 자바 기본 논리 글꼴(Dialog)을 쓴다. 윈도우는 맑은 고딕, 맥은 애플 고딕으로 한글을 보여 준다.
    private static final String family = Font.DIALOG;

    /** 프로그램을 켤 때 화면을 만들기 전에 한 번 부른다 (PosMain, KioskMain) */
    public static void apply() {
        // 0) 윈도우·맥 모두 같은 자바 기본 모양(Metal)을 쓴다.
        //    맥 기본 모양(Aqua)은 드롭다운 높이가 고정이라 글자를 키우면 위로 밀린다.
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // 바꾸지 못하면 원래 모양 그대로 쓴다
        }
        // 1) 모든 글자를 키운다
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) {
                Font f = (Font) value;
                UIManager.put(key, new FontUIResource(family, f.getStyle() == Font.BOLD ? Font.BOLD : Font.PLAIN, FONT_SIZE));
            }
        }
        UIManager.put("Button.font", new FontUIResource(family, Font.BOLD, FONT_SIZE));
        UIManager.put("ToggleButton.font", new FontUIResource(family, Font.BOLD, FONT_SIZE));
        UIManager.put("TitledBorder.font", new FontUIResource(family, Font.BOLD, FONT_SIZE - 1));
        UIManager.put("TableHeader.font", new FontUIResource(family, Font.BOLD, FONT_SIZE - 1));

        // 2) 버튼: 크게 + 아래쪽 그림자
        UIManager.put("ButtonUI", TouchButtonUI.class.getName());
        UIManager.put("ToggleButtonUI", TouchButtonUI.class.getName());
        UIManager.put("Button.margin", new InsetsUIResource(10, 16, 10, 16));
        UIManager.put("ToggleButton.margin", new InsetsUIResource(10, 16, 10, 16));

        // 3) 바탕색과 표
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("OptionPane.background", new ColorUIResource(BG));
        UIManager.put("Label.foreground", new ColorUIResource(TEXT));
        UIManager.put("Table.rowHeight", ROW_HEIGHT);
        UIManager.put("Table.alternateRowColor", new ColorUIResource(STRIPE));   // 한 줄씩 음영
        UIManager.put("Table.selectionBackground", new ColorUIResource(BRAND_SOFT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("Table.gridColor", new ColorUIResource(new Color(0xE1E7E4)));
        UIManager.put("TableHeader.background", new ColorUIResource(new Color(0xDDE5E2)));
        UIManager.put("List.selectionBackground", new ColorUIResource(BRAND_SOFT));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("TitledBorder.border", new BorderUIResource(BorderFactory.createLineBorder(LINE)));
        UIManager.put("TitledBorder.titleColor", new ColorUIResource(BRAND_DARK));
        UIManager.put("TextField.margin", new InsetsUIResource(4, 6, 4, 6));
        UIManager.put("PasswordField.margin", new InsetsUIResource(4, 6, 4, 6));
        UIManager.put("TabbedPane.tabInsets", new InsetsUIResource(8, 18, 8, 18));
        UIManager.put("ScrollBar.width", 18);
        UIManager.put("ComboBox.background", new ColorUIResource(SURFACE));
        UIManager.put("TextField.inactiveBackground", new ColorUIResource(new Color(0xDDE2E0)));   // 못 쓰는 칸은 회색
        UIManager.put("TextField.disabledBackground", new ColorUIResource(new Color(0xDDE2E0)));
        UIManager.put("FormattedTextField.inactiveBackground", new ColorUIResource(new Color(0xDDE2E0)));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(BRAND_SOFT));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
    }

    public static Font font(int style, float size) {
        return new Font(family, style, Math.round(size));
    }

    /** 초록 강조 버튼 (주문, 결제처럼 가장 중요한 버튼) */
    public static <T extends AbstractButton> T primary(T b) {
        b.putClientProperty("theme.kind", "primary");
        return b;
    }

    /** 빨간 버튼 (삭제, 전체 삭제처럼 지우는 버튼) */
    public static <T extends AbstractButton> T danger(T b) {
        b.putClientProperty("theme.kind", "danger");
        return b;
    }

    /** 글자 크기를 바꾼 큰 버튼 */
    public static JButton big(String text, float size) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, size));
        return b;
    }

    /** 작은 버튼(-, +, X 등)의 안쪽 여백을 줄인다. 아래 3px은 그림자 자리 */
    public static <T extends AbstractButton> T compact(T b, int padV, int padH) {
        b.setBorder(BorderFactory.createEmptyBorder(padV, padH, padV + 3, padH));
        return b;
    }

    /** 흰 바탕 + 둥근 테두리 + 그림자. 묶음(카드)을 구분할 때 쓴다. pad는 안쪽 여백 */
    public static void card(JComponent c, int pad) {
        c.setOpaque(true);
        if (c.getBackground() == null || c.getBackground() instanceof UIResource || c.getBackground().equals(BG)) {
            c.setBackground(SURFACE);
        }
        c.setBorder(BorderFactory.createCompoundBorder(new ShadowBorder(), BorderFactory.createEmptyBorder(pad, pad, pad, pad)));
    }

    /** 카드 위쪽에 굵은 제목을 단다 (TitledBorder 대신) */
    public static JPanel titledCard(String title, JComponent body) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 8));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, FONT_SIZE + 1));
        t.setForeground(BRAND_DARK);
        p.add(t, java.awt.BorderLayout.NORTH);
        p.add(body, java.awt.BorderLayout.CENTER);
        card(p, 10);
        return p;
    }

    /** 맨 위 로고 줄 (OKPOS처럼 큰 제목). right에는 근무자 정보·버튼 등을 넣는다 */
    public static JPanel logoBar(String logo, String sub, JComponent right) {
        return logoBar(logo, sub, null, right);
    }

    /** 로고 줄 가운데에도 무언가(예: 조리중 주문 버튼)를 둘 때 */
    public static JPanel logoBar(String logo, String sub, JComponent middle, JComponent right) {
        JLabel l = new JLabel(logo);
        l.setFont(font(Font.BOLD, 30f));
        l.setForeground(Color.WHITE);
        JLabel s = new JLabel(sub);
        s.setFont(font(Font.PLAIN, 15f));
        s.setForeground(new Color(0xCFE7DF));
        s.setVerticalAlignment(SwingConstants.BOTTOM);
        JPanel left = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(icon("dice", 36, Color.WHITE));
        left.add(l);
        left.add(s);

        JPanel bar = new JPanel(new java.awt.BorderLayout());
        bar.setBackground(BRAND);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, BRAND_DARK),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        bar.add(left, java.awt.BorderLayout.WEST);
        if (right != null) {
            right.setOpaque(false);
            bar.add(right, java.awt.BorderLayout.EAST);
        }
        if (middle != null) {
            middle.setOpaque(false);
            bar.add(middle, java.awt.BorderLayout.CENTER);
        }
        return bar;
    }

    /**
     * 그림으로 그리는 작은 아이콘 (글꼴에 따라 특수문자가 안 보일 수 있어서 직접 그린다).
     * kind: "dice"(주사위), "cup"(컵), "clock"(시계)
     */
    public static JComponent icon(String kind, int size, Color color) {
        JComponent c = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight()) - 4;
                int x = (getWidth() - s) / 2, y = (getHeight() - s) / 2;
                g2.setColor(color);
                g2.setStroke(new BasicStroke(Math.max(2f, s / 14f)));
                if (kind.equals("dice")) {
                    // 2가 나온 주사위: 둥근 네모 + 왼쪽 위, 오른쪽 아래 점 두 개
                    int sw = Math.max(2, s / 18);                       // 테두리 두께
                    g2.setStroke(new BasicStroke(sw));
                    g2.drawRoundRect(x + sw / 2, y + sw / 2, s - sw, s - sw, s / 4, s / 4);   // 선이 잘리지 않게 안쪽으로
                    int d = Math.max(4, s * 9 / 50);                  // 점 지름 (네모의 약 18%)
                    int a = s * 27 / 100, b = s * 73 / 100;            // 점 중심 위치 (27%, 73%)
                    g2.fillOval(x + a - d / 2, y + a - d / 2, d, d);
                    g2.fillOval(x + b - d / 2, y + b - d / 2, d, d);
                } else if (kind.equals("cup")) {
                    g2.drawRoundRect(x + s / 8, y + s / 3, s * 5 / 8, s * 5 / 9, s / 6, s / 6);
                    g2.drawArc(x + s * 5 / 8, y + s * 4 / 9, s / 3, s / 4, -90, 180);
                    g2.drawLine(x + s / 3, y + s / 12, x + s / 3, y + s / 4);
                    g2.drawLine(x + s / 2, y + s / 12, x + s / 2, y + s / 4);
                } else {
                    g2.drawOval(x, y, s, s);
                    int cx = x + s / 2, cy = y + s / 2;
                    g2.drawLine(cx, cy, cx, y + s / 5);
                    g2.drawLine(cx, cy, cx + s / 4, cy);
                }
                g2.dispose();
            }
        };
        c.setPreferredSize(new java.awt.Dimension(size, size));
        return c;
    }

    /** 오른쪽·아래로 살짝 그림자가 지는 둥근 테두리 */
    public static class ShadowBorder extends AbstractBorder {
        private static final int S = 4;   // 그림자 두께

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1 + S, 1 + S);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets in) {
            in.set(1, 1, 1 + S, 1 + S);
            return in;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // 그림자 자리는 부모 바탕색으로 먼저 칠한다
            Color parentBg = c.getParent() != null ? c.getParent().getBackground() : BG;
            g2.setColor(parentBg);
            g2.fillRect(x + w - S - 1, y, S + 1, h);
            g2.fillRect(x, y + h - S - 1, w, S + 1);
            for (int i = S; i >= 1; i--) {
                g2.setColor(new Color(0, 0, 0, 10 + (S - i) * 6));
                g2.fillRoundRect(x + i, y + i, w - S - 1, h - S - 1, 14, 14);
            }
            g2.setColor(c.getBackground());
            g2.fillRoundRect(x, y, w - S - 1, h - S - 1, 12, 12);
            g2.setColor(LINE);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(x, y, w - S - 2, h - S - 2, 12, 12);
            g2.dispose();
        }
    }

    /** 둥근 모서리 + 그림자가 있는 터치 버튼. 누르면 살짝 내려간다 */
    public static class TouchButtonUI extends BasicButtonUI {
        private static final int SHADOW = 3;
        private static final TouchButtonUI INSTANCE = new TouchButtonUI();

        public static ComponentUI createUI(JComponent c) {
            return INSTANCE;
        }

        @Override
        protected void installDefaults(AbstractButton b) {
            super.installDefaults(b);
            b.setOpaque(false);
            b.setRolloverEnabled(true);
            b.setFocusPainted(false);
            Border current = b.getBorder();
            if (current == null || current instanceof UIResource) {
                Insets m = b.getMargin();
                if (m == null || m instanceof UIResource) m = new Insets(10, 16, 10, 16);
                b.setBorder(new BorderUIResource.EmptyBorderUIResource(m.top, m.left, m.bottom + SHADOW, m.right));
            }
        }

        @Override
        public void update(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth(), h = c.getHeight();
            boolean down = m.isArmed() && m.isPressed();
            int top = down ? 2 : 0;

            Object kind = b.getClientProperty("theme.kind");
            Color fill;
            Color text;
            if (!b.isEnabled()) {
                fill = new Color(0xE3E7E5);
                text = new Color(0x9AA6A2);
            } else if ("primary".equals(kind) || m.isSelected()) {
                fill = BRAND;
                text = Color.WHITE;
            } else if ("danger".equals(kind)) {
                fill = DANGER;
                text = Color.WHITE;
            } else if (!(b.getBackground() instanceof UIResource) && b.getBackground() != null) {
                fill = b.getBackground();
                text = TEXT;
            } else {
                fill = SURFACE;
                text = TEXT;
            }
            if (b.isEnabled() && m.isRollover() && !down) fill = mix(fill, Color.WHITE, 0.12f);
            if (down) fill = mix(fill, Color.BLACK, 0.12f);

            // 그림자 (눌렀을 때는 거의 없음)
            if (b.isEnabled() && !down) {
                g2.setColor(new Color(0, 0, 0, 40));
                g2.fillRoundRect(1, SHADOW, w - 2, h - SHADOW, 12, 12);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, top, w - 1, h - SHADOW - 1, 12, 12);
            g2.setColor(fill.equals(SURFACE) ? LINE : mix(fill, Color.BLACK, 0.2f));
            g2.drawRoundRect(0, top, w - 1, h - SHADOW - 1, 12, 12);
            g2.dispose();

            if (b.getForeground() == null || b.getForeground() instanceof UIResource) {
                b.setForeground(new ColorUIResource(text));
            }
            if (down) g.translate(0, 2);
            paint(g, c);
            if (down) g.translate(0, -2);
        }

        @Override
        protected void paintFocus(Graphics g, AbstractButton b, java.awt.Rectangle viewRect,
                                  java.awt.Rectangle textRect, java.awt.Rectangle iconRect) {
            // 포커스 점선은 그리지 않는다
        }

        @Override
        protected void paintButtonPressed(Graphics g, AbstractButton b) {
            // update()에서 이미 그렸다
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, java.awt.Rectangle textRect, String text) {
            // 비활성 버튼도 회색 글자를 그대로 쓴다 (기본 UI는 음각 글자로 그림)
            java.awt.FontMetrics fm = b.getFontMetrics(b.getFont());
            g.setColor(b.getForeground());
            int mnemonic = b.getDisplayedMnemonicIndex();
            javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(b, (Graphics2D) g, text, mnemonic,
                    textRect.x + getTextShiftOffset(), textRect.y + fm.getAscent() + getTextShiftOffset());
        }

        private static Color mix(Color a, Color b, float t) {
            return new Color(
                    Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                    Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
        }
    }
}
