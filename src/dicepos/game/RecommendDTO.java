package dicepos.game;

import java.time.LocalDateTime;

// recommend 한 줄 (③ 김은별)
public class RecommendDTO {
    int recId;
    int usageId;
    Integer memberId;
    int gameId;
    LocalDateTime recTime;
    boolean chosen;

    public RecommendDTO(int recId, int usageId, Integer memberId, int gameId, LocalDateTime recTime, boolean chosen) {
        this.recId = recId;
        this.usageId = usageId;
        this.memberId = memberId;
        this.gameId = gameId;
        this.recTime = recTime;
        this.chosen = chosen;
    }

    public int getRecId() {
        return recId;
    }

    public int getUsageId() {
        return usageId;
    }

    public Integer getMemberId() {
        return memberId;
    }

    public int getGameId() {
        return gameId;
    }

    public LocalDateTime getRecTime() {
        return recTime;
    }

    public boolean isChosen() {
        return chosen;
    }
}
