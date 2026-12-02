package dicepos.order;

import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.main.KioskFrame;
import dicepos.main.KioskScreen;
import dicepos.menu.MenuDAO;
import dicepos.menu.MenuDTO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/**
 * [키오스크] 음식·음료 주문 (⑥ 김하진).
 * 장바구니는 표(그리드)로 보여 주고, 줄마다 [-][+][X] 버튼이 있다. 합계 위에 [전체 삭제].
 */
public class KioskOrderPanel extends JPanel implements KioskScreen {
    private final KioskFrame kiosk;
    private final JPanel cardGrid = new JPanel(new GridLayout(0, 3, 14, 14));
    private static final int CELL_HEIGHT = 128, GAP = 14;   // 메뉴 카드 한 개 높이, 사이 간격
    private int pageSize = 9;   // 한 페이지 메뉴 수: 화면 높이에 들어가는 줄 수 × 3 (창 크기가 바뀌면 다시 계산)
    private final JButton prevButton = new JButton("< 이전");
    private final JButton nextButton = new JButton("다음 >");
    private final JLabel pageLabel = new JLabel(" ", SwingConstants.CENTER);
    private int page = 0;
    private final List<CartItem> cart = new ArrayList<>();   // 장바구니 (DB에는 [주문하기] 때 저장)
    private final JPanel cartRows = new JPanel(new GridLayout(0, 1, 0, 0));
    private final JLabel totalLabel = new JLabel("합계 0원");
    private final JButton orderButton = Theme.primary(Theme.big("주문하기", 24f));
    private final JButton clearButton = Theme.danger(Theme.big("전체 삭제", 17f));
    private TableUsageDTO usage;
    private String category = "음료";

