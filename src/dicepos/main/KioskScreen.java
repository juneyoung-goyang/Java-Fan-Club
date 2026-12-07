package dicepos.main;

import dicepos.table.TableUsageDTO;

public interface KioskScreen {
    void start(TableUsageDTO usage);

    void stop();
}
