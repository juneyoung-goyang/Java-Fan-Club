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
    private final JLabel updatedLabel = new JLabel(" ");
    private final DefaultTableModel orderModel = UIUtil.tableModel("메뉴", "수량", "금액", "주문 시각", "상태");
    private TableUsageDTO usage;
    private Thread thread;

    public KioskStatusPanel(KioskFrame kiosk) {
        super(new BorderLayout(12, 12));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // 이용 정보: 한 줄씩 음영을 넣은 작은 표. 마지막 줄(예상 결제 금액)은 강조
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 0));
        info.setOpaque(false);
        addRow(info, "입장 시각", startLabel, 0);
        addRow(info, "이용 시간", minutesLabel, 1);
        addRow(info, "인원", peopleLabel, 2);
        addRow(info, "이용 요금", feeLabel, 3);
        addRow(info, "음식 금액", foodLabel, 4);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setBackground(Theme.BRAND_SOFT);
        totalRow.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JLabel totalTitle = new JLabel("예상 결제 금액");
        totalTitle.setFont(Theme.font(Font.BOLD, 20f));
        totalLabel.setFont(Theme.font(Font.BOLD, 28f));
        totalLabel.setForeground(Theme.BRAND_DARK);
        totalRow.add(totalTitle, BorderLayout.WEST);
        totalRow.add(totalLabel, BorderLayout.EAST);
        JPanel infoBox = new JPanel(new BorderLayout());
        infoBox.add(info, BorderLayout.NORTH);
        infoBox.add(totalRow, BorderLayout.SOUTH);
        Theme.card(infoBox, 0);
        JPanel infoHolder = new JPanel(new java.awt.GridBagLayout());   // 가운데에 작게 모은다
        infoHolder.add(infoBox);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(Font.BOLD, 18f));
        tabs.addTab("이용 정보", infoHolder);
        tabs.addTab("주문 정보", new JScrollPane(UIUtil.table(orderModel)));

        updatedLabel.setForeground(Theme.MUTED);
        add(tabs, BorderLayout.CENTER);
        add(updatedLabel, BorderLayout.SOUTH);
    }

    /** 이용 정보 한 줄 (짝수 줄은 흰색, 홀수 줄은 옅은 음영) */
    private void addRow(JPanel p, String title, JLabel value, int index) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(index % 2 == 0 ? Theme.SURFACE : Theme.STRIPE);
        row.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        row.setPreferredSize(new java.awt.Dimension(620, 48));
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.PLAIN, 18f));
        t.setForeground(Theme.MUTED);
        value.setFont(Theme.font(Font.BOLD, 18f));
        row.add(t, BorderLayout.WEST);
        row.add(value, BorderLayout.EAST);
        p.add(row);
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
                        "접수".equals(r[6]) ? "준비 중" : "확인됨"});
            }
            updatedLabel.setText("30초마다 다시 계산합니다. (마지막 " + java.time.LocalTime.now().withNano(0) + ")");
        } catch (SQLException e) {
            updatedLabel.setText("요금을 불러오지 못했습니다: " + e.getMessage());
        }
    }
}
