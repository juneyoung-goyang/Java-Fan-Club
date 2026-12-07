package dicepos.order;

// 주문 번호: POS A-001, 키오스크 B-001 (⑥ 김하진)
public class OrderNo {
    public static String of(String channel, int orderId) {
        return ("POS".equals(channel) ? "A-" : "B-") + String.format("%03d", orderId);
    }
}
