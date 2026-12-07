package dicepos.game;

import java.time.LocalDateTime;

// game_rental 한 줄 (③ 김은별)
public class GameRentalDTO {
    int rentalId;
    int gameId;
    int usageId;
    String status;
    LocalDateTime requestTime;
    LocalDateTime startTime;
    LocalDateTime returnTime;

    public GameRentalDTO(int rentalId, int gameId, int usageId, String status, LocalDateTime requestTime, LocalDateTime startTime, LocalDateTime returnTime) {
        this.rentalId = rentalId;
        this.gameId = gameId;
        this.usageId = usageId;
        this.status = status;
        this.requestTime = requestTime;
        this.startTime = startTime;
        this.returnTime = returnTime;
    }

    public int getRentalId() {
        return rentalId;
    }

    public int getGameId() {
        return gameId;
    }

    public int getUsageId() {
        return usageId;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getRequestTime() {
        return requestTime;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getReturnTime() {
        return returnTime;
    }
}
