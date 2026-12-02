package dicepos.main;

import dicepos.common.Theme;
import javax.swing.SwingUtilities;

/**
 * POS 프로그램을 시작하는 곳 (④ 박준영). 직원 창과 관리자 창에 팀원 화면을 한 줄씩 붙인다.
 * 처음에는 직원 창만 보이고, 관리자 창은 직원 창의 [관리자 창 열기]에서 관리자 확인 후 뜬다.
 */
public class PosMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply();   // 터치용 큰 버튼·음영 (화면을 만들기 전에)
            PosMainFrame staff = new PosMainFrame(false);   // 직원 창
            staff.addScreen("테이블 현황", new dicepos.table.TableStatusPanel());       // ⑤
            staff.addScreen("손님 주문받기", new dicepos.order.OrderPanel());           // ⑥
            staff.addScreen("결제 내역", new dicepos.payment.PaymentHistoryPanel());   // ②
            staff.addScreen("회원 관리", new dicepos.member.MemberPanel());             // ②
            staff.addScreen("게임 대여·예약", new dicepos.game.GameRentalPanel());      // ③

            PosMainFrame admin = new PosMainFrame(true);    // 관리자 창
            admin.addScreen("직원 관리", new dicepos.staff.StaffPanel());                // ①
            admin.addScreen("근무·급여 관리", new dicepos.staff.WorkSalaryPanel());      // ①
            admin.addScreen("매출 관리", new dicepos.staff.SalesPanel());                // ①
            admin.addScreen("게임 관리", new dicepos.game.GamePanel());                  // ③
            admin.addScreen("메뉴 관리", new dicepos.menu.MenuPanel());                  // ④
            admin.addScreen("발주 관리", new dicepos.menu.PurchaseOrderPanel());         // ④
            admin.addScreen("테이블 설정", new dicepos.table.TableSettingPanel());       // ⑤
            admin.addScreen("이용 요금 설정", new dicepos.table.FeeSettingPanel());      // ⑤

            staff.setAdminFrame(admin);
            staff.setVisible(true);
        });
    }
}
