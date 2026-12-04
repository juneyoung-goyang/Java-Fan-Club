package dicepos.order;

import java.time.LocalDateTime;

/** orders (주문) 한 줄을 담는 그릇 */
public class OrderDTO {
    int orderId;
    int usageId;
    Integer staffId;
    String channel;
    LocalDateTime orderTime;
    int totalAmount;
    String status;

    public OrderDTO(int orderId, int usageId, Integer staffId, String channel, LocalDateTime orderTime, int totalAmount, String status) {
        this.orderId = orderId;
        this.usageId = usageId;
        this.staffId = staffId;
        this.channel = channel;
        this.orderTime = orderTime;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public int getOrderId() {
        return orderId;
    }

    public int getUsageId() {
        return usageId;
    }

    public Integer getStaffId() {
        return staffId;
    }

    public String getChannel() {
        return channel;
    }

    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public String getStatus() {
        return status;
    }
}
