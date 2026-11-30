package dicepos.payment;

import dicepos.common.FeeCalculator;
import dicepos.common.Session;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.member.MemberDAO;
import dicepos.member.MemberDTO;
import dicepos.order.OrderDAO;
import dicepos.order.OrderDetailDTO;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

/**
 * 결제 팝업 (② 송하안). ⑤ 이용 종료가 연다.
 * POS처럼 [포인트]·[카드] 칸을 누르고 오른쪽 숫자 키패드로 금액을 넣는다. 현금은 자동 계산.
 */
public class PaymentDialog extends JDialog {
    private final int usageId;
    private final List<PaymentDetailDTO> items = new ArrayList<>();
    private int total;
    private MemberDTO member;   // 비회원이면 null
    private final Map<Integer, String> menuNames = new LinkedHashMap<>();   // 메뉴 번호 → 이름

    private int pointValue = 0;
    private int cardValue = 0;
    private int maxPoint = 0;
    private boolean editingCard = true;   // 키패드가 지금 카드 금액을 바꾸는지 (false면 포인트)
    private final JToggleButton pointBox = new JToggleButton();
    private final JToggleButton cardBox = new JToggleButton();
    private final JLabel cashLabel = new JLabel();
    private final JLabel earnLabel = new JLabel();
    private final JLabel checkLabel = new JLabel(" ");
    private final JButton payButton = Theme.primary(Theme.big("결제하기", 22f));
    private boolean paid = false;

    /** 결제 팝업을 열고, 결제가 끝나면 true */
    public static boolean open(Component parent, int usageId) {
        PaymentDialog d;
        try {
            if (new PaymentDAO().isPaid(usageId)) {
                UIUtil.warn(parent, "이미 결제된 이용 건입니다.");
                return false;
            }
            d = new PaymentDialog(parent, usageId);
        } catch (SQLException e) {
            UIUtil.dbError(parent, e);
            return false;
        }
        d.setVisible(true);
        return d.paid;
    }

