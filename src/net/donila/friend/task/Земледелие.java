package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.SkillTiers;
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
    private long следующая;
    private int начал;
    private int сделано;
    private boolean исчерпал;
    private final FarmApproach approach = new FarmApproach();
    private BlockPos target;
    private boolean harvesting;
    private BlockPos failedTarget;
    private ServerWorld failedWorld;
    private long failedUntil;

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
        if (!(world instanceof ServerWorld) || who.isSleeping() || who.вОбмороке()) {
            return false;
        }
        if (world.getTime() < this.следующая) {
            return false;
        }
        PlayerEntity ты = who.свойРядом(дальность());
        ServerWorld мир = (ServerWorld)world;
        BlockPos центр;
        if (ты != null && !ты.isSpectator()) {
            центр = ты.getBlockPos();
        } else if (who.дружит() && who.уДома()) {
            // При хорошем отношении Боря ухаживает за огородом и без тебя.
            центр = who.getBlockPos();
        } else {
            return false;
        }
        // Раньше задача бралась только если уже была спелая культура —
        // посадить семена на пустую грядку Боря никогда не начинал.
        if (this.найти(мир, who, центр, true) != null) {
            return true;
        }
        if (this.семена(who) >= 0 && this.найти(мир, who, центр, false) != null) return true;
        this.следующая = мир.getTime() + 20L;
        return false;
    }

    private static int уровень() {
        return Math.max(1, SkillTiers.ступень("garden"));
    }

    private static double дальность() {
        return 8.0 + (double)уровень() * 2.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.age;
        this.сделано = 0;
        this.исчерпал = false;
        target = null;
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld мир) || мир.getTime() < this.следующая) return;
        PlayerEntity ты = who.свойРядом(дальность());
        if ((ты == null || ты.isSpectator()) && !(who.дружит() && who.уДома())) {
            this.исчерпал = true;
            return;
        }
        BlockPos центр = ты != null && !ты.isSpectator() ? ты.getBlockPos() : who.getBlockPos();
        int слот = this.семена(who);
        if (target == null) {
            target = найти(мир, who, центр, true);
            harvesting = target != null;
            if (target == null && слот >= 0) target = найти(мир, who, центр, false);
            if (target == null) {
                исчерпал = true;
                следующая = мир.getTime() + 20L;
                return;
            }
            approach.begin(who);
        }
        BlockPos цель = target;
        if (!BehaviorMining.canChange(мир, цель) || approach.expired(who)) {
            abandon(who, мир);
            return;
        }
        BlockState state = мир.getBlockState(цель);
        if (harvesting ? !(state.getBlock() instanceof CropBlock crop && crop.isMature(state))
                : !(state.getBlock() instanceof FarmlandBlock) || слот < 0 || !мир.getBlockState(цель.up()).isAir()) {
            abandon(who, мир);
            return;
        }
        BlockPos actionPos = harvesting ? цель : цель.up();
        if (!approach.ready(who, мир, Vec3d.ofCenter(actionPos), actionPos, null, null)) return;
        boolean убрал = false;
        if (state.getBlock() instanceof CropBlock && ((CropBlock)state.getBlock()).isMature(state)) {
            убрал = BehaviorMining.harvestCrop(who, мир, цель, state);
        } else if (слот >= 0) {
            // The perk can waive the cost, never the successful placement check.
            int ур = уровень();
            boolean неТратит = BranchPerks.есть("garden", "netherite_hoe") && мир.random.nextFloat() < 0.25f;
            boolean расход = !неТратит && (ур < 4 || мир.random.nextFloat() >= 0.15f * (ур - 3));
            убрал = посадить(мир, who, цель, слот, расход);
        }
        if (!убрал) {
            abandon(who, мир);
            return;
        }
        who.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        approach.stop(who);
        target = null;
        if (убрал) {
            ++this.сделано;
            if (this.сделано % 2 == 0) {
                BranchPoints.заработать(who, "garden", 1);
            }
            Remark.сказать(who, Lines.ЗЕМЛЕДЕЛИЕ, this);
            McFriend.LOGGER.info("Боря: грядки — {} в {}", убрал ? "убрал урожай/посадил" : "ничего", цель.toShortString());
        }
        long пауза = Math.max(30L, 80L - (long)уровень() * 10L);
        int этап = Math.max(1, SkillTiers.ступень("garden"));
        пауза = (long)((double)пауза * (1.0 - 0.2 * (этап - 1)));
        if (BranchPerks.есть("garden", "diamond_hoe")) {
            пауза = (long)((double)пауза * 0.8);
        }
        this.следующая = мир.getTime() + пауза;
    }

    private void abandon(BoryaEntity who, ServerWorld world) {
        failedTarget = target;
        failedWorld = world;
        failedUntil = world.getTime() + 200L;
        target = null;
        approach.stop(who);
        исчерпал = true;
        следующая = world.getTime() + 20L;
    }

    @Override
    public String doing() {
        return target == null ? "ищет грядки" : (harvesting ? "идёт собирать урожай" : "идёт сажать семена");
    }

    private BlockPos найти(ServerWorld мир, BoryaEntity who, BlockPos ноги, boolean спелые) {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        BlockPos.Mutable к = new BlockPos.Mutable();
        int р = 5 + уровень();
        for (int dx = -р; dx <= р; ++dx) {
            for (int dz = -р; dz <= р; ++dz) {
                for (int dy = -3; dy <= 1; ++dy) {
                    к.set(ноги.getX() + dx, ноги.getY() + dy, ноги.getZ() + dz);
                    if (!мир.isChunkLoaded(к.getX() >> 4, к.getZ() >> 4)) continue;
                    BlockState state = мир.getBlockState(к);
                    if (!(state.getBlock() instanceof FarmlandBlock)) {
                        continue;
                    }
                    BlockState сверху = мир.getBlockState(к.up());
                    boolean годится = спелые ? сверху.getBlock() instanceof CropBlock && ((CropBlock)сверху.getBlock()).isMature(сверху) : сверху.isAir();
                    if (годится) {
                        // Для сбора возвращаем позицию культуры, а не грядки:
                        // раньше tick() проверял CropBlock на FarmlandBlock и
                        // урожай не собирался никогда.
                        BlockPos candidate = спелые ? к.up() : к;
                        if (мир == failedWorld && мир.getTime() < failedUntil && candidate.equals(failedTarget)) continue;
                        double distance = who.getPos().squaredDistanceTo(Vec3d.ofCenter(candidate));
                        if (distance < nearest) { best = candidate.toImmutable(); nearest = distance; }
                    }
                }
            }
        }
        return best;
    }

    private int семена(BoryaEntity who) {
        for (int i = 0; i < who.bag().size(); ++i) {
            if (this.культура(who.bag().getStack(i)) != null) {
                return i;
            }
        }
        return -1;
    }

    static boolean посадить(ServerWorld мир, BoryaEntity who, BlockPos грядка, int слот, boolean расход) {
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
        if (!росток.canPlaceAt(мир, над) || !net.donila.friend.net.WorldAccess.placeExpected(who, мир, над, мир.getBlockState(над), росток, 3)
                || !мир.getBlockState(над).isOf(культура)) return false;
        if (расход) who.bag().removeStack(слот, 1);
        return true;
    }

    private static Block культура(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!"minecraft".equals(id.getNamespace())) return null;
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
        target = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        // Раньше хватало одного действия: Боря собрал одну грядку и бросил.
        // Чем выше садовничество, тем больше грядок за один заход.
        return !who.isAlive() || who.isSleeping() || who.вОбмороке() || this.исчерпал || this.сделано >= 3 + уровень() || who.age - this.начал > 1200;
    }
}
