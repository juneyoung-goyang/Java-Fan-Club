package dicepos.common;

// 화면을 열 때마다 DB를 다시 읽는 화면이 구현 (④ 박준영)
public interface Refreshable {
    void refresh();
}
