package dicepos.main;

import dicepos.table.TableUsageDTO;

// 키오스크 창에 붙는 화면이 구현 (③ 김은별)
public interface KioskScreen {
    void start(TableUsageDTO usage);

    void stop();
}
