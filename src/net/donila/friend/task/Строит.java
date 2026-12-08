package net.donila.friend.task;

import java.util.List;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.build.Чертёж;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.Inventory;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.donila.friend.build.СтройкаКоманда;
import net.donila.friend.net.BoryaAccess;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Боря строит фарму, дом или торговую зону из ресурсов, принесённых в сундук. */
public final class Строит implements Task {
    private long идтиДо = -1L;
    private long спросилВ = -4611686018427387904L;
    private long искалВ = -4611686018427387904L;
    private int trip = -1;
    private long следующая = -1L;
    private long проверкаВ = -1L;
    private BlockPos routeTarget;
    private int pauseUntil;
    private Проект active;

    @Override
    public String name() {
        return "строит";
    }

    @Override
    public int rank() {
        // Выше Follow (10) и Поесть (11): иначе «иди за мной» и голод
        // перебивали /строй, и Боря начинал строить только после того, как
        // игрок подходил и бросал ему блоки. Голод ниже 2 всё равно
        // останавливает стройку через done().
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world = who.getWorld();
        Проект project = who.стройки().первый();
        return world instanceof ServerWorld server && eligible(who, server, project)
            && who.age - pauseUntil >= 0 && !who.isSleeping() && !who.вОбмороке() && !who.ordered() && !Weather.rainInArea(who)
            && Поесть.сытость(who) >= 2.0;
    }

    private static boolean eligible(BoryaEntity who, ServerWorld world, Проект project) {
        if (!BuildSkills.buildings(who) || project == null || project.хозяин() == null || !project.хозяин().equals(who.хозяин())
                || !project.inDimension(world.getRegistryKey().getValue().toString())) return false;
        var player = world.getServer().getPlayerManager().getPlayer(project.хозяин());
        return player != null && player.isAlive() && !player.isSpectator() && player.getWorld() == world;
    }

    private void pause(BoryaEntity who) {
        pauseUntil = who.age + 100;
        stopOwned(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.active = who.стройки().первый();
        this.следующая = -1L;
        who.строить(true);
        // Пока строим — не прокапываем поставленные блоки. Иначе Боря
        // прокладывал дорогу сквозь собственные брёвна и стены (issue #5).
        who.копатьЗаБлоками(true);
        this.trip = -1;
        this.идтиДо = -1L;
        this.проверкаВ = -1L;
        this.routeTarget = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.active = null;
        who.строить(false);
        who.копатьЗаБлоками(false);
        stopOwned(who);
        this.trip = -1;
        this.проверкаВ = -1L;
        this.routeTarget = null;
    }

    private void stopOwned(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip && !who.ordered() && !who.fleeing() && !who.выбирается()) who.stop();
    }

