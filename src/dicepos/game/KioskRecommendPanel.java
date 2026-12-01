package dicepos.game;

import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.main.KioskFrame;
import dicepos.main.KioskScreen;
import dicepos.table.TableUsageDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

/** [키오스크] 게임 추천 · 대여 신청 · 예약 (③ 김은별) */
public class KioskRecommendPanel extends JPanel implements KioskScreen {
    private final KioskFrame kiosk;
    private final JSpinner peopleSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 6, 1));   // 모든 방 최대 6명
    private final JSlider difficultySlider = new JSlider(1, 5, 3);
    private final JLabel starLabel = new JLabel();
    private final ButtonGroup timeGroup = new ButtonGroup();
    private final ButtonGroup genreGroup = new ButtonGroup();
    private static final int PAGE_SIZE = 6;   // 한 페이지에 결과 6개
    private final JPanel resultGrid = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JButton prevButton = new JButton("< 이전");
    private final JButton nextButton = new JButton("다음 >");
    private final JLabel pageLabel = new JLabel(" ");
    private List<GameDTO> results = new java.util.ArrayList<>();
    private int page = 0;
    private final JLabel pastLabel = new JLabel(" ");
    private final GameDAO gameDAO = new GameDAO();
    private final GameRentalDAO rentalDAO = new GameRentalDAO();
    private final RecommendDAO recommendDAO = new RecommendDAO();
    private TableUsageDTO usage;
    private int maxMinutes = 0;      // 0 = 상관없음
    private String genre = "전체";

    public KioskRecommendPanel(KioskFrame kiosk) {
        super(new BorderLayout(12, 12));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // 조건 고르기 (손가락으로 누르기 좋게 크게)
        JPanel timeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addToggle(timeRow, timeGroup, "상관없음", true, () -> maxMinutes = 0);
        addToggle(timeRow, timeGroup, "30분 이하", false, () -> maxMinutes = 30);
        addToggle(timeRow, timeGroup, "60분 이하", false, () -> maxMinutes = 60);
        JPanel genreRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addToggle(genreRow, genreGroup, "전체", true, () -> genre = "전체");
        for (String g : GamePanel.GENRES) addToggle(genreRow, genreGroup, g, false, () -> genre = g);
        JPanel diffRow = new JPanel(new BorderLayout(10, 0));
        diffRow.add(difficultySlider, BorderLayout.CENTER);
        diffRow.add(starLabel, BorderLayout.EAST);
        difficultySlider.setPreferredSize(new Dimension(320, 40));
        difficultySlider.setOpaque(false);
        starLabel.setFont(Theme.font(Font.BOLD, 20f));
        starLabel.setForeground(Theme.BRAND_DARK);
        difficultySlider.addChangeListener(e -> starLabel.setText(GamePanel.stars(difficultySlider.getValue()) + " 이하"));
        starLabel.setText(GamePanel.stars(difficultySlider.getValue()) + " 이하");

        // 인원: [-] 숫자 [+]  (값은 peopleSpinner 모델에 그대로 저장)
        JButton minus = Theme.big("-", 24f);
        JButton plus = Theme.big("+", 24f);
        minus.setPreferredSize(new Dimension(60, 48));
        plus.setPreferredSize(new Dimension(60, 48));
        JLabel peopleLabel = new JLabel(peopleSpinner.getValue() + "명", SwingConstants.CENTER);
        peopleLabel.setFont(Theme.font(Font.BOLD, 24f));
        peopleLabel.setPreferredSize(new Dimension(80, 52));
        peopleSpinner.addChangeListener(e -> peopleLabel.setText(peopleSpinner.getValue() + "명"));
        minus.addActionListener(e -> {
            Object prev = peopleSpinner.getModel().getPreviousValue();
            if (prev != null) peopleSpinner.setValue(prev);
        });
        plus.addActionListener(e -> {
            Object next = peopleSpinner.getModel().getNextValue();
            if (next != null) peopleSpinner.setValue(next);
        });
        JPanel peopleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        peopleRow.add(minus);
        peopleRow.add(peopleLabel);
        peopleRow.add(plus);

        // 왼쪽 칸은 제목, 오른쪽 칸은 고르는 버튼
        JPanel conditions = new JPanel(new java.awt.GridBagLayout());
        String[] titles = {"인원", "난이도", "플레이 시간", "장르"};
        JPanel[] rows = {peopleRow, diffRow, timeRow, genreRow};
        for (int i = 0; i < titles.length; i++) {
            java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
            c.gridy = i;
            c.anchor = java.awt.GridBagConstraints.WEST;
            c.insets = new java.awt.Insets(3, 4, 3, 18);
            JLabel t = new JLabel(titles[i]);
            t.setFont(Theme.font(Font.BOLD, 20f));
            conditions.add(t, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = java.awt.GridBagConstraints.HORIZONTAL;
            c.insets = new java.awt.Insets(3, 0, 3, 0);
            rows[i].setOpaque(false);
            conditions.add(rows[i], c);
        }
        conditions.setOpaque(false);

        JLabel question = new JLabel("어떤 게임을 찾으세요?");
        question.setFont(Theme.font(Font.BOLD, 24f));
        question.setForeground(Theme.BRAND_DARK);
        JButton searchButton = Theme.primary(Theme.big("추천받기", 24f));
        searchButton.setPreferredSize(new Dimension(200, 110));
        JPanel searchHolder = new JPanel(new java.awt.GridBagLayout());   // 버튼을 세로 가운데에
        searchHolder.setOpaque(false);
        searchHolder.add(searchButton);
        JPanel north = new JPanel(new BorderLayout(16, 8));
        north.add(question, BorderLayout.NORTH);
        north.add(conditions, BorderLayout.CENTER);
        north.add(searchHolder, BorderLayout.EAST);
        Theme.card(north, 16);

        // 결과: 한 페이지에 6개 (3 x 2), 아래 [이전] [다음]
        resultGrid.setOpaque(false);
        JPanel resultHolder = new JPanel(new BorderLayout());
        resultHolder.add(resultGrid, BorderLayout.NORTH);
        pageLabel.setFont(Theme.font(Font.BOLD, 18f));
        prevButton.setPreferredSize(new Dimension(130, 52));
        nextButton.setPreferredSize(new Dimension(130, 52));
        JPanel pager = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        pager.add(prevButton);
        pager.add(pageLabel);
        pager.add(nextButton);
        pastLabel.setForeground(Theme.MUTED);
        JPanel south = new JPanel(new BorderLayout());
        south.add(pastLabel, BorderLayout.NORTH);
        south.add(pager, BorderLayout.CENTER);

        add(north, BorderLayout.NORTH);
        add(resultHolder, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> recommend());
        prevButton.addActionListener(e -> showPage(page - 1));
        nextButton.addActionListener(e -> showPage(page + 1));
        showPager();
    }

    private void addToggle(JPanel row, ButtonGroup group, String text, boolean selected, Runnable onSelect) {
        JToggleButton b = new JToggleButton(text, selected);
        b.setFont(Theme.font(Font.BOLD, 18f));
        b.setPreferredSize(new Dimension(Math.max(86, text.length() * 20 + 40), 48));
        b.addActionListener(e -> onSelect.run());
        group.add(b);
        row.add(b);
    }

    @Override
    public void start(TableUsageDTO usage) {
        this.usage = usage;
        peopleSpinner.setValue(usage.getPeople());
        results = new java.util.ArrayList<>();
        showMessage("조건을 고르고 [추천받기]를 누르세요.");
        // 회원이면 지난 방문 때 추천받은 게임도 보여 준다
        pastLabel.setText(" ");
        if (usage.getMemberId() != null) {
            try {
                List<String> past = recommendDAO.pastGames(usage.getMemberId(), usage.getUsageId());
                if (!past.isEmpty()) pastLabel.setText("지난 방문 때 추천받은 게임: " + String.join(", ", past));
            } catch (SQLException e) {
                // 지난 기록은 못 불러와도 추천은 할 수 있다
            }
        }
    }

    @Override
    public void stop() {
    }

    private void recommend() {
        try {
            int people = (Integer) peopleSpinner.getValue();
            results = gameDAO.recommend(people, difficultySlider.getValue(), maxMinutes, genre);
            if (results.isEmpty()) {
                showMessage("조건에 맞는 게임이 없습니다. 난이도나 시간 조건을 바꿔 보세요.");
                return;
            }
            for (GameDTO g : results) {
                recommendDAO.insert(usage.getUsageId(), usage.getMemberId(), g.getGameId());   // 추천 기록 남기기
            }
            showPage(0);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
    }

    /** 결과 대신 안내 문구 한 줄 */
    private void showMessage(String text) {
        resultGrid.removeAll();
        resultGrid.setLayout(new GridLayout(1, 1));   // 안내 문구는 한 줄 전체를 쓴다
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 20f));
        l.setForeground(Theme.MUTED);
        resultGrid.add(l);
        resultGrid.revalidate();
        resultGrid.repaint();
        page = 0;
        showPager();
    }

    /** newPage번째 페이지의 결과 카드(최대 6개)를 보여 준다 */
    private void showPage(int newPage) {
        int pages = (results.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        if (newPage < 0 || newPage >= pages) return;
        page = newPage;
        resultGrid.removeAll();
        resultGrid.setLayout(new GridLayout(0, 3, 14, 14));   // 카드는 한 줄에 3개
        try {
            for (int i = page * PAGE_SIZE; i < Math.min(results.size(), (page + 1) * PAGE_SIZE); i++) {
                GameDTO g = results.get(i);
                resultGrid.add(makeCard(g, rentalDAO.available(g.getGameId())));
            }
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
        resultGrid.revalidate();
        resultGrid.repaint();
        showPager();
    }

    private void showPager() {
        int pages = (results.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        pageLabel.setText(pages == 0 ? " " : (page + 1) + " / " + pages);
        prevButton.setEnabled(page > 0);
        nextButton.setEnabled(page < pages - 1);
    }

    /** 추천 결과 카드 */
    private JPanel makeCard(GameDTO g, int available) {
        JLabel name = new JLabel(g.getName());
        name.setFont(Theme.font(Font.BOLD, 22f));
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 2));
        info.setOpaque(false);
        info.add(name);
        info.add(new JLabel(g.getGenre() + " · " + g.getMinPlayer() + "~" + g.getMaxPlayer() + "명 · " + g.getPlayMin() + "분 · "
                + GamePanel.stars(g.getDifficulty())));
        JLabel state = new JLabel(available > 0 ? "현재 재고: " + available + "개" : "현재 재고: 0개 (예약 가능)");
        state.setFont(Theme.font(Font.BOLD, 16f));
        state.setForeground(available > 0 ? Theme.BRAND_DARK : new Color(0xB5651D));
        info.add(state);

        JButton choose = Theme.primary(Theme.big("이 게임 할래요", 18f));
        choose.addActionListener(e -> {
            // 재고가 없으면 예약할지 먼저 묻는다
            if (available <= 0 && !UIUtil.confirm(this, g.getName() + "은(는) 지금 모두 대여 중입니다.\n예약하시겠습니까?")) return;
            choose(g);
        });

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(available > 0 ? new Color(0xEEF8F2) : new Color(0xFFF4E3));
        card.add(info, BorderLayout.CENTER);
        card.add(choose, BorderLayout.SOUTH);
        Theme.card(card, 12);
        return card;
    }

    /** 대여 가능하면 '대여중', 모두 나가 있으면 '예약'으로 신청한다 */
    private void choose(GameDTO g) {
        try {
            if (rentalDAO.isDuplicate(usage.getUsageId(), g.getGameId())) {
                UIUtil.warn(this, "이미 대여했거나 예약한 게임입니다.");
                return;
            }
            int rentalId = rentalDAO.request(g.getGameId(), usage.getUsageId());
            recommendDAO.markChosen(usage.getUsageId(), g.getGameId());
            if ("대여중".equals(rentalDAO.findStatus(rentalId))) {
                UIUtil.info(this, g.getName() + " 대여 신청 완료!\n진열장 " + g.getLocation() + " 칸에서 가져가세요.");
            } else {
                UIUtil.info(this, g.getName() + " 예약 완료!\n대기 " + rentalDAO.queuePosition(rentalId)
                        + "번째입니다. 반납되면 직원이 불러 드립니다.");
            }
            kiosk.showHome();
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
    }
}
