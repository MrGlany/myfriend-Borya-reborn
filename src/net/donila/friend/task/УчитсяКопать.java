/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Получил;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class УчитсяКопать
implements Task {
    static final int RANK = 12;
    static final int СМОТРЕТЬ = 15;
    static final int ДОЛЬШЕ = 600;
    private Шаг шаг = Шаг.ДОСТАЁТ;
    private PlayerEntity ты;
    private int с;
    private boolean кончил;
    private boolean научился;
    private boolean окно;
    private Vec3d рука;
    public static volatile int эффектов;

    @Override
    public String name() {
        return "учится копать";
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.ДОСТАЁТ ? "достаёт кирку хозяйки" : "научился копать";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world;
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        if (!Кирка.пораУчиться() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        PlayerEntity ты = Кирка.ты(мир, who, 20.0);
        return Кирка.вместе(мир, who, ты) && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && who.isOnGround() && !who.isTouchingWater();
    }

    @Override
    public void begin(BoryaEntity who) {
        PlayerEntity playerEntity;
        this.шаг = Шаг.ДОСТАЁТ;
        this.с = who.age;
        this.кончил = false;
        this.научился = false;
        this.окно = false;
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            playerEntity = Кирка.ты(мир, who, 28.0);
        } else {
            playerEntity = null;
        }
        this.ты = playerEntity;
        who.stop();
        ItemStack кирка = УчитсяКопать.найтиКирку(who);
        if (!кирка.isEmpty()) {
            Inventory inventory;
            ItemStack вПравой = who.getMainHandStack();
            if (!вПравой.isEmpty() && (inventory = who.bag()) instanceof SimpleInventory) {
                SimpleInventory мешок = (SimpleInventory)inventory;
                ItemStack не = мешок.addStack(вПравой.copy());
                who.setStackInHand(Hand.MAIN_HAND, не.isEmpty() ? ItemStack.EMPTY : не);
            }
            who.showOffhand(this, кирка);
            who.показывать(true);
        }
        this.рука = УчитсяКопать.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
        McFriend.LOGGER.info("Боря: учёба кирке — достаю кирку {}", (кирка.isEmpty() ? "(кирки нет)" : кирка.getName().getString()));
    }

    static ItemStack найтиКирку(BoryaEntity who) {
        ItemStack люба = ItemStack.EMPTY;
        if (КиркаХозяйки.она(who.getMainHandStack())) {
            return who.getMainHandStack();
        }
        if (who.getMainHandStack().getItem() instanceof PickaxeItem) {
            люба = who.getMainHandStack();
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (КиркаХозяйки.она(s)) {
                return s;
            }
            if (!люба.isEmpty() || !(s.getItem() instanceof PickaxeItem)) continue;
            люба = s;
        }
        return люба;
    }

    static Vec3d гдеРука(BoryaEntity who) {
        float угол = who.bodyYaw * ((float)Math.PI / 180);
        double вперёд = 0.55;
        double влево = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)угол) * вперёд + (double)MathHelper.cos((float)угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)угол) * вперёд + (double)MathHelper.sin((float)угол) * влево);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил) {
            return;
        }
        if (who.age - this.с > 600) {
            this.кончил = true;
            return;
        }
        who.eyes().смотреть(this.рука, false);
        if (this.шаг == Шаг.ДОСТАЁТ) {
            if (who.age - this.с >= 15) {
                this.научиться(who);
            }
            return;
        }
        if (!who.bubble().моя(this)) {
            this.открытьОкно(who);
            this.кончил = true;
        }
    }

    private void научиться(BoryaEntity who) {
        World world;
        this.шаг = Шаг.ГОВОРИТ;
        if (!Кирка.умеет()) {
            ServerPlayerEntity игрок;
            if (MineProgress.показСтенки() == null || MineProgress.показУзлы() == null) {
                MineProgress.показать(List.of(), List.of("к1"));
            }
            MineProgress.плюсУровень();
            игрок = this.ты instanceof ServerPlayerEntity ? (ServerPlayerEntity)this.ты : null;
            if (игрок != null && ServerPlayNetworking.canSend(игрок, ОкноШахты.TYPE)) {
                MineProgress.ждатьПервоеКопание();
            }
        }
        this.научился = true;
        world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        }
        who.показалУровень();
        if (this.ты != null) {
            this.ты.sendMessage((Text)Text.translatable((String)"mcfriend.mine.level", (Object[])new Object[]{MineProgress.уровень()}), true);
            this.ты.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0f, 1.0f);
            this.ты.playSoundToPlayer((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 0.8f, 1.0f);
            this.ты.sendMessage((Text)Text.translatable((String)"mcfriend.mine.learned").formatted(Formatting.GREEN), false);
        }
        ++эффектов;
        McFriend.LOGGER.info("Боря: учёба кирке — как новый уровень: искры, звук, строка «уровень шахты {}», зелёная надпись", MineProgress.уровень());
        McFriend.LOGGER.info("Боря: учёба кирке — научился копать: «Деревянная кирка» открыта, уровень шахты {}, вместе {} мин, руды {}", new Object[]{MineProgress.уровень(), MineProgress.вместеВШахте() / 1200L, MineProgress.рудыУчёбы()});
        if (!Remark.сказать(who, Lines.ШАХТА_НАУЧИЛСЯ, this)) {
            this.открытьОкно(who);
            this.кончил = true;
        }
    }

    private void открытьОкно(BoryaEntity who) {
        if (this.окно) {
            return;
        }
        this.окно = true;
        who.кирка().окноЖдёт = false;
        УчитсяКопать.послатьОкно(this.ты);
    }

    static void послатьОкно(PlayerEntity ты) {
        ServerPlayerEntity игрок;
        if (ты instanceof ServerPlayerEntity && ServerPlayNetworking.canSend((ServerPlayerEntity)(игрок = (ServerPlayerEntity)ты), ОкноШахты.TYPE)) {
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)new ОкноШахты());
            McFriend.LOGGER.info("Боря: учёба кирке — окно шахты у тебя");
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        who.clearOffhand(this);
        who.инструментДля(Blocks.COAL_ORE.getDefaultState());
        Gaze.отпустить(who, this.рука);
        if (this.научился && !this.окно) {
            who.кирка().окноЖдёт = true;
        }
        this.ты = null;
        this.рука = null;
    }

    private static enum Шаг {
        ДОСТАЁТ,
        ГОВОРИТ;

    }
}

