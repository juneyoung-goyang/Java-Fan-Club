package dicepos.table;

import dicepos.common.FeeCalculator;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.game.GameRentalDAO;
import dicepos.order.OrderDAO;
import dicepos.payment.PaymentDialog;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * 이용 종료: 이용 시간과 요금을 보여 주고 ② 결제 팝업을 연다. (⑤ 서윤채)
 * 테이블 현황은 createContent()로 만든 내용을 오른쪽 칸에 넣는다. open()은 따로 팝업으로 띄울 때 쓴다.
 */
public class EndUsageDialog extends JDialog {

    public static void open(Component parent, CafeTableDTO table, int usageId) {
        EndUsageDialog d;
        try {
            d = new EndUsageDialog(parent, table, usageId);
        } catch (SQLException e) {
            UIUtil.dbError(parent, e);
            return;
        }
        d.setVisible(true);
    }

    private EndUsageDialog(Component parent, CafeTableDTO table, int usageId) throws SQLException {
        super(SwingUtilities.getWindowAncestor(parent), "이용 종료 — " + table.getTableName(), ModalityType.APPLICATION_MODAL);
        JButton close = new JButton("닫기");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(close);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        root.add(createContent(parent, table, usageId, () -> {
            if (PaymentDialog.open(this, usageId)) dispose();   // 팝업으로 쓸 때는 결제도 팝업
        }), BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        close.addActionListener(e -> dispose());
        pack();
        setLocationRelativeTo(parent);
    }

    /** 이용 시간·요금표와 [결제하기] 버튼. [결제하기]를 누르면 onPay를 부른다 (테이블 현황은 결제 화면으로 덮는다). */
    public static JPanel createContent(Component parent, CafeTableDTO table, int usageId, Runnable onPay) throws SQLException {
        TableUsageDTO u = new TableUsageDAO().findById(usageId);
        int minutes = TableUsageDAO.minutesUsed(u);
        int perPerson = FeeCalculator.perPerson(minutes);
        int fee = perPerson * u.getPeople();
        int food = new OrderDAO().totalByUsage(usageId);
        List<String> renting = new GameRentalDAO().rentingGames(usageId);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 12));
        form.setOpaque(false);
        addRow(form, "입장 시각", UIUtil.dateTime(u.getStartTime()));
        addRow(form, "이용 시간", UIUtil.minutes(minutes));
        addRow(form, "인원", u.getPeople() + "명");
        addRow(form, "이용료", UIUtil.won(perPerson) + " × " + u.getPeople());
        addRow(form, "", "= " + UIUtil.won(fee));
        addRow(form, "음식 금액", UIUtil.won(food));

        JLabel totalTitle = new JLabel("결제할 금액");
        totalTitle.setFont(Theme.font(Font.BOLD, 18f));
        JLabel totalLabel = new JLabel(UIUtil.won(fee + food));
        totalLabel.setFont(Theme.font(Font.BOLD, 28f));
        totalLabel.setForeground(Theme.BRAND_DARK);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, Theme.LINE), BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        totalRow.add(totalTitle, BorderLayout.WEST);
        totalRow.add(totalLabel, BorderLayout.EAST);

        JLabel warn = new JLabel(" ");
        warn.setForeground(Theme.DANGER);
        warn.setFont(Theme.font(Font.BOLD, 15f));
        JButton payButton = Theme.primary(Theme.big("결제하기", 22f));
        payButton.setPreferredSize(new Dimension(300, 70));
        if (!renting.isEmpty()) {
            warn.setText("<html>반납하지 않은 게임: " + String.join(", ", renting) + "<br>먼저 게임 대여·예약에서 반납하세요.</html>");
            payButton.setEnabled(false);
        }
        payButton.addActionListener(e -> onPay.run());

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(warn, BorderLayout.NORTH);
        south.add(payButton, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setOpaque(false);
        root.add(form, BorderLayout.NORTH);
        root.add(totalRow, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        return root;
    }

    private static void addRow(JPanel p, String title, String value) {
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.PLAIN, 17f));
        t.setForeground(Theme.MUTED);
        JLabel v = new JLabel(value);
        v.setFont(Theme.font(Font.BOLD, 17f));
        p.add(t);
        p.add(v);
    }
}
