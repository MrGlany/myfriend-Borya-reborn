package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Restore confirmed trampling and visually recognized holes in existing planting grids. */
public final class GardenRepair implements Task, Мастерит {
    private static final int MAX_BEDS = 64;
    private static final int RETRY = 200;
    private static final int LOCAL_REPAIR_RANK = 16;
    private static final int MAX_ATTEMPT_TICKS = 900;
    private static final double LOCAL_REPAIR_DISTANCE_SQ = 144;
    private int started;
    private boolean localRepair;
    private int wantedCount = 1;
    private static final ДеревянныеВещи.Вещь HOE = ДеревянныеВещи.Вещь.МОТЫГА;
    private record Bed(Block crop, boolean inferred) {}
    private static final int GRID_SCAN_INTERVAL = 40, GRID_RADIUS = 5;
    private long nextGridScan;
    private final LinkedHashMap<BlockPos, Bed> beds = new LinkedHashMap<>();
    private final FarmApproach approach = new FarmApproach();
    private final ДоСундука chest = new ДоСундука();
    private final Set<BlockPos> triedChests = new HashSet<>();
    private ServerWorld world;
    private BlockPos landing;
    private Bed before;
    private BlockPos target;
    private BlockPos temporaryTable;
    private Мастерская workshop;
    private Predicate<ItemStack> wanted;
    private boolean visiting;
    private boolean finished;
    private long nextTry;
    private long nextRequest;
    private final NearbyDropPickup seeds = new NearbyDropPickup(item -> target != null
            && beds.get(target) != null && beds.get(target).crop() != null
            && Земледелие.культура(item.getStack()) == beds.get(target).crop()
            && item.getBlockPos().getSquaredDistance(target) <= 16);

    private void prepare(ServerWorld current) {
        if (world == current) return;
        world = current;
        beds.clear();
        landing = null;
        before = null;
        nextTry = 0;
        nextRequest = 0;
        nextGridScan = 0;
    }

    public void beforeLanding(ServerWorld current, BlockPos pos) {
        beforeLanding(current, pos, null);
    }

    public void beforeLanding(ServerWorld current, BlockPos pos, Block recentlyHarvested) {
        prepare(current);
        landing = null;
        before = null;
        if (!(current.getBlockState(pos).getBlock() instanceof FarmlandBlock)) return;
        Block crop = current.getBlockState(pos.up()).getBlock();
        landing = pos.toImmutable();
        // A second fall on the same bed must not forget the original crop.
        Bed pending = beds.get(pos);
        before = new Bed(crop instanceof CropBlock ? crop : pending != null && pending.crop() != null
                ? pending.crop() : recentlyHarvested, false);
    }

    public void afterLanding(ServerWorld current, BlockPos pos) {
        if (world == current && pos.equals(landing) && before != null && current.getBlockState(pos).isOf(Blocks.DIRT)) {
            beds.put(pos.toImmutable(), before);
            McFriend.LOGGER.info("Боря: запомнил затоптанную грядку {}", pos.toShortString());
            while (beds.size() > MAX_BEDS) beds.remove(beds.keySet().iterator().next());
        }
        landing = null;
        before = null;
    }

    /** Independent short-range inspection, even during the normal harvest rest.
     * Enqueue only the nearest visible hole per pass to keep work bounded. */
    void inspectGrid(ServerWorld current, BoryaEntity who) {
        if (current.getTime()<nextGridScan || who.ordered() || who.вПутиДомой()
                || who.isTouchingWater()
                || who.свойРядом(12)==null && !(who.дружит() && who.уДома())) return;
        nextGridScan=current.getTime()+GRID_SCAN_INTERVAL;
        if (beds.size()>=MAX_BEDS) return;
        var center=who.getBlockPos();
        var eye=who.getEyePos();
        BlockPos best=null;
        Block crop=null;
        double nearest=36;
        for (BlockPos pos:BlockPos.iterate(center.add(-GRID_RADIUS,-2,-GRID_RADIUS),
                center.add(GRID_RADIUS,0,GRID_RADIUS))) {
            if (beds.containsKey(pos) || !GardenLayout.gap(current,pos)) continue;
            Vec3d point=Vec3d.ofCenter(pos).add(0,0.55,0);
            double distance=eye.squaredDistanceTo(point);
            if (distance>=nearest || !Sights.видноТочку(who,eye,point)
                    || !WorldAccess.autonomous(who,current,pos,WorldAccess.Action.PLACE)
                    || !WorldAccess.autonomous(who,current,pos.up(),WorldAccess.Action.PLACE)) continue;
            Block type=GardenLayout.crop(current,who,pos,
                    who.tasks().find(Земледелие.class).recentlyHarvestedCrop(current,pos));
            if (type==null) continue;
            best=pos.toImmutable();crop=type;nearest=distance;
        }
        if (best!=null) {
            beds.put(best,new Bed(crop,true));
            McFriend.LOGGER.info("Боря: заметил пропуск в грядках {}",best.toShortString());
        }
    }

