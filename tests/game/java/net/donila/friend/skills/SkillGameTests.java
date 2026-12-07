package net.donila.friend.skills;

import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class SkillGameTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "profiles")
    public void legacyProfileMigration(TestContext context) {
        NbtCompound old = new NbtCompound();
        old.putInt("опытБоя", 17);
        old.putInt("очкиБоя", 4);
        old.putLong("прожито", 12345L);
        WorldSkills root = WorldSkills.load(old, context.getWorld().getRegistryManager());
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        WorldSkills a = root.профиль(first);
        WorldSkills b = root.профиль(second);
        context.assertTrue(a.опытБоя == 17 && a.очкиБоя == 4 && a.прожито == 12345L,
                "legacy progress not migrated");
        context.assertTrue(b.опытБоя != 17 && b.очкиБоя != 4, "legacy progress duplicated");
        NbtCompound saved = root.writeNbt(new NbtCompound(), context.getWorld().getRegistryManager());
        WorldSkills reload = WorldSkills.load(saved, context.getWorld().getRegistryManager());
        context.assertTrue(reload.профиль(first).опытБоя == 17, "saved owner profile lost");
        context.assertTrue(reload.профиль(second).опытБоя != 17, "saved owner profiles mixed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBranchAward")
    public void entityAwardSelectsOwnerAndRestoresOuterProfile(TestContext context) {
        var who = net.donila.friend.entity.ModEntities.BORYA.create(context.getWorld());
        context.assertTrue(who != null, "companion creation failed");
        UUID owner = UUID.randomUUID(), outer = UUID.randomUUID();
        who.хозяин(owner);
        WorldSkills.под(outer);
        try {
            int before = BranchPoints.очки("garden");
            BranchPoints.заработать(who, "garden", 2);
            context.assertTrue(outer.equals(WorldSkills.чей()) && BranchPoints.очки("garden") == before,
                    "award mutated outer profile");
            WorldSkills.под(owner);
            try {
                context.assertTrue(BranchPoints.очки("garden") == 2, "owner did not receive award");
                BranchPoints.заработать("garden", Integer.MAX_VALUE);
                context.assertTrue(BranchPoints.очки("garden") == Integer.MAX_VALUE, "branch points overflowed");
            } finally { WorldSkills.назад(); }
        } finally { WorldSkills.назад(); }
        context.complete();
    }
}
