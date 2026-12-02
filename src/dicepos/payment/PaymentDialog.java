package dicepos.payment;

import dicepos.common.FeeCalculator;
import dicepos.common.Theme;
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

/**
 * 결제 화면 (② 송하안). ⑤ 이용 종료의 [결제하기]가 연다.
 * createPanel()은 테이블 현황 화면 전체를 덮는 결제 화면을 만들고, open()은 같은 내용을 팝업으로 띄운다.
 * [카드 금액 입력]·[포인트 입력]을 고르고 숫자 키패드로 금액을 넣는다. 현금은 자동 계산.
 */
public class PaymentDialog {
    private final int usageId;
    private final Consumer<Boolean> done;   // 결제가 끝나면 true, 취소하면 false
    private final List<PaymentDetailDTO> items = new ArrayList<>();
    private int total;
    private MemberDTO member;   // 비회원이면 null
    private final Map<Integer, String> menuNames = new LinkedHashMap<>();   // 메뉴 번호 → 이름

    private int pointValue = 0;
    private int cardValue = 0;
    private int maxPoint = 0;
    private boolean editingCard = true;   // 키패드가 지금 카드 금액을 바꾸는지 (false면 포인트)
    private boolean freshInput = true;    // 다음 숫자를 누르면 새로 입력 (POS처럼 기존 금액을 지우고 시작)
    private final JLabel cardValueLabel = new JLabel();
    private final JLabel pointValueLabel = new JLabel();
    private final JLabel cashValueLabel = new JLabel();
    private final JLabel earnValueLabel = new JLabel();
    private final JLabel pointTitle = new JLabel();
    private final JLabel checkLabel = new JLabel(" ");
    private final JButton payButton = Theme.primary(Theme.big("결제하기", 24f));
    private final JPanel root = new JPanel(new BorderLayout(14, 14));

    /** 팝업으로 결제하고, 결제가 끝나면 true */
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

    /** 화면을 덮는 결제 화면. 이미 결제됐거나 DB 오류면 안내하고 null */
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

    private PaymentDialog(int usageId, Consumer<Boolean> done) throws SQLException {
        this.usageId = usageId;
        this.done = done;

        TableUsageDTO usage = new TableUsageDAO().findById(usageId);
        if (usage.getMemberId() != null) member = new MemberDAO().findById(usage.getMemberId());
        int minutes = TableUsageDAO.minutesUsed(usage);
        makeItems(usage, minutes);
        int fee = items.get(0).getSubtotal();

        // ---------- 왼쪽: 이용 정보 + 결제 항목 + 받을 금액 ----------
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
        totalLabel.setFont(Theme.font(Font.BOLD, 30f));
        totalLabel.setForeground(Theme.BRAND_DARK);

        JPanel left = new JPanel(new BorderLayout(0, 14));
        left.add(info, BorderLayout.NORTH);
        left.add(itemScroll, BorderLayout.CENTER);
        left.add(totalLabel, BorderLayout.SOUTH);
        Theme.card(left, 14);

        // ---------- 오른쪽: 결제 수단 표 + 입력 버튼 + 키패드 ----------
        maxPoint = member == null ? 0 : Math.min(member.getPoint(), total);
        cardValue = total;   // 처음에는 전부 카드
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
            b.setFont(Theme.font(Font.BOLD, 15f));
            Theme.compact(b, 10, 4);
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
            b.setFont(Theme.font(Font.BOLD, 22f));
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
        Theme.card(right, 14);

        // ---------- 아래: 취소 / 결제하기 ----------
        checkLabel.setForeground(Theme.DANGER);
        checkLabel.setFont(Theme.font(Font.BOLD, 16f));
        JButton cancel = Theme.big("취소 (돌아가기)", 20f);
        payButton.setPreferredSize(new Dimension(320, 70));
        cancel.setPreferredSize(new Dimension(200, 70));
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        buttons.add(checkLabel);
        buttons.add(cancel);
        buttons.add(payButton);

        JLabel title = new JLabel("결제");
        title.setFont(Theme.font(Font.BOLD, 24f));
        title.setForeground(Theme.BRAND_DARK);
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

    /** 이용 정보 한 줄: 회색 제목 칸 | 흰색 값 칸 */
    private JPanel infoRow(String title, String value) {
        return amountRow(new JLabel(title), new JLabel(value));
    }

    private JPanel amountRow(JLabel t, JLabel v) {
        t.setOpaque(true);
        t.setBackground(new Color(0xE2E8EC));
        t.setFont(Theme.font(Font.PLAIN, 16f));
        t.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        v.setOpaque(true);
        v.setFont(Theme.font(Font.BOLD, 17f));
        v.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        if (v.getBackground() == null || v.getBackground() instanceof javax.swing.plaf.UIResource) v.setBackground(Theme.SURFACE);
        JPanel row = new JPanel(new GridLayout(1, 2, 1, 0));
        row.setBackground(Theme.LINE);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
        row.setPreferredSize(new Dimension(0, 40));
        row.add(t);
        row.add(v);
        return row;
    }

    /** 키패드 한 번 누름: 지금 고른 칸(카드 또는 포인트)의 금액을 바꾼다 */
    private void press(String key) {
        int value = editingCard ? cardValue : pointValue;
        int max = editingCard ? total : maxPoint;
        if (freshInput && !key.equals("지움")) value = 0;   // 칸을 고른 뒤 처음 누르는 숫자는 새로 입력
        freshInput = false;
        switch (key) {
            case "지움": value = 0; break;
            case "00": value = value * 100; break;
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
        cardValueLabel.setText(String.format("%,d", cardValue));
        pointValueLabel.setText(member == null ? "-" : String.format("%,d", pointValue));
        // 지금 키패드로 바꾸는 칸은 하늘색
        cardValueLabel.setBackground(editingCard ? new Color(0xDCEBFA) : Theme.SURFACE);
        pointValueLabel.setBackground(!editingCard ? new Color(0xDCEBFA) : Theme.SURFACE);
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

    private void pay() {
        if (point() + card() + cash() != total || cash() < 0) {
            UIUtil.warn(root, "결제 금액 합계가 총액과 다릅니다.");
            return;
        }
        Integer staffId = null;   // 처리 직원은 기록하지 않는다 (2차 회의)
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
