package dicepos.menu;

// purchase_order_detail 한 줄 (④ 박준영)
public class PurchaseDetailDTO {
    int poDetailId;
    int poId;
    String itemType;
    Integer menuId;
    Integer gameId;
    int qty;
    int unitCost;
    int amount;

    public PurchaseDetailDTO(int poDetailId, int poId, String itemType, Integer menuId, Integer gameId, int qty, int unitCost, int amount) {
        this.poDetailId = poDetailId;
        this.poId = poId;
        this.itemType = itemType;
        this.menuId = menuId;
        this.gameId = gameId;
        this.qty = qty;
        this.unitCost = unitCost;
        this.amount = amount;
    }

    public int getPoDetailId() {
        return poDetailId;
    }

    public int getPoId() {
        return poId;
    }

    public String getItemType() {
        return itemType;
    }

    public Integer getMenuId() {
        return menuId;
    }

    public Integer getGameId() {
        return gameId;
    }

    public int getQty() {
        return qty;
    }

    public int getUnitCost() {
        return unitCost;
    }

    public int getAmount() {
        return amount;
    }
}
