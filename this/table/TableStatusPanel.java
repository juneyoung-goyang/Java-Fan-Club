package dicepos.table;

import dicepos.common.FeeCalculator;
import dicepos.common.Refreshable;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.member.MemberDAO;
import dicepos.member.MemberDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * [직원] 테이블 현황 (⑤ 서윤채).
 * 왼쪽은 룸 카드, 오른쪽은 빈 공간이었다가 카드를 고르거나 버튼을 누르면 그 내용이 채워진다. (팝업 대신)
 */
public class TableStatusPanel extends JPanel implements Refreshable {
    private static final int COLUMNS = 4;   // 한 줄에 카드 4개

    private final JPanel grid = new JPanel();
    private final JPanel detail = new JPanel(new BorderLayout());   // 오른쪽 내용 칸
    private final JLabel detailTitle = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final JButton startButton = new JButton("이용 시작");
    private final JButton endButton = new JButton("이용 종료");
    private final JButton feeButton = new JButton("요금 계산");
    private final CafeTableDAO tableDAO = new CafeTableDAO();
    private final TableUsageDAO usageDAO = new TableUsageDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private TableCard selected;
    private int selectedNo = -1;   // 새로 고쳐도 같은 카드를 다시 고르기 위해 번호를 기억한다
    private String mode = "요약";   // 오른쪽 칸에 무엇을 보여 주는지: 요약 / 요금 / 종료

