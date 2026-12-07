package dicepos.table;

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

public class TableCard extends JPanel {
    static final Color EMPTY = new Color(0xE6F4EB);
    static final Color USING = new Color(0xFFEBCC);
    static final Color OFF = new Color(0xD8DCDA);

    final CafeTableDTO table;
    final TableUsageDTO usage;

    public TableCard(CafeTableDTO table, TableUsageDTO usage, String memberName, int minutes, int fee) {
        super(new BorderLayout(0, 4));
        this.table = table;
        this.usage = usage;
        setPreferredSize(new Dimension(150, 128));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel name = new JLabel(table.getTableName());
        name.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        JLabel capacity = new JLabel(table.getCapacity() + "인실");
        capacity.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        capacity.setForeground(Color.GRAY);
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

    JLabel line(String text, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(Font.DIALOG, bold ? Font.BOLD : Font.PLAIN, 15));
        return l;
    }

    public CafeTableDTO getTable() { return table; }
    public TableUsageDTO getUsage() { return usage; }

    public void setSelected(boolean selected) {
        if (selected) {
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.DARK_GRAY, 4, true), BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        } else {
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.LIGHT_GRAY), BorderFactory.createEmptyBorder(8, 12, 6, 10)));
        }
    }
}
