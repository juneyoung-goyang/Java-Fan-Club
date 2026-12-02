package dicepos.main;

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
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
 * POS 창 (④ 박준영). 같은 클래스로 직원 창과 관리자 창 두 개를 만든다.
 * - 직원 창: 판매 화면. 출근한 직원이 있으면 쓸 수 있고, 마지막 직원이 퇴근하면 프로그램을 종료한다.
 *            [관리자 창 열기]에서 관리자 확인을 통과하면 관리자 창이 따로 뜬다.
 * - 관리자 창: 관리 화면만 있다. 닫아도 직원 창은 그대로다.
 * 두 창은 같은 DB를 쓴다. 다른 창을 누르면 그 창의 화면을 다시 읽고,
 * 뒤에 있는 창은 3초마다 다시 읽어서 한쪽에서 바꾼 내용이 다른 쪽에 바로 보인다.
 */
public class PosMainFrame extends JFrame {
    private final boolean adminWindow;
    private final CardLayout cards = new CardLayout();
    private final JPanel center = new JPanel(cards);
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel workerLabel = new JLabel();
    private final JButton adminButton = new JButton("관리자 창 열기");
    private final JButton cookingButton = new JButton("조리중 주문 0건");
    private final List<JButton> menuButtons = new ArrayList<>();
    private final Map<String, JPanel> screens = new HashMap<>();
    private final Map<String, JButton> buttonsByName = new HashMap<>();
    private final WorkLogDAO workLogDAO = new WorkLogDAO();
    private JButton currentButton;
    private String currentName;
    private PosMainFrame adminFrame;   // 직원 창이 여는 관리자 창

    /** adminWindow가 true면 관리자 창, false면 직원 창 */
    public PosMainFrame(boolean adminWindow) {
        super(adminWindow ? "다이스 POS - 관리자" : "다이스 POS");
        this.adminWindow = adminWindow;
        setSize(1366, 860);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);   // 화면 가운데

        center.add(new JLabel("", SwingConstants.CENTER), "처음");   // 처음 화면은 비워 둔다
        center.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(center, BorderLayout.CENTER);
        add(makeSide(), BorderLayout.WEST);

