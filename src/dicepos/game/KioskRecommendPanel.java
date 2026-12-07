package dicepos.game;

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

public class KioskRecommendPanel extends JPanel implements KioskScreen {
    final KioskFrame kiosk;
    final JSpinner peopleSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 6, 1));
    final JSlider difficultySlider = new JSlider(1, 5, 3);
    final JLabel starLabel = new JLabel();
    final ButtonGroup timeGroup = new ButtonGroup();
    final ButtonGroup genreGroup = new ButtonGroup();
    static final int PAGE_SIZE = 6;
    final JPanel resultGrid = new JPanel(new GridLayout(0, 3, 14, 14));
    final JButton prevButton = new JButton("< 이전");
    final JButton nextButton = new JButton("다음 >");
    final JLabel pageLabel = new JLabel(" ");
    List<GameDTO> results = new java.util.ArrayList<>();
    int page = 0;
    final JLabel pastLabel = new JLabel(" ");
    final GameDAO gameDAO = new GameDAO();
    final GameRentalDAO rentalDAO = new GameRentalDAO();
    final RecommendDAO recommendDAO = new RecommendDAO();
    TableUsageDTO usage;
    int maxMinutes = 0;
    String genre = "전체";

    public KioskRecommendPanel(KioskFrame kiosk) {
        super(new BorderLayout(12, 12));
        this.kiosk = kiosk;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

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
        starLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        starLabel.setForeground(Color.BLACK);
        difficultySlider.addChangeListener(e -> starLabel.setText(GamePanel.stars(difficultySlider.getValue()) + " 이하"));
        starLabel.setText(GamePanel.stars(difficultySlider.getValue()) + " 이하");

        JButton minus = UIUtil.bigButton("-", 24);
        JButton plus = UIUtil.bigButton("+", 24);
        minus.setPreferredSize(new Dimension(60, 48));
        plus.setPreferredSize(new Dimension(60, 48));
        JLabel peopleLabel = new JLabel(peopleSpinner.getValue() + "명", SwingConstants.CENTER);
        peopleLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 24));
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

        JPanel conditions = new JPanel(new java.awt.GridBagLayout());
        String[] titles = {"인원", "난이도", "플레이 시간", "장르"};
        JPanel[] rows = {peopleRow, diffRow, timeRow, genreRow};
        for (int i = 0; i < titles.length; i++) {
            java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
            c.gridy = i;
            c.anchor = java.awt.GridBagConstraints.WEST;
            c.insets = new java.awt.Insets(3, 4, 3, 18);
            JLabel t = new JLabel(titles[i]);
            t.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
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
        question.setFont(new Font(Font.DIALOG, Font.BOLD, 24));
        question.setForeground(Color.BLACK);
        JButton searchButton = UIUtil.bigButton("추천받기", 24);
        searchButton.setPreferredSize(new Dimension(200, 110));
        JPanel searchHolder = new JPanel(new java.awt.GridBagLayout());
        searchHolder.setOpaque(false);
        searchHolder.add(searchButton);
        JPanel north = new JPanel(new BorderLayout(16, 8));
        north.add(question, BorderLayout.NORTH);
        north.add(conditions, BorderLayout.CENTER);
        north.add(searchHolder, BorderLayout.EAST);
        UIUtil.card(north, 16);

        resultGrid.setOpaque(false);
        JPanel resultHolder = new JPanel(new BorderLayout());
        resultHolder.add(resultGrid, BorderLayout.NORTH);
        pageLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
        prevButton.setPreferredSize(new Dimension(130, 52));
        nextButton.setPreferredSize(new Dimension(130, 52));
        JPanel pager = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        pager.add(prevButton);
        pager.add(pageLabel);
        pager.add(nextButton);
        pastLabel.setForeground(Color.GRAY);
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

    void addToggle(JPanel row, ButtonGroup group, String text, boolean selected, Runnable onSelect) {
        JToggleButton b = new JToggleButton(text, selected);
        b.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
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
        pastLabel.setText(" ");
        if (usage.getMemberId() != null) {
            try {
                List<String> past = recommendDAO.pastGames(usage.getMemberId(), usage.getUsageId());
                if (!past.isEmpty()) pastLabel.setText("지난 방문 때 추천받은 게임: " + String.join(", ", past));
            } catch (SQLException e) {
                // 지난 기록을 못 불러와도 추천은 계속한다
            }
        }
    }

    @Override
    public void stop() {
    }

    void recommend() {
        try {
            int people = (Integer) peopleSpinner.getValue();
            results = gameDAO.recommend(people, difficultySlider.getValue(), maxMinutes, genre);
            if (results.isEmpty()) {
                showMessage("조건에 맞는 게임이 없습니다. 난이도나 시간 조건을 바꿔 보세요.");
                return;
            }
            for (GameDTO g : results) {
                recommendDAO.insert(usage.getUsageId(), usage.getMemberId(), g.getGameId());
            }
            showPage(0);
        } catch (SQLException e) {
            UIUtil.dbError(this, e);
        }
    }

    void showMessage(String text) {
        resultGrid.removeAll();
        resultGrid.setLayout(new GridLayout(1, 1));
        JLabel l = new JLabel(text);
        l.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        l.setForeground(Color.GRAY);
        resultGrid.add(l);
        resultGrid.revalidate();
        resultGrid.repaint();
        page = 0;
        showPager();
    }

    void showPage(int newPage) {
        int pages = (results.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        if (newPage < 0 || newPage >= pages) return;
        page = newPage;
        resultGrid.removeAll();
        resultGrid.setLayout(new GridLayout(0, 3, 14, 14));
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

    void showPager() {
        int pages = (results.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        pageLabel.setText(pages == 0 ? " " : (page + 1) + " / " + pages);
        prevButton.setEnabled(page > 0);
        nextButton.setEnabled(page < pages - 1);
    }

    JPanel makeCard(GameDTO g, int available) {
        JLabel name = new JLabel(g.getName());
        name.setFont(new Font(Font.DIALOG, Font.BOLD, 22));
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 2));
        info.setOpaque(false);
        info.add(name);
        info.add(new JLabel(g.getGenre() + " · " + g.getMinPlayer() + "~" + g.getMaxPlayer() + "명 · " + g.getPlayMin() + "분 · "
                + GamePanel.stars(g.getDifficulty())));
        JLabel state = new JLabel(available > 0 ? "현재 재고: " + available + "개" : "현재 재고: 0개 (예약 가능)");
        state.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        state.setForeground(available > 0 ? Color.BLACK : new Color(0xB5651D));
        info.add(state);

        JButton choose = UIUtil.bigButton("이 게임 할래요", 18);
        choose.addActionListener(e -> {
            if (available <= 0 && !UIUtil.confirm(this, g.getName() + "은(는) 지금 모두 대여 중입니다.\n예약하시겠습니까?")) return;
            choose(g);
        });

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(available > 0 ? new Color(0xEEF8F2) : new Color(0xFFF4E3));
        card.add(info, BorderLayout.CENTER);
        card.add(choose, BorderLayout.SOUTH);
        UIUtil.card(card, 12);
        return card;
    }

    void choose(GameDTO g) {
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
