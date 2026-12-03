package dicepos.main;

import dicepos.common.Theme;
import javax.swing.SwingUtilities;

/** POS 프로그램을 시작하는 곳 (④ 박준영) */
public class PosMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply();
            PosMainFrame staff = new PosMainFrame(false);
            staff.addScreen("테이블 현황", new dicepos.table.TableStatusPanel());
            staff.addScreen("손님 주문받기", new dicepos.order.OrderPanel());
            staff.addScreen("결제 내역", new dicepos.payment.PaymentHistoryPanel());
            staff.addScreen("회원 관리", new dicepos.member.MemberPanel());
            staff.addScreen("게임 대여·예약", new dicepos.game.GameRentalPanel());

            PosMainFrame admin = new PosMainFrame(true);
            admin.addScreen("직원 관리", new dicepos.staff.StaffPanel());
            admin.addScreen("근무·급여 관리", new dicepos.staff.WorkSalaryPanel());
            admin.addScreen("매출 관리", new dicepos.staff.SalesPanel());
            admin.addScreen("게임 관리", new dicepos.game.GamePanel());
            admin.addScreen("메뉴 관리", new dicepos.menu.MenuPanel());
            admin.addScreen("발주 관리", new dicepos.menu.PurchaseOrderPanel());
            admin.addScreen("테이블 설정", new dicepos.table.TableSettingPanel());
            admin.addScreen("이용 요금 설정", new dicepos.table.FeeSettingPanel());

            staff.setAdminFrame(admin);
            staff.setVisible(true);
        });
    }
}
