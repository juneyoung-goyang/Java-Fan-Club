package dicepos.main;

import dicepos.common.AuthDialog;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.game.GameRentalDAO;
import dicepos.game.KioskRecommendPanel;
import dicepos.order.KioskOrderPanel;
import dicepos.order.KioskStatusPanel;
import dicepos.order.OrderDAO;
import dicepos.order.OrderNo;
import dicepos.table.CafeTableDTO;
import dicepos.table.TableUsageDAO;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * 손님용 키오스크 창 (③ 김은별). POS 메뉴가 아예 없는 별도 창이다.
 * 가운데 판을 CardLayout으로 바꿔 끼운다: 메인 → 게임 추천(③) / 음식 주문(⑥) / 이용 현황(⑥)
 * [처음으로]는 맨 위 [룸 변경] 옆에 고정되어 있어서 어느 화면에서든 같은 자리에서 누른다.
 */
public class KioskFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel center = new JPanel(cards);
    private final JLabel roomLabel = new JLabel();
    private final JButton homeButton = Theme.big("처음으로", 20f);
    private final KioskRecommendPanel recommendPanel = new KioskRecommendPanel(this);
    private final KioskOrderPanel orderPanel = new KioskOrderPanel(this);
    private final KioskStatusPanel statusPanel = new KioskStatusPanel(this);
    private KioskScreen current;
    private CafeTableDTO table;
    // 알림: 이미 띄운 주문·예약 번호를 기억해 같은 알림을 두 번 띄우지 않는다
    private int watchedUsageId = -1;
    private final Set<Integer> shownOrders = new HashSet<>();
    private final Set<Integer> shownRentals = new HashSet<>();
    private boolean alerting = false;

    public KioskFrame(CafeTableDTO table) {
        super("다이스 키오스크");
        this.table = table;
        setSize(1100, 860);
        setLocationRelativeTo(null);

        roomLabel.setFont(Theme.font(Font.BOLD, 22f));
        roomLabel.setForeground(Color.WHITE);
        roomLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));
        JButton changeRoom = new JButton("룸 변경 (관리자)");
        homeButton.setPreferredSize(new Dimension(170, 54));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.add(roomLabel);
        right.add(changeRoom);
        right.add(homeButton);

        center.add(makeHome(), "메인");
        center.add(recommendPanel, "추천");
        center.add(orderPanel, "주문");
        center.add(statusPanel, "현황");

        add(Theme.logoBar("DICE", "보드게임 카페 키오스크", right), BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        showRoom();
        homeButton.setVisible(false);   // 메인 화면에서는 숨긴다

        homeButton.addActionListener(e -> showHome());
        changeRoom.addActionListener(e -> changeRoom());
        // 5초마다 조리완료 음식과 호출된 게임이 있는지 확인해 알림을 띄운다 (어느 화면에 있든)
        new Timer(5000, e -> checkAlerts()).start();

        // 키오스크를 끌 때도 관리자 비밀번호가 필요하다
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (AuthDialog.confirmAdmin(KioskFrame.this)) System.exit(0);
            }
        });
    }

    private void showRoom() {
        roomLabel.setText(table.getTableName());
    }

    /** 메인: 서비스 카드 3개 */
    private JPanel makeHome() {
        JPanel home = new JPanel(new BorderLayout());
        JLabel hello = new JLabel("어서 오세요! 원하는 서비스를 눌러 주세요.", SwingConstants.CENTER);
        hello.setFont(Theme.font(Font.BOLD, 28f));
        hello.setBorder(BorderFactory.createEmptyBorder(50, 0, 30, 0));

        JPanel cardRow = new JPanel(new GridLayout(1, 3, 24, 0));
        cardRow.setBorder(BorderFactory.createEmptyBorder(10, 40, 90, 40));
        cardRow.add(serviceCard("dice", "게임 추천", "인원·난이도·시간으로 골라 드려요", "추천"));
        cardRow.add(serviceCard("cup", "음식·음료 주문", "자리에서 바로 주문하세요", "주문"));
        cardRow.add(serviceCard("clock", "이용 현황", "이용 시간과 예상 요금", "현황"));

        home.add(hello, BorderLayout.NORTH);
        home.add(cardRow, BorderLayout.CENTER);
        return home;
    }

    /** 누를 수 있는 서비스 카드 (MouseListener) */
    private JPanel serviceCard(String icon, String title, String desc, String screen) {
        javax.swing.JComponent i = Theme.icon(icon, 96, Theme.BRAND);
        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(Theme.font(Font.BOLD, 28f));
        JLabel d = new JLabel(desc, SwingConstants.CENTER);
        d.setFont(Theme.font(Font.PLAIN, 17f));
        d.setForeground(Theme.MUTED);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 6));
        text.setOpaque(false);
        text.add(t);
        text.add(d);
        JPanel iconHolder = new JPanel(new java.awt.GridBagLayout());   // 아이콘은 크기 그대로 가운데에
        iconHolder.setOpaque(false);
        iconHolder.add(i);
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.add(iconHolder, BorderLayout.CENTER);
        card.add(text, BorderLayout.SOUTH);
        Theme.card(card, 30);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                open(screen);
            }
        });
        return card;
    }

    /** 이 룸이 이용 중일 때만 서비스 화면을 연다 */
    private void open(String screen) {
        TableUsageDTO usage;
        try {
            usage = new TableUsageDAO().findActiveByTable(table.getTableNo());
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
            return;
        }
        if (usage == null) {
            UIUtil.info(this, "직원에게 입장 등록을 요청해 주세요.");
            return;
        }
        current = screen.equals("추천") ? recommendPanel : screen.equals("주문") ? orderPanel : statusPanel;
        current.start(usage);
        homeButton.setVisible(true);
        cards.show(center, screen);
    }

    /** 맨 위 [처음으로]와 각 화면(주문 완료 등)이 부른다 */
    public void showHome() {
        if (current != null) current.stop();
        current = null;
        homeButton.setVisible(false);
        cards.show(center, "메인");
    }

    private void changeRoom() {
        if (!AuthDialog.confirmAdmin(this)) return;
        CafeTableDTO chosen = KioskMain.chooseRoom(this);
        if (chosen != null) {
            table = chosen;
            showRoom();
            showHome();
        }
    }

    /** 조리완료된 주문, 호출된 게임 예약이 있으면 알림창을 띄운다 */
    private void checkAlerts() {
        if (alerting) return;   // 알림창이 떠 있는 동안은 기다린다
        try {
            TableUsageDTO usage = new TableUsageDAO().findActiveByTable(table.getTableNo());
            if (usage == null) {
                watchedUsageId = -1;
                return;
            }
            boolean firstLook = usage.getUsageId() != watchedUsageId;
            if (firstLook) {   // 새 손님(또는 키오스크를 막 켬): 이미 끝난 알림은 다시 띄우지 않는다
                watchedUsageId = usage.getUsageId();
                shownOrders.clear();
                shownRentals.clear();
                for (Object[] r : new OrderDAO().findReady(usage.getUsageId())) shownOrders.add((Integer) r[0]);
                return;
            }
            for (Object[] r : new OrderDAO().findReady(usage.getUsageId())) {
                if (shownOrders.add((Integer) r[0])) {
                    alert("조리완료", "주문하신 음식이 나왔습니다. (" + OrderNo.of((String) r[1], (Integer) r[0]) + ")",
                            "카운터에서 픽업해 주세요.");
                }
            }
            for (Object[] r : new GameRentalDAO().findCalled(usage.getUsageId())) {
                if (shownRentals.add((Integer) r[0])) {
                    alert("게임 준비 완료", "예약하신 " + r[1] + " 게임을 이용하실 수 있습니다.",
                            "진열장 " + r[2] + " 칸에서 가져가세요.");
                }
            }
        } catch (SQLException e) {
            // 5초마다 확인하므로 오류창은 띄우지 않는다
        }
    }

    /** 손님이 [확인]을 누를 때까지 사라지지 않는 큰 알림창 */
    private void alert(String title, String line1, String line2) {
        alerting = true;
        JDialog d = new JDialog(this, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);   // X로 닫지 못하게
        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(Theme.font(Font.BOLD, 30f));
        t.setForeground(Theme.BRAND_DARK);
        JLabel l1 = new JLabel(line1, SwingConstants.CENTER);
        l1.setFont(Theme.font(Font.BOLD, 20f));
        JLabel l2 = new JLabel(line2, SwingConstants.CENTER);
        l2.setFont(Theme.font(Font.PLAIN, 20f));
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 10));
        text.add(t);
        text.add(l1);
        text.add(l2);
        JButton ok = Theme.primary(Theme.big("확인", 22f));
        ok.setPreferredSize(new Dimension(220, 66));
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER));
        south.add(ok);
        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBorder(BorderFactory.createEmptyBorder(30, 40, 24, 40));
        root.add(text, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        d.setContentPane(root);
        ok.addActionListener(e -> d.dispose());
        d.pack();
        d.setLocationRelativeTo(this);
        d.setVisible(true);   // [확인]을 누를 때까지 여기서 기다린다
        alerting = false;
    }
}
