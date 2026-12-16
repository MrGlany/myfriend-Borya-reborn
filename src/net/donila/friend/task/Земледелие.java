package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Task;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Боря помогает на грядках: убирает спелые культуры и подсаживает семена. */
public final class Земледелие implements Task {
    static final int RANK = 2;
    private static final int NO_PROGRESS_TICKS = 1200;
    private static final int MAX_SESSION_TICKS = 6000;
    private static final int PARTIAL_REST_TICKS = 600;
    private static final int SESSION_REST_TICKS = (6 * 60 + 30) * 20; // 6m30s at 20 TPS
    private static final int LOCAL_SCAN_INTERVAL = 40;
    private static final int LOCAL_REST = 100;
    private static final int LOCAL_RADIUS = 4;
    private static final int LOCAL_MAX_ACTIONS = 8;
    private long nextLocalSurvey;
    private boolean localOnly;
    private int localActions;
    private long nextSurvey;
    private long следующая;
    private int начал;
    private int lastProgress;
    private BlockPos surveyCenter;
    private BlockPos sessionCenter;
    private final java.util.Set<BlockPos> harvestedThisSession = new java.util.HashSet<>();
    private boolean исчерпал;
    private boolean sessionExpired;
    private final FarmApproach approach = new FarmApproach();
    private BlockPos target;
    private boolean harvesting;
    private final java.util.Map<BlockPos, Long> failed = new java.util.HashMap<>();
    private ServerWorld workWorld;
    private final GardenMemory garden = new GardenMemory();
    private final NearbyDropPickup drops = new NearbyDropPickup(garden::matches);

    @Override
    public String name() {
        return "помогает на грядках";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || who.isSleeping() || who.вОбмороке() || Weather.rainInArea(who)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        prepareWorld(who, мир);
        if (who.isTouchingWater() || Животноводство.yieldsTo(who.tasks().current())
                || world.getTime() < this.следующая) return false;
        PlayerEntity ты = who.свойРядом(дальность());
        BlockPos центр;
        if (ты != null && !ты.isSpectator()) {
            центр = ты.getBlockPos();
        } else if (who.дружит() && who.уДома()) {
            // При хорошем отношении Боря ухаживает за огородом и без тебя.
            центр = who.getBlockPos();
        } else {
            return false;
        }
        localOnly = false;
        // A full plot survey keeps its normal rest. A small, visible empty
        // bed near Borya may still be noticed and planted in between surveys.
        if (!surveyAllowed(world.getTime())) {
            if (world.getTime() < nextLocalSurvey || !anySeed(who)) return false;
            nextLocalSurvey = world.getTime() + LOCAL_SCAN_INTERVAL;
            if (nearbyEmpty(мир, who) == null) return false;
            localOnly = true;
            surveyCenter = who.getBlockPos().toImmutable();
            return true;
        }
        surveyCenter = центр.toImmutable();
        harvestedThisSession.clear();
        if (garden.hasBeds() && drops.hasNearby(who, мир)) return true;
        // Раньше задача бралась только если уже была спелая культура —
        // посадить семена на пустую грядку Боря никогда не начинал.
        if (this.найти(мир, who, центр, true) != null) {
            return true;
        }
        if (anySeed(who) && (nearbyEmpty(мир, who) != null || this.найти(мир, who, центр, false) != null)) return true;
        nextSurvey = мир.getTime() + (failed.isEmpty() ? SESSION_REST_TICKS : PARTIAL_REST_TICKS);
        return false;
    }

    boolean surveyAllowed(long now) { return now >= nextSurvey; }

    public Block recentlyHarvestedCrop(ServerWorld world, BlockPos farmland) {
        garden.update(world);
        return garden.preferred(farmland);
    }

    private static int уровень() {
        return 1+BranchPerks.farmRank("garden");
    }

