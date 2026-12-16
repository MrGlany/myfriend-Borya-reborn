package net.donila.friend.task;

import java.util.UUID;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.meter.Meters;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class BehaviorGameTests implements FabricGameTest {
    private static BoryaEntity companion(TestContext context, int x, int z) {
        BlockPos at = context.getAbsolutePos(new BlockPos(x, 1, z));
        BoryaEntity who = ModEntities.BORYA.create(context.getWorld());
        context.assertTrue(who != null, "Borya entity type was not created");
        who.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        who.meters().set(Meters.ЭНЕРГИЯ, 10);
        who.meters().set(Meters.СЫТОСТЬ, 10);
        return who;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stockTransfer")
    public void stockTransferPartialAndRollback(TestContext context) {
        var source = new net.minecraft.inventory.SimpleInventory(2);
        var target = new net.minecraft.inventory.SimpleInventory(1);
        source.setStack(0,new ItemStack(Items.DIAMOND,20));
        source.setStack(1,new ItemStack(Items.BREAD,3));
        target.setStack(0,new ItemStack(Items.DIAMOND,60));
        var from = net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage.of(source,null);
        var to = net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage.of(target,null);
        long moved = SophisticatedStock.transfer(from,to,st -> st.isOf(Items.DIAMOND),20,() -> true);
        context.assertTrue(moved==4 && source.getStack(0).getCount()==16
                && target.getStack(0).getCount()==64 && source.getStack(1).getCount()==3,
                "partial transfer changed wrong item or count");
        context.assertTrue(SophisticatedStock.transfer(from,to,st -> true,20,() -> true)==0,
                "full destination accepted items");
        target.clear();
        var checks = new java.util.concurrent.atomic.AtomicInteger();
        context.assertTrue(SophisticatedStock.transfer(from,to,st -> st.isOf(Items.DIAMOND),5,
                () -> checks.getAndIncrement()==0)==0 && target.isEmpty()
                && source.getStack(0).getCount()==16,"permission veto failed to roll back");
        context.complete();
    }

    private static void floor(TestContext context) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
            context.setBlockState(x, 0, z, Blocks.STONE);
        }
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "creativeGroups")
    public void boryaCreativeGroupsContainOnlyTheirOwnItems(TestContext context) {
        var registry=net.minecraft.registry.Registries.ITEM_GROUP;
        var debug=registry.get(net.donila.friend.item.ModItems.DEBUG_GROUP);
        var gameplay=registry.get(net.donila.friend.item.ModItems.GAMEPLAY_GROUP);
        context.assertTrue(debug!=null && gameplay!=null && debug!=gameplay,"Borya creative tabs missing");
        var display=new net.minecraft.item.ItemGroup.DisplayContext(context.getWorld().getEnabledFeatures(),true,context.getWorld().getRegistryManager());
        debug.updateEntries(display);
        gameplay.updateEntries(display);
        var debugItems=debug.getDisplayStacks().stream().map(ItemStack::getItem).toList();
        var gameplayItems=gameplay.getDisplayStacks().stream().map(ItemStack::getItem).toList();
        var expectedDebug=List.of(net.donila.friend.item.ModItems.WAND,net.donila.friend.item.ModItems.MARKER,
                net.donila.friend.item.ModItems.GAUGE,net.donila.friend.item.ModItems.CHISEL,
                net.donila.friend.item.ModItems.CALL,net.donila.friend.item.ModItems.EXIT,
                net.donila.friend.item.ModItems.RECORDER,net.donila.friend.item.ModItems.STAMP,
                net.donila.friend.item.ModItems.FRAME);
        var expectedGameplay=List.of(net.donila.friend.item.ModItems.BORYA_EGG,
                net.donila.friend.item.ModItems.CATNIP_SEEDS,net.donila.friend.item.ModItems.CATNIP);
        context.assertTrue(debugItems.equals(expectedDebug),"debug tab contents or order changed");
        context.assertTrue(gameplayItems.equals(expectedGameplay),"gameplay tab contents or order changed");
        for (var key:List.of(net.minecraft.item.ItemGroups.NATURAL,net.minecraft.item.ItemGroups.TOOLS)) {
            var vanilla=registry.get(key);
            vanilla.updateEntries(display);
            context.assertFalse(vanilla.getDisplayStacks().stream().anyMatch(stack ->
                    expectedDebug.contains(stack.getItem()) || expectedGameplay.contains(stack.getItem())),
                    "Borya items leaked into vanilla creative tab");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "windowStatusTranslation")
    public void windowStatusTranslationsCoverRegisteredTasksAndDynamicProgress(TestContext context) {
        try (var language = net.donila.friend.talk.Язык.scope("en_us")) {
            var labels = new java.util.HashSet<>(net.donila.friend.okno.ДелоСтрокой.основныеСтроки());
            for (Task task : TaskRegistry.all()) {
                labels.add(net.donila.friend.okno.ДелоСтрокой.названиеДля(task.name()));
            }
            labels.addAll(List.of("Не может дойти домой", "Ждёт тебя по дороге домой", "Ведёт тебя домой",
                    "Идёт к выходу из шахты", "Ищет естественный выход", "Прокладывает лестницу наверх",
                    "Ищет другую дорогу домой", "Подбирает добычу", "Подбирает вещи с земли",
                    "Ждёт у указанного места", "Копает лестницу", "Копает коридор", "Копает ветку",
                    "Подбирает дроп с дерева", "Возвращается на лестницу", "Хочет есть, в шахту пока не идёт",
                    "Задумался", "Споткнулся"));
            for (String label : labels) {
                String translated = net.donila.friend.okno.WindowStatusText.translate(label);
                context.assertTrue(!translated.isBlank() && !translated.equals(label), "missing H status translation: " + label);
            }
            context.assertTrue("Sleeping".equals(net.donila.friend.okno.WindowStatusText.translate("Спит")), "sleep status untranslated");
            context.assertTrue("Sleeping".equals(net.donila.friend.okno.WindowStatusText.translate("mcfriend.status.sleeping")), "stable sleep status untranslated");
            context.assertTrue("Building".equals(net.donila.friend.talk.Язык.т("Строительство")), "legacy UI wording lost");
            context.assertTrue("next to you".equals(net.donila.friend.talk.Язык.т("рядом с тобой")), "legacy UI collision");
            context.assertTrue("PlayerExample".equals(net.donila.friend.talk.Язык.т("PlayerExample")), "unknown text changed");
            context.assertTrue("Go home".equals(net.donila.friend.talk.Язык.т("mcfriend.wheel_text.go_home")), "wheel key untranslated");
            context.assertTrue("Let\'s go".equals(net.donila.friend.talk.Язык.т("mcfriend.wheel_text.let_s_go")), "stable wheel label untranslated");
            context.assertTrue("Chopping wood: 3/8, on a pillar: 2".equals(
                    net.donila.friend.okno.WindowStatusText.translate("Рубит 3/8, на столбе 2")), "wood counters lost");
            context.assertTrue("Helping: 4".equals(net.donila.friend.okno.WindowStatusText.translate("Помогает, 4")), "help progress lost");
        }
        try (var language = net.donila.friend.talk.Язык.scope("ru_ru")) {
            context.assertTrue("Спит".equals(net.donila.friend.okno.WindowStatusText.translate("mcfriend.status.sleeping")), "stable Russian status untranslated");
            context.assertTrue("Пошли".equals(net.donila.friend.talk.Язык.т("mcfriend.wheel_text.let_s_go")), "stable Russian wheel label untranslated");
            context.assertTrue("Строительство".equals(net.donila.friend.talk.Язык.т("Строительство")), "Russian legacy label changed");
            context.assertTrue("Иди домой".equals(net.donila.friend.talk.Язык.т("mcfriend.wheel_text.go_home")), "Russian wheel key untranslated");
            context.assertTrue("Спит".equals(net.donila.friend.okno.WindowStatusText.translate("Спит"))
                    && "Рубит 3/8, на столбе 2".equals(net.donila.friend.okno.WindowStatusText.translate("Рубит 3/8, на столбе 2")), "Russian status changed");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "miningPointNotification")
    public void miningPointNotifiesOnlyOwnerOnActualAward(TestContext context) {
        var world = context.getWorld();
        var ownerMessages = new java.util.ArrayList<net.minecraft.text.Text>();
        var guestMessages = new java.util.ArrayList<net.minecraft.text.Text>();
        var owner = net.donila.friend.test.ConnectedTestPlayer.createRecording(context,
                (message, overlay) -> { if (!overlay) ownerMessages.add(message); });
        var guest = net.donila.friend.test.ConnectedTestPlayer.createRecording(context,
                (message, overlay) -> { if (!overlay) guestMessages.add(message); });
        var who = companion(context, 1, 1);
        who.хозяин(owner.getUuid());
        owner.refreshPositionAndAngles(who.getX()+100, who.getY(), who.getZ(),0,0);
        guest.refreshPositionAndAngles(who.getX(), who.getY(), who.getZ(),0,0);
        java.util.function.Predicate<net.minecraft.text.Text> miningChat = message ->
                message.getContent() instanceof net.minecraft.text.TranslatableTextContent tr
                && ("mcfriend.branch.point_chat".equals(tr.getKey()) || "mcfriend.branch.points_chat".equals(tr.getKey()))
                && tr.getArgs()[0] instanceof net.minecraft.text.Text name
                && name.getContent() instanceof net.minecraft.text.TranslatableTextContent branch
                && "mcfriend.branch.name.mine".equals(branch.getKey());
        try {
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try {
                net.donila.friend.skills.MineProgress.сброс();
                net.donila.friend.skills.MineProgress.плюсУровень();
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            net.donila.friend.skills.WorldSkills.под(guest.getUuid());
            try {
                int guestBefore = net.donila.friend.skills.MineProgress.очки();
                context.assertTrue(net.donila.friend.skills.MineProgress.добавитьОпыт(who,29)==0
                        && ownerMessages.stream().noneMatch(miningChat), "XP without level notified");
                context.assertTrue(net.donila.friend.skills.MineProgress.добавитьОпыт(who,1)==2, "first level not awarded");
                context.assertTrue(net.donila.friend.skills.MineProgress.добавитьОпыт(who,94)==4, "multiple levels not awarded");
                context.assertTrue(net.donila.friend.skills.MineProgress.очки()==guestBefore
                        && guestMessages.stream().noneMatch(miningChat), "guest got owner skill points or chat");
                var notices = ownerMessages.stream().filter(miningChat).toList();
                context.assertTrue(notices.size()==2, "owner did not receive exactly two notices");
                var first = (net.minecraft.text.TranslatableTextContent)notices.get(0).getContent();
                var second = (net.minecraft.text.TranslatableTextContent)notices.get(1).getContent();
                context.assertTrue("mcfriend.branch.point_chat".equals(first.getKey())
                        && "mcfriend.branch.points_chat".equals(second.getKey()) && second.getArgs()[2].equals(2)
                        && first.getArgs()[1] instanceof net.minecraft.text.Text key
                        && key.getContent() instanceof net.minecraft.text.KeybindTextContent,
                        "chat did not use shared branch format and actual point delta");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try {
                context.assertTrue(net.donila.friend.skills.MineProgress.очки()==3, "owner points not persisted in profile");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBuildingVisit")
    public void tellKeepsEquivalentVisitButRejectsChangedAndMissingTargets(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context, 1, 1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.create(context);
        try {
            who.хозяин(owner.getUuid());
            BlockPos pos = context.getAbsolutePos(new BlockPos(0, 1, 0));
            double x = pos.getX(), z = pos.getZ();
            int y = pos.getY();
            owner.refreshPositionAndAngles(x + 2.5, y, z + 2.5, 0, 0);
            NbtCompound saved = new NbtCompound();
            var points = new net.minecraft.nbt.NbtList();
            for (double offset : new double[]{0, 12}) {
                NbtCompound point = new NbtCompound();
                point.putDouble("x", x + offset + 2);
                point.putDouble("z", z + 2);
                var tags = new net.minecraft.nbt.NbtList();
                tags.add(net.minecraft.nbt.NbtString.of("строит сам"));
                point.put("метки", tags);
                point.putByteArray("положен", new byte[]{1, 0, 0});
                point.putLongArray("сказан", new long[]{-1, -1, -1});
                points.add(point);
            }
            saved.put("места", points);
            NbtCompound root = new NbtCompound();
            root.put("СобытияДома", saved);
            var events = who.событияДома();
            events.load(root, world.getTime());
            var zone = new net.donila.friend.home.Zones.Зона(
                    new double[]{x,x+4,x+4,x}, new double[]{z,z,z+4,z+4}, y,y+3,16);
            var equivalent = new net.donila.friend.home.Zones.Зона(
                    zone.x().clone(),zone.z().clone(),y,y+3,17);
            var changed = new net.donila.friend.home.Zones.Зона(
                    new double[]{x,x+5,x+5,x},zone.z().clone(),y,y+3,20);
            var second = new net.donila.friend.home.Zones.Зона(
                    new double[]{x+12,x+16,x+16,x+12},zone.z().clone(),y,y+3,16);
            var evidence = new net.donila.friend.home.HomeGuess.Признаки(0,new float[0],16,0,0,0);
            var first = new net.donila.friend.home.HomeGuess.Оценка(zone,evidence,0.4);
            var same = new net.donila.friend.home.HomeGuess.Оценка(equivalent,evidence,0.4);
            var expanded = new net.donila.friend.home.HomeGuess.Оценка(changed,evidence,0.4);
            var other = new net.donila.friend.home.HomeGuess.Оценка(second,evidence,0.4);
            events.проверить(who,owner,List.of(first));
            Object token = events.visitToken();
            context.assertTrue(token != null, "pending milestone not recovered");
            Tell tell = who.tasks().find(Tell.class);
            context.assertTrue(tell.claims(who), "Tell could not claim the valid owner visit");
            tell.begin(who);
            BuildingVisitScan scan = new BuildingVisitScan(world,zone,who.getHeight());
            context.assertTrue(scan.valid(who,equivalent), "equivalent recreated hull invalidated scan");
            context.assertFalse(scan.valid(who,changed), "changed geometry accepted by old scan");
            events.проверить(who,owner,List.of(same));
            context.assertTrue(events.visitToken() == token && !tell.done(who), "refresh cancelled same visit");
            tell.tick(who);
            context.assertTrue(!tell.done(who) && !events.отложена(world.getTime()), "same visit was postponed");
            events.проверить(who,owner,List.of(expanded));
            Object changedToken = events.visitToken();
            context.assertTrue(changedToken != token && tell.done(who), "changed hull did not invalidate running visit");
            tell.end(who);
            context.assertFalse(events.отложена(world.getTime()), "old visit postponed replacement");
            events.проверить(who,owner,List.of(other));
            context.assertTrue(events.visitToken() != changedToken && events.зона().sameGeometry(second),
                    "missing incumbent prevented selecting another available building");
            events.проверить(who,owner,List.of());
            context.assertFalse(events.ждёт(), "missing assessment retained old visit");
            events.проверить(who,owner,List.of(first));
            context.assertTrue(events.visitToken() != null && events.visitToken() != token,
                    "persistent milestone not restored with a fresh visit identity");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(owner);
        }
    }








    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditNbtAndBedIdentity")
    public void oldSaveFieldsAndReplacementBedDoNotBecomeLiveActions(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos=who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+12.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            var head=pos.east(2);
            var foot=head.west();
            world.setBlockState(head.down(),Blocks.STONE.getDefaultState(),3);
            world.setBlockState(foot.down(),Blocks.STONE.getDefaultState(),3);
            context.assertTrue(net.donila.friend.home.BedTransfer.place(who,world,Blocks.RED_BED,head,net.minecraft.util.math.Direction.EAST),"bed fixture failed");
            who.кирка().проснулсяВШахте(who,world,head);
            context.assertTrue(net.donila.friend.home.BedTransfer.remove(who,world,head),"original bed removal failed");
            context.assertTrue(net.donila.friend.home.BedTransfer.place(who,world,Blocks.RED_BED,head,net.minecraft.util.math.Direction.EAST),"replacement fixture failed");
            var task=who.tasks().find(ПослеСна.class);
            task.begin(who);
            context.assertTrue(task.done(who) && world.getBlockState(head).isOf(Blocks.RED_BED)
                    && who.снаряжение().returns().snapshot().isEmpty(),"new identical bed was stolen");
            task.end(who);
            NbtCompound saved=new NbtCompound();
            who.writeCustomDataToNbt(saved);
            saved.putInt("УровеньЕды",8);
            saved.putFloat("Уважение",9);
            saved.putInt("ЗадумалсяОсталось",Integer.MAX_VALUE);
            saved.putUuid("НайдиЕды",owner.getUuid());
            saved.putLong("НайдиЕдыС",world.getTime()+100000);
            who.readCustomDataFromNbt(saved);
            context.assertTrue(who.уровеньЕды()==8 && who.уважение()==9 && who.найдиЕдыС()==world.getTime(),"valid fields or bounded request time lost");
            context.assertTrue(who.задумался(),"bounded pause was not restored");
            NbtCompound roundtrip=new NbtCompound();
            who.writeCustomDataToNbt(roundtrip);
            context.assertTrue(roundtrip.getInt("ЗадумалсяОсталось")<=1200,"restored pause is unbounded");
            saved.remove("УровеньЕды"); saved.remove("Уважение"); saved.remove("Хозяин");
            saved.putString("ShelterBlocksV2","corrupt");
            saved.putLongArray("НораОткрыть",new long[]{head.asLong()});
            saved.putLongArray("НораВход",new long[]{foot.asLong()});
            saved.remove("Выключатели");
            who.flip("ходить за мной",true);
            who.readCustomDataFromNbt(saved);
            context.assertTrue(who.уровеньЕды()==0 && who.уважение()==5 && who.найдиЕды()==null
                    && !who.switched("ходить за мной"),"partial load retained old entity state");
            context.assertTrue(who.нораОткрыть().isEmpty() && who.нораВход().isEmpty(),"malformed shelter became legacy destructive plan");
            var line=net.donila.friend.McFriend.id("audit_memory");
            NbtCompound memory=new NbtCompound(), met=new NbtCompound(), counts=new NbtCompound();
            counts.putLong(line.toString(),Long.MAX_VALUE);
            counts.putDouble("mcfriend:bad",Double.NaN);
            met.put("сколько",counts); memory.put("Встречи",met);
            who.met().load(memory);
            context.assertTrue(who.met().встреч(line)==Integer.MAX_VALUE && who.met().встреч(net.donila.friend.McFriend.id("bad"))==0,"dialogue memory count wrapped");
            who.said().сказал(line,1000);
            context.assertTrue(who.said().можно(line,900) && who.said().ждать(line,900)==0,"clock rollback retained future cooldown");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditInteractionMenus")
    public void oldMenusStayInvalidAfterOwnershipReturns(TestContext context) {
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos = who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+1.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(world.spawnEntity(who), "companion not registered in world");
            var bag = new net.donila.friend.entity.BoryaBag(1,owner.getInventory(),who);
            var order = new net.donila.friend.entity.ЗаказДобычиМеню(2,owner.getInventory(),who);
            var answers = java.util.List.of(new net.donila.friend.wheel.WheelShow.Ответ("test","test",true,""));
            var oldToken = net.donila.friend.wheel.WheelSession.open(owner,who,0,answers);
            context.assertTrue(bag.canUse(owner) && order.canUse(owner) && !bag.canUse(guest) && !order.canUse(guest), "initial menu rights invalid");
            who.хозяин(guest.getUuid());
            who.хозяин(owner.getUuid());
            context.assertFalse(bag.canUse(owner) || order.canUse(owner), "old inventory menu revived");
            context.assertTrue(net.donila.friend.wheel.WheelSession.consume(owner,new net.donila.friend.wheel.WheelPick("test",0,oldToken)) == null, "old wheel revived");
            var fresh = net.donila.friend.wheel.WheelSession.open(owner,who,0,answers);
            context.assertTrue(net.donila.friend.wheel.WheelSession.consume(owner,new net.donila.friend.wheel.WheelPick("test",0,fresh)) == who, "new valid wheel rejected");
            var newer = new net.donila.friend.entity.BoryaBag(3,owner.getInventory(),who);
            context.assertTrue(newer.canUse(owner), "new valid bag rejected");
            NbtCompound saved = new NbtCompound();
            who.writeCustomDataToNbt(saved);
            who.readCustomDataFromNbt(saved);
            context.assertFalse(newer.canUse(owner), "bag survived NBT reload");
            context.complete();
        } finally {
            net.donila.friend.wheel.WheelSession.forget(owner);
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPreviewSession")
    public void previewServerSessionCannotSurviveOwnerTransfer(TestContext context) {
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            who.хозяин(owner.getUuid());
            var window = new net.donila.friend.okno.ОкноБори(1,owner.getInventory(),who);
            context.assertTrue(window.canUse(owner) && !window.canUse(guest),"preview initial ownership invalid");
            who.хозяин(guest.getUuid());
            context.assertFalse(window.canUse(owner),"old viewer kept preview after transfer");
            who.хозяин(owner.getUuid());
            context.assertFalse(window.canUse(owner),"old session revived after returning ownership");
            var fresh = new net.donila.friend.okno.ОкноБори(2,owner.getInventory(),who);
            context.assertTrue(fresh.canUse(owner),"fresh owner window rejected");
            owner.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
            context.assertFalse(fresh.canUse(owner),"spectator retained remote preview");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWakeAndOwnerEvents")
    public void wakeReturnAndOwnerEventsAreBoundToOriginalPlayer(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos=who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+12.5,pos.getY(),pos.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            var head=pos.east(2);
            var foot=head.west();
            world.setBlockState(head.down(),Blocks.STONE.getDefaultState(),3);
            world.setBlockState(foot.down(),Blocks.STONE.getDefaultState(),3);
            context.assertTrue(net.donila.friend.home.BedTransfer.place(who,world,Blocks.RED_BED,head,net.minecraft.util.math.Direction.EAST),"red bed fixture failed");
            who.bag().setStack(0,new ItemStack(Items.BLUE_BED));
            who.кирка().проснулсяВШахте(who,world,head);
            var task=who.tasks().find(ПослеСна.class);
            context.assertTrue(task.claims(who),"wake task not claimed");
            task.begin(who);
            var returns=who.снаряжение().returns();
            context.assertTrue(world.getBlockState(head).isAir() && world.getBlockState(foot).isAir()
                    && returns.snapshot().size()==1 && returns.snapshot().get(0).stack().isOf(Items.RED_BED)
                    && returns.snapshot().get(0).recipient().equals(owner.getUuid())
                    && who.bag().getStack(0).isOf(Items.BLUE_BED),"wrong bed reserved");
            who.другойМир().тыПерешёл(who,ДругойМир.Мир.ВЕРХ,ДругойМир.Мир.АД);
            who.долгийБег().поставить(2400,0,true);
            who.разлука().врозь(12000);
            who.хозяин(guest.getUuid());
            context.assertTrue(task.done(who),"old wake task survived transfer");
            task.end(who);
            context.assertTrue(returns.snapshot().size()==1 && returns.snapshot().get(0).recipient().equals(owner.getUuid())
                    && who.bag().getStack(0).isOf(Items.BLUE_BED),"bed return redirected or lost");
            NbtCompound saved=new NbtCompound();
            who.writeCustomDataToNbt(saved);
            context.assertTrue(!saved.getCompound("mcfriend_другой_мир").contains("pendingDestination")
                    && who.долгийБег().бег()==0 && who.разлука().врозь()==0,"old owner event survived");
            who.readCustomDataFromNbt(saved);
            context.assertTrue(returns.snapshot().size()==1 && returns.snapshot().get(0).stack().isOf(Items.RED_BED)
                    && returns.snapshot().get(0).recipient().equals(owner.getUuid()),"exact bed return lost on reload");
            РудуТебе.нажал(who,owner);
            context.assertTrue(who.кирка().рудуТебеВ<0,"foreign ore request accepted");
            РудуТебе.нажал(who,guest);
            context.assertTrue(who.кирка().рудуТебе(who)==guest,"owner ore request rejected");
            who.хозяин(owner.getUuid());
            context.assertTrue(who.кирка().рудуТебеВ<0 && who.кирка().рудуТебе(who)==null,"old ore request survived transfer");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditOwnerRequests")
    public void mineAndSnackRequestsNeverSwitchToGuest(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos=who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+3.5,pos.getY(),pos.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(Шахта.observedPlayer(who)==owner && СамПросится.тыРядом(who)==owner
                    && ПроситсяВШахту.ближний(who)==owner && ПроситсяДнём.ближний(who)==owner
                    && ПроситсяНочью.ближний(who)==owner,"nearby guest stole mine request");
            guest.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Items.BREAD));
            guest.setCurrentHand(net.minecraft.util.Hand.MAIN_HAND);
            context.assertTrue(Поесть.тыЕшь(guest),"guest food fixture failed");
            context.assertTrue(ПроситКусочек.кто(who,world)==null,"guest eating triggered owner snack request");
            var sam=who.шахта().сам();
            var day=who.tasks().find(ПроситсяДнём.class);
            day.begin(who);
            sam.попросился();
            context.assertTrue(sam.ждётОтветаВШахту() && !day.done(who),"day request fixture failed");
            who.голод().ждать(owner.getUuid());
            who.голод().кусочек(owner.getUuid(),world.getTime());
            var entrance=pos.north(3);
            NbtCompound saved=new NbtCompound();
            saved.putLong("ШахтаВход",entrance.asLong());
            saved.putBoolean("ШахтаВместе",true);
            who.шахта().load(saved);
            owner.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
            context.assertTrue(owner.isSpectator(),"owner spectator fixture failed");
            context.assertTrue(Шахта.observedPlayer(who)==null && ПроситсяДнём.ближний(who)==null
                    && ПроситсяНочью.ближний(who)==null && СамПросится.тыРядом(who)==null,
                    "absent owner replaced by guest");
            who.age=10;
            who.шахта().tick(who);
            context.assertTrue(entrance.equals(who.шахта().вход()),"guest changed remembered cave entrance");
            owner.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            day.begin(who);
            sam.попросился();
            who.хозяин(guest.getUuid());
            context.assertTrue(day.done(who) && !sam.ждётОтветаВШахту() && !who.шахта().заперта()
                    && who.шахта().вход()==null,"owner switch retained mine state");
            context.assertTrue(!who.голод().ждётОтвета() && !who.голод().кусочекЖдёт(world.getTime()),
                    "owner switch retained food request");
            sam.начал(); sam.попросился();
            day.end(who);
            context.assertTrue(sam.ждётОтветаВШахту(),"stale task ended new owner's request");
            var night=who.tasks().find(ПроситсяНочью.class);
            night.begin(who);
            context.assertFalse(night.done(who),"night request fixture failed");
            who.хозяин(owner.getUuid());
            context.assertTrue(night.done(who) && !sam.проситсяДраться(),"night request survived owner switch");
            night.end(who);
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditToolGiftReturn")
    public void toolGiftPresentationCannotStealReservedDropOrTransferReturn(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var reserved = new net.minecraft.entity.ItemEntity(world,who.getX(),who.getY(),who.getZ(),new ItemStack(Items.WOODEN_AXE));
        try {
            var pos=who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+2.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            var gear=who.снаряжение();
            for (int i=0;i<who.bag().size();i++) who.bag().setStack(i,new ItemStack(Items.COBBLESTONE,64));
            reserved.setThrower(owner);
            reserved.setOwner(guest.getUuid());
            reserved.setPickupDelay(0);
            context.assertTrue(world.spawnEntity(reserved),"reserved tool fixture failed");
            who.age=5;
            gear.инструменты().тик(who);
            context.assertTrue(reserved.isAlive() && gear.returns().snapshot().isEmpty(),"overflow tool scan stole reserved item");
            who.bag().setStack(0,new ItemStack(Items.ARROW,7));
            context.assertTrue(gear.подержатьИВернуть(who,new ItemStack(Items.ARROW,3),owner),"return reservation failed");
            var returning=who.tasks().find(Вернуть.class);
            returning.begin(who);
            context.assertTrue(who.shownOffhand().isOf(Items.ARROW),"return preview missing");
            who.хозяин(guest.getUuid());
            context.assertTrue(returning.done(who),"old return presentation survived owner transfer");
            returning.end(who);
            var pending=gear.returns().snapshot();
            context.assertTrue(pending.size()==1 && pending.get(0).recipient().equals(owner.getUuid())
                    && pending.get(0).stack().getCount()==3 && who.bag().getStack(0).getCount()==4,
                    "owner change lost, duplicated or reassigned real return");
            context.assertTrue(who.shownOffhand().isEmpty(),"stale return display remained");
            context.assertTrue(gear.показать(who,new ItemStack(Items.WOODEN_SWORD),guest,net.donila.friend.talk.Lines.БОЙ_ВЗЯЛ,java.util.Set.of()),"new gear preview rejected");
            var received=who.tasks().find(Получил.class);
            received.begin(who);
            who.хозяин(owner.getUuid());
            context.assertTrue(received.done(who),"old gear preview survived transfer");
            context.assertTrue(gear.показать(who,new ItemStack(Items.STONE_SWORD),owner,net.donila.friend.talk.Lines.БОЙ_ВЗЯЛ,java.util.Set.of()),"replacement gear preview rejected");
            received.end(who);
            context.assertTrue(gear.получено()!=null && gear.получено().от()==owner,"old gear preview erased replacement");
            context.complete();
        } finally {
            reserved.discard();
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditGiftReactions")
    public void giftReactionsKeepDonorAndDoNotClearReplacement(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context, 1, 1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos = who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+2.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            var flower = new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.POPPY),owner,0);
            var diamond = new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.DIAMOND),guest,0);
            var fish = new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.COD),owner,0);
            who.цветы().подобрал(who,flower);
            context.assertTrue(who.цветы().ждёт(who),"owner flower not queued");
            var old = who.цветы().первый();
            who.цветы().подобрал(who,new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.WITHER_ROSE),guest,0));
            context.assertTrue(who.цветы().выбрать(who).вид().equals(old.вид()),"guest flower contaminated owner reaction");
            var flowerTask = who.tasks().find(Цветок.class);
            flowerTask.begin(who);
            long revision = who.giftReactionRevision();
            who.хозяин(owner.getUuid());
            context.assertTrue(revision==who.giftReactionRevision() && !flowerTask.done(who),"same owner cancelled reaction");
            who.хозяин(guest.getUuid());
            who.цветы().подобрал(who,new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.DANDELION),guest,0));
            context.assertTrue(flowerTask.done(who),"old active flower survived transfer");
            flowerTask.end(who);
            context.assertTrue(who.цветы().ждёт(who) && who.цветы().первый().от()==guest,"old task erased new flower");
            context.assertTrue(who.shownOffhand().isEmpty(),"old visual flower remained");
            who.хозяин(owner.getUuid());
            who.ценности().подобрал(who,diamond);
            context.assertTrue(who.ценности().первый(who)!=null && who.ценности().первый(who).от()==guest,"ordinary guest gift rejected");
            var valueTask=who.tasks().find(ДержитЦенное.class);
            valueTask.begin(who);
            guest.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
            context.assertTrue(guest.isSpectator(), "spectator fixture did not switch mode");
            context.assertTrue(valueTask.done(who),"spectator retained active valuable reaction");
            valueTask.end(who);
            guest.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            NbtCompound request=new NbtCompound();
            request.putLong("РыбаДо",world.getTime()+1200);
            who.рыба().load(request);
            who.рыба().подобрал(who,new net.donila.friend.drop.Drops.Taken(new ItemStack(Items.COD),guest,0));
            context.assertTrue(who.рыба().ждёт(world.getTime()) && !who.рыба().естьПодарок(who),"guest consumed owner fish request");
            who.рыба().подобрал(who,fish);
            context.assertTrue(who.рыба().естьПодарок(who),"owner fish request not fulfilled");
            var fishTask=who.tasks().find(ДержитРыбу.class);
            fishTask.begin(who);
            who.рыба().load(request);
            who.рыба().подобрал(who,fish);
            owner.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
            context.assertTrue(owner.isSpectator(), "owner spectator fixture did not switch mode");
            context.assertTrue(fishTask.done(who),"invalid fish recipient retained task");
            owner.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            fishTask.end(who);
            context.assertTrue(who.рыба().естьПодарок(who),"ending old fish erased replacement");
            who.цветы().подобрал(who,flower);
            NbtCompound saved=new NbtCompound();
            who.writeCustomDataToNbt(saved);
            who.readCustomDataFromNbt(saved);
            context.assertTrue(!who.цветы().ждёт(who) && !who.рыба().естьПодарок(who)
                    && who.ценности().первый(who)==null,"reload retained transient gift reaction");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditCaveRecipient")
    public void caveRemarksKeepOwnerAndDiscardTransientObservations(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context, 1, 1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var stranger = net.donila.friend.test.ConnectedTestPlayer.create(context);
        try {
            BlockPos pos = context.getAbsolutePos(new BlockPos(1, 1, 1));
            owner.refreshPositionAndAngles(pos.getX()+3.5,pos.getY(),pos.getZ()+0.5,0,0);
            stranger.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(ПоказываетРуду.твой(who) == owner, "nearer stranger stole the ore remark");
            context.assertFalse(Threat.validCompanionRecipient(who,stranger,16), "foreign recipient accepted");
            BlockPos ore = pos.east();
            world.setBlockState(ore,Blocks.DIAMOND_ORE.getDefaultState(),3);
            var cave = who.подЗемлёй();
            NbtCompound ledger = new NbtCompound();
            var entries = new net.minecraft.nbt.NbtList();
            for (int count : new int[]{Integer.MAX_VALUE,8}) {
                NbtCompound row = new NbtCompound();
                row.putString("id","minecraft:diamond"); row.putInt("n",count);
                entries.add(row);
            }
            NbtCompound invalid = new NbtCompound();
            invalid.putString("id","minecraft:gold_ingot"); invalid.putString("n","9");
            entries.add(invalid);
            ledger.put("ШахтаТвояРуда",entries);
            ledger.putUuid("ШахтаРудаКому",owner.getUuid());
            cave.load(ledger);
            context.assertTrue(cave.твоей(Items.DIAMOND)==Integer.MAX_VALUE
                    && cave.твоей(Items.GOLD_INGOT)==0,"malformed ledger overflowed or accepted non-integer");
            context.assertTrue(cave.лаваПоказ(world,who,ore,Кирка.Решение.ЛАВА_ЗА)
                    && cave.ждёт()!=null,"pending ore remark was not established");
            who.хозяин(owner.getUuid());
            context.assertTrue(cave.ждёт()!=null,"same owner reset pending observation");
            NbtCompound saved = new NbtCompound();
            cave.save(saved);
            cave.load(saved);
            context.assertTrue(cave.ждёт()==null && cave.твоей(Items.DIAMOND)==Integer.MAX_VALUE,
                    "NBT reload retained stale target or lost ledger");
            // A new companion has an independent observation and no inherited ore ledger.
            BoryaEntity other = companion(context,2,2);
            other.хозяин(owner.getUuid());
            context.assertTrue(other.подЗемлёй().лаваПоказ(world,other,ore,Кирка.Решение.ЛАВА_ЗА),
                    "second companion did not get independent observation");
            other.хозяин(stranger.getUuid());
            context.assertTrue(other.подЗемлёй().ждёт()==null,"owner switch retained pending ore target");
            other.discard();
            who.хозяин(stranger.getUuid());
            context.assertTrue(!Threat.validCompanionRecipient(who,owner,16)
                    && ПоказываетРуду.твой(who)==stranger,"old recipient survived owner change");
            context.assertTrue(cave.твоей(Items.DIAMOND)==Integer.MAX_VALUE
                    && ПодЗемлёй.тыДляРуды(who)==null,"owner switch transferred ore debt");
            who.хозяин(UUID.randomUUID());
            context.assertTrue(ПоказываетРуду.твой(who)==null,"absent owner acquired substitute");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(stranger);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200, batchId = "food")
    public void hungerInterruptsMiningWithoutCancellingOrder(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        who.заказДобычи().начать(owner, "minecraft:stone", 8);
        who.meters().set(Meters.СЫТОСТЬ, 1.0);
        who.bag().setStack(0, new ItemStack(Items.BREAD, 3));
        context.assertFalse(who.tasks().find(ДобычаПоЗаказу.class).claims(who), "starving work reclaimed movement");
        context.assertTrue(who.tasks().find(Поесть.class).claims(who), "food task unavailable with bread");
        context.assertTrue(context.getWorld().spawnEntity(who), "spawn failed");
        context.runAtTick(100, () -> {
            context.assertTrue(who.meters().value(Meters.СЫТОСТЬ) > 2.0, "Borya did not eat");
            context.assertTrue(who.заказДобычи().активен() && who.заказДобычи().надо() == 8,
                    "hunger cancelled the order");
            who.discard();
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 120, batchId = "faint")
    public void faintAndRecover(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        who.meters().set(Meters.ЭНЕРГИЯ, 0);
        who.setOnGround(true);
        context.assertTrue(context.getWorld().spawnEntity(who), "spawn failed");
        context.runAtTick(20, () -> {
            context.assertTrue(who.tasks().current() instanceof Faint, "exhaustion did not select Faint");
            who.meters().set(Meters.ЭНЕРГИЯ, 5);
        });
        context.runAtTick(40, () -> {
            context.assertFalse(who.tasks().current() instanceof Faint, "Faint never recovered");
            who.discard();
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "save")
    public void oldNbtRoundTrip(TestContext context) {
        BoryaEntity source = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        source.хозяин(owner);
        source.meters().set(Meters.СЫТОСТЬ, 4.25);
        source.meters().set(Meters.ЭНЕРГИЯ, 6.5);
        source.meters().set(Meters.ОТНОШЕНИЯ, 7.0);
        source.заказДобычи().начать(owner, "minecraft:stone", 9);
        source.заказДобычи().добыл(2);
        NbtCompound nbt = new NbtCompound();
        source.writeCustomDataToNbt(nbt);
        // Old saves never contained the optional deferred dimension transition.
        NbtCompound dimension = nbt.getCompound("mcfriend_другой_мир");
        dimension.remove("pendingDestination");
        dimension.remove("pendingOwner");
        BoryaEntity restored = companion(context, 2, 2);
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(owner.equals(restored.хозяин()), "owner lost");
        context.assertTrue(restored.meters().value(Meters.СЫТОСТЬ) == 4.25, "hunger lost");
        context.assertTrue(restored.meters().value(Meters.ЭНЕРГИЯ) == 6.5, "energy lost");
        context.assertTrue(restored.meters().value(Meters.ОТНОШЕНИЯ) == 7.0, "relationship lost");
        context.assertTrue(restored.заказДобычи().активен() && restored.заказДобычи().добыто() == 2,
                "order progress lost");
        context.assertTrue(source.tasks().find(Поесть.class) != restored.tasks().find(Поесть.class),
                "two companions share a task");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "survivalWakeCommand")
    public void survivalWakeCommandRequiresOwnerAndRangeButNotOp(TestContext context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var world = context.getWorld();
        var owner = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var who = companion(context, 1, 1);
        var other = companion(context, 2, 1);
        try {
            who.хозяин(owner.getUuid());
            other.хозяин(UUID.randomUUID());
            for (BoryaEntity one : List.of(who, other)) {
                NbtCompound state = new NbtCompound();
                one.writeCustomDataToNbt(state);
                state.putBoolean("Погиб", true);
                one.readCustomDataFromNbt(state);
                one.setHealth(1);
                context.assertTrue(world.spawnEntity(one), "companion did not spawn");
            }
            var dispatcher = world.getServer().getCommandManager().getDispatcher();
            owner.refreshPositionAndAngles(who.getX()+25.01, who.getY(), who.getZ(), 0, 0);
            guest.refreshPositionAndAngles(who.getX(), who.getY(), who.getZ(), 0, 0);
            context.assertTrue(dispatcher.execute("боря очнись", owner.getCommandSource().withLevel(0)) == 0
                    && who.погиб(), "wake accepted beyond 25 blocks");
            context.assertTrue(dispatcher.execute("боря очнись", guest.getCommandSource().withLevel(0)) == 0
                    && who.погиб() && other.погиб(), "stranger could wake foreign companion");
            owner.refreshPositionAndAngles(who.getX()+25, who.getY(), who.getZ(), 0, 0);
            var source = owner.getCommandSource().withLevel(0);
            context.assertFalse(source.hasPermissionLevel(2), "test must run without OP");
            var root = dispatcher.getRoot().getChild("боря");
            context.assertTrue(root.canUse(source) && root.getChild("очнись").canUse(source),
                    "ordinary command branches are not public");
            for (String name : List.of("моб", "recovery", "навыки", "баг", "запись", "повтор", "калибровка")) {
                var branch = root.getChild(name);
                context.assertTrue(branch != null && !branch.canUse(source)
                        && branch.canUse(source.withLevel(2)), "bad command permission: " + name);
            }
            context.assertTrue(root.getChild("answer") == null && root.getChild("talk") == null && root.getChild("строй")==null,
                    "retired chat dialogue commands registered");
            for (String old : List.of("mcfriend", "навыки", "строй", "баг", "запись", "повтор", "калибровка")) {
                context.assertTrue(dispatcher.getRoot().getChild(old) == null, "old standalone root: " + old);
            }
            context.assertTrue(dispatcher.execute("боря очнись", source) == 1
                    && !who.погиб() && other.погиб(), "owner wake failed at 25 blocks or affected other companion");
            who.setHealth(2);
            context.assertTrue(dispatcher.execute("боря очнись", source) == 0 && who.getHealth()==2,
                    "wake command healed conscious companion");
            context.complete();
        } finally {
            who.discard();
            other.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "fallen")
    public void fallenBeatsOtherBehavior(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Погиб", true);
        who.readCustomDataFromNbt(nbt);
        who.tasks().tick(who);
        context.assertTrue(who.tasks().current() instanceof Fallen, "Fallen priority lost");
        context.assertTrue(who.isInPose(EntityPose.SLEEPING), "fallen pose lost");
        who.очнуться();
        who.tasks().tick(who);
        context.assertFalse(who.tasks().current() instanceof Fallen, "recovery did not end Fallen");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sleep")
    public void tirednessElevatesSleepWithoutOverridingDanger(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        Sleep sleep = who.tasks().find(Sleep.class);
        context.assertTrue(sleep.rank(who) == 3, "ordinary sleep priority changed");
        who.meters().set(Meters.ЭНЕРГИЯ, 2);
        context.assertTrue(sleep.rank(who) > who.tasks().find(ДобычаПоЗаказу.class).rank(who),
                "exhausted sleep starved by work");
        context.assertTrue(sleep.rank(who) < who.tasks().find(Faint.class).rank(who),
                "sleep overrides emergency");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "fire")
    public void burningCompanionFindsWater(TestContext context) {
        floor(context);
        context.setBlockState(3, 1, 2, Blocks.WATER);
        BoryaEntity who = companion(context, 2, 2);
        who.setOnFireFor(5);
        Тушится extinguish = who.tasks().find(Тушится.class);
        context.assertTrue(extinguish.claims(who), "fire reaction did not find nearby water");
        context.assertTrue(context.getWorld().getFluidState(Тушится.куда(who))
                .isIn(net.minecraft.registry.tag.FluidTags.WATER), "fire reaction chose a non-water target");
        who.extinguish();
        context.assertTrue(extinguish.done(who), "fire reaction did not release after extinguishing");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "save")
    public void malformedMetersKeepValidDefaults(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        double relationship = who.meters().value(Meters.ОТНОШЕНИЯ);
        NbtCompound nbt = new NbtCompound();
        NbtCompound meters = new NbtCompound();
        meters.putDouble(Meters.СЫТОСТЬ, Double.NaN);
        meters.putDouble(Meters.ЭНЕРГИЯ, Double.POSITIVE_INFINITY);
        meters.putString(Meters.ОТНОШЕНИЯ, "broken");
        nbt.put("Показатели", meters);
        who.meters().load(nbt);
        context.assertTrue(who.meters().value(Meters.СЫТОСТЬ) == 10, "NaN poisoned hunger");
        context.assertTrue(who.meters().value(Meters.ЭНЕРГИЯ) == 10, "infinity poisoned energy");
        context.assertTrue(who.meters().value(Meters.ОТНОШЕНИЯ) == relationship, "wrong NBT type poisoned relationship");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dimension")
    public void deferredDimensionReactionSurvivesSave(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        who.другойМир().тыПерешёл(who, ДругойМир.Мир.ВЕРХ, ДругойМир.Мир.АД);
        NbtCompound saved = new NbtCompound();
        who.writeCustomDataToNbt(saved);
        BoryaEntity restored = companion(context, 2, 2);
        restored.readCustomDataFromNbt(saved);
        NbtCompound roundtrip = new NbtCompound();
        restored.другойМир().save(roundtrip);
        NbtCompound dimension = roundtrip.getCompound("mcfriend_другой_мир");
        context.assertTrue("АД".equals(dimension.getString("pendingDestination")) &&
                owner.equals(dimension.getUuid("pendingOwner")), "deferred transition lost");
        restored.другойМир().тыПерешёл(restored, ДругойМир.Мир.АД, ДругойМир.Мир.ВЕРХ);
        NbtCompound cleared = new NbtCompound();
        restored.другойМир().save(cleared);
        context.assertFalse(cleared.getCompound("mcfriend_другой_мир").contains("pendingDestination"),
                "returning owner retained stale transition");
        context.complete();
    }

    private static BlockPos bed(TestContext context) {
        BlockPos head = context.getAbsolutePos(new BlockPos(3, 1, 2));
        BlockPos foot = head.west();
        var state = Blocks.RED_BED.getDefaultState()
                .with(net.minecraft.block.BedBlock.FACING, net.minecraft.util.math.Direction.EAST);
        context.getWorld().setBlockState(foot, state.with(net.minecraft.block.BedBlock.PART,
                net.minecraft.block.enums.BedPart.FOOT));
        context.getWorld().setBlockState(head, state.with(net.minecraft.block.BedBlock.PART,
                net.minecraft.block.enums.BedPart.HEAD));
        return head;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bedThreatBarrier")
    public void outsideSpiderDoesNotBlockBedButExposedSpiderDoes(TestContext context) {
        floor(context);
        var world=context.getWorld();
        BlockPos head=bed(context);
        var who=companion(context,1,2);
        var spider=net.minecraft.entity.EntityType.SPIDER.create(world);
        context.assertTrue(spider!=null,"spider fixture not created");
        BlockPos outside=head.south(2);
        spider.refreshPositionAndAngles(outside.getX()+0.5,outside.getY(),outside.getZ()+0.5,0,0);
        spider.setAiDisabled(true);
        try {
            context.assertTrue(world.spawnEntity(spider),"spider fixture not spawned");
            context.assertTrue(Sleep.bedThreat(who,head)==spider,"exposed spider must block sleep");
            for(int x=0;x<5;x++) for(int y=1;y<=3;y++)
                context.setBlockState(x,y,3,Blocks.STONE);
            context.assertTrue(Sleep.bedThreat(who,head)==null,"outside spider blocked sleep through wall");
            for(int x=0;x<5;x++) for(int y=1;y<=3;y++)
                context.setBlockState(x,y,3,Blocks.GLASS);
            context.assertTrue(Sleep.bedThreat(who,head)==null,"glass barrier ignored");
            for(int x=0;x<5;x++) for(int y=1;y<=3;y++)
                context.setBlockState(x,y,3,Blocks.AIR);
            context.assertTrue(Sleep.bedThreat(who,head)==spider,"opening the barrier did not restore danger");
            context.complete();
        } finally { spider.discard();who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bedPhysicalApproach")
    public void bedRequiresPhysicalAccessAndApproachCells(TestContext context) {
        floor(context);
        var world=context.getWorld();
        BlockPos head=bed(context);
        BoryaEntity who=companion(context,0,2);
        try {
            // A wall between the companion and foot, but still inside the old 2-block radius.
            BlockPos wall=head.west(2);
            world.setBlockState(wall,Blocks.STONE.getDefaultState());
            world.setBlockState(wall.up(),Blocks.STONE.getDefaultState());
            context.assertFalse(Sleep.рядом(who,head),"bed accepted through wall");
            who.sleep(head);
            context.assertFalse(who.isSleeping(),"direct sleep bypassed physical access");
            var approaches=Sleep.bedApproaches(who,world,head);
            context.assertTrue(!approaches.isEmpty() && !approaches.contains(wall),"no safe alternative approach or wall chosen");
            BlockPos open=head.south();
            who.refreshPositionAndAngles(open.getX()+0.5,open.getY(),open.getZ()+0.5,0,0);
            context.assertTrue(Sleep.рядом(who,head),"open side not accepted");
            who.sleep(head);
            context.assertTrue(who.isSleeping(),"physical approach did not permit sleep");
            who.wakeUp();
            context.complete();
        } finally { if(who.isSleeping())who.wakeUp();who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bedLifecycle")
    public void sleepRestoresEnergyAndReleasesBed(TestContext context) {
        floor(context);
        BlockPos head = bed(context);
        BoryaEntity who = companion(context, 1, 2);
        var world = context.getWorld();
        long previousTime = world.getTimeOfDay();
        float previousRain = world.getRainGradient(1.0f);
        float previousThunder = world.getThunderGradient(1.0f);
        try {
            // GameTests share a world; changing day time does not refresh its cached skylight.
            world.setTimeOfDay(1000);
            world.setRainGradient(0);
            world.setThunderGradient(0);
            world.calculateAmbientDarkness();
            context.assertTrue(world.isDay(), "daylight fixture was not established");
            who.хозяин(UUID.randomUUID());
            context.assertFalse(who.шахта().заперта(), "unexpected cave-sleep fixture");
            who.meters().set(Meters.ЭНЕРГИЯ, 0.8);
            who.sleep(head);
            context.assertTrue(who.isSleeping(), "actual bed was not entered");
            who.tasks().tick(who);
            context.assertTrue(who.tasks().current() instanceof Sleep, "sleeping entity lost Sleep task");
            context.assertTrue(who.isSleeping(), "exhausted companion woke before recovery");
            double before = who.meters().value(Meters.ЭНЕРГИЯ);
            who.усталость().tick(who);
            context.assertTrue(who.meters().value(Meters.ЭНЕРГИЯ) > before,
                    "sleep did not restore energy");
            who.meters().set(Meters.ЭНЕРГИЯ, 6);
            who.tasks().tick(who);
            context.assertFalse(who.isSleeping(), "rested companion did not wake");
            context.assertTrue(Sleep.свободна(world, head), "bed remained occupied after waking");
            who.tasks().tick(who);
            context.assertFalse(who.tasks().current() instanceof Sleep, "finished sleep retained scheduler");
            context.complete();
        } finally {
            if (who.isSleeping()) who.wakeUp();
            world.setTimeOfDay(previousTime);
            world.setRainGradient(previousRain);
            world.setThunderGradient(previousThunder);
            world.calculateAmbientDarkness();
            who.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 800, batchId = "perceptionExpiry")
    public void sleepingCompanionForgetsOldThreats(TestContext context) {
        floor(context);
        BlockPos head = bed(context);
        BoryaEntity who = companion(context, 1, 2);
        var world = context.getWorld();
        var creeper = net.minecraft.entity.EntityType.CREEPER.create(world);
        context.assertTrue(creeper != null, "creeper creation failed");
        BlockPos at = context.getAbsolutePos(new BlockPos(1, 1, 3));
        creeper.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        creeper.setFuseSpeed(1);
        context.assertTrue(world.spawnEntity(creeper), "creeper spawn failed");
        who.age = 5;
        who.враги().tick(who);
        UUID threat = creeper.getUuid();
        context.assertTrue(who.враги().помнит(threat), "nearby hissing creeper was not heard");
        who.враги().стеречь(creeper);
        BoryaEntity other = companion(context, 2, 1);
        context.assertFalse(other.враги().помнит(threat), "enemy memory leaked between companions");
        who.sleep(head);
        who.age = 6;
        who.враги().tick(who);
        context.assertTrue(who.враги().злые().isEmpty(), "sleep retained active threats");
        context.assertFalse(who.враги().настороже(), "sleep retained guard gaze");
        context.assertTrue(who.враги().помнит(threat), "sleep erased recent memory immediately");
        creeper.discard();
        context.runAtTick(620, () -> {
            who.age = 10;
            who.враги().tick(who);
            context.assertFalse(who.враги().помнит(threat), "old threat never expired during sleep");
            who.wakeUp();
            who.discard();
            other.discard();
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "save")
    public void hungerEnergyDebtRejectsNonFiniteNbt(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        NbtCompound saved = new NbtCompound();
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -2.0}) {
            saved.putDouble("отнялГолод", invalid);
            who.усталость().load(saved);
            context.assertTrue(who.усталость().отнялГолод() == 0.0, "invalid hunger debt survived");
        }
        saved.putDouble("отнялГолод", 0.75);
        who.усталость().load(saved);
        context.assertTrue(who.усталость().отнялГолод() == 0.75, "valid old hunger debt lost");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "garden")
    public void gardenRepairOnlyRemembersConfirmedTrampling(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        BoryaEntity other = companion(context, 3, 3);
        var world = context.getWorld();
        BlockPos pos = context.getAbsolutePos(new BlockPos(2, 0, 2));
        world.setBlockState(pos, Blocks.FARMLAND.getDefaultState());
        GardenRepair repair = who.tasks().find(GardenRepair.class);
        repair.beforeLanding(world, pos);
        repair.afterLanding(world, pos);
        context.assertFalse(repair.pending(world, pos), "landing without trampling created work");
        repair.beforeLanding(world, pos);
        world.setBlockState(pos, Blocks.DIRT.getDefaultState());
        repair.afterLanding(world, pos);
        context.assertTrue(repair.pending(world, pos), "confirmed trample not remembered");
        context.assertFalse(other.tasks().find(GardenRepair.class).pending(world, pos), "repair leaked across companions");
        context.assertFalse(GardenRepair.till(who, world, pos, new ItemStack(Items.STICK)), "tilled without a hoe");
        world.setBlockState(pos, Blocks.GRASS_BLOCK.getDefaultState());
        context.assertTrue(repair.claims(who), "confirmed trampled bed forgotten after grass spread");
        context.assertTrue(repair.pending(world,pos), "grass spread removed pending repair");
        context.assertFalse(other.tasks().find(GardenRepair.class).pending(world,pos), "other companion claimed grass");
        world.setBlockState(pos, Blocks.FARMLAND.getDefaultState());
        context.assertFalse(repair.claims(who), "already repaired bed was claimed");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="farmFooting")
    public void farmlandJumpPolicyKeepsWalkingAndRejectsAirMoves(TestContext c){
        floor(c);var w=c.getWorld();var who=companion(c,1,1);
        try{
            var at=c.getAbsolutePos(new BlockPos(1,0,1));
            var to=at.east();var farm=Blocks.FARMLAND.getDefaultState();
            w.setBlockState(at,farm);w.setBlockState(to,farm);
            who.refreshPositionAndAngles(at.getX()+0.5,at.getY()+15.0/16.0,at.getZ()+0.5,0,0);
            who.setOnGround(true);
            var hop=(net.donila.friend.entity.Hop)who.getJumpControl();
            hop.setActive();
            c.assertFalse(hop.pressed(),"jump request allowed from farmland");
            c.assertFalse(net.donila.friend.move.FarmFooting.combatJumpAllowed(who),"combat jump allowed on field");
            var body=who.body(true);
            c.assertTrue(body.protectFarmland()&&body.digging(net.donila.friend.move.Moves.Digging.NO).hopping().protectFarmland(),"policy lost through body modifiers");
            var moves=new java.util.ArrayList<net.donila.friend.move.Move>();
            net.donila.friend.move.Moves.from(w,at,body,moves);
            c.assertTrue(moves.stream().anyMatch(m->m.to().equals(to)&&m.kind()==net.donila.friend.move.Move.Kind.WALK),"ordinary walking across farmland was blocked");
            c.assertFalse(moves.stream().anyMatch(m->net.donila.friend.move.FarmFooting.forbiddenMove(w,m,body.stepHeight())),"unsafe air move returned by router");
            for(var kind:List.of(net.donila.friend.move.Move.Kind.JUMP,net.donila.friend.move.Move.Kind.DROP,net.donila.friend.move.Move.Kind.ASCEND,net.donila.friend.move.Move.Kind.PILLAR)){
                var move=new net.donila.friend.move.Move(at,to,1,kind);
                c.assertTrue(net.donila.friend.move.FarmFooting.forbiddenMove(w,move,body.stepHeight()),"unsafe "+kind+" allowed");
            }
            var plain=at.south(3).east(3);
            who.refreshPositionAndAngles(plain.getX()+0.5,plain.getY()+1,plain.getZ()+0.5,0,0);who.setOnGround(true);
            hop.setActive();
            c.assertTrue(hop.pressed(),"ordinary jump was disabled away from farmland");
            c.complete();
        }finally{who.discard();}
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="farmLanding")
    public void accidentalFarmlandLandingPreservesCropAndVanillaFallDamage(TestContext c){
        floor(c);var w=c.getWorld();var who=companion(c,1,1);
        var cow=net.minecraft.entity.EntityType.COW.create(w);
        try{
            var at=c.getAbsolutePos(new BlockPos(1,0,1));
            var other=at.east(2);
            var farm=Blocks.FARMLAND.getDefaultState();
            var crop=Blocks.WHEAT.getDefaultState();
            w.setBlockState(at,farm);w.setBlockState(at.up(),crop);
            w.setBlockState(other,farm);
            float health=who.getHealth();
            Blocks.FARMLAND.onLandedUpon(w,farm,at,who,5.0f);
            c.assertTrue(w.getBlockState(at).equals(farm)&&w.getBlockState(at.up()).equals(crop),"Borya trampled crop on accidental landing");
            c.assertTrue(who.getHealth()<health,"farmland protection removed fall damage");
            c.assertFalse(who.tasks().find(GardenRepair.class).pending(w,at),"protected bed incorrectly queued for repair");
            // Vanilla mobs still trample if mob griefing is enabled. Distance >1.5 makes the roll certain.
            if(w.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_MOB_GRIEFING)){
                cow.refreshPositionAndAngles(other.getX()+0.5,other.getY()+1,other.getZ()+0.5,0,0);
                Blocks.FARMLAND.onLandedUpon(w,farm,other,cow,5.0f);
                c.assertTrue(w.getBlockState(other).isOf(Blocks.DIRT),"non-companion trampling was changed");
            }
            c.complete();
        }finally{who.discard();if(cow!=null)cow.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "garden")
    public void gardenPlantsBeetrootOnlyOnSuccessfulPlacement(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos farmland = context.getAbsolutePos(new BlockPos(2, 0, 2));
        world.setBlockState(farmland, Blocks.FARMLAND.getDefaultState());
        world.setBlockState(farmland.up().east(), Blocks.GLOWSTONE.getDefaultState());
        who.bag().setStack(0, new ItemStack(Items.BEETROOT_SEEDS, 2));
        world.setBlockState(farmland.up(), Blocks.STONE.getDefaultState());
        context.assertFalse(Земледелие.посадить(world, who, farmland, 0, true), "plant overwrote occupied space");
        context.assertTrue(who.bag().getStack(0).getCount() == 2, "failed planting consumed seeds");
        // Recreate farmland after the obstructing block may have trampled it.
        world.setBlockState(farmland.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(farmland, Blocks.FARMLAND.getDefaultState());
        context.assertTrue(Земледелие.посадить(world, who, farmland, 0, true), "beetroot planting failed");
        context.assertTrue(world.getBlockState(farmland.up()).isOf(Blocks.BEETROOTS), "wrong crop planted");
        context.assertTrue(who.bag().getStack(0).getCount() == 1, "planting did not consume exactly one seed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "herd")
    public void herdRequiresTwoCompatibleFoodItemsAndAdultAnimals(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        var cow = net.minecraft.entity.EntityType.COW.create(world);
        var other = net.minecraft.entity.EntityType.COW.create(world);
        var chicken = net.minecraft.entity.EntityType.CHICKEN.create(world);
        context.assertTrue(cow != null && other != null && chicken != null, "animal creation failed");
        cow.setPosition(who.getX()+1, who.getY(), who.getZ());
        other.setPosition(who.getX()-1, who.getY(), who.getZ());
        chicken.setPosition(who.getX(), who.getY(), who.getZ()+1);
        cow.setBreedingAge(0);
        other.setBreedingAge(0);
        chicken.setBreedingAge(0);
        java.util.List<net.minecraft.entity.passive.AnimalEntity> animals = java.util.List.of(cow, chicken, other);
        who.bag().setStack(0, new ItemStack(Items.WHEAT_SEEDS, 3));
        context.assertTrue(AnimalPairFeeding.find(who, animals) == null, "chicken food selected for cows");
        who.bag().setStack(1, new ItemStack(Items.WHEAT, 1));
        context.assertTrue(AnimalPairFeeding.find(who, animals) == null, "one wheat fed two cows");
        who.bag().setStack(2, new ItemStack(Items.WHEAT, 1));
        other.setBreedingAge(-100);
        context.assertTrue(AnimalPairFeeding.find(who, animals) == null, "baby selected for breeding");
        other.setBreedingAge(0);
        var pair = AnimalPairFeeding.find(who, animals);
        context.assertTrue(pair != null && AnimalPairFeeding.feed(who, pair, null), "adult pair not fed");
        context.assertTrue(cow.isInLove() && other.isInLove() && cow.canBreedWith(other),
                "fed cows did not become a valid vanilla breeding pair");
        context.assertFalse(chicken.isInLove(), "unrelated chicken fed");
        context.assertTrue(who.bag().getStack(1).isEmpty() && who.bag().getStack(2).isEmpty()
                && who.bag().getStack(0).getCount() == 3, "incorrect food accounting");
        context.assertTrue(AnimalPairFeeding.find(who, animals) == null, "already fed pair selected again");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "presentation")
    public void temporaryOffhandIsNotEquipmentOrSavedLoot(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var slot = net.minecraft.entity.EquipmentSlot.OFFHAND;
        Task flower = who.tasks().find(Цветок.class);
        Task fish = who.tasks().find(ДержитРыбу.class);
        who.equipStack(slot, new ItemStack(Items.SHIELD));
        who.setEquipmentDropChance(slot, 0.0f);
        ItemStack gift = new ItemStack(Items.COD, 5);
        who.showOffhand(flower, gift);
        context.assertTrue(who.shownOffhand().isOf(Items.COD) && who.shownOffhand().getCount() == 1,
                "visual copy incorrect");
        context.assertTrue(gift.getCount() == 5 && who.getOffHandStack().isOf(Items.SHIELD),
                "presentation changed source stack or real equipment");
        NbtCompound saved = new NbtCompound();
        who.writeCustomDataToNbt(saved);
        BoryaEntity loaded = companion(context, 2, 1);
        loaded.readCustomDataFromNbt(saved);
        context.assertTrue(loaded.getOffHandStack().isOf(Items.SHIELD) && loaded.shownOffhand().isEmpty(),
                "saved visual copy or lost shield");
        who.showOffhand(fish, new ItemStack(Items.SALMON));
        who.clearOffhand(flower);
        context.assertTrue(who.shownOffhand().isOf(Items.SALMON), "stale task cleared newer presentation");
        who.clearOffhand(fish);
        context.assertTrue(who.shownOffhand().isEmpty() && who.getOffHandStack().isOf(Items.SHIELD),
                "cleanup lost real equipment");
        who.equipStack(slot, ItemStack.EMPTY);
        who.showOffhand(flower, new ItemStack(Items.DIAMOND));
        who.clearOffhand(flower);
        context.assertTrue(who.getOffHandStack().isEmpty(), "visual gift became real item");
        who.equipStack(slot, new ItemStack(Items.IRON_AXE));
        who.setEquipmentDropChance(slot, 0.0f);
        NbtCompound realTool = new NbtCompound();
        who.writeCustomDataToNbt(realTool);
        loaded.readCustomDataFromNbt(realTool);
        context.assertTrue(loaded.getOffHandStack().isOf(Items.IRON_AXE), "new save stripped legitimate tool");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditMining")
    public void miningRejectsChangedAndUnbreakableBlocks(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
        context.assertFalse(BehaviorMining.breakExpected(who, world, at, Blocks.STONE.getDefaultState(), true),
                "stale mining state accepted");
        context.assertFalse(BehaviorMining.breakExpected(who, world, at, Blocks.BEDROCK.getDefaultState(), true),
                "unbreakable block accepted");
        context.assertTrue(world.getBlockState(at).isOf(Blocks.BEDROCK), "bedrock destroyed");
        world.setBlockState(at, Blocks.STONE.getDefaultState());
        context.assertTrue(BehaviorMining.breakExpected(who, world, at, Blocks.STONE.getDefaultState(), false),
                "valid mining failed");
        context.assertTrue(world.getBlockState(at).isAir(), "successful mining did not change world");
        context.assertFalse(BehaviorMining.breakExpected(who, world, at, Blocks.STONE.getDefaultState(), true),
                "already broken block paid twice");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditTransfer")
    public void giftReturnRespectsQuantityAndComponents(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        ItemStack custom = new ItemStack(Items.ARROW, 5);
        custom.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME, net.minecraft.text.Text.literal("reserved"));
        who.bag().setStack(0, custom);
        who.bag().setStack(1, new ItemStack(Items.ARROW, 2));
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.ARROW, 8));
        int returned = net.donila.friend.drop.Toss.returnMatching(who, who.bag(),
                new ItemStack(Items.ARROW, 4), who.getPos(), true);
        context.assertTrue(returned == 4 && who.bag().getStack(0).getCount() == 5
                && who.bag().getStack(1).isEmpty() && who.getMainHandStack().getCount() == 6,
                "wrong item, quantity or inventory source");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditShelter")
    public void shelterCleanupOnlyRemovesConfirmedUnchangedBlocks(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos own = context.getAbsolutePos(new BlockPos(2, 1, 1));
        BlockPos changed = context.getAbsolutePos(new BlockPos(2, 1, 2));
        BlockPos planned = context.getAbsolutePos(new BlockPos(1, 1, 2));
        for (BlockPos pos : java.util.List.of(own, changed, planned))
            world.setBlockState(pos, Blocks.COBBLESTONE.getDefaultState());
        who.shelterMemory().record(world, own);
        who.shelterMemory().record(world, changed);
        who.нораОткрыть(java.util.List.of(own, changed, planned));
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        BoryaEntity restored = companion(context, 1, 1);
        restored.readCustomDataFromNbt(nbt);
        world.setBlockState(changed, Blocks.OBSIDIAN.getDefaultState());
        context.assertTrue(restored.shelterMemory().matches(world, own), "owned state not restored");
        context.assertFalse(restored.shelterMemory().matches(world, changed), "replaced block still owned");
        Burrow.cleanup(restored, world);
        context.assertTrue(world.getBlockState(own).isAir(), "confirmed shelter block not removed");
        context.assertTrue(world.getBlockState(changed).isOf(Blocks.OBSIDIAN), "replaced block destroyed");
        context.assertTrue(world.getBlockState(planned).isOf(Blocks.COBBLESTONE), "unbuilt planned cell destroyed");
        context.assertTrue(restored.нораОткрыть().isEmpty(), "cleanup left active shelter");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "catnipReunion")
    public void catnipReunionPreservesExperienceAndRejectsOtherOwner(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var guest=net.donila.friend.test.ConnectedTestPlayer.create(context);
        BoryaEntity old=companion(context,1,1);
        BoryaEntity restored=companion(context,2,2);
        net.minecraft.entity.ItemEntity bait=null;
        try {
            old.хозяин(owner.getUuid());
            var tag=new NbtCompound();
            old.writeCustomDataToNbt(tag);
            tag.putInt("УровеньХп",3);
            tag.putFloat("БойОпыт",123.0f);
            old.readCustomDataFromNbt(tag);
            var profile=old.reunionSnapshot();
            restored.хозяин(owner.getUuid());
            restored.restoreReunionSnapshot(profile);
            var snapshot=restored.reunionSnapshot();
            context.assertTrue(snapshot.getInt("УровеньХп")==3 && snapshot.getFloat("БойОпыт")==123.0f,"companion experience lost");
            bait=new net.minecraft.entity.ItemEntity(world,restored.getX(),restored.getY(),restored.getZ(),
                    new ItemStack(net.donila.friend.item.ModItems.CATNIP,10));
            bait.setThrower(owner);
            bait.setVelocity(0,0,0);
            context.assertTrue(world.spawnEntity(bait),"bait fixture");
            context.assertTrue(Уход.validBait(bait,owner.getUuid()) && !Уход.validBait(bait,guest.getUuid()),"bait ownership");
            bait.getStack().decrement(1);
            context.assertFalse(Уход.validBait(bait,owner.getUuid()),"accepted nine leaves");
            bait.getStack().increment(1);
            restored.beginReunion(bait.getUuid());
            context.assertFalse(Уход.acceptBait(restored,guest,bait),"stranger accepted bait");
            context.assertFalse(Уход.acceptBait(restored,owner,bait),"non-departed owner accepted bait");
            var state=new NbtCompound();
            restored.writeCustomDataToNbt(state);
            context.assertTrue(state.getInt("ReunionPhaseV1")==1 && state.getUuid("ReunionOwnerV1").equals(owner.getUuid())
                    && state.getUuid("ReunionBaitV1").equals(bait.getUuid()),"reunion state not persistent");
            context.assertTrue(bait.getStack().getCount()==10,"refusal consumed bait");
            context.complete();
        } finally {
            if (bait!=null) bait.discard();
            old.discard(); restored.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "catnipCompletion")
    public void actualDepartureCanReturnExactlyOnceWithCatnip(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var guest=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var old=companion(context,1,1);
        BoryaEntity returned=null;
        net.minecraft.entity.ItemEntity bait=null;
        try {
            var spot=context.getAbsolutePos(new BlockPos(2,1,2));
            owner.refreshPositionAndAngles(spot.getX()+6.5,spot.getY(),spot.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(spot.getX()+8.5,spot.getY(),spot.getZ()+0.5,0,0);
            old.хозяин(owner.getUuid());
            var tag=new NbtCompound();
            old.writeCustomDataToNbt(tag);
            tag.putInt("УровеньХп",2);
            old.readCustomDataFromNbt(tag);
            context.assertTrue(world.spawnEntity(old),"departing companion fixture");
            net.donila.friend.entity.Появление.закрепить(old,owner);
            var profile=old.reunionSnapshot();
            Уход.уйти(old,world);
            context.assertTrue(old.isRemoved() && Уход.eligible(owner) && !Уход.eligible(guest),"departure owner was not isolated");
            bait=new net.minecraft.entity.ItemEntity(world,spot.getX()+0.5,spot.getY()+0.1,spot.getZ()+0.5,
                    new ItemStack(net.donila.friend.item.ModItems.CATNIP,12));
            bait.setThrower(owner);
            bait.setVelocity(0,0,0);
            context.assertTrue(world.spawnEntity(bait),"reunion bait fixture");
            var returningSpot=spot.west();
            returned=net.donila.friend.entity.Появление.spawnReturning(owner,returningSpot,bait.getUuid(),profile);
            context.assertTrue(returned!=null && returned.reunionApproaching(),"valid departure could not return");
            context.assertTrue(!net.donila.friend.entity.Появление.canReunite(owner,null),"provisional companion was not reserved");
            context.assertTrue(Уход.acceptBait(returned,owner,bait),"return could not take the valid nearby bait");
            context.assertTrue(returned.reunion().phase()==2 && bait.getStack().getCount()==2,"bait consumed incorrectly");
            context.assertTrue(!Уход.eligible(owner) && Уход.departedId(world.getServer(),old.getUuid()),"departure history cleared incorrectly");
            context.assertFalse(Уход.acceptBait(returned,owner,bait),"second bait use accepted");
            context.assertTrue(returned.reunionSnapshot().getInt("УровеньХп")==2,"returned entity lost experience");
            for (int i=0;i<140;i++) returned.reunion().chew();
            context.assertTrue(returned.reunion().phase()==3,"eating did not end in apology stage");
            context.complete();
        } finally {
            if (bait!=null) bait.discard();
            if (returned!=null) returned.discard();
            old.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDeparture")
    public void permanentDepartureIsIsolatedAndSaved(TestContext context) {
        UUID firstOwner = UUID.randomUUID(), secondOwner = UUID.randomUUID();
        UUID firstCompanion = UUID.randomUUID(), secondCompanion = UUID.randomUUID();
        Уход memory = new Уход();
        memory.recordDeparture(firstCompanion, firstOwner);
        Уход loaded = Уход.load(memory.writeNbt(new NbtCompound(), context.getWorld().getRegistryManager()),
                context.getWorld().getRegistryManager());
        context.assertTrue(loaded.blocksOwner(firstOwner) && loaded.departed(firstCompanion),
                "departure did not survive save");
        context.assertFalse(loaded.blocksOwner(secondOwner) || loaded.departed(secondCompanion),
                "one companion departure affected another owner");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBox")
    public void inventoryTransferSkipsBlockedTypeWithoutDuplicating(TestContext context) {
        var source = new net.minecraft.inventory.SimpleInventory(2);
        var target = new net.minecraft.inventory.SimpleInventory(1);
        source.setStack(0, new ItemStack(Items.COBBLESTONE, 8));
        source.setStack(1, new ItemStack(Items.ARROW, 5));
        target.setStack(0, new ItemStack(Items.ARROW, 60));
        int moved = net.donila.friend.box.Box.move(source, target, stack -> true, 20);
        context.assertTrue(moved == 4 && source.getStack(0).getCount() == 8
                && source.getStack(1).getCount() == 1 && target.getStack(0).getCount() == 64,
                "transfer failed to skip blocked item or conserve inventory");
        context.assertTrue(net.donila.friend.box.Box.move(source, source, stack -> true, 20) == 0,
                "self transfer was accepted");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPlacement")
    public void recentPlacementIdentifiesActualActor(TestContext context) {
        var world = context.getWorld();
        UUID actor = UUID.randomUUID();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        long tick = world.getTime();
        net.donila.friend.home.Placed.ставитНачал(world, actor);
        try {
            net.donila.friend.home.Placed.сменился(world, at, Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
        } finally {
            net.donila.friend.home.Placed.ставитКончил();
        }
        var memory = net.donila.friend.home.Placed.of(world);
        context.assertTrue(actor.equals(memory.placedBy(at, tick, tick)), "actual actor not recorded");
        context.assertTrue(memory.placedBy(at, tick + 1, tick + 1) == null, "stale placement attributed");
        net.donila.friend.home.Placed.сменился(world, at, Blocks.STONE.getDefaultState(), Blocks.AIR.getDefaultState());
        context.assertTrue(memory.placedBy(at, tick, tick) == null, "destroyed block still attributed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWorkshop")
    public void workshopPlacementConsumesOnlyOnSuccess(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 1, 3));
        ItemStack table = new ItemStack(Items.CRAFTING_TABLE);
        who.bag().setStack(0, table.copy());
        world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
        context.assertFalse(BehaviorMining.placeFromBag(who, world, at, Blocks.CRAFTING_TABLE.getDefaultState(), table),
                "occupied cell accepted");
        context.assertTrue(who.bag().getStack(0).isOf(Items.CRAFTING_TABLE), "failed placement consumed material");
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        context.assertTrue(BehaviorMining.placeFromBag(who, world, at, Blocks.CRAFTING_TABLE.getDefaultState(), table),
                "valid placement rejected");
        context.assertTrue(who.bag().getStack(0).isEmpty() && world.getBlockState(at).isOf(Blocks.CRAFTING_TABLE),
                "successful placement did not consume exactly one item");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWorkshopVisibility")
    public void workshopCannotCraftThroughWall(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 1, 1));
        world.setBlockState(at, Blocks.CRAFTING_TABLE.getDefaultState());
        context.assertTrue(Мастерская.доступен(who, world, at), "open table not reachable");
        world.setBlockState(at.west(), Blocks.STONE.getDefaultState());
        world.setBlockState(at.west().up(), Blocks.STONE.getDefaultState());
        context.assertFalse(Мастерская.доступен(who, world, at), "wall did not block crafting");
        world.setBlockState(at.west(), Blocks.AIR.getDefaultState());
        world.setBlockState(at.west().up(), Blocks.AIR.getDefaultState());
        context.assertTrue(Мастерская.доступен(who, world, at), "table not reachable after removing wall");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditGrove")
    public void grovePlantingRequiresMaterialAndValidSoil(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
        who.bag().setStack(0, new ItemStack(Items.OAK_SAPLING, 2));
        var hole = new Роща.Лунка(java.util.List.of(at), Items.OAK_SAPLING);
        context.assertFalse(who.роща().посадить(world, who, hole), "occupied grove cell accepted");
        context.assertTrue(who.bag().getStack(0).getCount() == 2, "failed grove placement consumed sapling");
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        context.assertTrue(who.роща().посадить(world, who, hole), "valid grove placement rejected");
        context.assertTrue(who.bag().getStack(0).getCount() == 1 && world.getBlockState(at).isOf(Blocks.OAK_SAPLING),
                "successful grove placement did not conserve saplings");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grovePause")
    public void grovePausePreventsPlantingAndSurvivesSave(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        who.bag().setStack(0, new ItemStack(Items.OAK_SAPLING, 2));
        Роща grove = who.роща();
        long now = world.getTime();
        grove.pausePlanting(now);
        context.assertTrue(grove.plantingPaused(now) && grove.plantingPaused(now + 23999L)
                && !grove.plantingPaused(now + 24000L), "grove pause expiry");
        context.assertFalse(new Роща().plantingPaused(now), "pause leaked to another grove");
        var hole = new Роща.Лунка(java.util.List.of(at), Items.OAK_SAPLING);
        context.assertFalse(grove.посадить(world, who, hole), "paused grove planted");
        context.assertTrue(world.getBlockState(at).isAir() && who.bag().getStack(0).getCount() == 2,
                "paused grove changed world or consumed sapling");
        context.assertFalse(new СажаетРощу().claims(who), "paused planting task accepted");
        NbtCompound saved = new NbtCompound();
        grove.сохранить(saved);
        Роща loaded = new Роща();
        loaded.прочитать(saved, now + 100L);
        context.assertTrue(loaded.plantingPaused(now + 100L) && !loaded.plantingPaused(now + 24000L), "pause did not survive load");
        saved.putLong("GrovePlantingPausedUntil", Long.MAX_VALUE);
        loaded.прочитать(saved, now);
        context.assertFalse(loaded.plantingPaused(now), "corrupt pause accepted");
        grove.resumePlanting();
        context.assertTrue(grove.посадить(world, who, hole), "manual resume did not allow planting");
        context.assertTrue(who.bag().getStack(0).getCount() == 1, "resume did not conserve saplings");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPendingReturn")
    public void pendingReturnReservesExactItemsAndSurvivesRejection(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        UUID recipient = UUID.randomUUID();
        who.bag().setStack(0, new ItemStack(Items.BREAD, 5));
        PendingReturns pending = who.снаряжение().returns();
        PendingReturns.Entry entry = pending.reserve(who, new ItemStack(Items.BREAD, 2), recipient, false, 80);
        context.assertTrue(entry != null && entry.stack().getCount() == 2 && who.bag().getStack(0).getCount() == 3,
                "reservation did not move exactly two items");
        context.assertFalse(pending.deliver(entry, e -> false), "rejected transfer reported success");
        context.assertTrue(pending.contains(entry), "rejected transfer lost reservation");
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        BoryaEntity loaded = companion(context, 2, 2);
        loaded.readCustomDataFromNbt(nbt);
        PendingReturns restored = loaded.снаряжение().returns();
        context.assertTrue(restored.snapshot().size() == 1 && loaded.bag().getStack(0).getCount() == 3,
                "reservation was duplicated or lost on save");
        PendingReturns.Entry saved = restored.snapshot().get(0);
        context.assertTrue(recipient.equals(saved.recipient()) && saved.stack().getCount() == 2,
                "saved reservation lost recipient or amount");
        context.assertTrue(restored.deliver(saved, e -> true), "valid delivery did not complete");
        context.assertFalse(restored.deliver(saved, e -> true), "same reservation delivered twice");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDepartureSave")
    public void confirmedDepartureIntentSurvivesSaveWithoutActingDuringLoad(TestContext context) {
        BoryaEntity source = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        source.хозяин(owner);
        NbtCompound state = new NbtCompound();
        source.writeCustomDataToNbt(state);
        state.putUuid("DepartureActorV1", owner);
        state.putUuid("DepartureOwnerV1", owner);
        BoryaEntity loaded = companion(context, 2, 2);
        loaded.readCustomDataFromNbt(state);
        NbtCompound saved = new NbtCompound();
        loaded.writeCustomDataToNbt(saved);
        context.assertTrue(owner.equals(saved.getUuid("DepartureActorV1")) && !loaded.isRemoved(),
                "confirmed intent was lost or executed during load");
        loaded.хозяин(UUID.randomUUID());
        NbtCompound changed = new NbtCompound();
        loaded.writeCustomDataToNbt(changed);
        context.assertFalse(changed.containsUuid("DepartureActorV1"), "old owner intent transferred to new owner");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditIdleNavigation")
    public void idleRejectsInvalidNavigationTarget(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        NothingToDo idle = new NothingToDo();
        int before = who.trip();
        context.assertFalse(idle.walkTo(who, null), "null destination reported accepted");
        context.assertTrue(who.trip() == before, "rejected destination changed navigation trip");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditReturnIsolation")
    public void pendingReturnQueuesArePerCompanion(TestContext context) {
        BoryaEntity first = companion(context, 1, 1), second = companion(context, 2, 2);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        var qa = first.снаряжение().returns();
        var qb = second.снаряжение().returns();
        var ea = qa.accept(new ItemStack(Items.WOODEN_AXE), a, first.age);
        var eb = qb.accept(new ItemStack(Items.STONE_AXE), b, second.age);
        context.assertFalse(qb.deliver(ea, entry -> true), "another companion consumed a reservation");
        context.assertTrue(qa.contains(ea) && qb.contains(eb), "reservation disappeared");
        context.assertTrue(qa.deliver(ea, entry -> true) && qb.contains(eb), "first delivery affected second companion");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWakeLifecycle")
    public void savedTicketSurvivesLookupAndIsRemovedOnDiscard(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        UUID id = who.getUuid();
        context.assertTrue(context.getWorld().spawnEntity(who), "spawn failed");
        context.assertTrue(net.donila.friend.entity.OwnLoading.requestWake(context.getWorld().getServer(), id),
                "loaded companion has no persisted location");
        who.discard();
        context.assertFalse(net.donila.friend.entity.OwnLoading.requestWake(context.getWorld().getServer(), id),
                "destroyed companion still has a saved location");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPartialShelter")
    public void cleanupIncludesConfirmedBlocksOutsideOldExitPlan(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        BlockPos first = context.getAbsolutePos(new BlockPos(1, 1, 2));
        BlockPos extra = context.getAbsolutePos(new BlockPos(3, 1, 2));
        BlockPos foreign = context.getAbsolutePos(new BlockPos(2, 1, 3));
        context.getWorld().setBlockState(first, Blocks.DIRT.getDefaultState());
        context.getWorld().setBlockState(extra, Blocks.DIRT.getDefaultState());
        context.getWorld().setBlockState(foreign, Blocks.STONE.getDefaultState());
        who.shelterMemory().record(context.getWorld(), first);
        who.нораОткрыть(java.util.List.of(first, foreign));
        who.shelterMemory().record(context.getWorld(), extra);
        Burrow.cleanup(who, context.getWorld());
        context.assertTrue(context.getWorld().getBlockState(first).isAir(), "planned temporary block left");
        context.assertTrue(context.getWorld().getBlockState(extra).isAir(), "partial repair block left");
        context.assertTrue(context.getWorld().getBlockState(foreign).isOf(Blocks.STONE), "unconfirmed block removed");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPillar")
    public void pillarDoesNotMineReplacementBlock(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        who.bag().setStack(0, new ItemStack(Items.DIRT, 8));
        Pillar pillar = Pillar.вверх(who, context.getWorld(), 1);
        context.assertTrue(pillar != null, "pillar setup rejected");
        BlockPos at = who.getBlockPos();
        context.getWorld().setBlockState(at, Blocks.DIRT.getDefaultState());
        pillar.recordPlaced(context.getWorld(), at);
        context.getWorld().setBlockState(at, Blocks.STONE.getDefaultState());
        who.refreshPositionAndAngles(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
        who.setOnGround(true);
        context.assertTrue(pillar.разобрать(who, context.getWorld()), "replacement should end dismantling");
        context.assertTrue(context.getWorld().getBlockState(at).isOf(Blocks.STONE), "foreign replacement was mined");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDisappearingFuse")
    public void removedFuseDoesNotKeepExplosionReactionForever(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        var tnt = net.minecraft.entity.EntityType.TNT.create(context.getWorld());
        context.assertTrue(tnt != null, "TNT entity was not created");
        tnt.refreshPositionAndAngles(who.getX() + 1, who.getY(), who.getZ(), 0, 0);
        context.assertTrue(context.getWorld().spawnEntity(tnt), "TNT spawn failed");
        Boom boom = who.tasks().find(Boom.class);
        boom.фитиль(who, tnt, null);
        context.assertFalse(boom.done(who), "fuse did not start reaction");
        tnt.discard();
        for (int i = 0; i < 40; i++) boom.tick(who);
        context.assertTrue(boom.done(who), "removed fuse left reaction stuck");
        boom.end(who);
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditLegacyProgress")
    public void malformedLegacyProgressCannotPoisonRelationships(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        nbt.putFloat("Скука", Float.NaN);
        nbt.putFloat("Обида", Float.POSITIVE_INFINITY);
        nbt.putFloat("Уважение", 7.0f);
        nbt.putString("Доверие", "invalid");
        nbt.putFloat("БойОпыт", Float.NaN);
        nbt.putInt("УровеньХп", Integer.MAX_VALUE);
        nbt.putInt("УровеньВын", -123);
        nbt.putFloat("ДальнийОпыт", Float.NEGATIVE_INFINITY);
        nbt.putInt("ДальнийУровень", 900);
        who.readCustomDataFromNbt(nbt);
        context.assertTrue(Float.isFinite(who.скука()) && Float.isFinite(who.отношение()), "nonfinite social state");
        context.assertTrue(who.уважение() == 7.0f && who.доверие() == 5.0f, "valid relationship data not preserved");
        context.assertTrue(who.уровеньХп() == 10 && who.уровеньВыносливости() == 0, "legacy levels not bounded");
        context.assertTrue(who.дальнийУровень() == 10 && Float.isFinite(who.дальнийОпыт())
                && Float.isFinite(who.доляХп()), "invalid combat progression survived load");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditSurfaceCancellation")
    public void surfaceSearchCanBeCancelledWithoutMovingCompanion(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        BlockPos before = who.getBlockPos();
        var world=context.getWorld();
        var stats=net.donila.friend.move.Thinker.diagnostics();
        var search=net.donila.friend.move.Thinker.startCave(world,before,who.body(),java.util.Set.of(),java.util.Set.of(),java.util.Set.of());
        search.drop();
        context.assertTrue(net.donila.friend.move.Thinker.diagnostics().cancelled()==stats.cancelled()+1,"cave search cancellation not recorded");
        context.assertTrue(search.caveResult()==null && who.getBlockPos().equals(before),"cancelled search changed entity");
        // Also exercise the actual Walker request, cancellation and ownership boundary.
        for(int y=2;y<=9;y++)world.setBlockState(before.up(y),Blocks.STONE.getDefaultState(),18);
        var target=before.east(2);
        context.assertTrue(who.sendToExact(target) && who.surfaceNavigationActive(),"surface request was not activated");
        long revision=who.navigationRevision();
        who.stop();
        context.assertTrue(who.navigationRevision()>revision && !who.surfaceNavigationActive()
                && who.цельХода()==null && who.getBlockPos().equals(before),"stopped surface order survived");

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditThreatOwner")
    public void absentOwnerDoesNotSelectNearbyThreatPartner(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        who.хозяин(UUID.randomUUID());
        context.assertTrue(Threat.companionPlayer(who, 64) == null, "absent owner acquired a substitute");
        context.assertTrue(Foe.игрок(who, 64) == null, "fear selected unrelated player");
        context.assertTrue(Boom.игрок(who) == null, "explosion reaction selected unrelated player");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditRecovery")
    public void recoveryRefusesLoadedCompanionAndUnknownUuid(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        context.assertTrue(context.getWorld().spawnEntity(who), "spawn failed");
        var server = context.getWorld().getServer();
        UUID id = who.getUuid();
        context.assertFalse(net.donila.friend.entity.Появление.recoveryStatus(server, id).isEmpty(), "missing diagnostics");
        context.assertFalse(net.donila.friend.entity.Появление.forgetMissing(server, id), "removed loaded companion record");
        context.assertTrue(net.donila.friend.entity.OwnLoading.requestWake(server, id), "live record was lost");
        context.assertFalse(net.donila.friend.entity.Появление.forgetMissing(server, UUID.randomUUID()), "unknown uuid was repaired");
        who.discard();
        context.assertTrue(net.donila.friend.entity.Появление.recoveryStatus(server, id).isEmpty(), "record survived discard");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditMineThreatIsolation")
    public void mineThreatMemoryIsPerCompanionAndPosition(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 3, 3);
        UUID mob = UUID.randomUUID();
        BlockPos from = first.getBlockPos(), target = second.getBlockPos();
        MineThreatMemory a = first.mineThreatMemory(), b = second.mineThreatMemory();
        a.remember(false, mob, from, target, 10, false);
        context.assertTrue(Boolean.FALSE.equals(a.cached(false, mob, from, target, 11)), "own cache lost");
        context.assertTrue(b.cached(false, mob, from, target, 11) == null, "another companion inherited safety");
        context.assertTrue(a.cached(false, mob, from.up(), target, 12) == null, "old position reused");
        a.remember(true, mob, from, target, 20, true);
        context.assertTrue(a.cached(true, mob, from, target, 41) == null, "expired reachability reused");
        context.assertTrue(b.retreat == null && a.passages().isEmpty() && b.passages().isEmpty(), "shared retreat state");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditOwnerAlias")
    public void liveForeignAliasRepairsWithoutErasingCompanion(TestContext context) {
        floor(context);
        var world = context.getWorld();
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        BoryaEntity first = companion(context, 1, 1);
        first.хозяин(owner);
        context.assertTrue(world.spawnEntity(first), "first spawn failed");
        first.хозяин(other); // Simulate a legacy index pointing to a foreign live companion.
        BoryaEntity second = companion(context, 3, 3);
        second.хозяин(owner);
        context.assertTrue(world.spawnEntity(second), "second spawn failed");
        var server = world.getServer();
        var status = net.donila.friend.entity.Появление.recoveryStatus(server, second.getUuid());
        context.assertTrue(status.contains("indexed owner: " + owner), "actual owner's index was not repaired");
        context.assertFalse(net.donila.friend.entity.Появление.recoveryStatus(server, first.getUuid()).contains("indexed owner: " + owner), "foreign alias survived");
        context.assertTrue(net.donila.friend.entity.OwnLoading.requestWake(server, first.getUuid()), "foreign companion ticket removed");
        context.assertFalse(net.donila.friend.entity.Появление.unlinkForeign(server, owner, second.getUuid()), "real owner unlinked");
        first.discard();
        second.discard();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBlockedExit")
    public void blockedShelterExitPreservesReplacementAndTerminates(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        BlockPos at = who.getBlockPos().east();
        var world = context.getWorld();
        world.setBlockState(at, Blocks.DIRT.getDefaultState());
        who.shelterMemory().record(world, at);
        who.нораОткрыть(java.util.List.of(at));
        world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
        context.assertTrue(Burrow.открыть(who, world, new Object()) == Burrow.ExitResult.BLOCKED, "blocked exit reported success or hung");
        context.assertTrue(who.нораОткрыть().isEmpty() && world.getBlockState(at).isOf(Blocks.BEDROCK), "replacement destroyed or exit retained");
        for (int i = 0; i < 400; i++) context.assertTrue(who.shelterMemory().retryExit(at), "budget exhausted early");
        context.assertFalse(who.shelterMemory().retryExit(at), "retry budget unbounded");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFoodReservation")
    public void delayedFoodReservesExactCookedItemAndRecipient(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        who.bag().setStack(0, new ItemStack(Items.BEEF, 3));
        who.bag().setStack(1, new ItemStack(Items.BREAD, 2));
        Поесть task = who.tasks().find(Поесть.class);
        context.assertTrue(task.reserveFood(who, UUID.randomUUID(), 1, false) == 0, "foreign gift accepted");
        context.assertTrue(task.reserveFood(who, owner, 1, false) == 1, "food reservation failed");
        var entries = who.снаряжение().returns().snapshot();
        context.assertTrue(entries.size() == 1 && entries.get(0).recipient().equals(owner)
                && entries.get(0).stack().isOf(Items.BREAD) && entries.get(0).stack().getCount() == 1, "wrong food reserved");
        context.assertTrue(who.bag().getStack(0).getCount() == 3 && who.bag().getStack(1).getCount() == 1, "wrong bag debit");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPillarBudget")
    public void pillarDescentHasBoundedFailureWithoutBreakingPlatform(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        who.bag().setStack(0, new ItemStack(Items.DIRT, 8));
        Pillar pillar = Pillar.вверх(who, context.getWorld(), 1);
        context.assertTrue(pillar != null, "pillar setup rejected");
        BlockPos at = who.getBlockPos();
        context.getWorld().setBlockState(at, Blocks.DIRT.getDefaultState());
        pillar.recordPlaced(context.getWorld(), at);
        who.refreshPositionAndAngles(at.getX()+0.5, at.getY()+1, at.getZ()+0.5, 0, 0);
        who.setOnGround(false);
        for (int i = 0; i < 400; i++) context.assertFalse(pillar.разобрать(who, context.getWorld()), "descent ended early");
        context.assertTrue(pillar.разобрать(who, context.getWorld()) && pillar.abandoned(), "descent did not terminate");
        context.assertTrue(context.getWorld().getBlockState(at).isOf(Blocks.DIRT), "platform destroyed on timeout");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditHungerDebt")
    public void hungerEnergyDebtCannotExceedActualDrain(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        var energy = who.meters().get(Meters.ЭНЕРГИЯ);
        energy.set(0.0001);
        energy.perMinute(1200);
        who.meters().set(Meters.СЫТОСТЬ, 0);
        who.усталость().tick(who);
        context.assertTrue(who.усталость().отнялГолод() == 0, "refunded energy that could not be lost");
        var nbt = new NbtCompound();
        nbt.putDouble("отнялГолод", 1.0e100);
        who.усталость().load(nbt);
        context.assertTrue(who.усталость().отнялГолод() <= 10, "unbounded legacy debt");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBunkerRecheck")
    public void bunkerRechecksDestroyedWallBeforeReportingReady(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        who.setOnGround(true);
        who.bag().setStack(0, new ItemStack(Items.DIRT, 64));
        var world = context.getWorld();
        Bunker bunker = Bunker.вокруг(who, world, null);
        context.assertTrue(bunker != null, "bunker setup failed");
        var cells = bunker.requiredCells();
        context.assertTrue(!cells.isEmpty(), "empty enclosure");
        for (BlockPos pos : cells) world.setBlockState(pos, Blocks.STONE.getDefaultState());
        context.assertTrue(bunker.готов(world), "completed enclosure not recognized");
        BlockPos hole = cells.get(0);
        world.setBlockState(hole, Blocks.AIR.getDefaultState());
        context.assertFalse(bunker.готов(world), "destroyed wall reported ready");
        context.assertTrue(bunker.строить(who, world), "repair rejected");
        context.assertTrue(bunker.готов(world) && world.getBlockState(hole).isOf(Blocks.DIRT), "missing cell not repaired");
        context.assertTrue(who.shelterMemory().matches(world, hole), "repair not tracked");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditExplicitAliasUnlink")
    public void explicitForeignUnlinkPreservesActualOwnerAndTicket(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        UUID oldOwner = UUID.randomUUID(), actual = UUID.randomUUID();
        who.хозяин(oldOwner);
        var world = context.getWorld();
        context.assertTrue(world.spawnEntity(who), "spawn failed");
        who.хозяин(actual);
        var server = world.getServer();
        context.assertTrue(net.donila.friend.entity.Появление.unlinkForeign(server, oldOwner, who.getUuid()), "foreign alias rejected");
        var status = net.donila.friend.entity.Появление.recoveryStatus(server, who.getUuid());
        context.assertTrue(status.contains("indexed owner: " + actual) && !status.contains("indexed owner: " + oldOwner), "owner index incorrect");
        context.assertTrue(net.donila.friend.entity.OwnLoading.requestWake(server, who.getUuid()) && who.isAlive(), "live entity or ticket lost");
        context.assertFalse(net.donila.friend.entity.Появление.unlinkForeign(server, actual, who.getUuid()), "actual owner can be unlinked");
        who.discard();
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDetachedFood")
    public void detachedFoodCannotRestoreHunger(TestContext context) {
        var bag = new net.minecraft.inventory.SimpleInventory(3);
        ItemStack bread = new ItemStack(Items.BREAD, 2);
        bag.setStack(0, bread);
        bag.setStack(0, new ItemStack(Items.BREAD, 3));
        context.assertTrue(net.donila.friend.food.Food.eat(bag, bread) == 0, "detached food restored hunger");
        context.assertTrue(bread.getCount() == 2 && bag.getStack(0).getCount() == 3, "detached food changed inventory");
        context.assertTrue(net.donila.friend.food.Food.eat(bag, bag.getStack(0)) > 0 && bag.getStack(0).getCount() == 2, "actual food not consumed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "catnipScene")
    public void catnipSceneConsumesOnlyAtBiteAndCleansUp(TestContext context) {
        floor(context);
        var who=companion(context,1,1);
        var task=new Поесть();
        var mint=net.donila.friend.item.ModItems.CATNIP;
        var duration=net.donila.friend.entity.CatnipScene.DURATION;
        var bite=net.donila.friend.entity.CatnipScene.BITE;
        try {
            who.meters().set("сытость",2);
            who.bag().setStack(0,new ItemStack(mint,2));
            task.begin(who);
            context.assertTrue(who.catnipSceneTick()==1 && who.shownOffhand().isOf(mint),"scene and leaf not shown");
            for (int i=1;i<bite;i++) task.tick(who);
            context.assertTrue(who.bag().getStack(0).getCount()==2,"leaf consumed before bite");
            task.end(who);
            context.assertTrue(who.catnipSceneTick()==0 && who.shownOffhand().isEmpty() && who.bag().getStack(0).getCount()==2,"cancel lost leaf or pose");
            task.begin(who);
            for (int i=1;i<=bite;i++) task.tick(who);
            context.assertTrue(who.bag().getStack(0).getCount()==1 && who.shownOffhand().isEmpty(),"bite did not consume exactly one");
            context.assertTrue(who.meters().value("сытость")==5.0,"wrong nutrition at bite");
            for (int i=bite+1;i<=duration;i++) task.tick(who);
            context.assertTrue(task.done(who) && who.catnipSceneTick()==0 && who.bag().getStack(0).getCount()==1,"scene did not end cleanly");
            task.end(who);
            context.assertTrue(net.donila.friend.entity.CatnipScene.seated(1)==0 && net.donila.friend.entity.CatnipScene.seated(duration)==0
                    && net.donila.friend.entity.CatnipScene.seated(40)==1,"sit transition endpoints");
            context.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "catnipFood")
    public void catnipHasDifferentPlayerAndCompanionNutrition(TestContext context) {
        var mint = new ItemStack(net.donila.friend.item.ModItems.CATNIP, 2);
        var food = mint.get(net.minecraft.component.DataComponentTypes.FOOD);
        context.assertTrue(food != null && food.nutrition() == 1 && food.canAlwaysEat(), "player must receive half a hunger icon");
        context.assertTrue(food.effects().stream().anyMatch(e -> e.effect().getEffectType().equals(net.minecraft.entity.effect.StatusEffects.NAUSEA) && e.probability() == 1.0f), "player nausea missing");
        context.assertTrue(Поесть.можноСамому(mint) && !Поесть.можноДать(mint), "catnip is a companion treat, not a player food delivery");
        var bag = new net.minecraft.inventory.SimpleInventory(1);
        bag.setStack(0, mint);
        context.assertTrue(net.donila.friend.food.Food.restores(mint) == 3.0, "companion nutrition must be three points");
        context.assertTrue(net.donila.friend.food.Food.eat(bag, mint.copy()) == 0.0, "detached treat must not restore food");
        context.assertTrue(net.donila.friend.food.Food.eat(bag, bag.getStack(0)) == 3.0 && bag.getStack(0).getCount() == 1, "one actual leaf consumed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditSnackWindow")
    public void snackRequestRejectsOlderAndExpiredGifts(TestContext context) {
        context.assertFalse(Голод.snackMatches(100, 99, 110), "older gift answered new request");
        context.assertFalse(Голод.snackMatches(100, 101, 701), "expired request accepted");
        context.assertFalse(Голод.snackMatches(100, 111, 110), "future gift accepted");
        context.assertTrue(Голод.snackMatches(100, 101, 110), "valid gift rejected");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBedPair")
    public void sleepRejectsBrokenOrOccupiedBedPair(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BlockPos head = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var state = Blocks.RED_BED.getDefaultState().with(net.minecraft.block.BedBlock.FACING, net.minecraft.util.math.Direction.NORTH);
        BlockPos foot = head.south();
        world.setBlockState(head, state.with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.HEAD), 2);
        context.assertFalse(Sleep.свободна(world, head), "head without foot accepted");
        world.setBlockState(foot, state.with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.FOOT), 2);
        context.assertTrue(Sleep.свободна(world, head), "valid bed rejected");
        world.setBlockState(foot, world.getBlockState(foot).with(net.minecraft.block.BedBlock.OCCUPIED, true), 2);
        context.assertFalse(Sleep.свободна(world, head), "occupied foot ignored");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWorkBlockMemory")
    public void workBlockMemorySurvivesNbtButRejectsReplacementAndLegacy(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at, Blocks.DIRT.getDefaultState());
        var request = new net.donila.friend.wood.Request(UUID.randomUUID(), at);
        request.столб.add(at);
        context.assertFalse(request.temporaryBlocks.matches(world, at), "legacy coordinate treated as owned");
        request.temporaryBlocks.record(world, at);
        var loaded = net.donila.friend.wood.Request.load(request.save());
        context.assertTrue(loaded.temporaryBlocks.matches(world, at), "confirmed work block not restored");
        world.setBlockState(at, Blocks.COBBLESTONE.getDefaultState());
        context.assertFalse(loaded.temporaryBlocks.matches(world, at), "replacement claimed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditRouteBlockMemory")
    public void routeBlockCleanupRequiresConfirmedState(TestContext context) {
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at, Blocks.DIRT.getDefaultState());
        Постройка memory = new Постройка();
        memory.положил(at);
        context.assertFalse(memory.matches(world, at), "old unverified coordinate accepted");
        memory.положил(world, at);
        NbtCompound nbt = new NbtCompound();
        memory.save(nbt);
        Постройка loaded = new Постройка();
        loaded.load(nbt);
        context.assertTrue(loaded.matches(world, at), "confirmed route block lost");
        world.setBlockState(at, Blocks.COBBLESTONE.getDefaultState());
        context.assertFalse(loaded.matches(world, at), "replacement route block accepted");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditContainerVisit")
    public void delayedContainerVisitRejectsReplacementAndDistance(TestContext context) {
        floor(context);
        BoryaEntity who = companion(context, 2, 2);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 3));
        world.setBlockState(at, Blocks.CHEST.getDefaultState());
        ContainerVisit visit = ContainerVisit.open(world, at, who);
        context.assertTrue(visit != null && visit.inventory(who) != null, "original chest rejected");
        var before = who.getPos();
        who.refreshPositionAndAngles(before.x + 10, before.y, before.z, 0, 0);
        context.assertTrue(visit.inventory(who) == null, "remote chest interaction accepted");
        who.refreshPositionAndAngles(before.x, before.y, before.z, 0, 0);
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        world.setBlockState(at, Blocks.CHEST.getDefaultState());
        context.assertTrue(visit.inventory(who) == null, "replacement chest accepted");
        visit.close();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditOreValidation")
    public void oreValidationRejectsNonOreAndWrongKind(TestContext context) {
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at, Blocks.DIRT.getDefaultState());
        context.assertFalse(Кирка.рудаЛи(world, at, null), "null ore classified dirt as ore");
        world.setBlockState(at, Blocks.IRON_ORE.getDefaultState());
        var kind = ПодЗемлёй.руда(world.getBlockState(at));
        context.assertTrue(kind != null && Кирка.рудаЛи(world, at, kind), "real ore rejected");
        world.setBlockState(at, Blocks.COAL_ORE.getDefaultState());
        context.assertFalse(Кирка.рудаЛи(world, at, kind), "changed ore accepted");
        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditCraftOverflow")
    public void producedOverflowIsRetainedAndFullQueuePreventsCraft(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        var queue = who.снаряжение().returns();
        for (int i = 0; i < who.bag().size(); i++) who.bag().setStack(i, new ItemStack(Items.COBBLESTONE, 64));
        context.assertTrue(queue.storeProduced(who, new ItemStack(Items.FURNACE)), "overflow not reserved");
        context.assertTrue(queue.snapshot().size() == 1 && queue.snapshot().get(0).stack().isOf(Items.FURNACE), "produced item lost");
        var entry = queue.snapshot().get(0);
        context.assertFalse(queue.deliver(entry, ignored -> false), "failed delivery removed output");
        context.assertTrue(queue.contains(entry), "output disappeared on failed delivery");
        while (queue.hasRoom()) queue.accept(new ItemStack(Items.STICK), null, who.age);
        int before = ДеревянныеВещи.камняУНего(who);
        context.assertTrue(before >= 8, "stone setup invalid");
        context.assertFalse(Печка.сделать(who, context.getWorld()), "crafted despite full output queue");
        context.assertTrue(ДеревянныеВещи.камняУНего(who) == before, "ingredients consumed despite refusal");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditChestPair")
    public void sharedBoxRejectsBrokenDoubleChest(TestContext context) {
        var world = context.getWorld();
        BlockPos first = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var state = Blocks.CHEST.getDefaultState()
                .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, net.minecraft.util.math.Direction.NORTH);
        var left = state.with(net.minecraft.state.property.Properties.CHEST_TYPE, net.minecraft.block.enums.ChestType.LEFT);
        BlockPos second = first.offset(net.minecraft.block.ChestBlock.getFacing(left));
        world.setBlockState(first, left, 2);
        context.assertTrue(net.donila.friend.box.Box.at(world, first) == null, "orphan chest half accepted");
        world.setBlockState(second, state.with(net.minecraft.state.property.Properties.CHEST_TYPE, net.minecraft.block.enums.ChestType.RIGHT), 2);
        var inventory = net.donila.friend.box.Box.at(world, first);
        context.assertTrue(inventory != null && inventory.size() == 54, "valid double chest rejected");
        world.setBlockState(second, Blocks.BARREL.getDefaultState(), 2);
        // Vanilla may normalize the surviving half to SINGLE during replacement.
        // Restore the deliberately malformed state so this tests the double-chest guard.
        world.setBlockState(first, left, 2);
        context.assertTrue(world.getBlockState(first).get(net.minecraft.state.property.Properties.CHEST_TYPE)
                == net.minecraft.block.enums.ChestType.LEFT, "malformed chest fixture was normalized");
        context.assertTrue(net.donila.friend.box.Box.at(world, first) == null, "unrelated replacement accepted as chest half");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditSparseMobCount")
    public void hostileCountHandlesEmptyAndDistantChunkSets(TestContext context) {
        var world = context.getWorld();
        var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(world);
        context.assertTrue(zombie != null, "zombie creation failed");
        BlockPos pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        zombie.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        context.assertTrue(world.spawnEntity(zombie), "zombie spawn failed");
        try {
            long here = net.minecraft.util.math.ChunkPos.toLong(pos);
            long distant = net.minecraft.util.math.ChunkPos.toLong(100000, 100000);
            context.assertTrue(net.donila.friend.entity.ЗлыеВокругБори.злых(world, java.util.Set.of()) == 0, "empty selection counted mobs");
            int local = net.donila.friend.entity.ЗлыеВокругБори.злых(world, java.util.Set.of(here));
            context.assertTrue(local >= 1, "loaded hostile mob not counted");
            context.assertTrue(net.donila.friend.entity.ЗлыеВокругБори.злых(world, java.util.Set.of(here, distant)) == local, "distant empty chunk changed count");
        } finally {
            zombie.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditResourceLimits")
    public void failedStoneSitesAndBrokenFurnaceBaselineSurviveSafely(TestContext context) {
        var wood = new ЗапасДерева();
        for (int i=0;i<200;i++) wood.запомнитьБезКамня(new BlockPos(i,64,0));
        context.assertTrue(wood.безКамня.size()==ЗапасДерева.MAX_FAILED_STONE_SITES
                && !wood.безКамня.contains(new BlockPos(0,64,0)), "failed sites grew without bound");
        wood.запомнитьБезКамня(new BlockPos(199,64,0));
        context.assertTrue(wood.безКамня.size()==ЗапасДерева.MAX_FAILED_STONE_SITES,"duplicate failed site added");
        NbtCompound old = new NbtCompound();
        old.putLong("ЖелезоСломана",new BlockPos(5,64,5).asLong());
        old.putInt("ЖелезоСЗемли",7);
        var iron = new ЗапасЖелеза();
        iron.прочитать(old);
        NbtCompound saved = new NbtCompound();
        iron.сохранить(saved);
        context.assertTrue(!saved.contains("ЖелезоСЗемлиБыло"), "legacy unknown baseline became a real observation");
        old.putInt("ЖелезоСЗемлиБыло",42);
        iron.прочитать(old);
        saved = new NbtCompound();
        iron.сохранить(saved);
        context.assertTrue(saved.getInt("ЖелезоСЗемлиБыло")==42
                && saved.getInt("ЖелезоСЗемли")==7, "broken furnace baseline lost on reload");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditResourceMemory")
    public void resourceMemoriesBoundMalformedNbtAndPreserveValidRecords(TestContext context) {
        long now = 100000L;
        var pos = new BlockPos(10,64,10);
        NbtCompound tag = new NbtCompound();
        tag.putLong("РощаУгол", pos.asLong());
        int[] heights = new int[400];
        java.util.Arrays.fill(heights,64);
        tag.putIntArray("РощаВерх", heights);
        tag.putBoolean("РощаСажал",true);
        var bad = new net.minecraft.nbt.NbtList();
        for (int i=0;i<100;i++) {
            NbtCompound entry = new NbtCompound();
            entry.putLong("Место",pos.east(i).asLong());
            entry.putLong("Когда",now);
            bad.add(entry);
        }
        tag.put("РощаПлохие",bad);
        var cuts = new net.minecraft.nbt.NbtList();
        for (int i=0;i<3;i++) {
            NbtCompound entry = new NbtCompound();
            entry.putLong("Низ",pos.east(i).asLong());
            entry.putLong("Когда",now);
            entry.putInt("Заходов",0);
            entry.putDouble("X0",10+i-4);
            entry.putDouble("Y0",61);
            entry.putDouble("Z0",6);
            entry.putDouble("X1",i==1 ? Double.NaN : 15+i);
            entry.putDouble("Y1",i==2 ? 100000 : 80);
            entry.putDouble("Z1",15);
            cuts.add(entry);
        }
        tag.put("РощаСрубленные",cuts);
        var grove = new Роща();
        grove.прочитать(tag,now);
        NbtCompound saved = new NbtCompound();
        grove.сохранить(saved);
        context.assertTrue(grove.есть() && saved.getList("РощаПлохие",10).size()==24
                && saved.getList("РощаСрубленные",10).size()==1,"valid grove or bounded memory lost");
        heights[0]=Integer.MAX_VALUE;
        tag.putIntArray("РощаВерх",heights);
        grove.прочитать(tag,now);
        context.assertTrue(!grove.есть() && grove.угол()==null,"corrupt height accepted");
        var wood = new ЗапасДерева();
        tag.putLong("КаменьЛесенка",pos.asLong());
        tag.putInt("КаменьЛесенкаКуда",2);
        tag.putInt("КаменьЛесенкаГлубже",4);
        wood.прочитать(tag,now);
        context.assertTrue(pos.equals(wood.лесенка()) && wood.лесенкаГлубже()==4,"valid stone staircase lost");
        wood.ждатьПоказа(UUID.randomUUID());
        tag.putInt("КаменьЛесенкаГлубже",Integer.MAX_VALUE);
        wood.прочитать(tag,now);
        context.assertTrue(wood.лесенка()==null && !wood.показЖдёт(),"stale wood request or invalid staircase survived");
        var iron = new ЗапасЖелеза();
        tag.putLong("ЖелезоПлавит",pos.asLong());
        tag.putInt("ЖелезоПоложил",12);
        tag.putInt("ЖелезоЗабрал",5);
        tag.putInt("ЖелезоДолг",3);
        tag.putInt("ЖелезоДолгЧто",0);
        tag.putUuid("ЖелезоДолгКто",UUID.randomUUID());
        tag.putString("ЖелезоДолгВещь","minecraft:iron_ingot");
        iron.прочитать(tag);
        context.assertTrue(iron.моёВПечке()==7 && iron.долг()==3,"valid iron records lost");
        tag.putInt("ЖелезоПоложил",Integer.MAX_VALUE);
        tag.putInt("ЖелезоЗабрал",-1);
        tag.putInt("ЖелезоДолгЧто",Integer.MIN_VALUE);
        iron.прочитать(tag);
        context.assertTrue(iron.моёВПечке()==1_000_000 && iron.долг()==0,"invalid iron counts or debt accepted");
        iron.прочитать(new NbtCompound());
        context.assertTrue(iron.моёВПечке()==0 && iron.долг()==0 && iron.плавит()==null,"old iron state survived partial reload");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditMeterThresholds")
    public void activeMetersPreserveThresholdsWithoutLegacyGraph(TestContext context) {
        var meters = net.donila.friend.meter.Meters.forBorya(1.0, 1.0, 1.0);
        context.assertTrue(java.util.Arrays.equals(meters.get(Meters.СЫТОСТЬ).edges(), new double[]{3,5,7}),
                "satiety thresholds changed");
        context.assertTrue(java.util.Arrays.equals(meters.get(Meters.ОТНОШЕНИЯ).edges(), new double[]{1,4,6,8}),
                "relationship thresholds changed");
        context.assertTrue(meters.get(Meters.ВНИМАНИЕ).levels()==1, "attention threshold changed");
        context.assertTrue(java.util.Arrays.equals(meters.get(Meters.ЭНЕРГИЯ).edges(),new double[]{1,3,5}),
                "energy thresholds changed");
        meters.set(Meters.СЫТОСТЬ, 2.99);
        context.assertTrue(meters.level(Meters.СЫТОСТЬ)==0, "satiety below first threshold");
        meters.set(Meters.СЫТОСТЬ, 3.0);
        context.assertTrue(meters.level(Meters.СЫТОСТЬ)==1, "satiety at first threshold");
        context.assertTrue(TaskRegistry.all().stream().filter(task->task instanceof Поесть).count()==1,
                "active hunger task must exist exactly once");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPickupRecipient")
    public void reservedReturnIsNotCollectedByAnotherCompanion(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 2, 1);
        var world = context.getWorld();
        var item = new net.minecraft.entity.ItemEntity(world, first.getX(), first.getY(), first.getZ(),
                new ItemStack(Items.DIAMOND, 3));
        item.setThrower(first);
        item.setOwner(UUID.randomUUID());
        context.assertTrue(world.spawnEntity(item), "reserved item spawn failed");
        try {
            context.assertTrue(item.getOwner() == first, "thrower and pickup recipient were conflated");
            var area = item.getBoundingBox().expand(1);
            var bag = new net.minecraft.inventory.SimpleInventory(3);
            java.util.function.UnaryOperator<ItemStack> into = stack -> net.donila.friend.box.Box.insert(bag, stack);
            var wanted = net.donila.friend.drop.Drops.ЛЮБОЕ;
            context.assertTrue(net.donila.friend.drop.Drops.gather(first, area, into, wanted.and(e -> e == item)).isEmpty(),
                    "thrower collected a return reserved for a player");
            context.assertTrue(net.donila.friend.drop.Drops.gather(second, area, into, wanted.and(e -> e == item)).isEmpty(),
                    "other companion collected a return reserved for a player");
            context.assertTrue(item.isAlive() && item.getStack().getCount() == 3 && bag.isEmpty(), "reserved item changed");
            item.setOwner(second.getUuid());
            var taken = net.donila.friend.drop.Drops.gather(second, area, into, wanted.and(e -> e == item));
            context.assertTrue(taken.size() == 1 && taken.get(0).what().getCount() == 3
                    && bag.getStack(0).getCount() == 3 && !item.isAlive(), "intended recipient could not collect item");
        } finally {
            if (item.isAlive()) item.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPlacementScope")
    public void nestedPlacementScopeRestoredAfterException(TestContext context) {
        var world = context.getWorld();
        var outer = UUID.randomUUID();
        var inner = UUID.randomUUID();
        var at = context.getAbsolutePos(new BlockPos(1, 1, 1));
        var marks = net.donila.friend.home.Placed.of(world);
        long now = world.getTime();
        net.donila.friend.home.Placed.duringPlacement(world, outer, () -> {
            try {
                net.donila.friend.home.Placed.duringPlacement(world, inner, () -> {
                    net.donila.friend.home.Placed.сменился(world, at, Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
                    throw new IllegalStateException("test");
                });
            } catch (IllegalStateException expected) {
                context.assertTrue("test".equals(expected.getMessage()), "unexpected failure");
            }
            context.assertTrue(inner.equals(marks.placedBy(at, now, now)), "inner actor lost");
            net.donila.friend.home.Placed.duringPlacement(world, null, () -> {
                net.donila.friend.home.Placed.сменился(world, at.east(), Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
                return null;
            });
            context.assertTrue(marks.placedBy(at.east(), now, now) == null, "anonymous placement inherited player");
            net.donila.friend.home.Placed.сменился(world, at.south(), Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
            return null;
        });
        context.assertTrue(outer.equals(marks.placedBy(at.south(), now, now)), "outer actor not restored");
        net.donila.friend.home.Placed.сменился(world, at.west(), Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
        context.assertTrue(marks.placedBy(at.west(), now, now) == null, "scope leaked after return");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBuildState")
    public void projectDimensionAndMalformedNbt(TestContext context) {
        var kind = net.donila.friend.build.Чертёж.Вид.ДОМ;
        var at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        String dimension = context.getWorld().getRegistryKey().getValue().toString();
        var project = new net.donila.friend.build.Проект(kind, at, null, UUID.randomUUID(), dimension);
        var nbt = project.writeNbt();
        nbt.putInt("шаг", -15);
        var loaded = net.donila.friend.build.Проект.readNbt(nbt);
        context.assertTrue(loaded != null && loaded.шаг() == 0 && loaded.inDimension(dimension), "project state corrupted");
        loaded.bindDimension("minecraft:the_nether");
        context.assertTrue(loaded.inDimension(dimension), "saved project changed dimension");
        nbt.remove("dimension");
        var legacy = net.donila.friend.build.Проект.readNbt(nbt);
        legacy.bindDimension(dimension);
        context.assertTrue(legacy.inDimension(dimension), "legacy dimension not bound");
        nbt.remove("x");
        context.assertTrue(net.donila.friend.build.Проект.readNbt(nbt) == null, "missing coordinate defaulted to origin");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBuildMaterial")
    public void placementOnlyChargesForConfirmedBlock(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var element = new net.donila.friend.build.Чертёж.Элемент(0, 0, 0, Blocks.OAK_PLANKS.getDefaultState(), Items.OAK_PLANKS);
        var bag = new net.minecraft.inventory.SimpleInventory(3);
        bag.setStack(0, new ItemStack(Items.OAK_PLANKS, 2));
        world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
        context.assertFalse(Строит.placeElement(world, at, element, bag), "protected obstacle overwritten");
        context.assertTrue(bag.getStack(0).getCount() == 2, "rejected block spent materials");
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        context.assertTrue(Строит.placeElement(world, at, element, bag), "valid placement rejected");
        context.assertTrue(bag.getStack(0).getCount() == 1 && world.getBlockState(at).isOf(Blocks.OAK_PLANKS), "confirmed placement not charged");
        context.assertTrue(Строит.placeElement(world, at, element, bag) && bag.getStack(0).getCount() == 1, "existing matching block charged again");
        var water = new net.donila.friend.build.Чертёж.Элемент(0, 0, 0, Blocks.WATER.getDefaultState(), Items.WATER_BUCKET);
        bag.setStack(1, new ItemStack(Items.WATER_BUCKET));
        world.setBlockState(at.east(), Blocks.AIR.getDefaultState());
        context.assertTrue(Строит.placeElement(world, at.east(), water, bag) && bag.getStack(1).isOf(Items.BUCKET), "empty bucket lost");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditLoadedHazards")
    public void liveHazardAndRouteQueriesDoNotLoadUnknownChunks(TestContext context) {
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        BlockPos far = new BlockPos(at.getX() > 0 ? -29000000 : 29000000, at.getY(), 29000000);
        int cx = far.getX() >> 4, cz = far.getZ() >> 4;
        context.assertTrue(world.getChunkManager().getWorldChunk(cx, cz, false) == null, "far fixture is already loaded");
        var heat = net.donila.friend.move.Heat.of(world);
        context.assertTrue(heat.at(far) == 0, "unknown chunk considered cold and safe");
        context.assertFalse(net.donila.friend.move.Flood.around(world, far).flowing(), "unknown chunk created a water source");
        var body = net.donila.friend.entity.WalkerEntity.defaultBody();
        context.assertTrue(net.donila.friend.move.Escape.find(world, far, body, heat).isEmpty(), "escape originated in unknown terrain");
        var unreachable = net.donila.friend.move.Router.find(world, far, far, body);
        context.assertFalse(unreachable.reached(), "unknown origin reported reached");
        var arrived = net.donila.friend.move.Router.find(world, at, at, body);
        context.assertTrue(arrived.reached() && arrived.isEmpty(), "zero-length loaded route was reported as failed");
        var explorer = companion(context, 1, 1);
        var visited = new java.util.HashSet<BlockPos>();
        visited.add(at);
        context.assertTrue(Вылазка.дальше(world, explorer, new СвояШахта(), far, visited, true) == null,
                "cave exploration started in unknown terrain");
        context.assertTrue(visited.isEmpty(), "unknown origin leaked into visited cave cells");
        context.assertTrue(world.getChunkManager().getWorldChunk(cx, cz, false) == null, "hazard, route or cave lookup loaded a distant chunk");
        explorer.discard();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditImmutableRoute")
    public void routeAndDangerRetainDetachedLists(TestContext context) {
        var moves = new java.util.ArrayList<net.donila.friend.move.Move>();
        var route = new net.donila.friend.move.Route(moves, true, 0, false, 0);
        moves.add(null);
        context.assertTrue(route.isEmpty(), "caller changed published route");
        var threats = new java.util.ArrayList<net.minecraft.util.math.Vec3d>();
        var danger = new net.donila.friend.move.Danger(threats);
        threats.add(net.minecraft.util.math.Vec3d.ZERO);
        context.assertFalse(danger.есть(), "caller changed published threat snapshot");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "herdChestArbitration")
    public void herdDoesNotInterruptRoutineUnloading(TestContext context) {
        context.assertTrue(Животноводство.yieldsTo(new Разгрузка()), "herd interrupts routine unloading");
        context.assertFalse(Животноводство.yieldsTo(new Блоки()), "idle block task prevents animal work");
        context.assertFalse(Животноводство.yieldsTo(null), "idle companion cannot feed animals");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditRegistryRuntime")
    public void originalTasksRegisteredIndependentlyForEveryCompanion(TestContext context) {
        var original = java.util.Set.of("Fallen", "Faint", "Тушится", "Fight", "Foe", "Замурован", "Разгрузиться", "ДомойПешком", "УчитсяКопать", "ГрустьОКирке", "НоваяКирка", "РудуТебе", "ПослеСна", "Уступает", "Цветок", "ПоказываетРуду", "ПодбираетРуду", "Добывает", "Прислушивается", "ОтдаётРуду", "Разглядывает", "ИграетСКристаллами", "Ягоды", "ДержитРыбу", "ЗаПодарком", "Получил", "Вернуть", "Инструмент", "ДержитЦенное", "Поесть", "ПроситКусочек", "ПроситсяВШахту", "ПроситсяДнём", "ПроситсяНочью", "Follow", "Boom", "Ashore", "Fear", "Sleep", "Pickup", "BedCarry", "Grumble", "Tell", "Hide", "Wood", "СамВШахту", "Afar", "Разобрать", "Разгрузка", "РудаВСундук", "ЗаСаженцами", "СажаетРощу", "СаженцыВСундук", "КопаетКамень", "Блоки", "ДелаетВещи", "HomeIdle", "УВхода", "NothingToDo");
        var first = companion(context, 1, 1);
        var second = companion(context, 3, 3);
        var registered = new java.util.HashSet<String>();
        for (Task task : TaskRegistry.all()) {
            Class<? extends Task> type = task.getClass();
            context.assertTrue(registered.add(type.getSimpleName()), "duplicate task: " + type.getSimpleName());
            Task a = first.tasks().find(type);
            Task b = second.tasks().find(type);
            context.assertTrue(a != null && b != null && a != b && a != task && b != task,
                    "missing/shared task instance: " + type.getSimpleName());
        }
        context.assertTrue(original.size() == 59 && registered.containsAll(original), "original task missing at runtime");
        var additional = java.util.Set.of("Готовит", "CraterRepair", "GardenRepair", "Земледелие", "Животноводство", "Рыбалка", "Дозор", "Маршрут", "Строит", "ДобычаПоЗаказу", "КБлоку", "ЛутаетДанж", "Скука", "Оффлайн", "StockSurvey", "ReunionTask", "DelightKitchen", "CraftWork");
        var expected = new java.util.HashSet<>(original);
        expected.addAll(additional);
        context.assertTrue(expected.size() == 77 && registered.equals(expected),
                "unexpected registry: expected " + expected + ", got " + registered);
        first.discard();
        second.discard();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditBedTransfer")
    public void bedTransferPreservesObstaclesAndRequiresBothHalves(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var head = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var facing = net.minecraft.util.math.Direction.EAST;
        var foot = head.west();
        world.setBlockState(foot, Blocks.STONE.getDefaultState());
        context.assertFalse(net.donila.friend.home.BedTransfer.place(who, world, Blocks.RED_BED, head, facing),
                "bed overwrote an obstacle");
        context.assertTrue(world.getBlockState(foot).isOf(Blocks.STONE) && world.getBlockState(head).isAir(),
                "rejected placement changed either half");
        world.setBlockState(foot, Blocks.AIR.getDefaultState());
        context.assertTrue(net.donila.friend.home.BedTransfer.place(who, world, Blocks.RED_BED, head, facing), "valid bed placement failed");
        context.assertTrue(Sleep.свободна(world, head), "pair is not a usable bed");
        var savedFoot = world.getBlockState(foot);
        world.setBlockState(foot, savedFoot.with(net.minecraft.block.BedBlock.OCCUPIED, true), 18);
        context.assertFalse(net.donila.friend.home.BedTransfer.remove(who, world, head), "occupied bed removed");
        world.setBlockState(foot, savedFoot, 18);
        context.assertTrue(net.donila.friend.home.BedTransfer.remove(who, world, head), "valid bed removal failed");
        context.assertTrue(world.getBlockState(head).isAir() && world.getBlockState(foot).isAir(), "bed half survived transfer");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditTransferReject")
    public void rejectedItemDeliveryKeepsBagAndMainHand(TestContext context) {
        var who = companion(context, 2, 2);
        who.bag().setStack(0, new ItemStack(Items.RAW_IRON, 3));
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.RAW_IRON, 2));
        int sent = net.donila.friend.drop.Toss.transferMatching(who, who.bag(), new ItemStack(Items.RAW_IRON, 4), true, stack -> false);
        context.assertTrue(sent == 0 && who.bag().getStack(0).getCount() == 3 && who.getMainHandStack().getCount() == 2,
                "rejected delivery consumed inventory");
        sent = net.donila.friend.drop.Toss.transferMatching(who, who.bag(), new ItemStack(Items.RAW_IRON, 4), true, stack -> true);
        context.assertTrue(sent == 4 && who.bag().getStack(0).isEmpty() && who.getMainHandStack().getCount() == 1,
                "successful delivery did not consume exact count");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditWorkshopOwnership")
    public void workshopBlocksCannotBeRecoveredByAnotherCompanion(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var first = companion(context, 1, 1);
        var second = companion(context, 3, 3);
        var at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(at, Blocks.CRAFTING_TABLE.getDefaultState());
        context.assertFalse(ДеревянныеВещи.забратьВерстак(first, world, at), "unverified crafting table recovered");
        first.workshopBlocks().record(world, at);
        NbtCompound tag = new NbtCompound();
        first.writeCustomDataToNbt(tag);
        var loaded = companion(context, 1, 1);
        loaded.readCustomDataFromNbt(tag);
        context.assertTrue(loaded.workshopBlocks().matches(world, at), "workshop ownership lost on reload");
        context.assertFalse(ДеревянныеВещи.забратьВерстак(second, world, at), "other companion took crafting table");
        context.assertTrue(ДеревянныеВещи.забратьВерстак(first, world, at), "owner could not recover verified table");
        context.assertTrue(world.getBlockState(at).isAir(), "confirmed table not removed");
        context.assertFalse(first.workshopBlocks().matches(world, at), "ownership survived removal");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditContainerMemory")
    public void containerMemoryFollowsActualPlacementAndRemoval(TestContext context) {
        var world = context.getWorld();
        var at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var book = net.donila.friend.place.Book.of(world);
        var owner = UUID.randomUUID();
        net.donila.friend.home.Placed.duringPlacement(world, owner, () ->
                world.setBlockState(at, Blocks.CHEST.getDefaultState()));
        context.assertTrue(book.whose(at) == net.donila.friend.place.Book.Whose.OWN, "actual placement not remembered");
        book.looked(at, java.util.Set.of("old contents"), world.getTime());
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        world.setBlockState(at, Blocks.CHEST.getDefaultState());
        context.assertTrue(book.whose(at) == net.donila.friend.place.Book.Whose.UNKNOWN, "replacement inherited ownership");
        context.assertFalse(book.found(at, "old contents", world.getTime()), "replacement inherited contents");
        book.own(at, net.donila.friend.place.Book.Whose.OWN);
        book.setDirty(false);
        book.own(at, net.donila.friend.place.Book.Whose.UNKNOWN);
        context.assertTrue(book.isDirty(), "forgetting ownership was not persisted");
        var tag = new NbtCompound();
        book.save(tag);
        var restored = new net.donila.friend.place.Book();
        restored.load(tag);
        context.assertTrue(restored.whose(at) == net.donila.friend.place.Book.Whose.UNKNOWN, "forgotten ownership restored");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditHomeMemory")
    public void homeMemoryRejectsBrokenGeometryAndPresenceRecords(TestContext context) {
        var root = new NbtCompound();
        var home = new NbtCompound();
        home.putDouble("x", 2);
        home.putDouble("z", 2);
        home.putInt("низ", 0);
        home.putInt("верх", 4);
        home.putIntArray("углыX", new int[]{0, Float.floatToIntBits(4), Float.floatToIntBits(4), 0});
        home.putIntArray("углыZ", new int[]{0, 0, Float.floatToIntBits(4), Float.floatToIntBits(4)});
        home.putDouble("вероятность", 0.8);
        root.put("Дом", home);
        var memory = new net.donila.friend.home.HomeMemory();
        memory.load(root);
        context.assertTrue(memory.дом() != null, "valid old home rejected");
        home.putIntArray("углыZ", new int[]{0});
        memory.load(root);
        context.assertTrue(memory.дом() == null, "unequal polygon arrays accepted");
        home.putDouble("x", Double.NaN);
        memory.load(root);
        context.assertTrue(memory.дом() == null, "nonfinite home accepted");
        var player = UUID.randomUUID();
        var data = new NbtCompound();
        var list = new net.minecraft.nbt.NbtList();
        var missing = new NbtCompound();
        missing.putLongArray("cells", new long[]{0});
        missing.putIntArray("seconds", new int[]{Float.floatToIntBits(5)});
        missing.putLongArray("ticks", new long[]{10});
        list.add(missing);
        var valid = missing.copy();
        valid.putUuid("player", player);
        valid.putLongArray("cells", new long[]{0, 1});
        valid.putIntArray("seconds", new int[]{Float.floatToIntBits(5), Float.floatToIntBits(Float.NaN)});
        valid.putLongArray("ticks", new long[]{10, 10});
        list.add(valid);
        data.put("players", list);
        var presence = net.donila.friend.home.Presence.load(data, context.getWorld().getRegistryManager());
        var zone = new net.donila.friend.home.Zones.Зона(new double[]{0,4,4,0}, new double[]{0,0,4,4}, 0, 8, 1);
        context.assertTrue(presence.сколько(player, zone, 4, 10) == 5.0, "valid presence lost or NaN contaminated memory");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditDiaryMemory")
    public void diaryReloadResetsTransientStateAndRejectsFutureEvents(TestContext context) {
        var diary = new net.donila.friend.diary.Diary();
        diary.write(100, "test", "", "", 1, "");
        context.assertTrue(diary.times(90, "test", 20) == 0, "future diary event counted");
        var saved = new NbtCompound();
        diary.save(saved);
        diary.load(saved);
        diary.write(101, "test", "", "", 1, "");
        context.assertTrue(diary.last("test").id() == 2, "diary IDs were not restored");
        diary.load(new NbtCompound());
        diary.write(102, "test", "", "", 1, "");
        context.assertTrue(diary.last("test").id() == 1, "empty reload retained stale ID");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFurnaceVisit")
    public void furnaceVisitAllowsLitChangeButRejectsReplacement(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 2, 2);
        var at = context.getAbsolutePos(new BlockPos(2, 1, 3));
        world.setBlockState(at, Blocks.FURNACE.getDefaultState());
        FurnaceVisit visit = FurnaceVisit.open(world, at, true);
        context.assertTrue(visit != null && visit.resolve(who, true) != null, "furnace visit rejected");
        world.setBlockState(at, world.getBlockState(at).with(net.minecraft.block.AbstractFurnaceBlock.LIT, true), 3);
        context.assertTrue(visit.resolve(who, true) != null, "lit transition invalidated same furnace");
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        world.setBlockState(at, Blocks.FURNACE.getDefaultState());
        context.assertTrue(visit.resolve(who, true) == null, "replacement furnace accepted");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFurnaceDebt")
    public void furnaceDebtDoesNotCreateIron(TestContext context) {
        var who = companion(context, 2, 2);
        var root = new NbtCompound();
        root.putInt("ЖелезоДолг", 32);
        root.putUuid("ЖелезоДолгКто", UUID.randomUUID());
        who.запасЖелеза().прочитать(root);
        context.assertTrue(who.запасЖелеза().долг() == 32, "debt fixture not loaded");
        who.запасЖелеза().наказать(who, context.getWorld(), null);
        context.assertTrue(who.запасЖелеза().долг() == 0, "expired debt not cleared");
        for (int i = 0; i < who.bag().size(); i++) {
            context.assertFalse(who.bag().getStack(i).isOf(Items.IRON_INGOT), "unpaid debt generated iron");
        }
        context.assertTrue(who.снаряжение().returns().snapshot().isEmpty(), "unpaid debt generated pending items");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditCookFirstClaim")
    public void cookingCanClaimOnFirstSearch(TestContext context) {
        floor(context);
        var who = companion(context, 2, 2);
        var world = context.getWorld();
        world.setBlockState(context.getAbsolutePos(new BlockPos(2, 1, 3)), Blocks.FURNACE.getDefaultState());
        who.bag().setStack(0, new ItemStack(Items.BEEF, 2));
        who.bag().setStack(1, new ItemStack(Items.COAL, 4));
        context.assertTrue(who.tasks().find(Готовит.class).claims(who), "first cooking scan suppressed by clock overflow");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditMineReload")
    public void mineReloadBoundsMalformedQuotaAndRecentMemory(TestContext context) {
        var mine = new СвояШахта();
        var root = new NbtCompound();
        var data = new NbtCompound();
        data.putLong("entry", BlockPos.ORIGIN.asLong());
        data.putLongArray("steps", new long[]{BlockPos.ORIGIN.asLong()});
        data.putLongArray("danger", new long[100]);
        data.putLongArray("walls", new long[100]);
        var trip = new NbtCompound();
        trip.putInt("quota", Integer.MAX_VALUE);
        trip.putIntArray("share", new int[]{-1, Integer.MAX_VALUE, Integer.MAX_VALUE});
        trip.putIntArray("got", new int[]{-3, Integer.MAX_VALUE, Integer.MAX_VALUE});
        trip.putString("step", "ВНИЗ");
        data.put("trip", trip);
        root.put("СвояШахта", data);
        mine.спокойноС(50);
        mine.load(root, 100);
        context.assertTrue(mine.опасные().size() == 24 && mine.стены().size() == 64, "unbounded recent mine memory");
        context.assertTrue(mine.поход().норма == 32 && mine.поход().всего() == 32, "invalid trip progress");
        context.assertTrue(mine.спокойноС() == -1, "stale calm timer retained");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditOreLedger")
    public void oreLedgerRejectsNegativeDeliveryAndOverflow(TestContext context) {
        var who = companion(context, 2, 2);
        var data = new NbtCompound();
        var list = new net.minecraft.nbt.NbtList();
        var entry = new NbtCompound();
        entry.putString("id", "minecraft:raw_iron");
        entry.putInt("n", Integer.MAX_VALUE);
        list.add(entry);
        list.add(entry.copy());
        data.put("КиркаСвояРуда", list);
        who.кирка().load(data);
        who.bag().setStack(0, new ItemStack(Items.RAW_IRON, 8));
        context.assertTrue(who.кирка().своя(who, Items.RAW_IRON) == 8, "ore ledger overflowed");
        who.кирка().отдал(Items.RAW_IRON, -1);
        context.assertTrue(who.кирка().своя(who, Items.RAW_IRON) == 8, "negative delivery changed ledger");
        who.кирка().отдал(Items.RAW_IRON, Integer.MAX_VALUE);
        context.assertTrue(who.кирка().своя(who, Items.RAW_IRON) == 0, "delivered ore retained");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditRainOwner")
    public void delayedMineTripCannotSurviveOwnerChange(TestContext context) {
        var who = companion(context, 2, 2);
        who.хозяин(UUID.randomUUID());
        who.свояШахта().послеДождя(UUID.randomUUID(), context.getWorld().getTime());
        who.age = 20;
        who.свояШахта().tick(who);
        context.assertFalse(who.свояШахта().ждётДождя(), "foreign delayed order survived owner change");
        context.assertFalse(who.свояШахта().вПоходе(), "foreign delayed order started");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderHarvest")
    public void orderHarvestKeepsActualLootSeparateFromBag(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        UUID recipient = UUID.randomUUID();
        who.bag().setStack(0, new ItemStack(Items.DIRT, 17));
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 1));
        var world = context.getWorld();
        world.setBlockState(at, Blocks.DIRT.getDefaultState(), 3);
        context.assertTrue(OrderHarvest.harvestNatural(who, world, at, Blocks.DIRT.getDefaultState(), recipient), "valid harvest failed");
        var entries = who.снаряжение().returns().snapshot();
        context.assertTrue(entries.size() == 1 && entries.get(0).stack().isOf(Items.DIRT)
                && entries.get(0).stack().getCount() == 1 && recipient.equals(entries.get(0).recipient()), "actual loot lost");
        context.assertTrue(who.bag().getStack(0).getCount() == 17, "old reserves touched");
        context.assertFalse(OrderHarvest.harvestNatural(who, world, at, Blocks.DIRT.getDefaultState(), recipient), "repeat break succeeded");
        context.assertTrue(who.снаряжение().returns().snapshot().size() == 1, "repeat duplicated loot");
        who.заказДобычи().сбросить();
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        BoryaEntity restored = companion(context, 1, 2);
        restored.readCustomDataFromNbt(nbt);
        var saved = restored.снаряжение().returns().snapshot();
        context.assertTrue(saved.size() == 1 && recipient.equals(saved.get(0).recipient())
                && saved.get(0).stack().getCount() == 1, "cancel/reload lost recipient or loot");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderCapacity")
    public void orderHarvestRejectsFullQueueAndWrongTool(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 1, 1));
        UUID recipient = UUID.randomUUID();
        world.setBlockState(at, Blocks.DIAMOND_ORE.getDefaultState(), 3);
        context.assertFalse(OrderHarvest.harvestNatural(who, world, at, Blocks.DIAMOND_ORE.getDefaultState(), recipient), "ore mined without tool");
        world.setBlockState(at, Blocks.DIRT.getDefaultState(), 3);
        var pending = who.снаряжение().returns();
        while (pending.hasRoom()) pending.accept(new ItemStack(Items.STICK), recipient, who.age);
        context.assertFalse(OrderHarvest.harvestNatural(who, world, at, Blocks.DIRT.getDefaultState(), recipient), "full queue broke block");
        context.assertTrue(world.getBlockState(at).isOf(Blocks.DIRT), "rejected block disappeared");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderValidation")
    public void miningOrderValidationAndProgressAreBounded(TestContext context) {
        ЗаказДобычи order = new ЗаказДобычи();
        UUID owner = UUID.randomUUID();
        order.начать(owner, "minecraft:missing_block", 1);
        context.assertFalse(order.активен(), "unknown id accepted");
        order.начать(owner, "minecraft:chest", 1);
        context.assertFalse(order.активен(), "container order accepted");
        order.начать(owner, "minecraft:dirt", 129);
        context.assertFalse(order.активен(), "excessive order accepted");
        order.начать(owner, "minecraft:dirt", 2);
        order.добыл(-1);
        context.assertTrue(order.добыто() == 0, "negative progress");
        order.добыл(Integer.MAX_VALUE);
        context.assertTrue(!order.активен() && order.добыто() == 2, "progress overflow");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderOre")
    public void orderedOreUsesToolAndRawLoot(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        var at = context.getAbsolutePos(new BlockPos(2, 1, 1));
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        world.setBlockState(at, Blocks.IRON_ORE.getDefaultState(), 3);
        context.assertTrue(OrderHarvest.harvestNatural(who, world, at, Blocks.IRON_ORE.getDefaultState(), UUID.randomUUID()), "iron harvest failed");
        var entry = who.снаряжение().returns().snapshot().get(0);
        context.assertTrue(entry.stack().isOf(Items.RAW_IRON), "ore block substituted for raw loot");
        context.assertTrue(who.getMainHandStack().getDamage() == 1, "tool durability not charged");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildDoorPair")
    public void buildingDoorIsAtomicAndCostsOneItem(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var at = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var state = Blocks.OAK_DOOR.getDefaultState().with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.LOWER);
        var lower = new net.donila.friend.build.Чертёж.Элемент(0, 1, 0, state, Items.OAK_DOOR);
        var upper = new net.donila.friend.build.Чертёж.Элемент(0, 2, 0, state.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), null);
        var bag = new net.minecraft.inventory.SimpleInventory(2);
        bag.setStack(0, new ItemStack(Items.OAK_DOOR, 2));
        world.setBlockState(at.up(), Blocks.BEDROCK.getDefaultState(), 3);
        context.assertFalse(Строит.placeElement(world, at, lower, bag), "obstructed upper half accepted");
        context.assertTrue(bag.getStack(0).getCount() == 2 && world.getBlockState(at).isAir(), "failed door left mutation");
        world.setBlockState(at.up(), Blocks.AIR.getDefaultState(), 3);
        context.assertFalse(Строит.placeElement(world, at.up(), upper, bag), "free floating upper half accepted");
        context.assertTrue(Строит.placeElement(world, at, lower, bag), "valid door failed");
        context.assertTrue(world.getBlockState(at).isOf(Blocks.OAK_DOOR) && world.getBlockState(at.up()).isOf(Blocks.OAK_DOOR)
                && bag.getStack(0).getCount() == 1, "pair not installed or wrong material count");
        context.assertTrue(Строит.placeElement(world, at.up(), upper, bag) && bag.getStack(0).getCount() == 1, "upper charged twice");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildOrderPacket", tickLimit=150)
    public void buildingPacketRejectsLockedOwnerAndCancelsOnlyOwnOrders(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var guest=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var who=companion(c,1,1);
        var other=companion(c,2,1);
        who.хозяин(owner.getUuid());other.хозяин(guest.getUuid());
        owner.refreshPositionAndAngles(who.getX(),who.getY(),who.getZ(),0,0);
        guest.refreshPositionAndAngles(other.getX(),other.getY(),other.getZ(),0,0);
        c.assertTrue(world.spawnEntity(who)&&world.spawnEntity(other),"fixture spawn failed");
        var kind=net.donila.friend.build.Чертёж.Вид.ФАРМА;
        var dimension=world.getRegistryKey().getValue().toString();
        var request=new net.donila.friend.build.СтройкаКоманда.Request(0);
        c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,request)==0
                && who.стройки().первый()==null,"locked owner ordered a build");
        net.donila.friend.skills.WorldSkills.под(owner.getUuid());
        try {
            net.donila.friend.skills.OpenSkills.открыть("build","oak_log");
            net.donila.friend.skills.OpenSkills.открыть("build","bricks");
        } finally { net.donila.friend.skills.WorldSkills.назад(); }
        c.runAtTick(15,()->{
            c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,request)==0
                    && who.стройки().первый()==null,"tier II ordered a build");
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try { net.donila.friend.skills.OpenSkills.открыть("build","iron_pickaxe"); }
            finally {net.donila.friend.skills.WorldSkills.назад();}
        });
        c.runAtTick(30,()->{
            try {
            c.assertTrue(net.donila.friend.build.BuildSkills.buildings(who),"tier III missing");
            c.assertFalse(net.donila.friend.build.BuildSkills.procurement(who),"tier III gained procurement");
            c.assertFalse(net.donila.friend.build.BuildSkills.trader(who),"tier III gained trader");
            c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,request)==0
                    && who.стройки().первый()==null,"unselected ground accepted");
            // Build a real supported footprint, aim down at its exact center,
            // and order without a chest, even with no known home.
            var support=c.getAbsolutePos(new BlockPos(2,8,2));
            for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
                world.setBlockState(support.add(x,0,z),Blocks.STONE.getDefaultState(),18);
                for(int y=1;y<=4;y++)world.setBlockState(support.add(x,y,z),Blocks.AIR.getDefaultState(),18);
            }
            owner.refreshPositionAndAngles(support.getX()+.5,support.getY()+1,support.getZ()+.5,0,90);
            who.refreshPositionAndAngles(support.getX()+2.5,support.getY()+1,support.getZ()+.5,0,0);
            c.assertTrue(support.equals(net.donila.friend.build.СтройкаКоманда.targetSupport(owner)),"ground raycast missed");
            who.bag().setStack(0,new ItemStack(Items.OAK_FENCE,32));
            c.runAtTick(45,()->{
                owner.refreshPositionAndAngles(support.getX()+.5,support.getY()+1,support.getZ()+.5,0,90);
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(4,support.east()))==0,"forged preview anchor accepted");
            });
            c.runAtTick(60,()->{
                owner.refreshPositionAndAngles(support.getX()+.5,support.getY()+1,support.getZ()+.5,0,90);
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(0,support))==0,"order bypassed preview");
            });
            c.runAtTick(75,()->{
                owner.refreshPositionAndAngles(support.getX()+.5,support.getY()+1,support.getZ()+.5,0,90);
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(4,support))==1
                    && who.стройки().первый()==null,"preview started an actual order");
            });
            c.runAtTick(90,()->{
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(7))==1,"clear preview rejected");
            });
            c.runAtTick(105,()->{
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(0,support))==0,"cleared preview still confirmed");
            });
            c.runAtTick(120,()->{
                owner.refreshPositionAndAngles(support.getX()+.5,support.getY()+1,support.getZ()+.5,0,90);
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(4,support))==1,"restaging failed");
            });
            c.runAtTick(135,()->{
                try {
                // Look away and move outside the footprint: confirmation must not raycast again.
                owner.refreshPositionAndAngles(support.getX()+7.5,support.getY()+1,support.getZ()+.5,90,0);
                c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(owner,new net.donila.friend.build.СтройкаКоманда.Request(0,support))==1,"confirmed ground order without chest rejected");
                var project=who.стройки().первый();
                c.assertTrue(project!=null && project.место().equals(support.up()) && project.сундук()==null,"order moved or required storage");
                var loaded=net.donila.friend.build.Проект.readNbt(project.writeNbt());
                c.assertTrue(loaded!=null && loaded.место().equals(support.up()) && loaded.сундук()==null,"storage-free order not persisted");
                var task=new Строит();
                c.assertTrue(task.materialReady(who,world,project,Items.OAK_FENCE),"bag supply incorrectly required home/storage");
                c.assertFalse(task.materialReady(who,world,project,Items.WATER_BUCKET),"missing supply fabricated");
                c.assertTrue(who.стройки().первый()==project,"missing material cancelled order");
            c.assertTrue(other.стройки().tryOrder(new net.donila.friend.build.Проект(kind,other.getBlockPos(),null,guest.getUuid(),dimension)),"fixture guest order");
            // Guest can cancel only their own order, even while their skill is locked.
            c.assertTrue(net.donila.friend.build.СтройкаКоманда.handle(guest,new net.donila.friend.build.СтройкаКоманда.Request(3))==1
                    && other.стройки().первый()==null && who.стройки().первый()!=null,"cancellation crossed ownership");
            var gates=net.donila.friend.build.Чертёж.of(net.donila.friend.build.Чертёж.Вид.ТОРГ).элементы().stream()
                    .filter(e->e.состояние().isOf(Blocks.OAK_FENCE_GATE)).count();
            c.assertTrue(gates==2,"trading yard is sealed");
            c.complete();
                } finally {
                    who.discard();other.discard();
                    world.getServer().getPlayerManager().remove(guest);
                    world.getServer().getPlayerManager().remove(owner);
                }
            });
            } catch (RuntimeException e) {
                who.discard();other.discard();
                world.getServer().getPlayerManager().remove(guest);
                world.getServer().getPlayerManager().remove(owner);
                throw e;
            }
        });
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildSupplyRecipes", tickLimit=320)
    public void constructionSupplyUsesRealRecipesAndFurnace(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=UUID.randomUUID();
        who.хозяин(owner);
        var bag=who.bag();
        bag.setStack(0,new ItemStack(Items.WHITE_WOOL,2));
        bag.setStack(1,new ItemStack(Items.POPPY));
        bag.setStack(2,new ItemStack(Items.CORNFLOWER));
        bag.setStack(3,new ItemStack(Items.IRON_INGOT,2));
        bag.setStack(4,new ItemStack(Items.SAND));
        bag.setStack(5,new ItemStack(Items.RAW_IRON));
        bag.setStack(6,new ItemStack(Items.OAK_PLANKS,2));
        var pos=c.getAbsolutePos(new BlockPos(2,1,1));
        world.setBlockState(pos,Blocks.FURNACE.getDefaultState(),3);
        var furnace=Печка.тут(world,pos);
        c.assertTrue(furnace!=null,"real furnace not created");
        c.assertFalse(ConstructionRecipes.craft(who,world,Items.RED_DYE),"locked procurement crafted dye");
        net.donila.friend.skills.WorldSkills.под(owner);
        try {
            for(String id:List.of("oak_log","bricks","iron_pickaxe","chest"))
                net.donila.friend.skills.OpenSkills.открыть("build",id);
        } finally { net.donila.friend.skills.WorldSkills.назад(); }
        c.assertTrue(ConstructionRecipes.craft(who,world,Items.RED_DYE),"red dye recipe failed");
        c.assertTrue(ConstructionRecipes.craft(who,world,Items.BLUE_DYE),"blue dye recipe failed");
        c.assertTrue(ConstructionRecipes.craft(who,world,Items.RED_WOOL),"red wool recipe failed");
        c.assertTrue(ConstructionRecipes.craft(who,world,Items.BLUE_WOOL),"blue wool recipe failed");
        c.assertTrue(ConstructionRecipes.craft(who,world,Items.SHEARS),"shears recipe failed");
        c.assertTrue(ConstructionMaterialSearch.hasShears(who)
            && ConstructionRecipes.count(bag,Items.WHITE_WOOL)==0
            && ConstructionRecipes.count(bag,Items.IRON_INGOT)==0,"ingredients were not consumed");
        c.assertFalse(ConstructionRecipes.craft(who,world,Items.GLASS),"glass was fabricated without furnace");
        furnace.setStack(2,new ItemStack(Items.GOLD_INGOT));
        c.assertTrue(ConstructionSmelting.loadBatch(who,world,furnace,Items.SAND,Items.GLASS)==null
            && ConstructionRecipes.count(bag,Items.SAND)==1,"occupied furnace was overwritten");
        furnace.setStack(2,ItemStack.EMPTY);
        c.assertTrue(ConstructionSmelting.loadBatch(who,world,furnace,Items.SAND,Items.IRON_INGOT)==null
            && ConstructionRecipes.count(bag,Items.SAND)==1,"wrong recipe consumed input");
        c.assertTrue(ConstructionSmelting.loadBatch(who,world,furnace,Items.SAND,Items.GLASS)!=null
            && ConstructionRecipes.count(bag,Items.SAND)==0
            && furnace.getStack(0).isOf(Items.SAND)
            && furnace.getStack(2).isEmpty(),"glass not loaded as real furnace input");
        c.runAtTick(240,()->{
            c.assertTrue(furnace.getStack(2).isOf(Items.GLASS)
                && furnace.getStack(2).getCount()==1,"vanilla furnace did not produce glass");
            furnace.setStack(2,ItemStack.EMPTY);
            c.assertTrue(ConstructionSmelting.loadBatch(who,world,furnace,Items.RAW_IRON,Items.IRON_INGOT)!=null
                && ConstructionRecipes.count(bag,Items.RAW_IRON)==0
                && furnace.getStack(0).isOf(Items.RAW_IRON),"iron not loaded as real furnace input");
            c.complete();
        });
    }





    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildNaturalWood")
    public void constructionSearchUsesNaturalSpruceAndHarvestsWithIronAxe(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        var supply=new ConstructionMaterialSearch();
        try {
            who.хозяин(owner.getUuid());
            who.setOnGround(true);
            owner.refreshPositionAndAngles(who.getX()-1,who.getY(),who.getZ(),0,0);
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try {
                for(String id:List.of("oak_log","bricks","iron_pickaxe","chest"))
                    net.donila.friend.skills.OpenSkills.открыть("build",id);
                for(String id:List.of("и1","и2","и3"))
                    net.donila.friend.skills.OpenSkills.открыть("borya",id);
                var base=c.getAbsolutePos(new BlockPos(3,1,1));
                world.setBlockState(base.down(),Blocks.DIRT.getDefaultState(),18);
                for(int y=0;y<3;y++)world.setBlockState(base.up(y),Blocks.SPRUCE_LOG.getDefaultState(),18);
                for(var direction:net.minecraft.util.math.Direction.Type.HORIZONTAL)
                    world.setBlockState(base.up(2).offset(direction),Blocks.SPRUCE_LEAVES.getDefaultState(),18);
                var order=new net.donila.friend.build.Проект(net.donila.friend.build.Чертёж.Вид.ДОМ,
                    base.east(12),null,owner.getUuid(),world.getRegistryKey().getValue().toString());
                who.bag().setStack(0,new ItemStack(Items.IRON_AXE));
                supply.prepareWood(who,world,order,4);
                net.donila.friend.build.WoodPalette wood=null;
                for(int i=0;i<200&&wood==null;i++)wood=supply.chooseWood(who,world,order);
                c.assertTrue(wood==net.donila.friend.build.WoodPalette.SPRUCE,"construction scan ignored nearby spruce");
                order.selectWood(wood);
                for(int i=0;i<160&&world.getBlockState(base).isOf(Blocks.SPRUCE_LOG)&&world.getBlockState(base.up()).isOf(Blocks.SPRUCE_LOG);i++){
                    who.age++;supply.tick(who,world,order,Items.SPRUCE_LOG);
                }
                c.assertTrue(ConstructionRecipes.count(who.bag(),Items.SPRUCE_LOG)==0,"harvest went directly into bag");
                var drops=world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,who.getBoundingBox().expand(8))
                    .stream().filter(e->net.donila.friend.drop.Drops.ownConstructionDrop(who,e)).toList();
                c.assertTrue(drops.size()==1&&drops.get(0).getStack().isOf(Items.SPRUCE_LOG),"missing physical log");
                c.assertFalse(net.donila.friend.drop.Drops.ownMiningDrop(who,drops.get(0)),"construction credited mining");
                for(int i=0;i<60&&ConstructionRecipes.count(who.bag(),Items.SPRUCE_LOG)==0;i++){
                    settleConstructionDrops(who,world);
                    who.age++;supply.tick(who,world,order,Items.SPRUCE_LOG);
                }
                c.assertTrue(ConstructionRecipes.count(who.bag(),Items.SPRUCE_LOG)>0,"construction did not harvest the discovered spruce");
                c.assertTrue(!world.getBlockState(base).isOf(Blocks.SPRUCE_LOG)
                        ||!world.getBlockState(base.up()).isOf(Blocks.SPRUCE_LOG),"wood created without breaking tree");
                c.assertTrue(who.getMainHandStack().isOf(Items.IRON_AXE)&&who.getMainHandStack().getDamage()>0,"axe not used or not charged");
                c.assertTrue(ConstructionRecipes.count(who.bag(),Items.SPRUCE_LOG)==1,"fixture must stop on the first harvested log");
                var other=base.west(2).south(3);
                world.setBlockState(other,Blocks.SPRUCE_LOG.getDefaultState(),18);
                // Simulate a normal task interruption after the quota was reached.
                supply.stop(who);
                for(int i=0;i<240;i++){
                    who.age++;
                    settleConstructionDrops(who,world);
                    if(!supply.finishPendingDrops(who,world)&&!supply.finishStartedWood(who,world,order))break;
                }
                c.assertTrue(!supply.finishPendingDrops(who,world)&&!supply.finishStartedWood(who,world,order),"started-tree completion did not terminate");
                for(int y=0;y<3;y++)c.assertFalse(world.getBlockState(base.up(y)).isOf(Blocks.SPRUCE_LOG),
                        "quota reached but a log of the started tree remained");
                c.assertTrue(ConstructionRecipes.count(who.bag(),Items.SPRUCE_LOG)==3,
                        "remaining logs were not collected exactly once");
                c.assertTrue(world.getBlockState(other).isOf(Blocks.SPRUCE_LOG),"completion began a different tree");
            } finally {net.donila.friend.skills.WorldSkills.назад();}
            c.complete();
        } finally {supply.stop(who);who.discard();world.getServer().getPlayerManager().remove(owner);}
    }

    // The synchronous fixture does not advance item physics. Put already
    // spawned entities at the companion's feet, then use the real pickup task.
    private static void settleConstructionDrops(BoryaEntity who,net.minecraft.server.world.ServerWorld world) {
        for(var e:world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,who.getBoundingBox().expand(8))){
            if(!net.donila.friend.drop.Drops.ownConstructionDrop(who,e))continue;
            e.setPosition(who.getX(),who.getY()+0.1,who.getZ());
            e.setVelocity(0,0,0);e.setPickupDelay(0);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildSupportPhysicalDrop")
    public void constructionTemporarySupportDropsBeforePickup(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try{
            who.хозяин(owner.getUuid());
            var base=c.getAbsolutePos(new BlockPos(2,1,2));
            world.setBlockState(base,Blocks.JUNGLE_LOG.getDefaultState(),18);
            who.refreshPositionAndAngles(base.getX()+0.5,base.getY()+1,base.getZ()+0.5,0,90);
            who.setOnGround(true);
            who.bag().clear();
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Items.IRON_AXE));
            Object worker=new Object();
            for(int j=0;j<120&&!world.getBlockState(base).isAir();j++)
                Burrow.выкопать(who,world,base,worker,true);
            Burrow.clearDig(who,world,worker);
            c.assertTrue(world.getBlockState(base).isAir(),"support did not break");
            c.assertTrue(ConstructionRecipes.count(who.bag(),Items.JUNGLE_LOG)==0,"support returned directly into bag");
            var drops=world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,who.getBoundingBox().expand(4))
                .stream().filter(e->net.donila.friend.drop.Drops.ownConstructionDrop(who,e)).toList();
            c.assertTrue(drops.size()==1&&drops.get(0).getStack().isOf(Items.JUNGLE_LOG),"support did not produce physical loot");
            var unrelated=new net.minecraft.entity.ItemEntity(world,who.getX(),who.getY(),who.getZ(),new ItemStack(Items.JUNGLE_LOG));
            unrelated.addCommandTag(net.donila.friend.drop.Drops.MINED_ORE);
            c.assertFalse(net.donila.friend.drop.Drops.sameWorkSource(drops.get(0),unrelated),"construction could merge into mining credit");
            drops.get(0).discard();unrelated.discard();
        }finally{who.discard();world.getServer().getPlayerManager().remove(owner);}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildVineApproach")
    public void constructionTreeApproachDoesNotTreatVinesAsSolidPlatforms(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var foot=c.getAbsolutePos(new BlockPos(2,1,2));
        world.setBlockState(foot.down(),Blocks.DIRT.getDefaultState(),18);
        for(int y=0;y<4;y++) {
            world.setBlockState(foot.east().up(y),Blocks.JUNGLE_LOG.getDefaultState(),18);
            world.setBlockState(foot.up(y),Blocks.VINE.getDefaultState().with(net.minecraft.block.VineBlock.EAST,true),18);
        }
        c.assertTrue(FarmApproach.treeStanding(world,foot,1.8),"grounded vine excluded");
        c.assertFalse(FarmApproach.treeStanding(world,foot.up(2),1.8),"floating vine counted as solid work platform");
        c.assertTrue(Wood.мягкое(world,foot.up(),world.getBlockState(foot.up())),"vine not recognized as clearable vegetation");
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            who.хозяин(owner.getUuid());
            who.setOnGround(true);
            var vine=foot.up();
            var state=world.getBlockState(vine);
            net.donila.friend.home.Placed.of(world).отметить(vine);
            c.assertFalse(ConstructionMaterialSearch.clearTreeVegetation(who,world,foot.east(20),vine,state),
                    "construction removed a player-placed vine");
            c.assertTrue(world.getBlockState(vine).equals(state),"protected vine was changed");
            c.assertTrue(ConstructionMaterialSearch.clearTreeVegetation(who,world,foot.east(20),foot,state),
                    "nearby natural vine could not be cleared");
            c.assertTrue(world.getBlockState(foot).isAir(),"natural vine was not physically removed");
            c.assertTrue(world.getBlockState(foot.east()).isOf(Blocks.JUNGLE_LOG),"clearing damaged the trunk");
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildTradeRim")
    public void tradeYardHasContinuousPlankFloorAndRaisedFence(TestContext c) {
        var trade=net.donila.friend.build.Чертёж.of(net.donila.friend.build.Чертёж.Вид.ТОРГ);
        var map=new java.util.HashMap<BlockPos,net.donila.friend.build.Чертёж.Элемент>();
        int lastFloor=-1,firstFence=Integer.MAX_VALUE,lastDetail=-1;
        for(int j=0;j<trade.элементы().size();j++){
            var e=trade.элементы().get(j);
            c.assertTrue(map.put(e.смещение(),e)==null,"duplicate trade cell");
            if(e.y()==0)lastFloor=j;
            else if(e.состояние().isOf(Blocks.OAK_FENCE)||e.состояние().isOf(Blocks.OAK_FENCE_GATE))firstFence=Math.min(firstFence,j);
            else lastDetail=j;
        }
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            var at=new BlockPos(x,0,z);
            c.assertTrue(map.get(at)!=null&&map.get(at).состояние().isOf(Blocks.OAK_PLANKS),"incomplete plank foundation");
            if(Math.abs(x)==4||Math.abs(z)==4)
                c.assertTrue(map.get(at.up()).состояние().isOf(x==0&&Math.abs(z)==4?Blocks.OAK_FENCE_GATE:Blocks.OAK_FENCE),"incorrect fence or gate height");
        }
        c.assertTrue(trade.цена().get(Items.OAK_PLANKS)==81&&trade.цена().get(Items.OAK_FENCE)==30&&trade.цена().get(Items.OAK_FENCE_GATE)==2,"incorrect trade price");
        c.assertTrue(lastFloor<firstFence&&lastDetail<firstFence,"yard fenced before interior work");
        var project=new net.donila.friend.build.Проект(trade.вид(),BlockPos.ORIGIN,null,java.util.UUID.randomUUID());
        project.selectWood(net.donila.friend.build.WoodPalette.JUNGLE);
        c.assertTrue(project.elements().stream().filter(e->e.y()==0&&e.состояние().isOf(Blocks.JUNGLE_PLANKS)).count()==81,"mixed floor species");
        var saved=project.writeNbt();saved.putInt("blueprintOrder",4);saved.putInt("шаг",10);
        var old=net.donila.friend.build.Проект.readNbt(saved);
        c.assertTrue(old!=null&&old.шаг()==10&&old.elements().stream().filter(e->e.y()==0&&e.состояние().isOf(Blocks.JUNGLE_PLANKS)).count()==49,"legacy trade footprint lost");
        var restored=net.donila.friend.build.Проект.readNbt(old.writeNbt());
        c.assertTrue(restored!=null&&restored.шаг()==10&&restored.elements().stream().anyMatch(e->e.y()==0&&e.состояние().isOf(Blocks.JUNGLE_FENCE)),"legacy trade cursor lost");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildFarmRim")
    public void farmFenceHasPaidDirtRimAndLegacyOrdersKeepTheirLayout(TestContext c) {
        var farm=net.donila.friend.build.Чертёж.of(net.donila.friend.build.Чертёж.Вид.ФАРМА);
        var map=new java.util.HashMap<BlockPos,net.donila.friend.build.Чертёж.Элемент>();
        int lastFence=-1,firstSeed=Integer.MAX_VALUE;
        for(int i=0;i<farm.элементы().size();i++){
            var e=farm.элементы().get(i);
            c.assertTrue(map.put(e.смещение(),e)==null,"duplicate farm cell");
            if(e.состояние().isOf(Blocks.OAK_FENCE)||e.состояние().isOf(Blocks.OAK_FENCE_GATE))lastFence=i;
            if(e.состояние().isOf(Blocks.WHEAT))firstSeed=Math.min(firstSeed,i);
        }
        int rim=0;
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            if(Math.abs(x)!=4&&Math.abs(z)!=4)continue;
            var at=new BlockPos(x,0,z);
            c.assertTrue(map.get(at).состояние().isOf(Blocks.DIRT),"missing dirt foundation");
            c.assertTrue(map.get(at.up()).состояние().isOf(x==0&&Math.abs(z)==4?Blocks.OAK_FENCE_GATE:Blocks.OAK_FENCE),"incorrect raised fence or gate");
            rim++;
        }
        c.assertTrue(rim==32&&farm.цена().get(Items.DIRT)==79,"incorrect dirt budget");
        c.assertTrue(farm.цена().get(Items.OAK_FENCE)==30&&farm.цена().get(Items.OAK_FENCE_GATE)==2,"fence budget changed");
        c.assertTrue(lastFence<firstSeed,"crops placed before fencing");
        var project=new net.donila.friend.build.Проект(farm.вид(),BlockPos.ORIGIN,null,java.util.UUID.randomUUID());
        project.selectWood(net.donila.friend.build.WoodPalette.JUNGLE);
        var saved=project.writeNbt();
        saved.putInt("blueprintOrder",3);saved.putInt("шаг",5);
        var old=net.donila.friend.build.Проект.readNbt(saved);
        c.assertTrue(old!=null&&old.шаг()==5&&old.elements().stream().anyMatch(e->e.y()==0&&e.состояние().isOf(Blocks.JUNGLE_FENCE)),"active legacy farm lost its layout");
        c.assertTrue(net.donila.friend.build.Проект.readNbt(old.writeNbt()).шаг()==5,"legacy cursor lost on second save");
        c.assertTrue(project.elements().stream().anyMatch(e->e.y()==1&&e.состояние().isOf(Blocks.JUNGLE_FENCE)),"new palette did not preserve raised fence");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildPhysicalFace")
    public void blueprintRequiresVisibleSupportingFaceAndExteriorScaffold(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            who.хозяин(owner.getUuid());
            var target=c.getAbsolutePos(new BlockPos(3,3,2));
            world.setBlockState(target.down(),Blocks.STONE.getDefaultState(),18);
            var element=new net.donila.friend.build.Чертёж.Элемент(0,3,0,Blocks.OAK_PLANKS.getDefaultState(),Items.OAK_PLANKS);
            var eye=net.minecraft.util.math.Vec3d.ofCenter(target.up(2));
            var aim=BlueprintWork.aim(who,world,eye,target,element);
            c.assertTrue(aim!=null&&aim.support().equals(target.down())&&aim.face()==net.minecraft.util.math.Direction.UP,
                    "empty target was used instead of the supporting face");
            who.refreshPositionAndAngles(target.getX()+0.5,target.getY()+2,target.getZ()+0.5,0,90);
            who.setPitch(90);
            c.assertTrue(BlueprintWork.looking(who,world,aim),"downward head ray missed the selected face");
            who.setPitch(0);
            c.assertFalse(BlueprintWork.looking(who,world,aim),"looking straight ahead accepted downward placement");
            world.setBlockState(target.up(),Blocks.GLASS.getDefaultState(),18);
            c.assertTrue(BlueprintWork.aim(who,world,eye,target,element)==null,"transparent wall permitted remote placement");
            world.setBlockState(target.up(),Blocks.AIR.getDefaultState(),18);
            var center=c.getAbsolutePos(new BlockPos(2,1,2));
            var project=new net.donila.friend.build.Проект(net.donila.friend.build.Чертёж.Вид.ДОМ,center,null,owner.getUuid(),world.getRegistryKey().getValue().toString());
            var outside=center.east(3);
            world.setBlockState(outside.down(),Blocks.STONE.getDefaultState(),18);
            c.assertFalse(BlueprintWork.scaffoldCell(who,world,project,center.up(3)),"temporary column overlaps future roof");
            c.assertTrue(BlueprintWork.column(who,world,project,outside,2),"valid exterior scaffold rejected");
            world.setBlockState(outside.up(2),Blocks.GLASS.getDefaultState(),18);
            c.assertFalse(BlueprintWork.column(who,world,project,outside,2),"scaffold cuts through existing block");
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildTreeGround")
    public void constructionTreeWorkRejectsCanopyAsGround(TestContext c) {
        floor(c);
        var world=c.getWorld();
        BlockPos ground=c.getAbsolutePos(new BlockPos(2,1,2));
        world.setBlockState(ground.down(),Blocks.DIRT.getDefaultState(),18);
        c.assertTrue(FarmApproach.treeGround(world,ground,1.8),"solid ground rejected");
        BlockPos canopy=ground.up(5);
        world.setBlockState(canopy.down(),Blocks.JUNGLE_LEAVES.getDefaultState(),18);
        c.assertFalse(FarmApproach.treeGround(world,canopy,1.8),"canopy selected as grounded work spot");
        world.setBlockState(canopy.down(),Blocks.JUNGLE_LOG.getDefaultState(),18);
        c.assertFalse(FarmApproach.treeGround(world,canopy,1.8),"tree trunk selected as grounded work spot");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildTreePillar")
    public void constructionTreePillarUsesHarvestedLogsAndGroundedBase(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            who.хозяин(owner.getUuid());
            BlockPos base=c.getAbsolutePos(new BlockPos(2,1,2));
            world.setBlockState(base.down(),Blocks.DIRT.getDefaultState(),18);
            for(int y=0;y<5;y++)world.setBlockState(base.up(y),Blocks.AIR.getDefaultState(),18);
            who.bag().clear();
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,ItemStack.EMPTY);
            who.bag().setStack(0,new ItemStack(Items.JUNGLE_LOG,3));
            c.assertTrue(Pillar.treeStock(who)==3,"harvested jungle logs not usable as temporary supports");
            c.assertTrue(base.equals(FarmApproach.treeColumnBase(who,world,base.up(2),base.east().up(6),base.east(20))),
                    "raised work spot did not resolve to a real grounded base");
            world.setBlockState(base.up(),Blocks.VINE.getDefaultState().with(net.minecraft.block.VineBlock.EAST,true),18);
            c.assertTrue(base.equals(FarmApproach.treeColumnBase(who,world,base.up(2),base.east().up(6),base.east(20))),
                    "natural vines prevented planning a clearable column");
            net.donila.friend.home.Placed.of(world).отметить(base.up());
            c.assertTrue(FarmApproach.treeColumnBase(who,world,base.up(2),base.east().up(6),base.east(20))==null,
                    "protected vine was accepted inside a temporary column");
            c.assertTrue(Burrow.поставить(who,world,base,Pillar::treeMaterial),"real log support placement failed");
            c.assertTrue(world.getBlockState(base).isOf(Blocks.JUNGLE_LOG)&&Pillar.treeStock(who)==2,
                    "support was fabricated or wrong material spent");
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildWoodBudget")
    public void constructionWoodBudgetReservesStructuralLogsAndWholeBuild(TestContext c) {
        var wood=net.donila.friend.build.WoodPalette.SPRUCE;
        var bag=new net.minecraft.inventory.SimpleInventory(9);
        var remaining=new java.util.LinkedHashMap<net.minecraft.item.Item,Integer>();
        remaining.put(wood.log,42);remaining.put(wood.planks,50);remaining.put(wood.door,1);
        bag.setStack(0,new ItemStack(wood.log,1));
        bag.setStack(1,new ItemStack(Items.OAK_PLANKS,64));
        var budget=ConstructionRecipes.woodBudget(bag,wood,remaining);
        c.assertTrue(budget.get(wood.log)==57,"one log or unrelated planks satisfied the full wood budget");
        bag.setStack(2,new ItemStack(wood.planks,50));
        bag.setStack(3,new ItemStack(wood.door));
        c.assertTrue(ConstructionRecipes.woodBudget(bag,wood,remaining).get(wood.log)==42,
                "ready planks and door did not reduce log needs");
        remaining.clear();remaining.put(wood.fence,30);remaining.put(wood.gate,2);
        bag.clear();bag.setStack(0,new ItemStack(Items.CRAFTING_TABLE));
        // 40 fence planks + 4 gate planks + 14 planks for 28 sticks.
        c.assertTrue(ConstructionRecipes.woodBudget(bag,wood,remaining).get(wood.log)==15,
                "fence/gate recipe batches or shared sticks counted incorrectly");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildWoodPalette")
    public void buildingWoodPalettePersistsAndCraftsMatchingSpecies(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=UUID.randomUUID();
        who.хозяин(owner);
        var kind=net.donila.friend.build.Чертёж.Вид.ДОМ;
        var order=new net.donila.friend.build.Проект(kind,who.getBlockPos().east(4),null,owner,world.getRegistryKey().getValue().toString());
        var wood=net.donila.friend.build.WoodPalette.SPRUCE;
        var bag=who.bag();
        bag.setStack(0,new ItemStack(Items.SPRUCE_LOG,4));
        bag.setStack(1,new ItemStack(Items.OAK_PLANKS,2));
        c.assertTrue(net.donila.friend.build.WoodPalette.best(bag)==wood,"inventory preference");
        c.assertTrue(order.selectWood(wood)&&!order.selectWood(net.donila.friend.build.WoodPalette.BIRCH),"changed locked palette");
        var restored=net.donila.friend.build.Проект.readNbt(order.writeNbt());
        c.assertTrue(restored!=null&&restored.wood()==wood&&restored.woodSelected(),"wood palette lost on reload");
        c.assertTrue(restored.elements().stream().noneMatch(e->e.ресурс()==Items.OAK_LOG||e.ресурс()==Items.OAK_PLANKS||e.ресурс()==Items.OAK_DOOR)
            &&restored.elements().stream().anyMatch(e->e.состояние().isOf(Blocks.SPRUCE_DOOR))
            &&restored.elements().stream().anyMatch(e->e.состояние().isOf(Blocks.SPRUCE_LOG)),"mixed blueprint");
        net.donila.friend.skills.WorldSkills.под(owner);
        try {
            for(String id:List.of("oak_log","bricks","iron_pickaxe","chest"))
                net.donila.friend.skills.OpenSkills.открыть("build",id);
            net.donila.friend.skills.OpenSkills.открыть("borya","и1");
            net.donila.friend.skills.OpenSkills.открыть("borya","и2");
            net.donila.friend.skills.OpenSkills.открыть("borya","и3");
            bag.setStack(2,new ItemStack(Items.IRON_AXE));
            c.assertTrue(ConstructionToolRules.missingForRaw(who,Items.SPRUCE_LOG)==null,"learned iron axe rejected for spruce");
            c.assertTrue(ConstructionRecipes.craft(who,world,Items.SPRUCE_PLANKS,false,wood),"spruce log recipe failed");
            c.assertTrue(ConstructionRecipes.count(bag,Items.SPRUCE_PLANKS)==4&&ConstructionRecipes.count(bag,Items.SPRUCE_LOG)==3
                &&ConstructionRecipes.count(bag,Items.OAK_PLANKS)==2,"recipe mixed wood");
            c.assertTrue(ConstructionRecipes.craft(who,world,Items.CRAFTING_TABLE,false,wood)==true,"spruce crafting table failed");
        } finally {net.donila.friend.skills.WorldSkills.назад();who.discard();}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildToolBlocker")
    public void buildingReportsMissingToolAndCancelsOnlyItsOrder(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var messages=new java.util.ArrayList<net.minecraft.text.Text>();
        var owner=net.donila.friend.test.ConnectedTestPlayer.createRecording(c,(message,overlay)->{if(!overlay)messages.add(message);});
        try {
            who.хозяин(owner.getUuid());
            owner.refreshPositionAndAngles(who.getX()+1,who.getY(),who.getZ(),0,0);
            var kind=net.donila.friend.build.Чертёж.Вид.ДОМ;
            var p=new net.donila.friend.build.Проект(kind,who.getBlockPos().east(4),null,owner.getUuid(),world.getRegistryKey().getValue().toString());
            c.assertTrue(who.стройки().tryOrder(p),"fixture order");
            var task=who.tasks().find(Строит.class);
            who.bag().setStack(0,new ItemStack(Items.GLASS,4));
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try {
                c.assertTrue(ConstructionToolRules.missingForRaw(who,Items.OAK_LOG)==Items.WOODEN_AXE,"missing axe not detected");
                net.donila.friend.skills.OpenSkills.открыть("borya","и1");
                for(String id:List.of("oak_log","bricks","iron_pickaxe","chest"))
                    net.donila.friend.skills.OpenSkills.открыть("build",id);
                var axe=new ItemStack(Items.WOODEN_AXE);axe.setDamage(3);
                who.bag().setStack(1,axe);
                c.assertTrue(ConstructionToolRules.missingForRaw(who,Items.OAK_LOG)==null,"used allowed axe rejected");
                who.bag().setStack(1,ItemStack.EMPTY);
                var needs=ConstructionRecipes.needs(who,world,Items.OAK_LOG);
                c.assertTrue(needs.stream().anyMatch(n->n.item()==Items.WOODEN_AXE)&&needs.size()<16,"wood/axe bootstrap cycle not bounded");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            task.begin(who);
            c.assertFalse(task.materialReady(who,world,p,Items.OAK_PLANKS),"missing materials fabricated");
            for(int i=0;i<250&&who.стройки().первый()==p;i++){who.age++;task.tick(who);}
            task.end(who);
            c.assertTrue(who.стройки().первый()==null&&!p.готов(),"missing tool order did not cancel");
            c.assertTrue(who.howMany(Items.GLASS)==4,"cancel consumed supplies");
            c.assertTrue(messages.stream().anyMatch(m->m.getContent() instanceof net.minecraft.text.TranslatableTextContent tr
                    &&tr.getKey().equals("mcfriend.build.failure.tool")),"exact tool failure not reported to owner");
            c.complete();
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildRepairPriority")
    public void localBedRepairDoesNotInterruptExplicitBuild(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        float rain=world.getRainGradient(1);
        net.donila.friend.skills.WorldSkills.под(owner.getUuid());
        try {
            world.setRainGradient(0);
            who.хозяин(owner.getUuid());
            who.setOnGround(true);
            owner.refreshPositionAndAngles(who.getX()+1,who.getY(),who.getZ(),0,0);
            for(String id:List.of("oak_log","bricks","iron_pickaxe"))
                net.donila.friend.skills.OpenSkills.открыть("build",id);
            var project=new net.donila.friend.build.Проект(net.donila.friend.build.Чертёж.Вид.ДОМ,
                    c.getAbsolutePos(new BlockPos(2,1,2)),null,owner.getUuid(),world.getRegistryKey().getValue().toString());
            c.assertTrue(who.стройки().tryOrder(project),"fixture order");
            who.bag().setStack(0,new ItemStack(Items.OAK_PLANKS,64));
            who.tasks().tick(who);
            var build=who.tasks().find(Строит.class);
            c.assertTrue(who.tasks().current()==build,"build not scheduled: "+who.tasks().now());
            var bed=c.getAbsolutePos(new BlockPos(3,0,3));
            var repair=who.tasks().find(GardenRepair.class);
            world.setBlockState(bed,Blocks.FARMLAND.getDefaultState(),18);
            repair.beforeLanding(world,bed);
            world.setBlockState(bed,Blocks.DIRT.getDefaultState(),18);
            repair.afterLanding(world,bed);
            c.assertTrue(repair.pending(world,bed),"trample fixture not remembered");
            c.assertFalse(repair.claims(who),"ordinary garden repair preempted explicit construction");
            c.assertTrue(repair.pending(world,bed),"deferred repair lost");
            c.complete();
        } finally {
            who.tasks().прервать(who,"test finished");
            net.donila.friend.skills.WorldSkills.назад();
            world.setRainGradient(rain);who.discard();world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildHoeFence")
    public void buildingNeedsRealUnlockedHoeAndConnectsFences(TestContext c) {
        floor(c);
        var world=c.getWorld();
        var who=companion(c,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(c);
        try {
            who.хозяин(owner.getUuid());
            var p=c.getAbsolutePos(new BlockPos(2,0,1));
            owner.refreshPositionAndAngles(who.getX(),who.getY(),who.getZ(),0,0);
            world.setBlockState(p,Blocks.DIRT.getDefaultState(),3);
            var hoe=new ItemStack(Items.WOODEN_HOE);
            who.bag().setStack(0,hoe);
            c.assertFalse(Строит.tillBlueprint(who,world,p),"locked tool tilled");
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            try {
                net.donila.friend.skills.OpenSkills.открыть("borya","и1");
                c.assertTrue(net.donila.friend.skills.BranchPerks.farmRank("garden")==0,"unexpected starting perk");
                double base=net.donila.friend.skills.BranchPerks.farmSpeed("garden");
                net.donila.friend.skills.OpenSkills.открыть("garden","wooden_hoe");
                c.assertTrue(net.donila.friend.skills.BranchPerks.farmSpeed("garden")<base,"first garden purchase had no effect");
                net.donila.friend.skills.OpenSkills.открыть("borya","грядка");
                c.assertTrue(net.donila.friend.skills.BranchPerks.farmSpeed("garden")<base*0.9,"main gardening perk had no effect");
                long flowers=Цветы.пауза();
                net.donila.friend.skills.OpenSkills.открыть("friend","heart_1");
                c.assertTrue(Цветы.пауза()<flowers,"first friendship purchase had no effect");
                long first=Цветы.пауза();
                net.donila.friend.skills.OpenSkills.открыть("friend","heart_2");
                c.assertTrue(Цветы.пауза()<first,"second friendship purchase had no effect");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            who.bag().setStack(0,ItemStack.EMPTY);
            c.assertFalse(Строит.tillBlueprint(who,world,p),"tilled without inventory hoe");
            who.bag().setStack(0,new ItemStack(Items.IRON_HOE));
            c.assertFalse(Строит.tillBlueprint(who,world,p),"iron hoe bypassed wooden tier");
            who.bag().setStack(0,hoe);
            c.assertTrue(Строит.tillBlueprint(who,world,p)&&world.getBlockState(p).isOf(Blocks.FARMLAND)
                    &&hoe.getDamage()==1,"real hoe till failed or did not cost durability");
            var a=c.getAbsolutePos(new BlockPos(1,1,3));
            var b=a.east();var gate=b.east();
            var fence=new net.donila.friend.build.Чертёж.Элемент(0,0,0,Blocks.OAK_FENCE.getDefaultState(),Items.OAK_FENCE);
            var g=new net.donila.friend.build.Чертёж.Элемент(0,0,0,Blocks.OAK_FENCE_GATE.getDefaultState(),Items.OAK_FENCE_GATE);
            var stock=new net.minecraft.inventory.SimpleInventory(3);
            stock.setStack(0,new ItemStack(Items.OAK_FENCE,2));
            stock.setStack(1,new ItemStack(Items.OAK_FENCE_GATE));
            c.assertTrue(Строит.placeElement(world,a,fence,stock)&&Строит.placeElement(world,b,fence,stock)
                &&Строит.placeElement(world,gate,g,stock),"fence/gate placement failed");
            c.assertTrue(world.getBlockState(a).get(net.minecraft.block.FenceBlock.EAST)
                &&world.getBlockState(b).get(net.minecraft.block.FenceBlock.WEST)
                &&world.getBlockState(b).get(net.minecraft.block.FenceBlock.EAST),"vanilla fence/gate connection missing");
            world.setBlockState(b,Blocks.OAK_FENCE.getDefaultState(),18);
            c.assertTrue(Строит.placeElement(world,b,fence,stock)&&stock.getStack(0).isEmpty()
                &&world.getBlockState(b).get(net.minecraft.block.FenceBlock.EAST),"legacy fence repair required extra material");
            c.complete();
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildLayers")
    public void blueprintsAreUniqueLayeredAndSupported(TestContext c) {
        var world=c.getWorld();
        var origin=c.getAbsolutePos(new BlockPos(2,8,2));
        for(var kind:net.donila.friend.build.Чертёж.Вид.values()) {
            for(int x=-5;x<=5;x++) for(int z=-5;z<=5;z++) {
                world.setBlockState(origin.add(x,-1,z),Blocks.STONE.getDefaultState(),18);
                for(int y=0;y<6;y++) world.setBlockState(origin.add(x,y,z),Blocks.AIR.getDefaultState(),18);
            }
            var bp=net.donila.friend.build.Чертёж.of(kind);
            var seen=new java.util.HashSet<BlockPos>();
            int layer=-1;
            var bag=new net.minecraft.inventory.SimpleInventory(40);
            for(var e:bp.цена().entrySet()) {
                int remaining=e.getValue();
                while(remaining>0) {
                    var stack=new ItemStack(e.getKey(),Math.min(remaining,e.getKey().getMaxCount()));
                    int count=stack.getCount();
                    c.assertTrue(net.donila.friend.box.Box.insert(bag,stack).isEmpty(),"test bag overflow");
                    remaining-=count;
                }
            }
            for(var e:bp.элементы()) {
                var pos=origin.add(e.смещение());
                c.assertTrue(seen.add(pos),"duplicate blueprint cell");
                c.assertTrue(e.y()>=layer,"layer order regressed");
                layer=e.y();
                if(e.состояние().getBlock() instanceof net.minecraft.block.DoorBlock
                        && e.состояние().get(net.minecraft.block.DoorBlock.HALF)==net.minecraft.block.enums.DoubleBlockHalf.UPPER) {
                    c.assertTrue(world.getBlockState(pos).isOf(Blocks.OAK_DOOR),"upper half before door");
                    continue;
                }
                c.assertTrue(Строит.hasPlacementSupport(world,pos,e),"floating "+kind+" "+e);
                if(e.состояние().isOf(Blocks.FARMLAND)) {
                    c.assertFalse(Строит.placeElement(world,pos,e,bag),"farmland conjured without hoe");
                    var soil=new net.donila.friend.build.Чертёж.Элемент(e.x(),e.y(),e.z(),Blocks.DIRT.getDefaultState(),Items.DIRT);
                    c.assertTrue(Строит.placeElement(world,pos,soil,bag),"soil placement rejected");
                    // Separate physical tilling is exercised below; geometry test
                    // uses vanilla farmland as the already tilled input for crops.
                    world.setBlockState(pos,Blocks.FARMLAND.getDefaultState(),3);
                } else c.assertTrue(Строит.placeElement(world,pos,e,bag),"placement rejected "+kind+" "+e);
            }
        }
        var floating=origin.add(0,7,0);
        var element=new net.donila.friend.build.Чертёж.Элемент(0,7,0,Blocks.OAK_PLANKS.getDefaultState(),Items.OAK_PLANKS);
        var stock=new net.minecraft.inventory.SimpleInventory(1);
        stock.setStack(0,new ItemStack(Items.OAK_PLANKS,1));
        c.assertFalse(Строит.placeElement(world,floating,element,stock),"floating placement accepted");
        c.assertTrue(stock.getStack(0).getCount()==1,"floating placement spent material");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildQueue")
    public void projectQueueAndRetryBudgetsSurviveReload(TestContext context) {
        var queue = new net.donila.friend.build.Стройки();
        var kind = net.donila.friend.build.Чертёж.Вид.ДОМ;
        var owner = UUID.randomUUID();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        String dimension = context.getWorld().getRegistryKey().getValue().toString();
        var project = new net.donila.friend.build.Проект(kind, pos, null, owner, dimension);
        context.assertTrue(queue.tryOrder(project), "first project rejected");
        context.assertFalse(queue.tryOrder(new net.donila.friend.build.Проект(kind, pos, null, owner, dimension)), "duplicate accepted");
        project.шаг(Integer.MAX_VALUE);
        context.assertTrue(project.шаг() == net.donila.friend.build.Чертёж.of(kind).элементы().size(), "step overflow");
        for (int i = 0; i < 4; i++) context.assertTrue(project.tryRepair(), "repair budget rejected early");
        project.retryRoute(); project.retryRoute(); project.retryRoute();
        NbtCompound nbt = new NbtCompound();
        queue.save(nbt);
        var restored = new net.donila.friend.build.Стройки();
        restored.load(nbt);
        context.assertTrue(!restored.первый().tryRepair() && !restored.первый().retryRoute(), "reload reset retry budgets");
        for (int i = 1; i < 40; i++) restored.tryOrder(new net.donila.friend.build.Проект(kind, pos.add(i, 0, 0), null, owner, dimension));
        context.assertTrue(restored.все().size() == 32, "queue exceeded limit");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderPartialDelivery")
    public void orderPartialDeliveryRetainsExactRemainderAcrossSave(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var pending = who.снаряжение().returns();
        UUID owner = UUID.randomUUID();
        ItemStack exact = new ItemStack(Items.RAW_IRON, 8);
        var entry = pending.acceptOrderLoot(exact, owner, who.age);
        var bag = new net.minecraft.inventory.SimpleInventory(1);
        bag.setStack(0, new ItemStack(Items.RAW_IRON, 61));
        context.assertFalse(pending.deposit(entry, stack -> net.donila.friend.box.Box.insert(bag, stack)), "partial delivery removed entire entry");
        context.assertTrue(bag.getStack(0).getCount() == 64 && entry.stack().getCount() == 5, "partial delivery wrong count");
        context.assertFalse(pending.deposit(entry, stack -> net.donila.friend.box.Box.insert(bag, stack)), "full inventory accepted more");
        context.assertTrue(entry.stack().getCount() == 5, "full inventory lost loot");
        NbtCompound nbt = new NbtCompound();
        who.writeCustomDataToNbt(nbt);
        BoryaEntity loaded = companion(context, 2, 1);
        loaded.readCustomDataFromNbt(nbt);
        var restored = loaded.снаряжение().returns();
        var saved = restored.snapshot().get(0);
        context.assertTrue(owner.equals(saved.recipient()) && saved.stack().getCount() == 5, "partial delivery lost after reload");
        bag.clear();
        context.assertTrue(restored.deposit(saved, stack -> net.donila.friend.box.Box.insert(bag, stack)), "remaining loot not delivered");
        context.assertFalse(restored.deposit(saved, stack -> net.donila.friend.box.Box.insert(bag, stack)), "duplicate delivery after completion");
        context.assertTrue(bag.getStack(0).getCount() == 5, "duplicate loot");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workBlockGeneration")
    public void workBlockGenerationRejectsIdenticalReplacementAndSurvivesPersistence(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(pos, Blocks.FURNACE.getDefaultState(), 3);
        var memory = new WorkBlockMemory();
        memory.record(world, pos);
        var placed = net.donila.friend.home.Placed.of(world);
        UUID id = placed.trackIdentity(pos);
        var persistent = placed.writeNbt(new NbtCompound(), world.getRegistryManager());
        var reloaded = net.donila.friend.home.Placed.load(persistent, world.getRegistryManager());
        context.assertTrue(reloaded.matchesIdentity(pos, id), "world generation not persisted");
        var restored = new WorkBlockMemory();
        restored.load(memory.save());
        world.setBlockState(pos, world.getBlockState(pos).with(net.minecraft.block.AbstractFurnaceBlock.LIT, true), 3);
        context.assertTrue(restored.matches(world, pos), "lit state invalidated furnace");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(pos, Blocks.FURNACE.getDefaultState(), 3);
        context.assertFalse(restored.matches(world, pos), "identical replacement claimed");
        context.assertFalse(placed.matchesIdentity(pos, id), "old generation still valid");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mineExcavation")
    public void mineResetOnlyFillsConfirmedUnchangedExcavations(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var dug = context.getAbsolutePos(new BlockPos(1, 1, 2));
        var replaced = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var natural = context.getAbsolutePos(new BlockPos(3, 1, 2));
        var mine = new СвояШахта();
        mine.основать(natural);
        mine.добавить(dug);
        mine.добавить(replaced);
        for (var pos : java.util.List.of(dug, replaced)) {
            world.setBlockState(pos, Blocks.IRON_ORE.getDefaultState(), 3);
            context.assertTrue(world.breakBlock(pos, false), "excavation setup failed");
            mine.recordExcavated(world, pos);
        }
        var root = new NbtCompound();
        mine.save(root);
        var restored = new СвояШахта();
        restored.load(root, world.getTime());
        world.setBlockState(replaced, Blocks.DIRT.getDefaultState(), 3);
        world.setBlockState(replaced, Blocks.AIR.getDefaultState(), 3);
        restored.засыпатьИЗабыть(world);
        context.assertTrue(world.getBlockState(dug).isOf(dug.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE),
                "confirmed excavation not filled or ore recreated");
        context.assertTrue(world.getBlockState(replaced).isAir(), "changed excavation filled");
        context.assertTrue(world.getBlockState(natural).isAir(), "natural cave filled");
        var legacy = new СвояШахта();
        legacy.основать(natural);
        legacy.засыпатьИЗабыть(world);
        context.assertTrue(world.getBlockState(natural).isAir(), "legacy geometry treated as excavation");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "deathReturns")
    public void rejectedDeathDropSurvivesPersistenceAndRetriesOnce(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var queue = new net.donila.friend.drop.DeathReturns();
        UUID owner = UUID.randomUUID();
        queue.retain(pos, new ItemStack(Items.RAW_IRON, 7), owner);
        queue.retry((at, stack, recipient) -> false);
        context.assertTrue(queue.size() == 1, "failed spawn removed real items");
        var restored = net.donila.friend.drop.DeathReturns.load(queue.writeNbt(new NbtCompound(), world.getRegistryManager()), world.getRegistryManager());
        int[] delivered = {0};
        restored.retry((at, stack, recipient) -> {
            context.assertTrue(at.equals(pos) && owner.equals(recipient) && stack.isOf(Items.RAW_IRON), "death entry changed");
            delivered[0] += stack.getCount();
            return true;
        });
        restored.retry((at, stack, recipient) -> { delivered[0] += stack.getCount(); return true; });
        context.assertTrue(restored.size() == 0 && delivered[0] == 7, "duplicate or lost death items");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildUnavailable")
    public void unavailableBuildBudgetPersistsAndLegacyStorageIsNotAuthorized(TestContext context) {
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var project = new net.donila.friend.build.Проект(net.donila.friend.build.Чертёж.Вид.ДОМ, pos, pos.east(), UUID.randomUUID(), context.getWorld().getRegistryKey().getValue().toString());
        context.assertFalse(project.hasAuthorizedStorage(), "legacy automatic storage approved");
        for (int i = 0; i < 11; i++) context.assertTrue(project.retryUnavailable(), "premature failure");
        var restored = net.donila.friend.build.Проект.readNbt(project.writeNbt());
        context.assertFalse(restored.retryUnavailable(), "reload reset unavailable retry budget");
        context.assertFalse(restored.hasAuthorizedStorage(), "reload authorized unconfirmed storage");
        restored.шаг(1);
        context.assertTrue(restored.retryUnavailable(), "confirmed progress did not reset budget");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "worldGate")
    public void worldPermissionVetoPreventsMutationAndMaterialSpend(TestContext context) {
        var who = companion(context, 1, 1);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        UUID actor = who.getUuid();
        net.donila.friend.net.WorldAccess.CHECK.register((level, owner, entity, at, action) ->
                entity == null || !actor.equals(entity.getUuid()) || !pos.equals(at));
        world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 3);
        context.assertFalse(BehaviorMining.breakExpected(who, world, pos, Blocks.DIRT.getDefaultState(), true), "vetoed block broken");
        context.assertTrue(world.getBlockState(pos).isOf(Blocks.DIRT), "veto changed block");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        who.bag().setStack(0, new ItemStack(Items.DIRT, 2));
        context.assertFalse(BehaviorMining.placeFromBag(who, world, pos, Blocks.DIRT.getDefaultState(), new ItemStack(Items.DIRT)), "vetoed placement accepted");
        context.assertTrue(who.bag().getStack(0).getCount() == 2 && world.getBlockState(pos).isAir(), "veto spent material");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "containerOwner")
    public void actualContainerOwnershipPersistsAndRejectsOtherCompanion(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        UUID owner = UUID.randomUUID();
        net.donila.friend.home.Placed.duringPlacement(world, owner,
                () -> world.setBlockState(pos, Blocks.CHEST.getDefaultState(), 3));
        var marks = net.donila.friend.home.Placed.of(world);
        context.assertTrue(owner.equals(marks.containerOwner(pos)), "placement did not record owner");
        var saved = marks.writeNbt(new NbtCompound(), world.getRegistryManager());
        var loaded = net.donila.friend.home.Placed.load(saved, world.getRegistryManager());
        context.assertTrue(owner.equals(loaded.containerOwner(pos)), "container ownership not persisted");
        var who = companion(context, 1, 1);
        who.хозяин(UUID.randomUUID());
        context.assertTrue(net.donila.friend.box.Box.autonomousAt(who, world, pos) == null, "foreign container accepted");
        who.хозяин(owner);
        context.assertTrue(net.donila.friend.box.Box.autonomousAt(who, world, pos) != null, "owner denied unlocked container");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        context.assertTrue(marks.containerOwner(pos) == null, "stale owner survived removal");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "autonomousExactLoot")
    public void autonomousOreOnlyCreditsActualHarvest(TestContext context) {
        var who = companion(context, 1, 1);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        world.setBlockState(pos, Blocks.IRON_ORE.getDefaultState(), 3);
        var foreign = new net.minecraft.entity.ItemEntity(world, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5, new ItemStack(Items.RAW_IRON, 17));
        context.assertTrue(world.spawnEntity(foreign), "foreign item spawn failed");
        context.assertTrue(HarvestTransaction.collect(who, world, pos, Blocks.IRON_ORE.getDefaultState(), null, true, 1, false), "ore harvest failed");
        context.assertTrue(who.кирка().своя(who, Items.RAW_IRON) == 0 && who.howMany(Items.RAW_IRON)==0, "ore teleported into bag");
        var own=world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(1)).stream()
                .filter(item->net.donila.friend.drop.Drops.ownMiningDrop(who,item)).findFirst().orElseThrow();
        own.setPickupDelay(0);
        context.assertTrue(who.притянуть(own),"physical ore pickup failed");
        context.assertTrue(who.кирка().своя(who, Items.RAW_IRON) == 1, "foreign drops credited to harvest");
        context.assertTrue(foreign.isAlive() && foreign.getStack().getCount() == 17, "neighbor drop consumed");
        context.assertFalse(HarvestTransaction.collect(who, world, pos, Blocks.IRON_ORE.getDefaultState(), null, true, 1, false), "duplicate harvest");
        foreign.discard();
        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "rescueMarkerPrivacy")
    public void rescueMarkerOnlyForOwnerDuringEmergency(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            owner.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            guest.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            who.хозяин(owner.getUuid());
            context.assertTrue(net.donila.friend.net.RescueMarkers.markerFor(owner,who)==null,"healthy companion exposed");
            who.обморокСохранён(true);
            var marker = net.donila.friend.net.RescueMarkers.markerFor(owner,who);
            context.assertTrue(marker!=null && marker.faint() && marker.pos().equals(who.getBlockPos()),"faint marker missing");
            context.assertTrue(net.donila.friend.net.RescueMarkers.markerFor(guest,who)==null,"guest received emergency position");
            who.хозяин(guest.getUuid());
            who.обморокСохранён(true);
            context.assertTrue(net.donila.friend.net.RescueMarkers.markerFor(owner,who)==null,"old owner retained marker");
            context.assertTrue(net.donila.friend.net.RescueMarkers.markerFor(guest,who)!=null,"new owner missing marker");
            who.обморокСохранён(false);
            context.assertTrue(net.donila.friend.net.RescueMarkers.markerFor(guest,who)==null,"recovery did not clear marker");
            context.assertTrue(Foe.hidingForRescue(Foe.Шаг.В_НОРЕ) && Foe.hidingForRescue(Foe.Шаг.В_КОРОБКЕ)
                    && Foe.hidingForRescue(Foe.Шаг.УКРЫТИЕ) && !Foe.hidingForRescue(Foe.Шаг.ГЛЯДИТ)
                    && !Foe.hidingForRescue(Foe.Шаг.НЕТ),"defensive phase mapping wrong");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(owner);
            world.getServer().getPlayerManager().remove(guest);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "miningPlayerPickup")
    public void playersCanPickUpMinedLootWithoutBreakingCompanionCredit(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var other = companion(context, 2, 1);
        var player = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var pos = who.getBlockPos();
        var reserved = new net.minecraft.entity.ItemEntity(world, pos.getX()+0.5, pos.getY()+0.5,
                pos.getZ()+0.5, new ItemStack(Items.DIAMOND));
        try {
            player.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            player.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(player.getUuid());
            net.donila.friend.drop.DeathReturns.mining(world,pos,new ItemStack(Items.RAW_IRON,3),who.getUuid(),true);
            net.donila.friend.drop.DeathReturns.mining(world,pos,new ItemStack(Items.GOLDEN_APPLE),who.getUuid(),false);
            var loot = world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,
                    new net.minecraft.util.math.Box(pos).expand(1)).stream()
                    .filter(e -> net.donila.friend.drop.Drops.ownMiningDrop(who,e)).toList();
            context.assertTrue(loot.size()==2,"mining loot fixture missing");
            for (var item : loot) {
                var count = item.getStack().getCount();
                var type = item.getStack().getItem();
                context.assertFalse(net.donila.friend.drop.Drops.availableTo(other,item),"other companion can steal ore");
                item.setPickupDelay(10);
                item.onPlayerCollision(player);
                context.assertTrue(item.isAlive() && player.getInventory().count(type)==0,"pickup delay bypassed");
                item.setPickupDelay(0);
                item.onPlayerCollision(player);
                context.assertTrue(!item.isAlive() && player.getInventory().count(type)==count,"player cannot collect mining loot");
                item.onPlayerCollision(player);
                context.assertTrue(player.getInventory().count(type)==count,"repeated collision duplicated loot");
            }
            context.assertTrue(who.кирка().своя(who,Items.RAW_IRON)==0 && who.howMany(Items.RAW_IRON)==0,
                    "player pickup credited companion");
            reserved.setOwner(java.util.UUID.randomUUID());
            reserved.setPickupDelay(0);
            context.assertTrue(world.spawnEntity(reserved),"reserved return fixture failed");
            reserved.onPlayerCollision(player);
            context.assertTrue(reserved.isAlive() && player.getInventory().count(Items.DIAMOND)==0,"private return became public");
            reserved.setOwner(player.getUuid());
            reserved.onPlayerCollision(player);
            context.assertTrue(!reserved.isAlive() && player.getInventory().count(Items.DIAMOND)==1,"ordinary recipient pickup broken");
            context.complete();
        } finally {
            reserved.discard(); who.discard(); other.discard();
            world.getServer().getPlayerManager().remove(player);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "navigationWork")
    public void navigationDoorConsumesOneAndRefundsOnlyItsOwnPair(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var lower = Blocks.OAK_DOOR.getDefaultState();
        context.assertTrue(net.donila.friend.entity.NavigationWork.placeDoor(who, world, pos, lower) == null, "free door");
        who.bag().setStack(0, new ItemStack(Items.OAK_DOOR, 2));
        var memory = net.donila.friend.entity.NavigationWork.placeDoor(who, world, pos, lower);
        context.assertTrue(memory != null && who.howMany(Items.OAK_DOOR) == 1, "door not paid exactly once");
        context.assertTrue(net.donila.friend.entity.NavigationWork.removeDoor(who, world, pos, memory), "own door not removed");
        context.assertTrue(who.howMany(Items.OAK_DOOR) == 2, "door not returned");
        context.assertFalse(net.donila.friend.entity.NavigationWork.removeDoor(who, world, pos, memory), "door returned twice");
        var next = net.donila.friend.entity.NavigationWork.placeDoor(who, world, pos, lower);
        context.assertTrue(next != null, "second door rejected");
        world.breakBlock(pos, false);
        world.setBlockState(pos, lower, 18);
        world.setBlockState(pos.up(), lower.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), 18);
        context.assertFalse(net.donila.friend.entity.NavigationWork.removeDoor(who, world, pos, next), "replacement door removed");
        context.assertTrue(who.howMany(Items.OAK_DOOR) == 1, "replacement refunded");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "navigationWork")
    public void navigationShaftDirtAndDoorCheckPermissionBeforeSpend(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        who.bag().setStack(0, new ItemStack(Items.DIRT, 2));
        who.bag().setStack(1, new ItemStack(Items.OAK_DOOR));
        UUID actor = who.getUuid();
        net.donila.friend.net.WorldAccess.CHECK.register((level, owner, entity, at, action) ->
                entity == null || !actor.equals(entity.getUuid()) || !pos.up().equals(at));
        context.assertTrue(net.donila.friend.entity.NavigationWork.placeDoor(who, world, pos, Blocks.OAK_DOOR.getDefaultState()) == null, "upper veto ignored");
        context.assertTrue(who.howMany(Items.OAK_DOOR) == 1 && world.getBlockState(pos).isAir(), "denied door spent material or left lower");
        context.assertFalse(net.donila.friend.entity.NavigationWork.placeDirt(who, world, pos.up()), "denied wall placed");
        context.assertTrue(who.howMany(Items.DIRT) == 2, "denied dirt spent");
        context.assertTrue(net.donila.friend.entity.NavigationWork.placeDirt(who, world, pos), "valid wall rejected");
        context.assertTrue(who.howMany(Items.DIRT) == 1 && world.getBlockState(pos).isOf(Blocks.DIRT), "wall not paid");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bedPermissions")
    public void bedTransferChecksBothCellsAndKnownOwner(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var head = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var foot = head.west();
        var facing = net.minecraft.util.math.Direction.EAST;
        UUID actor = who.getUuid();
        boolean[] denied = {true};
        net.donila.friend.net.WorldAccess.CHECK.register((level, owner, entity, pos, action) ->
                !denied[0] || !actor.equals(entity.getUuid()) || !foot.equals(pos));
        context.assertFalse(net.donila.friend.home.BedTransfer.place(who, world, Blocks.RED_BED, head, facing), "protected foot placed");
        context.assertTrue(world.getBlockState(head).isAir(), "partial bed");
        denied[0] = false;
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        net.donila.friend.home.Placed.duringPlacement(world, owner, () ->
                net.donila.friend.home.BedTransfer.place(who, world, Blocks.RED_BED, head, facing));
        var other = companion(context, 3, 3);
        other.хозяин(UUID.randomUUID());
        context.assertFalse(net.donila.friend.home.BedTransfer.remove(other, world, head), "foreign bed removed");
        denied[0] = true;
        context.assertFalse(net.donila.friend.home.BedTransfer.remove(who, world, head), "protected foot removed");
        denied[0] = false;
        context.assertTrue(net.donila.friend.home.BedTransfer.remove(who, world, head), "owner could not remove bed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "berryPermission")
    public void berryHarvestAndRedstoneRespectVetoAndExactDrop(TestContext context) {
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var vine = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(vine.up(), Blocks.STONE.getDefaultState(), 3);
        var state = Blocks.CAVE_VINES.getDefaultState().with(net.minecraft.block.CaveVines.BERRIES, true);
        world.setBlockState(vine, state, 3);
        var ore = context.getAbsolutePos(new BlockPos(2, 1, 3));
        world.setBlockState(ore, Blocks.REDSTONE_ORE.getDefaultState(), 3);
        boolean[] denied = {true};
        UUID actor = who.getUuid();
        net.donila.friend.net.WorldAccess.CHECK.register((level, owner, entity, pos, action) ->
                !denied[0] || !actor.equals(entity.getUuid()) || !(vine.equals(pos) || ore.equals(pos)));
        context.assertTrue(BerryHarvest.pick(who, world, vine, state) == null, "protected vine harvested");
        context.assertTrue(net.minecraft.block.CaveVines.hasBerries(world.getBlockState(vine)), "veto changed vine");
        context.assertFalse(Добывает.зажечь(who, world, ore, world.getBlockState(ore)).get(net.minecraft.block.RedstoneOreBlock.LIT), "vetoed ore lit");
        denied[0] = false;
        var berry = BerryHarvest.pick(who, world, vine, state);
        context.assertTrue(berry != null && berry.getStack().isOf(Items.GLOW_BERRIES) && berry.getStack().getCount() == 1, "wrong harvest");
        context.assertFalse(net.minecraft.block.CaveVines.hasBerries(world.getBlockState(vine)), "vine not harvested");
        context.assertTrue(BerryHarvest.pick(who, world, vine, state) == null, "repeat berry harvest");
        context.assertTrue(Добывает.зажечь(who, world, ore, world.getBlockState(ore)).get(net.minecraft.block.RedstoneOreBlock.LIT), "allowed redstone did not light");
        berry.discard();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "worldProtection")
    public void genericDigCannotRemoveContainerOrPlayerBlocksButOwnerBarricadeWorks(TestContext context) {
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(pos, Blocks.CHEST.getDefaultState(), 3);
        context.assertFalse(BehaviorMining.digExpected(who, world, pos, world.getBlockState(pos), true), "container broken by natural digging");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        net.donila.friend.home.Placed.duringPlacement(world, UUID.randomUUID(), () -> world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 3));
        context.assertFalse(BehaviorMining.digExpected(who, world, pos, world.getBlockState(pos), true), "foreign placement removed");
        context.assertFalse(BehaviorMining.breakBarricade(who, world, pos, world.getBlockState(pos)), "foreign barricade removed");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        net.donila.friend.home.Placed.duringPlacement(world, owner, () -> world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 3));
        context.assertFalse(BehaviorMining.digExpected(who, world, pos, world.getBlockState(pos), true), "ordinary work removed owner's building");
        context.assertTrue(BehaviorMining.breakBarricade(who, world, pos, world.getBlockState(pos)), "confirmed owner barricade did not break");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "enchantedHarvest")
    public void orderedHarvestHonorsSilkTouchAndFortune(TestContext context) {
        var who = companion(context, 1, 1);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var enchantments = world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.ENCHANTMENT);
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.addEnchantment(enchantments.entryOf(net.minecraft.enchantment.Enchantments.SILK_TOUCH), 1);
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, silk);
        var recipient = UUID.randomUUID();
        var pending = who.снаряжение().returns();
        world.setBlockState(pos, Blocks.DIAMOND_ORE.getDefaultState(), 3);
        context.assertTrue(OrderHarvest.harvestNatural(who, world, pos, Blocks.DIAMOND_ORE.getDefaultState(), recipient), "silk harvest failed");
        var entry = pending.snapshot().get(0);
        context.assertTrue(entry.stack().isOf(Items.DIAMOND_ORE) && entry.stack().getCount() == 1, "silk loot ignored");
        pending.discard(entry);
        var fortune = new ItemStack(Items.DIAMOND_PICKAXE);
        fortune.addEnchantment(enchantments.entryOf(net.minecraft.enchantment.Enchantments.FORTUNE), 3);
        who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, fortune);
        boolean multiplied = false;
        for (int i = 0; i < 32; i++) {
            world.setBlockState(pos, Blocks.DIAMOND_ORE.getDefaultState(), 3);
            context.assertTrue(OrderHarvest.harvestNatural(who, world, pos, Blocks.DIAMOND_ORE.getDefaultState(), recipient), "fortune harvest failed");
            int count = 0;
            for (var drop : pending.snapshot()) {
                context.assertTrue(drop.stack().isOf(Items.DIAMOND), "fortune substituted wrong item");
                count += drop.stack().getCount();
                pending.discard(drop);
            }
            context.assertTrue(count >= 1 && count <= 4, "fortune count outside vanilla range");
            multiplied |= count > 1;
        }
        context.assertTrue(multiplied, "fortune never multiplied loot in 32 trials");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "externalLoot")
    public void externalNamespaceLootTableIsUsedExactly(TestContext context) {
        var who = companion(context, 1, 1);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var state = TestLootFixture.ORE.getDefaultState();
        world.setBlockState(pos, state, 3);
        UUID recipient = UUID.randomUUID();
        context.assertTrue(ЗаказДобычи.resolve("mcfriend_gametest:fixture_ore") == TestLootFixture.ORE, "registered external block rejected");
        context.assertTrue(OrderHarvest.harvestNatural(who, world, pos, state, recipient), "external block harvest failed");
        var entries = who.снаряжение().returns().snapshot();
        int shards = 0, nuggets = 0;
        for (var entry : entries) {
            context.assertTrue(recipient.equals(entry.recipient()), "external loot assigned wrong owner");
            if (entry.stack().isOf(Items.AMETHYST_SHARD)) shards += entry.stack().getCount();
            else if (entry.stack().isOf(Items.GOLD_NUGGET)) nuggets += entry.stack().getCount();
            else throw new AssertionError("unexpected external loot " + entry.stack());
        }
        context.assertTrue(shards == 3 && nuggets == 2 && entries.size() == 2, "external loot count or pools lost");
        context.assertFalse(OrderHarvest.harvestNatural(who, world, pos, state, recipient), "external loot duplicated");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "buildAcceptance")
    public void buildRepairExhaustionAndRewardAreVerifiedOnActualBlueprint(TestContext context) {
        var who = companion(context, 1, 1);
        var world = context.getWorld();
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        var origin = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var kind = net.donila.friend.build.Чертёж.Вид.ДОМ;
        var elements = net.donila.friend.build.Чертёж.of(kind).элементы();
        var project = new net.donila.friend.build.Проект(kind, origin, null, owner, world.getRegistryKey().getValue().toString());
        var task = who.tasks().find(Строит.class);
        net.donila.friend.skills.WorldSkills.под(owner);
        try { net.donila.friend.skills.OpenSkills.открыть("build", "oak_log");
            net.donila.friend.skills.OpenSkills.открыть("build", "bricks");
            net.donila.friend.skills.OpenSkills.открыть("build", "iron_pickaxe"); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
        context.assertTrue(who.стройки().tryOrder(project), "project not queued");
        for (var e : elements) world.setBlockState(origin.add(e.смещение()), e.состояние(), 18);
        context.assertTrue(Строит.первыйСломанный(world, project, elements) == -1, "fixture blueprint incomplete");
        int before = buildPoints(owner);
        var first = origin.add(elements.get(0).смещение());
        for (int i = 0; i < 5; i++) {
            world.setBlockState(first, Blocks.AIR.getDefaultState(), 18);
            project.шаг(elements.size());
            task.verifyCompletion(who, world, project);
            context.assertFalse(project.готов(), "broken project accepted");
            context.assertTrue(buildPoints(owner) == before, "broken project earned reward");
            if (i < 4) {
                context.assertTrue(who.стройки().первый() == project && project.шаг() == 0, "repair did not rewind");
                world.setBlockState(first, elements.get(0).состояние(), 18);
            }
        }
        context.assertTrue(who.стройки().первый() == null, "exhausted project still queued");
        var success = new net.donila.friend.build.Проект(kind, origin, null, owner, world.getRegistryKey().getValue().toString());
        world.setBlockState(first, elements.get(0).состояние(), 18);
        context.assertTrue(who.стройки().tryOrder(success), "second project rejected");
        success.шаг(elements.size());
        task.verifyCompletion(who, world, success);
        context.assertTrue(success.готов() && who.стройки().первый() == null, "intact build not accepted");
        context.assertTrue(buildPoints(owner) == before + 1, "success did not earn exactly one point");
        task.verifyCompletion(who, world, success);
        context.assertTrue(buildPoints(owner) == before + 1, "duplicate acceptance earned reward");
        context.complete();
    }

    private static int buildPoints(UUID owner) {
        net.donila.friend.skills.WorldSkills.под(owner);
        try { return net.donila.friend.skills.BranchPoints.очки("build"); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderSearchBudget")
    public void searchSlicesDoNotLoadRemoteChunks(TestContext context) {
        var world = context.getWorld();
        var center = new BlockPos(28000000, 64, 28000000);
        int cx = center.getX() >> 4, cz = center.getZ() >> 4;
        context.assertTrue(world.getChunkManager().getWorldChunk(cx, cz, false) == null, "remote chunk already loaded");
        var search = new OrderSearch(center);
        UUID owner = UUID.randomUUID();
        int examined = 0, slices = 0;
        long max = 0;
        while (!search.exhausted() && slices < 5000) {
            long start = System.nanoTime();
            context.assertTrue(search.next(world, Blocks.DIAMOND_ORE, owner, 8).isEmpty(), "unloaded search returned target");
            max = Math.max(max, System.nanoTime() - start);
            context.assertTrue(search.visitedLastSlice() > 0 && search.visitedLastSlice() <= OrderSearch.MAX_POSITIONS, "scan exceeded position budget");
            examined += search.visitedLastSlice();
            slices++;
        }
        context.assertTrue(search.exhausted() && examined == 65*65*65, "search did not exhaust bounded cube");
        context.assertTrue(world.getChunkManager().getWorldChunk(cx, cz, false) == null, "search loaded remote chunk");
        context.assertFalse(search.moved(center.add(8,0,0)), "premature relocation");
        context.assertTrue(search.moved(center.add(9,0,0)), "relocation ignored");
        net.donila.friend.McFriend.LOGGER.info("OrderSearch synthetic unloaded scan: {} positions, {} slices, max {} ns", examined, slices, max);
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "fallenKeepsInventory")
    public void lethalNormalDamageRetainsItemsWithBothKeepInventoryValues(TestContext context) {
        var world = context.getWorld();
        var rule = world.getGameRules().get(net.minecraft.world.GameRules.KEEP_INVENTORY);
        boolean previous = rule.get();
        try {
            for (boolean keep : new boolean[]{false,true}) {
                rule.set(keep, world.getServer());
                var who = companion(context, 1, 1);
                who.bag().setStack(0, new ItemStack(Items.DIAMOND, 7));
                who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                who.снаряжение().returns().accept(new ItemStack(Items.RAW_IRON, 3), UUID.randomUUID(), who.age);
                who.onDeath(world.getDamageSources().generic());
                context.assertTrue(who.погиб() && who.getHealth() == 1 && who.isAlive(), "ordinary lethal damage removed companion");
                context.assertTrue(who.bag().getStack(0).getCount() == 7 && who.getMainHandStack().isOf(Items.IRON_PICKAXE), "ordinary collapse lost equipment");
                context.assertTrue(who.снаряжение().returns().snapshot().size() == 1, "collapse drained pending items");
                who.очнуться();
                context.assertTrue(!who.погиб() && who.getHealth() == who.getMaxHealth() && who.bag().getStack(0).getCount() == 7, "recovery changed inventory");
            }
        } finally { rule.set(previous, world.getServer()); }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "navigationPermission")
    public void adventureOwnerCannotPlanWorldChanges(TestContext context) {
        floor(context);
        var who = companion(context, 1, 1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            owner.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            who.хозяин(owner.getUuid());
            context.assertTrue(net.donila.friend.net.WorldAccess.navigationWorkAllowed(who,context.getWorld()), "survival owner denied");
            owner.changeGameMode(net.minecraft.world.GameMode.ADVENTURE);
            context.assertFalse(net.donila.friend.net.WorldAccess.navigationWorkAllowed(who,context.getWorld()), "adventure owner permitted");
            var body=who.body();
            context.assertFalse(body.laying().allowed() || body.digging().allowed() || body.digging().underfoot() || body.digging().shaft(),
                    "planner still allowed world mutation");
            owner.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
            context.assertTrue(net.donila.friend.net.WorldAccess.navigationWorkAllowed(who,context.getWorld()), "survival not restored");
        } finally { owner.discard(); }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "worldGameRules")
    public void gamerulesPreventMutationOrLootWithoutChargingInventory(TestContext context) {
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        var griefing = world.getGameRules().get(net.minecraft.world.GameRules.DO_MOB_GRIEFING);
        var drops = world.getGameRules().get(net.minecraft.world.GameRules.DO_TILE_DROPS);
        boolean previousGriefing = griefing.get(), previousDrops = drops.get();
        try {
            griefing.set(false, world.getServer());
            var dirt = Blocks.DIRT.getDefaultState();
            world.setBlockState(pos, dirt, 3);
            context.assertFalse(OrderHarvest.harvestNatural(who, world, pos, dirt, UUID.randomUUID()), "disabled mobGriefing allowed harvest");
            context.assertTrue(world.getBlockState(pos).equals(dirt) && who.снаряжение().returns().snapshot().isEmpty(), "denied harvest mutated state");
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            who.bag().setStack(0, new ItemStack(Items.DIRT, 2));
            context.assertFalse(BehaviorMining.placeFromBag(who, world, pos, dirt, new ItemStack(Items.DIRT)), "disabled mobGriefing allowed placement");
            context.assertTrue(who.bag().getStack(0).getCount() == 2 && world.getBlockState(pos).isAir(), "denied placement consumed materials");
            griefing.set(true, world.getServer());
            drops.set(false, world.getServer());
            world.setBlockState(pos, dirt, 3);
            context.assertTrue(OrderHarvest.harvestNatural(who, world, pos, dirt, UUID.randomUUID()), "no-drop legal break failed");
            context.assertTrue(world.getBlockState(pos).isAir() && who.снаряжение().returns().snapshot().isEmpty(), "doTileDrops=false produced loot");
        } finally {
            griefing.set(previousGriefing, world.getServer());
            drops.set(previousDrops, world.getServer());
        }
        context.complete();
    }

    @SuppressWarnings("removal")
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orderServerPlayers")
    public void serverOrderRejectsForeignPlayerAndDeliversExactLoot(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var manager = world.getServer().getPlayerManager();
        var owner = context.createMockCreativeServerPlayerInWorld();
        net.minecraft.server.network.ServerPlayerEntity stranger = null;
        var who = companion(context, 2, 2);
        try {
            stranger = context.createMockCreativeServerPlayerInWorld();
            context.assertTrue(manager.getPlayer(owner.getUuid()) == owner && manager.getPlayer(stranger.getUuid()) == stranger
                    && !owner.getUuid().equals(stranger.getUuid()), "mock players not separately connected");
            var center = context.getAbsolutePos(new BlockPos(2, 1, 2));
            owner.refreshPositionAndAngles(center.getX()+0.5, center.getY(), center.getZ()+0.5, 0, 0);
            stranger.refreshPositionAndAngles(center.getX()+0.5, center.getY(), center.getZ()+0.5, 0, 0);
            who.хозяин(owner.getUuid());
            who.setOnGround(true);
            var menuType = new net.donila.friend.entity.ЗаказДобычиМеню(11, owner.getInventory(), who);
            owner.currentScreenHandler = menuType;
            stranger.currentScreenHandler = new net.donila.friend.entity.ЗаказДобычиМеню(11, stranger.getInventory(), who);
            String block = "mcfriend_gametest:fixture_ore";
            var request = new net.donila.friend.net.ЗаказДобычиПакет(block, 2, false, 11);
            net.donila.friend.net.ЗаказДобычиПакет.принять(request, stranger);
            context.assertFalse(who.заказДобычи().активен(), "foreign player started order");
            net.donila.friend.net.ЗаказДобычиПакет.принять(new net.donila.friend.net.ЗаказДобычиПакет(block, 2, false, 10), owner);
            context.assertFalse(who.заказДобычи().активен(), "wrong screen accepted");
            // New synthetic request window; keep the actual production rate limiter in the tested path.
            net.donila.friend.net.RequestGuard.forget(owner);
            net.donila.friend.net.ЗаказДобычиПакет.принять(request, owner);
            context.assertTrue(who.заказДобычи().активен() && who.заказДобычи().надо() == 2, "owner order rejected");
            var a = center.east();
            var b = center.west();
            var blockState = TestLootFixture.ORE.getDefaultState();
            world.setBlockState(a, blockState, 3);
            world.setBlockState(b, blockState, 3);
            who.bag().setStack(0, new ItemStack(Items.AMETHYST_SHARD, 9));
            owner.getInventory().clear();
            stranger.getInventory().clear();
            var task = who.tasks().find(ДобычаПоЗаказу.class);
            context.assertTrue(task.claims(who), "valid order not claimed");
            task.begin(who);
            for (int tick = 0; tick < 240 && !task.done(who); tick++) task.tick(who);
            task.end(who);
            context.assertTrue(!who.заказДобычи().активен() && who.заказДобычи().добыто() == 2, "server order did not complete");
            context.assertTrue(world.getBlockState(a).isAir() && world.getBlockState(b).isAir(), "order counted unbroken blocks");
            var pending = who.снаряжение().returns();
            context.assertTrue(pending.snapshot().size() == 4, "order did not retain both loot pools");
            // Save and reload before actual delivery; the old inventory remains separate.
            NbtCompound saved = new NbtCompound();
            who.writeCustomDataToNbt(saved);
            var restored = companion(context, 2, 2);
            restored.readCustomDataFromNbt(saved);
            var returns = restored.снаряжение().returns();
            returns.tick(restored);
            returns.tick(restored);
            context.assertTrue(returns.snapshot().isEmpty(), "delivery remained pending");
            context.assertTrue(owner.getInventory().count(Items.AMETHYST_SHARD) == 6
                    && owner.getInventory().count(Items.GOLD_NUGGET) == 4, "actual owner delivery differs from loot");
            context.assertTrue(stranger.getInventory().count(Items.AMETHYST_SHARD) == 0
                    && stranger.getInventory().count(Items.GOLD_NUGGET) == 0, "loot delivered to stranger");
            context.assertTrue(restored.bag().getStack(0).getCount() == 9, "old reserves consumed");
            net.donila.friend.net.RequestGuard.forget(owner);
            net.donila.friend.net.ЗаказДобычиПакет.принять(request, owner);
            context.assertFalse(who.заказДобычи().активен(), "replayed screen restarted finished order");
            context.complete();
        } finally {
            owner.currentScreenHandler = owner.playerScreenHandler;
            net.donila.friend.net.RequestGuard.forget(owner);
            if (stranger != null) {
                stranger.currentScreenHandler = stranger.playerScreenHandler;
                net.donila.friend.net.RequestGuard.forget(stranger);
                manager.remove(stranger);
            }
            manager.remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "finalDeathItems")
    public void finalKillReturnsRealItemsWithBothKeepInventoryValues(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var keepRule = world.getGameRules().get(net.minecraft.world.GameRules.KEEP_INVENTORY);
        var mobLoot = world.getGameRules().get(net.minecraft.world.GameRules.DO_MOB_LOOT);
        boolean oldKeep = keepRule.get(), oldLoot = mobLoot.get();
        try {
            mobLoot.set(true, world.getServer());
            for (boolean keep : new boolean[]{false,true}) {
                keepRule.set(keep, world.getServer());
                var who = companion(context, 2, 2);
                who.bag().setStack(0, new ItemStack(Items.DIAMOND, 7));
                who.снаряжение().returns().accept(new ItemStack(Items.GOLD_NUGGET, 3), UUID.randomUUID(), who.age);
                who.onDeath(world.getDamageSources().generic());
                context.assertTrue(who.погиб() && who.isAlive(), "ordinary lethal hit did not lead to recoverable collapse");
                who.kill();
                context.assertFalse(who.isAlive(), "explicit kill did not cause actual death");
                context.assertTrue(who.снаряжение().returns().snapshot().isEmpty(), "final death left pending items on dead entity");
                int diamonds = 0, nuggets = 0;
                for (var item : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                        new net.minecraft.util.math.Box(who.getBlockPos()).expand(2.0),
                        e -> e.getStack().isOf(Items.DIAMOND) || e.getStack().isOf(Items.GOLD_NUGGET))) {
                    if (item.getStack().isOf(Items.DIAMOND)) diamonds += item.getStack().getCount();
                    else nuggets += item.getStack().getCount();
                    item.discard();
                }
                context.assertTrue(diamonds == 7 && nuggets == 3, "final death duplicated or lost inventory/pending loot: "+diamonds+"/"+nuggets);
            }
        } finally {
            keepRule.set(oldKeep, world.getServer());
            mobLoot.set(oldLoot, world.getServer());
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Persistence")
    public void progressRelationshipAndBagComponentsRoundTrip(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 2, 2);
        first.обидеть(2.0f);
        first.уважить(Float.NaN);
        first.доверить(100.0f);
        for (int i = 0; i < 20; i++) first.засчитатьДальнийВыстрел();
        first.bag().setStack(0, new ItemStack(Items.BREAD, 3));
        context.assertTrue(first.обида() == 2.0f && first.уважение() == 5.0f && first.доверие() == 10.0f,
                "relationship bounds or non-finite value");
        context.assertTrue(second.обида() == 0.0f && second.доверие() == 5.0f && second.дальнийУровень() == 0,
                "companion state shared");
        NbtCompound nbt = new NbtCompound();
        first.writeCustomDataToNbt(nbt);
        second.readCustomDataFromNbt(nbt);
        context.assertTrue(second.обида() == 2.0f && second.доверие() == 10.0f && second.дальнийУровень() == 1
                && second.дальнийОпыт() == 0.0f, "state keys not restored");
        context.assertTrue(second.bag().getStack(0).isOf(Items.BREAD)
                && second.bag().getStack(0).getCount() == 3, "bag codec lost item");
        second.обидеть(1.0f);
        context.assertTrue(first.обида() == 2.0f && second.обида() == 3.0f, "loaded state shared");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Window")
    public void windowSectionBudgetAndDeduplication(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        var window = new net.donila.friend.okno.МирВокругБори.Послано();
        long firstSent = 0;
        // A fully open 80x48x80 volume needs at most 19 flood slices, then three section batches.
        for (int i = 0; i < 24; i++) {
            var before = window.stats();
            var update = net.donila.friend.okno.МирВокругБори.что(window, who);
            var after = window.stats();
            context.assertTrue(after.sectionsScanned() - before.sectionsScanned() <= 25, "scan budget exceeded");
            context.assertTrue(after.floodVisited() - before.floodVisited() <= 16384, "visibility budget exceeded");
            context.assertTrue(after.payloadBytes() - before.payloadBytes() <= 700000, "packet budget exceeded");
            if (update != null) firstSent += update.куски().size();
        }
        context.assertTrue(firstSent > 0 && firstSent <= 75, "initial section set missing or duplicated");
        var before = window.stats();
        for (int i = 0; i < 3; i++) {
            var update = net.donila.friend.okno.МирВокругБори.что(window, who);
            context.assertTrue(update == null, "unchanged section was sent again");
        }
        context.assertTrue(window.stats().sectionsSent() == before.sectionsSent(), "dedup failed");
        var initial = window.stats();
        context.assertTrue(initial.floodBufferAllocations() == 2 && initial.localScans() > 1,
                "visibility scratch allocated repeatedly or not initialized");
        who.refreshPositionAndAngles(who.getX()+1, who.getY(), who.getZ(), 0, 0);
        for (int i = 0; i < 24; i++) net.donila.friend.okno.МирВокругБори.что(window, who);
        var moved = window.stats();
        context.assertTrue(moved.wideScans() > initial.wideScans(), "moving did not restart visibility");
        context.assertTrue(moved.floodBufferAllocations() == 2, "moving reallocated flood scratch");
        net.donila.friend.okno.МирВокругБори.forget(who);
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "windowBlockVisuals")
    public void previewChestLidAndLitFurnaceFollowRealWorld(TestContext context) {
        var world = context.getWorld();
        BoryaEntity who = companion(context, 2, 2);
        BlockPos at = who.getBlockPos().up(6);
        who.refreshPositionAndAngles(at.getX()+0.5, at.getY(), at.getZ()+0.5,0,0);
        for (int x=-3;x<=3;x++) for (int y=-1;y<=2;y++) for (int z=-3;z<=3;z++)
            world.setBlockState(at.add(x,y,z), y==-1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        var chestPos = at.east();
        var furnacePos = at.west();
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState());
        world.setBlockState(furnacePos, Blocks.FURNACE.getDefaultState());
        var chest = (net.minecraft.block.entity.ChestBlockEntity)world.getBlockEntity(chestPos);
        var window = new net.donila.friend.okno.МирВокругБори.Послано();
        var snapshots = new java.util.HashMap<Long, net.minecraft.world.chunk.ChunkSection>();
        try {
            for(int i=0;i<24;i++) readWindowSections(world,snapshots,net.donila.friend.okno.МирВокругБори.что(window,who));
            net.donila.friend.box.Box.open(world,chestPos);
            var open = net.donila.friend.okno.WindowBlockVisuals.snapshot(who,7);
            context.assertTrue(open.openChests().contains(chestPos.asLong()) && open.syncId()==7, "preview did not receive open lid");
            net.donila.friend.box.Box.close(world,chestPos);
            context.assertTrue(!net.donila.friend.okno.WindowBlockVisuals.snapshot(who,7).openChests().contains(chestPos.asLong()),"closed lid stuck");
            world.setBlockState(furnacePos, Blocks.FURNACE.getDefaultState().with(net.minecraft.state.property.Properties.LIT,true));
            readWindowSections(world,snapshots,net.donila.friend.okno.МирВокругБори.что(window,who));
            context.assertTrue(windowState(snapshots,furnacePos).get(net.minecraft.state.property.Properties.LIT),"lit furnace not synced");
            chest.onSyncedBlockEvent(1,1);
            world.setBlockState(chestPos, Blocks.AIR.getDefaultState());
            context.assertTrue(!net.donila.friend.okno.WindowBlockVisuals.snapshot(who,7).openChests().contains(chestPos.asLong()),"removed chest retained");
            context.complete();
        } finally {
            net.donila.friend.okno.МирВокругБори.forget(who);
            who.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "windowBlockChange")
    public void windowBreaksBecomeAirWithoutExposingSealedCavities(TestContext context) {
        var world = context.getWorld();
        BoryaEntity who = companion(context, 2, 2);
        BlockPos at = who.getBlockPos().up(6);
        who.refreshPositionAndAngles(at.getX()+0.5, at.getY(), at.getZ()+0.5, 0, 0);
        // Enclosed room and a separate, fully sealed one-cell cavity beyond its wall.
        for (int x = -3; x <= 5; x++) for (int y = -3; y <= 3; y++)
            for (int z = -3; z <= 3; z++)
                world.setBlockState(at.add(x,y,z), Math.abs(x) <= 1 && Math.abs(y) <= 1 && Math.abs(z) <= 1
                        ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
        BlockPos first = at.east(), second = at.east(2), hidden = at.east(4);
        world.setBlockState(first, Blocks.OAK_LOG.getDefaultState());
        world.setBlockState(second, Blocks.BIRCH_LOG.getDefaultState());
        world.setBlockState(hidden, Blocks.AIR.getDefaultState());
        // The production mask uses deepslate below Y=0, including superflat GameTest worlds.
        var cover = hidden.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE;
        context.assertTrue(world.getBlockState(hidden).isAir(), "hidden fixture must contain real air");
        for (var direction : net.minecraft.util.math.Direction.values())
            context.assertTrue(world.getBlockState(hidden.offset(direction)).isOf(Blocks.STONE),
                    "fixture cavity not sealed: " + direction);
        var window = new net.donila.friend.okno.МирВокругБори.Послано();
        var snapshots = new java.util.HashMap<Long, net.minecraft.world.chunk.ChunkSection>();
        for (int i = 0; i < 24; i++) readWindowSections(world, snapshots,
                net.donila.friend.okno.МирВокругБори.что(window, who));
        context.assertTrue(windowState(snapshots, first).isOf(Blocks.OAK_LOG), "visible log was masked");
        context.assertTrue(windowState(snapshots, hidden).isOf(cover),
                "sealed air mask at Y=" + hidden.getY() + ": expected " + cover + ", got " + windowState(snapshots, hidden));
        context.assertTrue(world.getBlockState(hidden).isAir() && world.getBlockState(first).isOf(Blocks.OAK_LOG),
                "masked section copy mutated live world");
        // Exercise the palette-present fast path in the same section as the hidden cell.
        // The first pass above also covers the fresh-palette fallback where applicable.
        BlockPos sameSection = hidden.getY() % 16 == 15 ? hidden.down() : hidden.up();
        world.setBlockState(sameSection, cover.getDefaultState());
        for (int i = 0; i < 4; i++) readWindowSections(world, snapshots,
                net.donila.friend.okno.МирВокругБори.что(window, who));
        context.assertTrue(windowState(snapshots, hidden).isOf(cover) && world.getBlockState(hidden).isAir(),
                "direct palette copy exposed sealed cavity or mutated live world");
        // Both changes occur at the same world tick, before the next large visibility scan.
        world.setBlockState(first, Blocks.AIR.getDefaultState());
        world.setBlockState(second, Blocks.AIR.getDefaultState());
        readWindowSections(world, snapshots, net.donila.friend.okno.МирВокругБори.что(window, who));
        context.assertTrue(windowState(snapshots, first).isAir(), "broken visible block became synthetic stone");
        context.assertTrue(windowState(snapshots, second).isAir(), "second opening was delayed by stale mask");
        context.assertTrue(windowState(snapshots, hidden).isOf(cover),
                "opening exposed a sealed cavity at " + hidden + ": " + windowState(snapshots, hidden));
        net.donila.friend.okno.МирВокругБори.forget(who);
        who.discard();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "windowNearbyCombat")
    public void previewShowsMobAfterLocalOpeningWithoutRevealingSealedMob(TestContext context) {
        var world = context.getWorld();
        BoryaEntity who = companion(context, 2, 2);
        BlockPos at = who.getBlockPos().up(6);
        who.refreshPositionAndAngles(at.getX()+0.5, at.getY(), at.getZ()+0.5, 0, 0);
        for (int x=-3;x<=6;x++) for(int y=-2;y<=3;y++) for(int z=-3;z<=3;z++)
            world.setBlockState(at.add(x,y,z), Math.abs(x)<=1 && Math.abs(y)<=1 && Math.abs(z)<=1
                    ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
        BlockPos open = at.east(3), hidden = at.east(5);
        for (var p : java.util.List.of(open, hidden)) {
            world.setBlockState(p, Blocks.AIR.getDefaultState());
            world.setBlockState(p.up(), Blocks.AIR.getDefaultState());
        }
        var nearby = net.minecraft.entity.EntityType.ZOMBIE.create(world);
        var sealed = net.minecraft.entity.EntityType.ZOMBIE.create(world);
        nearby.refreshPositionAndAngles(open.getX()+0.5,open.getY(),open.getZ()+0.5,0,0);
        sealed.refreshPositionAndAngles(hidden.getX()+0.5,hidden.getY(),hidden.getZ()+0.5,0,0);
        var window = new net.donila.friend.okno.МирВокругБори.Послано();
        try {
            context.assertTrue(world.spawnEntity(nearby) && world.spawnEntity(sealed),"mob fixture spawn");
            for (int i=0;i<24;i++) net.donila.friend.okno.МирВокругБори.что(window,who);
            var before = net.donila.friend.okno.ОкноБориСущества.из(who);
            context.assertFalse(before.кто().stream().anyMatch(e -> e.номер()==nearby.getId() || e.номер()==sealed.getId()),"sealed mobs leaked");
            world.setBlockState(at.east(2),Blocks.AIR.getDefaultState());
            world.setBlockState(at.east(2).up(),Blocks.AIR.getDefaultState());
            net.donila.friend.okno.МирВокругБори.что(window,who);
            var after = net.donila.friend.okno.ОкноБориСущества.из(who);
            context.assertTrue(after.кто().stream().anyMatch(e -> e.номер()==nearby.getId()),"newly visible mob omitted by old mask");
            context.assertFalse(after.кто().stream().anyMatch(e -> e.номер()==sealed.getId()),"sealed mob leaked after opening");
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_PICKAXE));
            var frame = net.donila.friend.okno.ОкноБориФигура.из(who);
            context.assertTrue(frame.вещи().get(0).isOf(Items.IRON_PICKAXE),"figure lost held pickaxe");
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));
            context.assertTrue(frame.вещи().get(0).isOf(Items.IRON_PICKAXE),"snapshot mutated after switching tool");
            context.assertTrue(net.donila.friend.okno.ОкноБориФигура.из(who).вещи().get(0).isOf(Items.IRON_SWORD),"figure lost switched weapon");
            context.complete();
        } finally {
            net.donila.friend.okno.МирВокругБори.forget(who);
            nearby.discard();sealed.discard();who.discard();
        }
    }

    private static void readWindowSections(net.minecraft.server.world.ServerWorld world,
            java.util.Map<Long, net.minecraft.world.chunk.ChunkSection> snapshots,
            net.donila.friend.okno.ОкноБориМир update) {
        if (update == null) return;
        for (long key : update.убрать()) snapshots.remove(key);
        for (var entry : update.куски()) {
            var section = new net.minecraft.world.chunk.ChunkSection(
                    world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.BIOME));
            var buffer = new net.minecraft.network.PacketByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(entry.блоки()));
            try {
                section.readDataPacket(buffer);
            } finally {
                buffer.release();
            }
            snapshots.put(entry.где(), section);
        }
    }

    private static net.minecraft.block.BlockState windowState(
            java.util.Map<Long, net.minecraft.world.chunk.ChunkSection> snapshots, BlockPos pos) {
        var section = snapshots.get(net.minecraft.util.math.ChunkSectionPos.asLong(
                pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4));
        if (section == null) throw new AssertionError("Missing window section: " + pos);
        return section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Placed")
    public void placementIndexMatchesCubeAcrossNegativeChunkBoundary(TestContext context) {
        var index = new net.donila.friend.home.Placed();
        BlockPos center = new BlockPos(-16, 100, -16);
        BlockPos outside = center.add(7, 0, 0);
        BlockPos edge = center.add(-6, 6, -6);
        index.отметить(outside);
        context.assertFalse(index.естьРядом(center, 6), "outside placement counted");
        index.отметить(edge);
        context.assertTrue(index.естьРядом(center, 6), "inclusive edge was not found");
        index.снять(edge);
        context.assertFalse(index.естьРядом(center, 6), "removed placement counted");
        context.assertTrue(index.естьРядом(center, 7), "expanded cube lost placement");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Attention")
    public void sleepAttentionAndRequestsStayIndependent(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 2, 2);
        long now = context.getWorld().getTime();
        first.разбудили(now, true, true);
        context.assertTrue(first.ударВоСне(now) == 1 && first.ударВоСне(now) == 2, "sleep hit counter");
        first.задуматься(100);
        BlockPos target = first.getBlockPos().add(3, 0, 0);
        first.попроситьИдти(target);
        first.попроситьЛутать();
        context.assertTrue(first.задумался() && target.equals(first.идтиК()) && first.лутатьДанж(), "requests lost");
        context.assertTrue(second.разбудилиВ() == -1L && !second.задумался() && second.идтиК() == null && !second.лутатьДанж(), "shared state");
        NbtCompound nbt = new NbtCompound();
        first.writeCustomDataToNbt(nbt);
        second.попроситьИдти(target);
        second.попроситьЛутать();
        second.readCustomDataFromNbt(nbt);
        context.assertTrue(second.разбудилиВ() == now && second.разбудилиДоУтра() && second.разбудилиБезСил()
                && second.ударВоСне(now) == 3 && second.задумался(), "legacy sleep or attention persistence");
        context.assertTrue(second.идтиК() == null && !second.лутатьДанж(), "transient requests persisted");
        second.разбудилиЗабыть();
        context.assertTrue(first.разбудилиВ() == now, "sleep state shared");
        first.хозяин(UUID.randomUUID());
        context.assertTrue(first.идтиК() == null && !first.лутатьДанж(), "new owner inherited transient orders");
        var sameOwner = first.хозяин();
        first.попроситьИдти(target);
        first.попроситьЛутать();
        first.хозяин(sameOwner);
        context.assertTrue(target.equals(first.идтиК()) && first.лутатьДанж(), "same owner assignment discarded orders");
        first.попроситьРуду();
        context.assertTrue(first.рудуПросили() && first.идтиК() == null && !second.рудуПросили(), "ore request did not replace walk or leaked");
        first.попроситьИдти(target);
        context.assertTrue(!first.рудуПросили() && target.equals(first.идтиК()), "walk did not supersede ore order");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "miningFindBook")
    public void miningFindBooksHaveRealStoredEnchantments(TestContext context) {
        var world = context.getWorld();
        var random = net.minecraft.util.math.random.Random.create(42L);
        java.util.Set<Object> kinds = new java.util.HashSet<>();
        for (int i = 0; i < 128; i++) {
            ItemStack book = MiningFinds.enchantedBook(world, random);
            context.assertTrue(book.isOf(Items.ENCHANTED_BOOK), "vanilla reward not a book");
            var stored = book.get(net.minecraft.component.DataComponentTypes.STORED_ENCHANTMENTS);
            context.assertTrue(stored != null && !stored.isEmpty(), "blank enchanted book");
            for (var entry : stored.getEnchantmentEntries()) {
                context.assertTrue(entry.getIntValue() >= 1 && entry.getIntValue() <= entry.getKey().value().getMaxLevel(), "invalid enchantment level");
                kinds.add(entry.getKey());
            }
            var restored = ItemStack.fromNbt(world.getRegistryManager(), book.encode(world.getRegistryManager())).orElseThrow();
            context.assertTrue(ItemStack.areItemsAndComponentsEqual(book, restored), "stored enchantment lost in serialization");
        }
        context.assertTrue(kinds.size() >= 2, "reward always uses the same enchantment");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shiftGreeting")
    public void greetingRequiresMutualSightAndOneGesture(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(0, 1, 0));
        var player = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var who = net.donila.friend.entity.ModEntities.BORYA.create(world);
        var greeting = new SneakGreeting();
        floor(context);
        try {
            who.хозяин(player.getUuid());
            who.meters().set(Meters.ЭНЕРГИЯ,10);
            who.meters().set(Meters.СЫТОСТЬ,10);
            who.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.setHeadYaw(0);
            who.setOnGround(true);
            player.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+3.5,0,0);
            player.setSneaking(true);
            who.попроситьИдти(who.getBlockPos());
            who.tasks().tick(who);
            context.assertTrue(who.tasks().current() instanceof КБлоку,"fixture did not enter commanded arrival");
            who.setVelocity(0,0,0);
            for (int i=0;i<5;i++) greeting.tick(who);
            context.assertFalse(who.isInSneakingPose(), "player looking away triggered greeting");
            player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, who.getEyePos());
            who.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, player.getEyePos());
            for (int i=0;i<25;i++) greeting.tick(who);
            player.setSneaking(false); greeting.tick(who);
            context.assertFalse(who.isInSneakingPose() || who.bubble().говорит(), "held sneak triggered greeting");
            player.setSneaking(true); greeting.tick(who);
            player.setSneaking(false); greeting.tick(who);
            for(int i=0;i<45;i++) greeting.tick(who);
            for (int tap=0;tap<3;tap++) {
                player.setSneaking(true);
                for(int i=0;i<3;i++) greeting.tick(who);
                context.assertFalse(who.isInSneakingPose(), "greeting before completed tap");
                player.setSneaking(false); greeting.tick(who);
                if(tap<2) {
                    context.assertFalse(who.isInSneakingPose() || who.bubble().говорит(), "greeting before third tap");
                    for(int i=0;i<3;i++) greeting.tick(who);
                }
            }
            context.assertTrue(who.isInSneakingPose(), "three mutual sneak taps did not greet");
            context.assertTrue(who.bubble().говорит(), "greeting did not speak");
            int crouched = 0;
            for (int i=0;i<35;i++) { greeting.tick(who); if(who.isInSneakingPose()) crouched++; }
            context.assertTrue(crouched > 0 && crouched < 35 && !who.isInSneakingPose(), "greeting pulses did not finish");
            who.bubble().замолчать();
            player.setSneaking(true);
            for (int i=0;i<150;i++) greeting.tick(who);
            context.assertFalse(who.isInSneakingPose() || who.bubble().говорит(), "held sneak spammed greeting");
            greeting.reset(who);
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(player);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditSleepNbt")
    public void corruptSleepTimestampsCannotInventAnInterruption(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        long now = context.getWorld().getTime();
        NbtCompound tag = new NbtCompound();
        who.writeCustomDataToNbt(tag);
        tag.putString("РазбудилиВ", "invalid");
        tag.putBoolean("РазбудилиДоУтра", true);
        tag.putBoolean("РазбудилиБезСил", true);
        tag.putDouble("УдарыВоСнеС", Double.NaN);
        tag.putInt("УдаровВоСне", 200);
        who.readCustomDataFromNbt(tag);
        context.assertTrue(who.разбудилиВ() == -1L && !who.разбудилиДоУтра()
                && !who.разбудилиБезСил(), "invalid wake timestamp invented a sleep restriction");
        context.assertTrue(who.ударВоСне(now) == 1, "invalid hit timestamp retained historical attacks");
        tag.putLong("УдарыВоСнеС", now + 100);
        who.readCustomDataFromNbt(tag);
        context.assertTrue(who.ударВоСне(now) == 1, "future hit window retained attacks after clock rollback");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Grievance")
    public void grievanceCausesAndOldWallNbtRemainIndependent(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 2, 2);
        long now = context.getWorld().getTime();
        first.обиделсяЗаСтену(now + 100);
        context.assertTrue(first.злитсяЗаСтену() && !second.злится(), "anger shared");
        NbtCompound save = new NbtCompound();
        first.writeCustomDataToNbt(save);
        second.readCustomDataFromNbt(save);
        context.assertTrue(second.злитсяЗаСтену() && second.обиделсяДо() == now + 100, "legacy wall anger lost");
        second.обиделсяЗаВоду(now + 200);
        context.assertTrue(second.злитсяЗаВоду() && !second.злитсяЗаСтену() && first.злитсяЗаСтену(), "anger causes lost");
        second.обиделсяДо(now);
        context.assertFalse(second.злится(), "expired anger still active");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2Presence")
    public void presenceLocalProbeMatchesSparseAndNegativeCoordinates(TestContext context) {
        var presence = new net.donila.friend.home.Presence();
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        BlockPos at = new BlockPos(-6, 66, -6);
        long now = 100L;
        var zone = new net.donila.friend.home.Zones.Зона(new double[]{-8,-4,-4,-8}, new double[]{-8,-8,-4,-4},64,68,1);
        presence.побыть(owner, at, 4, now);
        presence.побыть(other, at, 7, now);
        double sparse = presence.сколько(owner, zone, 0, now);
        context.assertTrue(sparse == 4.0, "sparse negative coordinate mismatch");
        for (int i = 0; i < 64; i++) presence.побыть(owner, new BlockPos(1000+i*4,66,1000), 2, now);
        context.assertTrue(presence.сколько(owner, zone, 0, now) == sparse, "dense probe changed owner total");
        context.assertTrue(presence.сколько(null, zone, 0, now) == 11.0, "combined total mismatch");
        context.assertTrue(presence.последний(owner,-6,-6,64,68,2) == now, "latest local visit lost");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2FoodRequest")
    public void foodRequestPersistsButAcknowledgementDoesNot(TestContext context) {
        BoryaEntity first = companion(context, 1, 1);
        BoryaEntity second = companion(context, 2, 2);
        UUID owner = UUID.randomUUID();
        first.хозяин(owner);
        long requestTime = Math.max(0, context.getWorld().getTime() - 1);
        first.найдиЕды(owner, requestTime, false);
        first.найдиЕдыПозвать();
        context.assertTrue(first.найдиЕдыПозвал() && first.найдиЕдыЗаМной() && second.найдиЕды() == null, "request shared");
        NbtCompound nbt = new NbtCompound();
        first.writeCustomDataToNbt(nbt);
        second.readCustomDataFromNbt(nbt);
        context.assertTrue(owner.equals(second.найдиЕды()) && second.найдиЕдыС() == requestTime && second.найдиЕдыЗаМной()
                && !second.найдиЕдыПозвал(), "legacy food request lost or transient ack persisted");
        second.найдиЕды(null, 0, false);
        context.assertTrue(owner.equals(first.найдиЕды()), "clearing second request changed first");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "p2CaveSurvey")
    public void caveSurveyRetainsAllLandmarkCategories(TestContext context) {
        var blocks = java.util.List.of(Blocks.SPAWNER, Blocks.RAIL, Blocks.OAK_FENCE, Blocks.COBWEB,
                Blocks.BOOKSHELF, Blocks.END_PORTAL_FRAME, Blocks.SCULK_SHRIEKER, Blocks.TRIAL_SPAWNER,
                Blocks.VAULT, Blocks.AMETHYST_CLUSTER, Blocks.AMETHYST_BLOCK, Blocks.BONE_BLOCK,
                Blocks.OBSIDIAN, Blocks.SCULK, Blocks.MOSSY_COBBLESTONE, Blocks.CHISELED_TUFF);
        var kinds = CaveSurvey.Kind.values();
        for (int i = 0; i < kinds.length; i++) {
            context.assertTrue(CaveSurvey.classify(blocks.get(i).getDefaultState()) == kinds[i], "landmark category " + kinds[i] + " lost");
        }
        context.assertTrue(CaveSurvey.classify(Blocks.STONE.getDefaultState()) == null, "ordinary stone is a landmark");
        BlockPos center = context.getAbsolutePos(new BlockPos(2, 1, 2));
        BlockPos rail = center.add(1, 0, 0), books = center.add(0, 0, 1), crystal = center.add(-1, 0, 0);
        context.getWorld().setBlockState(rail.down(), Blocks.STONE.getDefaultState());
        context.getWorld().setBlockState(rail, Blocks.RAIL.getDefaultState());
        context.getWorld().setBlockState(books, Blocks.BOOKSHELF.getDefaultState());
        context.getWorld().setBlockState(crystal, Blocks.AMETHYST_BLOCK.getDefaultState());
        var scan = new CaveSurvey(context.getWorld(), center);
        int slices = 0;
        boolean done;
        do {
            int before = scan.visited();
            done = scan.advance(context.getWorld());
            context.assertTrue(scan.visited() - before <= CaveSurvey.CELLS_PER_TICK, "survey exceeded slice");
            slices++;
        } while (!done && slices < 20);
        context.assertTrue(done && slices > 1 && scan.visited() == CaveSurvey.volume(), "survey incomplete");
        var result = scan.result(net.minecraft.util.math.Vec3d.ofCenter(center));
        context.assertTrue(result.рельсы().contains(rail) && result.полки().contains(books) && result.аметист().contains(crystal),
                "classified landmarks not included in survey");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "nearbySurvey")
    public void idleSurveySlicesAndInvalidatesChangedBlocks(TestContext context) {
        BoryaEntity who=companion(context,2,2);
        BlockPos at=who.getBlockPos().add(1,0,0);
        context.getWorld().setBlockState(at,Blocks.CRAFTING_TABLE.getDefaultState());
        NearbySurvey scan=new NearbySurvey();
        for(int i=0;i<60;i++)scan.tick(who,i,who.getRandom());
        context.assertTrue(scan.landmarks(who,true).stream().anyMatch(p->p.где().equals(at)),"idle landmark lost");
        context.assertTrue(scan.things(who).stream().anyMatch(p->at.equals(p.cell())),"curious block lost");
        context.getWorld().setBlockState(at,Blocks.AIR.getDefaultState());
        context.assertFalse(scan.things(who).stream().anyMatch(p->at.equals(p.cell())),"stale curious block");
        context.assertFalse(scan.landmarks(who,false).stream().anyMatch(p->p.где().equals(at)),"stale landmark");
        scan.clear();
        context.assertTrue(scan.landmarks(who,true).isEmpty(),"survey not cleared");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "treeSearch")
    public void treeSearchKeepsNaturalTreeAndRejectsPlacedCrown(TestContext context) {
        var world=context.getWorld();
        BlockPos base=context.getAbsolutePos(new BlockPos(2,1,2));
        world.setBlockState(base.down(),Blocks.DIRT.getDefaultState());
        for(int y=0;y<3;y++)world.setBlockState(base.up(y),Blocks.OAK_LOG.getDefaultState());
        BlockPos crown=base.up(2);
        for(var direction:net.minecraft.util.math.Direction.Type.HORIZONTAL)
            world.setBlockState(crown.offset(direction),Blocks.OAK_LEAVES.getDefaultState());
        var reason=new StringBuilder();
        var tree=net.donila.friend.wood.Trees.разглядеть(world,base,reason);
        context.assertTrue(tree!=null,"natural tree rejected: "+reason);
        var scan=new net.donila.friend.wood.Trees.Поиск(base,4);
        int slices=0;
        boolean done;
        do {
            long before=scan.visitedCells();
            done=scan.шаг(world);
            context.assertTrue(scan.visitedCells()-before<=8192,"tree scan exceeded cell slice");
            slices++;
        }while(!done&&slices<200);
        context.assertTrue(done&&scan.найдено().stream().anyMatch(t->t.низ().equals(base)),"natural tree search lost candidate");
        BlockPos protectedCell=crown.east().east();
        world.setBlockState(protectedCell,Blocks.STONE.getDefaultState());
        var marks=net.donila.friend.home.Placed.of(world);
        marks.отметить(protectedCell);
        try {
            context.assertTrue(net.donila.friend.wood.Trees.разглядеть(world,base,reason)==null,"tree with player crown structure accepted");
        }finally{marks.снять(protectedCell);}
        world.setBlockState(protectedCell,Blocks.BEE_NEST.getDefaultState());
        context.assertTrue(net.donila.friend.wood.Trees.разглядеть(world,base,reason)==null,"tree near hive accepted");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "treeDropSweep")
    public void treeDropSweepCollectsNaturalDropsAndLeavesReservedItems(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        who.bag().clear();
        var sweep = new TreeDropSweep();
        var items = new java.util.ArrayList<net.minecraft.entity.ItemEntity>();
        try {
            for (var type : java.util.List.of(Items.STICK, Items.OAK_SAPLING, Items.APPLE, Items.OAK_SAPLING, Items.DIAMOND)) {
                var item = new net.minecraft.entity.ItemEntity(world, who.getX(), who.getY(), who.getZ(), new ItemStack(type, 2));
                item.setVelocity(0, 0, 0);
                item.setPickupDelay(0);
                items.add(item);
                if (items.size() == 4) item.setOwner(UUID.randomUUID());
                context.assertTrue(world.spawnEntity(item), "tree drop fixture spawn failed");
            }
            context.assertFalse(sweep.tick(who, world, () -> { throw new AssertionError("in-reach pickup requested travel"); }),
                    "near pickup should not pause wood work");
            for (int i = 0; i < 3; i++) context.assertFalse(items.get(i).isAlive(), "natural drop not collected");
            for (int i = 3; i < 5; i++) context.assertTrue(items.get(i).isAlive(), "unrelated or reserved item collected");
            for (var type : java.util.List.of(Items.STICK, Items.OAK_SAPLING, Items.APPLE)) {
                int count = 0;
                for (int i = 0; i < who.bag().size(); i++) if (who.bag().getStack(i).isOf(type)) count += who.bag().getStack(i).getCount();
                context.assertTrue(count == 2, "wrong collected amount");
            }
            who.age += 140;
            context.assertFalse(sweep.tick(who, world, () -> {}), "empty ground stalled wood work");
            var late = new net.minecraft.entity.ItemEntity(world, who.getX(), who.getY(), who.getZ(), new ItemStack(Items.APPLE, 1));
            late.setVelocity(0, 0, 0);
            late.setPickupDelay(0);
            items.add(late);
            context.assertTrue(world.spawnEntity(late), "late drop fixture spawn failed");
            who.age += 5;
            context.assertFalse(sweep.tick(who, world, () -> {}), "late in-reach pickup stalled wood work");
            context.assertFalse(late.isAlive(), "drop after former five-second limit was ignored");
            context.complete();
        } finally {
            sweep.clear(who);
            items.forEach(item -> { if (item.isAlive()) item.discard(); });
            who.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "treeDropFull")
    public void treeDropSweepLeavesOverflowInWorld(TestContext context) {
        BoryaEntity who = companion(context, 1, 1);
        var world = context.getWorld();
        var sweep = new TreeDropSweep();
        var item = new net.minecraft.entity.ItemEntity(world, who.getX(), who.getY(), who.getZ(), new ItemStack(Items.STICK, 2));
        item.setVelocity(0, 0, 0);
        item.setPickupDelay(0);
        try {
            for (int i = 0; i < who.bag().size(); i++) who.bag().setStack(i, new ItemStack(Items.COBBLESTONE, 64));
            context.assertTrue(world.spawnEntity(item), "overflow fixture spawn failed");
            context.assertFalse(sweep.tick(who, world, () -> {}), "full bag stalled wood work");
            context.assertTrue(item.isAlive() && item.getStack().getCount() == 2, "full bag lost drop");
            who.age += 10;
            context.assertFalse(sweep.tick(who, world, () -> {}), "full bag prevented bounded exit");
            context.complete();
        } finally {
            sweep.clear(who);
            if (item.isAlive()) item.discard();
            who.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "treeWorkBatch")
    public void treeWorkBatchReusesScanAndRevalidatesCandidates(TestContext context) {
        var world = context.getWorld();
        BlockPos first = context.getAbsolutePos(new BlockPos(2, 1, 2)).up(8);
        var roots = List.of(first, first.east(8), first.south(8));
        for (BlockPos root : roots) {
            world.setBlockState(root.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < 3; y++) world.setBlockState(root.up(y), Blocks.OAK_LOG.getDefaultState());
            for (var direction : net.minecraft.util.math.Direction.Type.HORIZONTAL)
                world.setBlockState(root.up(2).offset(direction), Blocks.OAK_LEAVES.getDefaultState());
        }
        var scan = new net.donila.friend.wood.Trees.Поиск(first, 12);
        int slices = 0;
        while (!scan.шаг(world) && ++slices < 500) {}
        context.assertTrue(scan.готов(), "initial tree scan never finished");
        var found = scan.найдено().stream().filter(tree -> roots.contains(tree.низ())).toList();
        context.assertTrue(found.size() == 3, "initial scan did not discover all three fixture trees");
        var selected = found.stream().filter(tree -> tree.низ().equals(first)).findFirst().orElseThrow();
        var request = new net.donila.friend.wood.Request(UUID.randomUUID(), first);
        var batch = new TreeWorkBatch();
        batch.remember(world, request, 128, true, found, selected);
        context.assertTrue(batch.matches(world, request, 128) && batch.size() == 2, "scan candidates discarded");
        context.assertFalse(batch.matches(world, new net.donila.friend.wood.Request(request.чей, first), 128),
                "candidate list leaked to another request");
        long cells = scan.visitedCells();
        for (BlockPos log : selected.брёвна()) world.setBlockState(log, Blocks.AIR.getDefaultState());
        var second = batch.take(list -> list.stream().filter(tree -> tree.низ().equals(roots.get(1))).findFirst().orElse(null));
        context.assertTrue(second != null && TreeWorkBatch.revalidate(world, second) != null,
                "second tree cannot be used from first scan");
        context.assertTrue(batch.size() == 1 && scan.visitedCells() == cells, "second tree required another scan");
        BlockPos protectedCell = roots.get(2).up(2).east().east();
        world.setBlockState(protectedCell, Blocks.STONE.getDefaultState());
        var marks = net.donila.friend.home.Placed.of(world);
        marks.отметить(protectedCell);
        try {
            var third = batch.take(list -> list.get(0));
            context.assertTrue(third != null && TreeWorkBatch.revalidate(world, third) == null,
                    "cached tree ignored a new protected construction");
            context.assertFalse(batch.matches(world, request, 128), "empty batch did not request rescan");
        } finally { marks.снять(protectedCell); }
        batch.remember(world, request, 128, true, found, selected);
        request.откуда = first.west(20);
        context.assertFalse(batch.matches(world, request, 128), "cache survived change of search origin");
        batch.clear();
        context.assertTrue(batch.size() == 0, "batch leaked on cleanup");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "visitMarks")
    public void buildingMarkScanDoesNotWalkEmptyVolume(TestContext context) {
        var world=context.getWorld();
        BlockPos p=context.getAbsolutePos(new BlockPos(2,1,2));
        int x=p.getX(),y=p.getY(),z=p.getZ();
        var zone=new net.donila.friend.home.Zones.Зона(new double[]{x-2,x+130,x+130,x-2},
                new double[]{z-2,z-2,z+130,z+130},y,y+50,2);
        var marks=net.donila.friend.home.Placed.of(world);
        marks.отметить(p);marks.отметить(p.up());
        try{
            var scan=new net.donila.friend.home.HomeMarkedBlocksScan(zone);
            int slices=0;
            while(!scan.advance(world)&&++slices<2000){}
            context.assertTrue(slices>1&&slices<2000&&scan.result().contains(p)&&scan.result().contains(p.up()),"marked sparse building lost");
            context.assertTrue(scan.result().indexOf(p)<scan.result().indexOf(p.up()),"mark order changed");
        }finally{marks.снять(p);marks.снять(p.up());}
        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "caveDecorBudget")
    public void caveDecorSearchResumesAfterHiddenCandidates(TestContext context) {
        var candidates = new java.util.ArrayList<BlockPos>();
        BlockPos center = context.getAbsolutePos(new BlockPos(2, 1, 2));
        for (int n = 0; n < 64; n++) candidates.add(center.add(n, 0, 0));
        var selection = new CaveDecorSelection(center, net.minecraft.util.math.Vec3d.ofCenter(center), candidates);
        int[] checks = {0};
        int slices = 0;
        while (!selection.done() && slices++ < 10) {
            int before = checks[0];
            int advanced = selection.advance(p -> { checks[0]++; return p.getX() >= center.getX() + 50; });
            context.assertTrue(advanced <= CaveDecorSelection.CHECKS_PER_TICK
                    && checks[0] - before <= CaveDecorSelection.CHECKS_PER_TICK + CaveDecorSelection.TARGETS,
                    "visibility budget exceeded");
        }
        context.assertTrue(slices > 1 && selection.done() && selection.visible().size() == 4,
                "hidden candidates starved later visible landmarks");
        context.assertTrue(!selection.matches(center.add(7, 0, 0)), "stale survey accepted");
        selection.advance(p -> false);
        context.assertTrue(selection.visible().isEmpty(), "obsolete landmarks kept");
        context.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "save")
    public void malformedBagSlotsDoNotOverwriteValidItems(TestContext context) {
        BoryaEntity source = companion(context, 1, 1);
        source.bag().setStack(0, new ItemStack(Items.BREAD, 3));
        NbtCompound tag = new NbtCompound();
        source.writeCustomDataToNbt(tag);
        var list = tag.getList("Мешок", 10);
        var valid = list.getCompound(0).copy();
        var missing = valid.copy();
        missing.remove("Место");
        var outside = valid.copy();
        outside.putByte("Место", (byte) 255);
        var duplicate = valid.copy();
        duplicate.putInt("count", 12);
        list.add(missing);
        list.add(outside);
        list.add(duplicate);
        BoryaEntity loaded = companion(context, 2, 2);
        loaded.readCustomDataFromNbt(tag);
        context.assertTrue(loaded.bag().getStack(0).isOf(Items.BREAD)
                && loaded.bag().getStack(0).getCount() == 3, "valid bag slot overwritten");
        for (int i = 1; i < loaded.bag().size(); i++) {
            context.assertTrue(loaded.bag().getStack(i).isEmpty(), "invalid slot created an item");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "nearbySurvey")
    public void cachedIdleThingRejectsRemovedBlock(TestContext context) {
        BoryaEntity who = companion(context, 2, 2);
        BlockPos at = who.getBlockPos().add(1, 0, 0);
        context.getWorld().setBlockState(at, Blocks.CRAFTING_TABLE.getDefaultState());
        NearbySurvey scan = new NearbySurvey();
        for (int i = 0; i < 60; i++) scan.tick(who, i, who.getRandom());
        var thing = scan.things(who).stream().filter(t -> at.equals(t.cell())).findFirst().orElseThrow();
        context.assertTrue(thing.still(who, 8), "valid observation rejected");
        context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
        context.assertFalse(thing.still(who, 8), "removed observation remained usable");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "diagnosticCodecBounds")
    public void diagnosticCodecsRejectMaliciousCountsBeforeAllocation(TestContext context) {
        var buffer = new net.minecraft.network.PacketByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            for (int bad : new int[]{-1, Integer.MAX_VALUE, 2}) {
                buffer.clear();
                buffer.writeVarInt(7);
                buffer.writeVarInt(bad);
                rejectDiagnostic(context, () -> net.donila.friend.debug.PathReport.CODEC.decode(buffer));
                buffer.clear();
                buffer.writeVarInt(7);
                buffer.writeVarInt(bad);
                rejectDiagnostic(context, () -> net.donila.friend.debug.RouteReport.CODEC.decode(buffer));
                buffer.clear();
                buffer.writeVarInt(bad);
                rejectDiagnostic(context, () -> net.donila.friend.home.PlacedMarks.CODEC.decode(buffer));
                buffer.clear();
                buffer.writeVarInt(bad);
                rejectDiagnostic(context, () -> net.donila.friend.home.BoryaBeds.CODEC.decode(buffer));
            }
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeVarInt(Integer.MAX_VALUE);
            rejectDiagnostic(context, () -> net.donila.friend.home.HomeZones.CODEC.decode(buffer));
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeVarInt(1);
            buffer.writeFloat(Float.NaN);
            buffer.writeFloat(0);
            rejectDiagnostic(context, () -> net.donila.friend.home.HomeZones.CODEC.decode(buffer));
        } finally { buffer.release(); }
        context.complete();
    }

    private static void rejectDiagnostic(TestContext context, Runnable decode) {
        boolean rejected = false;
        try { decode.run(); } catch (IllegalArgumentException expected) { rejected = true; }
        context.assertTrue(rejected, "malformed diagnostic payload not rejected");
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "diagnosticCodecRoundtrip")
    public void diagnosticCodecsPreserveValidWireFormat(TestContext context) {
        var buffer = new net.minecraft.network.PacketByteBuf(io.netty.buffer.Unpooled.buffer());
        var pos = new BlockPos(-7, 64, 13);
        try {
            var path = new net.donila.friend.debug.PathReport(7, java.util.List.of(pos), 0,
                    java.util.List.of(), pos, java.util.List.of(), java.util.List.of());
            net.donila.friend.debug.PathReport.CODEC.encode(buffer, path);
            context.assertTrue(path.equals(net.donila.friend.debug.PathReport.CODEC.decode(buffer)), "path packet changed");
            buffer.clear();
            var route = new net.donila.friend.debug.RouteReport(7, java.util.List.of(pos), java.util.List.of(1), 0, pos, 1, 2.5f, 20);
            net.donila.friend.debug.RouteReport.CODEC.encode(buffer, route);
            context.assertTrue(route.equals(net.donila.friend.debug.RouteReport.CODEC.decode(buffer)), "route packet changed");
            buffer.clear();
            var marks = new net.donila.friend.home.PlacedMarks(new long[]{pos.asLong(), 0});
            net.donila.friend.home.PlacedMarks.CODEC.encode(buffer, marks);
            context.assertTrue(java.util.Arrays.equals(marks.cells(), net.donila.friend.home.PlacedMarks.CODEC.decode(buffer).cells()), "placed positions changed");
            buffer.clear();
            var beds = new net.donila.friend.home.BoryaBeds(new long[]{pos.asLong()});
            net.donila.friend.home.BoryaBeds.CODEC.encode(buffer, beds);
            context.assertTrue(java.util.Arrays.equals(beds.heads(), net.donila.friend.home.BoryaBeds.CODEC.decode(buffer).heads()), "bed positions changed");
        } finally { buffer.release(); }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "windowCodec")
    public void windowCodecRejectsOversizeEntityCountAndDuplicateSections(TestContext context) {
        var buffer = new net.minecraft.network.RegistryByteBuf(io.netty.buffer.Unpooled.buffer(),
                context.getWorld().getRegistryManager());
        try {
            buffer.writeVarInt(49);
            boolean rejected = false;
            try {
                net.donila.friend.okno.ОкноБориСущества.CODEC.decode(buffer);
            } catch (IllegalArgumentException expected) {
                rejected = true;
            }
            context.assertTrue(rejected, "entity count was not rejected before decoding");
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeVarInt(2);
            buffer.writeLong(0L);
            for (int i = 0; i < 3; i++) buffer.writeByteArray(new byte[0]);
            buffer.writeLong(0L);
            rejected = false;
            try {
                net.donila.friend.okno.ОкноБориМир.CODEC.decode(buffer);
            } catch (IllegalArgumentException expected) {
                rejected = true;
            }
            context.assertTrue(rejected, "duplicate window section was not rejected");
        } finally {
            buffer.release();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditShelterGeneration")
    public void shelterRejectsIdenticalReplacementAndUnverifiedOldRecords(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 1, 2));
        world.setBlockState(pos, Blocks.COBBLESTONE.getDefaultState(), 3);
        var memory = new ShelterMemory();
        memory.record(world, pos);
        NbtCompound saved = new NbtCompound();
        memory.save(saved, world);
        var restored = new ShelterMemory();
        restored.load(saved, world, true);
        context.assertTrue(restored.matches(world, pos), "confirmed shelter generation lost");
        var old = saved.copy();
        old.getCompound("ShelterBlocksV2").getList("blocks", 10).getCompound(0).remove("identity");
        var unverified = new ShelterMemory();
        unverified.load(old, world, true);
        context.assertFalse(unverified.matches(world, pos) || unverified.mayOpen(world, pos), "old unverified record treated as confirmed");
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(pos, Blocks.COBBLESTONE.getDefaultState(), 3);
        context.assertFalse(restored.matches(world, pos) || restored.mayOpen(world, pos), "identical replacement still treated as own");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFoodOwner")
    public void foodRequestPreservesFollowButNotOwnerTransfer(TestContext context) {
        floor(context);
        var who = companion(context, 1, 1);
        var restored = companion(context, 1, 2);
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        try {
            who.хозяин(first);
            who.найдиЕды(first, 123L, false);
            who.найдиЕдыПозвать();
            who.найдиЕды(second, 456L, false);
            context.assertTrue(first.equals(who.найдиЕды()) && who.найдиЕдыПозвал(), "foreign request replaced owner request");
            var tag = new NbtCompound();
            who.writeCustomDataToNbt(tag);
            restored.readCustomDataFromNbt(tag);
            context.assertTrue(first.equals(restored.найдиЕды()) && !restored.найдиЕдыПозвал() && restored.найдиЕдыЗаМной(), "persistent request or transient acknowledgement changed");
            restored.хозяин(second);
            context.assertTrue(restored.найдиЕды() == null && !restored.найдиЕдыПозвал(), "old owner request survived transfer");
            tag.putUuid("Хозяин", second);
            restored.readCustomDataFromNbt(tag);
            context.assertTrue(restored.найдиЕды() == null, "foreign food request loaded from old save");
            context.complete();
        } finally { who.discard(); restored.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mineFreshOre")
    public void ownMineChecksNewlyExposedDiamondBeforeScanCooldown(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        net.donila.friend.skills.WorldSkills.под(owner);
        try {
            for (String id : new String[]{"к1","к2","к3"}) net.donila.friend.skills.OpenSkills.открыть("mine", id);
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
            BlockPos at = who.getBlockPos();
            var ore = at.east(2);
            var cover = at.east();
            world.setBlockState(ore, Blocks.STONE.getDefaultState(), 3);
            world.setBlockState(cover, Blocks.STONE.getDefaultState(), 3);
            who.кирка().самОт = at;
            who.age = 100;
            who.кирка().найти(world, who);
            world.setBlockState(ore, Blocks.DIAMOND_ORE.getDefaultState(), 3);
            world.setBlockState(at.west(), Blocks.COAL_ORE.getDefaultState(), 3);
            world.setBlockState(cover, Blocks.AIR.getDefaultState(), 3);
            who.кирка().exposedOreFace();
            context.assertTrue(ore.equals(who.кирка().найти(world, who)), "fresh diamond ignored inside cached scan interval");
            world.setBlockState(ore, Blocks.AIR.getDefaultState(), 3);
            context.assertFalse(ore.equals(who.кирка().найти(world, who)), "removed ore stayed cached");
            context.complete();
        } finally { net.donila.friend.skills.WorldSkills.назад(); who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mineFigureHands")
    public void miningFigureReflectsActualHandTransitions(TestContext context) {
        floor(context);
        var who = companion(context, 1, 1);
        try {
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
            who.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            var first = net.donila.friend.okno.ОкноБориФигура.из(who);
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.COBBLESTONE));
            var stone = net.donila.friend.okno.ОкноБориФигура.из(who);
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            var empty = net.donila.friend.okno.ОкноБориФигура.из(who);
            context.assertTrue(first.вещи().get(0).isOf(Items.IRON_PICKAXE)
                    && stone.вещи().get(0).isOf(Items.COBBLESTONE) && empty.вещи().get(0).isEmpty()
                    && empty.вещи().get(1).isOf(Items.SHIELD), "equipment snapshots lost transitions or shield");
            context.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mineFoodReturn")
    public void hungryMinerWithoutFoodUsesOwnStaircase(TestContext context) {
        floor(context);
        var world = context.getWorld();
        var who = companion(context, 1, 1);
        UUID owner = UUID.randomUUID();
        who.хозяин(owner);
        try {
            var at = who.getBlockPos();
            var mine = who.свояШахта();
            mine.основать(at.add(-4, 4, 0));
            for (int i = 3; i >= 0; --i) mine.добавить(at.add(-i, i, 0));
            var trip = mine.начать(owner, world.getTime(), 12, false);
            who.meters().set(Meters.СЫТОСТЬ, 1.0);
            context.assertTrue(Поесть.returnViaOwnMine(who, world, 1.0), "hungry miner started independent food search");
            context.assertFalse(who.tasks().find(Поесть.class).claims(who), "food search preempted the staircase");
            who.bag().setStack(0, new ItemStack(Items.BREAD, 2));
            context.assertFalse(Поесть.returnViaOwnMine(who, world, 1.0), "carried food not recognized");
            context.assertTrue(who.tasks().find(Поесть.class).claims(who), "miner cannot eat carried food");
            who.bag().setStack(0, ItemStack.EMPTY);
            trip.шаг = СвояШахта.Шаг.НАВЕРХ;
            context.assertTrue(Поесть.returnViaOwnMine(who, world, 1.0), "return was interrupted by food search");
            mine.кончить(false);
            context.assertFalse(Поесть.returnViaOwnMine(who, world, 1.0), "completed trip prevented food search");
            context.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditLocalAutonomy")
    public void leisureTasksKeepCenterAndOwnerLifetime(TestContext context) {
        floor(context);
        var world = context.getWorld();
        BoryaEntity who = companion(context,1,1);
        var owner = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest = net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos = who.getBlockPos();
            owner.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            guest.refreshPositionAndAngles(pos.getX()+2.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            NbtCompound saved = new NbtCompound();
            who.writeCustomDataToNbt(saved);
            saved.putFloat("Скука",80);
            who.readCustomDataFromNbt(saved);
            var boredom = who.tasks().find(Скука.class);
            context.assertTrue(boredom.claims(who),"boredom did not recognize nearby owner");
            for (int i=0;i<100;i++) {
                var target=Скука.circleTarget(pos,i);
                context.assertTrue(target.getSquaredDistance(pos)<=16 && target.getY()==pos.getY(),"circle drifted from fixed center");
            }
            boredom.begin(who);
            owner.refreshPositionAndAngles(pos.getX()+90.5,pos.getY(),pos.getZ()+0.5,0,0);
            context.assertTrue(boredom.done(who),"guest kept boredom task alive after owner left");
            boredom.end(who);
            var offline=who.tasks().find(Оффлайн.class);
            context.assertTrue(offline.claims(who),"guest prevented offline activity");
            who.age=100;
            offline.begin(who);
            net.donila.friend.skills.WorldSkills.под(owner.getUuid());
            int fight;
            try { fight=net.donila.friend.skills.FightProgress.опыт(); }
            finally { net.donila.friend.skills.WorldSkills.назад(); }
            net.donila.friend.skills.WorldSkills.под(guest.getUuid());
            try {
                int guestFight=net.donila.friend.skills.FightProgress.опыт();
                who.age=300;
                offline.tick(who);
                context.assertTrue(guest.getUuid().equals(net.donila.friend.skills.WorldSkills.чей())
                        && net.donila.friend.skills.FightProgress.опыт()==guestFight,"offline training leaked into outer profile");
                net.donila.friend.skills.WorldSkills.под(owner.getUuid());
                try { context.assertTrue(net.donila.friend.skills.FightProgress.опыт()==fight+1,"owner did not receive training"); }
                finally { net.donila.friend.skills.WorldSkills.назад(); }
                offline.tick(who);
                net.donila.friend.skills.WorldSkills.под(owner.getUuid());
                try { context.assertTrue(net.donila.friend.skills.FightProgress.опыт()==fight+1,"training repeated in the same tick"); }
                finally { net.donila.friend.skills.WorldSkills.назад(); }
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            who.хозяин(guest.getUuid());
            who.хозяин(owner.getUuid());
            context.assertTrue(offline.done(who),"old offline session revived after owner transfer");
            offline.end(who);
            context.assertTrue(LocalWander.feet(world,who,pos.east(100))==null,"leisure accepted remote destination");
            context.complete();
        } finally { who.discard(); guest.discard(); owner.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditYieldEvent")
    public void yieldRejectsStaleAndForeignLifetimeEvents(TestContext context) {
        floor(context);
        var world=context.getWorld();
        BoryaEntity who=companion(context,1,1);
        var owner=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var guest=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        try {
            var pos=who.getBlockPos();
            who.хозяин(owner.getUuid());
            var task=who.tasks().find(Уступает.class);
            task.claims(who); // establish observation epoch
            who.целишьсяВ(pos.east(20));
            context.assertFalse(task.claims(who),"remote aim triggered yielding");
            long now=world.getTime();
            context.assertFalse(Уступает.fresh(who,pos,now-201,now-300,now)
                    || Уступает.fresh(who,pos,now+1,now-10,now),"stale or future aim accepted");
            who.целишьсяВ(pos);
            context.assertTrue(task.claims(who),"fresh nearby aim did not trigger yielding");
            task.begin(who);
            context.assertFalse(task.done(who),"fresh yield ended before its reaction");
            who.хозяин(guest.getUuid());
            who.хозяин(owner.getUuid());
            context.assertTrue(task.done(who) && who.целишьсяВ()==null && who.сломалГде()==null,"old construction event survived owner change");
            task.end(who);
            context.assertFalse(task.claims(who),"old construction event revived");
            context.complete();
        } finally { who.discard(); guest.discard(); owner.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditStockChest")
    public void blockStockRejectsForeignAndReplacementChest(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,2,2);
        var owner=UUID.randomUUID();
        var foreign=UUID.randomUUID();
        var pos=who.getBlockPos();
        var at=pos.south();
        boolean oldStand=ЗапасБлоков.наСтенде;
        try {
            ЗапасБлоков.наСтенде=true;
            who.хозяин(owner);
            var house=new NbtCompound();
            var h=new NbtCompound();
            h.putDouble("x",pos.getX()+0.5);h.putDouble("z",pos.getZ()+0.5);
            h.putInt("низ",pos.getY());h.putInt("верх",pos.getY()+3);
            h.putDouble("вероятность",1.0);h.putString("ступень","ПОСТРОЙКА");h.putUuid("чей",owner);
            int x0=pos.getX()-3,x1=pos.getX()+4,z0=pos.getZ()-3,z1=pos.getZ()+4;
            h.putIntArray("углыX",new int[]{Float.floatToIntBits(x0),Float.floatToIntBits(x1),Float.floatToIntBits(x1),Float.floatToIntBits(x0)});
            h.putIntArray("углыZ",new int[]{Float.floatToIntBits(z0),Float.floatToIntBits(z0),Float.floatToIntBits(z1),Float.floatToIntBits(z1)});
            house.put("Дом",h);who.дом().load(house);
            net.donila.friend.home.Placed.duringPlacement(world,foreign,()->world.setBlockState(at,Blocks.CHEST.getDefaultState(),3));
            var inv=(net.minecraft.inventory.Inventory)world.getBlockEntity(at);
            inv.setStack(0,new ItemStack(Items.DIRT,32));
            context.assertTrue(Блоки.сундукДома(who,world,who.дом().дом(),false)==null,"stock selected foreign chest");
            world.setBlockState(at,Blocks.AIR.getDefaultState(),3);
            net.donila.friend.home.Placed.duringPlacement(world,owner,()->world.setBlockState(at,Blocks.CHEST.getDefaultState(),3));
            ((net.minecraft.inventory.Inventory)world.getBlockEntity(at)).setStack(0,new ItemStack(Items.DIRT,32));
            context.assertTrue(Блоки.сундукДома(who,world,who.дом().дом(),false)==null,"unopened chest contents known");
            var observed=ContainerVisit.open(world,at,who);
            context.assertTrue(observed!=null && observed.inventory(who)!=null,"could not physically observe own chest");
            observed.close();
            context.assertTrue(at.equals(Блоки.сундукДома(who,world,who.дом().дом(),false)),"own observed stock chest rejected");
            var task=who.tasks().find(Блоки.class);
            context.assertTrue(task.claims(who),"stock task did not claim");
            task.begin(who);
            context.assertFalse(task.done(who),"valid stock task ended");
            world.setBlockState(at,Blocks.AIR.getDefaultState(),3);
            net.donila.friend.home.Placed.duringPlacement(world,owner,()->world.setBlockState(at,Blocks.CHEST.getDefaultState(),3));
            var replacement=(net.minecraft.inventory.Inventory)world.getBlockEntity(at);
            replacement.setStack(0,new ItemStack(Items.DIRT,41));
            int stock=ЗапасБлоков.всего(who);
            task.tick(who);
            context.assertTrue(task.done(who) && replacement.getStack(0).getCount()==41 && ЗапасБлоков.всего(who)==stock,
                    "stock task used replaced chest");
            task.end(who);
            var observedAgain=ContainerVisit.open(world,at,who);
            context.assertTrue(observedAgain!=null && observedAgain.inventory(who)!=null,"replacement observation failed");
            observedAgain.close();
            context.assertTrue(task.claims(who),"fresh stock task failed to claim");
            task.begin(who);
            who.хозяин(foreign);who.хозяин(owner);
            context.assertTrue(task.done(who),"stock task revived after ownership transfer");
            task.end(who);
            context.complete();
        } finally {ЗапасБлоков.наСтенде=oldStand;who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditAutonomyEpoch")
    public void placementCursorAndPatrolNeverReviveOldContext(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,1,1);
        try {
            var owner=UUID.randomUUID();
            who.хозяин(owner);
            var pos=who.getBlockPos();
            var marks=net.donila.friend.home.Placed.of(world);
            var start=marks.placementCursor();
            var at=pos.east();
            net.donila.friend.home.Placed.duringPlacement(world,owner,()->world.setBlockState(at,Blocks.STONE.getDefaultState(),3));
            var recent=marks.recentPlacement(pos,2,world.getTime()-200,world.getTime(),start);
            context.assertTrue(recent!=null && at.equals(recent.pos()) && recent.sequence()>start,"fresh placement missed");
            context.assertTrue(marks.recentPlacement(pos,2,world.getTime()-200,world.getTime(),recent.sequence())==null,"placement replayed");
            var patrol=who.tasks().find(Дозор.class);
            patrol.begin(who);
            who.хозяин(UUID.randomUUID());who.хозяин(owner);
            context.assertTrue(patrol.done(who),"old patrol revived");
            patrol.end(who);
            context.complete();
        } finally {who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workFocusRealism")
    public void physicalWorkPitchAndLifetime(TestContext context) {
        floor(context);
        var who=companion(context,2,2);
        try {
            var target=who.getEyePos().add(0.5,-2,0);
            float pitch=net.donila.friend.face.Eyes.workPitch(who.getEyePos(),target);
            context.assertTrue(pitch>65 && pitch<90,"steep work pitch limited to idle head angle");
            who.eyes().workAt(target,8,true);
            context.assertTrue(target.equals(who.eyes().workTarget()),"work gaze not retained");
            for(int i=0;i<8;i++) {
                who.setPitch(0); // Simulate vanilla LookControl's idle pitch reset.
                who.eyes().tick();
            }
            context.assertTrue(who.getPitch()>55,"head not actually lowered toward work despite vanilla reset");
            who.age+=8;
            context.assertTrue(who.eyes().workTarget()==null && !who.eyes().workCrouching(),"work pose did not expire");
            who.eyes().workAction(target,false);
            who.age+=10;
            who.setPitch(0);
            who.eyes().tick();
            context.assertTrue(target.equals(who.eyes().workTarget()) && who.getPitch()>55,
                    "short construction/tool pause reset the work gaze");
            who.age+=10;
            context.assertTrue(who.eyes().workTarget()==null,"shared work action outlived its bounded hold");
            who.eyes().workAt(target,60,false);
            who.age+=30;
            context.assertTrue(target.equals(who.eyes().workTarget()),"work focus expired during action cooldown");
            who.age+=30;
            context.assertTrue(who.eyes().workTarget()==null,"extended focus did not expire");
            who.eyes().workAt(target,8,true);
            who.хозяин(UUID.randomUUID());
            context.assertTrue(who.eyes().workTarget()==null,"owner switch retained work focus");
            context.complete();
        } finally {who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smartStockOrigin")
    public void smartStockReturnsToObservedSource(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,2,2);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var at=who.getBlockPos();
        var source=at.north();var ore=at.south();var garden=at.east();
        try {
            who.хозяин(owner.getUuid());
            who.дом().поставить(new net.donila.friend.home.HomeMemory.Дом(at.getX()+0.5,at.getZ()+0.5,at.getY(),at.getY()+3,
                    new float[]{at.getX()-2,at.getX()+3,at.getX()+3,at.getX()-2},
                    new float[]{at.getZ()-2,at.getZ()-2,at.getZ()+3,at.getZ()+3},
                    net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),owner.getUuid()));
            for(var p:List.of(source,ore,garden)) {
                context.assertTrue(net.donila.friend.home.Placed.duringPlacement(world,owner.getUuid(),
                        ()->world.setBlockState(p,Blocks.CHEST.getDefaultState(),3)),"fixture chest");
            }
            var src=(net.minecraft.inventory.Inventory)world.getBlockEntity(source);
            var minerals=(net.minecraft.inventory.Inventory)world.getBlockEntity(ore);
            var plants=(net.minecraft.inventory.Inventory)world.getBlockEntity(garden);
            var copper=new ItemStack(Items.COPPER_INGOT);
            var apple=new ItemStack(Items.APPLE);
            var sapling=new ItemStack(Items.OAK_SAPLING);
            src.setStack(0,copper.copy());
            minerals.setStack(0,new ItemStack(Items.COPPER_INGOT,32));
            plants.setStack(0,new ItemStack(Items.CARROT,8));
            for(var p:List.of(ore,garden)){
                var observation=ContainerVisit.openHome(world,p,who);
                context.assertTrue(observation!=null,"inspection refused");
                observation.observation(who);observation.close();
            }
            var take=ContainerVisit.openHome(world,source,who);
            context.assertTrue(take!=null&&take.moveToBag(who,s->s.isOf(Items.COPPER_INGOT),1)==1,"source withdrawal failed");
            take.close();
            context.assertTrue(src.isEmpty(),"source did not become empty");
            context.assertTrue(source.equals(StockSorting.choose(who,world,64,List.of(copper))),"original chest lost to another exact stack");
            var returning=ContainerVisit.openHome(world,source,who);
            context.assertTrue(returning!=null,"source return refused");
            var allowed=StockSorting.accepted(who,returning,List.of(copper,apple,sapling));
            context.assertTrue(allowed.test(copper)&&!allowed.test(apple)&&!allowed.test(sapling),"empty source polluted by larger food group");
            context.assertTrue(returning.moveFromBag(who,allowed,1)==1,"source return failed");
            returning.close();
            context.assertTrue(src.getStack(0).isOf(Items.COPPER_INGOT)&&src.getStack(0).getCount()==1,"original item lost");
            world.setBlockState(source,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(source,Blocks.CHEST.getDefaultState(),3);
            context.assertTrue(who.tasks().chestKnowledge().origin(who,world,copper)==null,"replacement inherited source preference");
            context.complete();
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stockAccess")
    public void stockPermissionRevocationAndReplacement(TestContext context) {
        floor(context);
        var world=context.getWorld();var who=companion(context,2,2);
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var pos=who.getBlockPos().south();
        try {
            who.хозяин(owner.getUuid());
            var placed=net.donila.friend.home.Placed.of(world);
            context.assertTrue(net.donila.friend.home.Placed.duringPlacement(world,owner.getUuid(),
                    ()->world.setBlockState(pos,Blocks.CHEST.getDefaultState(),3)),"fixture chest");
            var inv=(net.minecraft.inventory.Inventory)world.getBlockEntity(pos);
            inv.setStack(0,new ItemStack(Items.DIAMOND,5));
            context.assertTrue(net.donila.friend.home.StockAccess.marked(world,pos,owner.getUuid()),"owner paw absent");
            owner.refreshPositionAndAngles(pos.getX()+0.5,pos.getY()+2,pos.getZ()+0.5,0,90);
            context.assertTrue(world.spawnEntity(who),"fixture companion spawn");
            var visit=ContainerVisit.openHome(world,pos,who);
            context.assertTrue(visit!=null&&visit.observation(who)!=null,"default access refused");
            context.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(owner,net.donila.friend.wheel.Wheel.STOCK_DENY,pos),"R deny failed");
            context.assertTrue(!net.donila.friend.home.StockAccess.marked(world,pos,owner.getUuid()),"denied paw visible");
            context.assertTrue(visit.moveToBag(who,s->true,5)==0&&inv.getStack(0).getCount()==5,"opened visit bypassed revocation");
            visit.close();
            context.assertTrue(ContainerVisit.captureHome(world,pos,who)==null&&ChestKnowledge.remembered(who,world,pos)==null,"denied inventory remained available");
            var restored=net.donila.friend.home.Placed.load(placed.writeNbt(new NbtCompound(),world.getRegistryManager()),world.getRegistryManager());
            context.assertTrue(!restored.stockPermitted(pos,owner.getUuid()),"denial did not persist");
            context.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(owner,net.donila.friend.wheel.Wheel.STOCK_ALLOW,pos),"R allow failed");
            context.assertTrue(net.donila.friend.home.StockAccess.marked(world,pos,owner.getUuid()),"re-enabled paw absent");
            placed.setStockAccess(pos,owner.getUuid(),false);
            world.setBlockState(pos,Blocks.AIR.getDefaultState(),3);
            net.donila.friend.home.Placed.duringPlacement(world,owner.getUuid(),()->world.setBlockState(pos,Blocks.CHEST.getDefaultState(),3));
            context.assertTrue(net.donila.friend.home.StockAccess.enabled(world,pos,owner.getUuid()),"replacement inherited denial");
            context.complete();
        } finally {who.discard();world.getServer().getPlayerManager().remove(owner);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stockSorting")
    public void smartStockKeepsThemes(TestContext context) {
        var ore=new net.minecraft.inventory.SimpleInventory(4);
        ore.setStack(0,new ItemStack(Items.RAW_IRON,32));
        ore.setStack(1,new ItemStack(Items.DIAMOND,4));
        ore.setStack(2,new ItemStack(Items.DIRT,1));
        var garden=new net.minecraft.inventory.SimpleInventory(4);
        garden.setStack(0,new ItemStack(Items.WHEAT_SEEDS,16));
        garden.setStack(1,new ItemStack(Items.CARROT,8));
        var copper=new ItemStack(Items.COPPER_INGOT);
        var apple=new ItemStack(Items.APPLE);
        var sapling=new ItemStack(Items.OAK_SAPLING);
        var rock=new ItemStack(Items.COBBLESTONE);
        context.assertTrue(new StockSorting.Profile(ore).affinity(copper)>0,"ore majority ignored");
        context.assertTrue(new StockSorting.Profile(ore).affinity(apple)==0,"food polluted mineral storage");
        context.assertTrue(new StockSorting.Profile(garden).affinity(sapling)>0,"saplings not grouped with plants");
        context.assertTrue(new StockSorting.Profile(garden).affinity(copper)==0,"ore polluted garden storage");
        var empty=new net.minecraft.inventory.SimpleInventory(4);
        var accepted=StockSorting.accepted(empty,java.util.List.of(copper,apple,sapling,rock));
        context.assertTrue(accepted.test(apple)&&accepted.test(sapling)&&!accepted.test(copper)&&!accepted.test(rock),"empty chest became mixed");
        var full=new net.minecraft.inventory.SimpleInventory(1);
        full.setStack(0,new ItemStack(Items.COPPER_INGOT,64));
        context.assertTrue(!StockSorting.room(full,copper),"full stack selected");
        context.assertTrue(new StockSorting.Profile(ore).affinity(new ItemStack(Items.RAW_IRON))>new StockSorting.Profile(ore).affinity(copper),"exact stack not preferred");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chestObservationRealism")
    public void chestMemoryIsObservedNotLiveAndIsolated(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,2,2);
        var other=companion(context,1,1);
        var pos=who.getBlockPos().south();
        try {
            world.setBlockState(pos,Blocks.CHEST.getDefaultState(),3);
            var contents=(net.minecraft.inventory.Inventory)world.getBlockEntity(pos);
            contents.setStack(0,new ItemStack(Items.DIRT,5));
            var captured=ContainerVisit.capture(world,pos,who);
            context.assertTrue(captured!=null && captured.inventory(who)==null,"read before opening");
            context.assertTrue(ChestKnowledge.remembered(who,world,pos)==null,"unseen chest known");
            context.assertTrue(captured.open(who) && captured.inventory(who)!=null,"physical inspection failed");
            captured.close();
            contents.setStack(0,new ItemStack(Items.DIRT,19));
            var remembered=ChestKnowledge.remembered(who,world,pos);
            context.assertTrue(remembered!=null && remembered.getStack(0).getCount()==5,"remote inventory update leaked into knowledge");
            context.assertTrue(ChestKnowledge.remembered(other,world,pos)==null,"other companion inherited observation");
            remembered.getStack(0).setCount(1);
            context.assertTrue(ChestKnowledge.remembered(who,world,pos).getStack(0).getCount()==5,"mutable snapshot leaked");
            world.setBlockState(pos,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(pos,Blocks.CHEST.getDefaultState(),3);
            context.assertTrue(ChestKnowledge.remembered(who,world,pos)==null,"replacement inherited observed contents");
            context.complete();
        } finally {who.discard();other.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "realismFurnaceObservation")
    public void furnaceSelectionDoesNotReadUnvisitedSlots(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,2,2);
        var other=companion(context,1,1);
        var at=context.getAbsolutePos(new BlockPos(2,1,3));
        try {
            world.setBlockState(at,Blocks.FURNACE.getDefaultState(),3);
            var furnace=(net.minecraft.inventory.Inventory)world.getBlockEntity(at);
            furnace.setStack(0,new ItemStack(Items.RAW_IRON,4));
            context.assertTrue(Печка.possible(who,world,at,true),"unvisited furnace contents already known");
            var visit=FurnaceVisit.open(world,at,true);
            context.assertTrue(visit!=null && !visit.inspectFree(who),"occupied furnace accepted after inspection");
            context.assertTrue(!Печка.possible(who,world,at,true),"busy observation not retained");
            context.assertTrue(Печка.possible(other,world,at,true),"busy knowledge leaked to another companion");
            furnace.setStack(0,ItemStack.EMPTY);
            context.assertTrue(!Печка.possible(who,world,at,true),"remote empty transition leaked");
            world.setBlockState(at,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(at,Blocks.FURNACE.getDefaultState(),3);
            context.assertTrue(Печка.possible(who,world,at,true),"replacement inherited busy observation");
            context.complete();
        } finally {who.discard();other.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditRareAutonomy")
    public void oldWalkTaskCannotConsumeNewOwnersSameDestination(TestContext context) {
        floor(context);
        var who=companion(context,2,2);
        try {
            var owner=UUID.randomUUID();
            who.хозяин(owner);
            var pos=who.getBlockPos();
            who.попроситьИдти(pos);
            var task=who.tasks().find(КБлоку.class);
            task.begin(who);
            task.tick(who);
            context.assertTrue(!task.done(who),"fresh request unexpectedly ended");
            who.хозяин(UUID.randomUUID());
            who.хозяин(owner);
            who.попроситьИдти(pos);
            context.assertTrue(task.done(who),"old task revived for same coordinates");
            task.end(who);
            context.assertTrue(pos.equals(who.идтиК()),"old cleanup consumed new walk request");
            task.begin(who);
            context.assertFalse(task.done(who),"new walk request rejected");
            task.end(who);
            context.complete();
        } finally {who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFurnaceBreakObservation")
    public void brokenOwnFurnaceCanBeNoticedWithoutInventoryAccess(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var who=companion(context,2,2);
        var pos=who.getBlockPos().south();
        try {
            world.setBlockState(pos,Blocks.FURNACE.getDefaultState(),3);
            who.запасЖелеза().начать(world,pos);
            who.запасЖелеза().положилРуды(world,3);
            world.setBlockState(pos,Blocks.AIR.getDefaultState(),3);
            who.запасЖелеза().проверить(who,world);
            context.assertTrue(who.запасЖелеза().плавит()==null && pos.equals(who.запасЖелеза().сломана()),
                    "missing furnace was hidden by inventory authorization");
            context.complete();
        } finally {who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherPortalInterior")
    public void portalLandingPrefersInteriorAndRequiresSafeExit(TestContext context) {
        floor(context);
        BoryaEntity who=companion(context,0,0);
        var portal=context.getAbsolutePos(new BlockPos(2,2,2));
        var world=context.getWorld();
        // A genuine 2x3 interior with an obsidian frame, raised one block above the floor.
        for(int x=0;x<=3;x++) for(int y=1;y<=5;y++) {
            if(x==0||x==3||y==1||y==5)
                world.setBlockState(context.getAbsolutePos(new BlockPos(x,y,2)),Blocks.OBSIDIAN.getDefaultState(),2);
        }
        for(int x=1;x<=2;x++) for(int y=2;y<=4;y++)
            world.setBlockState(context.getAbsolutePos(new BlockPos(x,y,2)),Blocks.NETHER_PORTAL.getDefaultState()
                    .with(net.minecraft.state.property.Properties.HORIZONTAL_AXIS,net.minecraft.util.math.Direction.Axis.X),2);
        var centre=net.minecraft.util.math.Vec3d.ofBottomCenter(portal);
        context.assertTrue(NetherJourney.nearThreshold(centre.add(0, -1, 0.9),centre),
                "raised frame must not cause another approach route");
        var landing=NetherJourney.portalLanding(world,centre,who);
        context.assertTrue(landing!=null && landing.portal().equals(portal),
                "arrival must be inside portal, not on surrounding floor");
        context.assertTrue(!landing.step().equals(portal) && landing.step().getY()==portal.getY()-1,
                "raised frame needs a lower exit step");
        for(int x=1;x<=2;x++) for(int z : new int[]{1,3}) for(int y=0;y<=1;y++)
            world.setBlockState(context.getAbsolutePos(new BlockPos(x,y,z)),Blocks.LAVA.getDefaultState(),2);
        context.assertTrue(NetherJourney.portalLanding(world,centre,who)==null,
                "must not arrive in portal with no safe way out");
        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherPortalContact")
    public void portalContactAcceptsOffCentreAndOtherColumnButNotAdjacentFrame(TestContext context) {
        floor(context);
        BoryaEntity who=companion(context,0,0);
        var world=context.getWorld();
        var frame=context.getAbsolutePos(new BlockPos(1,2,2));
        for(int x=0;x<=3;x++) for(int y=1;y<=5;y++) {
            if(x==0||x==3||y==1||y==5)
                world.setBlockState(context.getAbsolutePos(new BlockPos(x,y,2)),Blocks.OBSIDIAN.getDefaultState(),2);
        }
        for(int x=1;x<=2;x++) for(int y=2;y<=4;y++)
            world.setBlockState(context.getAbsolutePos(new BlockPos(x,y,2)),Blocks.NETHER_PORTAL.getDefaultState()
                    .with(net.minecraft.state.property.Properties.HORIZONTAL_AXIS,net.minecraft.util.math.Direction.Axis.X),2);
        var centre=net.minecraft.util.math.Vec3d.ofBottomCenter(frame);
        who.refreshPositionAndAngles(centre.x+1,centre.y,centre.z+0.29,0,0);
        who.setOnGround(true);
        context.assertTrue(!net.donila.friend.move.Terrain.standable(world,who.getBlockPos(),who.getHeight()),
                "ordinary pathfinding must continue to reject portal blocks");
        context.assertTrue(NetherJourney.frameContact(world,frame,who)!=null,
                "off-centre contact in second portal column must count");
        context.assertTrue(!who.другойМир().netherJourney().protectsPortalFooting(who),
                "ordinary unrequested portal contact must not bypass escape");
        who.refreshPositionAndAngles(centre.x+1,centre.y-1,centre.z,0,0);
        context.assertTrue(NetherJourney.frameContact(world,frame,who)==null,
                "feet below the portal floor are not a completed entry");
        who.refreshPositionAndAngles(centre.x+1,centre.y,centre.z+1,0,0);
        context.assertTrue(NetherJourney.frameContact(world,frame,who)==null,
                "standing beside the portal must not trigger transfer");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherRealTransfer", tickLimit = 200)
    public void confirmedPortalTransfersActualCompanionAcrossDimensions(TestContext context) {
        floor(context);
        var source=context.getWorld();
        var destination=source.getServer().getWorld(net.minecraft.world.World.NETHER);
        context.assertTrue(destination!=null,"real Nether world must be available");
        var base=context.getAbsolutePos(new BlockPos(0,1,2));
        // A temporary test-only ticket: getChunk alone does not guarantee that
        // the live loaded-only Heat view can see the destination immediately.
        var remote=new BlockPos(1000,130,1000);
        int cx=remote.getX()>>4,cz=remote.getZ()>>4;
        boolean added=destination.setChunkForced(cx,cz,true);
        destination.getChunk(remote);
        // A separate real portal for the >32-block capture probe. Keep the
        // companion in the GameTest's indexed entity section; moving a newly
        // spawned mob into a terrain-only chunk can hide it from entity lookup.
        var farBase=base.add(40,0,2);
        var far=farBase.add(1,1,0);
        int farCx=far.getX()>>4,farCz=far.getZ()>>4;
        boolean addedFar=source.setChunkForced(farCx,farCz,true);
        source.getChunk(far);
        context.runAtTick(40, () -> {
            var saved=new java.util.HashMap<BlockPos,net.minecraft.block.BlockState>();
            var savedFar=new java.util.HashMap<BlockPos,net.minecraft.block.BlockState>();
            var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
            BoryaEntity who=companion(context,2,2);
            UUID id=who.getUuid();
            boolean scheduled=false;
            try {
                for(int x=0;x<=3;x++) for(int y=0;y<=4;y++) {
                    if(x==0||x==3||y==0||y==4)
                        source.setBlockState(base.add(x,y,0),Blocks.OBSIDIAN.getDefaultState(),2);
                }
                for(int x=1;x<=2;x++) for(int y=1;y<=3;y++)
                    source.setBlockState(base.add(x,y,0),Blocks.NETHER_PORTAL.getDefaultState()
                            .with(net.minecraft.state.property.Properties.HORIZONTAL_AXIS,net.minecraft.util.math.Direction.Axis.X),2);
                for(int x=-1;x<=4;x++) for(int z=-2;z<=2;z++) for(int y=-1;y<=5;y++) {
                    var p=remote.add(x,y,z);
                    saved.put(p,destination.getBlockState(p));
                    var state=y==-1?Blocks.STONE.getDefaultState():Blocks.AIR.getDefaultState();
                    if(z==0 && x>=0 && x<=3 && y>=0 && y<=4 && (x==0||x==3||y==0||y==4))
                        state=Blocks.OBSIDIAN.getDefaultState();
                    destination.setBlockState(p,state,18);
                }
                // Finish the obsidian frame before inserting the portal plane:
                // neighbour updates otherwise invalidate the partial portal.
                for(int x=1;x<=2;x++) for(int y=1;y<=3;y++)
                    destination.setBlockState(remote.add(x,y,0),Blocks.NETHER_PORTAL.getDefaultState()
                            .with(net.minecraft.state.property.Properties.HORIZONTAL_AXIS,net.minecraft.util.math.Direction.Axis.X),18);
                for(int x=1;x<=2;x++) for(int y=1;y<=3;y++)
                    context.assertTrue(destination.getBlockState(remote.add(x,y,0)).isOf(Blocks.NETHER_PORTAL),
                            "Nether fixture portal block did not survive creation");
                var ownerPos=net.minecraft.util.math.Vec3d.ofBottomCenter(base.add(1,1,0));
                owner.refreshPositionAndAngles(ownerPos.x,ownerPos.y,ownerPos.z,0,0);
                // The owner enters first; Borya is outside the frame and must walk to it.
                who.refreshPositionAndAngles(ownerPos.x+1,ownerPos.y-1,ownerPos.z+2.0,0,0);
                who.setOnGround(true);
                who.хозяин(owner.getUuid());
                net.donila.friend.skills.WorldSkills.под(owner.getUuid());
                try {
                    net.donila.friend.skills.OpenSkills.открыть("borya",net.donila.friend.skills.BoryaSkills.NETHER_TRAVEL);
                } finally { net.donila.friend.skills.WorldSkills.назад(); }
                who.bag().setStack(0,new ItemStack(Items.DIAMOND,3));
                who.flip("ходить за мной",true);
                context.assertTrue(source.spawnEntity(who),"companion spawn failed");
                var exit=net.minecraft.util.math.Vec3d.ofBottomCenter(remote.add(1,1,0));
                var step=remote.add(2,0,1);
                var heat=net.donila.friend.move.Heat.of(destination);
                context.assertTrue(NetherJourney.safe(destination,step,who.getWidth(),who.getHeight(),who,heat),
                        "destination fixture exit unsafe: loaded="+destination.isChunkLoaded(cx,cz)
                        +" heat="+heat.body(step)+" floor="+destination.getBlockState(step.down()));
                context.assertTrue(NetherJourney.portalLanding(destination,exit,who)!=null,"empty destination fixture portal missing: "
                        +destination.getBlockState(remote.add(1,1,0))+" floor="+destination.getBlockState(remote.add(1,0,0))
                        +" bodyEmpty="+destination.isSpaceEmpty(null,who.getBoundingBox().offset(exit.subtract(who.getPos())))
                        +" border="+destination.getWorldBorder().contains(remote));
                var target=new net.minecraft.world.TeleportTarget(destination,exit,
                        net.minecraft.util.math.Vec3d.ZERO,0,0,net.minecraft.world.TeleportTarget.NO_OP);
                // Test actual horizontal long-range capture without moving the
                // freshly spawned companion across asynchronously loaded entity sections.
                // The connected owner stands inside a second valid portal.
                for(int x=0;x<=3;x++)for(int y=0;y<=4;y++){
                    var p=farBase.add(x,y,0);
                    source.getChunk(p);
                    savedFar.put(p,source.getBlockState(p));
                    source.setBlockState(p,(x==0||x==3||y==0||y==4)
                        ?Blocks.OBSIDIAN.getDefaultState():Blocks.AIR.getDefaultState(),18);
                }
                for(int x=1;x<=2;x++)for(int y=1;y<=3;y++)
                    source.setBlockState(farBase.add(x,y,0),Blocks.NETHER_PORTAL.getDefaultState()
                        .with(net.minecraft.state.property.Properties.HORIZONTAL_AXIS,net.minecraft.util.math.Direction.Axis.X),18);
                var farOwner=net.minecraft.util.math.Vec3d.ofBottomCenter(far);
                owner.refreshPositionAndAngles(farOwner.x,farOwner.y,farOwner.z,0,0);
                double distance=who.squaredDistanceTo(owner);
                context.assertTrue(distance>32*32&&distance<=64*64
                                && source.getEntitiesByType(ModEntities.BORYA,b->b==who).contains(who),
                        "long-distance capture fixture must be indexed: distance="+distance);
                NetherJourney.capture(source,owner,far,target);
                context.assertTrue(who.другойМир().netherJourney().active(who),
                        "actual owner portal beyond 32 blocks was not captured");
                who.другойМир().netherJourney().clear();
                owner.refreshPositionAndAngles(ownerPos.x,ownerPos.y,ownerPos.z,0,0);
                // Now separately exercise the real walk, transfer and exit using
                // the near portal; neither probe teleports the test companion.
                NetherJourney.capture(source,owner,base.add(1,1,0),target);
                context.assertTrue(NetherJourney.frameContact(source,base.add(1,1,0),who)==null,
                        "delayed follower fixture must begin outside the portal");
                owner.teleportTo(target);
                context.assertTrue(owner.getWorld()==destination,"test owner did not change world");
                context.assertTrue(who.другойМир().netherJourney().pendingCrossing(who),"confirmed journey was lost");
                who.setFireTicks(20);
                context.assertTrue(who.другойМир().netherJourney().pendingCrossing(who),"temporary danger erased confirmed crossing");
                who.setFireTicks(0);
                context.assertFalse(who.tasks().find(Оффлайн.class).claims(who),"offline leisure displaced pending crossing");
                context.assertTrue(who.tasks().find(Follow.class).claims(who),"Follow did not claim remembered portal after owner left");
                context.assertTrue(who.switched("ходить за мной"),"explicit follow was reset");
                context.assertTrue(NetherJourney.portalLanding(destination,exit,who)!=null,
                        "second portal column must be available with player occupying first");
                // Observe actual Fabric dimension-change event, then let the server
                // finish entity registration and movement in real world ticks.
                var initial=new java.util.concurrent.atomic.AtomicReference<BoryaEntity>();
                var arrivalPosition=new java.util.concurrent.atomic.AtomicReference<BlockPos>();
                net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_ENTITY_CHANGE_WORLD.register(
                        (oldEntity,newEntity,from,to) -> {
                            if(from==source && to==destination && oldEntity.getUuid().equals(id)
                                    && newEntity instanceof BoryaEntity moved) {
                                initial.set(moved);
                                arrivalPosition.set(NetherJourney.frameContact(destination,remote.add(1,1,0),moved));
                            }
                        });
                owner.resetPortalCooldown();
                owner.refreshPositionAndAngles(remote.getX()+0.5,remote.getY(),remote.getZ()+2.5,0,0);
                context.runAtTick(170, () -> {
                    try {
                        BoryaEntity arrived=initial.get();
                        var entity=destination.getEntity(id);
                        context.assertTrue(arrived!=null,"Fabric never observed the actual companion dimension change");
                        context.assertTrue(id.equals(arrived.getUuid()) && who.isRemoved(),
                                "UUID or original removal lost: expected="+id+" arrived="+arrived.getUuid()+" removed="+who.isRemoved());
                        context.assertTrue(arrived.getWorld()==destination && arrived.isAlive() && !arrived.isRemoved(),
                                "arrived entity died or disappeared before exit");
                        context.assertTrue(entity==arrived,"actual companion not indexed in destination after real ticks: "+entity);
                        context.assertTrue(arrived.netherExpedition() && owner.getUuid().equals(arrived.хозяин()),
                                "dimension authorization or owner lost during actual transfer");
                        context.assertTrue(arrived.bag().getStack(0).isOf(Items.DIAMOND) && arrived.bag().getStack(0).getCount()==3,
                                "inventory lost during actual transfer");
                        context.assertTrue(arrivalPosition.get()!=null,"actual arrival was not inside the destination portal");
                        context.assertTrue(NetherJourney.frameContact(destination,remote.add(1,1,0),arrived)==null
                                        && !arrived.isInLava() && !arrived.isOnFire(),
                                "companion did not safely leave the destination portal");
                        context.complete();
                    } finally {
                        if(initial.get()!=null) initial.get().discard();
                        if(destination.getEntity(id) instanceof BoryaEntity companion) companion.discard();
                        who.discard();
                        source.getServer().getPlayerManager().remove(owner);
                        saved.forEach((p,state)->destination.setBlockState(p,state,18));
                        savedFar.forEach((p,state)->source.setBlockState(p,state,18));
                        if(added) destination.setChunkForced(cx,cz,false);
                        if(addedFar) source.setChunkForced(farCx,farCz,false);
                    }
                });
                scheduled=true;
            } finally {
                if(!scheduled) {
                    if(destination.getEntity(id) instanceof BoryaEntity companion) companion.discard();
                    who.discard();
                    source.getServer().getPlayerManager().remove(owner);
                    saved.forEach((p,state)->destination.setBlockState(p,state,18));
                        savedFar.forEach((p,state)->source.setBlockState(p,state,18));
                    if(added) destination.setChunkForced(cx,cz,false);
                    if(addedFar) source.setChunkForced(farCx,farCz,false);
                }
            }
        });
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "offlineCompanion")
    public void offlineOwnerUnloadsAndRestoresSameCompanionInSharedChunk(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var server=world.getServer();
        var owner=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var other=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var old=companion(context,2,2);
        var live=companion(context,3,3);
        old.хозяин(owner.getUuid());live.хозяин(other.getUuid());
        context.assertTrue(world.spawnEntity(old)&&world.spawnEntity(live),"fixture spawn failed");
        net.donila.friend.entity.Появление.закрепить(old,owner);
        old.bag().setStack(0,new ItemStack(Items.DIAMOND,3));
        UUID id=old.getUuid();
        var position=old.getPos();
        net.donila.friend.entity.OwnLoading.suspendOwned(server,owner.getUuid());
        context.assertTrue(world.getEntity(id)==null&&world.getEntity(live.getUuid())==live,"offline entity remained or other owner affected");
        context.assertTrue(net.donila.friend.entity.Появление.missingForEgg(owner)==null,"offline companion replaceable");
        var memory=net.donila.friend.entity.OwnLoading.of(world).writeNbt(new NbtCompound(),world.getRegistryManager());
        var reloaded=net.donila.friend.entity.OwnLoading.load(memory,world.getRegistryManager()).writeNbt(new NbtCompound(),world.getRegistryManager());
        context.assertTrue(reloaded.getCompound("OfflineCompanionsV1").contains(id.toString()),"offline snapshot lost on reload");
        context.runAtTick(10,()->{
            context.assertTrue(world.getEntity(id)==null,"offline companion woke spontaneously");
            net.donila.friend.entity.OwnLoading.resumeOwned(server,owner.getUuid());
        });
        context.runAtTick(20,()->{
            try {
                context.assertTrue(world.getEntity(id) instanceof BoryaEntity,"offline companion did not restore");
                var restored=(BoryaEntity)world.getEntity(id);
                context.assertTrue(owner.getUuid().equals(restored.хозяин())&&restored.getPos().squaredDistanceTo(position)<4,
                        "restored companion identity or location changed");
                context.assertTrue(restored.bag().getStack(0).isOf(Items.DIAMOND)&&restored.bag().getStack(0).getCount()==3,"offline inventory lost");
                context.assertTrue(world.getEntity(live.getUuid())==live,"other companion affected");
                context.complete();
            } finally {
                if(world.getEntity(id) instanceof BoryaEntity restored)restored.discard();
                live.discard();
                server.getPlayerManager().remove(other);
                server.getPlayerManager().remove(owner);
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "playerStoredCompanion")
    public void playerStoredCompanionCannotBeReplacedAndRestoresSameUuid(TestContext context) {
        floor(context);
        var world=context.getWorld();
        var owner=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var old=companion(context,2,2);
        old.хозяин(owner.getUuid());
        context.assertTrue(world.spawnEntity(old),"fixture spawn failed");
        net.donila.friend.entity.Появление.закрепить(old,owner);
        old.bag().setStack(0,new ItemStack(Items.DIAMOND,3));
        UUID id=old.getUuid();
        NbtCompound saved=old.writeNbt(new NbtCompound());
        // Carry On 1.21.1 serializes an entity, then removes with this reason.
        old.remove(net.minecraft.entity.Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        context.runAtTick(20,()->{
            BoryaEntity restored=null;
            try {
                context.assertTrue(world.getEntity(id)==null,"stored entity still loaded");
                context.assertTrue(net.donila.friend.entity.Появление.storedWithPlayer(owner),"player storage reservation lost");
                context.assertTrue(net.donila.friend.entity.Появление.ужеЕсть(owner),"association lost");
                context.assertTrue(net.donila.friend.entity.Появление.missingForEgg(owner)==null,"carried companion incorrectly replaceable");
                context.assertFalse(net.donila.friend.entity.Появление.promptEggRecovery(owner),"recovery prompt for carried companion");
                context.assertFalse(net.donila.friend.entity.Появление.forgetMissing(world.getServer(),id),"carried UUID could be unlinked");
                var memory=net.donila.friend.entity.OwnLoading.of(world).writeNbt(new NbtCompound(),world.getRegistryManager());
                context.assertTrue(memory.getCompound("StoredWithPlayerV1").getBoolean(id.toString()),"carry reservation not persisted");
                var reloaded=net.donila.friend.entity.OwnLoading.load(memory,world.getRegistryManager()).writeNbt(new NbtCompound(),world.getRegistryManager());
                context.assertTrue(reloaded.getCompound("StoredWithPlayerV1").getBoolean(id.toString()),"carry reservation lost on NBT reload");
                restored=ModEntities.BORYA.create(world);
                context.assertTrue(restored!=null,"could not recreate stored entity");
                restored.readNbt(saved);
                context.assertTrue(id.equals(restored.getUuid()) && owner.getUuid().equals(restored.хозяин()),"stored identity changed");
                context.assertTrue(world.spawnEntity(restored),"putting down companion failed");
                context.assertTrue(restored.bag().getStack(0).isOf(Items.DIAMOND) && restored.bag().getStack(0).getCount()==3,"carried inventory lost");
                context.assertFalse(net.donila.friend.entity.Появление.storedWithPlayer(owner),"carry reservation survived placement");
                context.assertTrue(net.donila.friend.okno.ОкноБориСервер.чей(owner)==restored,"owner window did not reacquire restored companion");
                context.assertTrue(net.donila.friend.entity.Появление.missingForEgg(owner)==null,"placed companion replaceable");
                context.complete();
            } finally {
                if(restored!=null)restored.discard();
                world.getServer().getPlayerManager().remove(owner);
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditMissingCompanionRecovery")
    public void missingCompanionEggRecoveryRequiresConsentAndKeepsOtherOwner(TestContext context){
        floor(context);
        var world=context.getWorld();
        var owner=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var other=net.donila.friend.test.ConnectedTestPlayer.createWithGameMode(context);
        var lost=companion(context,2,2);
        var live=companion(context,3,3);
        lost.хозяин(owner.getUuid());live.хозяин(other.getUuid());
        context.assertTrue(world.spawnEntity(lost)&&world.spawnEntity(live),"fixture spawn failed");
        var old=lost.getUuid();
        context.assertTrue(net.donila.friend.entity.Появление.missingForEgg(owner)==null,"live companion replaceable");
        lost.remove(net.minecraft.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
        // Model the stale owner/location records left after the entity NBT was removed.
        context.runAtTick(20,()->{
            BoryaEntity replacement=null;
            try{
                context.assertTrue(world.getEntity(old)==null,"fixture still live");
                context.assertTrue(old.equals(net.donila.friend.entity.Появление.missingForEgg(owner)),"read entity chunk not recognized as missing");
                owner.setSneaking(false);
                context.assertTrue(net.donila.friend.entity.Появление.recoverWithEgg(owner)==null,"replacement without consent");
                owner.setSneaking(true);
                context.assertTrue(net.donila.friend.entity.Появление.recoverWithEgg(owner)==null,"first sneak click replaced without warning");
                context.assertTrue(net.donila.friend.entity.Появление.promptEggRecovery(owner),"could not issue recovery warning");
                context.assertTrue(net.donila.friend.entity.Появление.missingForEgg(other)==null,"other owner replaceable");
                replacement=net.donila.friend.entity.Появление.recoverWithEgg(owner);
                context.assertTrue(replacement!=null && owner.getUuid().equals(replacement.хозяин()),"replacement failed");
                context.assertTrue(net.donila.friend.entity.Появление.recoveryStatus(world.getServer(),old).isEmpty(),"old record survived");
                context.assertTrue(net.donila.friend.entity.Появление.ужеЕсть(owner)&&net.donila.friend.entity.Появление.recoverWithEgg(owner)==null,"duplicate allowed");
                context.assertTrue(live.isAlive()&&other.getUuid().equals(live.хозяин()),"other owner affected");
                context.complete();
            }finally{
                if(replacement!=null)replacement.discard();
                live.discard();
                world.getServer().getPlayerManager().remove(other);
                world.getServer().getPlayerManager().remove(owner);
            }
        });
    }
}
