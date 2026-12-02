package dicepos.staff;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * 매출 막대그래프. paintComponent에서 직접 그린다. (① 김재민)
 * 왼쪽 y축에 금액 눈금, 아래 x축에 날짜(일별은 "3일"처럼 일만, 월별은 "11월")를 쓴다.
 */
public class BarChart extends JPanel {
    private static final Color BAR = new Color(70, 110, 180);
    private static final Color GRID = new Color(225, 230, 235);
    private List<String> labels = new ArrayList<>();
    private List<Integer> values = new ArrayList<>();

    public BarChart() {
        setPreferredSize(new Dimension(400, 220));
        setBackground(Color.WHITE);
    }

    public void setData(List<String> labels, List<Integer> values) {
        this.labels = labels;
        this.values = values;
        repaint();   // 다시 그리기
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        FontMetrics fm = g.getFontMetrics();
        int left = 70;           // y축 금액 자리
        int right = w - 12;
        int bottom = h - 26;     // 아래 날짜 자리
        int top = 22;            // 위 금액 자리

        if (values.isEmpty()) {
            g.setColor(Color.GRAY);
            g.drawLine(left, bottom, right, bottom);
            g.drawString("조회한 기간에 결제가 없습니다.", w / 2 - 80, h / 2);
            return;
        }

        int max = 1;
        for (int v : values) max = Math.max(max, v);
        int step = niceStep(max / 4.0);                    // 눈금 간격 (1, 2, 5 × 10ⁿ)
        int axisMax = (int) Math.ceil((double) max / step) * step;

        // y축 눈금과 가로 보조선
        for (int v = 0; v <= axisMax; v += step) {
            int y = bottom - (int) ((long) v * (bottom - top) / axisMax);
            g.setColor(GRID);
            g.drawLine(left, y, right, y);
            g.setColor(Color.DARK_GRAY);
            String text = money(v);
            g.drawString(text, left - 8 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }
        g.setColor(Color.GRAY);
        g.drawLine(left, top, left, bottom);
        g.drawLine(left, bottom, right, bottom);

        int slot = (right - left) / values.size();      // 막대 하나가 쓰는 너비
        int barWidth = Math.max(4, slot * 6 / 10);
        // 날짜 글자가 겹치지 않게, 칸이 좁으면 몇 개씩 건너뛰어 쓴다
        int widest = 0;
        for (String l : labels) widest = Math.max(widest, fm.stringWidth(shortLabel(l)));
        int every = Math.max(1, (int) Math.ceil((widest + 6.0) / Math.max(1, slot)));
        for (int i = 0; i < values.size(); i++) {
            int barHeight = (int) ((long) values.get(i) * (bottom - top) / axisMax);
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = bottom - barHeight;
            g.setColor(BAR);
            g.fillRect(x, y, barWidth, barHeight);

            g.setColor(Color.DARK_GRAY);
            if (i % every == 0) {
                String label = shortLabel(labels.get(i));
                g.drawString(label, x + barWidth / 2 - fm.stringWidth(label) / 2, bottom + 16);
            }
            if (slot > 60) {
                String v = String.format("%,d", values.get(i));
                g.drawString(v, x + barWidth / 2 - fm.stringWidth(v) / 2, y - 4);
            }
        }
    }

    /** "2026-11-03" → "3일", "2026-11" → "11월" */
    private static String shortLabel(String label) {
        String[] parts = label.split("-");
        if (parts.length == 3) return Integer.parseInt(parts[2]) + "일";
        if (parts.length == 2) return Integer.parseInt(parts[1]) + "월";
        return label;
    }

    /** y축 금액: 1만 원 이상은 "50만", "1,200만"처럼 */
    private static String money(int v) {
        if (v >= 10_000) return String.format("%,d만", v / 10_000);
        return String.format("%,d", v);
    }

    /** 대략 raw 크기의 보기 좋은 눈금 간격 (1, 2, 5, 10, 20, 50 …) */
    private static int niceStep(double raw) {
        if (raw <= 1) return 1;
        double pow = Math.pow(10, Math.floor(Math.log10(raw)));
        double n = raw / pow;
        double nice = n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10;
        return (int) (nice * pow);
    }
}
