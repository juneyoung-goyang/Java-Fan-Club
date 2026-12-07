package dicepos.common;

// 근무 중인 직원과 관리자 번호 기억 (① 김재민)
public class Session {
    static int staffId = 0;
    static String staffName = "";
    static int adminId = 0;

    public static void login(int id, String name) {
        staffId = id;
        staffName = name;
    }

    public static void logout() {
        staffId = 0;
        staffName = "";
        adminId = 0;
    }

    public static boolean isLoggedIn() { return staffId != 0; }
    public static int getStaffId() { return staffId; }
    public static String getName() { return staffName; }

    public static boolean isAdminUnlocked() { return adminId != 0; }
    public static int getAdminId() { return adminId; }
    public static void unlockAdmin(int id) { adminId = id; }
    public static void lockAdmin() { adminId = 0; }
}
