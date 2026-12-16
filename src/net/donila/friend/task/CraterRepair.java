package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Consent-driven first construction experience; the remembered footprint survives interruptions and saves. */
public final class CraterRepair implements Task {
    private static final long OFFER_LIFETIME = 24000;
    private static final int RETRY_TICKS = 200;
    private static final int SESSION_TICKS = 4800;
    private static final String YES = "crater_yes_", NO = "crater_no_", CANCEL = "crater_cancel_";
    private enum Phase { OFFER, INSPECT, COLLECT, SUPPLY, CHEST, SEARCH, MINE, FILL, REBUILD, REBUILD_CHEST }
    private CraterSite site;
    private Phase phase;
    private final FarmApproach approach = new FarmApproach(1200);
    private final ДоСундука chest = new ДоСундука();
    private final NearbyDropPickup drops = new NearbyDropPickup(item -> site != null && site.inDropArea(item.getBlockPos()));
    private final Set<BlockPos> triedChests = new HashSet<>();
    private final Set<BlockPos> failedCells = new HashSet<>();
    private final Set<BlockPos> failedSources = new HashSet<>();
    private CraterMaterialSearch search;
    private Item material;
    private Item structureItem;
    private Item stockItem;
    private final ConstructionMaterialSearch structureSupply=new ConstructionMaterialSearch();
    private BlockPos target;
    private ServerWorld workWorld;
    private int started, collectQuiet, inspectedTicks;
    private long nextTry;
    private long nextMissingRemark;
    private long deferredDropsUntil;
    private boolean finished, checkedHome;
    private UUID rainRemarkSite;
    private final Set<Item> exhaustedMaterials = new HashSet<>();
    private final Set<Item> unavailableStructure = new HashSet<>();
    private final Set<BlockPos> deferredStructure = new HashSet<>();

    @Override public String name() { return "восстанавливает ландшафт"; }
    @Override public int rank() { return 13; }
    @Override public String doing() {
        if (phase == null) return "";
        return switch (phase) {
            case OFFER -> "предлагает засыпать воронку";
            case INSPECT -> "осматривает заказанную яму";
            case COLLECT -> "собирает дроп в яме";
            case SUPPLY -> "считает материалы";
            case CHEST -> "ищет землю и камень в сундуках";
            case SEARCH -> "ищет безопасный склон";
            case MINE -> "срезает выступы слоями";
            case FILL -> "засыпает яму снизу вверх";
            case REBUILD -> "восстанавливает дом";
            case REBUILD_CHEST -> "ищет материалы для ремонта дома";
        };
    }

    boolean remember(BoryaEntity who, ServerWorld world, BlockPos center, List<CraterSite.Cell> cells) {
        if (site != null && (!site.owner.equals(who.хозяин()) || !site.accepted
                && site.matches(who,world) && world.getTime()-site.seen>OFFER_LIFETIME)) site = null;
        if (who.хозяин() == null || site != null || cells.isEmpty() || cells.size() > CraterSite.LIMIT) return false;
        site = new CraterSite(UUID.randomUUID(), who.хозяин(), world.getRegistryKey().getValue().toString(), center, cells, world.getTime());
        nextTry = world.getTime();
        nextMissingRemark = 0;
        return true;
    }

    boolean rememberBlast(BoryaEntity who, ServerWorld world, BlockPos center, List<CraterSite.Cell> cells) {
        if (remember(who,world,center,cells)) return true;
        if (site==null || !site.matches(who,world) || site.offered || site.accepted
                || site.manual || site.homeRepair || site.placed!=0) return false;
        var merged=CraterSite.mergeBlastCells(site.center,site.cells,cells);
        if(merged.isEmpty()) return false;
        site=new CraterSite(site.id,site.owner,site.dimension,site.center,merged,world.getTime());
        return true;
    }

    boolean rememberHome(BoryaEntity who,ServerWorld world,BlockPos center,List<CraterSite.Cell> cells) {
        if(!BuildSkills.unlocked(who) || !remember(who,world,center,cells)) return false;
        site.homeRepair=true;
        site.offered=true;
        site.accepted=true;
        Remark.сказать(who,McFriend.id("home_repair_start"),null);
        return true;
    }

