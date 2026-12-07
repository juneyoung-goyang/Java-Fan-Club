package dicepos.table;

// cafe_table 한 줄 (⑤ 서윤채)
public class CafeTableDTO {
    int tableNo;
    String tableName;
    int capacity;
    boolean isActive;

    public CafeTableDTO(int tableNo, String tableName, int capacity, boolean isActive) {
        this.tableNo = tableNo;
        this.tableName = tableName;
        this.capacity = capacity;
        this.isActive = isActive;
    }

    public int getTableNo() {
        return tableNo;
    }

    public String getTableName() {
        return tableName;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isActive() {
        return isActive;
    }
}
