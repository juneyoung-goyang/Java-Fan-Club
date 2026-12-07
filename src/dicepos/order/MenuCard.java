package dicepos.order;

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

public class MenuCard extends JPanel {
    final MenuDTO menu;

    public MenuCard(MenuDTO menu) {
        super(new BorderLayout(0, 6));
        this.menu = menu;
        setPreferredSize(new Dimension(180, 128));

        JLabel name = new JLabel(menu.getName(), SwingConstants.CENTER);
        name.setFont(new Font(Font.DIALOG, Font.BOLD, 21));
        JLabel price = new JLabel(menu.isSoldOut() ? "품절" : UIUtil.won(menu.getPrice()), SwingConstants.CENTER);
        price.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
        add(name, BorderLayout.CENTER);
        add(price, BorderLayout.SOUTH);

        if (menu.isSoldOut()) {
            setBackground(new Color(0xE3E7E5));
            name.setForeground(Color.GRAY);
            price.setForeground(Color.RED);
        } else {
            setBackground(Color.WHITE);
            price.setForeground(Color.BLACK);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        UIUtil.card(this, 14);
    }

    public MenuDTO getMenu() {
        return menu;
    }
}
