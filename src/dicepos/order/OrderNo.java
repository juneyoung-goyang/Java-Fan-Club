package dicepos.order;

public class OrderNo {
    public static String of(String channel, int orderId) {
        return ("POS".equals(channel) ? "A-" : "B-") + String.format("%03d", orderId);
    }
}
