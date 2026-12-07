package dicepos.main;

import dicepos.common.Refreshable;
import dicepos.common.Session;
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
import javax.swing.UIManager;

public class PosMainFrame extends JFrame {
    final boolean adminWindow;
    final CardLayout cards = new CardLayout();
    final JPanel center = new JPanel(cards);
    final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 6));
    final JLabel workerLabel = new JLabel();
    final JButton adminButton = new JButton("관리자 창 열기");
    final JButton cookingButton = new JButton("조리중 주문 0건");
    final List<JButton> menuButtons = new ArrayList<>();
    final Map<String, JPanel> screens = new HashMap<>();
    final Map<String, JButton> buttonsByName = new HashMap<>();
    final WorkLogDAO workLogDAO = new WorkLogDAO();
    JButton currentButton;
    String currentName;
    PosMainFrame adminFrame;

    public PosMainFrame(boolean adminWindow) {
        super(adminWindow ? "다이스 POS - 관리자" : "다이스 POS");
        this.adminWindow = adminWindow;
        setSize(1366, 860);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);

        center.add(new JLabel("", SwingConstants.CENTER), "처음");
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
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            center.add(makeClosedScreen(), "출근 전");
            add(makeStaffTop(), BorderLayout.NORTH);
            showWorkers();
            if (Session.isLoggedIn()) cards.show(center, "처음");
            new Timer(5000, e -> countCooking()).start();
            countCooking();
        }

        // 두 창 연동
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                Window from = e.getOppositeWindow();
                if (from == null || from.getOwner() != PosMainFrame.this) refreshCurrent();
            }
        });
        // 뒤에 있는 창은 3초마다 다시 읽는다
        new Timer(3000, e -> {
            if (isShowing() && !isFocused() && !hasOpenDialog()) refreshCurrent();
        }).start();
    }

    JPanel makeStaffTop() {
        workerLabel.setForeground(Color.BLACK);
        workerLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 17));
        workerLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JButton inButton = new JButton("출근");
        JButton outButton = new JButton("퇴근");
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(workerLabel);
        right.add(inButton);
        right.add(outButton);

        cookingButton.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
        cookingButton.setPreferredSize(new Dimension(230, 48));
        JPanel middle = new JPanel(new GridBagLayout());
        middle.add(cookingButton);

        inButton.addActionListener(e -> clockIn());
        outButton.addActionListener(e -> clockOut());
        cookingButton.addActionListener(e -> openAllOrders());
        return UIUtil.logoBar("DICE POS", "다이스 보드게임 카페", middle, right);
    }

    JPanel makeAdminTop() {
        workerLabel.setForeground(Color.BLACK);
        workerLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 17));
        workerLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JButton closeButton = new JButton("관리자 창 닫기");
        closeButton.setBackground(Color.RED);
        closeButton.setForeground(Color.WHITE);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(workerLabel);
        right.add(closeButton);
        closeButton.addActionListener(e -> closeAdmin());
        JPanel bar = UIUtil.logoBar("DICE 관리자", "다이스 보드게임 카페 관리", right);
        bar.setBackground(new Color(0xEEEEEE));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, Color.GRAY),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        return bar;
    }

    JPanel makeSide() {
        JLabel title = new JLabel(adminWindow ? "관리자 화면" : "직원 화면");
        title.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        title.setForeground(Color.GRAY);
        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        box.add(title, BorderLayout.NORTH);
        box.add(menu, BorderLayout.CENTER);
        menu.setOpaque(false);

        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(220, 0));
        side.setBackground(new Color(0xE4E4E4));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(12, 10, 12, 10)));
        JPanel menuTop = new JPanel(new BorderLayout());
        menuTop.setOpaque(false);
        menuTop.add(box, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(menuTop);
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

    JPanel makeClosedScreen() {
        JLabel title = new JLabel("근무 중인 직원이 없습니다", SwingConstants.CENTER);
        title.setFont(new Font(Font.DIALOG, Font.BOLD, 26));
        JButton inButton = UIUtil.bigButton("출근", 22);
        inButton.setPreferredSize(new Dimension(220, 70));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttons.setOpaque(false);
        buttons.add(inButton);
        JPanel box = new JPanel(new GridLayout(2, 1, 0, 16));
        box.add(title);
        box.add(buttons);
        UIUtil.card(box, 36);
        JPanel p = new JPanel(new GridBagLayout());
        p.add(box);
        inButton.addActionListener(e -> clockIn());
        return p;
    }

    // 팀원 화면을 붙이고 왼쪽에 버튼을 만든다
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

    public void setAdminFrame(PosMainFrame adminFrame) {
        this.adminFrame = adminFrame;
    }

    void open(String name) {
        if (!adminWindow && !Session.isLoggedIn()) return;
        currentName = name;
        refreshCurrent();
        markCurrent(buttonsByName.get(name));
        cards.show(center, name);
    }

    void refreshCurrent() {
        if (currentName == null) return;
        JPanel screen = screens.get(currentName);
        if (screen instanceof Refreshable) ((Refreshable) screen).refresh();
    }

    boolean hasOpenDialog() {
        for (Window w : getOwnedWindows()) {
            if (w.isShowing()) return true;
        }
        return false;
    }

    void markCurrent(JButton button) {
        if (currentButton != null) {
            currentButton.setBackground(UIManager.getColor("Button.background"));
        }
        currentButton = button;
        if (button != null) button.setBackground(Color.LIGHT_GRAY);
    }

    void openAdmin() {
        if (adminFrame == null) return;
        if (!adminFrame.isVisible()) {
            StaffDTO admin = CheckDialog.show(this, CheckDialog.ADMIN);
            if (admin == null) return;
            Session.unlockAdmin(admin.getStaffId());
            adminFrame.workerLabel.setText("관리자: " + admin.getName());
            adminFrame.setVisible(true);
        }
        adminFrame.toFront();
        adminFrame.refreshCurrent();
    }

    void closeAdmin() {
        Session.lockAdmin();
        setVisible(false);
    }

    void showWorkers() {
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
        String text = names.size() <= 3 ? String.join(", ", names)
                : String.join(", ", names.subList(0, 3)) + " 외 " + (names.size() - 3) + "명";
        workerLabel.setText("근무 중: " + text);
        workerLabel.setToolTipText(String.join(", ", names));
        Object[] first = onDuty.get(0);
        Session.login((Integer) first[0], (String) first[1]);
        setMenusEnabled(true);
    }

    void clockIn() {
        boolean wasClosed = !Session.isLoggedIn();
        StaffDTO s = CheckDialog.show(this, CheckDialog.CLOCK_IN);
        if (s == null) return;
        showWorkers();
        if (wasClosed && Session.isLoggedIn()) cards.show(center, "처음");
    }

    void clockOut() {
        StaffDTO s = CheckDialog.show(this, CheckDialog.CLOCK_OUT);
        if (s == null) return;
        showWorkers();
        if (!Session.isLoggedIn()) {
            UIUtil.info(this, "근무 중인 직원이 없어 POS를 종료합니다.");
            System.exit(0);
        }
    }

    void countCooking() {
        try {
            int n = new OrderDAO().countCooking();
            cookingButton.setText("조리중 주문 " + n + "건");
            if (n > 0) {
                cookingButton.setBackground(Color.RED);
                cookingButton.setForeground(Color.WHITE);
            } else {
                cookingButton.setBackground(UIManager.getColor("Button.background"));
                cookingButton.setForeground(Color.BLACK);
            }
        } catch (SQLException e) {
            // 5초마다 부르므로 오류창은 띄우지 않는다
        }
    }

    void openAllOrders() {
        if (!Session.isLoggedIn()) return;
        for (Map.Entry<String, JPanel> e : screens.entrySet()) {
            if (e.getValue() instanceof OrderPanel) {
                open(e.getKey());
                ((OrderPanel) e.getValue()).showAllOrders();
                return;
            }
        }
    }

    void setMenusEnabled(boolean enabled) {
        for (JButton b : menuButtons) b.setEnabled(enabled);
        adminButton.setEnabled(enabled);
        cookingButton.setEnabled(enabled);
    }
}