    boolean pending(ServerWorld current, BlockPos pos) {
        return world == current && beds.containsKey(pos);
    }

    @Override public String name() { return "восстанавливает грядки"; }
    @Override public int rank() { return 3; }
    private static boolean safeToDelaySleep(BoryaEntity who) {
        return !who.isSleeping() && !who.вОбмороке() && !net.donila.friend.meter.Tiredness.безСил(who)
                && who.meters().value(net.donila.friend.meter.Meters.СЫТОСТЬ) >= 2.0 && !Weather.rainInArea(who);
    }
    @Override public int rank(BoryaEntity who) {
        if (who.свояШахта().вПоходе() || world == null || who.getWorld() != world || beds.isEmpty() || world.getTime() < nextTry
                || !safeToDelaySleep(who)) return rank();
        if (who.tasks().current() == this && localRepair) return LOCAL_REPAIR_RANK;
        return beds.keySet().stream().anyMatch(pos -> who.squaredDistanceTo(Vec3d.ofCenter(pos)) <= LOCAL_REPAIR_DISTANCE_SQ)
                ? LOCAL_REPAIR_RANK : rank();
    }
    @Override public ItemStack мастерит() { return workshop == null ? ItemStack.EMPTY : workshop.мастерит(); }
    @Override public String doing() {
        if (visiting) return "ищет нужное в домашнем сундуке";
        if (workshop != null) return "делает мотыгу";
        return "чинит затоптанную пашню";
    }

    @Override public boolean claims(BoryaEntity who) {
        // Preserve the explicit build's stock search cursor and route. A
        // remembered bed is still pending and may be repaired after the order.
        if(who.свояШахта().вПоходе() || who.tasks().current() instanceof Строит || who.tasks().current() instanceof Поесть
                || who.tasks().current() instanceof КБлоку)return false;
        if (!(who.getWorld() instanceof ServerWorld current) || who.isSleeping() || who.вОбмороке() || Weather.rainInArea(who)) return false;
        prepare(current);
        if (current.getTime() < nextTry || who.вПутиДомой() || who.ordered()) return false;
        inspectGrid(current,who);
        beds.entrySet().removeIf(entry -> current.isChunkLoaded(entry.getKey().getX() >> 4, entry.getKey().getZ() >> 4) && resolved(current, entry.getKey(), entry.getValue()));
        return beds.keySet().stream().anyMatch(pos -> current.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                && who.squaredDistanceTo(Vec3d.ofCenter(pos)) <= 4096);
    }

    static boolean needsTilling(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS_BLOCK;
    }

    private static boolean resolved(ServerWorld world, BlockPos pos, Bed bed) {
        Block block = world.getBlockState(pos).getBlock();
        if (bed.inferred() && needsTilling(block) && !GardenLayout.gap(world,pos)) return true;
        if (!needsTilling(block) && !(block instanceof FarmlandBlock)) return true;
        if (!world.getBlockState(pos.up()).isAir()) {
            // Vanilla may still be removing the old crop after the dirt conversion.
            return !needsTilling(block) || world.getBlockState(pos.up()).getBlock() != bed.crop();
        }
        return block instanceof FarmlandBlock && bed.crop() == null;
    }

    @Override public void begin(BoryaEntity who) {
        target = beds.keySet().stream().filter(pos -> world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                && who.squaredDistanceTo(Vec3d.ofCenter(pos)) <= 4096)
                .min(java.util.Comparator.comparingDouble(pos -> who.squaredDistanceTo(Vec3d.ofCenter(pos)))).orElse(null);
        finished = target == null;
        started = who.age;
        localRepair = target != null && who.squaredDistanceTo(Vec3d.ofCenter(target)) <= LOCAL_REPAIR_DISTANCE_SQ;
        triedChests.clear();
        approach.begin(who);
    }

    private static boolean usableHoe(ItemStack stack) { return ДеревянныеВещи.годна(HOE, stack); }

    private static int slot(BoryaEntity who, Predicate<ItemStack> predicate) {
        for (int i = 0; i < who.bag().size(); i++) if (predicate.test(who.bag().getStack(i))) return i;
        return -1;
    }

