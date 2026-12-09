/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.debug.Проверка;
import net.donila.friend.debug.ПроверкаГолод;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Presence;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Teleport;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

final class ПроверкаДомИд {
    static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
    static final int X = 4650;
    static final int Z = -3100;
    static final BlockPos НОВЫЙ = new BlockPos(4658, 0, -3086);
    static final BlockPos НОВЫЙ_БЫЛ = new BlockPos(4658, 0, -3114);
    static final BlockPos ПЕЩЕРА = new BlockPos(4643, 30, -3103);
    static final BlockPos РУЧЕЙ_НИЗ = new BlockPos(4686, 2, -3025);
    static final BlockPos РУЧЕЙ_ВЕРХ = new BlockPos(4674, 17, -3040);
    static final int[][] ЗАГОНЫ = new int[][]{{4642, -3100}, {4575, -3100}};
    static final int[][] КРОВАТИ = new int[][]{{4648, -3098}, {4646, -3098}, {4625, -3097}};
    private static BlockPos пруд;
    static final List<Проверка.Пункт> ПУНКТЫ;
    static final BlockPos ЯМА_БЛОК;

    private ПроверкаДомИд() {
    }

    private static int рельеф(ServerWorld мир, int x, int z) {
        return мир.getChunkManager().getChunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, (HeightLimitView)мир, мир.getChunkManager().getNoiseConfig());
    }

    static void безСледов(ServerWorld мир) {
        int dz;
        int y;
        if (пруд != null) {
            for (int dx = -4; dx <= 4; ++dx) {
                for (int dz2 = -4; dz2 <= 4; ++dz2) {
                    for (int dy = -2; dy <= -1; ++dy) {
                        BlockPos где = пруд.add(dx, dy, dz2);
                        if (мир.getFluidState(где).isEmpty()) continue;
                        мир.setBlockState(где, Blocks.DIRT.getDefaultState(), 2);
                    }
                }
            }
            пруд = null;
        }
        for (int[] з : ЗАГОНЫ) {
            BlockPos где;
            int h;
            int dx;
            y = ПроверкаДомИд.рельеф(мир, з[0], з[1]);
            for (dx = -2; dx <= 2; ++dx) {
                for (dz = -2; dz <= 2; ++dz) {
                    for (h = -1; h <= 4; ++h) {
                        где = new BlockPos(з[0] + dx, y + h, з[1] + dz);
                        if (!мир.getBlockState(где).isOf(Blocks.BEDROCK)) continue;
                        мир.setBlockState(где, h < 0 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
            for (dx = -2; dx <= 2; ++dx) {
                for (dz = -2; dz <= 2; ++dz) {
                    for (h = 0; h <= 4; ++h) {
                        где = new BlockPos(з[0] + dx, y + h, з[1] + dz);
                        if (!мир.getBlockState(где).isOf(Blocks.STONE)) continue;
                        мир.setBlockState(где, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        for (int[] к : КРОВАТИ) {
            y = ПроверкаДомИд.рельеф(мир, к[0], к[1]);
            for (int h = -1; h <= 3; ++h) {
                for (dz = -1; dz <= 0; ++dz) {
                    BlockPos где = new BlockPos(к[0], y + h, к[1] + dz);
                    if (!(мир.getBlockState(где).getBlock() instanceof BedBlock)) continue;
                    мир.setBlockState(где, Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        int[] к = ЗАГОНЫ[0];
        int верх = ПроверкаДомИд.рельеф(мир, к[0], к[1]);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz3 = -2; dz3 <= 2; ++dz3) {
                for (int вy = мир.getBottomY() + 5; вy < верх; ++вy) {
                    BlockPos где = new BlockPos(к[0] + dx, вy, к[1] + dz3);
                    if (!мир.getBlockState(где).isOf(Blocks.BEDROCK)) continue;
                    мир.setBlockState(где, Blocks.STONE.getDefaultState(), 2);
                }
            }
        }
        for (BlockPos домик : List.of(НОВЫЙ, НОВЫЙ_БЫЛ)) {
            int y2 = ПроверкаДомИд.рельеф(мир, домик.getX(), домик.getZ());
            for (int dx = -3; dx <= 3; ++dx) {
                for (int dz4 = -3; dz4 <= 4; ++dz4) {
                    for (int h = 0; h <= 6; ++h) {
                        BlockPos где = new BlockPos(домик.getX() + dx, y2 + h, домик.getZ() + dz4);
                        BlockState что = мир.getBlockState(где);
                        if (!что.isOf(Blocks.OAK_PLANKS) && !что.isOf(Blocks.OAK_DOOR) && !(что.getBlock() instanceof BedBlock) && !что.isOf(Blocks.CHEST) && !что.isOf(Blocks.CRAFTING_TABLE) && !что.isOf(Blocks.FURNACE) && !что.isOf(Blocks.TORCH)) continue;
                        мир.setBlockState(где, Blocks.AIR.getDefaultState(), домик == НОВЫЙ_БЫЛ ? 3 : 2);
                    }
                }
            }
        }
    }

    private static Проверка.Сцена далеко(Проверка.Сцена с, int даль) {
        return ПроверкаДомИд.чисто(с).домик(ДОМИК).поле(4650, -3100, даль).заТобой().через(1, BoryaEntity::заМнойДалекоСразу);
    }

    private static Проверка.Сцена чисто(Проверка.Сцена с) {
        if (OpenSkills.открыт("borya", "бой")) {
            OpenSkills.переключить("borya", "бой");
        }
        OpenSkills.закрытьВетку("fight");
        MineProgress.сброс();
        с.ты.removeStatusEffect(StatusEffects.NIGHT_VISION);
        return с;
    }

    private static int земля(ServerWorld мир, int x, int z) {
        return мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static void уДома(BoryaEntity б) {
        HomeMemory.Дом дом = б.дом().дом();
        б.flip("ходить за мной", false);
        б.requestTeleport(дом.x(), дом.низ(), дом.z());
        б.домой();
    }

    private static void кровать(ServerWorld мир, int x, int y, int z) {
        BlockState к = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        мир.setBlockState(new BlockPos(x, y, z), (BlockState)к.with(BedBlock.PART, BedPart.FOOT), 2);
        мир.setBlockState(new BlockPos(x, y, z - 1), (BlockState)к.with(BedBlock.PART, BedPart.HEAD), 2);
        Placed.of(мир).отметить(new BlockPos(x, y, z));
        Placed.of(мир).отметить(new BlockPos(x, y, z - 1));
    }

    private static void поставить(ServerWorld мир, BlockPos где, BlockState что) {
        мир.setBlockState(где, что, 2);
        Placed.of(мир).отметить(где);
    }

    private static void обжить(ServerWorld мир, BlockPos центр) {
        int x = центр.getX();
        int z = центр.getZ();
        int y = ПроверкаДомИд.рельеф(мир, x, z);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                for (int h = 0; h <= 4; ++h) {
                    BlockPos где = new BlockPos(x + dx, y + h, z + dz);
                    BlockState что = мир.getBlockState(где);
                    if (!что.isOf(Blocks.OAK_PLANKS) && !что.isOf(Blocks.OAK_DOOR)) continue;
                    Placed.of(мир).отметить(где);
                }
            }
        }
        ПроверкаДомИд.поставить(мир, new BlockPos(x - 1, y, z + 1), Blocks.CHEST.getDefaultState());
        ПроверкаДомИд.поставить(мир, new BlockPos(x + 1, y, z + 1), Blocks.CRAFTING_TABLE.getDefaultState());
        ПроверкаДомИд.поставить(мир, new BlockPos(x, y, z - 1), Blocks.FURNACE.getDefaultState());
        ПроверкаДомИд.поставить(мир, new BlockPos(x, y + 1, z - 1), Blocks.TORCH.getDefaultState());
    }

    private static void загон(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        BlockPos у = new BlockPos(б.getBlockX(), ПроверкаДомИд.рельеф(мир, б.getBlockX(), б.getBlockZ()), б.getBlockZ());
        б.requestTeleport((double)у.getX() + 0.5, у.getY(), (double)у.getZ() + 0.5);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                мир.setBlockState(у.add(dx, -1, dz), Blocks.BEDROCK.getDefaultState(), 2);
                boolean стена = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                for (int h = 0; h <= 2; ++h) {
                    мир.setBlockState(у.add(dx, h, dz), стена ? Blocks.BEDROCK.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
    }

    private static void вПещеру(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos к : BlockPos.iterate((BlockPos)ПЕЩЕРА.add(-4, -3, -4), (BlockPos)ПЕЩЕРА.add(4, 3, 4))) {
            boolean пусто;
            boolean пол = !мир.getBlockState(к.down()).getCollisionShape((BlockView)мир, к.down()).isEmpty() && мир.getFluidState(к.down()).isEmpty();
            boolean bl = пусто = мир.getBlockState(к).isAir() && мир.getBlockState(к.up()).isAir();
            if (!пол || !пусто || !(к.getSquaredDistance((Vec3i)ПЕЩЕРА) < ближе)) continue;
            ближе = к.getSquaredDistance((Vec3i)ПЕЩЕРА);
            лучше = к.toImmutable();
        }
        BlockPos тут = лучше == null ? ПЕЩЕРА : лучше;
        б.requestTeleport((double)тут.getX() + 0.5, тут.getY(), (double)тут.getZ() + 0.5);
        б.setVelocity(Vec3d.ZERO);
    }

    private static void послеОкна(BoryaEntity б) {
        Проверка.ждать(кто -> !кто.isAlive() || Teleport.окноОткрыто(кто), кто -> Проверка.ждать(к -> !к.isAlive() || !Teleport.окноОткрыто(к), к -> {
            if (к.isAlive() && к.getY() < (double)(к.getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, к.getBlockX(), к.getBlockZ()) - 5)) {
                к.tasks().прервать((BoryaEntity)к, "окно H закрыто");
            }
        }));
    }

    private static void скелет(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        MobEntity м = (MobEntity)EntityType.SKELETON.create((World)мир);
        int x = б.getBlockX() + 4;
        int z = б.getBlockZ() - 12;
        м.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаДомИд.земля(мир, x, z), (double)z + 0.5, 0.0f, 0.0f);
        м.equipStack(EquipmentSlot.HEAD, new ItemStack((ItemConvertible)Items.LEATHER_HELMET));
        м.setAiDisabled(true);
        м.setPersistent();
        мир.spawnEntity((Entity)м);
        м.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, б.getPos());
        ПроверкаДомИд.стрела(б, м);
        Проверка.через(50, кто -> {
            if (кто.isAlive() && м.isAlive()) {
                ПроверкаДомИд.стрела(кто, м);
            }
        });
    }

    private static void когдаБежит(BoryaEntity б) {
        double x = б.getX();
        double z = б.getZ();
        Проверка.ждать(кто -> !кто.isAlive() || Math.hypot(кто.getX() - x, кто.getZ() - z) >= 10.0, кто -> {
            if (кто.isAlive()) {
                ПроверкаДомИд.скелет(кто);
            }
        });
    }

    private static void стрела(BoryaEntity б, MobEntity стрелок) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        ArrowEntity а = (ArrowEntity)EntityType.ARROW.create((World)мир);
        Vec3d от = стрелок.getPos().subtract(б.getPos()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3d цель = б.getPos().add(б.getVelocity()).add(0.0, (double)б.getHeight() * 0.6, 0.0);
        Vec3d старт = цель.add(от.multiply(2.0));
        а.setOwner((Entity)стрелок);
        а.setPosition(старт.x, старт.y, старт.z);
        а.setDamage(1.0);
        а.setVelocity(-от.x, 0.0, -от.z, 2.2f, 0.0f);
        мир.spawnEntity((Entity)а);
    }

    private static void пчела(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        MobEntity м = (MobEntity)EntityType.BEE.create((World)мир);
        м.refreshPositionAndAngles(б.getX() + 1.5, б.getY() + 1.0, б.getZ(), 0.0f, 0.0f);
        м.setPersistent();
        мир.spawnEntity((Entity)м);
    }

    private static void пчелаПослеОкна(BoryaEntity б) {
        if (!б.isAlive()) {
            return;
        }
        if (!Teleport.окноОткрыто(б)) {
            Проверка.через(5, ПроверкаДомИд::пчелаПослеОкна);
            return;
        }
        Проверка.через(40, кто -> {
            if (кто.isAlive()) {
                ПроверкаДомИд.пчела(кто);
            }
        });
    }

    private static void вРучей(Проверка.Сцена с, BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        мир.getChunk(РУЧЕЙ_НИЗ.getX() >> 4, РУЧЕЙ_НИЗ.getZ() >> 4);
        мир.getChunk(РУЧЕЙ_ВЕРХ.getX() >> 4, РУЧЕЙ_ВЕРХ.getZ() >> 4);
        float поворот = (float)Math.toDegrees(Math.atan2(-(РУЧЕЙ_НИЗ.getX() - РУЧЕЙ_ВЕРХ.getX()), РУЧЕЙ_НИЗ.getZ() - РУЧЕЙ_ВЕРХ.getZ()));
        с.ты.teleport(мир, (double)РУЧЕЙ_ВЕРХ.getX() + 0.5, (double)РУЧЕЙ_ВЕРХ.getY(), (double)РУЧЕЙ_ВЕРХ.getZ() + 0.5, поворот, 25.0f);
        с.ты.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 2400, 0, false, false));
        б.requestTeleport((double)РУЧЕЙ_НИЗ.getX() + 0.5, РУЧЕЙ_НИЗ.getY(), (double)РУЧЕЙ_НИЗ.getZ() + 0.5);
        б.setVelocity(Vec3d.ZERO);
        б.flip("ходить за мной", true);
    }

    private static void зверь(BoryaEntity б, EntityType<? extends MobEntity> вид, int dx, int dz) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        MobEntity м = (MobEntity)вид.create((World)мир);
        int x = б.getBlockX() + dx;
        int z = б.getBlockZ() + dz;
        м.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаДомИд.земля(мир, x, z), (double)z + 0.5, 0.0f, 0.0f);
        м.setPersistent();
        мир.spawnEntity((Entity)м);
    }

    private static Consumer<BoryaEntity> послеКнопки(final int тиков, final Consumer<BoryaEntity> что) {
        return new Consumer<BoryaEntity>(){

            @Override
            public void accept(BoryaEntity б) {
                if (!б.isAlive()) {
                    return;
                }
                if (б.домойПоКнопке()) {
                    Проверка.через(тиков, что);
                } else {
                    Проверка.через(5, this);
                }
            }
        };
    }

    private static void тыВпереди(BoryaEntity б) {
        double dz;
        ServerWorld мир = (ServerWorld)б.getWorld();
        HomeMemory.Дом дом = б.дом().дом();
        ServerPlayerEntity ты = мир.getServer().getPlayerManager().getPlayerList().stream().findFirst().orElse(null);
        if (дом == null || ты == null || !б.домойПоКнопке()) {
            return;
        }
        double dx = дом.x() - б.getX();
        double до = Math.hypot(dx, dz = дом.z() - б.getZ());
        if (до < 40.0) {
            return;
        }
        int x = (int)Math.floor(б.getX() + dx / до * 30.0);
        int z = (int)Math.floor(б.getZ() + dz / до * 30.0);
        block0: for (int r = 0; r <= 6; ++r) {
            for (int ax = -r; ax <= r; ++ax) {
                for (int az = -r; az <= r; ++az) {
                    мир.getChunk(x + ax >> 4, z + az >> 4);
                    BlockPos к = new BlockPos(x + ax, ПроверкаДомИд.земля(мир, x + ax, z + az), z + az);
                    if (!мир.getFluidState(к).isEmpty() || !мир.getFluidState(к.down()).isEmpty()) continue;
                    x += ax;
                    z += az;
                    break block0;
                }
            }
        }
        float поворот = (float)Math.toDegrees(Math.atan2(-(б.getX() - ((double)x + 0.5)), б.getZ() - ((double)z + 0.5)));
        ты.teleport(мир, (double)x + 0.5, (double)ПроверкаДомИд.земля(мир, x, z), (double)z + 0.5, поворот, 0.0f);
    }

    private static void когдаУшёл(BoryaEntity б) {
        if (!б.isAlive()) {
            return;
        }
        ServerPlayerEntity ты = ((ServerWorld)б.getWorld()).getServer().getPlayerManager().getPlayerList().stream().findFirst().orElse(null);
        if (б.домойПоКнопке() && ты != null && (double)б.distanceTo((Entity)ты) > 65.0) {
            ПроверкаДомИд.тыВпереди(б);
            return;
        }
        Проверка.через(10, ПроверкаДомИд::когдаУшёл);
    }

    private static void ждатьОкно(BoryaEntity б) {
        if (!б.isAlive()) {
            return;
        }
        if (!Teleport.окноОткрыто(б)) {
            Проверка.через(5, ПроверкаДомИд::ждатьОкно);
            return;
        }
        Проверка.через(40, кто -> {
            ServerWorld мир = (ServerWorld)кто.getWorld();
            int x = 4575;
            кто.requestTeleport((double)x + 0.5, ПроверкаДомИд.земля(мир, x, -3100), -3099.5);
            ПроверкаДомИд.загон(кто);
            кто.flip("ходить за мной", true);
        });
    }

    private static void бьёт(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        MobEntity з = (MobEntity)EntityType.ZOMBIE.create((World)мир);
        int x = б.getBlockX() - 2;
        int z = б.getBlockZ();
        з.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаДомИд.земля(мир, x, z), (double)z + 0.5, 0.0f, 0.0f);
        з.setPersistent();
        мир.spawnEntity((Entity)з);
        б.damage(б.getDamageSources().mobAttack((LivingEntity)з), 2.0f);
    }

    private static void вооружить(BoryaEntity б) {
        б.bag().setStack(0, new ItemStack((ItemConvertible)Items.DIAMOND_SWORD));
        б.equipStack(EquipmentSlot.HEAD, new ItemStack((ItemConvertible)Items.DIAMOND_HELMET));
        б.equipStack(EquipmentSlot.CHEST, new ItemStack((ItemConvertible)Items.DIAMOND_CHESTPLATE));
        б.equipStack(EquipmentSlot.LEGS, new ItemStack((ItemConvertible)Items.DIAMOND_LEGGINGS));
        б.equipStack(EquipmentSlot.FEET, new ItemStack((ItemConvertible)Items.DIAMOND_BOOTS));
    }

    private static void вПруд(BoryaEntity б) {
        BlockPos ц;
        ServerWorld мир = (ServerWorld)б.getWorld();
        int bx = б.getBlockX();
        int bz = б.getBlockZ();
        int y = ПроверкаДомИд.земля(мир, bx, bz + 5);
        пруд = ц = new BlockPos(bx, y, bz + 5);
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                for (int dy = -2; dy <= 3; ++dy) {
                    мир.setBlockState(ц.add(dx, dy, dz), dy < 0 ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        MobEntity первый = null;
        for (int dx : new int[]{-1, 1}) {
            MobEntity м = (MobEntity)EntityType.ZOMBIE.create((World)мир);
            int x = bx + dx;
            int z = bz - 2;
            м.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаДомИд.земля(мир, x, z), (double)z + 0.5, 0.0f, 0.0f);
            м.setPersistent();
            мир.spawnEntity((Entity)м);
            первый = первый == null ? м : первый;
        }
        б.requestTeleport((double)bx + 0.5, y - 1, (double)bz + 2.5);
        б.damage(б.getDamageSources().mobAttack(первый), 3.0f);
    }

    private static void дождь(BoryaEntity б) {
        MinecraftServer сервер = б.getWorld().getServer();
        сервер.getOverworld().setWeather(0, 24000, true, false);
        Проверка.погодаТебе(сервер, true);
    }

    private static void вЯме(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        мир.setBlockState(ЯМА_БЛОК, Blocks.COBBLESTONE.getDefaultState(), 3);
        б.постройка().положил(ЯМА_БЛОК);
        б.flip("ходить за мной", false);
        б.requestTeleport((double)ЯМА_БЛОК.getX() + 0.5, (double)ЯМА_БЛОК.getY() + 1.0, (double)ЯМА_БЛОК.getZ() + 0.5);
        б.домой();
    }

    static {
        ПУНКТЫ = List.of(new Проверка.Пункт("Иди домой: кнопка", "Нажми R.", "В колесе есть «Иди домой», кнопка не серая.", с -> ПроверкаДомИд.далеко(с, 5)), new Проверка.Пункт("Иди домой: ты стоишь рядом", "Нажми R, потом «Иди домой». Стой на месте.", "Боря говорит фразу и уходит домой, хоть ты и рядом.", с -> ПроверкаДомИд.далеко(с, 5)), new Проверка.Пункт("Иди домой: пешком, без переноса", "Нажми R, потом «Иди домой». Убеги на восток дальше 150 блоков и открой H.", "В окне H Боря идёт домой сам, не переносится.", с -> ПроверкаДомИд.далеко(с, 5)), new Проверка.Пункт("Иди домой: снова с тобой", "Нажми R, потом «Иди домой». Жди. Сцена сама поставит тебя у него на дороге.", "Боря добегает до тебя на 20 блоков и дальше домой не идёт. Он снова с тобой.", с -> ПроверкаДомИд.далеко(с, 5).через(20, ПроверкаДомИд::когдаУшёл)), new Проверка.Пункт("Иди домой: ночь, зомби", "Ночь. Нажми R, потом «Иди домой». Смотри издали.", "На дороге два зомби. Боря обходит их стороной и бежит домой.", с -> ПроверкаДомИд.далеко(с, 5).ночью().через(20, ПроверкаДомИд.послеКнопки(40, б -> {
            ПроверкаДомИд.зверь(б, (EntityType<? extends MobEntity>)EntityType.ZOMBIE, -20, 0);
            ПроверкаДомИд.зверь(б, (EntityType<? extends MobEntity>)EntityType.ZOMBIE, -24, 2);
        }))), new Проверка.Пункт("Иди домой: дождь", "Идёт дождь. Постой 10 секунд. Потом отойди на 20 блоков.", "Ты стоишь: Боря прячется под крышу рядом. Ты пошёл: он идёт за тобой.", с -> ПроверкаДомИд.далеко(с, 5).через(1, ПроверкаДомИд::дождь)), new Проверка.Пункт("Иди домой: устал, кровать по пути", "Нажми R, потом «Иди домой».", "Боря устал: ложится в кровать по дороге, отдыхает и идёт домой.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> {
            б.meters().set("энергия", 2.0);
            ServerWorld мир = (ServerWorld)б.getWorld();
            ПроверкаДомИд.кровать(мир, КРОВАТИ[2][0], ПроверкаДомИд.рельеф(мир, КРОВАТИ[2][0], КРОВАТИ[2][1]), КРОВАТИ[2][1]);
        })), new Проверка.Пункт("Иди домой: голоден", "Боря попросит еды: ответь «Нет». Потом нажми R и «Иди домой».", "Идёт домой. Зверь ближе 16 блоков: поохотится. Кругами не ходит.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> ПроверкаГолод.сытость(б, 2.5))), new Проверка.Пункт("Иди домой: застрял в загоне", "Отойди на восток дальше 60 блоков. На загон не смотри.", "Через 15–30 секунд Боря не в загоне: он ближе к дому и идёт сам.", с -> ПроверкаДомИд.далеко(с, 8).через(1, б -> {
            ПроверкаДомИд.загон(б);
            б.flip("ходить за мной", false);
            б.домой();
        })), new Проверка.Пункт("Иди домой: застрял под землёй", "Открой H: Боря в пещере под землёй. Закрой H. Смотри на землю перед собой 10 секунд. Потом отвернись на 5 секунд и повернись обратно.", "Пока смотришь, Боря не появляется. Повернулся обратно: он наверху и бежит на запад, к дому.", с -> ПроверкаДомИд.далеко(с, 8).через(1, б -> {
            ПроверкаДомИд.вПещеру(б);
            б.flip("ходить за мной", false);
            б.домой();
        }).через(3, ПроверкаДомИд::послеОкна)), new Проверка.Пункт("Окно H: перенос к тебе", "В начале Боря стоит рядом с тобой, на земле. Открой H и держи 20 секунд. Потом закрой.", "Через 2 секунды после открытия Боря в окне оказывается в загоне далеко от тебя и стоит там. Закрыл окно: через пару секунд он рядом с тобой.", с -> ПроверкаДомИд.чисто(с).домик(ДОМИК).поле(4650, -3100, 5).через(1, ПроверкаДомИд::ждатьОкно)), new Проверка.Пункт("Дома без тебя: жизнь", "Открой H и смотри минуту.", "Боря у своего дома: бродит, смотрит на коров и на солнце. Столбом не стоит.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> {
            ПроверкаДомИд.уДома(б);
            ПроверкаДомИд.зверь(б, (EntityType<? extends MobEntity>)EntityType.COW, 6, 6);
            ПроверкаДомИд.зверь(б, (EntityType<? extends MobEntity>)EntityType.COW, 8, 4);
        })), new Проверка.Пункт("Дома без тебя: ночь", "Ночь. Ляг в кровать рядом с тобой.", "Ночь пропускается. Утром открой H: Боря у своего дома.", с -> ПроверкаДомИд.чисто(с).домик(ДОМИК).кровати().поле(4650, -3100, 5).ночью().через(1, б -> {
            ПроверкаДомИд.уДома(б);
            ServerWorld мир = (ServerWorld)б.getWorld();
            ПроверкаДомИд.кровать(мир, КРОВАТИ[0][0], ПроверкаДомИд.рельеф(мир, КРОВАТИ[0][0], КРОВАТИ[0][1]), КРОВАТИ[0][1]);
        })), new Проверка.Пункт("Дома без тебя: пчела", "Открой H и смотри 30 секунд.", "Боря у своего дома. Через 2 секунды рядом с ним появляется пчела. Он пугается и убегает от неё. Потом возвращается к дому. Пока пчела там, пугается снова.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> {
            ПроверкаДомИд.уДома(б);
            ПроверкаДомИд.пчелаПослеОкна(б);
        })), new Проверка.Пункт("Дома без тебя: дождь", "Идёт дождь. Открой H.", "Боря сидит в доме или под крышей. По двору не бегает.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> {
            ПроверкаДомИд.уДома(б);
            ПроверкаДомИд.дождь(б);
        })), new Проверка.Пункт("Дом: кровать в поле на одну ночь", "Ночь. Ляг в кровать и проспи до утра. Утром нажми F9.", "F9 показывает дом Бори на прежнем месте, а не у этих кроватей.", с -> ПроверкаДомИд.далеко(с, 5).ночью().через(1, б -> {
            ServerWorld мир = (ServerWorld)б.getWorld();
            ПроверкаДомИд.кровать(мир, КРОВАТИ[0][0], ПроверкаДомИд.рельеф(мир, КРОВАТИ[0][0], КРОВАТИ[0][1]), КРОВАТИ[0][1]);
            ПроверкаДомИд.кровать(мир, КРОВАТИ[1][0], ПроверкаДомИд.рельеф(мир, КРОВАТИ[1][0], КРОВАТИ[1][1]), КРОВАТИ[1][1]);
        })), new Проверка.Пункт("Дом: переезд за две ночи", "Новый домик стоит на суше в 16 блоках слева позади тебя. Проспи в нём две ночи подряд. После каждой нажми F9. Вторую ночь можно ускорить: /time add 12000.", "После первой ночи дом Бори старый. После второй: этот новый.", с -> {
            с.домик(НОВЫЙ);
            ПроверкаДомИд.чисто(с).домик(ДОМИК).поле(4650, -3100, 5).ночью().через(1, б -> {
                ServerWorld мир = (ServerWorld)б.getWorld();
                int y = ПроверкаДомИд.рельеф(мир, НОВЫЙ.getX(), НОВЫЙ.getZ());
                ПроверкаДомИд.кровать(мир, НОВЫЙ.getX() - 1, y, НОВЫЙ.getZ());
                ПроверкаДомИд.кровать(мир, НОВЫЙ.getX() + 1, y, НОВЫЙ.getZ());
                ПроверкаДомИд.обжить(мир, НОВЫЙ);
                Presence.of(мир).побыть(с.ты.getUuid(), ДОМИК.withY(y), 600.0, мир.getTime() - 80000L);
            });
        }), new Проверка.Пункт("Иди домой: злится", "Нажми R, потом «Иди домой».", "Боря зол: говорит злую фразу и всё равно идёт домой.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> б.обиделсяДо(б.getWorld().getTime() + 2400L))), new Проверка.Пункт("Иди домой: без сил", "Нажми R, потом «Иди домой».", "Боря без сил: говорит усталую фразу и идёт домой шагом.", с -> ПроверкаДомИд.далеко(с, 5).через(1, б -> б.meters().set("энергия", 1.0))), new Проверка.Пункт("Злые вокруг Бори без тебя", "Ночь. Открой H и смотри 2 минуты.", "Вокруг его дома появляются зомби, скелеты, пауки.", с -> ПроверкаДомИд.далеко(с, 5).ночью().через(1, ПроверкаДомИд::уДома)), new Проверка.Пункт("Иди домой: зомби бьёт, есть меч", "Ночь. Нажми R, потом «Иди домой».", "Зомби бьёт Борю. У Бори меч: он отбивается и идёт домой.", с -> {
            Проверка.Сцена сц = ПроверкаДомИд.далеко(с, 5);
            OpenSkills.открыть("borya", "бой");
            for (String н : List.of("м1", "м2", "м3", "м4", "б1", "б2", "б3")) {
                OpenSkills.открыть("fight", н);
            }
            сц.ночью().через(1, ПроверкаДомИд::вооружить).через(20, ПроверкаДомИд.послеКнопки(40, ПроверкаДомИд::бьёт));
        }), new Проверка.Пункт("Иди домой: зомби сбил в воду", "Нажми R, потом «Иди домой».", "Зомби сбивает Борю в пруд. Он вылезает на берег подальше от зомби.", с -> ПроверкаДомИд.далеко(с, 5).через(20, ПроверкаДомИд.послеКнопки(40, ПроверкаДомИд::вПруд))), new Проверка.Пункт("Дом: свой блок в яме", "Стой на месте и смотри на яму перед собой. Жди минуту.", "Боря в яме на своём блоке. Он вылезает, ломает блок с края ямы и остаётся наверху. В яме не сидит.", с -> ПроверкаДомИд.чисто(с).домик(ДОМИК).поле(ПроверкаДомИд.ЯМА_БЛОК.getX() + 7, ПроверкаДомИд.ЯМА_БЛОК.getZ(), 7).через(1, ПроверкаДомИд::вЯме)), new Проверка.Пункт("Иди домой: скелет стреляет", "Нажми R, потом «Иди домой». Смотри Боре вслед.", "Справа стоит скелет. В Борю дважды попадает стрела. Он не останавливается и бежит дальше домой.", с -> ПроверкаДомИд.далеко(с, 5).через(20, ПроверкаДомИд.послеКнопки(10, ПроверкаДомИд::когдаБежит))), new Проверка.Пункт("Течение: пещерный ручей", "Стой на месте и смотри вниз по ручью.", "Ты в пещере у истока ручья, Боря внизу. Примерно за 20 секунд он поднимается к тебе по ручью, против течения.", с -> {
            Проверка.Сцена сц = ПроверкаДомИд.чисто(с).домик(ДОМИК).поле(4650, -3100, 5).заТобой();
            сц.через(1, б -> ПроверкаДомИд.вРучей(сц, б));
        }), new Проверка.Пункт("Иди домой: под землёй, ты не смотришь", "Ты стоишь спиной к Боре, он в пещере под землёй. Подожди 5 секунд и повернись назад.", "Боря уже наверху и бежит на запад, к дому. На месте не стоит.", с -> {
            Проверка.Сцена сц = ПроверкаДомИд.далеко(с, 8);
            сц.через(1, б -> {
                сц.ты.teleport((ServerWorld)б.getWorld(), сц.ты.getX(), сц.ты.getY(), сц.ты.getZ(), -90.0f, 0.0f);
                сц.ты.setHeadYaw(-90.0f);
                ПроверкаДомИд.вПещеру(б);
                б.flip("ходить за мной", false);
                б.домой();
            });
        }));
        ЯМА_БЛОК = new BlockPos(4422, 65, -3109);
    }
}

