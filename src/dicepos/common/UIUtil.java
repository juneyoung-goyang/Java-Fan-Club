package dicepos.common;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableModel;

public class UIUtil {
    static final DecimalFormat WON = new DecimalFormat("#,###");
    static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public static String won(int amount) {
        return WON.format(amount) + "원";
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "확인", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "알림", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        int answer = JOptionPane.showConfirmDialog(parent, message, "확인", JOptionPane.YES_NO_OPTION);
        return answer == JOptionPane.YES_OPTION;
    }

    public static Integer toInt(String text) {
        try {
            return Integer.parseInt(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static LocalDate toDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "" : t.format(DT);
    }

    public static String time(LocalDateTime t) {
        return t == null ? "" : t.format(TIME);
    }

    public static String minutes(int minutes) {
        if (minutes < 60) return minutes + "분";
        return (minutes / 60) + "시간 " + (minutes % 60) + "분";
    }

    public static void dbError(Component parent, Exception e) {
        warn(parent, "DB 작업 중 오류가 났습니다.\n" + e.getMessage());
    }

    public static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    // 화면을 만들기 전에 한 번: 모든 OS에서 같은 모양, 글자 크기 16
    public static void setup() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
        }
        for (Object key : UIManager.getDefaults().keySet().toArray()) {
            if (UIManager.get(key) instanceof FontUIResource) {
                Font f = UIManager.getFont(key);
                UIManager.put(key, new FontUIResource(Font.DIALOG, f.isBold() ? Font.BOLD : Font.PLAIN, 16));
            }
        }
        UIManager.put("TableHeader.background", new Color(0xD9D9D9));
    }

    public static JButton bigButton(String text, int size) {
        JButton b = new JButton(text);
        b.setFont(new Font(Font.DIALOG, Font.BOLD, size));
        return b;
    }

    // 회색 테두리 + 안쪽 여백
    public static void card(JComponent c, int pad) {
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY), BorderFactory.createEmptyBorder(pad, pad, pad, pad)));
    }

    // 창 맨 위 줄: 왼쪽 로고, 가운데·오른쪽은 넘겨받은 패널
    public static JPanel logoBar(String logo, String sub, JComponent right) {
        return logoBar(logo, sub, null, right);
    }

    public static JPanel logoBar(String logo, String sub, JComponent middle, JComponent right) {
        JLabel l = new JLabel(logo);
        l.setFont(new Font(Font.DIALOG, Font.BOLD, 26));
        JLabel s = new JLabel(sub);
        s.setForeground(Color.GRAY);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(l);
        left.add(s);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        bar.add(left, BorderLayout.WEST);
        if (middle != null) {
            middle.setOpaque(false);
            bar.add(middle, BorderLayout.CENTER);
        }
        if (right != null) {
            right.setOpaque(false);
            bar.add(right, BorderLayout.EAST);
        }
        return bar;
    }
}
