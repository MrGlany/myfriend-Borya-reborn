package net.donila.friend.task;

import java.util.List;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.build.Стройки;
import net.donila.friend.build.Чертёж;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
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
import net.minecraft.world.chunk.WorldChunk;

/** Боря строит фарму, дом или торговую зону из ресурсов, принесённых в сундук. */
public final class Строит implements Task {
    private long идтиДо = -1L;
    private long спросилВ = -4611686018427387904L;
    private long искалВ = -4611686018427387904L;
    private int trip = -1;
    private long следующая = -1L;
    private long проверкаВ = -1L;
    private int починок;
    private long искалСундукВ = -4611686018427387904L;
    private Item найденПредмет;
    private BlockPos найденГде;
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
            && who.age - pauseUntil >= 0 && !who.isSleeping() && !who.вОбмороке() && !who.ordered()
            && Поесть.сытость(who) >= 2.0;
    }

    private static boolean eligible(BoryaEntity who, ServerWorld world, Проект project) {
        if (project == null || project.хозяин() == null || !project.хозяин().equals(who.хозяин())
                || !project.inDimension(world.getRegistryKey().getValue().toString())
                || !world.isChunkLoaded(project.место())) return false;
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
        who.строить(true);
        // Пока строим — не прокапываем поставленные блоки. Иначе Боря
        // прокладывал дорогу сквозь собственные брёвна и стены (issue #5).
        who.копатьЗаБлоками(true);
        this.trip = -1;
        this.идтиДо = -1L;
        this.проверкаВ = -1L;
        this.починок = 0;
        this.найденПредмет = null;
        this.найденГде = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.active = null;
        who.строить(false);
        who.копатьЗаБлоками(false);
        stopOwned(who);
        this.trip = -1;
        this.проверкаВ = -1L;
        this.починок = 0;
        this.найденПредмет = null;
        this.найденГде = null;
    }

    private void stopOwned(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip && !who.ordered() && !who.fleeing() && !who.выбирается()) who.stop();
    }

    @Override
    public boolean done(BoryaEntity who) {
        // Совсем голодный Боря бросает стройку и идёт есть; при сытости 3
        // и выше стройка важнее, как и просили в issue #5.
        return !(who.getWorld() instanceof ServerWorld world) || active != who.стройки().первый()
                || !eligible(who, world, active) || who.age - pauseUntil < 0 || Поесть.сытость(who) < 2.0;
    }

    @Override
    public void tick(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        Проект проект = who.стройки().первый();
        if (проект != active || !eligible(who, мир, проект)) return;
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
            int сломан = this.первыйСломанный(мир, проект, элементы);
            if (сломан >= 0) {
                if (this.починок++ >= 4) {
                    pause(who);
                } else {
                    проект.шаг(сломан);
                }
                return;
            }
            this.готово(who, мир, проект);
            return;
        }
        BlockPos центр = проект.место().up();
        Чертёж.Элемент э = элементы.get(проект.шаг());
        BlockPos где = проект.место().add(э.смещение());
        if (!BoryaAccess.canModify(мир, проект.хозяин(), где)) { pause(who); return; }
        // Ставим только то, до чего реально дотягивается рука (4.5 блока).
        // Раньше проверялось расстояние до центра стройки, поэтому Боря
        // «как в креативе» ставил блоки через шесть блоков от себя.
        if (!(who.squaredDistanceTo(Vec3d.ofCenter(где)) <= 20.25)) {
            if (this.trip < 0 || who.trip() != this.trip || сейчас > this.идтиДо) {
                if (сейчас < this.идтиДо && this.trip < 0) return;
                boolean accepted = who.WalkTo(где);
                this.trip = accepted ? who.trip() : -1;
                this.идтиДо = сейчас + (accepted ? 600L : 20L);
            }
            return;
        }
        if (!(who.squaredDistanceTo(Vec3d.ofCenter(центр)) <= 36.0)) {
            if (this.trip < 0 || who.trip() != this.trip || сейчас > this.идтиДо) {
                if (сейчас < this.идтиДо && this.trip < 0) return;
                boolean accepted = who.WalkTo(центр);
                this.trip = accepted ? who.trip() : -1;
                this.идтиДо = сейчас + (accepted ? 600L : 20L);
            }
            return;
        }
        if (сейчас < this.следующая) {
            return;
        }
        this.следующая = сейчас + (BuildSkills.скорость() ? 4L : 8L);
        // Сравниваем тип блока, а не точное состояние: у забора меняются
        // соединения, у пшеницы — возраст, у грядки — влажность. Иначе
        // готовые блоки считались бы «непоставленными».
        if (matches(мир.getBlockState(где), э.состояние())) {
            проект.шаг(проект.шаг() + 1);
            return;
        }
        Inventory ящик = this.ящикДля(мир, проект, э.ресурс());
        if (э.ресурс() != null && !this.естьРесурс(who, мир, проект, ящик, э.ресурс())) {
            pause(who);
            return;
        }
        Inventory source = materialSlot(ящик, э.ресурс()) >= 0 ? ящик : who.bag();
        if (!placeElement(мир, где, э, source)) {
            pause(who);
            return;
        }
        who.swingHand(Hand.MAIN_HAND);
        мир.playSound(null, где, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 0.3f, 0.9f);
        Placed.of(мир).отметить(где);
        проект.шаг(проект.шаг() + 1);
    }

    private static boolean matches(BlockState actual, BlockState expected) {
        return actual.getBlock() == expected.getBlock()
                && (!(expected.getBlock() instanceof DoorBlock) || actual.get(DoorBlock.HALF) == expected.get(DoorBlock.HALF));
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

    /** Called only after the explicit order's permission and reach checks. */
    static boolean placeElement(ServerWorld world, BlockPos pos, Чертёж.Элемент element, Inventory source) {
        if (!BehaviorMining.canChange(world, pos)) return false;
        BlockState before = world.getBlockState(pos);
        BlockState expected = element.состояние();
        if (matches(before, expected)) return true;
        if (before.hasBlockEntity() || (Placed.of(world).есть(pos) && !before.isAir())) return false;
        if (!before.isReplaceable() && !(element.y() == 0 && СтройкаКоманда.природное(before))) return false;
        if (!expected.canPlaceAt(world, pos)) return false;
        int slot = materialSlot(source, element.ресурс());
        if (element.ресурс() != null && slot < 0) return false;
        if (!world.setBlockState(pos, expected, 3) || !matches(world.getBlockState(pos), expected)) return false;
        if (slot >= 0) {
            if (element.ресурс() == Items.WATER_BUCKET) source.setStack(slot, new ItemStack(Items.BUCKET));
            else source.removeStack(slot, 1);
            source.markDirty();
        }
        return true;
    }

    /** First missing or unverifiable block; unloaded is not completed. */
    static int первыйСломанный(ServerWorld мир, Проект проект, List<Чертёж.Элемент> элементы) {
        for (int i = 0; i < элементы.size(); ++i) {
            Чертёж.Элемент э = элементы.get(i);
            BlockPos где = проект.место().add(э.смещение());
            if (!BehaviorMining.canChange(мир, где) || !matches(мир.getBlockState(где), э.состояние())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Сундук для текущего блока: сначала тот, что запомнил /строй, потом
     * любой nearby сундук с нужным предметом. Раньше Боря смотрел только
     * в один сундук и говорил «пусто», хотя материалы лежали в соседнем.
     */
    private Inventory ящикДля(ServerWorld мир, Проект проект, Item item) {
        Inventory основной = !net.donila.friend.net.BoryaAccess.canModify(мир, проект.хозяин(), проект.сундук()) ? null : Строит.сундук(мир, проект.сундук());
        if (item == null || Строит.счёт(основной, item) > 0) {
            return основной;
        }
        if (this.найденГде != null && this.найденПредмет == item && net.donila.friend.net.BoryaAccess.canModify(мир, проект.хозяин(), this.найденГде)) {
            Inventory кэш = Строит.сундук(мир, this.найденГде);
            if (Строит.счёт(кэш, item) > 0) {
                return кэш;
            }
        }
        long сейчас = мир.getTime();
        if (сейчас - this.искалСундукВ < 20L) {
            return основной;
        }
        this.искалСундукВ = сейчас;
        int даль = BuildSkills.склад() ? 32 : 20;
        BlockPos где = Строит.гдеЕсть(мир, проект, даль, item);
        if (где != null) {
            this.найденГде = где;
            this.найденПредмет = item;
            return Строит.сундук(мир, где);
        }
        return основной;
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
        this.починок = 0;
        this.найденПредмет = null;
        this.найденГде = null;
    }

    private static Inventory сундук(ServerWorld мир, BlockPos где) {
        return net.donila.friend.box.Box.at(мир, где);
    }

    private boolean естьРесурс(BoryaEntity who, ServerWorld мир, Проект проект, Inventory ящик, Item item) {
        if (Строит.счёт(ящик, item) > 0 || Строит.счёт(who.bag(), item) > 0) {
            return true;
        }
        if (!BuildSkills.сам()) {
            if (мир.getTime() - this.спросилВ > 600L) {
                this.спросилВ = мир.getTime();
                Remark.сказать(who, Lines.СТРОЙ_ДАЙ, null);
            }
            return false;
        }
        if (мир.getTime() - this.искалВ < 20L) {
            return false;
        }
        this.искалВ = мир.getTime();
        return this.добыть(who, мир, проект, item);
    }

    private boolean добыть(BoryaEntity who, ServerWorld мир, Проект проект, Item item) {
        var returns = who.снаряжение().returns();
        if (!returns.hasRoom()) return false;
        if (item == Items.OAK_PLANKS && Строит.счёт(who.bag(), Items.OAK_LOG) > 0) {
            if (!Строит.потратить(who.bag(), Items.OAK_LOG, 1)) return false;
            returns.storeProduced(who, new ItemStack(Items.OAK_PLANKS, 4));
            return Строит.счёт(who.bag(), item) > 0;
        }
        Block блок = Строит.блокДля(item);
        if (блок != null) {
            BlockPos центр = who.getBlockPos();
            Placed отметки = Placed.of(мир);
            for (int dx = -8; dx <= 8; ++dx) {
                for (int dy = -4; dy <= 4; ++dy) {
                    for (int dz = -8; dz <= 8; ++dz) {
                        BlockPos где = центр.add(dx, dy, dz);
                        if (!net.donila.friend.net.BoryaAccess.canModify(мир, проект.хозяин(), где)) {
                            continue;
                        }
                        if (мир.getBlockState(где).getBlock() != блок || отметки.есть(где)) {
                            continue;
                        }
                        if (who.squaredDistanceTo(Vec3d.ofCenter(где)) > 20.25) continue;
                        BlockState state = мир.getBlockState(где);
                        who.инструментДля(state);
                        if (!OrderHarvest.harvest(who, мир, проект.хозяин(), где, state, null)) continue;
                        who.swingHand(Hand.MAIN_HAND);
                        return Строит.счёт(who.bag(), item) > 0;
                    }
                }
            }
        }
        int даль = BuildSkills.склад() ? 32 : 20;
        BlockPos где = Строит.гдеЕсть(мир, проект, даль, item);
        if (где == null) {
            return false;
        }
        Inventory ящик = Строит.сундук(мир, где);
        // A water bucket is transported intact, not consumed as if already poured.
        if (ящик == null) return false;
        net.donila.friend.box.Box.move(ящик, who.bag(), stack -> stack.isOf(item), 1);
        return Строит.счёт(who.bag(), item) > 0;
    }

    /**
     * Ищет ближайший загруженный сундук/бочку с нужным предметом. Раньше
     * здесь перебирались все 30 тысяч клеток вокруг стройки и на каждой
     * звался Box.at (2-3 чтения блока). Теперь идём по готовому списку
     * блок-сущностей загруженных кусков — их в разы меньше.
     */
    private static BlockPos гдеЕсть(ServerWorld мир, Проект проект, int радиус, Item item) {
        BlockPos центр = проект.место();
        int кусков = (радиус >> 4) + 1;
        int cx = центр.getX() >> 4;
        int cz = центр.getZ() >> 4;
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (int x = cx - кусков; x <= cx + кусков; ++x) {
            for (int z = cz - кусков; z <= cz + кусков; ++z) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(x, z, false);
                if (кусок == null) {
                    continue;
                }
                for (BlockPos где : кусок.getBlockEntities().keySet()) {
                    if (Math.abs(где.getX() - центр.getX()) > радиус
                        || Math.abs(где.getZ() - центр.getZ()) > радиус
                        || Math.abs(где.getY() - центр.getY()) > 6) {
                        continue;
                    }
                    Block блок = мир.getBlockState(где).getBlock();
                    if (!(блок instanceof ChestBlock) && !(блок instanceof BarrelBlock)) {
                        continue;
                    }
                    if (!net.donila.friend.net.BoryaAccess.canModify(мир, проект.хозяин(), где)) continue;
                    Inventory ящик = Строит.сундук(мир, где);
                    if (ящик == null || Строит.счёт(ящик, item) <= 0) {
                        continue;
                    }
                    double d = где.getSquaredDistance(центр);
                    if (d < ближе) {
                        ближе = d;
                        лучшее = где;
                    }
                }
            }
        }
        return лучшее;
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