    private PaymentDialog(Component parent, int usageId) throws SQLException {
        super(SwingUtilities.getWindowAncestor(parent), "결제", ModalityType.APPLICATION_MODAL);
        this.usageId = usageId;

        TableUsageDTO usage = new TableUsageDAO().findById(usageId);
        if (usage.getMemberId() != null) member = new MemberDAO().findById(usage.getMemberId());
        int minutes = TableUsageDAO.minutesUsed(usage);
        makeItems(usage, minutes);

        // ---------- 왼쪽: 이용 정보 + 결제 항목 + 총액 ----------
        JPanel info = new JPanel(new GridLayout(0, 2, 8, 6));
        info.setOpaque(false);
        info.add(muted("이용 시간"));
        info.add(bold(UIUtil.minutes(minutes) + " (" + usage.getPeople() + "명)"));
        info.add(muted("회원"));
        info.add(bold(member == null ? "비회원 (포인트 없음)"
                : member.getName() + " · " + member.getGrade() + " · " + String.format("%,dP", member.getPoint())));

        DefaultTableModel model = UIUtil.tableModel("구분", "항목", "수량", "단가", "소계");
        for (PaymentDetailDTO d : items) {
            String name = d.getMenuId() == null ? "이용료" : menuNames.get(d.getMenuId());
            model.addRow(new Object[] {d.getItemType(), name, d.getQty(), UIUtil.won(d.getUnitPrice()), UIUtil.won(d.getSubtotal())});
        }
        JScrollPane itemScroll = new JScrollPane(UIUtil.table(model));
        itemScroll.setPreferredSize(new Dimension(480, 230));

        JLabel totalTitle = new JLabel("총 결제 금액");
        totalTitle.setFont(Theme.font(Font.BOLD, 18f));
        JLabel totalLabel = new JLabel(UIUtil.won(total));
        totalLabel.setFont(Theme.font(Font.BOLD, 30f));
        totalLabel.setForeground(Theme.BRAND_DARK);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.add(totalTitle, BorderLayout.WEST);
        totalRow.add(totalLabel, BorderLayout.EAST);

        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.add(info, BorderLayout.NORTH);
        left.add(itemScroll, BorderLayout.CENTER);
        left.add(totalRow, BorderLayout.SOUTH);
        Theme.card(left, 14);

        // ---------- 오른쪽: 결제 수단 칸 + 키패드 ----------
        maxPoint = member == null ? 0 : Math.min(member.getPoint(), total);
        cardValue = total;   // 처음에는 전부 카드
        ButtonGroup group = new ButtonGroup();
        group.add(cardBox);
        group.add(pointBox);
        cardBox.setSelected(true);
        pointBox.setEnabled(member != null && maxPoint > 0);
        for (JToggleButton b : new JToggleButton[] {cardBox, pointBox}) {
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setPreferredSize(new Dimension(330, 58));
            b.setFont(Theme.font(Font.BOLD, 18f));
        }
        cardBox.addActionListener(e -> editingCard = true);
        pointBox.addActionListener(e -> editingCard = false);

        cashLabel.setFont(Theme.font(Font.BOLD, 18f));
        cashLabel.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        earnLabel.setForeground(Theme.MUTED);
        earnLabel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        JPanel fields = new JPanel(new GridLayout(4, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(cardBox);
        fields.add(pointBox);
        fields.add(cashLabel);
        fields.add(earnLabel);

        JButton allCard = new JButton("전액 카드");
        JButton allCash = new JButton("전액 현금");
        JPanel quick = new JPanel(new GridLayout(1, 2, 8, 0));
        quick.setOpaque(false);
        quick.add(allCard);
        quick.add(allCash);
        allCard.addActionListener(e -> {
            cardValue = total - pointValue;
            recalc();
        });
        allCash.addActionListener(e -> {
            cardValue = 0;
            recalc();
        });

        JPanel keypad = new JPanel(new GridLayout(4, 4, 6, 6));
        keypad.setOpaque(false);
        String[] keys = {"7", "8", "9", "←", "4", "5", "6", "C", "1", "2", "3", "000", "0", "00", "", ""};
        for (String k : keys) {
            if (k.isEmpty()) {
                keypad.add(new JLabel());
                continue;
            }
            JButton b = new JButton(k);
            b.setFont(Theme.font(Font.BOLD, 22f));
            b.setPreferredSize(new Dimension(76, 60));
            b.addActionListener(e -> press(k));
            keypad.add(b);
        }

        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.add(fields, BorderLayout.NORTH);
        right.add(keypad, BorderLayout.CENTER);
        right.add(quick, BorderLayout.SOUTH);
        Theme.card(right, 14);

        // ---------- 아래: 결제하기 / 취소 ----------
        checkLabel.setForeground(Theme.DANGER);
        checkLabel.setFont(Theme.font(Font.BOLD, 15f));
        JButton cancel = Theme.big("취소", 20f);
        payButton.setPreferredSize(new Dimension(260, 66));
        cancel.setPreferredSize(new Dimension(140, 66));
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        buttons.add(checkLabel);
        buttons.add(cancel);
        buttons.add(payButton);

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        root.add(left, BorderLayout.CENTER);
        root.add(right, BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        payButton.addActionListener(e -> pay());
        cancel.addActionListener(e -> dispose());
        recalc();
        pack();
        setLocationRelativeTo(parent);
    }

    private JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        return l;
    }

    private JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 16f));
        return l;
    }

    /** 키패드 한 번 누름: 지금 고른 칸(카드 또는 포인트)의 금액을 바꾼다 */
    private void press(String key) {
        int value = editingCard ? cardValue : pointValue;
        int max = editingCard ? total : maxPoint;
        switch (key) {
            case "C": value = 0; break;
            case "←": value = value / 10; break;
            case "00": value = value * 100; break;
            case "000": value = value * 1000; break;
            default: value = value * 10 + Integer.parseInt(key);
        }
        if (value > max) value = max;   // 넘치면 최대 금액까지만
        if (editingCard) {
            cardValue = value;
        } else {
            pointValue = value;
            if (pointValue + cardValue > total) cardValue = total - pointValue;   // 포인트를 쓰면 카드 금액을 줄인다
        }
        recalc();
    }

    /** 결제 항목 만들기: 이용료 1줄 + 같은 메뉴(같은 단가)끼리 합친 메뉴 줄 */
    private void makeItems(TableUsageDTO usage, int minutes) throws SQLException {
        int perPerson = FeeCalculator.perPerson(minutes);
        items.add(new PaymentDetailDTO(0, 0, "이용료", null, usage.getPeople(), perPerson, perPerson * usage.getPeople()));

        Map<String, int[]> merged = new LinkedHashMap<>();   // "메뉴번호/단가" → {메뉴번호, 수량, 단가}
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

    private int point() { return pointValue; }
    private int card() { return cardValue; }
    private int cash() { return total - point() - card(); }

    private int earnPoint() {
        if (member == null) return 0;
        return (card() + cash()) * PaymentDAO.earnRate(member.getGrade()) / 100;
    }

    private void recalc() {
        cardBox.setText("카드      " + UIUtil.won(cardValue));
        pointBox.setText(member == null ? "포인트   (비회원)"
                : "포인트   " + String.format("%,dP", pointValue) + "  (최대 " + String.format("%,d", maxPoint) + ")");
        int cash = cash();
        cashLabel.setText("현금      " + UIUtil.won(Math.max(cash, 0)) + "  (자동)");
        if (cash < 0) {
            checkLabel.setText("포인트 + 카드가 총액보다 많습니다.");
            payButton.setEnabled(false);
        } else {
            checkLabel.setText(" ");
            payButton.setEnabled(true);
        }
        earnLabel.setText(member == null ? "적립 0P (비회원)"
                : String.format("적립 %,dP (%s %d%%)", earnPoint(), member.getGrade(), PaymentDAO.earnRate(member.getGrade())));
    }

    private void pay() {
        if (point() + card() + cash() != total || cash() < 0) {
            UIUtil.warn(this, "결제 금액 합계가 총액과 다릅니다.");
            return;
        }
        Integer staffId = Session.getStaffId() == 0 ? null : Session.getStaffId();
        Integer memberId = member == null ? null : member.getMemberId();
        PaymentDTO p = new PaymentDTO(0, usageId, staffId, memberId, null, total, card(), cash(), point(), earnPoint());
        try {
            int payId = new PaymentDAO().pay(p, items, member == null ? 0 : member.getPoint());
            UIUtil.info(this, "결제를 마쳤습니다. (결제 번호 " + payId + ")\n총 " + UIUtil.won(total)
                    + "\n카드 " + UIUtil.won(card()) + " / 현금 " + UIUtil.won(cash()) + " / 포인트 " + String.format("%,dP", point())
                    + (member == null ? "" : "\n적립 " + String.format("%,dP", earnPoint())));
            paid = true;
            dispose();
        } catch (SQLException e) {
            UIUtil.warn(this, "결제하지 못했습니다. 아무것도 저장되지 않았습니다.\n" + e.getMessage());
        }
    }
}
