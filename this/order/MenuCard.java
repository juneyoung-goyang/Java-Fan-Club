package dicepos.order;

import dicepos.common.Theme;
import dicepos.common.UIUtil;
import dicepos.menu.MenuDTO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** 키오스크 메뉴 카드 (직접 만든 JPanel). 누르는 동작은 MouseListener로 밖에서 붙인다. (⑥ 김하진) */
public class MenuCard extends JPanel {
    private final MenuDTO menu;

    public MenuCard(MenuDTO menu) {
        super(new BorderLayout(0, 6));
        this.menu = menu;
        setPreferredSize(new Dimension(180, 128));

        JLabel name = new JLabel(menu.getName(), SwingConstants.CENTER);
        name.setFont(Theme.font(Font.BOLD, 21f));
        JLabel price = new JLabel(menu.isSoldOut() ? "품절" : UIUtil.won(menu.getPrice()), SwingConstants.CENTER);
        price.setFont(Theme.font(Font.BOLD, 18f));
        add(name, BorderLayout.CENTER);
        add(price, BorderLayout.SOUTH);

        if (menu.isSoldOut()) {
            setBackground(new Color(0xE3E7E5));
            name.setForeground(Color.GRAY);
            price.setForeground(Theme.DANGER);
        } else {
            setBackground(Theme.SURFACE);
            price.setForeground(Theme.BRAND_DARK);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        Theme.card(this, 14);   // 둥근 테두리 + 그림자
    }

    public MenuDTO getMenu() {
        return menu;
    }
}
