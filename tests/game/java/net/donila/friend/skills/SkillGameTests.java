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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditShownTiers")
    public void corruptedPresentationTiersCannotProduceInvalidIndex(TestContext c) {
        WorldSkills.под(UUID.randomUUID());
        try {
            var profile=WorldSkills.get();
            profile.ступеньБориПоказана=-100;
            profile.ступеньБояПоказана=Integer.MIN_VALUE;
            profile.ступеньШахтыПоказана=0;
            for(String branch : new String[]{"borya","fight","mine"})
                c.assertTrue(SkillTiers.показано(branch)>=1, "negative presentation index: "+branch);
            profile.ступеньБориПоказана=Integer.MAX_VALUE;
            c.assertTrue(SkillTiers.показано("borya")<=SkillTiers.ступень("borya"),"display exceeded actual tier");
        } finally { WorldSkills.назад(); }
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFarmProgress")
    public void farmActionsAccumulateAcrossSessionsAndProfiles(TestContext context) {
        var who = net.donila.friend.entity.ModEntities.BORYA.create(context.getWorld());
        context.assertTrue(who != null, "companion creation");
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        who.хозяин(owner);
        WorldSkills.под(owner);
        try {
            BranchPoints.completedFarmAction(who,"herd");
            BranchPoints.completedFarmAction(who,"garden");
            context.assertTrue(BranchPoints.очки("herd")==0 && BranchPoints.очки("garden")==0, "premature award");
            NbtCompound saved = WorldSkills.get().writeNbt(new NbtCompound(), context.getWorld().getRegistryManager());
            var reload = WorldSkills.load(saved, context.getWorld().getRegistryManager());
            context.assertTrue(reload.herdActionRemainder==1 && reload.gardenActionRemainder==1, "partial progress lost on save");
            who.хозяин(other);
            BranchPoints.completedFarmAction(who,"herd");
            context.assertTrue(BranchPoints.очки("herd")==0, "other owner leaked progress");
            who.хозяин(owner);
            BranchPoints.completedFarmAction(who,"herd");
            BranchPoints.completedFarmAction(who,"garden");
            context.assertTrue(BranchPoints.очки("herd")==1 && BranchPoints.очки("garden")==1, "second action not awarded");
            context.assertTrue(WorldSkills.get().herdActionRemainder==0 && WorldSkills.get().gardenActionRemainder==0, "remainder not reset");
            saved.putInt("ступеньСада",Integer.MAX_VALUE);
            saved.putInt("ступеньСтада",-1);
            reload = WorldSkills.load(saved, context.getWorld().getRegistryManager());
            context.assertTrue(reload.ступеньСада==3 && reload.ступеньСтада==0,"invalid saved skill tier");
        } finally { WorldSkills.назад(); who.discard(); }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditSkillBounds")
    public void progressionDoesNotOverflowOrUnlockFromPresentation(TestContext context) {
        WorldSkills.под(UUID.randomUUID());
        try {
            WorldSkills profile = WorldSkills.get();
            profile.ступеньСада = 0;
            SkillTiers.показать("garden",1);
            context.assertTrue(SkillTiers.ступень("garden")==0,"display granted a tier");
            profile.уровеньБоя=0;
            profile.опытБоя=5;
            profile.очкиБоя=Integer.MAX_VALUE;
            FightProgress.добавитьОпыт(-10);
            context.assertTrue(profile.опытБоя==5,"negative award changed experience");
            FightProgress.добавитьОпыт(Integer.MAX_VALUE);
            context.assertTrue(profile.уровеньБоя==FightProgress.ПОСЛЕДНИЙ && profile.очкиБоя==Integer.MAX_VALUE,"fight overflow");
            FightProgress.плюсУровень();
            context.assertTrue(profile.уровеньБоя==FightProgress.ПОСЛЕДНИЙ,"fight level above maximum");
            profile.уровеньШахты=1;
            profile.опытШахты=5;
            profile.очкиШахты=Integer.MAX_VALUE;
            MineProgress.добавитьОпыт(Integer.MAX_VALUE);
            context.assertTrue(profile.уровеньШахты==MineProgress.ПОСЛЕДНИЙ && profile.очкиШахты==Integer.MAX_VALUE,"mine overflow");
            profile.прожито=Long.MAX_VALUE;
            context.assertTrue(BoryaProgress.заработано()>0 && Float.isFinite(BoryaProgress.доля()),"long lived progress invalid");
        } finally { WorldSkills.назад(); }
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
