package dicepos.table;

import java.time.LocalDate;

// fee_setting 한 줄 (⑤ 서윤채)
public class FeeSettingDTO {
    int feeId;
    int baseMinutes;
    int basePrice;
    int extraUnit;
    int extraPrice;
    LocalDate applyDate;

    public FeeSettingDTO(int feeId, int baseMinutes, int basePrice, int extraUnit, int extraPrice, LocalDate applyDate) {
        this.feeId = feeId;
        this.baseMinutes = baseMinutes;
        this.basePrice = basePrice;
        this.extraUnit = extraUnit;
        this.extraPrice = extraPrice;
        this.applyDate = applyDate;
    }

    public int getFeeId() {
        return feeId;
    }

    public int getBaseMinutes() {
        return baseMinutes;
    }

    public int getBasePrice() {
        return basePrice;
    }

    public int getExtraUnit() {
        return extraUnit;
    }

    public int getExtraPrice() {
        return extraPrice;
    }

    public LocalDate getApplyDate() {
        return applyDate;
    }
}