    @Override public void tick(BoryaEntity who) {
        if (Weather.rainInArea(who)) return;
        if (world != null && who.getWorld() == world && who.age - started >= MAX_ATTEMPT_TICKS) { retry(); return; }
        if (finished || who.getWorld() != world || target == null || !world.isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) { finished = true; return; }
        Bed bed = beds.get(target);
        if (bed == null || resolved(world, target, bed)) { beds.remove(target); finished = true; return; }
        if (visiting) {
            int[] collected = {0};
            var result = chest.тик(world, who, inv -> {
                for (int i = 0; i < inv.size() && collected[0] < wantedCount; i++) {
                    ItemStack stack = inv.getStack(i);
                    while (!stack.isEmpty() && wanted.test(stack) && collected[0] < wantedCount) {
                        if (!who.stow(stack.copyWithCount(1)).isEmpty()) break;
                        stack.decrement(1);
                        collected[0]++;
                    }
                }
            });
            if (collected[0] > 0) triedChests.clear();
            if (result == ДоСундука.Итог.ИДЁТ) return;
            chest.стоп(who);
            chest.закрыть(world);
            visiting = false;
            approach.begin(who);
        }
        if (workshop != null) {
            if (!workshop.тик(who, world, this)) return;
            workshop.бросить(who);
            workshop = null;
            reclaimTable(who);
            approach.begin(who);
            if (slot(who, GardenRepair::usableHoe) < 0 && !usableHoe(who.getMainHandStack())) {
                request(who, true);
                return;
            }
        }
        boolean dirt = needsTilling(world.getBlockState(target).getBlock());
        // A locked tool is not missing equipment. Keep the remembered bed and
        // defer work instead of requesting a tool the companion cannot use.
        if(dirt && !ConstructionToolRules.allows(who,net.minecraft.item.Items.WOODEN_HOE)) {
            var owner=who.свойРядом(12);
            if(owner!=null && world.getTime()>=nextRequest) {
                owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.garden.hoe_skill"),false);
                nextRequest=world.getTime()+1200;
            }
            retry("не изучены инструменты");return;
        }
        if (!dirt && seeds.tick(who, world, () -> approach.begin(who))) return;
        Predicate<ItemStack> need = dirt ? GardenRepair::usableHoe : stack -> Земледелие.культура(stack) == bed.crop();
        int slot = slot(who, need);
        ItemStack held = who.getMainHandStack();
        boolean mainHoe = dirt && usableHoe(held);
        if (slot < 0 && !mainHoe) {
            approach.stop(who);
            if (startChest(who, need)) return;
            if (dirt && startCraft(who)) return;
            request(who, dirt);
            return;
        }
        BlockPos action = dirt ? target : target.up();
        if (approach.expired(who)) { retry("нет доступной позиции"); return; }
        Vec3d aim = dirt ? tillPoint(target) : Vec3d.ofCenter(action);
        if (!approach.ready(who, world, aim, action, null, null)) return;
        if (dirt) {
            ItemStack hoe = mainHoe ? held : who.bag().getStack(slot);
            if (!till(who, world, target, hoe)) { retry("не удалось обработать землю"); return; }
            McFriend.LOGGER.info("Боря: восстановил пашню {}", target.toShortString());
            if (!mainHoe) who.showOffhand(this, hoe);
            who.swingHand(mainHoe ? Hand.MAIN_HAND : Hand.OFF_HAND);
            who.bag().markDirty();
            triedChests.clear();
            approach.begin(who);
            if (bed.crop() == null) { beds.remove(target); finished = true; }
        } else if (Земледелие.посадить(world, who, target, slot, true)) {
            who.swingHand(Hand.MAIN_HAND);
            McFriend.LOGGER.info("Боря: восстановил культуру на грядке {}", target.toShortString());
            beds.remove(target);
            finished = true;
        } else retry("не удалось посадить прежнюю культуру");
    }

    static Vec3d tillPoint(BlockPos pos) { return Vec3d.ofCenter(pos).add(0,0.49,0); }

    static boolean till(BoryaEntity who, ServerWorld world, BlockPos pos, ItemStack hoe) {
        var state = world.getBlockState(pos);
        if (!usableHoe(hoe) || !FarmApproach.reachable(who, world, tillPoint(pos), pos)
                || !needsTilling(state.getBlock()) || !world.getBlockState(pos.up()).isAir()) return false;
        if (!WorldAccess.placeExpected(who, world, pos, state, Blocks.FARMLAND.getDefaultState(), 3)) return false;
        hoe.damage(1, world, null, item -> {});
        return true;
    }

    private boolean startChest(BoryaEntity who, Predicate<ItemStack> need) { return startChest(who, need, 1); }

    private boolean startChest(BoryaEntity who, Predicate<ItemStack> need, int count) {
        for (BlockPos pos : ChestKnowledge.candidates(who,world,ДеревянныеВещи.сундукиДома(who, world),need)) {
            if (triedChests.contains(pos) || triedChests.size() >= 8) continue;
            triedChests.add(pos);
            wanted = need;
            wantedCount = Math.max(1, Math.min(8, count));
            chest.начать(who, pos);
            visiting = true;
            return true;
        }
        return false;
    }

