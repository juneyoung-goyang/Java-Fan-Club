package dicepos.order;

import dicepos.common.FeeCalculator;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.main.KioskFrame;
import dicepos.main.KioskScreen;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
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

/** [키오스크] 이용 현황: 이용 시간, 이용 요금, 주문 내역, 예상 요금. 30초마다 다시 계산한다. (⑥ 김하진) */
public class KioskStatusPanel extends JPanel implements KioskScreen {
    private final KioskFrame kiosk;
    private final JLabel startLabel = new JLabel();
    private final JLabel minutesLabel = new JLabel();
    private final JLabel peopleLabel = new JLabel();
    private final JLabel feeLabel = new JLabel();
    private final JLabel foodLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();
    private final DefaultTableModel orderModel = UIUtil.tableModel("메뉴", "수량", "금액", "주문 시각", "상태");
    private TableUsageDTO usage;
    private Thread thread;

    public KioskStatusPanel(KioskFrame kiosk) {
        super(new BorderLayout(12, 12));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // 이용 정보: 왼쪽 제목 칸은 회색, 오른쪽 값 칸은 흰색인 표 (레퍼런스처럼). 마지막 줄은 강조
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
        orderTable.setFont(Theme.font(Font.PLAIN, 18f));
        orderTable.setRowHeight(44);
        JScrollPane orderScroll = new JScrollPane(orderTable);
        orderScroll.setPreferredSize(new java.awt.Dimension(0, ROW_H * 6));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(Font.BOLD, 18f));
        tabs.addTab("이용 정보", centered(info));        // 두 탭 모두 같은 크기 (여백:표 = 3:7)
        tabs.addTab("주문 정보", centered(orderScroll));
        add(tabs, BorderLayout.CENTER);
    }

    private static final java.awt.Color GRID = new java.awt.Color(0xC9D3CF);
    private static final java.awt.Color HEAD = new java.awt.Color(0xE2E8EC);
    private static final int ROW_H = 60;

    /** 표가 탭 너비의 70%를 쓰고 양옆 여백이 15%씩 되도록 가운데에 놓는다 */
    private JPanel centered(java.awt.Component c) {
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
        // GridBag은 남는 너비를 weightx 비율로 나눈다. 세 칸의 기본 너비를 0으로 맞춰 3:7 비율이 되게 한다
        c.setMinimumSize(new java.awt.Dimension(0, c.getPreferredSize().height));
        c.setPreferredSize(new java.awt.Dimension(0, c.getPreferredSize().height));
        return p;
    }

    /** 이용 정보 한 줄: 회색 제목 칸 | 흰색 값 칸 */
    private void addRow(JPanel p, String title, JLabel value, boolean total) {
        JLabel t = new JLabel(title);
        t.setOpaque(true);
        t.setBackground(HEAD);
        t.setFont(Theme.font(total ? Font.BOLD : Font.PLAIN, 20f));
        t.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        value.setOpaque(true);
        value.setBackground(total ? Theme.BRAND_SOFT : Theme.SURFACE);
        value.setFont(Theme.font(Font.BOLD, total ? 26f : 20f));
        value.setForeground(total ? Theme.BRAND_DARK : Theme.TEXT);
        value.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        JPanel row = new JPanel(new GridLayout(1, 2, 1, 0));
        row.setBackground(GRID);   // 칸 사이 1px 선
        row.setPreferredSize(new java.awt.Dimension(0, ROW_H));
        row.add(t);
        row.add(value);
        JPanel line = new JPanel(new BorderLayout());
        line.setBackground(GRID);
        line.setBorder(BorderFactory.createEmptyBorder(0, 0, 1, 0));
        line.add(row);
        p.add(line);
    }

    /** 화면을 열면 바로 계산하고, 30초마다 다시 계산하는 스레드를 시작한다 */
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
                    return;   // stop()이 부르면 끝난다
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

    private void update() {
        try {
            TableUsageDTO now = new TableUsageDAO().findById(usage.getUsageId());
            if (!"이용중".equals(now.getStatus())) {   // 그새 결제가 끝났으면 처음 화면으로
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
