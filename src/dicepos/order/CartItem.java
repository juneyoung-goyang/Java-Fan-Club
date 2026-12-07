package dicepos.order;

// 주문 전 장바구니 한 줄 (⑥ 김하진)
public class CartItem {
    final int menuId;
    final String name;
    final int price;
    int qty;

    public CartItem(int menuId, String name, int price, int qty) {
        this.menuId = menuId;
        this.name = name;
        this.price = price;
        this.qty = qty;
    }

    public int getMenuId() { return menuId; }
    public String getName() { return name; }
    public int getPrice() { return price; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public int getSubtotal() { return price * qty; }

    @Override
    public String toString() {
        return String.format("%s  x %d  =  %,d원", name, qty, getSubtotal());
    }
}