    private boolean startCraft(BoryaEntity who) {
        if (!ДеревянныеВещи.добыча()) return false;
        var home = who.дом().дом();
        BlockPos center = home == null ? who.getBlockPos() : BlockPos.ofFloored(home.x(), home.низ(), home.z());
        BlockPos table = ДеревянныеВещи.верстакРядом(world, center);
        boolean needsTable = table == null && !ДеревянныеВещи.верстакВМешке(who);
        if (needsTable && startChest(who, stack -> stack.isOf(net.minecraft.item.Items.CRAFTING_TABLE))) return true;
        ДеревянныеВещи.Заказ order = null;
        var bag = ДеревянныеВещи.вМешке(who);
        var available = ДеревянныеВещи.своё(who, world, 0);
        int stone = ДеревянныеВещи.камняУНего(who);
        int totalStone = stone + ДеревянныеВещи.камняВСундуках(who, world);
        for (var tier : List.of(ДеревянныеВещи.Ступень.КАМЕНЬ, ДеревянныеВещи.Ступень.ДЕРЕВО)) {
            var candidate = new ДеревянныеВещи.Заказ(HOE, tier);
            if (ДеревянныеВещи.умеет(HOE, tier) && ДеревянныеВещи.хватит(bag, List.of(candidate), needsTable)
                    && stone >= candidate.камня()) { order = candidate; break; }
        }
        if (order == null) {
            for (var tier : List.of(ДеревянныеВещи.Ступень.КАМЕНЬ, ДеревянныеВещи.Ступень.ДЕРЕВО)) {
                var candidate = new ДеревянныеВещи.Заказ(HOE, tier);
                if (!ДеревянныеВещи.умеет(HOE, tier) || !ДеревянныеВещи.хватит(available, List.of(candidate), needsTable)
                        || totalStone < candidate.камня()) continue;
                if (stone < candidate.камня() && startChest(who, ДеревянныеВещи::камень, candidate.камня()-stone)) return true;
                if (bag.палок() < candidate.палок() && startChest(who, ДеревянныеВещи::палка, candidate.палок()-bag.палок())) return true;
                int deficit = ДеревянныеВещи.досокНа(List.of(candidate), needsTable, bag.палок()) - bag.вДосках();
                if (deficit > 0 && (startChest(who, ДеревянныеВещи::доска, deficit)
                        || startChest(who, ДеревянныеВещи::бревно, (deficit+3)/4))) return true;
            }
            return false;
        }
        if (needsTable && !ДеревянныеВещи.сделатьВерстак(who, world)) return false;
        if (table == null && ДеревянныеВещи.верстакВМешке(who)) {
            table = ДеревянныеВещи.гдеПоставить(world, who, who.getBlockPos());
            if (table == null || !ДеревянныеВещи.поставитьВерстак(who, world, table)) return false;
            temporaryTable = table;
        }
        if (table == null) return false;
        workshop = new Мастерская(table, List.of(order));
        workshop.безФразы = true;
        return true;
    }

    private void reclaimTable(BoryaEntity who) {
        if (temporaryTable == null) return;
        if (who.getWorld() == world && world.isChunkLoaded(temporaryTable.getX() >> 4, temporaryTable.getZ() >> 4)
                && world.getBlockState(temporaryTable).isOf(Blocks.CRAFTING_TABLE)) {
            if (who.squaredDistanceTo(Vec3d.ofCenter(temporaryTable)) <= 36)
                ДеревянныеВещи.забратьВерстак(who, world, temporaryTable);
            else who.запасДерева().уличныйВерстак(temporaryTable);
        }
        temporaryTable = null;
    }

    private void request(BoryaEntity who, boolean hoe) {
        if (world.getTime() >= nextRequest && who.свойРядом(12) != null
                && Remark.сказать(who, McFriend.id(hoe ? "garden_repair_hoe" : "garden_repair_seed"), this))
            nextRequest = world.getTime() + 1200;
        retry(hoe ? "нет мотыги" : "нет нужных семян");
    }

    private void retry() { retry("истёк лимит попытки"); }

    private void retry(String reason) {
        if (target != null) McFriend.LOGGER.info("Боря: грядка {} — {}, повтор позже", target.toShortString(), reason);
        nextTry = world.getTime() + RETRY;
        finished = true;
    }
    @Override public boolean done(BoryaEntity who) { return finished || who.свояШахта().вПоходе() || !who.isAlive() || who.isSleeping() || who.вОбмороке() || who.вПутиДомой() || who.ordered() || who.getWorld() != world || Weather.rainInArea(who); }
    @Override public void end(BoryaEntity who) {
        approach.stop(who);
        seeds.suspend(who);
        if (visiting) { chest.стоп(who); chest.закрыть(world); visiting = false; }
        if (workshop != null) { workshop.бросить(who); workshop = null; }
        reclaimTable(who);
        who.clearOffhand(this);
        target = null;
        localRepair = false;
    }
}
