package dicepos.table;

import dicepos.common.Theme;
import dicepos.common.UIUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** 테이블 현황의 카드 하나 (직접 만든 JPanel). (⑤ 서윤채) */
public class TableCard extends JPanel {
    static final Color EMPTY = new Color(0xE6F4EB);   // 빈자리
    static final Color USING = new Color(0xFFEBCC);   // 이용 중
    static final Color OFF = new Color(0xD8DCDA);     // 사용불가

    private final CafeTableDTO table;
    private final TableUsageDTO usage;   // 비어 있으면 null

    /** memberName은 비회원이면 null, minutes·fee는 이용 중일 때만 쓴다 */
    public TableCard(CafeTableDTO table, TableUsageDTO usage, String memberName, int minutes, int fee) {
        super(new BorderLayout(0, 4));
        this.table = table;
        this.usage = usage;
        setPreferredSize(new Dimension(150, 128));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel name = new JLabel(table.getTableName());
        name.setFont(Theme.font(Font.BOLD, 20f));
        JLabel capacity = new JLabel(table.getCapacity() + "인실");
        capacity.setFont(Theme.font(Font.PLAIN, 14f));
        capacity.setForeground(Theme.MUTED);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(name, BorderLayout.WEST);
        head.add(capacity, BorderLayout.EAST);

        JPanel info = new JPanel(new GridLayout(3, 1));
        info.setOpaque(false);
        if (!table.isActive()) {
            setBackground(OFF);
            info.add(line("사용불가", true));
        } else if (usage == null) {
            setBackground(EMPTY);
            info.add(line("빈자리", true));
        } else {
            setBackground(USING);
            info.add(line(usage.getPeople() + "명 · " + (memberName == null ? "비회원" : memberName + " 회원"), true));
            info.add(line(UIUtil.minutes(minutes) + " (" + UIUtil.time(usage.getStartTime()) + " 입장)", false));
            info.add(line("이용료 " + UIUtil.won(fee), false));
        }
        add(head, BorderLayout.NORTH);
        add(info, BorderLayout.CENTER);
        setSelected(false);
    }

    private JLabel line(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, 15f));
        return l;
    }

    public CafeTableDTO getTable() { return table; }
    public TableUsageDTO getUsage() { return usage; }

    /** 고른 카드는 두꺼운 초록 테두리, 나머지는 그림자 테두리 */
    public void setSelected(boolean selected) {
        if (selected) {
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BRAND, 4, true), BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        } else {
            setBorder(BorderFactory.createCompoundBorder(
                    new Theme.ShadowBorder(), BorderFactory.createEmptyBorder(8, 12, 6, 10)));
        }
    }
}