    @Override
    public boolean done(BoryaEntity who) {
        // Совсем голодный Боря бросает стройку и идёт есть; при сытости 3
        // и выше стройка важнее, как и просили в issue #5.
        return !(who.getWorld() instanceof ServerWorld world) || active != who.стройки().первый()
                || Weather.rainInArea(who) || !eligible(who, world, active) || who.age - pauseUntil < 0 || Поесть.сытость(who) < 2.0;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (Weather.rainInArea(who)) return;
        ServerWorld мир = (ServerWorld)who.getWorld();
        Проект проект = who.стройки().первый();
        if (проект != active || !eligible(who, мир, проект)) return;
        if (!проект.hasAuthorizedStorage()) {
            failProject(who, мир, проект, "Выбери склад заново: посмотри на сундук и повтори /строй.");
            return;
        }
        if (!BehaviorMining.canChange(мир, проект.место())) {
            unavailable(who, мир, проект);
            return;
        }
        Чертёж чертёж = Чертёж.of(проект.вид());
        List<Чертёж.Элемент> элементы = чертёж.элементы();
        long сейчас = мир.getTime();
        if (проект.шаг() >= элементы.size()) {
            // Перед «готово» проверяем, что стройка цела. Боря мог утоптать
            // грядку или сломать своё бревно, пока ходил вокруг: тогда шаг
            // откатывается на первый испорченный блок и он его возвращает.
            if (сейчас < this.проверкаВ) {
                return;
            }
            this.проверкаВ = сейчас + 20L;
            verifyCompletion(who, мир, проект);
            return;
        }
        Чертёж.Элемент э = элементы.get(проект.шаг());
        BlockPos где = проект.место().add(э.смещение());
        if (!permissionForElement(мир, проект, где, э)) { unavailable(who, мир, проект); return; }
        if (matchesAt(мир, где, э.состояние())) {
            проект.шаг(проект.шаг() + 1);
            return;
        }
        // Fetch materials before walking to the target, so two routes do not compete.
        if (э.ресурс() != null && !materialReady(who, мир, проект, э.ресурс())) return;
        if (!approach(who, мир, проект, где, 20.25)) return;
        if (сейчас < this.следующая) return;
        this.следующая = сейчас + BuildSkills.placementTicks(who);
        if (!placeElement(мир, где, э, who.bag())) {
            if (!проект.retryRoute()) failProject(who, мир, проект, "Боря не смог безопасно установить блок постройки.");
            else pause(who);
            return;
        }
        who.swingHand(Hand.MAIN_HAND);
        мир.playSound(null, где, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 0.3f, 0.9f);
        Placed.of(мир).отметить(где);
        if (э.состояние().getBlock() instanceof DoorBlock) {
            Placed.of(мир).отметить(э.состояние().get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? где.up() : где.down());
        }
        проект.шаг(проект.шаг() + 1);
    }

    private static boolean permissionForElement(ServerWorld world, Проект project, BlockPos pos, Чертёж.Элемент element) {
        if (!BoryaAccess.canPlace(world, project.хозяин(), pos)) return false;
        BlockState state = element.состояние();
        return !(state.getBlock() instanceof DoorBlock) || BoryaAccess.canPlace(world, project.хозяин(),
                state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down());
    }

    private static boolean matches(BlockState actual, BlockState expected) {
        if (actual.getBlock() != expected.getBlock()) return false;
        if (expected.getBlock() instanceof DoorBlock) {
            return actual.get(DoorBlock.HALF) == expected.get(DoorBlock.HALF)
                    && actual.get(DoorBlock.FACING) == expected.get(DoorBlock.FACING);
        }
        if (expected.getBlock() instanceof net.minecraft.block.WallTorchBlock) {
            return actual.get(net.minecraft.block.WallTorchBlock.FACING) == expected.get(net.minecraft.block.WallTorchBlock.FACING);
        }
        return !expected.isOf(Blocks.WATER) || actual.getFluidState().isStill();
    }

    private static boolean matchesAt(ServerWorld world, BlockPos pos, BlockState expected) {
        if (!BehaviorMining.canChange(world, pos) || !matches(world.getBlockState(pos), expected)) return false;
        if (!(expected.getBlock() instanceof DoorBlock)) return true;
        boolean lower = expected.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        BlockPos other = lower ? pos.up() : pos.down();
        return BehaviorMining.canChange(world, other) && matches(world.getBlockState(other),
                expected.with(DoorBlock.HALF, lower ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER));
    }

    private void unavailable(BoryaEntity who, ServerWorld world, Проект project) {
        if (!project.retryUnavailable()) failProject(who, world, project, "Боря остановил стройку: участок или склад недоступен. Материалы остались в мешке.");
        else pause(who);
    }

    private void failProject(BoryaEntity who, ServerWorld world, Проект project, String message) {
        stopOwned(who);
        who.стройки().убрать(project);
        var player = world.getServer().getPlayerManager().getPlayer(project.хозяин());
        if (player != null) player.sendMessage(net.minecraft.text.Text.literal(net.donila.friend.talk.Язык.т(message)), false);
    }

