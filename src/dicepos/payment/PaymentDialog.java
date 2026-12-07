package dicepos.payment;

import dicepos.common.FeeCalculator;
import dicepos.common.UIUtil;
import dicepos.member.MemberDAO;
import dicepos.member.MemberDTO;
import dicepos.order.OrderDAO;
import dicepos.order.OrderDetailDTO;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class PaymentDialog {
    final int usageId;
    final Consumer<Boolean> done;
    final List<PaymentDetailDTO> items = new ArrayList<>();
    int total;
    MemberDTO member;
    final Map<Integer, String> menuNames = new LinkedHashMap<>();

    int pointValue = 0;
    int cardValue = 0;
    int maxPoint = 0;
    boolean editingCard = true;
    boolean freshInput = true;
    final JLabel cardValueLabel = new JLabel();
    final JLabel pointValueLabel = new JLabel();
    final JLabel cashValueLabel = new JLabel();
    final JLabel earnValueLabel = new JLabel();
    final JLabel pointTitle = new JLabel();
    final JLabel checkLabel = new JLabel(" ");
    final JButton payButton = UIUtil.bigButton("결제하기", 24);
    final JPanel root = new JPanel(new BorderLayout(14, 14));

    public static boolean open(Component parent, int usageId) {
        boolean[] paid = {false};
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(parent), "결제", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel content = createPanel(parent, usageId, ok -> {
            paid[0] = ok;
            d.dispose();
        });
        if (content == null) return false;
        d.setContentPane(content);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return paid[0];
    }

    public static JPanel createPanel(Component parent, int usageId, Consumer<Boolean> done) {
        try {
            if (new PaymentDAO().isPaid(usageId)) {
                UIUtil.warn(parent, "이미 결제된 이용 건입니다.");
                return null;
            }
            return new PaymentDialog(usageId, done).root;
        } catch (SQLException e) {
            UIUtil.dbError(parent, e);
            return null;
        }
    }

    PaymentDialog(int usageId, Consumer<Boolean> done) throws SQLException {
        this.usageId = usageId;
        this.done = done;

        TableUsageDTO usage = new TableUsageDAO().findById(usageId);
        if (usage.getMemberId() != null) member = new MemberDAO().findById(usage.getMemberId());
        int minutes = TableUsageDAO.minutesUsed(usage);
        makeItems(usage, minutes);
        int fee = items.get(0).getSubtotal();

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 0));
        info.add(infoRow("이용 시간 · 인원", UIUtil.minutes(minutes) + " · " + usage.getPeople() + "명"));
        info.add(infoRow("이용료", UIUtil.won(items.get(0).getUnitPrice()) + " × " + usage.getPeople() + "명 = " + UIUtil.won(fee)));
        info.add(infoRow("음식 금액", UIUtil.won(total - fee)));
        info.add(infoRow("회원", member == null ? "비회원 (포인트 사용·적립 없음)"
                : member.getName() + " · " + member.getGrade() + " · 보유 " + String.format("%,dP", member.getPoint())));

        DefaultTableModel model = UIUtil.tableModel("구분", "항목", "수량", "단가", "소계");
        for (PaymentDetailDTO d : items) {
            String name = d.getMenuId() == null ? "이용료" : menuNames.get(d.getMenuId());
            model.addRow(new Object[] {d.getItemType(), name, d.getQty(), UIUtil.won(d.getUnitPrice()), UIUtil.won(d.getSubtotal())});
        }
        JScrollPane itemScroll = new JScrollPane(UIUtil.table(model));
        itemScroll.setPreferredSize(new Dimension(520, 220));

        JLabel totalLabel = new JLabel("받을 금액  " + UIUtil.won(total), SwingConstants.RIGHT);
        totalLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 30));
        totalLabel.setForeground(Color.BLACK);

        JPanel left = new JPanel(new BorderLayout(0, 14));
        left.add(info, BorderLayout.NORTH);
        left.add(itemScroll, BorderLayout.CENTER);
        left.add(totalLabel, BorderLayout.SOUTH);
        UIUtil.card(left, 14);

        maxPoint = member == null ? 0 : Math.min(member.getPoint(), total);
        cardValue = total;
        pointTitle.setText("포인트 (최대 " + String.format("%,d", maxPoint) + ")");
        JPanel amounts = new JPanel(new GridLayout(0, 1, 0, 0));
        amounts.add(amountRow(new JLabel("카드"), cardValueLabel));
        amounts.add(amountRow(pointTitle, pointValueLabel));
        amounts.add(amountRow(new JLabel("현금 (자동 계산)"), cashValueLabel));
        amounts.add(amountRow(new JLabel("이번 적립 포인트"), earnValueLabel));

        JToggleButton cardMode = new JToggleButton("카드 금액 입력", true);
        JToggleButton pointMode = new JToggleButton("포인트 입력");
        pointMode.setEnabled(member != null && maxPoint > 0);
        ButtonGroup group = new ButtonGroup();
        group.add(cardMode);
        group.add(pointMode);
        JButton allCard = new JButton("카드 전액");
        JButton allCash = new JButton("현금 전액");
        JPanel modes = new JPanel(new GridLayout(1, 4, 6, 0));
        for (javax.swing.AbstractButton b : new javax.swing.AbstractButton[] {cardMode, pointMode, allCard, allCash}) {
            b.setFont(new Font(Font.DIALOG, Font.BOLD, 15));
            b.setMargin(new Insets(10, 4, 10, 4));
            modes.add(b);
        }
        cardMode.addActionListener(e -> {
            editingCard = true;
            freshInput = true;
            recalc();
        });
        pointMode.addActionListener(e -> {
            editingCard = false;
            freshInput = true;
            recalc();
        });
        allCard.addActionListener(e -> {
            cardValue = total - pointValue;
            freshInput = true;
            recalc();
        });
        allCash.addActionListener(e -> {
            cardValue = 0;
            freshInput = true;
            recalc();
        });

        JPanel keypad = new JPanel(new GridLayout(4, 3, 6, 6));
        for (String k : new String[] {"7", "8", "9", "4", "5", "6", "1", "2", "3", "00", "0", "지움"}) {
            JButton b = new JButton(k);
            b.setFont(new Font(Font.DIALOG, Font.BOLD, 22));
            b.setPreferredSize(new Dimension(100, 58));
            if (k.equals("지움")) b.setBackground(new Color(0x6B7378));
            if (k.equals("지움")) b.setForeground(Color.WHITE);
            b.addActionListener(e -> press(k));
            keypad.add(b);
        }

        JPanel inputs = new JPanel(new BorderLayout(0, 10));
        inputs.add(modes, BorderLayout.NORTH);
        inputs.add(keypad, BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.add(amounts, BorderLayout.NORTH);
        right.add(inputs, BorderLayout.CENTER);
        UIUtil.card(right, 14);

        checkLabel.setForeground(Color.RED);
        checkLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        JButton cancel = UIUtil.bigButton("취소 (돌아가기)", 20);
        payButton.setPreferredSize(new Dimension(320, 70));
        cancel.setPreferredSize(new Dimension(200, 70));
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        buttons.add(checkLabel);
        buttons.add(cancel);
        buttons.add(payButton);

        JLabel title = new JLabel("결제");
        title.setFont(new Font(Font.DIALOG, Font.BOLD, 24));
        title.setForeground(Color.BLACK);
        JPanel body = new JPanel(new GridLayout(1, 2, 14, 0));
        body.add(left);
        body.add(right);
        root.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        root.add(title, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        payButton.addActionListener(e -> pay());
        cancel.addActionListener(e -> done.accept(false));
        recalc();
    }

    JPanel infoRow(String title, String value) {
        return amountRow(new JLabel(title), new JLabel(value));
    }

    JPanel amountRow(JLabel t, JLabel v) {
        t.setOpaque(true);
        t.setBackground(new Color(0xE2E8EC));
        t.setFont(new Font(Font.DIALOG, Font.PLAIN, 16));
        t.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        v.setOpaque(true);
        v.setFont(new Font(Font.DIALOG, Font.BOLD, 17));
        v.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        if (v.getBackground() == null || v.getBackground() instanceof javax.swing.plaf.UIResource) v.setBackground(Color.WHITE);
        JPanel row = new JPanel(new GridLayout(1, 2, 1, 0));
        row.setBackground(Color.LIGHT_GRAY);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
        row.setPreferredSize(new Dimension(0, 40));
        row.add(t);
        row.add(v);
        return row;
    }

    void press(String key) {
        int value = editingCard ? cardValue : pointValue;
        int max = editingCard ? total : maxPoint;
        if (freshInput && !key.equals("지움")) value = 0;
        freshInput = false;
        switch (key) {
            case "지움": value = 0; break;
            case "00": value = value * 100; break;
            default: value = value * 10 + Integer.parseInt(key);
        }
        if (value > max) value = max;
        if (editingCard) {
            cardValue = value;
        } else {
            pointValue = value;
            if (pointValue + cardValue > total) cardValue = total - pointValue;
        }
        recalc();
    }

    // 이용료 1줄 + 같은 메뉴끼리 합친 줄
    void makeItems(TableUsageDTO usage, int minutes) throws SQLException {
        int perPerson = FeeCalculator.perPerson(minutes);
        items.add(new PaymentDetailDTO(0, 0, "이용료", null, usage.getPeople(), perPerson, perPerson * usage.getPeople()));

        Map<String, int[]> merged = new LinkedHashMap<>();
        for (OrderDetailDTO d : new OrderDAO().findDetailsByUsage(usageId)) {
            String key = d.getMenuId() + "/" + d.getUnitPrice();
            int[] v = merged.get(key);
            if (v == null) merged.put(key, new int[] {d.getMenuId(), d.getQty(), d.getUnitPrice()});
            else v[1] += d.getQty();
            menuNames.put(d.getMenuId(), d.getMenuName());
        }
        for (int[] v : merged.values()) {
            items.add(new PaymentDetailDTO(0, 0, "메뉴", v[0], v[1], v[2], v[1] * v[2]));
        }
        total = 0;
        for (PaymentDetailDTO d : items) total += d.getSubtotal();
    }

    int point() { return pointValue; }
    int card() { return cardValue; }
    int cash() { return total - point() - card(); }

    int earnPoint() {
        if (member == null) return 0;
        return (card() + cash()) * PaymentDAO.earnRate(member.getGrade()) / 100;
    }

    void recalc() {
        cardValueLabel.setText(String.format("%,d", cardValue));
        pointValueLabel.setText(member == null ? "-" : String.format("%,d", pointValue));
        cardValueLabel.setBackground(editingCard ? new Color(0xDCEBFA) : Color.WHITE);
        pointValueLabel.setBackground(!editingCard ? new Color(0xDCEBFA) : Color.WHITE);
        cardValueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        pointValueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        int cash = cash();
        cashValueLabel.setText(UIUtil.won(Math.max(cash, 0)));
        if (cash < 0) {
            checkLabel.setText("포인트 + 카드가 총액보다 많습니다.");
            payButton.setEnabled(false);
        } else {
            checkLabel.setText(" ");
            payButton.setEnabled(true);
        }
        earnValueLabel.setText(member == null ? "0P (비회원)"
                : String.format("%,dP (%s %d%%)", earnPoint(), member.getGrade(), PaymentDAO.earnRate(member.getGrade())));
    }

    void pay() {
        if (point() + card() + cash() != total || cash() < 0) {
            UIUtil.warn(root, "결제 금액 합계가 총액과 다릅니다.");
            return;
        }
        Integer staffId = null;
        Integer memberId = member == null ? null : member.getMemberId();
        PaymentDTO p = new PaymentDTO(0, usageId, staffId, memberId, null, total, card(), cash(), point(), earnPoint());
        try {
            int payId = new PaymentDAO().pay(p, items, member == null ? 0 : member.getPoint());
            UIUtil.info(root, "결제를 마쳤습니다. (결제 번호 " + payId + ")\n총 " + UIUtil.won(total)
                    + "\n카드 " + UIUtil.won(card()) + " / 현금 " + UIUtil.won(cash()) + " / 포인트 " + String.format("%,dP", point())
                    + (member == null ? "" : "\n적립 " + String.format("%,dP", earnPoint())));
            done.accept(true);
        } catch (SQLException e) {
            UIUtil.warn(root, "결제하지 못했습니다. 아무것도 저장되지 않았습니다.\n" + e.getMessage());
        }
    }
}