        if (adminWindow) {
            setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    closeAdmin();
                }
            });
            add(makeAdminTop(), BorderLayout.NORTH);
        } else {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);   // 직원 창의 X로 프로그램 종료
            center.add(makeClosedScreen(), "출근 전");
            add(makeStaffTop(), BorderLayout.NORTH);
            showWorkers();
            if (Session.isLoggedIn()) cards.show(center, "처음");
            // 5초마다 조리중인 주문 수를 센다 (키오스크 주문도 여기서 보인다)
            new Timer(5000, e -> countCooking()).start();
            countCooking();
        }

        // ---- 두 창 연동 ----
        // 다른 창(관리자 창 ↔ 직원 창)에서 이 창으로 오면 지금 화면을 다시 읽는다
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                Window from = e.getOppositeWindow();
                if (from == null || from.getOwner() != PosMainFrame.this) refreshCurrent();
            }
        });
        // 뒤에 있는 창(지금 쓰지 않는 창)은 3초마다 다시 읽는다
        new Timer(3000, e -> {
            if (isShowing() && !isFocused() && !hasOpenDialog()) refreshCurrent();
        }).start();
    }

    /** 직원 창 맨 위: 로고 + (가운데) 조리중 주문 + (오른쪽) 근무 중인 직원, 출근·퇴근 */
    private JPanel makeStaffTop() {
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

    /** 관리자 창 맨 위: 남색 로고 줄 + (오른쪽) 관리자 이름, [관리자 창 닫기] */
    private JPanel makeAdminTop() {
        workerLabel.setForeground(Color.WHITE);
        workerLabel.setFont(Theme.font(Font.BOLD, 17f));
        workerLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JButton closeButton = Theme.danger(new JButton("관리자 창 닫기"));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(workerLabel);
        right.add(closeButton);
        closeButton.addActionListener(e -> closeAdmin());
        JPanel bar = Theme.logoBar("DICE 관리자", "다이스 보드게임 카페 관리", right);
        bar.setBackground(Theme.ADMIN);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, Theme.ADMIN_DARK),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        return bar;
    }

    /** 왼쪽 메뉴. 직원 창은 맨 아래에 [관리자 창 열기] */
    private JPanel makeSide() {
        JLabel title = new JLabel(adminWindow ? "관리자 화면" : "직원 화면");
        title.setFont(Theme.font(Font.BOLD, 14f));
        title.setForeground(Theme.MUTED);
        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        box.add(title, BorderLayout.NORTH);
        box.add(menu, BorderLayout.CENTER);
        menu.setOpaque(false);

        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(220, 0));
        side.setBackground(adminWindow ? new Color(0xE1E5EE) : new Color(0xE2E9E6));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE),
                BorderFactory.createEmptyBorder(12, 10, 12, 10)));
        JPanel menuTop = new JPanel(new BorderLayout());   // 버튼이 위에서부터 쌓이게
        menuTop.setOpaque(false);
        menuTop.add(box, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(menuTop);       // 창이 작으면 메뉴만 스크롤
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        side.add(scroll, BorderLayout.CENTER);
        if (!adminWindow) {
            adminButton.setPreferredSize(new Dimension(180, 52));
            side.add(adminButton, BorderLayout.SOUTH);
            adminButton.addActionListener(e -> openAdmin());
        }
        return side;
    }

    /** 아무도 출근하지 않았을 때 직원 창 가운데에 보이는 화면 */
    private JPanel makeClosedScreen() {
        JLabel title = new JLabel("근무 중인 직원이 없습니다", SwingConstants.CENTER);
        title.setFont(Theme.font(Font.BOLD, 26f));
        JButton inButton = Theme.primary(Theme.big("출근", 22f));
        inButton.setPreferredSize(new Dimension(220, 70));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttons.setOpaque(false);
        buttons.add(inButton);
        JPanel box = new JPanel(new GridLayout(2, 1, 0, 16));
        box.add(title);
        box.add(buttons);
        Theme.card(box, 36);
        JPanel p = new JPanel(new GridBagLayout());   // 가운데에 모은다
        p.add(box);
        inButton.addActionListener(e -> clockIn());
        return p;
    }

    /** 팀원 화면을 이 창에 붙이고 왼쪽에 버튼을 만든다 */
    public void addScreen(String name, JPanel screen) {
        center.add(screen, name);
        screens.put(name, screen);
        JButton button = new JButton(name);
        button.setPreferredSize(new Dimension(180, 46));
        button.addActionListener(e -> open(name));
        menu.add(button);
        menuButtons.add(button);
        buttonsByName.put(name, button);
        button.setEnabled(adminWindow || Session.isLoggedIn());
        revalidate();
    }

    /** 직원 창이 [관리자 창 열기]로 띄울 관리자 창을 정해 둔다 */
    public void setAdminFrame(PosMainFrame adminFrame) {
        this.adminFrame = adminFrame;
    }

    private void open(String name) {
        if (!adminWindow && !Session.isLoggedIn()) return;
        currentName = name;
        refreshCurrent();   // 열 때마다 DB를 다시 읽는다
        markCurrent(buttonsByName.get(name));
        cards.show(center, name);
    }

    /** 지금 보고 있는 화면만 DB에서 다시 읽는다 */
    private void refreshCurrent() {
        if (currentName == null) return;
        JPanel screen = screens.get(currentName);
        if (screen instanceof Refreshable) ((Refreshable) screen).refresh();
    }

    /** 이 창이 띄운 팝업(확인창, 결제창 등)이 열려 있으면 true. 그동안은 자동으로 다시 읽지 않는다 */
    private boolean hasOpenDialog() {
        for (Window w : getOwnedWindows()) {
            if (w.isShowing()) return true;
        }
        return false;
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

    /** [관리자 창 열기]: 관리자 확인을 통과하면 관리자 창을 띄운다. 이미 떠 있으면 앞으로 가져온다. */
    private void openAdmin() {
        if (adminFrame == null) return;
        if (!adminFrame.isVisible()) {
            StaffDTO admin = CheckDialog.show(this, CheckDialog.ADMIN);
            if (admin == null) return;   // 관리자 확인 실패
            Session.unlockAdmin(admin.getStaffId());
            adminFrame.workerLabel.setText("관리자: " + admin.getName());
            adminFrame.setVisible(true);
        }
        adminFrame.toFront();
        adminFrame.refreshCurrent();
    }

    /** 관리자 창을 닫는다 (직원 창은 그대로) */
    private void closeAdmin() {
        Session.lockAdmin();
        setVisible(false);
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
            markCurrent(null);
            currentName = null;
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

    /** 퇴근을 기록한다. 근무 중인 직원이 아무도 없으면 POS를 종료한다 (관리자 창도 같이 닫힌다). */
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
                open(e.getKey());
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
