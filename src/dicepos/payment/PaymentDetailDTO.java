package dicepos.payment;

// payment_detail 한 줄 (② 송하안)
public class PaymentDetailDTO {
    int payDetailId;
    int payId;
    String itemType;
    Integer menuId;
    int qty;
    int unitPrice;
    int subtotal;

    public PaymentDetailDTO(int payDetailId, int payId, String itemType, Integer menuId, int qty, int unitPrice, int subtotal) {
        this.payDetailId = payDetailId;
        this.payId = payId;
        this.itemType = itemType;
        this.menuId = menuId;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public int getPayDetailId() {
        return payDetailId;
    }

    public int getPayId() {
        return payId;
    }

    public String getItemType() {
        return itemType;
    }

    public Integer getMenuId() {
        return menuId;
    }

    public int getQty() {
        return qty;
    }

    public int getUnitPrice() {
        return unitPrice;
    }

    public int getSubtotal() {
        return subtotal;
    }
}