    private boolean approach(BoryaEntity who, ServerWorld world, Проект project, BlockPos target, double reachSquared) {
        if (who.squaredDistanceTo(Vec3d.ofCenter(target)) <= reachSquared) {
            stopOwned(who);
            trip = -1;
            routeTarget = null;
            return true;
        }
        long now = world.getTime();
        if (!target.equals(routeTarget)) {
            stopOwned(who);
            routeTarget = target.toImmutable();
            trip = -1;
            идтиДо = -1;
        }
        if (trip >= 0 && who.trip() == trip && now < идтиДо) return false;
        if (trip < 0 && now < идтиДо) return false;
        if (trip >= 0 && !project.retryRoute()) {
            failProject(who, world, project, "Боря не смог добраться до постройки или материалов.");
            return false;
        }
        stopOwned(who);
        boolean accepted = who.WalkTo(target);
        trip = accepted ? who.trip() : -1;
        идтиДо = now + (accepted ? 600L : 20L);
        if (!accepted && !project.retryRoute()) {
            failProject(who, world, project, "Боря не смог добраться до постройки или материалов.");
        }
        return false;
    }

    private boolean materialReady(BoryaEntity who, ServerWorld world, Проект project, Item item) {
        if (materialSlot(who.bag(), item) >= 0) return true;
        BlockPos pos = project.сундук();
        Inventory source = project.storage(world);
        if (source == null) { unavailable(who, world, project); return false; }
        if (materialSlot(source, item) >= 0) {
            if (!approach(who, world, project, pos, 16.0)) return false;
            // Revalidate both halves and permissions at the moment of transfer.
            source = project.storage(world);
            if (source == null) { unavailable(who, world, project); return false; }
            net.donila.friend.box.Box.move(source, who.bag(), stack -> stack.isOf(item), 16);
            if (materialSlot(who.bag(), item) >= 0) return true;
            pause(who);
            return false;
        }
        // Home stores are permitted even at tier three. Never read arbitrary chests.
        for (BlockPos home : ДеревянныеВещи.сундукиДома(who, world)) {
            if (home.equals(pos)) continue;
            Inventory stock = net.donila.friend.box.Box.autonomousAt(who, world, home);
            if (materialSlot(stock, item) < 0) continue;
            if (!approach(who, world, project, home, 16.0)) return false;
            stock = net.donila.friend.box.Box.autonomousAt(who, world, home);
            if (stock != null) net.donila.friend.box.Box.move(stock, who.bag(), stack -> stack.isOf(item), 16);
            if (materialSlot(who.bag(), item) >= 0) return true;
            pause(who);
            return false;
        }
        if (BuildSkills.procurement(who) && world.getTime() - искалВ >= 20L) {
            искалВ = world.getTime();
            if (добыть(who, world, project, item)) return true;
        }
        if (world.getTime() - спросилВ > 600L) {
            спросилВ = world.getTime();
            Remark.сказать(who, Lines.СТРОЙ_ДАЙ, null);
            var owner = world.getServer().getPlayerManager().getPlayer(project.хозяин());
            if (owner != null) owner.sendMessage(net.minecraft.text.Text.literal(
                    net.donila.friend.talk.Язык.т("Боре не хватает материала: "))
                    .append(new ItemStack(item).getName()), false);
        }
        pause(who);
        return false;
    }

    private static int materialSlot(Inventory source, Item item) {
        if (source == null || item == null) return -1;
        for (int i = 0; i < source.size(); i++) {
            ItemStack stack = source.getStack(i);
            if (!stack.isOf(item)) continue;
            // A vanilla water bucket is unstackable; do not destroy a modded stack
            // or put an empty bucket into a slot that cannot accept it.
            if (item == Items.WATER_BUCKET && (stack.getCount() != 1
                    || !source.isValid(i, new ItemStack(Items.BUCKET)))) continue;
            return i;
        }
        return -1;
    }

    private static boolean replaceable(ServerWorld world, BlockPos pos, BlockState before, boolean floor) {
        return !before.hasBlockEntity() && (!Placed.of(world).есть(pos) || before.isAir())
                && (before.isReplaceable() || floor && СтройкаКоманда.природное(before));
    }

