package net.donila.friend.skills;

import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class SkillGameTests implements FabricGameTest {
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="mineLuckBonus")
    public void generalLuckAddsFifthIndependentTier(TestContext context) {
        WorldSkills.под(UUID.randomUUID());
        try {
            OpenSkills.открыть("borya","шахта");
            for(int level=1;level<=4;level++)OpenSkills.открыть("mine","удача"+level);
            context.assertTrue(MineProgress.удача()==4,"mine IV should be independently available");
            OpenSkills.открыть("borya",BoryaSkills.УДАЧА);
            context.assertTrue(MineProgress.удача()==5,"general luck bonus capped at IV");
            context.complete();
        } finally { WorldSkills.назад(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "profiles")
    public void completedGardenClearsSurplusAndMigratesOldWallet(TestContext c) {
        UUID owner = UUID.randomUUID();
        WorldSkills.под(owner);
        try {
            DebugSkillPoints.grant("garden",400);
            DebugSkillPoints.grant("herd",7);
            for (String id : java.util.List.of("wooden_hoe","stone_hoe","iron_hoe","diamond_hoe","netherite_hoe"))
                c.assertTrue(SkillPurchaseRules.purchase("garden",id),"garden purchase failed: "+id);
            c.assertTrue(BranchPoints.очки("garden")==0,"surplus retained after final purchase");
            BranchPoints.заработать("garden",100);
            DebugSkillPoints.grant("garden",100);
            c.assertTrue(BranchPoints.очки("garden")==0 && BranchPoints.очки("herd")==7,"completed wallet or other branch changed");
            NbtCompound old=WorldSkills.selectedSnapshot();
            old.putInt("очкиСада",400);
            old.putInt("gardenActionRemainder",4);
            var restored=WorldSkills.load(old,c.getWorld().getRegistryManager());
            c.assertTrue(restored.очкиСада==0 && restored.gardenActionRemainder==0 && restored.очкиСтада==7
                    && restored.открытые.contains("garden.netherite_hoe"),"legacy completed wallet migration failed");
            c.complete();
        } finally { WorldSkills.назад(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "debugSkillCommands")
    public void debugSkillCommandsMatchMenuGrantAndUnlockOnlyOwner(TestContext c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var other=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            var dispatcher=c.getWorld().getServer().getCommandManager().getDispatcher();
            var source=player.getCommandSource().withLevel(2);
            var skills=dispatcher.getRoot().getChild("боря").getChild("навыки");
            var names=skills.getChildren().stream().map(n->n.getName()).collect(java.util.stream.Collectors.toSet());
            c.assertTrue(names.equals(java.util.Set.of("боря","шахта","бой","садовничество","животноводство","дружба","строительство")),"wrong or duplicate command branch names");
            c.assertFalse(skills.canUse(player.getCommandSource().withLevel(0)),"debug command exposed without OP");
            WorldSkills.под(player.getUuid());
            long lived;
            try { lived=WorldSkills.get().прожито; } finally { WorldSkills.назад(); }
            for(String name:names) c.assertTrue(dispatcher.execute("боря навыки "+name+" очки 3",source)==1,"grant failed: "+name);
            WorldSkills.под(player.getUuid());
            try {
                c.assertTrue(BoryaProgress.очки()==3 && WorldSkills.get().прожито==lived,"Borya grant changed time or point count");
                c.assertTrue(OpenSkills.бой() && FightProgress.очки()==3,"fight grant or unlock missing");
                c.assertTrue(OpenSkills.шахта() && MineProgress.взят(MineProgress.КИРКА) && MineProgress.очки()==3,"mine grant or unlock missing");
                c.assertTrue(net.donila.friend.build.BuildSkills.unlocked() && BranchPoints.очки("build")==3,"construction grant or unlock missing");
                for(String id:java.util.List.of("garden","herd","friend")) c.assertTrue(BranchPoints.очки(id)==3,"wrong branch points: "+id);
                c.assertTrue(SkillPurchaseRules.canPurchase("fight","м1") && SkillPurchaseRules.canPurchase("build","bricks"),"granted wallet cannot be spent");
                c.assertTrue(!OpenSkills.открыт("borya",BoryaSkills.NETHER_TRAVEL),"grant automatically bought unrelated node");
                c.assertTrue(!OpenSkills.открыт("build","bricks"),"grant spent points");
                var restored=WorldSkills.remoteView(player.getUuid(),WorldSkills.selectedSnapshot(),null);
                c.assertTrue(restored.debugBoryaPoints==3,"debug points lost in profile snapshot");
            } finally { WorldSkills.назад(); }
            WorldSkills.под(other.getUuid());
            try {
                c.assertTrue(BoryaProgress.очки()==0 && FightProgress.очки()==0 && MineProgress.очки()==0 && BranchPoints.очки("build")==0 && !OpenSkills.бой(),"debug grant leaked to another owner");
            } finally { WorldSkills.назад(); }
            c.complete();
        } finally {
            c.getWorld().getServer().getPlayerManager().remove(other);
            c.getWorld().getServer().getPlayerManager().remove(player);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "debugSkillCommands")
    public void debugBoryaResetClearsOnlySelectedBranchAndAllowsRepurchase(TestContext c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var other=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            var dispatcher=c.getWorld().getServer().getCommandManager().getDispatcher();
            var source=player.getCommandSource().withLevel(2);
            String command="боря навыки боря сброс";
            WorldSkills.под(player.getUuid());
            try {
                var p=WorldSkills.get();
                p.прожито=18000L;
                p.часыБыли=0L;
                DebugSkillPoints.grant("borya",5);
                c.assertTrue(SkillPurchaseRules.purchase("borya","и1"),"first tool not purchased");
                c.assertTrue(SkillPurchaseRules.purchase("borya","и2"),"second tool not purchased");
                c.assertTrue(SkillPurchaseRules.purchase("borya",BoryaSkills.NETHER_TRAVEL),"Nether not purchased");
                DebugSkillPoints.grant("fight",3);
                DebugSkillPoints.grant("mine",4);
                DebugSkillPoints.grant("garden",2);
                DebugSkillPoints.grant("build",2);
                c.assertTrue(SkillPurchaseRules.purchase("fight","м1"),"fight purchase missing");
                BoryaProgress.новоеОчко();
                SkillTiers.показать("borya",2);
            } finally { WorldSkills.назад(); }
            WorldSkills.под(other.getUuid());
            try {
                DebugSkillPoints.grant("borya",2);
                c.assertTrue(SkillPurchaseRules.purchase("borya","и1"),"other owner purchase missing");
            } finally { WorldSkills.назад(); }
            boolean denied=false;
            try { dispatcher.execute(command,player.getCommandSource().withLevel(0)); }
            catch (com.mojang.brigadier.exceptions.CommandSyntaxException expected) { denied=true; }
            c.assertTrue(denied,"reset available without OP");
            c.assertTrue(dispatcher.execute(command,source)==1,"Borya reset command failed");
            WorldSkills.под(player.getUuid());
            try {
                var p=WorldSkills.get();
                c.assertTrue(p.открытые.stream().noneMatch(k->k.startsWith("borya.")),"Borya skills survived reset");
                c.assertTrue(BoryaProgress.очки()==0 && BoryaProgress.заработано()==0 && p.прожито==0L,"Borya wallet not reset");
                c.assertTrue(p.часыБыли==c.getWorld().getTimeOfDay() && p.очкиБориВзято==0 && p.очкиБориПоказано==0 && p.ступеньБориПоказана==null,"stale progress state");
                c.assertTrue(FightProgress.очки()==2 && OpenSkills.открыт("fight","м1") && MineProgress.очки()==4
                        && OpenSkills.открыт("mine",MineProgress.КИРКА) && BranchPoints.очки("garden")==2
                        && BranchPoints.очки("build")==2 && net.donila.friend.build.BuildSkills.unlocked(),"other branch changed");
                var restored=WorldSkills.remoteView(player.getUuid(),WorldSkills.selectedSnapshot(),null);
                c.assertTrue(restored.debugBoryaPoints==0 && restored.очкиБориВзято==0
                        && restored.открытые.stream().noneMatch(k->k.startsWith("borya.")),"reset not in snapshot");
            } finally { WorldSkills.назад(); }
            c.assertTrue(dispatcher.execute(command,source)==1,"repeat reset failed");
            c.assertTrue(dispatcher.execute("боря навыки боря очки 2",source)==1,"grant after reset failed");
            WorldSkills.под(player.getUuid());
            try {
                c.assertTrue(!SkillPurchaseRules.canPurchase("borya","и2"),"tool prerequisite bypassed");
                c.assertTrue(SkillPurchaseRules.purchase("borya","и1") && SkillPurchaseRules.purchase("borya","и2")
                        && BoryaProgress.очки()==0,"repurchase after reset failed");
            } finally { WorldSkills.назад(); }
            WorldSkills.под(other.getUuid());
            try {
                c.assertTrue(OpenSkills.открыт("borya","и1") && BoryaProgress.очки()==1,"reset leaked to another owner");
            } finally { WorldSkills.назад(); }
            c.complete();
        } finally {
            c.getWorld().getServer().getPlayerManager().remove(other);
            c.getWorld().getServer().getPlayerManager().remove(player);
        }
    }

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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditServerSkillPurchase")
    public void serverSkillPurchasesValidatePrerequisitesAndOnlyExposeOwnProfile(TestContext c) {
        var player=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var other=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            WorldSkills.под(player.getUuid());
            try {
                var profile=WorldSkills.get();
                profile.очкиСада=3;
                profile.очкиБоя=8;
                profile.очкиШахты=8;
                profile.прожито=60000;
                OpenSkills.открыть("borya","бой");
                OpenSkills.открыть("borya","шахта");
                c.assertFalse(SkillPurchaseRules.purchase("garden","netherite_hoe"),"branch prerequisite bypass");
                c.assertFalse(SkillPurchaseRules.purchase("fight","м5"),"fight wall bypass");
                c.assertFalse(SkillPurchaseRules.purchase("mine","к1"),"automatic skill purchased");
                c.assertFalse(SkillPurchaseRules.purchase("borya","invented"),"unknown node purchased");
                c.assertFalse(SkillPurchaseRules.purchase("borya","nether_reserved_0_2"),"reserved node purchased");
                c.assertFalse(BoryaProgress.взять("nether_reserved_1_1"),"direct reserved purchase");
                c.assertFalse(BoryaSkills.netherTravel(player.getUuid()),"Nether unlocked by default");
                int before=BoryaProgress.очки();
                c.assertTrue(SkillPurchaseRules.purchase("borya",BoryaSkills.NETHER_TRAVEL),"Nether purchase failed");
                c.assertTrue(BoryaSkills.netherTravel(player.getUuid()) && BoryaProgress.очки()==before-1,"Nether cost/unlock");
                c.assertFalse(BoryaSkills.netherTravel(other.getUuid()),"Nether skill leaked to another owner");
                c.assertFalse(SkillPurchaseRules.purchase("borya",BoryaSkills.NETHER_TRAVEL),"duplicate Nether purchase");
                c.assertTrue(SkillPurchaseRules.purchase("garden","wooden_hoe"),"valid purchase denied");
                c.assertFalse(SkillPurchaseRules.purchase("garden","wooden_hoe"),"duplicate purchase");
                c.assertTrue(SkillPurchaseRules.purchase("fight","м1"),"valid sword denied");
                c.assertTrue(SkillPurchaseRules.purchase("fight","б1"),"valid armor denied");
                c.assertTrue(FightProgress.ступень()==2,"actual tier depends on client animation");
                c.assertTrue(SkillPurchaseRules.purchase("fight","м2"),"second tier denied");
                c.assertTrue(profile.очкиСада==2 && profile.очкиБоя==5,"wrong costs");
            } finally {WorldSkills.назад();}
            var response=SkillNetwork.handle(player,new SkillNetwork.Request(SkillNetwork.BUY,7,"garden","stone_hoe"));
            c.assertTrue(response!=null && response.purchased() && response.sequence()==7,"valid server purchase");
            c.assertFalse(response.profile().contains("профили"),"other profiles leaked");
            c.assertTrue(response.profile().getInt("очкиСада")==1,"snapshot is stale");
            var remote=WorldSkills.remoteView(player.getUuid(),response.profile(),null);
            c.assertTrue(remote.очкиСада==1,"snapshot not detached");
            var otherView=SkillNetwork.handle(other,new SkillNetwork.Request(SkillNetwork.QUERY,0,"",""));
            c.assertTrue(otherView!=null && otherView.profile().getInt("очкиСада")==0,"other player inherited purchased points");
            c.complete();
        } finally {
            c.getWorld().getServer().getPlayerManager().remove(other);
            c.getWorld().getServer().getPlayerManager().remove(player);
        }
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
            BranchPoints.completedFarmAction(who,"garden");
            WorldSkills.под(other);
            try {
                context.assertTrue(BranchPoints.очки("herd")==0 && BranchPoints.очки("garden")==0, "other owner leaked progress");
                context.assertTrue(WorldSkills.get().gardenActionRemainder==1, "other garden remainder");
            } finally { WorldSkills.назад(); }
            who.хозяин(owner);
            BranchPoints.completedFarmAction(who,"herd");
            context.assertTrue(BranchPoints.очки("herd")==1, "herd must still award every two actions");
            for (int i=2;i<=4;i++) {
                BranchPoints.completedFarmAction(who,"garden");
                context.assertTrue(BranchPoints.очки("garden")==0 && WorldSkills.get().gardenActionRemainder==i, "garden award too early");
            }
            NbtCompound partial = WorldSkills.get().writeNbt(new NbtCompound(), context.getWorld().getRegistryManager());
            var restored = WorldSkills.load(partial, context.getWorld().getRegistryManager());
            context.assertTrue(restored.gardenActionRemainder==4, "four-action remainder lost on save");
            BranchPoints.completedFarmAction(who,"garden");
            context.assertTrue(BranchPoints.очки("garden")==1, "fifth action not awarded");
            context.assertTrue(WorldSkills.get().herdActionRemainder==0 && WorldSkills.get().gardenActionRemainder==0, "remainder not reset");
            for (int i=0;i<10;i++) BranchPoints.completedFarmAction(who,"garden");
            context.assertTrue(BranchPoints.очки("garden")==3, "ten additional actions must award two points");
            BranchPoints.заработать("garden",400);
            context.assertTrue(BranchPoints.очки("garden")==403, "direct point grants must remain unchanged");
            partial.putInt("gardenActionRemainder",Integer.MAX_VALUE);
            context.assertTrue(WorldSkills.load(partial,context.getWorld().getRegistryManager()).gardenActionRemainder==4, "invalid saved garden remainder");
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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDamageOwner")
    public void damageOutsideTickUsesVictimsSkillProfile(TestContext c) {
        var protectedOne = net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        var ordinary = net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(protectedOne != null && ordinary != null, "companions not created");
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        protectedOne.хозяин(first);
        ordinary.хозяин(second);
        protectedOne.setHealth(20.0f);
        ordinary.setHealth(20.0f);
        WorldSkills.под(first);
        try {
            OpenSkills.открыть("borya", BoryaSkills.ЗАЩИТА);
            c.assertTrue(ordinary.damage(c.getWorld().getDamageSources().generic(), 4.0f), "ordinary damage rejected");
            c.assertTrue(first.equals(WorldSkills.чей()), "victim scope not restored");
            WorldSkills.под(second);
            try {
                c.assertTrue(protectedOne.damage(c.getWorld().getDamageSources().generic(), 4.0f), "protected damage rejected");
                c.assertTrue(second.equals(WorldSkills.чей()), "outer profile changed");
                c.assertTrue(Math.abs(ordinary.getHealth()-16.0f)<0.001f, "ordinary companion inherited protection");
                c.assertTrue(Math.abs(protectedOne.getHealth()-17.0f)<0.001f, "protected companion lost skill outside own tick");
            } finally { WorldSkills.назад(); }
            c.complete();
        } finally { WorldSkills.назад(); protectedOne.discard(); ordinary.discard(); }
    }
}