    /** The original walking AI may use the exact remembered crater as an escape scaffold.
     * Only accepted repair cells can become permanent restoration. */
    public Set<BlockPos> escapeCells(BoryaEntity who, ServerWorld world) {
        if (site==null || !site.matches(who,world) || who.isTouchingWater() || who.isInLava()
                || !site.accepted && world.getTime()-site.seen>OFFER_LIFETIME) return Set.of();
        BlockPos feet=who.getBlockPos();
        boolean belowRim=site.cells.stream().anyMatch(c -> c.surface()
                && Math.abs(c.pos().getX()-feet.getX())<=1 && Math.abs(c.pos().getZ()-feet.getZ())<=1
                && c.pos().getY()>feet.getY());
        if (!belowRim) return Set.of();
        Set<BlockPos> cells=new HashSet<>();
        for (CraterSite.Cell c:site.cells) {
            BlockPos pos=c.pos();
            if (!c.structure() && WorldAccess.available(world,pos) && world.getBlockState(pos).isAir()
                    && !net.donila.friend.home.Placed.of(world).есть(pos)
                    && WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)
                    && (!site.accepted || !c.surface() || who.howMany(Items.DIRT)>0)) cells.add(pos);
        }
        return Set.copyOf(cells);
    }

    private CraterSite.Cell plannedCell(BoryaEntity who,ServerWorld world,BlockPos pos) {
        if (site==null || !site.accepted || !site.matches(who,world)) return null;
        return site.cells.stream().filter(c->c.pos().equals(pos)).findFirst().orElse(null);
    }

    public boolean routeFillCell(BoryaEntity who,ServerWorld world,BlockPos pos) {
        return plannedCell(who,world,pos)!=null;
    }

    public Item routeFillMaterial(BoryaEntity who,ServerWorld world,BlockPos pos) {
        CraterSite.Cell cell=plannedCell(who,world,pos);
        if (cell==null || cell.structure() || !WorldAccess.available(world,pos) || !world.getBlockState(pos).isAir()
                || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)) return null;
        int dirt=who.howMany(Items.DIRT), stone=who.howMany(Items.COBBLESTONE);
        if (cell.surface()) return dirt>0?Items.DIRT:null;
        long remaining=site.cells.stream().filter(c->WorldAccess.available(world,c.pos())
                && world.getBlockState(c.pos()).isAir()).count();
        // Escaping takes priority over reserving the last dirt for the surface.
        return dirt>=remaining && dirt>0?Items.DIRT:stone>0?Items.COBBLESTONE:dirt>0?Items.DIRT:null;
    }

    public boolean creditNavigationFill(BoryaEntity who,ServerWorld world,BlockPos pos) {
        CraterSite.Cell cell=plannedCell(who,world,pos);
        if (cell==null || cell.structure() || !WorldAccess.available(world,pos)) return false;
        var state=world.getBlockState(pos);
        if (!state.isOf(Blocks.DIRT) && (cell.surface() || !state.isOf(Blocks.COBBLESTONE))) return false;
        site.placed=Math.min(site.cells.size(),site.placed+1);
        McFriend.LOGGER.info("Боря: блок выхода {} включён в восстановление ландшафта",pos.toShortString());
        return true;
    }

    /** Also adopt authentic temporary blocks left by older builds or before consent. */
    boolean adoptNavigationFill(BoryaEntity who,ServerWorld world,BlockPos pos) {
        if (!who.постройка().matches(world,pos) || !creditNavigationFill(who,world,pos)) return false;
        who.постройка().забыть(pos);
        return true;
    }

    public boolean canRequest(BoryaEntity who, ServerPlayerEntity player, BlockPos floor) {
        return floor != null && who.isAlive() && !who.isSleeping() && !who.вОбмороке()
                && !who.плохоОтносится() && who.замуровал()==null
                && who.getWorld()==player.getWorld() && player.isAlive() && !player.isSpectator()
                && player.getUuid().equals(who.хозяин()) && who.squaredDistanceTo(player)<=128*128
                && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(floor))<=32*32
                && (site==null || !valid(who,player.getServerWorld()))
                && BuildSkills.unlocked(who) && WorldAccess.available(player.getServerWorld(),floor);
    }

    /** The wheel binds the actual looked-at floor to the one-use server session. */
    public boolean request(BoryaEntity who, ServerPlayerEntity player, BlockPos floor) {
        if (!canRequest(who,player,floor) || net.donila.friend.wheel.Wheel.ждётОтвета(who)) return false;
        ServerWorld world=player.getServerWorld();
        var plan=PitSurvey.plan(who,world,floor);
        if (plan.isEmpty()) {
            McFriend.LOGGER.info("Боря: отказ засыпки {} — не найден замкнутый безопасный контур",floor.toShortString());
            Remark.сказать(who,McFriend.id("pit_refuse"),null);
            return false;
        }
        if (!remember(who,world,floor,plan)) {
            Remark.сказать(who,McFriend.id("pit_busy"),null);
            return false;
        }
        site.manual=true;
        site.offered=true;
        site.accepted=true;
        if (who.ordered()) who.stop();
        McFriend.LOGGER.info("Боря: принял просьбу засыпать яму {}, {} клеток",floor.toShortString(),plan.size());
        return true;
    }

    /** Shared pending-question state for the native wheel and its HUD reminder. */
    public boolean waiting(BoryaEntity who) {
        return site != null && site.offered && !site.accepted && who.isAlive()
                && who.getWorld() instanceof ServerWorld world && site.matches(who,world)
                && world.getTime() >= site.seen && world.getTime()-site.seen <= OFFER_LIFETIME;
    }

    public boolean waiting(BoryaEntity who, ServerPlayerEntity player) {
        return waiting(who) && authorized(who,player);
    }

    public boolean activeFor(BoryaEntity who, ServerPlayerEntity player) {
        return site != null && site.accepted && authorized(who, player);
    }

    private boolean authorized(BoryaEntity who, ServerPlayerEntity player) {
        return who.isAlive() && player.isAlive() && !player.isSpectator() && player.getWorld() == who.getWorld()
                && who.getWorld() instanceof ServerWorld world && site.matches(who, world)
                && site.owner.equals(player.getUuid()) && who.squaredDistanceTo(player) <= 128*128;
    }

    public String yesId() { return site == null ? "" : YES + site.id; }
    public String noId() { return site == null ? "" : NO + site.id; }
    public String cancelId() { return site == null ? "" : CANCEL + site.id; }

    public boolean answer(BoryaEntity who, ServerPlayerEntity player, String id) {
        if (waiting(who, player)) {
            if (yesId().equals(id)) { site.accepted = true; nextTry = 0; who.bubble().оборвать(this); return true; }
            if (noId().equals(id)) { site = null; finished = true; who.bubble().оборвать(this); return true; }
        }
        if (activeFor(who, player) && cancelId().equals(id)) {
            site = null;
            finished = true;
            return true;
        }
        return false;
    }

    private boolean valid(BoryaEntity who, ServerWorld world) {
        if (site == null) return false;
        if (!site.owner.equals(who.хозяин())) { site = null; return false; }
        if (!site.matches(who, world)) return false;
        if (!site.accepted && (world.getTime() < site.seen || world.getTime() - site.seen > OFFER_LIFETIME)) {
            site = null;
            return false;
        }
        return true;
    }

    private ServerPlayerEntity owner(BoryaEntity who, ServerWorld world) {
        if (site == null) return null;
        var player = world.getServer().getPlayerManager().getPlayer(site.owner);
        return player != null && authorized(who, player) ? player : null;
    }

    /** Weather observation is separate from task selection: a wet repair must not claim movement. */
    public void observeRain(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || site == null || !site.accepted
                || !site.matches(who, world) || !Weather.rainInArea(who)) {
            rainRemarkSite = null;
            return;
        }
        if (site.id.equals(rainRemarkSite) || who.isSleeping() || who.вОбмороке()
                || who.ordered() || who.fleeing() || who.выбирается() || who.bubble().говорит()
                || who.плохоОтносится() || owner(who, world) == null) return;
        if (Remark.сказать(who, McFriend.id("pit_rain_wait"), null)) rainRemarkSite = site.id;
    }

    @Override public boolean claims(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || !valid(who, world)
                || who.isSleeping() || who.вОбмороке() || who.ordered() || who.плохоОтносится() || Weather.rainInArea(who)
                || Поесть.сытость(who) < 2 || world.getTime() < nextTry) return false;
        var player = owner(who, world);
        if (player == null && !site.homeRepair) return false;
        if (!site.accepted) return !site.offered && who.squaredDistanceTo(player) <= 12*12
                && site.center.getSquaredDistance(who.getBlockPos()) <= CraterSite.NOTICE_RADIUS*CraterSite.NOTICE_RADIUS
                && !who.bubble().говорит() && !net.donila.friend.wheel.Wheel.ждётОтвета(who);
        return site.center.getSquaredDistance(who.getBlockPos()) <= 128*128;
    }

    @Override public void begin(BoryaEntity who) {
        workWorld = (ServerWorld)who.getWorld();
        for (BlockPos pos:List.copyOf(who.постройка().блоки())) adoptNavigationFill(who,workWorld,pos);
        started = who.age;
        finished = false;
        triedChests.clear();
        checkedHome = false;
        failedCells.clear();
        failedSources.clear();
        search = null;
        exhaustedMaterials.clear();
        unavailableStructure.clear();deferredStructure.clear();
        target = null;
        collectQuiet = 0;
        inspectedTicks = 0;
        structureItem=null;
        stockItem=null;
        drops.scanNow();
        approach.begin(who);
        phase = site != null && site.accepted ? (site.manual && !site.inspected ? Phase.INSPECT : Phase.COLLECT) : Phase.OFFER;
    }

    @Override public void tick(BoryaEntity who) {
        if (Weather.rainInArea(who)) return;
        if (finished || who.getWorld() != workWorld || !valid(who, workWorld)) { finished = true; return; }
        if (!site.homeRepair && owner(who, workWorld) == null) { pause(); return; }
        switch (phase) {
            case OFFER -> offer(who);
            case INSPECT -> inspect(who);
            case COLLECT -> collect(who);
            case SUPPLY -> supply(who);
            case CHEST -> visit(who);
            case SEARCH -> search(who);
            case MINE -> mine(who);
            case FILL -> fill(who);
            case REBUILD -> rebuild(who);
            case REBUILD_CHEST -> visitStructure(who);
        }
    }

    private void offer(BoryaEntity who) {
        var player = owner(who, workWorld);
        if (player == null || who.squaredDistanceTo(player)>12*12) { pause(); return; }
        BlockPos seen = CraterSite.inspectionTarget(who,workWorld,site.cells);
        if (seen == null) {
            inspectedTicks = 0;
            // Do not discard an unheard/hidden crater. A short physical approach
            // to its opening is attempted only when the owner remains nearby.
            if (target == null) {
                BlockPos opening = site.cells.stream().filter(CraterSite.Cell::surface)
                        .map(CraterSite.Cell::pos).filter(pos -> WorldAccess.available(workWorld,pos)
                                && workWorld.getBlockState(pos).isAir())
                        .min(java.util.Comparator.comparingDouble(pos -> who.squaredDistanceTo(Vec3d.ofCenter(pos)))).orElse(null);
                if (opening == null) { pause(); return; }
                setTarget(who,opening);
            }
            if (approach.expired(who)) { pause(); return; }
            approach.ready(who,workWorld,Vec3d.ofCenter(target).add(0,0.65,0),target.up(),null,null);
            return;
        }
        if (inspectedTicks++ < 16) {
            Gaze.глазами(who,Vec3d.ofCenter(seen));
            return;
        }
        approach.stop(who);
        Gaze.глазами(who,player);
        if (who.bubble().говорит() || net.donila.friend.wheel.Wheel.ждётОтвета(who)) { pause(); return; }
        if (Remark.сказать(who,McFriend.id("crater_offer"),this)) {
            site.offered = true;
            McFriend.LOGGER.info("Боря: предложил восстановить воронку {}",site.center);
        }
        pause();
    }

    private void inspect(BoryaEntity who) {
        Needs n=needs();
        if(n.blocked) { pause(); return; }
        if(n.total==0) { terrainDone(who); return; }
        // First approach an actual opening (not the invisible floor under an overhang).
        if (target == null) {
            BlockPos opening = CraterSite.inspectionTarget(who,workWorld,site.cells);
            if (opening == null) opening = site.cells.stream().filter(CraterSite.Cell::surface)
                    .map(CraterSite.Cell::pos).filter(pos -> WorldAccess.available(workWorld,pos)
                            && workWorld.getBlockState(pos).isAir())
                    .min(java.util.Comparator.comparingDouble(pos -> who.squaredDistanceTo(Vec3d.ofCenter(pos)))).orElse(null);
            if (opening == null) { pause(); return; }
            setTarget(who,opening);
        }
        if (approach.expired(who)) { pause(); return; }
        if (!approach.ready(who,workWorld,Vec3d.ofCenter(target).add(0,0.49,0),target,null,null)) return;
        if(site.placed==0 && !new HashSet<>(PitSurvey.plan(who,workWorld,site.center)).equals(new HashSet<>(site.cells))) {
            McFriend.LOGGER.info("Боря: отменил засыпку {} — контур изменился до начала работы",site.center.toShortString());
            Remark.сказать(who,McFriend.id("pit_changed"),null);
            site=null;finished=true;return;
        }
        if (who.bubble().говорит()) return;
        Remark.сказать(who,McFriend.id("pit_accept"),this,Set.of(),Set.of(),
                java.util.Map.of("blocks",Integer.toString(n.total)));
        site.inspected=true;
        transition(who,Phase.COLLECT);
    }

    private List<ItemEntity> groundDrops() {
        return workWorld.getNonSpectatingEntities(ItemEntity.class, new Box(site.center).expand(CraterSite.RADIUS+3))
                .stream().filter(e -> e.isAlive() && site.inDropArea(e.getBlockPos())).toList();
    }

    private void collect(BoryaEntity who) {
        List<ItemEntity> items = groundDrops();
        if (items.isEmpty()) {
            if (++collectQuiet >= 10) transition(who, Phase.SUPPLY);
            return;
        }
        collectQuiet = 0;
        if (drops.tick(who, workWorld, () -> approach.begin(who))) { target = null; return; }
        // Pickup may remove the final item synchronously while returning false (no route needed).
        // Refresh the snapshot before deciding that a remaining item cannot be collected.
        items = groundDrops();
        if (items.isEmpty()) { collectQuiet = 1; return; }
        // Approach the nearest actual item even when hidden below the rim; never bury it.
        ItemEntity next = items.stream().filter(e -> e.getOwner() == null && Drops.availableTo(who, e)
                && NearbyDropPickup.fits(who.bag(), e.getStack()))
                .min(java.util.Comparator.comparingDouble(e -> e.squaredDistanceTo(who))).orElse(null);
        if (next == null) { deferDrops(who,"нет доступного дропа или места в сумке"); return; }
        BlockPos at = next.getBlockPos();
        if (!at.equals(target)) setTarget(who, at);
        if (approach.expired(who)) { deferDrops(who,"не подошёл к дропу"); return; }
        approach.ready(who, workWorld, next.getPos(), at, null, null);
    }

    private void deferDrops(BoryaEntity who,String reason) {
        deferredDropsUntil=workWorld.getTime()+100;
        McFriend.LOGGER.info("Боря: ремонт — {}, временно обхожу занятые колонки",reason);
        transition(who,Phase.SUPPLY);
    }

    private static boolean dropColumn(BlockPos pos,List<ItemEntity> drops) {
        return drops.stream().anyMatch(e -> e.getBlockPos().getX()==pos.getX()
                && e.getBlockPos().getZ()==pos.getZ());
    }

    private record Needs(int total, int surface, boolean blocked) {}
    private Needs needs() {
        int total = 0, surface = 0;
        for (CraterSite.Cell cell : site.cells) {
            if(cell.structure()) continue;
            BlockPos pos = cell.pos();
            if (!WorldAccess.available(workWorld, pos)) return new Needs(0,0,true);
            var state = workWorld.getBlockState(pos);
            if (state.isAir()) { total++; if (cell.surface()) surface++; }
            else if (!state.isSolidBlock(workWorld, pos)) return new Needs(0,0,true);
        }
        return new Needs(total,surface,false);
    }

    static boolean enough(int total, int surface, int dirt, int stone) {
        return dirt >= surface && (long)dirt + stone >= total;
    }

    static Item fillMaterial(boolean surface, int total, int tops, int dirt, int stone) {
        if (surface) return dirt > 0 ? Items.DIRT : null;
        if (dirt >= total) return Items.DIRT;
        if (stone > 0) return Items.COBBLESTONE;
        return dirt > tops ? Items.DIRT : null;
    }

    // Large repairs can be completed in repeated batches instead of requiring
    // enough inventory space for the whole cavity at once.
    static Item batchMaterial(boolean surface, int dirt, int stone) {
        return surface ? (dirt > 0 ? Items.DIRT : null)
                : stone > 0 ? Items.COBBLESTONE : dirt > 0 ? Items.DIRT : null;
    }

    private boolean hasFillBatch(BoryaEntity who, Needs n) {
        int dirt = who.howMany(Items.DIRT), stone = who.howMany(Items.COBBLESTONE);
        return dirt > 0 || stone > 0 && n.total > n.surface;
    }

    private void fillOrMissing(BoryaEntity who, Needs n) {
        if (hasFillBatch(who, n)) transition(who, Phase.FILL);
        else if(hasPendingStructure()) terrainDone(who);
        else missing(who);
    }

    private void supply(BoryaEntity who) {
        Needs n = needs();
        if (n.blocked) { terrainStalled(who); return; }
        if (n.total == 0) { terrainDone(who); return; }
        int dirt = who.howMany(Items.DIRT), stone = who.howMany(Items.COBBLESTONE);
        if (enough(n.total, n.surface, dirt, stone) || (long)dirt + stone >= 32 && hasFillBatch(who, n)) {
            transition(who, Phase.FILL); return;
        }
        if (!checkedHome) for (BlockPos pos : ChestKnowledge.candidates(who,workWorld,ДеревянныеВещи.сундукиДома(who, workWorld),
                s -> s.isOf(Items.DIRT) || dirt >= n.surface && s.isOf(Items.COBBLESTONE))) {
            if (triedChests.size() >= 8 || triedChests.contains(pos)) continue;
            triedChests.add(pos);
            chest.начать(who, pos);
            phase = Phase.CHEST;
            return;
        }
        checkedHome = true;
        if (!BuildSkills.repairProcurement(who, site.manual)) { fillOrMissing(who, n); return; }
        Item next = dirt < n.surface ? Items.DIRT
                : who.естьКирка() && !exhaustedMaterials.contains(Items.COBBLESTONE) ? Items.COBBLESTONE : Items.DIRT;
        if (exhaustedMaterials.contains(next)) { fillOrMissing(who, n); return; }
        if (search == null || material != next || search.done()) {
            material = next;
            search = new CraterMaterialSearch(site.center, material);
        }
        phase = Phase.SEARCH;
    }

    private void visit(BoryaEntity who) {
        var result = chest.тик(workWorld, who, inv -> {
            Needs n = needs();
            if (n.blocked) return;
            for (Item item : List.of(Items.DIRT, Items.COBBLESTONE)) {
                int dirt = who.howMany(Items.DIRT), stone = who.howMany(Items.COBBLESTONE);
                int missing = item == Items.DIRT ? Math.max(n.surface-dirt,n.total-dirt-stone)
                        : dirt >= n.surface ? n.total-dirt-stone : 0;
                for (int i=0; i<inv.size() && missing>0; i++) {
                    ItemStack stack = inv.getStack(i);
                    if (!stack.isOf(item)) continue;
                    int count = Math.min(missing, stack.getCount());
                    int taken = count - who.stow(stack.copyWithCount(count)).getCount();
                    if (taken > 0) { stack.decrement(taken); missing -= taken; }
                }
            }
        });
        if (result == ДоСундука.Итог.ИДЁТ) return;
        chest.стоп(who);
        chest.закрыть(workWorld);
        transition(who, Phase.SUPPLY);
    }

    private void search(BoryaEntity who) {
        if (!BuildSkills.repairProcurement(who, site.manual)) { missing(who); return; }
        Needs n = needs();
        if (n.blocked) { pause(); return; }
        if (enough(n.total,n.surface,who.howMany(Items.DIRT),who.howMany(Items.COBBLESTONE))) {
            transition(who,Phase.COLLECT); return;
        }
        if (!NearbyDropPickup.fits(who.bag(), new ItemStack(material))) { fillOrMissing(who, n); return; }
        BlockPos candidate = search.step(who, workWorld, failedSources);
        if (candidate != null) {
            setTarget(who, candidate);
            phase = Phase.MINE;
        } else if (search.done()) {
            exhaustedMaterials.add(material);
            search = null;
            transition(who, Phase.SUPPLY);
        }
    }

    private void mine(BoryaEntity who) {
        if (!BuildSkills.repairProcurement(who, site.manual)) { missing(who); return; }
        if (!CraterMaterialSearch.safe(who, workWorld, site.center, target, material) || approach.expired(who)) {
            failSource(who); return;
        }
        if (!approach.readyOutside(who, workWorld, Vec3d.ofCenter(target), target, new Box(target).stretch(0,1,0))) return;
        if (occupied(target, true)) { failSource(who); return; }
        var state = workWorld.getBlockState(target);
        who.инструментДля(state);
        if (!net.donila.friend.move.Breaking.сДобычей(state, who.getMainHandStack())
                || !workWorld.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS)
                || !NearbyDropPickup.fits(who.bag(), new ItemStack(material))) { failSource(who); return; }
        who.копаетДелом();
        int before = who.howMany(material);
        ItemStack tool = who.getMainHandStack();
        if (!Burrow.выкопать(who, workWorld, target, this)) return;
        if (tool == who.getMainHandStack() && tool.isDamageable()) tool.damage(1, who, EquipmentSlot.MAINHAND);
        if (who.howMany(material) <= before) { exhaustedMaterials.add(material); search = null; }
        transition(who, Phase.SUPPLY);
    }

    private void failSource(BoryaEntity who) {
        Burrow.clearDig(who, workWorld, this);
        if (target != null) failedSources.add(target);
        if (failedSources.size() >= 64) { exhaustedMaterials.add(material); search = null; failedSources.clear(); transition(who, Phase.SUPPLY); return; }
        transition(who, Phase.SEARCH);
    }

    private boolean occupied(BlockPos pos, boolean above) {
        Box box = new Box(pos);
        if (above) box = box.stretch(0,1,0);
        return !workWorld.getOtherEntities(null, box, e -> e.isAlive() && (e instanceof LivingEntity || e instanceof ItemEntity)).isEmpty();
    }

    private void fill(BoryaEntity who) {
        Needs n = needs();
        if (n.blocked) { terrainStalled(who); return; }
        if (n.total == 0) { terrainDone(who); return; }
        if (!hasFillBatch(who, n)) { checkedHome=false; triedChests.clear(); transition(who, Phase.SUPPLY); return; }
        List<ItemEntity> remainingDrops=groundDrops();
        if (!remainingDrops.isEmpty() && workWorld.getTime()>=deferredDropsUntil) {
            transition(who,Phase.COLLECT); return;
        }
        if (target == null || !workWorld.getBlockState(target).isAir() || dropColumn(target,remainingDrops)) {
            // Complete support from the bottom in each column, rather than blocking
            // the entire repair on one unreachable cell at the global lowest Y.
            var pending=site.cells.stream().filter(c -> !c.structure() && workWorld.getBlockState(c.pos()).isAir())
                    .collect(java.util.stream.Collectors.toMap(CraterSite.Cell::pos,c->c));
            int dirt=who.howMany(Items.DIRT), stone=who.howMany(Items.COBBLESTONE);
            BlockPos next = pending.keySet().stream().filter(pos -> !failedCells.contains(pos)
                            && !pending.containsKey(pos.down()) && !dropColumn(pos,remainingDrops)
                            && batchMaterial(pending.get(pos).surface(),dirt,stone) != null)
                    .min(java.util.Comparator.comparingInt(BlockPos::getY)
                            .thenComparing(pos -> !FarmApproach.reachablePlacement(who,workWorld,pos))
                            .thenComparingDouble(pos -> who.squaredDistanceTo(Vec3d.ofCenter(pos))))
                    .orElse(null);
            if (next == null) {
                McFriend.LOGGER.info("Боря: ремонт — доступных клеток сейчас нет, осталось {}",n.total);
                terrainStalled(who); return;
            }
            setTarget(who,next);
        }
        if (approach.expired(who)) { failedCells.add(target); setTarget(who,null); return; }
        if (!approach.readyPlacement(who,workWorld,target,BuildSkills.placementTicks(who))) return;
        if (occupied(target,false)) { failedCells.add(target); setTarget(who,null); return; }
        boolean surface = site.cells.stream().anyMatch(c -> c.pos().equals(target) && c.surface());
        Item item = fillMaterial(surface,n.total,n.surface,who.howMany(Items.DIRT),who.howMany(Items.COBBLESTONE));
        if (item == null) item = batchMaterial(surface,who.howMany(Items.DIRT),who.howMany(Items.COBBLESTONE));
        if (item == null) { transition(who,Phase.SUPPLY); return; }
        if (!place(who,workWorld,target,item)) { failedCells.add(target); setTarget(who,null); return; }
        site.placed++;
        who.showOffhand(this, new ItemStack(item));
        who.swingHand(Hand.OFF_HAND);
        setTarget(who,null);
    }

    static boolean place(BoryaEntity who, ServerWorld world, BlockPos pos, Item material) {
        if (material != Items.DIRT && material != Items.COBBLESTONE || !FarmApproach.reachablePlacement(who,world,pos)
                || !world.getBlockState(pos).isAir() || net.donila.friend.home.Placed.of(world).есть(pos)
                || !world.getOtherEntities(null,new Box(pos),e -> e.isAlive() && (e instanceof LivingEntity || e instanceof ItemEntity)).isEmpty()) return false;
        var block = material == Items.DIRT ? Blocks.DIRT : Blocks.COBBLESTONE;
        for (int i=0;i<who.bag().size();i++) {
            ItemStack stack = who.bag().getStack(i);
            if (stack.isOf(material)) return BehaviorMining.placeFromBag(who,world,pos,block.getDefaultState(),stack);
        }
        ItemStack hand = who.getMainHandStack();
        if (!hand.isOf(material) || !WorldAccess.placeExpected(who,world,pos,Blocks.AIR.getDefaultState(),block.getDefaultState(),3)) return false;
        hand.decrement(1);
        return true;
    }

    private boolean hasPendingStructure() {
        return site.cells.stream().anyMatch(c->c.structure()&&WorldAccess.available(workWorld,c.pos())&&workWorld.getBlockState(c.pos()).isAir());
    }
    private void terrainStalled(BoryaEntity who) {
        if(hasPendingStructure())terrainDone(who);else pause();
    }

    private void terrainDone(BoryaEntity who) {
        if(hasPendingStructure()) {
            failedCells.clear();
            triedChests.clear();
            transition(who,Phase.REBUILD);
        } else { Needs n=needs();if(n.blocked||n.total>0||site.cells.stream().anyMatch(c->c.structure()&&!WorldAccess.available(workWorld,c.pos())))pause();else complete(who); }
    }

    private void rebuild(BoryaEntity who) {
        var remaining=site.cells.stream().filter(CraterSite.Cell::structure)
                .filter(c->!WorldAccess.available(workWorld,c.pos()) || workWorld.getBlockState(c.pos()).isAir()).toList();
        if(remaining.isEmpty()) { terrainDone(who); return; }
        var cell=remaining.stream().filter(c->WorldAccess.available(workWorld,c.pos()) && !failedCells.contains(c.pos())
                        && WorldAccess.autonomous(who,workWorld,c.pos(),WorldAccess.Action.PLACE)
                        && !deferredStructure.contains(c.pos()))
                .min(java.util.Comparator.comparingInt((CraterSite.Cell c)->c.pos().getY())
                        .thenComparingDouble(c->who.squaredDistanceTo(Vec3d.ofCenter(c.pos())))).orElse(null);
        if(target!=null) {
            var current=remaining.stream().filter(c->c.pos().equals(target)).findFirst().orElse(null);
            if(current!=null && !failedCells.contains(target) && !deferredStructure.contains(target) && WorldAccess.available(workWorld,target)) cell=current;
        }
        if(cell==null) { pause();return; }
        Item original=cell.original().getBlock().asItem();
        Item item=original;
        if(ConstructionRecipes.count(who.bag(),original)==0 && unavailableStructure.contains(original)){
            item=fallbackInBag(who,workWorld,cell);
            if(item==null)item=fallbackFromStock(who,workWorld,cell);
            if(item==null&&BuildSkills.procurement(who)){
                var wood=preferredWood(who,workWorld,cell);
                if(!unavailableStructure.contains(wood.planks))item=wood.planks;
            }
            if(item==null){deferredStructure.add(cell.pos());setTarget(who,null);return;}
        }
        if(structureItem!=item) {
            structureItem=item;triedChests.clear();structureSupply.stop(who);setTarget(who,null);
        }
        if(ConstructionRecipes.count(who.bag(),item)==0) {
            if(target!=null) setTarget(who,null);
            var chain=BuildSkills.procurement(who)?ConstructionRecipes.needs(who,workWorld,item)
                    :List.of(new ConstructionRecipes.Need(item,1));
            for(var need:chain) {
                for(BlockPos pos:ChestKnowledge.candidates(who,workWorld,ДеревянныеВещи.складыДома(who,workWorld),s->ConstructionRecipes.plain(s,need.item()))) {
                    if(triedChests.size()>=16 || triedChests.contains(pos)) continue;
                    structureSupply.stop(who);
                    triedChests.add(pos);stockItem=need.item();chest.начатьДом(who,pos);phase=Phase.REBUILD_CHEST;return;
                }
            }
            Item raw=chain.get(chain.size()-1).item();
            if(BuildSkills.procurement(who)) {
                if(ConstructionRecipes.craft(who,workWorld,raw)) { structureSupply.stop(who);triedChests.clear();return; }
                if(structureSupply.tick(who,workWorld,site.center,site.owner,raw)==ConstructionMaterialSearch.Result.WORKING) return;
            }
            unavailableStructure.add(item);structureSupply.stop(who);triedChests.clear();structureItem=null;
            if(item!=original)deferredStructure.add(cell.pos());
            if(workWorld.getTime()>=nextMissingRemark && fallbackInBag(who,workWorld,cell)==null) {
                nextMissingRemark=workWorld.getTime()+600;
                Remark.сказать(who,McFriend.id("home_repair_missing"),null,Set.of(),Set.of(),
                        java.util.Map.of("material",new ItemStack(raw).getName().getString()));
            }
            return;
        }
        structureSupply.stop(who);
        if(!cell.pos().equals(target)) setTarget(who,cell.pos());
        if(approach.expired(who)) { failedCells.add(target);setTarget(who,null);return; }
        if(!approach.readyPlacement(who,workWorld,target,BuildSkills.placementTicks(who))) return;
        if(occupied(target,false) || !placeStructure(who,workWorld,cell,item)) {
            failedCells.add(target);setTarget(who,null);return;
        }
        site.placed++;
        who.showOffhand(this,new ItemStack(item));who.swingHand(Hand.OFF_HAND);
        setTarget(who,null);
    }

    private static net.donila.friend.build.WoodPalette preferredWood(BoryaEntity who,ServerWorld world,CraterSite.Cell cell){
        var family=net.donila.friend.build.WoodPalette.forItem(cell.original().getBlock().asItem());
        if(family!=null)return family;
        String path=net.minecraft.registry.Registries.BLOCK.getId(cell.original().getBlock()).getPath();
        for(var wood:net.donila.friend.build.WoodPalette.values())
            if(path.contains(net.minecraft.registry.Registries.ITEM.getId(wood.planks).getPath().replace("_planks","")+"_"))return wood;
        family=net.donila.friend.build.WoodPalette.best(who.bag());
        return family==null?net.donila.friend.build.WoodPalette.OAK:family;
    }
    static Item fallbackInBag(BoryaEntity who,ServerWorld world,CraterSite.Cell cell){
        Item preferred=preferredWood(who,world,cell).planks;
        if(ConstructionRecipes.count(who.bag(),preferred)>0)return preferred;
        Item best=null;int count=0;
        for(int i=0;i<who.bag().size();i++){
            ItemStack stack=who.bag().getStack(i);
            if(!stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)||!ConstructionRecipes.plain(stack,stack.getItem()))continue;
            if(stack.getItem() instanceof net.minecraft.item.BlockItem block&&HomeDamage.fullBuildingBlock(block.getBlock().getDefaultState(),world,cell.pos())&&stack.getCount()>count){
                best=stack.getItem();count=stack.getCount();
            }
        }
        return best;
    }
    private Item fallbackFromStock(BoryaEntity who,ServerWorld world,CraterSite.Cell cell){
        Item preferred=preferredWood(who,world,cell).planks;
        Item best=null;int count=0;
        for(BlockPos p:ДеревянныеВещи.складыДома(who,world)){
            var inv=ChestKnowledge.remembered(who,world,p);if(inv==null)continue;
            for(int i=0;i<inv.size();i++){
                ItemStack stack=inv.getStack(i);Item item=stack.getItem();
                if(unavailableStructure.contains(item)||!stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)||!ConstructionRecipes.plain(stack,item))continue;
                if(!(item instanceof net.minecraft.item.BlockItem block)||!HomeDamage.fullBuildingBlock(block.getBlock().getDefaultState(),world,cell.pos()))continue;
                if(item==preferred)return item;
                if(stack.getCount()>count){best=item;count=stack.getCount();}
            }
        }
        return best;
    }

    private void visitStructure(BoryaEntity who) {
        var result=chest.тикДом(workWorld,who,visit->visit.moveToBag(who,s->ConstructionRecipes.plain(s,stockItem),16));
        if(result==ДоСундука.Итог.ИДЁТ) return;
        chest.стоп(who);chest.закрыть(workWorld);
        phase=Phase.REBUILD;
    }

    static boolean placeStructure(BoryaEntity who,ServerWorld world,CraterSite.Cell cell) {
        return cell.structure()&&placeStructure(who,world,cell,cell.original().getBlock().asItem());
    }
    static boolean placeStructure(BoryaEntity who,ServerWorld world,CraterSite.Cell cell,Item item) {
        if(!cell.structure() || !HomeDamage.restorable(cell.original()) || !WorldAccess.available(world,cell.pos())
                || !world.getBlockState(cell.pos()).isAir()
                || !FarmApproach.reachablePlacement(who,world,cell.pos())
                || !world.getOtherEntities(null,new Box(cell.pos()),e->e.isAlive() && (e instanceof LivingEntity || e instanceof ItemEntity)).isEmpty()) return false;
        var state=cell.original();
        if(item!=state.getBlock().asItem()){
            if(!(item instanceof net.minecraft.item.BlockItem block)||!new ItemStack(item).isIn(net.minecraft.registry.tag.ItemTags.PLANKS))return false;
            state=block.getBlock().getDefaultState();
        }
        if(!HomeDamage.fullBuildingBlock(state,world,cell.pos()))return false;
        for(int i=0;i<who.bag().size();i++) {
            ItemStack stack=who.bag().getStack(i);
            if(!ConstructionRecipes.plain(stack,item)) continue;
            if(!BehaviorMining.placeFromBag(who,world,cell.pos(),state,stack)) return false;
            net.donila.friend.home.Placed.of(world).отметить(cell.pos());
            return true;
        }
        return false;
    }

    private void complete(BoryaEntity who) {
        if (site.placed > 0) {
            boolean first=BuildSkills.completedRepair(who);
            if (!first && BuildSkills.unlocked(who)) net.donila.friend.skills.BranchPoints.заработать(who,BuildSkills.ВЕТКА,1);
            Remark.сказать(who,McFriend.id(site.homeRepair ? "home_repair_done" : first ? "crater_done" : "pit_done"),null);
            McFriend.LOGGER.info("Боря: восстановил воронку, поставлено {} блоков", site.placed);
        }
        site = null;
        finished = true;
    }

    private void missing(BoryaEntity who) {
        if (workWorld.getTime()>=nextMissingRemark) {
            nextMissingRemark=workWorld.getTime()+600L;
            Needs n=needs();
            if (!n.blocked) {
                int dirt=who.howMany(Items.DIRT), stone=who.howMany(Items.COBBLESTONE);
                int surface=Math.max(0,n.surface-dirt);
                int deep=Math.max(0,n.total-dirt-stone-surface);
                String kind=surface>0 && deep>0 ? "pit_need_both" : surface>0 ? "pit_need_dirt" : deep>0 ? "pit_need_deep" : "crater_missing";
                Remark.сказать(who,McFriend.id(kind),null,Set.of(),Set.of(),
                        java.util.Map.of("dirt",Integer.toString(surface),"deep",Integer.toString(deep)));
            } else Remark.сказать(who,McFriend.id("crater_missing"),null);
        }
        pause();
    }

    private void pause() { nextTry = workWorld.getTime()+RETRY_TICKS; finished = true; }
    private void setTarget(BoryaEntity who, BlockPos pos) { target = pos; approach.begin(who); }
    private void transition(BoryaEntity who, Phase next) {
        drops.suspend(who);
        setTarget(who,null);
        collectQuiet = 0;
        phase = next;
    }

    @Override public boolean done(BoryaEntity who) {
        return finished || site == null || !who.isAlive() || who.isSleeping() || who.вОбмороке()
                || who.getWorld() != workWorld || Weather.rainInArea(who) || Поесть.сытость(who)<2 || who.age-started>=SESSION_TICKS;
    }

    @Override public void end(BoryaEntity who) {
        approach.stop(who);
        drops.suspend(who);
        who.clearOffhand(this);
        if (phase == Phase.OFFER) who.eyes().отпустить();
        if (phase == Phase.CHEST || phase==Phase.REBUILD_CHEST) { chest.стоп(who); chest.закрыть(workWorld); }
        structureSupply.stop(who);
        if (workWorld != null) Burrow.clearDig(who,workWorld,this);
        target = null;
        phase = null;
        search = null;
        if (site != null && workWorld != null) nextTry = Math.max(nextTry,workWorld.getTime()+40);
    }

    public void save(NbtCompound nbt) {
        if (site != null) nbt.put("CraterRepairV1",site.write());
    }

    public void load(NbtCompound nbt) {
        site = CraterSite.read(nbt.getCompound("CraterRepairV1"));
        nextTry = 0;
        rainRemarkSite = null;
    }
}
