package dicepos.order;

import dicepos.common.Refreshable;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.menu.MenuDAO;
import dicepos.menu.MenuDTO;
import dicepos.table.CafeTableDAO;
import dicepos.table.CafeTableDTO;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * [직원] 손님 주문받기 (⑥ 김하진). OKPOS 후불 주문 방식.
 * 가운데는 메뉴 버튼(넓게), 오른쪽 위는 주문 내역(주문 번호별로 묶음), 오른쪽 아래는 주문할 메뉴와 큰 [주문] 버튼.
 */
public class OrderPanel extends JPanel implements Refreshable {
    private final JComboBox<UsageItem> usageCombo = new JComboBox<>();
    private final DefaultTableModel historyModel = UIUtil.tableModel("주문번호", "메뉴", "수량", "단가", "금액", "경로", "상태", "시각");
    private final JTable historyTable = UIUtil.table(historyModel);
    private final JLabel historyTotal = new JLabel("합계 0원");
    private final JPanel menuButtons = new JPanel(new GridLayout(0, 3, 10, 10));
    private static final int CELL_HEIGHT = 96, GAP = 10;   // 메뉴 버튼 한 개 높이, 사이 간격
    private int pageSize = 9;   // 한 페이지 메뉴 수: 화면 높이에 들어가는 줄 수 × 3 (창 크기가 바뀌면 다시 계산)
    private final JButton prevButton = new JButton("< 이전");
    private final JButton nextButton = new JButton("다음 >");
    private final JLabel pageLabel = new JLabel(" ", SwingConstants.CENTER);
    private int page = 0;
    private final DefaultListModel<CartItem> pendingModel = new DefaultListModel<>();
    private final DefaultTableModel pendingTableModel = UIUtil.tableModel("번호", "메뉴명", "단가", "수량", "금액");
    private final JTable pendingTable = UIUtil.table(pendingTableModel);
    private final JLabel pendingQty = new JLabel("0");
    private final JLabel pendingTotal = new JLabel("0");
    // 전체 주문 내역 화면 (오늘 모든 룸의 주문, 조리중이 위로)
    private final CardLayout views = new CardLayout();
    private final JPanel viewHolder = new JPanel(views);
    private final DefaultTableModel allModel = UIUtil.tableModel("주문번호", "룸", "메뉴", "금액", "경로", "상태", "주문 시각");
    private final JTable allTable = UIUtil.table(allModel);
    private List<Object[]> allRows = new ArrayList<>();
    private boolean showingAll = false;
    private final OrderDAO dao = new OrderDAO();
    private List<Object[]> historyRows = new ArrayList<>();
    private String category = "음료";
    private boolean loading = false;

