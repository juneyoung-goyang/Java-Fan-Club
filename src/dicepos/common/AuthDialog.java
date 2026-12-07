package dicepos.common;

import dicepos.staff.CheckDialog;
import dicepos.staff.StaffDTO;
import java.awt.Component;

public class AuthDialog {
    public static boolean confirmAdmin(Component parent) {
        StaffDTO admin = CheckDialog.show(parent, CheckDialog.ADMIN);
        if (admin == null) return false;
        Session.unlockAdmin(admin.getStaffId());
        return true;
    }
}