    public KioskOrderPanel(KioskFrame kiosk) {
        super(new BorderLayout(16, 14));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // 위: 분류 탭
        JPanel tabs = new JPanel(new GridLayout(1, 3, 10, 0));
        ButtonGroup group = new ButtonGroup();
        for (String c : new String[] {"음료", "간식", "식사"}) {
            JToggleButton b = new JToggleButton(c, c.equals(category));
            b.setFont(Theme.font(Font.BOLD, 22f));
            b.setPreferredSize(new Dimension(150, 64));
            b.addActionListener(e -> {
                category = c;
                page = 0;   // 분류를 바꾸면 첫 페이지부터
                loadCards();
            });
            group.add(b);
            tabs.add(b);
        }

        cardGrid.setOpaque(false);
        JPanel cardHolder = new JPanel(new BorderLayout());
        cardHolder.add(cardGrid, BorderLayout.NORTH);
        // 메뉴 칸 높이에 들어가는 만큼 줄 수를 정해서 한 페이지를 꽉 채운다
        cardHolder.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int rows = Math.max(1, (cardHolder.getHeight() - 8 + GAP) / (CELL_HEIGHT + GAP));
                if (rows * 3 != pageSize) {
                    pageSize = rows * 3;
                    loadCards();
                }
            }
        });
        cardHolder.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        // 메뉴가 많으면 페이지로 나눠 [< 이전] [다음 >]으로 넘긴다
        pageLabel.setFont(Theme.font(Font.BOLD, 18f));
        pageLabel.setPreferredSize(new Dimension(80, 50));
        prevButton.setPreferredSize(new Dimension(130, 52));
        nextButton.setPreferredSize(new Dimension(130, 52));
        prevButton.addActionListener(e -> showPage(page - 1));
        nextButton.addActionListener(e -> showPage(page + 1));
        JPanel pager = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        pager.add(prevButton);
        pager.add(pageLabel);
        pager.add(nextButton);
        JPanel menuArea = new JPanel(new BorderLayout(0, 14));
        menuArea.add(tabs, BorderLayout.NORTH);
        menuArea.add(cardHolder, BorderLayout.CENTER);
        menuArea.add(pager, BorderLayout.SOUTH);

        // 오른쪽: 장바구니 표
        JLabel cartTitle = new JLabel("장바구니");
        cartTitle.setFont(Theme.font(Font.BOLD, 22f));
        cartTitle.setForeground(Theme.BRAND_DARK);
        JPanel header = cartRow(headerCell("메뉴", SwingConstants.LEFT), headerCell("수량", SwingConstants.CENTER),
                headerCell("금액", SwingConstants.RIGHT), headerCell("", SwingConstants.CENTER));
        header.setBackground(new Color(0xDDE5E2));
        cartRows.setOpaque(false);
        JPanel rowsHolder = new JPanel(new BorderLayout());
        rowsHolder.setBackground(Theme.SURFACE);
        rowsHolder.add(cartRows, BorderLayout.NORTH);
        JScrollPane rowsScroll = new JScrollPane(rowsHolder);
        rowsScroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        rowsScroll.setColumnHeaderView(header);
        rowsScroll.getVerticalScrollBar().setUnitIncrement(20);
        rowsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        totalLabel.setFont(Theme.font(Font.BOLD, 26f));
        totalLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        orderButton.setPreferredSize(new Dimension(0, 76));
        JPanel clearRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        clearRow.setOpaque(false);
        clearRow.add(clearButton);
        JPanel cartSouth = new JPanel(new BorderLayout(0, 10));
        cartSouth.setOpaque(false);
        cartSouth.add(clearRow, BorderLayout.NORTH);      // 합계 위에 [전체 삭제]
        cartSouth.add(totalLabel, BorderLayout.CENTER);
        cartSouth.add(orderButton, BorderLayout.SOUTH);

        JPanel cartBox = new JPanel(new BorderLayout(0, 10));
        cartBox.add(cartTitle, BorderLayout.NORTH);
        cartBox.add(rowsScroll, BorderLayout.CENTER);
        cartBox.add(cartSouth, BorderLayout.SOUTH);
        cartBox.setPreferredSize(new Dimension(440, 0));
        Theme.card(cartBox, 14);

        add(menuArea, BorderLayout.CENTER);
        add(cartBox, BorderLayout.EAST);

        clearButton.addActionListener(e -> {
            cart.clear();
            showCart();
        });
        orderButton.addActionListener(e -> order());
    }

    private JLabel headerCell(String text, int align) {
        JLabel l = new JLabel(text, align);
        l.setFont(Theme.font(Font.BOLD, 15f));
        return l;
    }

    /** 장바구니 한 줄: 메뉴 | 수량 | 금액 | 버튼 (칸 너비를 맞춘다) */
    private JPanel cartRow(JLabel name, JLabel qty, JLabel amount, java.awt.Component buttons) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        name.setPreferredSize(new Dimension(100, 30));
        qty.setPreferredSize(new Dimension(40, 30));
        amount.setPreferredSize(new Dimension(74, 30));
        JPanel mid = new JPanel(new BorderLayout(6, 0));
        mid.setOpaque(false);
        mid.add(qty, BorderLayout.WEST);
        mid.add(amount, BorderLayout.CENTER);
        row.add(name, BorderLayout.WEST);
        row.add(mid, BorderLayout.CENTER);
        if (buttons instanceof JLabel) ((JLabel) buttons).setPreferredSize(new Dimension(140, 30));
        row.add(buttons, BorderLayout.EAST);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE1E7E4)), BorderFactory.createEmptyBorder(6, 10, 6, 8)));
        return row;
    }

    @Override
    public void start(TableUsageDTO usage) {
        this.usage = usage;
        cart.clear();
        showCart();
        page = 0;
        loadCards();
    }

    @Override
    public void stop() {
        cart.clear();
        showCart();
    }

    private void loadCards() {
        cardGrid.removeAll();
        try {
            List<MenuDTO> menus = new MenuDAO().findByCategory(category);
            int pages = Math.max(1, (menus.size() + pageSize - 1) / pageSize);
            page = Math.max(0, Math.min(page, pages - 1));
            pageLabel.setText((page + 1) + " / " + pages);
            prevButton.setEnabled(page > 0);
            nextButton.setEnabled(page < pages - 1);
            for (MenuDTO m : menus.subList(page * pageSize, Math.min(menus.size(), (page + 1) * pageSize))) {
                MenuCard card = new MenuCard(m);
                if (!m.isSoldOut()) {
                    card.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            addToCart(card.getMenu());
                        }
                    });
                }
                cardGrid.add(card);
            }
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        cardGrid.revalidate();
        cardGrid.repaint();
    }

    /** [< 이전] [다음 >]: 메뉴 페이지를 바꾼다 */
    private void showPage(int newPage) {
        page = newPage;
        loadCards();
    }

    /** 같은 메뉴는 수량만 늘린다 */
    private void addToCart(MenuDTO m) {
        for (CartItem item : cart) {
            if (item.getMenuId() == m.getMenuId()) {
                if (item.getQty() >= m.getStock()) {
                    UIUtil.warn(this, m.getName() + "은(는) " + m.getStock() + "개까지 주문할 수 있습니다.");
                    return;
                }
                item.setQty(item.getQty() + 1);
                showCart();
                return;
            }
        }
        cart.add(new CartItem(m.getMenuId(), m.getName(), m.getPrice(), 1));
        showCart();
    }

    /** 줄의 [-]·[+]: 0개가 되면 장바구니에서 뺀다 */
    private void change(CartItem item, int diff) {
        int newQty = item.getQty() + diff;
        if (newQty <= 0) cart.remove(item);
        else item.setQty(newQty);
        showCart();
    }

    /** 장바구니 표를 다시 그린다 */
    private void showCart() {
        cartRows.removeAll();
        int total = 0;
        for (int i = 0; i < cart.size(); i++) {
            CartItem item = cart.get(i);
            JLabel name = new JLabel(item.getName());
            name.setFont(Theme.font(Font.BOLD, 17f));
            JLabel qty = new JLabel(String.valueOf(item.getQty()), SwingConstants.CENTER);
            qty.setFont(Theme.font(Font.BOLD, 18f));
            JLabel amount = new JLabel(UIUtil.won(item.getSubtotal()), SwingConstants.RIGHT);
            amount.setFont(Theme.font(Font.PLAIN, 16f));

            JButton minus = smallButton("-");
            JButton plus = smallButton("+");
            JButton remove = Theme.danger(smallButton("X"));
            minus.addActionListener(e -> change(item, -1));
            plus.addActionListener(e -> change(item, 1));
            remove.addActionListener(e -> {
                cart.remove(item);
                showCart();
            });
            JPanel buttons = new JPanel(new GridLayout(1, 3, 4, 0));
            buttons.setOpaque(false);
            buttons.add(minus);
            buttons.add(plus);
            buttons.add(remove);

            JPanel row = cartRow(name, qty, amount, buttons);
            row.setBackground(i % 2 == 0 ? Theme.SURFACE : Theme.STRIPE);   // 한 줄씩 음영
            cartRows.add(row);
            total += item.getSubtotal();
        }
        if (cart.isEmpty()) {   // 빈 장바구니에는 안내 한 줄 (손님용)
            JLabel empty = new JLabel("메뉴를 누르면 여기에 담깁니다.", SwingConstants.CENTER);
            empty.setFont(Theme.font(Font.PLAIN, 17f));
            empty.setForeground(Theme.MUTED);
            empty.setBorder(BorderFactory.createEmptyBorder(40, 0, 40, 0));
            cartRows.add(empty);
        }
        cartRows.revalidate();
        cartRows.repaint();
        totalLabel.setText("합계 " + UIUtil.won(total));
        orderButton.setEnabled(!cart.isEmpty());   // 비어 있으면 주문할 수 없다
        clearButton.setEnabled(!cart.isEmpty());
    }

    private JButton smallButton(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.font(Font.BOLD, 20f));
        Theme.compact(b, 4, 2);
        b.setPreferredSize(new Dimension(44, 46));
        return b;
    }

    /** 확인 팝업 → 장바구니 전체를 한 주문으로 저장 (경로 '키오스크', 상태 '조리중') */
    private void order() {
        StringBuilder sb = new StringBuilder("아래와 같이 주문할까요?\n\n");
        int total = 0;
        for (CartItem item : cart) {
            sb.append(item).append('\n');
            total += item.getSubtotal();
        }
        sb.append("\n합계 ").append(UIUtil.won(total)).append("  (나가실 때 함께 결제합니다)");
        if (JOptionPane.showConfirmDialog(this, sb.toString(), "주문 확인", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            new OrderDAO().saveOrder(usage.getUsageId(), null, "키오스크", "조리중", new ArrayList<>(cart));
            UIUtil.info(this, "주문이 접수되었습니다. 잠시만 기다려 주세요!");
            cart.clear();
            showCart();
            kiosk.showHome();
        } catch (SQLException e) {
            UIUtil.warn(this, "주문하지 못했습니다. 직원을 불러 주세요.\n" + e.getMessage());
            loadCards();
        }
    }
}