    private static double дальность() {
        return 8.0 + (double)уровень() * 2.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.age;
        this.lastProgress = who.age;
        sessionCenter = surveyCenter == null ? who.getBlockPos().toImmutable() : surveyCenter;
        harvestedThisSession.clear();
        this.исчерпал = false;
        this.sessionExpired = false;
        this.localActions = 0;
        target = null;
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld мир) || Weather.rainInArea(who)) return;
        if (who.isTouchingWater()) { approach.stop(who); drops.suspend(who); исчерпал = true; return; }
        prepareWorld(who, мир);
        PlayerEntity ты = who.свойРядом(дальность());
        if ((ты == null || ты.isSpectator()) && !(who.дружит() && who.уДома())) {
            this.исчерпал = true;
            return;
        }
        // Keep the plot anchored throughout a session, even if the owner walks around it.
        BlockPos центр = sessionCenter == null ? who.getBlockPos() : sessionCenter;
        // Pick up actual drops before the next crop action, even during its cooldown.
        if (drops.tick(who, мир, () -> approach.begin(who))) return;
        if (мир.getTime() < this.следующая) return;
        if (target == null) {
            harvesting = false;
            if (localOnly) {
                target = localActions < LOCAL_MAX_ACTIONS && anySeed(who) ? nearbyEmpty(мир, who) : null;
            } else {
                target = garden.nearestReplant(who, мир, центр, radius(),
                        bed -> !failed.containsKey(bed) && !who.tasks().find(GardenRepair.class).pending(мир, bed) && семена(who, garden.preferred(bed)) >= 0);
                if (target == null && anySeed(who)) target = nearbyEmpty(мир, who);
                if (target == null) {
                    target = найти(мир, who, центр, true);
                    harvesting = target != null;
                }
                if (target == null && anySeed(who)) target = найти(мир, who, центр, false);
            }
            if (target == null) {
                исчерпал = true;
                // Opportunistic planting never restarts the full survey timer.
                if (localOnly) nextLocalSurvey = мир.getTime() + LOCAL_REST;
                else nextSurvey = мир.getTime() + (failed.isEmpty() ? SESSION_REST_TICKS : PARTIAL_REST_TICKS);
                return;
            }
            approach.begin(who);
        }
        BlockPos цель = target;
        int слот = harvesting ? -1 : plantingSlot(мир, who, цель);
        if (!BehaviorMining.canChange(мир, цель) || approach.expired(who)) {
            abandon(who, мир);
            return;
        }
        BlockState state = мир.getBlockState(цель);
        if (harvesting ? !DelightCrops.mature(state)
                : !plantableBed(мир,цель) || слот < 0) {
            abandon(who, мир);
            return;
        }
        BlockPos actionPos = harvesting ? цель : цель.up();
        Vec3d aim = harvesting ? Vec3d.ofCenter(actionPos).add(0,-0.25,0)
                : Vec3d.ofCenter(actionPos);
        if (!approach.ready(who, мир, aim, actionPos, null, null)) return;
        boolean убрал = false;
        if (state.getBlock() instanceof CropBlock && ((CropBlock)state.getBlock()).isMature(state)) {
            var loot = new java.util.LinkedHashMap<net.minecraft.item.Item, Integer>();
            java.util.function.Consumer<net.minecraft.item.ItemStack> record=stack->loot.merge(stack.getItem(),stack.getCount(),Integer::sum);
            убрал = DelightCrops.special(state)?DelightCrops.harvest(who,мир,цель,state,record):BehaviorMining.harvestCrop(who,мир,цель,state,record);
            if (убрал) {
                harvestedThisSession.add(цель.toImmutable());
                garden.harvested(мир, цель, state.getBlock(), loot.keySet());
                drops.scanNow();
                String amounts = loot.entrySet().stream()
                        .map(entry -> Registries.ITEM.getId(entry.getKey()) + " x" + entry.getValue())
                        .collect(java.util.stream.Collectors.joining(", "));
                McFriend.LOGGER.info("Боря: урожай {} в {} — {}", Registries.BLOCK.getId(state.getBlock()),
                        цель.toShortString(), amounts);
            }
        } else if (слот >= 0) {
            // The perk can waive the cost, never the successful placement check.
            boolean неТратит = BranchPerks.есть("garden", "netherite_hoe") && мир.random.nextFloat() < 0.25f;
            boolean расход = !неТратит;
            убрал = посадить(мир, who, цель, слот, расход);
        }
        if (!убрал) {
            abandon(who, мир);
            return;
        }
        lastProgress = who.age;
        if (localOnly) localActions++;
        who.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        approach.stop(who);
        target = null;
        if (убрал) {
            BranchPoints.completedFarmAction(who, "garden");
            Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ, this);
            McFriend.LOGGER.info("Боря: грядки — {} в {}", harvesting ? "убрал урожай, дроп на земле" : "посадил семена", цель.toShortString());
        }
        long пауза = Math.max(16L,Math.round(70L*BranchPerks.farmSpeed("garden")));
        this.следующая = мир.getTime() + пауза;
        // Keep attention on the just-worked cell until the next action. Actual travel
        // and task interruption still override the existing Eyes work focus.
        who.eyes().workAt(aim, (int)пауза + 2, false);
    }

    private void abandon(BoryaEntity who, ServerWorld world) {
        if (target != null) {
            if (failed.size() >= 128) failed.clear();
            failed.put(target.toImmutable(), world.getTime() + 200L);
        }
        target = null;
        approach.stop(who);
        следующая = world.getTime() + 5L;
    }

    @Override
    public String doing() {
        if (drops.active()) return "подбирает урожай и семена";
        return target == null ? "ищет грядки" : (harvesting ? "идёт собирать урожай" : "идёт сажать семена");
    }

    private static int radius() { return 8 + уровень(); }

    /** Short-range visual inspection; don't discover empty soil through a wall
     * or take over a repair that already belongs to GardenRepair. */
    private BlockPos nearbyEmpty(ServerWorld world, BoryaEntity who) {
        BlockPos center = who.getBlockPos();
        BlockPos best = null;
        double nearest = 4.5 * 4.5;
        Vec3d eye = who.getEyePos();
        for (BlockPos bed : BlockPos.iterate(center.add(-LOCAL_RADIUS,-2,-LOCAL_RADIUS),
                center.add(LOCAL_RADIUS,0,LOCAL_RADIUS))) {
            if (!net.donila.friend.net.WorldAccess.available(world, bed)
                    || !plantableBed(world,bed)
                    || failed.containsKey(bed) || who.tasks().find(GardenRepair.class).pending(world,bed)
                    || plantingSlot(world,who,bed) < 0) continue;
            Vec3d point = Vec3d.ofCenter(bed.up());
            double d = eye.squaredDistanceTo(point);
            if (d >= nearest || !Sights.видноТочку(who,eye,point)
                    || !net.donila.friend.net.WorldAccess.autonomous(who,world,bed.up(),net.donila.friend.net.WorldAccess.Action.PLACE)) continue;
            nearest = d;
            best = bed.toImmutable();
        }
        return best;
    }

    private static boolean plantableBed(ServerWorld world,BlockPos bed){
        return (world.getBlockState(bed).getBlock() instanceof FarmlandBlock&&world.getBlockState(bed.up()).isAir())
                ||DelightCrops.riceBed(world,bed);
    }

    private boolean anySeed(BoryaEntity who){return семена(who)>=0||DelightCrops.riceSlot(who)>=0;}

    private int plantingSlot(ServerWorld world, BoryaEntity who, BlockPos bed) {
        if(DelightCrops.riceBed(world,bed))return DelightCrops.riceSlot(who);
        Block preferred = garden.preferred(bed);
        if (preferred != null) {
            int slot = семена(who,preferred);
            if (slot >= 0 || garden.waitingForSeed(bed)) return slot;
        }
        // Keep existing rows coherent where possible, otherwise use another
        // available planting item rather than leaving the bed empty.
        for (var dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            BlockPos neighbor = bed.offset(dir);
            if (!net.donila.friend.net.WorldAccess.available(world, neighbor)
                    || !(world.getBlockState(neighbor).getBlock() instanceof FarmlandBlock)) continue;
            int slot = семена(who,world.getBlockState(neighbor.up()).getBlock());
            if (slot >= 0) return slot;
        }
        return семена(who);
    }

    BlockPos найти(ServerWorld мир, BoryaEntity who, BlockPos ноги, boolean спелые) {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        long oldest = Long.MAX_VALUE;
        BlockPos.Mutable к = new BlockPos.Mutable();
        int р = radius();
        boolean riceSeeds=!спелые&&DelightCrops.riceSlot(who)>=0;
        int top=спелые&&DelightCrops.installed()?3:1;
        for (int dx = -р; dx <= р; ++dx) {
            for (int dz = -р; dz <= р; ++dz) {
                for (int dy = -3; dy <= top; ++dy) {
                    к.set(ноги.getX() + dx, ноги.getY() + dy, ноги.getZ() + dz);
                    if (!мир.isChunkLoaded(к.getX() >> 4, к.getZ() >> 4)) continue;
                    BlockState state = мир.getBlockState(к);
                    boolean special=спелые&&DelightCrops.special(state)&&DelightCrops.mature(state);
                    boolean rice=riceSeeds&&DelightCrops.riceBed(мир,к);
                    if (!special && !rice && !(state.getBlock() instanceof FarmlandBlock)) continue;
                    BlockState сверху = special?state:мир.getBlockState(к.up());
                    boolean годится = спелые ? DelightCrops.mature(сверху) : (rice||сверху.isAir());
                    if (годится) {
                        // Для сбора возвращаем позицию культуры, а не грядки:
                        // раньше tick() проверял CropBlock на FarmlandBlock и
                        // урожай не собирался никогда.
                        BlockPos candidate = special?к:(спелые ? к.up() : к);
                        if (failed.containsKey(candidate) || спелые && harvestedThisSession.contains(candidate)) continue;
                        if (!спелые && who.tasks().find(GardenRepair.class).pending(мир, candidate)) continue;
                        if (!спелые && !rice && garden.waitingForSeed(candidate)
                                && семена(who, garden.preferred(candidate)) < 0) continue;
                        // Prefer unworked/older beds when crops grow rapidly, then the
                        // nearest one. Never repeatedly favor one freshly harvested bed.
                        long last = спелые ? garden.lastHarvest(candidate.down()) : Long.MIN_VALUE;
                        double distance = who.getPos().squaredDistanceTo(Vec3d.ofCenter(candidate));
                        if (last < oldest || last == oldest && distance < nearest) {
                            best = candidate.toImmutable();
                            oldest = last;
                            nearest = distance;
                        }
                    }
                }
            }
        }
        return best;
    }

    private void prepareWorld(BoryaEntity who, ServerWorld world) {
        if (workWorld != world) {
            approach.stop(who);
            drops.clear(who);
            target = null;
            failed.clear();
            harvestedThisSession.clear();
            surveyCenter = null;
            sessionCenter = null;
            workWorld = world;
            следующая = world.getTime();
            nextSurvey = world.getTime();
            nextLocalSurvey = world.getTime();
            localOnly = false;
        }
        failed.values().removeIf(until -> until <= world.getTime());
        garden.update(world);
    }

    private int семена(BoryaEntity who) { return семена(who, null); }

    private int семена(BoryaEntity who, Block preferred) {
        for (int i = 0; i < who.bag().size(); ++i) {
            Block type = культура(who.bag().getStack(i));
            if (type != null && (preferred == null || DelightCrops.seedMatches(type,preferred))) {
                return i;
            }
        }
        return -1;
    }

    static boolean посадить(ServerWorld мир, BoryaEntity who, BlockPos грядка, int слот, boolean расход) {
        if(DelightCrops.riceBed(мир,грядка))return DelightCrops.plantRice(who,мир,грядка,слот,расход);
        if (слот < 0 || слот >= who.bag().size()
                || !мир.isChunkLoaded(грядка.getX() >> 4, грядка.getZ() >> 4)
                || !(мир.getBlockState(грядка).getBlock() instanceof FarmlandBlock)) return false;
        BlockPos над = грядка.up();
        if (!FarmApproach.reachable(who, мир, Vec3d.ofCenter(над), над)
                || !BehaviorMining.canChange(мир, над) || !мир.getBlockState(над).isAir()) return false;
        Block культура = культура(who.bag().getStack(слот));
        if (культура == null) return false;
        // Beetroot, stems and pitcher crops do not share one universal AGE property.
        BlockState росток = культура.getDefaultState();
        if(!росток.canPlaceAt(мир,над))return false;
        boolean placed=DelightCrops.id(росток).isEmpty()&&!(культура instanceof net.donila.friend.item.CatnipBush)?net.donila.friend.net.WorldAccess.placeExpected(who,мир,над,мир.getBlockState(над),росток,3)
                :net.donila.friend.home.Placed.duringPlacement(мир,who.хозяин(),()->net.donila.friend.net.WorldAccess.placeExpected(who,мир,над,мир.getBlockState(над),росток,3));
        if(!placed||!мир.getBlockState(над).isOf(культура))return false;
        if (расход) who.bag().removeStack(слот, 1);
        return true;
    }

    static Block культура(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if(stack.isOf(net.donila.friend.item.ModItems.CATNIP_SEEDS))return net.donila.friend.item.ModItems.CATNIP_BUSH;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!"minecraft".equals(id.getNamespace())) return DelightCrops.seed(stack);
        String путь = id.getPath();
        String имя = switch (путь) {
            case "wheat_seeds" -> "wheat";
            case "carrot" -> "carrots";
            case "potato" -> "potatoes";
            case "beetroot_seeds" -> "beetroots";
            case "melon_seeds" -> "melon_stem";
            case "pumpkin_seeds" -> "pumpkin_stem";
            case "torchflower_seeds" -> "torchflower_crop";
            case "pitcher_pod" -> "pitcher_crop";
            default -> null;
        };
        return имя == null ? null : Registries.BLOCK.get(Identifier.ofVanilla(имя));
    }

    @Override
    public void end(BoryaEntity who) {
        approach.stop(who);
        drops.suspend(who);
        target = null;
        if (who.getWorld() == workWorld) {
            if (localOnly) nextLocalSurvey = Math.max(nextLocalSurvey, workWorld.getTime() + LOCAL_REST);
            else if (sessionExpired) nextSurvey = Math.max(nextSurvey, workWorld.getTime() + PARTIAL_REST_TICKS);
        }
        localOnly = false;
        sessionExpired = false;
        sessionCenter = null;
        harvestedThisSession.clear();
    }

    @Override
    public boolean done(BoryaEntity who) {
        // A productive session can finish its plot; yield on stalls or the hard cap.
        // A partial session gets a short continuation pause, not the full rest.
        sessionExpired = who.age - начал >= (localOnly ? 600 : MAX_SESSION_TICKS)
                || who.age - lastProgress >= NO_PROGRESS_TICKS && !drops.active();
        return !who.isAlive() || who.isSleeping() || who.вОбмороке() || Weather.rainInArea(who) || исчерпал || sessionExpired;
    }
}
