package net.donila.friend.skills;

public final class ProfileContextRegression {
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static void main(String[] args) throws InterruptedException {
        ProfileContext<Object> context = new ProfileContext<>();
        Object world1 = new Object(), world2 = new Object();
        Object owner1 = new Object(), owner2 = new Object();
        context.select(world1, owner1);
        context.push(world1, owner2);
        context.push(world1, world1);
        check(context.current(world1) == world1, "nested root selection");
        context.pop(world1);
        check(context.current(world1) == owner2, "nested profile restore");
        context.pop(world1);
        check(context.current(world1) == owner1, "outer profile restore");
        java.util.concurrent.atomic.AtomicReference<Object> other = new java.util.concurrent.atomic.AtomicReference<>();
        Thread thread = new Thread(() -> other.set(context.current(world1)));
        thread.start();
        thread.join();
        check(other.get() == world1, "selection leaked to other thread");
        context.push(world1, owner2);
        check(context.current(world2) == world2, "old world profile leaked");
        context.pop(world2);
        check(context.current(world2) == world2, "old stack restored after world change");
        context.select(world2, owner1);
        context.clear();
        check(context.current(world2) == world2, "clear did not restore root");
        System.out.println("Skill profile context: 7 checks passed");
    }
}
