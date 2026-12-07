package dicepos.order;

import dicepos.common.FeeCalculator;
import dicepos.common.UIUtil;
import dicepos.main.KioskFrame;
import dicepos.main.KioskScreen;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDateTime;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class KioskStatusPanel extends JPanel implements KioskScreen {
    final KioskFrame kiosk;
    final JLabel startLabel = new JLabel();
    final JLabel minutesLabel = new JLabel();
    final JLabel peopleLabel = new JLabel();
    final JLabel feeLabel = new JLabel();
    final JLabel foodLabel = new JLabel();
    final JLabel totalLabel = new JLabel();
    final DefaultTableModel orderModel = UIUtil.tableModel("메뉴", "수량", "금액", "주문 시각", "상태");
    TableUsageDTO usage;
    Thread thread;

    public KioskStatusPanel(KioskFrame kiosk) {
        super(new BorderLayout(12, 12));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 0));
        info.setBackground(GRID);
        addRow(info, "입장 시각", startLabel, false);
        addRow(info, "이용 시간", minutesLabel, false);
        addRow(info, "인원", peopleLabel, false);
        addRow(info, "이용 요금", feeLabel, false);
        addRow(info, "음식 금액", foodLabel, false);
        addRow(info, "예상 결제 금액", totalLabel, true);
        info.setBorder(BorderFactory.createLineBorder(GRID));

        JTable orderTable = UIUtil.table(orderModel);
        orderTable.setFont(new Font(Font.DIALOG, Font.PLAIN, 18));
        orderTable.setRowHeight(44);
        JScrollPane orderScroll = new JScrollPane(orderTable);
        orderScroll.setPreferredSize(new java.awt.Dimension(0, ROW_H * 6));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
        tabs.addTab("이용 정보", centered(info));
        tabs.addTab("주문 정보", centered(orderScroll));
        add(tabs, BorderLayout.CENTER);
    }

    static final java.awt.Color GRID = new java.awt.Color(0xC9D3CF);
    static final java.awt.Color HEAD = new java.awt.Color(0xE2E8EC);
    static final int ROW_H = 60;

    JPanel centered(java.awt.Component c) {
        JPanel p = new JPanel(new java.awt.GridBagLayout());
        java.awt.GridBagConstraints g = new java.awt.GridBagConstraints();
        g.gridx = 0;
        g.weightx = 0.15;
        p.add(javax.swing.Box.createHorizontalStrut(1), g);
        g.gridx = 1;
        g.weightx = 0.7;
        g.weighty = 1;
        g.fill = java.awt.GridBagConstraints.HORIZONTAL;
        p.add(c, g);
        g.gridx = 2;
        g.weightx = 0.15;
        g.weighty = 0;
        g.fill = java.awt.GridBagConstraints.NONE;
        p.add(javax.swing.Box.createHorizontalStrut(1), g);
        c.setMinimumSize(new java.awt.Dimension(0, c.getPreferredSize().height));
        c.setPreferredSize(new java.awt.Dimension(0, c.getPreferredSize().height));
        return p;
    }

    void addRow(JPanel p, String title, JLabel value, boolean total) {
        JLabel t = new JLabel(title);
        t.setOpaque(true);
        t.setBackground(HEAD);
        t.setFont(new Font(Font.DIALOG, total ? Font.BOLD : Font.PLAIN, 20));
        t.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        value.setOpaque(true);
        value.setBackground(total ? Color.LIGHT_GRAY : Color.WHITE);
        value.setFont(new Font(Font.DIALOG, Font.BOLD, total ? 26 : 20));
        value.setForeground(total ? Color.BLACK : Color.BLACK);
        value.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        JPanel row = new JPanel(new GridLayout(1, 2, 1, 0));
        row.setBackground(GRID);
        row.setPreferredSize(new java.awt.Dimension(0, ROW_H));
        row.add(t);
        row.add(value);
        JPanel line = new JPanel(new BorderLayout());
        line.setBackground(GRID);
        line.setBorder(BorderFactory.createEmptyBorder(0, 0, 1, 0));
        line.add(row);
        p.add(line);
    }

    // 30초마다 다시 계산하는 스레드
    @Override
    public void start(TableUsageDTO usage) {
        this.usage = usage;
        update();
        stop();
        thread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(30_000);
                } catch (InterruptedException e) {
                    return;
                }
                SwingUtilities.invokeLater(this::update);
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void stop() {
        if (thread != null) {
            thread.interrupt();
            thread = null;
        }
    }

    void update() {
        try {
            TableUsageDTO now = new TableUsageDAO().findById(usage.getUsageId());
            if (!"이용중".equals(now.getStatus())) {
                kiosk.showHome();
                return;
            }
            int minutes = TableUsageDAO.minutesUsed(now);
            int perPerson = FeeCalculator.perPerson(minutes);
            int fee = perPerson * now.getPeople();
            OrderDAO orderDAO = new OrderDAO();
            int food = orderDAO.totalByUsage(now.getUsageId());

            startLabel.setText(UIUtil.time(now.getStartTime()));
            minutesLabel.setText(UIUtil.minutes(minutes));
            peopleLabel.setText(now.getPeople() + "명");
            feeLabel.setText(UIUtil.won(perPerson) + " × " + now.getPeople() + "명 = " + UIUtil.won(fee));
            foodLabel.setText(UIUtil.won(food));
            totalLabel.setText(UIUtil.won(fee + food));

            orderModel.setRowCount(0);
            for (Object[] r : orderDAO.findLinesByUsage(now.getUsageId())) {
                orderModel.addRow(new Object[] {r[1], r[2], UIUtil.won((Integer) r[4]), UIUtil.time((LocalDateTime) r[7]),
                        r[6]});
            }
        } catch (SQLException e) {
            totalLabel.setText("불러오지 못함");
        }
    }
}