    public TableStatusPanel() {
        super(new BorderLayout(12, 10));

        JButton refreshButton = new JButton("새로 고침");
        timeLabel.setForeground(Theme.MUTED);
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        legend.add(chip("빈자리", TableCard.EMPTY));
        legend.add(chip("이용 중", TableCard.USING));
        legend.add(chip("사용불가", TableCard.OFF));
        JLabel auto = new JLabel("  1분마다 자동으로 새로 고칩니다.");
        auto.setForeground(Theme.MUTED);
        legend.add(auto);
        JPanel top = new JPanel(new BorderLayout());
        top.add(legend, BorderLayout.WEST);
        top.add(timeLabel, BorderLayout.EAST);

        JPanel gridHolder = new JPanel(new BorderLayout());   // 카드가 위쪽에 모이도록
        gridHolder.add(grid, BorderLayout.NORTH);
        gridHolder.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        JScrollPane gridScroll = new JScrollPane(gridHolder);
        gridScroll.setBorder(BorderFactory.createEmptyBorder());
        gridScroll.getVerticalScrollBar().setUnitIncrement(20);
        gridScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        // 오른쪽: 내용 칸 + 큰 버튼 4개
        detailTitle.setFont(Theme.font(Font.BOLD, 22f));
        detailTitle.setForeground(Theme.BRAND_DARK);
        detail.setOpaque(false);
        JPanel detailCard = new JPanel(new BorderLayout(0, 10));
        detailCard.add(detailTitle, BorderLayout.NORTH);
        detailCard.add(detail, BorderLayout.CENTER);
        Theme.card(detailCard, 16);

        Theme.primary(startButton);
        JPanel buttons = new JPanel(new GridLayout(2, 2, 10, 10));
        for (JButton b : new JButton[] {startButton, feeButton, endButton, refreshButton}) {
            b.setFont(Theme.font(Font.BOLD, 19f));
            b.setPreferredSize(new Dimension(170, 66));
            buttons.add(b);
        }

        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.setPreferredSize(new Dimension(390, 0));
        right.add(detailCard, BorderLayout.CENTER);
        right.add(buttons, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(gridScroll, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        startButton.addActionListener(e -> startUsage());
        endButton.addActionListener(e -> endUsage());
        feeButton.addActionListener(e -> showFee());
        refreshButton.addActionListener(e -> refresh());

        refresh();
        startRefreshThread();
    }

    private JLabel chip(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setOpaque(true);
        l.setBackground(color);
        l.setFont(Theme.font(Font.BOLD, 14f));
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true), BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        return l;
    }

    /** 1분마다 화면을 새로 고치는 스레드. 화면 바꾸기는 Swing 스레드에서 해야 하므로 invokeLater를 쓴다. */
    private void startRefreshThread() {
        Thread thread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60_000);
                } catch (InterruptedException e) {
                    return;
                }
                SwingUtilities.invokeLater(this::refresh);
            }
        });
        thread.setDaemon(true);   // 프로그램을 끄면 같이 끝난다
        thread.start();
    }

    @Override
    public void refresh() {
        List<CafeTableDTO> tables;
        Map<Integer, TableUsageDTO> usingMap = new HashMap<>();
        try {
            tables = tableDAO.findAll();
            for (TableUsageDTO u : usageDAO.findActive()) usingMap.put(u.getTableNo(), u);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
            return;
        }

        grid.removeAll();
        int rows = (tables.size() + COLUMNS - 1) / COLUMNS;   // 테이블 수에 맞춰 행 수 계산
        grid.setLayout(new GridLayout(Math.max(rows, 1), COLUMNS, 12, 12));
        TableCard before = selected;
        selected = null;
        for (CafeTableDTO t : tables) {
            TableUsageDTO usage = usingMap.get(t.getTableNo());
            TableCard card = makeCard(t, usage);
            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    select(card);
                }
            });
            grid.add(card);
            if (t.getTableNo() == selectedNo) {
                selected = card;
                card.setSelected(true);
            }
        }
        grid.revalidate();
        grid.repaint();
        timeLabel.setText("마지막 갱신 " + java.time.LocalTime.now().withNano(0));
        // 이용 상태가 바뀌었으면(결제 완료 등) 오른쪽 칸을 요약으로 되돌린다
        boolean changed = before == null || selected == null || (before.getUsage() == null) != (selected.getUsage() == null);
        if (changed || mode.equals("요약")) showSummary();
        updateButtons();
    }

    private TableCard makeCard(CafeTableDTO t, TableUsageDTO usage) {
        if (usage == null) return new TableCard(t, null, null, 0, 0);
        String memberName = memberName(usage);
        int minutes = TableUsageDAO.minutesUsed(usage);
        int fee = 0;
        try {
            fee = FeeCalculator.total(minutes, usage.getPeople());
        } catch (SQLException e) {
            // 카드 하나 그리기 실패로 전체를 멈추지 않는다. 요금은 0으로 보인다.
        }
        return new TableCard(t, usage, memberName, minutes, fee);
    }

    private String memberName(TableUsageDTO usage) {
        if (usage.getMemberId() == null) return null;
        try {
            MemberDTO m = memberDAO.findById(usage.getMemberId());
            return m == null ? null : m.getName();
        } catch (SQLException e) {
            return null;
        }
    }

    private void select(TableCard card) {
        if (!card.getTable().isActive()) {
            UIUtil.warn(this, card.getTable().getTableName() + "은(는) 사용불가 룸입니다.");
            return;
        }
        if (selected != null) selected.setSelected(false);
        selected = card;
        selectedNo = card.getTable().getTableNo();
        card.setSelected(true);
        showSummary();
        updateButtons();
    }

    private void updateButtons() {
        boolean using = selected != null && selected.getUsage() != null;
        startButton.setEnabled(selected != null && !using);
        endButton.setEnabled(using);
        feeButton.setEnabled(using);
        if (selected == null) selectedNo = -1;
    }

    // ---------- 오른쪽 칸 ----------

    /** 오른쪽 칸 내용을 바꾼다 */
    private void showDetail(String title, JComponent body) {
        detailTitle.setText(title);
        detail.removeAll();
        if (body != null) detail.add(body, BorderLayout.NORTH);
        detail.revalidate();
        detail.repaint();
    }

    /** 카드를 고르면: 룸 요약 */
    private void showSummary() {
        mode = "요약";
        if (selected == null) {
            JLabel hint = new JLabel("<html><center>왼쪽에서 룸 카드를 누르면<br>여기에 내용이 나옵니다.</center></html>", SwingConstants.CENTER);
            hint.setFont(Theme.font(Font.PLAIN, 17f));
            hint.setForeground(Theme.MUTED);
            hint.setBorder(BorderFactory.createEmptyBorder(60, 0, 0, 0));
            showDetail("룸을 고르세요", hint);
            return;
        }
        CafeTableDTO t = selected.getTable();
        TableUsageDTO u = selected.getUsage();
        if (u == null) {
            showDetail(t.getTableName() + " · 빈자리", rows(
                    "정원", t.getCapacity() + "명",
                    "상태", "빈자리",
                    "", "[이용 시작]으로 입장을 등록하세요."));
            return;
        }
        String member = memberName(u);
        int minutes = TableUsageDAO.minutesUsed(u);
        showDetail(t.getTableName() + " · 이용 중", rows(
                "인원", u.getPeople() + "명",
                "회원", member == null ? "비회원" : member,
                "입장", UIUtil.time(u.getStartTime()),
                "이용 시간", UIUtil.minutes(minutes)));
    }

    /** "제목", "값" 을 번갈아 받아 두 칸짜리 표로 만든다 */
    private JPanel rows(String... pairs) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 12));
        p.setOpaque(false);
        for (int i = 0; i < pairs.length; i += 2) {
            JLabel k = new JLabel(pairs[i]);
            k.setFont(Theme.font(Font.PLAIN, 17f));
            k.setForeground(Theme.MUTED);
            JLabel v = new JLabel(pairs[i + 1]);
            v.setFont(Theme.font(Font.BOLD, 17f));
            p.add(k);
            p.add(v);
        }
        return p;
    }

    private void startUsage() {
        if (selected == null) return;
        if (StartUsageDialog.open(this, selected.getTable())) refresh();
    }

    /** [이용 종료]: 이용 시간·요금·결제할 금액을 오른쪽 칸에 보여 준다. [결제하기]도 그 안에 있다. */
    private void endUsage() {
        if (selected == null || selected.getUsage() == null) return;
        try {
            JPanel body = EndUsageDialog.createContent(this, selected.getTable(), selected.getUsage().getUsageId(), this::refresh);
            mode = "종료";
            showDetail(selected.getTable().getTableName() + " · 이용 종료", body);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
    }

    /** [요금 계산]: 지금까지의 요금만 오른쪽 칸에 보여 준다. DB는 바꾸지 않는다. */
    private void showFee() {
        TableUsageDTO u = selected.getUsage();
        int minutes = TableUsageDAO.minutesUsed(u);
        try {
            int perPerson = FeeCalculator.perPerson(minutes);
            mode = "요금";
            showDetail(selected.getTable().getTableName() + " · 지금까지 요금", rows(
                    "이용 시간", UIUtil.minutes(minutes),
                    "1인 요금", UIUtil.won(perPerson),
                    "인원", u.getPeople() + "명",
                    "이용료", UIUtil.won(perPerson * u.getPeople())));
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
    }
}
