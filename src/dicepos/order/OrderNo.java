package dicepos.order;

/** 주문 번호 표시: 직원(POS) 주문은 A-001, 키오스크 주문은 B-001 (⑥ 김하진) */
public class OrderNo {
    public static String of(String channel, int orderId) {
        return ("POS".equals(channel) ? "A-" : "B-") + String.format("%03d", orderId);
    }
}
