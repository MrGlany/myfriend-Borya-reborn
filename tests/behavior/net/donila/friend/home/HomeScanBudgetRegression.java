package net.donila.friend.home;

public final class HomeScanBudgetRegression {
    public static void main(String[] args) {
        HomeScanBudget<Object> budget = new HomeScanBudget<>();
        Object[] owners = {new Object(), new Object(), new Object(), new Object(), new Object()};
        int[] counts = new int[owners.length];
        for (int tick = 0; tick < 40; tick++) {
            int slices = 0;
            for (int i = 0; i < owners.length; i++) if (budget.allow(owners[i], tick)) {
                counts[i]++; slices++;
                if (budget.allow(owners[i], tick)) throw new AssertionError("same owner granted twice");
            }
            if (slices > 2) throw new AssertionError("global budget exceeded");
        }
        for (int count : counts) if (count < 5) throw new AssertionError("starved owner");
        for (int i = 0; i < 4; i++) budget.release(owners[i]);
        if (!budget.allow(owners[4], 41)) throw new AssertionError("released owners block queue");
        System.out.println("HomeScanBudget regression passed");
    }
}