    private static void restoreMaterial(ServerWorld world, BlockPos pos, Inventory source, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack left = net.donila.friend.box.Box.insert(source, stack);
        if (!left.isEmpty() && !net.donila.friend.drop.DeathReturns.spawn(world, pos, left, null))
            net.donila.friend.drop.DeathReturns.of(world).retain(pos, left, null);
    }

    /** Called only after the explicit order's permission and reach checks. */
    static boolean placeElement(ServerWorld world, BlockPos pos, Чертёж.Элемент element, Inventory source) {
        if (!BehaviorMining.canChange(world, pos)) return false;
        BlockState before = world.getBlockState(pos);
        BlockState expected = element.состояние();
        if (matchesAt(world, pos, expected)) return true;
        boolean door = expected.getBlock() instanceof DoorBlock;
        if (door && expected.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) return false;
        boolean lowerAlready = door && matches(before, expected);
        if (!lowerAlready && !replaceable(world, pos, before, element.y() == 0)) return false;
        if (!expected.canPlaceAt(world, pos)) return false;
        BlockPos upper = pos.up();
        BlockState upperBefore = null;
        BlockState upperExpected = null;
        if (door) {
            if (!BehaviorMining.canChange(world, upper)) return false;
            upperBefore = world.getBlockState(upper);
            upperExpected = expected.with(DoorBlock.HALF, DoubleBlockHalf.UPPER);
            if (!matches(upperBefore, upperExpected) && !replaceable(world, upper, upperBefore, false)) return false;
        }
        int slot = lowerAlready ? -1 : materialSlot(source, element.ресурс());
        if (!lowerAlready && element.ресурс() != null && slot < 0) return false;
        ItemStack reserved = ItemStack.EMPTY;
        if (slot >= 0) {
            ItemStack exact = source.getStack(slot).copyWithCount(1);
            reserved = source.removeStack(slot, 1);
            if (reserved.getCount() != 1 || !ItemStack.areItemsAndComponentsEqual(reserved, exact)) {
                restoreMaterial(world, pos, source, reserved);
                return false;
            }
            source.markDirty();
        }
        boolean success = false;
        try {
            if (door) {
                // Place both halves without intermediate neighbor-state updates.
                if (!lowerAlready && !world.setBlockState(pos, expected, 18)) return false;
                if (!matches(world.getBlockState(upper), upperExpected)
                        && !world.setBlockState(upper, upperExpected, 18)) return false;
                world.updateNeighbors(pos, expected.getBlock());
                world.updateNeighbors(upper, expected.getBlock());
            } else if (!world.setBlockState(pos, expected, 3)) {
                return false;
            }
            success = matchesAt(world, pos, expected);
            if (success && element.ресурс() == Items.WATER_BUCKET) restoreMaterial(world, pos, source, new ItemStack(Items.BUCKET));
            return success;
        } finally {
            if (!success) {
                // Roll back only our own changed states, never an unrelated replacement.
                if (door && !upperBefore.equals(world.getBlockState(upper))
                        && matches(world.getBlockState(upper), upperExpected)) world.setBlockState(upper, upperBefore, 18);
                if (!before.equals(world.getBlockState(pos)) && matches(world.getBlockState(pos), expected)) {
                    world.setBlockState(pos, before, door ? 18 : 3);
                }
                restoreMaterial(world, pos, source, reserved);
            }
        }
    }

    /** First missing or unverifiable block; unloaded is not completed. */
    static int первыйСломанный(ServerWorld мир, Проект проект, List<Чертёж.Элемент> элементы) {
        for (int i = 0; i < элементы.size(); ++i) {
            Чертёж.Элемент э = элементы.get(i);
            BlockPos где = проект.место().add(э.смещение());
            if (!matchesAt(мир, где, э.состояние())) {
                return i;
            }
        }
        return -1;
    }

