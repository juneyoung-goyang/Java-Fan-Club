package dicepos.main;

import dicepos.common.AuthDialog;
import dicepos.common.Refreshable;
import dicepos.common.Session;
import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.order.OrderDAO;
import dicepos.order.OrderPanel;
import dicepos.staff.CheckDialog;
import dicepos.staff.StaffDTO;
import dicepos.staff.WorkLogDAO;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * POS 메인 창 (④ 박준영). 위는 로고 줄, 왼쪽은 메뉴 버튼, 가운데는 팀원들의 화면이 카드처럼 바뀐다.
 * 출근한 직원이 있으면 바로 쓸 수 있다. 아무도 출근하지 않았으면 [출근]만 누를 수 있고,
 * 마지막 직원이 퇴근하면 POS를 종료한다. (출근·퇴근 확인 팝업은 ① 김재민)
 * 관리자 메뉴는 [관리자 모드]에서 관리자 확인을 통과해야 보인다.
 * 로고 줄 가운데의 [조리중 주문 n건]은 어느 화면에서든 보이고, 누르면 전체 주문 내역으로 간다.
 */
public class PosMainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel center = new JPanel(cards);
    private final JPanel staffMenu = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JPanel adminMenu = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JPanel adminBox = new JPanel(new BorderLayout(0, 6));
    private final JLabel workerLabel = new JLabel();
    private final JButton adminButton = new JButton("관리자 모드");
    private final JButton cookingButton = new JButton("조리중 주문 0건");
    private final List<JButton> menuButtons = new ArrayList<>();
    private final Map<String, JPanel> screens = new HashMap<>();
    private final Map<String, JButton> buttonsByName = new HashMap<>();
    private final WorkLogDAO workLogDAO = new WorkLogDAO();
    private JButton currentButton;

    public PosMainFrame() {
        super("다이스 POS");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);   // 창의 X로 종료
        setSize(1366, 860);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);   // 화면 가운데

        JLabel hello = new JLabel("왼쪽에서 화면을 고르세요", SwingConstants.CENTER);
        hello.setFont(Theme.font(Font.BOLD, 22f));
        hello.setForeground(Theme.MUTED);
        center.add(hello, "처음");
        center.add(makeClosedScreen(), "출근 전");
        center.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(makeTop(), BorderLayout.NORTH);
        add(makeSide(), BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        showWorkers();
        if (Session.isLoggedIn()) cards.show(center, "처음");

        // 5초마다 조리중인 주문 수를 센다 (키오스크 주문도 여기서 보인다)
        new Timer(5000, e -> countCooking()).start();
        countCooking();
    }

    /** 맨 위: 큰 로고 + (가운데) 조리중 주문 + (오른쪽) 근무 중인 직원, 출근·퇴근 */
    private JPanel makeTop() {
        workerLabel.setForeground(Color.WHITE);
        workerLabel.setFont(Theme.font(Font.BOLD, 17f));
        workerLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JButton inButton = new JButton("출근");
        JButton outButton = new JButton("퇴근");
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(workerLabel);
        right.add(inButton);
        right.add(outButton);

        cookingButton.setFont(Theme.font(Font.BOLD, 18f));
        cookingButton.setPreferredSize(new Dimension(230, 48));
        JPanel middle = new JPanel(new GridBagLayout());
        middle.add(cookingButton);

        inButton.addActionListener(e -> clockIn());
        outButton.addActionListener(e -> clockOut());
        cookingButton.addActionListener(e -> openAllOrders());
        return Theme.logoBar("DICE POS", "다이스 보드게임 카페", middle, right);
    }

    /** 왼쪽: 직원 화면 버튼, (관리자 모드일 때만) 관리자 화면 버튼, 맨 아래 [관리자 모드] */
    private JPanel makeSide() {
        JPanel staffBox = new JPanel(new BorderLayout(0, 6));
        staffBox.setOpaque(false);
        staffBox.add(sideTitle("직원 화면"), BorderLayout.NORTH);
        staffBox.add(staffMenu, BorderLayout.CENTER);
        staffMenu.setOpaque(false);

        adminBox.setOpaque(false);
        adminBox.add(sideTitle("관리자 화면"), BorderLayout.NORTH);
        adminBox.add(adminMenu, BorderLayout.CENTER);
        adminMenu.setOpaque(false);

        JPanel menus = new JPanel(new BorderLayout(0, 14));
        menus.setOpaque(false);
        menus.add(staffBox, BorderLayout.NORTH);
        menus.add(adminBox, BorderLayout.CENTER);

        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(220, 0));
        side.setBackground(new Color(0xE2E9E6));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE),
                BorderFactory.createEmptyBorder(12, 10, 12, 10)));
        JPanel menuTop = new JPanel(new BorderLayout());   // 버튼이 위에서부터 쌓이게
        menuTop.setOpaque(false);
        menuTop.add(menus, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(menuTop);       // 창이 작으면 메뉴만 스크롤
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        side.add(scroll, BorderLayout.CENTER);
        side.add(adminButton, BorderLayout.SOUTH);

        adminButton.addActionListener(e -> toggleAdmin());
        return side;
    }

    private JLabel sideTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 14f));
        l.setForeground(Theme.MUTED);
        return l;
    }

    /** 아무도 출근하지 않았을 때 가운데에 보이는 화면 */
    private JPanel makeClosedScreen() {
        JLabel title = new JLabel("근무 중인 직원이 없습니다", SwingConstants.CENTER);
        title.setFont(Theme.font(Font.BOLD, 26f));
        JLabel text = new JLabel("[출근]을 누르고 아이디와 비밀번호를 입력하면 POS를 쓸 수 있습니다.", SwingConstants.CENTER);
        text.setFont(Theme.font(Font.PLAIN, 17f));
        text.setForeground(Theme.MUTED);
        JButton inButton = Theme.primary(Theme.big("출근", 22f));
        inButton.setPreferredSize(new Dimension(220, 70));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttons.setOpaque(false);
        buttons.add(inButton);
        JPanel box = new JPanel(new GridLayout(3, 1, 0, 12));
        box.add(title);
        box.add(text);
        box.add(buttons);
        Theme.card(box, 36);
        JPanel p = new JPanel(new GridBagLayout());   // 가운데에 모은다
        p.add(box);
        inButton.addActionListener(e -> clockIn());
        return p;
    }

    /** 팀원 화면을 메인 창에 붙인다. admin이 true면 관리자 화면 쪽에 버튼이 생긴다. */
    public void addScreen(String name, JPanel screen, boolean admin) {
        center.add(screen, name);
        screens.put(name, screen);
        JButton button = new JButton(name);
        button.setPreferredSize(new Dimension(180, 46));
        button.addActionListener(e -> open(name, admin));
        (admin ? adminMenu : staffMenu).add(button);
        menuButtons.add(button);
        buttonsByName.put(name, button);
        button.setEnabled(Session.isLoggedIn());
        revalidate();
    }

    private void open(String name, boolean admin) {
        if (!Session.isLoggedIn()) return;
        if (admin && !Session.isAdminUnlocked()) {
            if (!AuthDialog.confirmAdmin(this)) return;   // 관리자 확인 실패
        }
        if (!admin) Session.lockAdmin();                  // 직원 화면으로 오면 관리자 화면은 다시 잠금
        showAdminState();
        JPanel screen = screens.get(name);
        if (screen instanceof Refreshable) ((Refreshable) screen).refresh();   // 열 때마다 DB를 다시 읽는다
        markCurrent(buttonsByName.get(name));
        cards.show(center, name);
    }

    /** 지금 열린 화면의 버튼을 초록색으로 표시 */
    private void markCurrent(JButton button) {
        if (currentButton != null) {
            currentButton.putClientProperty("theme.kind", null);
            currentButton.repaint();
        }
        currentButton = button;
        if (button != null) {
            Theme.primary(button);
            button.repaint();
        }
    }

    /** [관리자 모드]: 관리자 확인을 통과하면 관리자 메뉴가 나타난다. 한 번 더 누르면 닫힌다. */
    private void toggleAdmin() {
        if (Session.isAdminUnlocked()) {
            Session.lockAdmin();
            if (currentButton != null && adminMenu.isAncestorOf(currentButton)) {
                markCurrent(null);
                cards.show(center, "처음");
            }
        } else if (!AuthDialog.confirmAdmin(this)) {
            return;
        }
        showAdminState();
    }

    /** 관리자 확인 전에는 관리자 메뉴를 아예 숨긴다 */
    private void showAdminState() {
        boolean open = Session.isAdminUnlocked();
        adminBox.setVisible(open);
        adminButton.setText(open ? "관리자 모드 종료" : "관리자 모드");
        if (open) Theme.danger(adminButton);
        else adminButton.putClientProperty("theme.kind", null);
        adminButton.repaint();
        revalidate();
        repaint();
    }

    /**
     * 근무 중인 직원을 다시 읽어 위에 모두 보여 준다.
     * 한 명이라도 있으면 메뉴를 켜고, 아무도 없으면 메뉴를 끄고 [출근] 화면을 보여 준다.
     */
    private void showWorkers() {
        List<Object[]> onDuty;
        try {
            onDuty = workLogDAO.findOnDuty();
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
            onDuty = new ArrayList<>();
        }
        if (onDuty.isEmpty()) {
            Session.logout();
            workerLabel.setText("근무 중: 없음");
            setMenusEnabled(false);
            showAdminState();
            markCurrent(null);
            cards.show(center, "출근 전");
            return;
        }
        List<String> names = new ArrayList<>();
        for (Object[] r : onDuty) names.add((String) r[1]);
        // 이름이 많으면 3명까지만 쓰고 "외 n명"
        String text = names.size() <= 3 ? String.join(", ", names)
                : String.join(", ", names.subList(0, 3)) + " 외 " + (names.size() - 3) + "명";
        workerLabel.setText("근무 중: " + text);
        workerLabel.setToolTipText(String.join(", ", names));
        Object[] first = onDuty.get(0);
        Session.login((Integer) first[0], (String) first[1]);   // "근무 중인 사람이 있다"는 표시
        setMenusEnabled(true);
    }

    /** 출근을 기록하고 근무 중인 직원을 다시 보여 준다 */
    private void clockIn() {
        boolean wasClosed = !Session.isLoggedIn();
        StaffDTO s = CheckDialog.show(this, CheckDialog.CLOCK_IN);
        if (s == null) return;
        showWorkers();
        if (wasClosed && Session.isLoggedIn()) cards.show(center, "처음");
    }

    /** 퇴근을 기록한다. 근무 중인 직원이 아무도 없으면 POS를 종료한다. */
    private void clockOut() {
        StaffDTO s = CheckDialog.show(this, CheckDialog.CLOCK_OUT);
        if (s == null) return;
        showWorkers();
        if (!Session.isLoggedIn()) {
            UIUtil.info(this, "근무 중인 직원이 없어 POS를 종료합니다.");
            System.exit(0);
        }
    }

    /** 조리중인 주문 수. 있으면 빨간 버튼 */
    private void countCooking() {
        try {
            int n = new OrderDAO().countCooking();
            cookingButton.setText("조리중 주문 " + n + "건");
            if (n > 0) Theme.danger(cookingButton);
            else cookingButton.putClientProperty("theme.kind", null);
            cookingButton.repaint();
        } catch (SQLException e) {
            // 5초마다 부르므로 오류창은 띄우지 않는다
        }
    }

    /** [조리중 주문 n건]: 손님 주문받기 화면의 전체 주문 내역으로 간다 */
    private void openAllOrders() {
        if (!Session.isLoggedIn()) return;
        for (Map.Entry<String, JPanel> e : screens.entrySet()) {
            if (e.getValue() instanceof OrderPanel) {
                open(e.getKey(), false);
                ((OrderPanel) e.getValue()).showAllOrders();
                return;
            }
        }
    }

    private void setMenusEnabled(boolean enabled) {
        for (JButton b : menuButtons) b.setEnabled(enabled);
        adminButton.setEnabled(enabled);
        cookingButton.setEnabled(enabled);
    }
}
