package net.donila.friend.net;
import java.util.UUID;

public final class AccessRegression {
    public static void run() {
        UUID owner = UUID.randomUUID(), stranger = UUID.randomUUID();
        check(BoryaAccess.authorized(owner, owner, true, true));
        check(!BoryaAccess.authorized(stranger, owner, true, true));
        check(!BoryaAccess.authorized(owner, null, true, true));
        check(!BoryaAccess.authorized(owner, owner, false, true));
        check(!BoryaAccess.authorized(owner, owner, true, false));
        check(!BoryaAccess.authorized(null, owner, true, true));
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("ownership regression");
    }
}