    /** Shared final acceptance path: only a complete, queued project can earn the reward.
     * Failure removes the order without marking it as complete. */
    void verifyCompletion(BoryaEntity who, ServerWorld world, Проект project) {
        if (!BuildSkills.buildings(who) || who.getWorld() != world || project == null || project.готов()
                || who.стройки().первый() != project || !java.util.Objects.equals(who.хозяин(), project.хозяин())
                || !project.inDimension(world.getRegistryKey().getValue().toString())) return;
        List<Чертёж.Элемент> elements = Чертёж.of(project.вид()).элементы();
        if (project.шаг() < elements.size()) return;
        int broken = первыйСломанный(world, project, elements);
        if (broken < 0) {
            готово(who, world, project);
        } else if (!BehaviorMining.canChange(world, project.место().add(elements.get(broken).смещение()))) {
            unavailable(who, world, project);
        } else if (project.tryRepair()) {
            project.шаг(broken);
        } else {
            failProject(who, world, project, "Боря не смог восстановить повреждённую постройку.");
        }
    }

    private void готово(BoryaEntity who, ServerWorld мир, Проект проект) {
        проект.готов(true);
        if (проект.вид() == Чертёж.Вид.ТОРГ && BuildSkills.есть("diamond_block")) {
            net.minecraft.entity.passive.VillagerEntity житель = net.minecraft.entity.EntityType.VILLAGER.create(мир);
            if (житель != null) {
                житель.setPosition(Vec3d.ofCenter(проект.место().up()));
                мир.spawnEntity(житель);
            }
        }
        who.стройки().убрать(проект);
        BranchPoints.заработать(who, BuildSkills.ВЕТКА, 1);
        Remark.сказать(who, Lines.СТРОЙ_ГОТОВО, null);
        stopOwned(who);
        this.trip = -1;
        this.проверкаВ = -1L;
        this.routeTarget = null;
    }

    private boolean добыть(BoryaEntity who, ServerWorld мир, Проект проект, Item item) {
        var returns = who.снаряжение().returns();
        if (!returns.hasRoom()) return false;
        if (item == Items.OAK_PLANKS && Строит.счёт(who.bag(), Items.OAK_LOG) > 0) {
            ItemStack output = ДеревянныеВещи.доскиИз(мир, new ItemStack(Items.OAK_LOG));
            if (!output.isOf(Items.OAK_PLANKS) || !Строит.потратить(who.bag(), Items.OAK_LOG, 1)) return false;
            returns.storeProduced(who, output);
            return Строит.счёт(who.bag(), item) > 0;
        }
        Block блок = Строит.блокДля(item);
        if (блок != null) {
            BlockPos центр = who.getBlockPos();
            Placed отметки = Placed.of(мир);
            for (BlockPos candidate : BlockPos.iterateOutwards(центр, 4, 4, 4)) {
                if (who.squaredDistanceTo(Vec3d.ofCenter(candidate)) > 20.25
                        || !BehaviorMining.canChange(мир, candidate)
                        || мир.getBlockState(candidate).getBlock() != блок || отметки.есть(candidate)
                        || !net.donila.friend.net.BoryaAccess.canModify(мир, проект.хозяин(), candidate)) continue;
                BlockPos где = candidate.toImmutable();
                BlockState state = мир.getBlockState(где);
                who.инструментДля(state);
                if (!OrderHarvest.harvest(who, мир, проект.хозяин(), где, state, null)) continue;
                who.swingHand(Hand.MAIN_HAND);
                return Строит.счёт(who.bag(), item) > 0;
            }
        }
        return false;
    }

    private static Block блокДля(Item item) {
        if (item == Items.DIRT) return Blocks.DIRT;
        if (item == Items.COBBLESTONE) return Blocks.COBBLESTONE;
        if (item == Items.OAK_LOG) return Blocks.OAK_LOG;
        if (item == Items.WHEAT_SEEDS) return Blocks.SHORT_GRASS;
        return null;
    }

    private static int счёт(Inventory инв, Item item) {
        return net.donila.friend.box.Box.count(инв, с -> с.getItem() == item);
    }

    private static boolean потратить(Inventory inventory, Item item, int count) {
        if (count != 1) return false;
        int slot = materialSlot(inventory, item);
        if (slot < 0 || item == Items.WATER_BUCKET) return false;
        inventory.removeStack(slot, 1);
        inventory.markDirty();
        return true;
    }
}