    /** 모든 메뉴 버튼이 같이 쓰는 리스너 하나: 누른 메뉴를 주문 대기 목록에 담는다 */
    private final Map<JButton, MenuDTO> buttonMenu = new HashMap<>();
    private final ActionListener menuListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            addPending(buttonMenu.get((JButton) e.getSource()));
        }
    };

    /** 콤보박스 한 칸: 이용 건 번호 + "Room 19 (2명)" */
    private static class UsageItem {
        final int usageId;
        final String text;

        UsageItem(int usageId, String text) {
            this.usageId = usageId;
            this.text = text;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    public OrderPanel() {
        super(new BorderLayout(12, 10));

        // 위: 테이블 선택
        JButton reloadButton = new JButton("새로 고침");
        JLabel tableTitle = new JLabel("이용 중인 테이블");
        tableTitle.setFont(Theme.font(Font.BOLD, 17f));
        usageCombo.setFont(Theme.font(Font.BOLD, 18f));
        usageCombo.setPreferredSize(new Dimension(220, 46));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.add(tableTitle);
        top.add(usageCombo);
        top.add(reloadButton);

        // 가운데(넓게): 분류 버튼 + 메뉴 버튼
        JPanel categoryRow = new JPanel(new GridLayout(1, 3, 8, 0));
        categoryRow.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (String c : new String[] {"음료", "간식", "식사"}) {
            JToggleButton b = new JToggleButton(c, c.equals(category));
            b.setFont(Theme.font(Font.BOLD, 19f));
            b.setPreferredSize(new Dimension(120, 56));
            b.addActionListener(e -> {
                category = c;
                page = 0;   // 분류를 바꾸면 첫 페이지부터
                loadMenuButtons();
            });
            group.add(b);
            categoryRow.add(b);
        }
        menuButtons.setOpaque(false);
        JPanel menuHolder = new JPanel(new BorderLayout());
        menuHolder.setOpaque(false);
        menuHolder.add(menuButtons, BorderLayout.NORTH);
        // 메뉴 칸 높이에 들어가는 만큼 줄 수를 정해서 한 페이지를 꽉 채운다
        menuHolder.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int rows = Math.max(1, (menuHolder.getHeight() + GAP) / (CELL_HEIGHT + GAP));
                if (rows * 3 != pageSize) {
                    pageSize = rows * 3;
                    loadMenuButtons();
                }
            }
        });
        // 메뉴가 많으면 페이지로 나눠 [< 이전] [다음 >]으로 넘긴다
        pageLabel.setFont(Theme.font(Font.BOLD, 17f));
        pageLabel.setPreferredSize(new Dimension(80, 46));
        prevButton.setPreferredSize(new Dimension(130, 50));
        nextButton.setPreferredSize(new Dimension(130, 50));
        prevButton.addActionListener(e -> showPage(page - 1));
        nextButton.addActionListener(e -> showPage(page + 1));
        JPanel pager = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        pager.setOpaque(false);
        pager.add(prevButton);
        pager.add(pageLabel);
        pager.add(nextButton);
        JPanel menuArea = new JPanel(new BorderLayout(0, 10));
        menuArea.add(categoryRow, BorderLayout.NORTH);
        menuArea.add(menuHolder, BorderLayout.CENTER);
        menuArea.add(pager, BorderLayout.SOUTH);
        Theme.card(menuArea, 12);

        // 오른쪽 위: 주문 내역 (주문 번호별로 묶어서 보여 준다)
        JButton plusButton = new JButton("+");
        JButton minusButton = new JButton("-");
        JButton cancelAllButton = Theme.danger(new JButton("전체 취소"));
        plusButton.setFont(Theme.font(Font.BOLD, 20f));
        minusButton.setFont(Theme.font(Font.BOLD, 20f));
        historyTotal.setFont(Theme.font(Font.BOLD, 18f));
        JPanel historyButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        historyButtons.setOpaque(false);
        historyButtons.add(plusButton);
        historyButtons.add(minusButton);
        historyButtons.add(cancelAllButton);
        JPanel historySouth = new JPanel(new BorderLayout());
        historySouth.setOpaque(false);
        historySouth.add(historyButtons, BorderLayout.WEST);
        historySouth.add(historyTotal, BorderLayout.EAST);
        historyTable.setDefaultRenderer(Object.class, new OrderGroupRenderer());
        historyTable.setFont(Theme.font(Font.PLAIN, 14f));
        int[] widths = {72, 92, 36, 64, 66, 62, 66, 46};
        for (int i = 0; i < widths.length; i++) historyTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JButton allButton = Theme.big("전체 주문 내역", 16f);
        JPanel historyHead = new JPanel(new BorderLayout());
        historyHead.setOpaque(false);
        historyHead.add(cardTitle("주문 내역"), BorderLayout.WEST);
        historyHead.add(allButton, BorderLayout.EAST);
        JPanel history = new JPanel(new BorderLayout(0, 8));
        history.add(historyHead, BorderLayout.NORTH);
        history.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        history.add(historySouth, BorderLayout.SOUTH);
        Theme.card(history, 12);

        // 오른쪽 아래: 주문할 메뉴 ([빼기]·[비우기]는 위, [주문]은 맨 아래 크게)
        JButton orderButton = Theme.primary(Theme.big("주문", 22f));
        orderButton.setPreferredSize(new Dimension(200, 64));
        JButton removeButton = new JButton("빼기");
        JButton clearButton = new JButton("비우기");
        JPanel pendingHead = new JPanel(new BorderLayout());
        pendingHead.setOpaque(false);
        pendingHead.add(cardTitle("주문할 메뉴"), BorderLayout.WEST);
        JPanel pendingTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pendingTools.setOpaque(false);
        pendingTools.add(removeButton);
        pendingTools.add(clearButton);
        pendingHead.add(pendingTools, BorderLayout.EAST);
        // 주문할 메뉴 표: POS처럼 진한 제목줄 + 아래 진한 합계줄
        pendingTable.setFont(Theme.font(Font.BOLD, 16f));
        pendingTable.getTableHeader().setDefaultRenderer(new DarkHeader());
        pendingTable.setDefaultRenderer(Object.class, new NumberRightRenderer());
        int[] pw = {44, 170, 80, 50, 90};
        for (int i = 0; i < pw.length; i++) pendingTable.getColumnModel().getColumn(i).setPreferredWidth(pw[i]);
        JScrollPane pendingScroll = new JScrollPane(pendingTable);
        pendingScroll.getViewport().setBackground(Theme.SURFACE);
        JLabel sumTitle = new JLabel("합        계", SwingConstants.CENTER);
        for (JLabel l : new JLabel[] {sumTitle, pendingQty, pendingTotal}) {
            l.setFont(Theme.font(Font.BOLD, 18f));
            l.setForeground(GOLD);
        }
        pendingQty.setHorizontalAlignment(SwingConstants.RIGHT);
        pendingTotal.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel sumBar = new JPanel(new GridLayout(1, 3, 10, 0));
        sumBar.setBackground(DARK);
        sumBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        sumBar.add(sumTitle);
        sumBar.add(pendingQty);
        sumBar.add(pendingTotal);
        JPanel tableBox = new JPanel(new BorderLayout());
        tableBox.add(pendingScroll, BorderLayout.CENTER);
        tableBox.add(sumBar, BorderLayout.SOUTH);
        JPanel pendingBox = new JPanel(new BorderLayout(0, 8));
        pendingBox.add(pendingHead, BorderLayout.NORTH);
        pendingBox.add(tableBox, BorderLayout.CENTER);
        pendingBox.add(orderButton, BorderLayout.SOUTH);
        Theme.card(pendingBox, 12);

        JPanel right = new JPanel(new GridLayout(2, 1, 0, 12));
        right.add(history);
        right.add(pendingBox);
        right.setPreferredSize(new Dimension(560, 0));

        // "주문" 화면 = 위 + 메뉴 + 오른쪽, "전체" 화면 = 전체 주문 내역
        JPanel orderView = new JPanel(new BorderLayout(12, 10));
        orderView.add(top, BorderLayout.NORTH);
        orderView.add(menuArea, BorderLayout.CENTER);
        orderView.add(right, BorderLayout.EAST);
        viewHolder.add(orderView, "주문");
        viewHolder.add(makeAllView(), "전체");
        add(viewHolder, BorderLayout.CENTER);

        usageCombo.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED && !loading) loadHistory();
        });
        reloadButton.addActionListener(e -> refresh());
        plusButton.addActionListener(e -> changeBy(1));
        minusButton.addActionListener(e -> changeBy(-1));
        historyTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) changeByPad();   // 두 번 누르면 키패드로 수량 입력
            }
        });
        cancelAllButton.addActionListener(e -> cancelAll());
        orderButton.addActionListener(e -> order());
        removeButton.addActionListener(e -> {
            int i = pendingTable.getSelectedRow();
            if (i >= 0) pendingModel.remove(i);
            showPendingTotal();
        });
        clearButton.addActionListener(e -> {
            pendingModel.clear();
            showPendingTotal();
        });
        allButton.addActionListener(e -> showAllOrders());

        // 전체 주문 내역을 보고 있으면 5초마다 다시 읽는다 (키오스크 주문이 새로 들어온다)
        new Timer(5000, e -> {
            if (showingAll && isShowing()) loadAllOrders();
        }).start();
        refresh();
    }

    private static final Color DARK = new Color(0xD9D9D9);   // 제목줄·합계줄: 표 제목행과 같은 회색
    private static final Color GOLD = Color.BLACK;

    /** 진한 바탕 + 금색 글씨 제목줄 (POS 레퍼런스) */
    private static class DarkHeader extends DefaultTableCellRenderer {
        DarkHeader() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, value, false, false, row, col);
            setBackground(DARK);
            setForeground(GOLD);
            setFont(Theme.font(Font.BOLD, 15f));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0xB8B8B8)), BorderFactory.createEmptyBorder(8, 4, 8, 4)));
            return this;
        }
    }

    /** 숫자 칸(번호 제외)은 오른쪽 정렬 */
    private static class NumberRightRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            setHorizontalAlignment(col == 0 ? SwingConstants.CENTER : col == 1 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            return this;
        }
    }

    /** 전체 주문 내역 화면: 왼쪽 위 빨간 [호출], 오른쪽 위 [돌아가기] */
    private JPanel makeAllView() {
        JButton callButton = Theme.danger(Theme.big("호출 (조리완료)", 19f));
        callButton.setPreferredSize(new Dimension(220, 56));
        JButton backButton = Theme.big("돌아가기", 19f);
        backButton.setPreferredSize(new Dimension(160, 56));
        JLabel title = new JLabel("전체 주문 내역 (오늘)", SwingConstants.CENTER);
        title.setFont(Theme.font(Font.BOLD, 22f));
        title.setForeground(Theme.BRAND_DARK);
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.add(callButton, BorderLayout.WEST);
        head.add(title, BorderLayout.CENTER);
        head.add(backButton, BorderLayout.EAST);

        allTable.setFont(Theme.font(Font.PLAIN, 16f));
        allTable.setRowHeight(40);
        allTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                boolean cooking = row < allRows.size() && "조리중".equals(allRows.get(row)[6]);
                if (!selected) c.setBackground(cooking ? new Color(0xFFF1DC) : Theme.SURFACE);
                c.setFont(cooking || col == 0 ? Theme.font(Font.BOLD, 16f) : t.getFont());
                if (col == 5) c.setForeground(cooking ? Theme.DANGER : Theme.BRAND_DARK);
                else c.setForeground(Theme.TEXT);
                return c;
            }
        });
        int[] w = {90, 90, 420, 100, 90, 90, 100};
        for (int i = 0; i < w.length; i++) allTable.getColumnModel().getColumn(i).setPreferredWidth(w[i]);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.add(new JScrollPane(allTable), BorderLayout.CENTER);
        Theme.card(body, 12);

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.add(head, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        callButton.addActionListener(e -> callSelected());
        backButton.addActionListener(e -> {
            showingAll = false;
            views.show(viewHolder, "주문");
            loadHistory();
        });
        return p;
    }

    /** 전체 주문 내역 화면으로 (위 로고 줄의 [조리중 주문 n건]도 여기로 온다) */
    public void showAllOrders() {
        showingAll = true;
        loadAllOrders();
        views.show(viewHolder, "전체");
    }

    private void loadAllOrders() {
        int selected = allTable.getSelectedRow();
        Object keep = selected >= 0 && selected < allRows.size() ? allRows.get(selected)[0] : null;
        try {
            allRows = dao.findToday();
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
            return;
        }
        allModel.setRowCount(0);
        for (Object[] r : allRows) {
            allModel.addRow(new Object[] {orderNo((String) r[1], (Integer) r[0]), r[2], r[4], UIUtil.won((Integer) r[5]),
                    r[1], r[6], UIUtil.time((java.time.LocalDateTime) r[3])});
        }
        for (int i = 0; i < allRows.size(); i++) {
            if (allRows.get(i)[0].equals(keep)) allTable.setRowSelectionInterval(i, i);
        }
    }

    /** [호출]: 고른 주문을 조리완료로 바꾼다 */
    private void callSelected() {
        int row = allTable.getSelectedRow();
        if (row < 0) {
            UIUtil.warn(this, "호출할 주문을 표에서 고르세요.");
            return;
        }
        Object[] r = allRows.get(row);
        if (!"조리중".equals(r[6])) {
            UIUtil.warn(this, "이미 호출한 주문입니다.");
            return;
        }
        try {
            dao.markReady((Integer) r[0]);
        } catch (SQLException e) {
            UIUtil.warn(this, e.getMessage());
        }
        allTable.clearSelection();
        loadAllOrders();
    }

    private JLabel cardTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 17f));
        l.setForeground(Theme.BRAND_DARK);
        return l;
    }

    /** 주문 번호: 직원(POS) 주문은 A-001, 키오스크 주문은 B-001 */
    static String orderNo(String channel, int orderId) {
        return OrderNo.of(channel, orderId);
    }

    /** 같은 주문 번호의 줄은 같은 바탕색으로 묶고, 주문 번호는 첫 줄에만 굵게 쓴다 */
    private class OrderGroupRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            int group = 0;
            for (int i = 1; i <= row && i < historyRows.size(); i++) {
                if (!historyRows.get(i)[8].equals(historyRows.get(i - 1)[8])) group++;
            }
            boolean first = row == 0 || (row < historyRows.size() && !historyRows.get(row)[8].equals(historyRows.get(row - 1)[8]));
            if (!selected) c.setBackground(group % 2 == 0 ? Theme.SURFACE : new Color(0xEAF3EF));
            c.setFont(col == 0 && first ? Theme.font(Font.BOLD, 15f) : t.getFont());
            if (col == 0 && !first) setText("");
            return c;
        }
    }

    @Override
    public void refresh() {
        Object before = usageCombo.getSelectedItem();
        loading = true;
        usageCombo.removeAllItems();
        try {
            Map<Integer, String> names = new HashMap<>();
            for (CafeTableDTO t : new CafeTableDAO().findAll()) names.put(t.getTableNo(), t.getTableName());
            for (TableUsageDTO u : new TableUsageDAO().findActive()) {
                UsageItem item = new UsageItem(u.getUsageId(), names.get(u.getTableNo()) + " (" + u.getPeople() + "명)");
                usageCombo.addItem(item);
                if (before != null && ((UsageItem) before).usageId == u.getUsageId()) usageCombo.setSelectedItem(item);
            }
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        loading = false;
        loadMenuButtons();
        loadHistory();
    }

    /** 분류별 메뉴 버튼을 새로 만든다. 품절 메뉴 버튼은 누를 수 없다. */
    private void loadMenuButtons() {
        menuButtons.removeAll();
        buttonMenu.clear();
        try {
            List<MenuDTO> menus = new MenuDAO().findByCategory(category);
            int pages = Math.max(1, (menus.size() + pageSize - 1) / pageSize);
            page = Math.max(0, Math.min(page, pages - 1));   // 메뉴가 줄어 페이지가 없어졌으면 마지막 페이지로
            pageLabel.setText((page + 1) + " / " + pages);
            prevButton.setEnabled(page > 0);
            nextButton.setEnabled(page < pages - 1);
            for (MenuDTO m : menus.subList(page * pageSize, Math.min(menus.size(), (page + 1) * pageSize))) {
                String text = "<html><center>" + m.getName() + "<br>" + UIUtil.won(m.getPrice())
                        + (m.isSoldOut() ? "<br>(품절)" : "<br>재고 " + m.getStock()) + "</center></html>";
                JButton b = new JButton(text);
                b.setFont(Theme.font(Font.BOLD, 17f));
                b.setPreferredSize(new Dimension(150, 96));
                b.setEnabled(!m.isSoldOut());
                b.addActionListener(menuListener);
                buttonMenu.put(b, m);
                menuButtons.add(b);
            }
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        menuButtons.revalidate();
        menuButtons.repaint();
    }

    /** [< 이전] [다음 >]: 메뉴 페이지를 바꾼다 */
    private void showPage(int newPage) {
        page = newPage;
        loadMenuButtons();
    }

    private void addPending(MenuDTO m) {
        for (int i = 0; i < pendingModel.size(); i++) {
            CartItem item = pendingModel.get(i);
            if (item.getMenuId() == m.getMenuId()) {
                item.setQty(item.getQty() + 1);
                pendingModel.set(i, item);   // 목록을 다시 그리게 한다
                showPendingTotal();
                return;
            }
        }
        pendingModel.addElement(new CartItem(m.getMenuId(), m.getName(), m.getPrice(), 1));
        showPendingTotal();
    }

    /** 주문할 메뉴 표와 합계줄을 다시 그린다 */
    private void showPendingTotal() {
        int selected = pendingTable.getSelectedRow();
        pendingTableModel.setRowCount(0);
        int total = 0, qty = 0;
        for (int i = 0; i < pendingModel.size(); i++) {
            CartItem item = pendingModel.get(i);
            pendingTableModel.addRow(new Object[] {i + 1, item.getName(), String.format("%,d", item.getPrice()),
                    item.getQty(), String.format("%,d", item.getSubtotal())});
            total += item.getSubtotal();
            qty += item.getQty();
        }
        pendingQty.setText(String.valueOf(qty));
        pendingTotal.setText(String.format("%,d", total));
        if (selected >= 0 && selected < pendingTableModel.getRowCount()) pendingTable.setRowSelectionInterval(selected, selected);
    }

    private UsageItem currentUsage() {
        UsageItem u = (UsageItem) usageCombo.getSelectedItem();
        if (u == null) UIUtil.warn(this, "이용 중인 테이블이 없습니다. 테이블 현황에서 먼저 입장을 등록하세요.");
        return u;
    }

    private void loadHistory() {
        historyModel.setRowCount(0);
        UsageItem u = (UsageItem) usageCombo.getSelectedItem();
        if (u == null) {
            historyRows = new ArrayList<>();
            historyTotal.setText("합계 0원");
            return;
        }
        try {
            historyRows = dao.findLinesByUsage(u.usageId);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
            return;
        }
        int total = 0;
        for (Object[] r : historyRows) {
            historyModel.addRow(new Object[] {orderNo((String) r[5], (Integer) r[8]), r[1], r[2], UIUtil.won((Integer) r[3]), UIUtil.won((Integer) r[4]), r[5], r[6],
                    UIUtil.time((java.time.LocalDateTime) r[7])});
            total += (Integer) r[4];
        }
        historyTotal.setText("합계 " + UIUtil.won(total));
    }

    /** [주문]: 주문 대기 목록을 한 주문으로 저장한다 (경로 POS, 상태 확인, 받은 직원) */
    private void order() {
        UsageItem u = currentUsage();
        if (u == null) return;
        if (pendingModel.isEmpty()) {
            UIUtil.warn(this, "메뉴 버튼을 눌러 주문할 메뉴를 담으세요.");
            return;
        }
        List<CartItem> items = new ArrayList<>();
        for (int i = 0; i < pendingModel.size(); i++) items.add(pendingModel.get(i));
        try {
            dao.saveOrder(u.usageId, null, "POS", "조리중", items);
            pendingModel.clear();
            showPendingTotal();
            loadHistory();
            loadMenuButtons();   // 재고·품절이 바뀌었을 수 있다
        } catch (SQLException e) {
            UIUtil.warn(this, "주문하지 못했습니다. 아무것도 저장되지 않았습니다.\n" + e.getMessage());
            loadMenuButtons();
        }
    }

    private Object[] selectedHistory() {
        int row = historyTable.getSelectedRow();
        if (row < 0) {
            UIUtil.warn(this, "주문 내역에서 메뉴를 먼저 고르세요.");
            return null;
        }
        return historyRows.get(row);
    }

    private void changeBy(int diff) {
        Object[] r = selectedHistory();
        if (r == null) return;
        int newQty = (Integer) r[2] + diff;
        if (newQty <= 0) {   // 1개에서 [-]를 누르면 그 메뉴 주문을 취소한다
            cancelOne();
            return;
        }
        changeQty((Integer) r[0], newQty);
    }

    private void changeByPad() {
        Object[] r = selectedHistory();
        if (r == null) return;
        Integer newQty = NumberPadDialog.ask(this, r[1] + " 수량", (Integer) r[2]);
        if (newQty == null) return;
        if (newQty <= 0) {
            UIUtil.warn(this, "수량은 1 이상이어야 합니다. 빼려면 1개에서 [-]를 누르세요.");
            return;
        }
        changeQty((Integer) r[0], newQty);
    }

    private void changeQty(int detailId, int newQty) {
        int row = historyTable.getSelectedRow();
        try {
            dao.changeQty(detailId, newQty);
        } catch (SQLException e) {
            UIUtil.warn(this, "수량을 바꾸지 못했습니다.\n" + e.getMessage());
        }
        loadHistory();
        loadMenuButtons();
        if (row >= 0 && row < historyModel.getRowCount()) historyTable.setRowSelectionInterval(row, row);
    }

    private void cancelOne() {
        Object[] r = selectedHistory();
        if (r == null) return;
        if (!UIUtil.confirm(this, r[1] + " " + r[2] + "개 주문을 취소할까요?")) return;
        try {
            dao.cancelDetail((Integer) r[0]);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        loadHistory();
        loadMenuButtons();
    }

    private void cancelAll() {
        UsageItem u = currentUsage();
        if (u == null || historyRows.isEmpty()) return;
        if (!UIUtil.confirm(this, u.text + "의 주문을 모두 취소할까요?")) return;
        try {
            dao.cancelAll(u.usageId);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        loadHistory();
        loadMenuButtons();
    }
}
