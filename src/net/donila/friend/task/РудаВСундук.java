/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class РудаВСундук
implements Task {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    static final int НЕТ_СУНДУКА = 200;
    static final double ДАЛЬ = 64.0;
    static final int ДОЙТИ = 1200;
    static final int У_СУНДУКА = 10;
    static final int СУНДУКОВ = 4;
    private BlockPos решено;
    private long смотрелВ = -4611686018427387904L;
    private boolean кончил;
    private BlockPos сундук;
    private ContainerVisit открыт;
    private ServerWorld plannedWorld;
    private int шаг;
    private long паузаДо;
    private long с;
    private int trip = -1;
    private int послалВ = -1073741824;
    private int сундуков;
    private int положено;

    @Override
    public String name() {
        return "кладёт руду в сундук";
    }

    @Override
    public String doing() {
        return this.сундук == null ? "" : "сундук " + this.сундук.toShortString();
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world;
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        if (!Кирка.умеет() || who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        Task сейчас = who.tasks().current();
        if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle)) {
            return false;
        }
        long t = мир.getTime();
        if (plannedWorld != мир) {
            plannedWorld = мир;
            this.решено = null;
            this.смотрелВ = -4611686018427387904L;
        }
        if (t - this.смотрелВ < 40L) {
            return this.решено != null;
        }
        this.смотрелВ = t;
        this.решено = null;
        if (who.дом().дом() == null || !who.запасБлоков().уСвоегоДома(who) || РудаВСундук.нести(who).isEmpty()) {
            return false;
        }
        this.решено = РудаВСундук.сундук(who, мир);
        if (this.решено == null) {
            this.смотрелВ = t + 200L;
        }
        return this.решено != null;
    }

    static Map<Item, Integer> нести(BoryaEntity who) {
        LinkedHashMap<Item, Integer> есть = new LinkedHashMap<Item, Integer>();
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty()) continue;
            if (ПодЗемлёй.рудное(s) || who.кирка().своя(who, s.getItem()) > 0)
                есть.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        есть.replaceAll((item, amount) -> ПодЗемлёй.рудное(new ItemStack(item))
                ? amount : Math.min(amount, who.кирка().своя(who, item)));
        есть.replaceAll((что, n) -> n - who.подЗемлёй().твоей((Item)что));
        есть.values().removeIf(n -> n <= 0);
        ЖелезныеВещи.оставитьСебе(who, есть);
        return есть;
    }

    static BlockPos сундук(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 88.0) {
            return null;
        }
        Map<Item, Integer> руда = РудаВСундук.нести(who);
        if (руда.isEmpty()) {
            return null;
        }
        int cx = MathHelper.floor((double)дом.x());
        int cz = MathHelper.floor((double)дом.z());
        BlockPos лучший = null;
        int лучшийРод = Integer.MAX_VALUE;
        double ближе = 4096.0;
        for (BlockPos p : net.donila.friend.box.Сундуки.вРядом(мир, cx, cz, 24, дом.низ() - 1, дом.верх() + 1)) {
            int род;
            Inventory ящик;
            double d;
            if (Box.trapped((World)мир, p) || !BoryaBed.вДоме(дом, p)
                || (d = who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)p))) > 4096.0
                || (ящик = ChestKnowledge.remembered(who, мир, p)) == null
                || !РудаВСундук.местоЕсть(ящик, руда)
                || (род = РудаВСундук.род(ящик, руда)) >= лучшийРод && (род != лучшийРод || !(d < ближе))) {
                continue;
            }
            лучший = p.toImmutable();
            лучшийРод = род;
            ближе = d;
        }
        if(лучший==null)for(BlockPos p:SophisticatedStock.nearHome(who,мир)) {
            if(who.squaredDistanceTo(Vec3d.ofCenter(p))>4096.0)continue;
            Inventory known=ChestKnowledge.remembered(who,мир,p);
            if(known!=null && местоЕсть(known,руда))return p;
        }
        return лучший;
    }

    static int род(Inventory ящик, Map<Item, Integer> руда) {
        int род = 2;
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack s = ящик.getStack(i);
            if (s.isEmpty()) continue;
            if (руда.containsKey(s.getItem())) {
                return 0;
            }
            if (!ПодЗемлёй.рудное(s)) continue;
            род = 1;
        }
        return род;
    }

    static boolean местоЕсть(Inventory ящик, Map<Item, Integer> руда) {
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack s = ящик.getStack(i);
            if (!s.isEmpty() && (!руда.containsKey(s.getItem()) || s.getCount() >= s.getMaxCount())) continue;
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null || who.getWorld() != plannedWorld;
        this.сундук = this.решено;
        this.решено = null;
        this.шаг = 0;
        this.с = who.getWorld().getTime();
        this.trip = -1;
        this.послалВ = -1073741824;
        this.сундуков = 1;
        this.положено = 0;
        if (!this.кончил) {
            McFriend.LOGGER.info("Боря: дома — несу руду в сундук {}: {}", this.сундук.toShortString(), РудаВСундук.нести(who));
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld) || world != plannedWorld) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        if (!BehaviorMining.canChange(мир, this.сундук) || !Лишнее.цел(мир,this.сундук)) {
            this.дальше(who, мир);
            return;
        }
        if (this.шаг == 0) {
            double dz;
            double dx = who.getX() - ((double)this.сундук.getX() + 0.5);
            if (Math.hypot(dx, dz = who.getZ() - ((double)this.сундук.getZ() + 0.5)) <= 1.8 && Math.abs(who.getY() - (double)this.сундук.getY()) < 2.5) {
                this.стоп(who);
                this.открыт = ContainerVisit.openHome(мир, this.сундук, who);
                if (this.открыт == null) { this.дальше(who, мир); return; }
                Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
                this.шаг = 1;
                this.паузаДо = сейчас + 10L;
                return;
            }
            if (сейчас - this.с > 1200L) {
                McFriend.LOGGER.info("Боря: дома — до сундука {} с рудой не дошёл", this.сундук.toShortString());
                this.кончил = true;
                return;
            }
            if (who.age - this.послалВ >= 20) {
                this.послалВ = who.age;
                if (who.WalkTo(this.сундук)) {
                    this.trip = who.trip();
                }
            }
            return;
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
        if (сейчас < this.паузаДо) {
            return;
        }
        if (this.шаг == 1) {
            int n=0;
            if(this.открыт!=null) {
                if(this.открыт.modded()) {
                    Map<Item,Integer> counts=нести(who);
                    for(int i=0;i<who.bag().size();i++) {
                        ItemStack stack=who.bag().getStack(i);
                        if(stack.isEmpty())continue;
                        Item item=stack.getItem();int count=Math.min(stack.getCount(),counts.getOrDefault(item,0));
                        if(count<=0)continue;
                        int moved=(int)this.открыт.deposit(who,i,count);
                        if(moved>0){counts.put(item,counts.get(item)-moved);who.кирка().отдал(item,moved);n+=moved;}
                    }
                } else {
                    Inventory ящик=this.открыт.inventory(who);if(ящик!=null)n=положить(who,ящик);
                }
            }
            this.положено += n;
            McFriend.LOGGER.info("Боря: дома — положил руду в сундук {}: {} шт.", this.сундук.toShortString(), n);
            who.swingHand(Hand.MAIN_HAND);
            this.шаг = 2;
            this.паузаДо = сейчас + 10L;
            return;
        }
        this.закрыть();
        this.дальше(who, мир);
    }

    private void дальше(BoryaEntity who, ServerWorld мир) {
        this.закрыть();
        if (this.сундуков >= 4 || РудаВСундук.нести(who).isEmpty()) {
            this.кончил = true;
            return;
        }
        BlockPos другой = РудаВСундук.сундук(who, мир);
        if (другой == null || другой.equals(this.сундук)) {
            this.кончил = true;
            return;
        }
        this.сундук = другой;
        ++this.сундуков;
        this.шаг = 0;
        this.с = мир.getTime();
        this.послалВ = -1073741824;
    }

    static int положить(BoryaEntity who, Inventory ящик) {
        Map<Item, Integer> нести = РудаВСундук.нести(who);
        Inventory мешок = who.bag();
        int положил = 0;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack кладу;
            ItemStack не;
            int сколько;
            int легло;
            Integer можно;
            ItemStack s = мешок.getStack(i);
            Integer n = можно = s.isEmpty() ? null : нести.get(s.getItem());
            if (можно == null || можно <= 0 || (легло = (сколько = Math.min(можно, s.getCount())) - (не = HopperBlockEntity.transfer((Inventory)мешок, (Inventory)ящик, (ItemStack)(кладу = s.copyWithCount(сколько)), (Direction)Direction.UP)).getCount()) <= 0) continue;
            s.decrement(легло);
            мешок.setStack(i, s.isEmpty() ? ItemStack.EMPTY : s);
            нести.put(кладу.getItem(), можно - легло);
            who.кирка().отдал(кладу.getItem(), легло);
            положил += легло;
        }
        ящик.markDirty();
        мешок.markDirty();
        return положил;
    }

    private void стоп(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
    }

    private void закрыть() {
        if (this.открыт != null) {
            this.открыт.close();
            this.открыт = null;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || who.getWorld() != plannedWorld;
    }

    @Override
    public void end(BoryaEntity who) {
        this.стоп(who);
        this.закрыть();
        this.сундук = null;
        this.смотрелВ = who.getWorld().getTime();
    }
}

