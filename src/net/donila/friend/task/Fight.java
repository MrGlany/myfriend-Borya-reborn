/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.skills.WorldSkills;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.task.Уверенность;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class Fight
implements Task {
    static final int RANK = 56;
    public static boolean всегда;
    public static final String БЕЗ_ДРАКИ = "mcfriend.без_драки";
    static final float КУЛАК = 2.0f;
    static final double ДОСТАТЬ = 2.6;
    static final int УДАР_КАЖДЫЕ = 12;
    static final int ОТХОД = 8;
    static final double НА_БОРЮ = 16.0;
    public static final double НА_ТЕБЯ = 32.0;
    static final double ДЕРЖИТ = 40.0;
    static final int НЕ_ДОСТАЛ = 200;
    static final int ПОСЛЕ_БРОСИЛ = 100;
    static final int ДЕРЖИТ_БЕЗ_ЦЕЛИ = 30;
    static final int СМЕНА_ЦЕЛИ = 20;
    private static final double ЛУК_БЛИЖЕ = 5.0;
    private static final double ЛУК_ДАЛЬШЕ = 16.0;
    private static final int ЛУК_НАТЯГ = 20;
    private static final int ЛУК_ПАУЗА = 10;
    private static final float ЛУК_РАЗБРОС = 2.0f;
    private static final float ЛУК_УРОН = 3.0f;
    private static final int ВБОК_С_ТИКА = 12;
    private static final int ВБОК_С_ТИКА_НА_СТУПЕНЬКУ = 4;
    private static final int ВБОК_ПОСЛЕ = 5;
    private static final double ВБОК_ПРЯМО = 5.0;
    private static final double ВБОК_ЗА_ТИК = 0.28;
    private static final double ХОД_ЗА_ТИК = 2.158;
    private static final double ЛУК_ВПЕРЁД = 0.5;
    private static final double ЛУК_НИЖЕ_ГЛАЗ = 0.2;
    private static final double ОТСКОК = 8.0;
    private static final int ОТСКОК_ТИКОВ = 30;
    private static final double КРИПЕР_ОПАСНО = 6.0;
    private static final double БЕГОМ_ЗА_ТИК = 0.28;
    private static final int РАЗБЕГ = 3;
    private static final int ЯМА_СМОТРИТ = 6;
    private static final int ЯМА_ВЫШЕ = 2;
    private static final double КРИПЕР_ОТБРОС = 0.5;
    private long отскокДо;
    private static final double ЩИТ_ВБЛИЗИ = 4.0;
    private static final int НЕ_К_ТЕБЕ_ПОСЛЕ = 40;
    static final int ЗАДЕВАЕТ_ОТ = 60;
    static final int ЗАДЕВАЕТ_РАЗБРОС = 40;
    static final int ФРАЗА_НЕ_ЧАЩЕ = 300;
    static final int ФРАЗА_ЧЕРЕЗ = 10;
    static final int ПЕРЕКЛЮЧЕНИЕ = 100;
    static final int ПЕРЕКЛЮЧЕНИЕ_ЗА_СПИНОЙ = 20;
    private static final Map<ServerWorld, CombatMemory> COMBAT = new HashMap<>();
    private final Map<UUID, Float> мойУрон = new HashMap<UUID, Float>();
    private final Set<UUID> pendingShots = new java.util.LinkedHashSet<>();
    private final Set<UUID> битые = new HashSet<UUID>();
    private final Set<String> группыБитых = new HashSet<String>();
    private UUID отскокСказанПро;
    private UUID щитСказанПро;
    private boolean криперРванул;
    private final Map<UUID, PersistentProjectileEntity> летятВБорю = new HashMap<UUID, PersistentProjectileEntity>();
    public static final int ИЗРЕДКА = 3;
    private MobEntity цель;
    private boolean бил;
    private boolean кончилось;
    private long сбилиВ = -1L;
    private long натягиваетС;
    private long готовВ;
    private long послалВ = -4611686018427387904L;
    private BlockPos куда;
    private BlockPos отскокКуда;
    private long отскокВ = -4611686018427387904L;
    private long вбокДо = -4611686018427387904L;
    private int вбокСторона = 1;
    private int отходит;
    private long доставалС = -1L;
    private long неБратьсяДо = -4611686018427387904L;
    private long фразаВ = -4611686018427387904L;
    private long фразаДракиВ = -1L;
    private double труднее = Double.MAX_VALUE;
    private boolean изЗаСпины;
    private long бежитЗаСпинуС = -1L;
    private long безЦелиС = -1L;
    private long задетьВ = -1L;
    private LivingEntity наКого;
    private long переключилВ = -4611686018427387904L;
    private long сменилЦельВ = -4611686018427387904L;
    private int ударов;
    private boolean доСмерти;
    static final double ОТБИВАЕТСЯ_БЛИЖЕ = 8.0;
    private static final double МИМО_РЯДОМ = 2.5;
    private static final double ТОЛПА_СЧИТАЕТ = 8.0;
    private static final double ТОЛПА_ДЕРЖИТ = 2.0;
    private static final double ТОЛПА_ДВИЖЕТСЯ = 0.02;
    private static final int ТОЛПА_ЖДЁТ = 60;
    private long толпаЖдётС = -1L;
    private static final double СПЕРЕДИ_УГОЛ = 70.0;
    private static final double СПЕРЕДИ_СЧИТАЕТ = 10.0;
    private static final double СПЕРЕДИ_ЗА_ЩИТОМ = 2.5;
    private static final int СПЕРЕДИ_ТИКОВ = 60;
    private long спередиС = -1L;
    private long спередиНеДо = -4611686018427387904L;
    private static final double ДОСТАТЬ_СВЕРХУ = 3.0;
    private static final double ПРЫЖОК_ЗАПАС = 0.15;
    private static final int ПРОМАХ_БЕЗ_ПРЫЖКА = 20;
    private static final float В_ПРЫЖКЕ = 1.5f;
    private static final int ПРЫЖОК_ТИКОВ = 16;
    private static final int ПРЫЖОК_ДО_СПУСКА = 6;
    private static final int ПРЫЖОК_ДО_ЗЕМЛИ = 12;
    private long прыгнулВ = -1L;
    private long безПрыжкаДо = -4611686018427387904L;
    private BlockPos прыгнулНа = BlockPos.ORIGIN;
    static final int ОПЫТ_ГОЛЕМ = 5;

    private void побил(MobEntity м) {
        this.битые.add(м.getUuid());
        this.группыБитых.add(Enemies.группа(м));
    }

    private void забытьБитых() {
        this.битые.clear();
        this.группыБитых.clear();
    }

    public static boolean ждалВзрыва(Entity кто, long когда) {
        return кто != null && кто.getWorld() instanceof ServerWorld world
                && memory(world).expectedExplosion(кто.getUuid(), когда);
    }

    boolean доСмерти() {
        return this.доСмерти;
    }

    private static CombatMemory memory(ServerWorld world) {
        return COMBAT.computeIfAbsent(world, ignored -> new CombatMemory());
    }

    private static boolean fighting(BoryaEntity who, Entity source) {
        return who.tasks().current() instanceof Fight || source instanceof PersistentProjectileEntity;
    }

    private static void record(MobEntity mob, net.minecraft.entity.damage.DamageSource source, float amount) {
        if (!(mob.getWorld() instanceof ServerWorld world) || !Float.isFinite(amount) || amount <= 0) return;
        CombatMemory memory = memory(world);
        if (source.getAttacker() instanceof PlayerEntity player) {
            memory.playerHit(mob.getUuid(), player.getUuid(), amount, world.getTime());
        } else if (source.getAttacker() instanceof BoryaEntity who && who != mob && fighting(who, source.getSource())) {
            memory.companionHit(mob.getUuid(), who.getUuid(), who.хозяин(), world.getTime());
            if (who.tasks().current() instanceof Fight task && source.getSource() instanceof PersistentProjectileEntity projectile) {
                task.confirmRangedHit(mob, projectile.getUuid(), amount);
            }
        }
    }

    private static PlayerEntity combatPlayer(BoryaEntity who) {
        return Threat.companionPlayer(who, 32.0);
    }

    private static float ownerDamage(BoryaEntity who, MobEntity mob) {
        if (!(who.getWorld() instanceof ServerWorld world) || mob.getWorld() != world) return 0;
        PlayerEntity player = combatPlayer(who);
        return player == null ? 0 : memory(world).damage(mob.getUuid(), player.getUuid(), world.getTime());
    }

    public static void register() {
        ServerWorldEvents.UNLOAD.register((server, world) -> COMBAT.remove(world));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> COMBAT.clear());
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            CombatMemory memory = COMBAT.get(world);
            if (memory != null && world.getTime() % 200 == 0) memory.expire(world.getTime());
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            CombatMemory memory = COMBAT.get(world);
            // Death keeps short-lived damage attribution for the concluding dialogue.
            if (memory != null && entity instanceof MobEntity
                    && entity.getRemovalReason() != Entity.RemovalReason.KILLED) memory.forget(entity.getUuid());
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, amount, blocked) -> {
            if (entity instanceof MobEntity mob) record(mob, source, amount);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof MobEntity mob) || !(mob.getWorld() instanceof ServerWorld world)) return;
            // AFTER_DAMAGE is not guaranteed for lethal blows. Capture the fatal attacker.
            if (source.getAttacker() instanceof BoryaEntity who && who != mob && fighting(who, source.getSource())) {
                memory(world).companionHit(mob.getUuid(), who.getUuid(), who.хозяин(), world.getTime());
                if (who.tasks().current() instanceof Fight task && source.getSource() instanceof PersistentProjectileEntity projectile) {
                    // Lethal damage may skip AFTER_DAMAGE; record a confirmed hit without inventing its amount.
                    task.confirmRangedHit(mob, projectile.getUuid(), 0f);
                }
            }
            CombatMemory.Credit credit = memory(world).death(mob.getUuid(), world.getTime());
            if (credit == null || !(world.getEntity(credit.companion()) instanceof BoryaEntity who)
                    || !who.isAlive() || who.isRemoved()
                    || !java.util.Objects.equals(credit.owner(), who.хозяин())) return;
            WorldSkills.под(credit.owner());
            try {
                Fight.опыт(who, mob);
            } finally {
                WorldSkills.назад();
            }
        });
    }

    private static void опыт(BoryaEntity who, MobEntity м) {
        Object object;
        int вес = м instanceof IronGolemEntity ? 5 : (int)Math.min(Уверенность.вес(м, Снаряжение.незеритВесь(who)), 50.0);
        int уровень = FightProgress.добавитьОпыт(вес);
        McFriend.LOGGER.info("Боря: опыт боя +{} за {}, теперь {}/{}, уровень {}", new Object[]{вес, м.getName().getString(), FightProgress.опыт(), FightProgress.нужноОпыта(), FightProgress.уровень()});
        if (уровень > 0 && (object = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)object;
            мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
            who.показалУровень();
            for (PlayerEntity игрок : мир.getPlayers()) {
                if (!((double)игрок.distanceTo((Entity)who) <= 32.0)) continue;
                игрок.sendMessage((Text)Text.translatable((String)"mcfriend.fight.level", (Object[])new Object[]{уровень}), true);
                игрок.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0f, 1.0f);
                игрок.playSoundToPlayer((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 0.8f, 1.0f);
                игрок.sendMessage((Text)Text.translatable((String)"mcfriend.fight.level_chat", (Object[])new Object[]{уровень, Text.keybind((String)"key.mcfriend.skills")}).formatted(Formatting.GREEN), false);
            }
        }
    }

    @Override
    public String name() {
        return "дерётся";
    }

    @Override
    public int rank() {
        return 56;
    }

    @Override
    public String doing() {
        return this.цель == null ? "" : this.цель.getName().getString();
    }

    private static boolean наНегоВПути(BoryaEntity who) {
        MobEntity м = who.враги().нацелился(who);
        if (м != null && ((double)м.distanceTo((Entity)who) <= 8.0 || who.hurtTime > 0)) {
            return true;
        }
        return who.hurtTime > 0 && who.getAttacker() instanceof Monster && Threat.present(who, who.getAttacker());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        boolean берётся;
        Foe foe;
        if (this.изЗаСпины && !(who.tasks().current() instanceof Fight) && Fight.злыхНет(who)) {
            this.изЗаСпины = false;
            this.бежитЗаСпинуС = -1L;
            this.труднее = Double.MAX_VALUE;
            this.забытьБитых();
        }
        if (!this.изЗаСпины && Foe.бежитКТебе(who)) {
            this.изЗаСпины = true;
            this.бежитЗаСпинуС = who.getWorld().getTime();
        }
        this.считатьЗаСпиной(who);
        boolean загнан = Foe.загнан(who);
        if (!всегда && !OpenSkills.бой() || who.getCommandTags().contains(БЕЗ_ДРАКИ) || !who.isAlive() || who.погиб() || who.isSleeping() || who.ordered() || !загнан && (Tiredness.устал(who) || who.getWorld().getTime() < this.неБратьсяДо || who.вПутиДомой() && !Fight.наНегоВПути(who)) || !who.нораОткрыть().isEmpty()) {
            return false;
        }
        Task task = who.tasks().current();
        if (task instanceof Foe && (foe = (Foe)task).укрылся()) {
            return false;
        }
        MobEntity м = this.кого(who);
        if (м != null && загнан) {
            McFriend.LOGGER.info("Боря: ни убежать, ни зарыться — дерусь до конца");
            this.доСмерти = true;
            return true;
        }
        boolean bl = берётся = м != null && Foe.можноВДраку(who, м) && Уверенность.осилит(who, м) && !Fight.раненНаТебе(who, м);
        if (!берётся && м != null && this.цель != null && who.getWorld().getTime() - this.сбилиВ <= 1L) {
            this.бросил(who, this.цель, true);
        }
        return берётся;
    }

    private void считатьЗаСпиной(BoryaEntity who) {
        if (this.бежитЗаСпинуС < 0L) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        if (Foe.заСпиной(who)) {
            this.бежитЗаСпинуС = -1L;
            this.неБратьсяДо = сейчас + 100L;
        } else if (Foe.бежитКТебе(who)) {
            this.неБратьсяДо = сейчас + 100L;
        } else if (сейчас - this.бежитЗаСпинуС > 40L) {
            this.бежитЗаСпинуС = -1L;
        }
    }

    static boolean возьмётся(BoryaEntity who, MobEntity м) {
        return (всегда || OpenSkills.бой()) && !who.getCommandTags().contains(БЕЗ_ДРАКИ) && who.isAlive() && !who.погиб() && !who.isSleeping() && !who.ordered() && !Tiredness.устал(who) && who.нораОткрыть().isEmpty() && Уверенность.осилит(who, м) && !Fight.раненНаТебе(who, м) && !who.вПутиДомой();
    }

    private static boolean раненНаТебе(BoryaEntity who, MobEntity м) {
        return who.ранен() && Threat.наКого(м) instanceof PlayerEntity && Уверенность.вплотную(м);
    }

    private MobEntity кого(BoryaEntity who) {
        MobEntity бьёшь;
        MobEntity ударил;
        MobEntity наБорю;
        MobEntity ближе;
        Enemies враги = who.враги();
        if (Threat.present(who, this.цель) && (double)this.цель.distanceTo((Entity)who) <= 40.0) {
            long сейчас = who.getWorld().getTime();
            ближе = this.ближеЦели(who, враги, сейчас);
            if (ближе != null) {
                return ближе;
            }
            if (this.бил || Threat.наКого(this.цель) != null) {
                this.безЦелиС = -1L;
                return this.цель;
            }
            if (this.безЦелиС < 0L) {
                this.безЦелиС = сейчас;
            }
            if (сейчас - this.безЦелиС <= 30L) {
                return this.цель;
            }
        }
        if ((наБорю = враги.нацелился(who)) != null && (double)наБорю.distanceTo((Entity)who) <= 16.0 && (this.бил || враги.видит(наБорю) || (double)наБорю.distanceTo((Entity)who) < 4.0)) {
            return наБорю;
        }
        LivingEntity напал = who.getAttacker();
        if (who.вПутиДомой() && who.hurtTime > 0 && напал instanceof MobEntity && Threat.present(who, напал) && Enemies.злой(ударил = (MobEntity)напал) && (double)ударил.distanceTo((Entity)who) <= 16.0) {
            return ударил;
        }
        PlayerEntity ты = combatPlayer(who);
        if (ты == null || ты.isSpectator()) {
            return null;
        }
        MobEntity наТебя = враги.наТебя(ты);
        if (наТебя != null && (this.бил || враги.видит(наТебя))) {
            return наТебя;
        }
        LivingEntity livingEntity = ты.getAttacking();
        return livingEntity instanceof MobEntity && Threat.present(who, бьёшь = (MobEntity)livingEntity) && Enemies.злой(бьёшь) && враги.видит(бьёшь) && ты.age - ты.getLastAttackTime() <= 60 ? бьёшь : null;
    }

    private MobEntity ближеЦели(BoryaEntity who, Enemies враги, long сейчас) {
        if (сейчас - this.сменилЦельВ < 20L) {
            return null;
        }
        MobEntity наБорю = враги.нацелился(who);
        if (наБорю == null || наБорю == this.цель || (double)наБорю.distanceTo((Entity)who) > 16.0 || !this.бил && !враги.видит(наБорю) && !((double)наБорю.distanceTo((Entity)who) < 4.0)) {
            return null;
        }
        return наБорю.distanceTo((Entity)who) < this.цель.distanceTo((Entity)who) ? наБорю : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        boolean свежая;
        this.кончилось = false;
        this.отходит = 0;
        this.куда = null;
        this.доставалС = -1L;
        boolean bl = свежая = !this.бил && !this.изЗаСпины;
        if (свежая) {
            this.труднее = Double.MAX_VALUE;
            this.забытьБитых();
        }
        who.дерётся(true);
        who.безЛопаты(true);
        MobEntity м = this.кого(who);
        if (м == null) {
            this.кончилось = true;
            return;
        }
        if (свежая) {
            who.снаряжение().достатьМеч(who, (Entity)м);
        } else {
            who.снаряжение().вернутьМеч(who, (Entity)м);
        }
        long сейчас = who.getWorld().getTime();
        if (м != this.цель) {
            this.сНовым(who, м);
        }
        if (!this.изЗаСпины && сейчас - this.фразаВ >= 300L) {
            this.фразаДракиВ = сейчас + 10L;
        }
    }

    private void передДракой(BoryaEntity who, MobEntity м, long сейчас) {
        if (this.фразаДракиВ < 0L || сейчас < this.фразаДракиВ) {
            return;
        }
        this.фразаДракиВ = -1L;
        if (this.бил) {
            return;
        }
        this.фразаВ = сейчас;
        boolean наТебе = Threat.наКого(м) instanceof PlayerEntity;
        McFriend.LOGGER.info("Боря: дерусь — {} в {} бл, {}, сумма {} из {}", new Object[]{м.getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(м.distanceTo((Entity)who))), наТебе ? "на тебе, помогаю" : "на мне", String.format(Locale.ROOT, "%.1f", Уверенность.сумма(who, м)), String.format(Locale.ROOT, "%.1f", Уверенность.запас(who))});
        if (наТебе) {
            this.помочь(who, м);
        } else {
            Remark.сказать(who, Lines.БОЙ_ДЕРУСЬ, this, Уверенность.метки(who, м));
        }
    }

    private void помочь(BoryaEntity who, MobEntity м) {
        Set<String> метки = Уверенность.метки(who, м);
        ArrayList<String> точнее = new ArrayList<String>();
        if (метки.contains("много")) {
            точнее.add("много");
        }
        for (String string : Enemies.ПРИМЕТЫ) {
            if (!метки.contains(string)) continue;
            точнее.add(string);
        }
        String группа = Enemies.группа(м);
        if (!группа.isEmpty()) {
            точнее.add(группа);
        }
        for (String string : точнее) {
            if (!Lines.сМеткой(Lines.БОЙ_ПОМОГАЮ, string)) continue;
            Remark.сказать(who, Lines.БОЙ_ПОМОГАЮ, this, метки, Set.of(string));
            return;
        }
        HashSet<String> hashSet = new HashSet<String>(метки);
        hashSet.removeAll(Enemies.ГРУППЫ);
        hashSet.removeAll(Enemies.ПРИМЕТЫ);
        hashSet.remove("много");
        Remark.сказать(who, Lines.БОЙ_ПОМОГАЮ, this, hashSet);
    }

    static float силаОхоты(BoryaEntity who, MobEntity м) {
        double сумма = Уверенность.сумма(who, м);
        if (сумма <= 0.0) {
            return 1.0f;
        }
        return (float)MathHelper.clamp((double)(Уверенность.запас(who, Уверенность.стрелкиВСчёте(who, м), м) / сумма - 1.0), (double)0.0, (double)1.0);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean бьёт(BoryaEntity who, MobEntity м) {
        Task task = who.tasks().current();
        if (!(task instanceof Fight)) return false;
        Fight драка = (Fight)task;
        if (драка.цель != м) return false;
        return true;
    }

    private void сНовым(BoryaEntity who, MobEntity м) {
        this.цель = м;
        this.сменилЦельВ = who.getWorld().getTime();
        who.eyes().стеречь((Entity)м);
        this.безЦелиС = -1L;
        this.наКого = Threat.наКого(м);
        this.переключилВ = -4611686018427387904L;
        who.враги().заметил(м);
    }

    @Override
    public void tick(BoryaEntity who) {
        CreeperEntity крипер;
        double даль;
        if (this.кончилось) {
            return;
        }
        long тик = who.getWorld().getTime();
        MobEntity mobEntity = this.цель;
        if (mobEntity instanceof CreeperEntity && mobEntity.getWorld() == who.getWorld()) {
            CreeperEntity крипер2 = (CreeperEntity)mobEntity;
            if (!крипер2.isAlive() && крипер2.getHealth() > 0.0f && !this.криперРванул
                    && крипер2.getRemovalReason() == Entity.RemovalReason.DISCARDED) {
                this.рванул(who, крипер2, тик);
            } else if (крипер2.isAlive()) {
                if (who.getWorld() instanceof ServerWorld world) memory(world).creeper(крипер2.getUuid(), тик);
            }
        }
        this.мимо(who);
        MobEntity м = this.кого(who);
        if (м == null) {
            this.победил(who);
            return;
        }
        if (!this.доСмерти && (!Уверенность.осилит(who, м) || Tiredness.устал(who) || Fight.раненНаТебе(who, м))) {
            this.бросил(who, м, false);
            return;
        }
        if (м != this.цель) {
            this.сНовым(who, м);
        }
        long сейчас = who.getWorld().getTime();
        if (this.прыгнулВ >= 0L && who.isOnGround() && сейчас - this.прыгнулВ > 2L) {
            this.прыгнулВ = -1L;
            this.безПрыжкаДо = сейчас + 20L;
        }
        who.охотаСила(Fight.силаОхоты(who, м));
        who.eyes().бой(17);
        this.передДракой(who, м, сейчас);
        this.труднее = Math.min(this.труднее, Уверенность.сильнее(who, м));
        who.снаряжение().дерётся(who);
        this.вражда(who, м, сейчас);
        who.eyes().смотреть((Entity)м);
        who.враги().стеречь(м);
        Lines.Фраза фраза = who.bubble().фразаСейчас();
        if (фраза != null && фраза.пятится() && who.bubble().моя(this) && м instanceof CreeperEntity && Enemies.шипит(м) && (double)who.distanceTo((Entity)м) < 6.0) {
            McFriend.LOGGER.info("Боря: крипер зашипел — «{}» обрываю", фраза.текст());
            who.bubble().замолчать();
            фраза = null;
        }
        if (фраза != null && фраза.пятится() && who.bubble().моя(this)) {
            if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                who.stop();
            }
            Fear.шагНазад(who, (Entity)м);
            return;
        }
        double d = даль = this.прыгнулВ >= 0L && !who.isOnGround() ? Fight.поЗемле((LivingEntity)who, (LivingEntity)м) : (double)who.distanceTo((Entity)м);
        if (this.луком(who, м, даль, сейчас)) {
            return;
        }
        if (м instanceof CreeperEntity && this.сКрипером(who, крипер = (CreeperEntity)м, даль, сейчас)) {
            return;
        }
        if (this.уклоняется(who, м, сейчас)) {
            return;
        }
        if (this.держатьСпереди(who, м, сейчас)) {
            return;
        }
        if (this.вТолпе(who, м, даль, сейчас)) {
            return;
        }
        double d2 = this.прыгнулВ >= 0L && !who.isOnGround() ? 3.0 : 2.6;
        if (даль > d2 || !who.canSee((Entity)м)) {
            if (this.прыгнулВ < 0L && !(м instanceof CreeperEntity) && сейчас >= this.готовВ - 6L && who.canSee((Entity)м) && this.прыгнуть(who, м, сейчас)) {
                return;
            }
            this.подойти(who, м, сейчас);
            return;
        }
        this.доставалС = -1L;
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
        }
        this.куда = null;
        if (this.задел(who, м, сейчас)) {
            return;
        }
        if (Fight.арбалет(м) && (Fight.целится(м) || Fight.летит(who, м)) && Fight.наБорю(who, м) && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
            return;
        }
        if (this.прыгнулВ >= 0L && this.вПрыжке(who, м, сейчас)) {
            return;
        }
        if (сейчас >= this.готовВ - 6L && this.прыгнуть(who, м, сейчас)) {
            return;
        }
        if (сейчас >= this.готовВ) {
            who.опуститьЩит();
            this.ударить(who, м, сейчас, Fight.падает(who));
            return;
        }
        if (Снаряжение.умеетЩит(who) && Fight.наБорю(who, м) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
        } else {
            who.опуститьЩит();
        }
        if (this.отходит > 0) {
            --this.отходит;
            Fear.шагНазад(who, (Entity)м);
        }
    }

    private boolean луком(BoryaEntity who, MobEntity м, double даль, long сейчас) {
        boolean рванёт;
        boolean bl = рванёт = м instanceof CreeperEntity && Enemies.шипит(м) && даль < 6.0;
        if (даль < 5.0 || даль > 16.0 || рванёт || !Снаряжение.умеетЛук(who) || !who.canSee((Entity)м) || Fight.наЛинии(who, м)) {
            if (who.isUsingItem() && (who.getActiveItem().isOf(Items.BOW) || who.getActiveItem().isOf(Items.CROSSBOW))) {
                who.clearActiveItem();
            }
            who.снаряжение().убратьЛук(who, (Entity)м);
            return false;
        }
        who.снаряжение().достатьЛук(who);
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
        }
        this.куда = null;
        this.доставалС = -1L;
        if ((Fight.целится(м) || Fight.летит(who, м)) && Fight.наБорю(who, м) && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
            return true;
        }
        who.опуститьЩит();
        if (!who.isUsingItem()) {
            if (сейчас >= this.готовВ && !who.снаряжение().лукТолькоВзял(who)) {
                who.setCurrentHand(Hand.MAIN_HAND);
                this.натягиваетС = сейчас;
            }
        } else if (сейчас - this.натягиваетС >= 20L) {
            this.выстрел(who, м, сейчас);
        }
        return true;
    }

    private boolean сКрипером(BoryaEntity who, CreeperEntity крипер, double даль, long сейчас) {
        if (даль <= 2.6 && сейчас >= this.готовВ && сейчас >= this.отскокДо && who.canSee((Entity)крипер)) {
            who.опуститьЩит();
            return false;
        }
        if (Enemies.шипит((MobEntity)крипер) && даль < 6.0) {
            if (!Fight.успеет(who, крипер) && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
                if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                    who.stop();
                }
                Fear.телом(who, (Entity)крипер);
                who.поднятьЩит();
                if (!крипер.getUuid().equals(this.щитСказанПро)) {
                    this.щитСказанПро = крипер.getUuid();
                    Remark.сказать(who, Lines.БОЙ_КРИПЕР_ЩИТ, this);
                }
                return true;
            }
            who.опуститьЩит();
            this.отскочить(who, (MobEntity)крипер, сейчас);
            this.отскокСказать(who, крипер);
            return true;
        }
        if (сейчас < this.отскокДо) {
            who.опуститьЩит();
            this.отскочить(who, (MobEntity)крипер, сейчас);
            if (Enemies.шипит((MobEntity)крипер)) {
                this.отскокСказать(who, крипер);
            }
            return true;
        }
        return false;
    }

    private void отскокСказать(BoryaEntity who, CreeperEntity крипер) {
        if (!крипер.getUuid().equals(this.отскокСказанПро)) {
            this.отскокСказанПро = крипер.getUuid();
            Remark.сказать(who, Lines.БОЙ_КРИПЕР_ОТСКОК, this);
        }
    }

    private void рванул(BoryaEntity who, CreeperEntity крипер, long сейчас) {
        this.криперРванул = true;
        boolean задело = сейчас - who.взрывомВ() <= 5L;
        McFriend.LOGGER.info("Боря: крипер рванул, {}", (задело ? "задело" : "цел"));
        Remark.сказать(who, задело ? Lines.БОЙ_КРИПЕР_ЗАДЕЛО : Lines.БОЙ_КРИПЕР_ЦЕЛ, this);
    }

    public static void рванулЗадело(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: крипер рванул, задело");
        Remark.сказать(who, Lines.БОЙ_КРИПЕР_ЗАДЕЛО, null);
    }

    private void мимо(BoryaEntity who) {
        Vec3d скорость;
        Vec3d грудь = who.getPos().add(0.0, (double)who.getHeight() * 0.5, 0.0);
        for (PersistentProjectileEntity стрела : who.getWorld().getEntitiesByClass(PersistentProjectileEntity.class, who.getBoundingBox().expand(24.0), с -> {
            MobEntity м;
            Entity patt0$temp;
            return с.isAlive() && (patt0$temp = с.getOwner()) instanceof MobEntity && Enemies.злой(м = (MobEntity)patt0$temp);
        })) {
            скорость = стрела.getVelocity();
            if (!(скорость.lengthSquared() > 0.25) || !(скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0)) continue;
            this.летятВБорю.putIfAbsent(стрела.getUuid(), стрела);
        }
        Iterator<PersistentProjectileEntity> и = this.летятВБорю.values().iterator();
        while (и.hasNext()) {
            boolean летит;
            PersistentProjectileEntity стрела;
            стрела = и.next();
            if (!Threat.present(who, стрела)) {
                и.remove();
                continue;
            }
            скорость = стрела.getVelocity();
            boolean bl = летит = скорость.lengthSquared() > 0.25 && скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0;
            if (летит) continue;
            и.remove();
            if (!стрела.isAlive() || !(стрела.getPos().distanceTo(грудь) <= 2.5) || who.стрелаПопала(стрела.getUuid()) || who.getRandom().nextInt(3) != 0) continue;
            McFriend.LOGGER.info("Боря: стрела мимо");
            Remark.сказать(who, Lines.БОЙ_МИМО, this);
        }
    }

    private void отскочить(BoryaEntity who, MobEntity от, long сейчас) {
        boolean бежитТуда;
        BlockPos цель = who.цельХода();
        boolean bl = бежитТуда = this.отскокКуда != null && this.отскокКуда.equals(цель) && (who.ищетДорогу() || !who.getRoute().isEmpty());
        if (бежитТуда && цель.getSquaredDistance((Vec3i)от.getBlockPos()) > who.getBlockPos().getSquaredDistance((Vec3i)от.getBlockPos())) {
            return;
        }
        if (this.отскокКуда != null && сейчас - this.отскокВ < 10L) {
            return;
        }
        this.куда = Foe.прочьОт(who, от, 8.0, 0);
        if (this.куда == null) {
            double прочьX = who.getX() - от.getX();
            double прочьZ = who.getZ() - от.getZ();
            double даль = Math.max(0.01, Math.hypot(прочьX, прочьZ));
            int x = MathHelper.floor((double)(who.getX() + прочьX / даль * 8.0));
            int z = MathHelper.floor((double)(who.getZ() + прочьZ / даль * 8.0));
            this.куда = new BlockPos(x, who.getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }
        this.послалВ = сейчас;
        this.отскокВ = сейчас;
        who.hurry(true);
        if (!who.WalkTo(this.куда)) return;
        this.отскокКуда = who.цельХода();
        ActionLog.отскок(who, (Entity)от, this.куда);
    }

    private static boolean целится(MobEntity м) {
        if (!Enemies.стрелок(м)) {
            return false;
        }
        if (Fight.арбалет(м)) {
            return Fight.заряжен(м);
        }
        return м.isUsingItem() && м.getItemUseTime() >= 6;
    }

    static boolean арбалет(MobEntity м) {
        return м.getMainHandStack().getItem() instanceof CrossbowItem || м.getOffHandStack().getItem() instanceof CrossbowItem;
    }

    static boolean заряжен(MobEntity м) {
        return CrossbowItem.isCharged((ItemStack)м.getMainHandStack()) || CrossbowItem.isCharged((ItemStack)м.getOffHandStack());
    }

    private static boolean наБорю(BoryaEntity who, MobEntity м) {
        return Threat.наКого(м) == who;
    }

    private static boolean летит(BoryaEntity who, MobEntity стрелок) {
        Vec3d грудь = who.getPos().add(0.0, (double)who.getHeight() * 0.5, 0.0);
        for (PersistentProjectileEntity стрела : who.getWorld().getEntitiesByClass(PersistentProjectileEntity.class, who.getBoundingBox().expand(24.0), с -> с.isAlive() && с.getOwner() == стрелок)) {
            Vec3d скорость = стрела.getVelocity();
            if (!(скорость.lengthSquared() > 0.25) || !(скорость.dotProduct(грудь.subtract(стрела.getPos())) > 0.0)) continue;
            return true;
        }
        return false;
    }

    static boolean успеет(BoryaEntity who, CreeperEntity крипер) {
        return Fight.успеет(who, крипер, 0);
    }

    private static boolean успеет(BoryaEntity who, CreeperEntity крипер, int позже) {
        if (Fight.вЯме(who, (MobEntity)крипер)) {
            return false;
        }
        double надо = 6.0 - (double)who.distanceTo((Entity)крипер);
        if (надо <= 0.0) {
            return true;
        }
        double осталось = 30.0 - (double)крипер.getClientFuseTime(1.0f) * 28.0;
        return (double)(позже + 3) + надо / 0.28 < осталось;
    }

    static boolean вЯме(BoryaEntity who, MobEntity от) {
        double dx = who.getX() - от.getX();
        double dz = who.getZ() - от.getZ();
        double даль = Math.max(0.01, Math.hypot(dx, dz));
        int ноги = who.getBlockY();
        for (int шаг = 1; шаг <= 6; ++шаг) {
            int x = MathHelper.floor((double)(who.getX() + dx / даль * (double)шаг));
            int z = MathHelper.floor((double)(who.getZ() + dz / даль * (double)шаг));
            BlockPos земля = Spots.ground((BlockView)who.getWorld(), x, z, ноги, 3, 4, who.getHeight());
            if (земля != null && земля.getY() - ноги < 2) continue;
            return true;
        }
        return false;
    }

    private boolean уклоняется(BoryaEntity who, MobEntity м, long сейчас) {
        boolean арбалетЗаряжен;
        if (!Enemies.стрелок(м) || Снаряжение.умеетЩит(who) || !Fight.наБорю(who, м)) {
            return false;
        }
        double кX = м.getX() - who.getX();
        double кZ = м.getZ() - who.getZ();
        double даль = Math.max(0.01, Math.hypot(кX, кZ));
        float лицом = (float)(MathHelper.atan2((double)кZ, (double)кX) * 57.2957763671875) - 90.0f;
        float вперёд = (float)MathHelper.clamp((double)((даль - 5.0) / 4.0), (double)-0.5, (double)1.0);
        boolean bl = арбалетЗаряжен = Fight.арбалет(м) && Fight.заряжен(м);
        if (арбалетЗаряжен || м.isUsingItem() && м.getActiveItem().isOf(Items.BOW) && м.getItemUseTime() >= 4) {
            boolean начат;
            boolean bl2 = начат = сейчас <= this.вбокДо;
            if (!начат) {
                Бок бок;
                int сторона = -this.вбокСторона;
                Бок туда = Fight.боком(who, лицом, вперёд, сторона);
                Бок обратно = Fight.боком(who, лицом, вперёд, -сторона);
                if (туда == Бок.НЕЛЬЗЯ || туда == Бок.СТУПЕНЬКА && обратно == Бок.РОВНО) {
                    сторона = -сторона;
                }
                if ((бок = Fight.боком(who, лицом, вперёд, сторона)) == Бок.СТУПЕНЬКА || арбалетЗаряжен || м.getItemUseTime() >= 12) {
                    начат = true;
                    this.вбокСторона = сторона;
                    ActionLog.вбок(who, (Entity)м, м.getItemUseTime(), (String)(бок == Бок.НЕЛЬЗЯ ? "некуда: по бокам стена, яма или вода" : (сторона > 0 ? "боком влево" : "боком вправо") + (бок == Бок.СТУПЕНЬКА ? ", на ступеньку" : "")));
                }
            }
            if (начат) {
                this.вбокДо = сейчас + 5L;
            }
        }
        if (сейчас > this.вбокДо) {
            return false;
        }
        if (Fight.боком(who, лицом, вперёд, this.вбокСторона) == Бок.НЕЛЬЗЯ) {
            if (Fight.боком(who, лицом, вперёд, -this.вбокСторона) == Бок.НЕЛЬЗЯ) {
                return false;
            }
            this.вбокСторона = -this.вбокСторона;
        }
        if (who.isOnGround() && Fight.ступенькаВпереди(who, лицом, вперёд, this.вбокСторона)) {
            who.setSprinting(false);
            who.getJumpControl().setActive();
        }
        if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
        }
        this.куда = null;
        who.setYaw(лицом);
        who.setBodyYaw(лицом);
        who.ходом(вперёд, this.вбокСторона, 0.28 / (2.158 * who.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED)));
        who.опуститьЩит();
        if (даль <= 2.6 && сейчас >= this.готовВ && who.canSee((Entity)м)) {
            this.ударить(who, м, сейчас, Fight.падает(who));
        }
        return true;
    }

    private boolean держатьСпереди(BoryaEntity who, MobEntity м, long сейчас) {
        double uz;
        if (!Снаряжение.умеетЩит(who) || сейчас < this.спередиНеДо) {
            return false;
        }
        ArrayList<MobEntity> злые = new ArrayList<MobEntity>();
        MobEntity ближний = null;
        for (MobEntity з : who.враги().злые()) {
            if (Enemies.стрелок(з) && Fight.арбалет(з)) continue;
            double даль = з.distanceTo((Entity)who);
            if (!з.isAlive() || !(даль <= 10.0) || !Fight.наБорю(who, з) && !(даль <= 4.0)) continue;
            злые.add(з);
            ближний = ближний == null || даль < (double)ближний.distanceTo((Entity)who) ? з : ближний;
        }
        if (злые.size() < 2) {
            this.спередиС = -1L;
            return false;
        }
        double гx = м.getX() - who.getX();
        double гz = м.getZ() - who.getZ();
        double гд = Math.max(0.01, Math.hypot(гx, гz));
        double порог = Math.cos(Math.toRadians(70.0));
        boolean всеСпереди = true;
        for (MobEntity з : злые) {
            double д;
            double z;
            double x = з.getX() - who.getX();
            всеСпереди &= (x * гx + (z = з.getZ() - who.getZ()) * гz) / ((д = Math.max(0.01, Math.hypot(x, z))) * гд) >= порог;
        }
        if (всеСпереди) {
            this.спередиС = -1L;
            return false;
        }
        if (this.спередиС < 0L) {
            this.спередиС = сейчас;
        } else if (сейчас - this.спередиС > 60L) {
            this.спередиС = -1L;
            this.спередиНеДо = сейчас + 60L;
            return false;
        }
        double cx = 0.0;
        double cz = 0.0;
        for (MobEntity з : злые) {
            cx += з.getX() / (double)злые.size();
            cz += з.getZ() / (double)злые.size();
        }
        double ux = who.getX() - cx;
        if (Math.hypot(ux, uz = who.getZ() - cz) < 0.5) {
            ux = who.getX() - ближний.getX();
            uz = who.getZ() - ближний.getZ();
        }
        double ud = Math.max(0.01, Math.hypot(ux, uz));
        ux /= ud;
        uz /= ud;
        double надо = 0.0;
        for (MobEntity з : злые) {
            double вдоль = (з.getX() - cx) * ux + (з.getZ() - cz) * uz;
            double поперёк = Math.abs((з.getX() - cx) * -uz + (з.getZ() - cz) * ux);
            надо = Math.max(надо, вдоль + поперёк / Math.tan(Math.toRadians(60.0)));
        }
        BlockPos туда = BlockPos.ofFloored((double)(cx + ux * (надо + 1.0)), (double)who.getY(), (double)(cz + uz * (надо + 1.0)));
        if ((double)ближний.distanceTo((Entity)who) <= 2.5 && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
        } else {
            who.опуститьЩит();
        }
        if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
        }
        this.куда = null;
        if (!Fear.лицомК(who, (Entity)м, туда)) {
            this.спередиС = -1L;
            this.спередиНеДо = сейчас + 60L;
            return false;
        }
        if ((double)who.distanceTo((Entity)м) <= 2.6 && сейчас >= this.готовВ && who.canSee((Entity)м)) {
            who.опуститьЩит();
            this.ударить(who, м, сейчас, Fight.падает(who));
        }
        return true;
    }

    private boolean вТолпе(BoryaEntity who, MobEntity м, double даль, long сейчас) {
        if (м instanceof CreeperEntity) {
            this.толпаЖдётС = -1L;
            return false;
        }
        ArrayList<MobEntity> злые = new ArrayList<MobEntity>();
        MobEntity ближний = null;
        for (MobEntity з : who.враги().злые()) {
            if (!з.isAlive() || з instanceof CreeperEntity || !Fight.наБорю(who, з) || !((double)з.distanceTo((Entity)who) <= 8.0)) continue;
            злые.add(з);
            ближний = ближний == null || з.distanceTo((Entity)who) < ближний.distanceTo((Entity)who) ? з : ближний;
        }
        if (злые.size() < 2) {
            this.толпаЖдётС = -1L;
            return false;
        }
        if ((double)ближний.distanceTo((Entity)who) < 2.0 && this.отТолпы(who, м, злые, ближний)) {
            if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                who.stop();
            }
            this.куда = null;
            this.толпаЖдётС = -1L;
            if (даль <= 2.6 && сейчас >= this.готовВ && who.canSee((Entity)м)) {
                who.опуститьЩит();
                this.ударить(who, м, сейчас, Fight.падает(who));
            }
            return true;
        }
        if (даль <= 2.6) {
            this.толпаЖдётС = -1L;
            return false;
        }
        boolean движутся = false;
        for (MobEntity з : злые) {
            движутся |= !з.isAiDisabled() && Math.hypot(з.getX() - з.prevX, з.getZ() - з.prevZ) > 0.02;
        }
        if (!движутся) {
            this.толпаЖдётС = -1L;
            return false;
        }
        if (this.толпаЖдётС < 0L) {
            this.толпаЖдётС = сейчас;
        }
        if (сейчас - this.толпаЖдётС > 60L) {
            return false;
        }
        if (who.цельХода() != null || who.ищетДорогу()) {
            who.stop();
        }
        this.куда = null;
        return true;
    }

    private boolean отТолпы(BoryaEntity who, MobEntity м, List<MobEntity> злые, MobEntity ближний) {
        double uz;
        double cx = 0.0;
        double cz = 0.0;
        for (MobEntity з : злые) {
            cx += з.getX() / (double)злые.size();
            cz += з.getZ() / (double)злые.size();
        }
        double ux = who.getX() - cx;
        if (Math.hypot(ux, uz = who.getZ() - cz) < 0.5) {
            ux = who.getX() - ближний.getX();
            uz = who.getZ() - ближний.getZ();
        }
        double ud = Math.max(0.01, Math.hypot(ux, uz));
        BlockPos туда = BlockPos.ofFloored((double)(who.getX() + ux / ud * 2.0), (double)who.getY(), (double)(who.getZ() + uz / ud * 2.0));
        return Fear.лицомК(who, (Entity)м, туда);
    }

    private static Бок боком(BoryaEntity who, float лицом, float вперёд, int сторона) {
        Бок итог = Бок.РОВНО;
        for (int шаг = 1; шаг <= 2; ++шаг) {
            BlockPos земля = Fight.землёйПоХоду(who, лицом, вперёд, сторона, 0.8 * (double)шаг);
            if (земля == null) {
                return Бок.НЕЛЬЗЯ;
            }
            if (земля.getY() <= who.getBlockY()) continue;
            BlockPos над = who.getBlockPos().up(2);
            if (!Terrain.passable((BlockView)who.getWorld(), над) || !Terrain.passable((BlockView)who.getWorld(), над.up())) {
                return Бок.НЕЛЬЗЯ;
            }
            итог = Бок.СТУПЕНЬКА;
        }
        return итог;
    }

    private static boolean ступенькаВпереди(BoryaEntity who, float лицом, float вперёд, int сторона) {
        BlockPos земля = Fight.землёйПоХоду(who, лицом, вперёд, сторона, 1.4);
        return земля != null && земля.getY() == who.getBlockY() + 1;
    }

    private static BlockPos землёйПоХоду(BoryaEntity who, float лицом, float вперёд, int сторона, double даль) {
        double sin = MathHelper.sin((float)(лицом * ((float)Math.PI / 180)));
        double cos = MathHelper.cos((float)(лицом * ((float)Math.PI / 180)));
        double x = (double)сторона * cos - (double)вперёд * sin;
        double z = (double)вперёд * cos + (double)сторона * sin;
        double длина = Math.max(0.01, Math.hypot(x, z));
        BlockPos земля = Spots.ground((BlockView)who.getWorld(), MathHelper.floor((double)(who.getX() + x / длина * даль)), MathHelper.floor((double)(who.getZ() + z / длина * даль)), who.getBlockY(), 2, 1, who.getHeight());
        if (земля == null || Terrain.burning((BlockView)who.getWorld(), земля) || Terrain.burning((BlockView)who.getWorld(), земля.down())) {
            return null;
        }
        return земля;
    }

    private static boolean наЛинии(BoryaEntity who, MobEntity м) {
        Vec3d от = who.getEyePos();
        Vec3d до = м.getEyePos();
        for (PlayerEntity ты : who.getWorld().getPlayers()) {
            if (ты.isSpectator() || !Fight.мешает((LivingEntity)ты, от, до)) continue;
            return true;
        }
        for (LivingEntity кто : who.getWorld().getEntitiesByClass(LivingEntity.class, new Box(от, до).expand(1.0), к -> {
            MobEntity моб;
            return к != who && к != м && к.isAlive() && !(к instanceof PlayerEntity) && (!(к instanceof MobEntity) || !Enemies.злой(моб = (MobEntity)к));
        })) {
            if (!Fight.мешает(кто, от, до)) continue;
            return true;
        }
        return false;
    }

    private static boolean мешает(LivingEntity кто, Vec3d от, Vec3d до) {
        Box кругом = кто.getBoundingBox().expand(0.5);
        return кругом.contains(от) || кругом.raycast(от, до).isPresent();
    }

    private void выстрел(BoryaEntity who, MobEntity м, long сейчас) {
        who.clearActiveItem();
        this.готовВ = сейчас + 10L;
        ItemStack лук = who.getMainHandStack();
        if (!Снаряжение.canUseRanged(лук) || !Снаряжение.естьСтрелы(who)
                || !м.isAlive() || м.getWorld() != who.getWorld()
                || !who.canSee(м) || Fight.наЛинии(who, м)) return;
        PersistentProjectileEntity стрела = ProjectileUtil.createArrowProjectile((LivingEntity)who, (ItemStack)new ItemStack((ItemConvertible)Items.ARROW), (float)1.0f, (ItemStack)лук);
        стрела.pickupType = Снаряжение.бесконечный(лук) ? PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY : PersistentProjectileEntity.PickupPermission.ALLOWED;
        // Прокачка дальнего боя и навык меткости усиливают выстрел.
        double бонус = (double)who.дальнийУровень() * 0.25;
        if (net.donila.friend.skills.OpenSkills.открыт("fight", "меткость")) {
            бонус += 1.0;
        }
        if (бонус > 0.0) {
            стрела.setDamage(стрела.getDamage() + бонус);
        }
        double кудаX = м.getX() - who.getX();
        double кудаZ = м.getZ() - who.getZ();
        double вдаль = Math.max(0.01, Math.hypot(кудаX, кудаZ));
        стрела.refreshPositionAfterTeleport(who.getX() + кудаX / вдаль * 0.5, who.getEyeY() - 0.2, who.getZ() + кудаZ / вдаль * 0.5);
        кудаX = м.getX() - стрела.getX();
        кудаZ = м.getZ() - стрела.getZ();
        стрела.setVelocity(кудаX, м.getBodyY(0.3333) - стрела.getY() + Math.hypot(кудаX, кудаZ) * 0.2, кудаZ, 1.6f, 2.0f);
        if (!who.getWorld().spawnEntity(стрела)) return;
        who.засчитатьДальнийВыстрел();
        who.playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1.0f, 1.0f / (who.getRandom().nextFloat() * 0.4f + 0.8f));
        Снаряжение.минусСтрела(who, лук);
        лук.damage(1, (LivingEntity)who, EquipmentSlot.MAINHAND);
        if (who.getMainHandStack().isEmpty()) {
            McFriend.LOGGER.info("Боря: лук сломался");
            Remark.сказать(who, Lines.БОЙ_СЛОМАЛОСЬ, this, Set.of("лук"));
        } else if (!Снаряжение.естьСтрелы(who)) {
            McFriend.LOGGER.info("Боря: стрелы кончились");
            Remark.сказать(who, Lines.БОЙ_СТРЕЛ_НЕТ, this);
        }

        pendingShots.add(стрела.getUuid());
        while (pendingShots.size() > 64) {
            var iterator = pendingShots.iterator();
            iterator.next();
            iterator.remove();
        }
    }

    private void confirmRangedHit(MobEntity mob, UUID projectile, float amount) {
        if (!pendingShots.remove(projectile)) return;
        this.побил(mob);
        if (Float.isFinite(amount) && amount > 0) this.мойУрон.merge(mob.getUuid(), amount, Float::sum);
        this.бил = true;
        ++this.ударов;
    }

    private void подойти(BoryaEntity who, MobEntity м, long сейчас) {
        boolean уехал;
        boolean щит;
        if (this.доставалС < 0L) {
            this.доставалС = сейчас;
        }
        if (сейчас - this.доставалС > 200L) {
            McFriend.LOGGER.info("Боря: драка — {} не достать, бросаю", м.getName().getString());
            this.неБратьсяДо = сейчас + 100L;
            this.кончилось = true;
            return;
        }
        BlockPos там = м.getBlockPos();
        boolean стрелок = Enemies.стрелок(м);
        boolean наНего = Fight.наБорю(who, м);
        boolean bl = щит = стрелок && Снаряжение.умеетЩит(who);
        if (щит && наНего && (Fight.целится(м) || Fight.летит(who, м)) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
        } else if (!стрелок && наНего && (double)who.distanceTo((Entity)м) <= 4.0 && Снаряжение.умеетЩит(who) && who.снаряжение().достатьЩит(who)) {
            who.поднятьЩит();
        } else {
            who.опуститьЩит();
        }
        boolean bl2 = уехал = this.куда == null || там.getSquaredDistance((Vec3i)this.куда) > 2.25;
        if (уехал && сейчас - this.послалВ >= 10L) {
            this.послалВ = сейчас;
            this.куда = там;
            who.hurry(true);
            who.догоняет((double)who.distanceTo((Entity)м) > 6.0);
            who.WalkTo(там);
        }
    }

    private boolean прыгнуть(BoryaEntity who, MobEntity м, long сейчас) {
        CreeperEntity крипер;
        if (!Снаряжение.умеетПрыжок(who) || сейчас < this.безПрыжкаДо || !who.isOnGround() || who.isTouchingWater() || who.isInLava() || who.isClimbing()) {
            return false;
        }
        if (м instanceof CreeperEntity && Enemies.шипит((MobEntity)(крипер = (CreeperEntity)м)) && !Fight.успеет(who, крипер, 12)) {
            return false;
        }
        double шёл = Fight.шёлКБоре(who, м);
        if (Fight.поЗемле((LivingEntity)who, (LivingEntity)м) - шёл * 6.0 > 2.6 || Fight.достанет(who, м, Fight.шагКБоре(who, м, шёл))) {
            return false;
        }
        for (MobEntity з : who.враги().злые()) {
            if (з == м || !з.isAlive() || !Fight.наБорю(who, з) || !Fight.достанет(who, з, Fight.шагКБоре(who, з, Fight.шёлКБоре(who, з)))) continue;
            return false;
        }
        BlockPos над = who.getBlockPos().up(2);
        if (!Terrain.passable((BlockView)who.getWorld(), над) || !Terrain.passable((BlockView)who.getWorld(), над.up())) {
            return false;
        }
        who.setSprinting(false);
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        this.отходит = 0;
        who.getJumpControl().setActive();
        this.прыгнулВ = сейчас;
        this.прыгнулНа = who.getBlockPos();
        return true;
    }

    private static boolean падает(BoryaEntity who) {
        return Снаряжение.умеетПрыжок(who) && !who.isOnGround() && who.getVelocity().y < 0.0 && !who.isTouchingWater() && !who.isClimbing();
    }

    private boolean вПрыжке(BoryaEntity who, MobEntity м, long сейчас) {
        if (who.isOnGround()) {
            return сейчас - this.прыгнулВ <= 2L;
        }
        if (сейчас - this.прыгнулВ > 16L) {
            this.прыгнулВ = -1L;
            return false;
        }
        if (сейчас >= this.готовВ && who.getVelocity().y < 0.0 && Fight.поЗемле((LivingEntity)who, (LivingEntity)м) <= 3.0 && who.canSee((Entity)м)) {
            who.опуститьЩит();
            this.прыгнулВ = -1L;
            this.ударить(who, м, сейчас, true);
            Fear.назадВПрыжке(who, (Entity)м, this.прыгнулНа);
        }
        return true;
    }

    private static double шёлКБоре(BoryaEntity who, MobEntity м) {
        double dx = who.getX() - м.getX();
        double dz = who.getZ() - м.getZ();
        double даль = Math.max(0.01, Math.hypot(dx, dz));
        return ((м.getX() - м.prevX) * dx + (м.getZ() - м.prevZ) * dz) / даль;
    }

    private static double шагКБоре(BoryaEntity who, MobEntity м, double шёл) {
        if (м.isAiDisabled() || Threat.наКого(м) != who) {
            return шёл;
        }
        double скорость = м.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        return Math.max(шёл, 2.158 * скорость * скорость);
    }

    private static boolean достанет(BoryaEntity who, MobEntity м, double шаг) {
        double dx = who.getX() - м.getX();
        double dz = who.getZ() - м.getZ();
        double даль = Math.max(0.01, Math.hypot(dx, dz));
        double сдвиг = Math.max(0.0, Math.min(даль, шаг * 6.0));
        double вбок = Math.sqrt(2.04) - 0.6 + 0.15;
        return м.getBoundingBox().offset(dx / даль * сдвиг, 0.0, dz / даль * сдвиг).expand(вбок, 0.0, вбок).intersects(who.getBoundingBox());
    }

    private static double поЗемле(LivingEntity кто, LivingEntity до) {
        return Math.hypot(до.getX() - кто.getX(), до.getZ() - кто.getZ());
    }

    private void ударить(BoryaEntity who, MobEntity м, long сейчас, boolean вПрыжке) {
        PlayerEntity на;
        LivingEntity livingEntity;
        this.готовВ = сейчас + 12L;
        this.отходит = 8;
        who.swingHand(Hand.MAIN_HAND);
        float было = м.getHealth();
        ItemStack меч = who.getMainHandStack();
        boolean мечом = Снаряжение.ступеньМеча(меч) > 0;
        boolean булава = мечом && меч.getItem() instanceof net.minecraft.item.MaceItem;
        float сила = мечом ? Снаряжение.урон(меч, (Entity)м) : 2.0f;
        boolean размах = мечом && !булава && Снаряжение.умеетРазмах(who);
        float урон = сила;
        boolean смэш = false;
        if (булава) {
            float падение = Math.max(who.fallDistance, вПрыжке ? 2.0f : 0.0f);
            if (падение > 1.5f) {
                float бонус;
                if (падение <= 3.0f) {
                    бонус = 4.0f * падение;
                } else if (падение <= 8.0f) {
                    бонус = 12.0f + 2.0f * (падение - 3.0f);
                } else {
                    бонус = 22.0f + (падение - 8.0f);
                }
                бонус += (float)net.donila.friend.item.Чары.уровень(меч, (net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment>)net.minecraft.enchantment.Enchantments.DENSITY) * падение;
                урон = сила + бонус;
                смэш = true;
            } else if (вПрыжке) {
                урон = сила * 1.5f;
            }
        } else if (вПрыжке) {
            урон = сила * 1.5f;
        }

        boolean крипер = м instanceof CreeperEntity;
        if (крипер) {
            this.отскокДо = сейчас + 30L;
        }
        PlayerEntity былНа = (livingEntity = Threat.наКого(м)) instanceof PlayerEntity ? (на = (PlayerEntity)livingEntity) : null;
        boolean попал = м.damage(who.getDamageSources().mobAttack((LivingEntity)who), урон);
        ActionLog.бьёт(who, (Entity)м, попал, было, м.getHealth(), вПрыжке || смэш);
        if (попал) {
            Fight.големНаТебе(м, былНа);
        }
        if (попал) {
            World world;
            if (крипер) {
                м.takeKnockback(0.5, who.getX() - м.getX(), who.getZ() - м.getZ());
            }
            who.onAttacking((Entity)м);
            if (смэш && (world = who.getWorld()) instanceof ServerWorld) {
                ServerWorld мир = (ServerWorld)world;
                мир.getChunkManager().sendToOtherNearbyPlayers((Entity)who, (Packet)new EntityAnimationS2CPacket((Entity)м, 4));
                who.playSound(SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.0f, 1.0f);
                this.порывВетра(who, меч);
            } else if (вПрыжке && (world = who.getWorld()) instanceof ServerWorld) {
                ServerWorld мир = (ServerWorld)world;
                мир.getChunkManager().sendToOtherNearbyPlayers((Entity)who, (Packet)new EntityAnimationS2CPacket((Entity)м, 4));
                who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
            } else {
                who.playSound(мечом ? SoundEvents.ENTITY_PLAYER_ATTACK_STRONG : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0f, 1.0f);
            }
            this.мойУрон.merge(м.getUuid(), Float.valueOf(Math.max(0.0f, было - м.getHealth())), Float::sum);
            this.побил(м);
            this.бил = true;
            ++this.ударов;
            if (размах) {
                this.размах(who, м, сила);
            }
            if (мечом) {
                меч.damage(1, (LivingEntity)who, EquipmentSlot.MAINHAND);
                if (who.getMainHandStack().isEmpty()) {
                    McFriend.LOGGER.info("Боря: меч сломался");
                    java.util.HashSet<String> метки = new java.util.HashSet<String>();
                    метки.add("меч");
                    if (булава) {
                        метки.add("булава");
                    }
                    Remark.сказать(who, Lines.БОЙ_СЛОМАЛОСЬ, this, метки);
                    who.снаряжение().достатьМеч(who, (Entity)м);
                }
            }
        }
    }

    /**
     * «Порыв ветра» на булаве: после удара сверху Борю подбрасывает, и он может
     * ударить ещё раз с высоты. Раньше чары просто лежали на предмете и ничего
     * не делали — игрок жаловался, что булава «не работает».
     */
    private void порывВетра(BoryaEntity who, ItemStack меч) {
        int уровень = net.donila.friend.item.Чары.уровень(меч,
            (net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment>)net.minecraft.enchantment.Enchantments.WIND_BURST);
        if (уровень <= 0 || !(who.getWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)who.getWorld();
        BlockPos под = who.getBlockPos();
        // Не подбрасываем над пустотой и в низком потолке: иначе Боря
        // шлёпнется с высоты, и это будет уже не приём, а членовредительство.
        if (who.getY() - мир.getBottomY() < 8
            || !мир.getBlockState(под.down()).isSolidBlock(мир, под.down())) {
            return;
        }
        for (int вверх = 1; вверх <= 2; ++вверх) {
            if (!мир.getBlockState(под.up(вверх)).isAir()) {
                return;
            }
        }
        who.setVelocity(who.getVelocity().x, 0.35 + 0.18 * уровень, who.getVelocity().z);
        who.velocityModified = true;
        who.fallDistance = 0.0f;
        who.playSound(SoundEvents.ITEM_MACE_SMASH_AIR, 1.0f, 1.0f);
        мир.spawnParticles(ParticleTypes.GUST, who.getX(), who.getY(), who.getZ(), 12, 0.4, 0.2, 0.4, 0.1);
        // Маршрут, построенный по земле, после подброса неактуален.
        who.пересчитатьПуть();
        McFriend.LOGGER.info("Боря: порыв ветра {} — подбросило", уровень);
    }

    private void размах(BoryaEntity who, MobEntity м, float сила) {
        boolean задел = false;
        for (MobEntity другой2 : who.getWorld().getEntitiesByClass(MobEntity.class, м.getBoundingBox().expand(1.0, 0.25, 1.0), д -> д != м && д.isAlive() && Enemies.злой(д))) {
            PlayerEntity тот;
            PlayerEntity другойНа;
            LivingEntity на = Threat.наКого(другой2);
            if (на != who && !(на instanceof PlayerEntity) || who.squaredDistanceTo((Entity)другой2) > 9.0) continue;
            float было = другой2.getHealth();

            LivingEntity livingEntity = Threat.наКого(другой2);
            PlayerEntity playerEntity = другойНа = livingEntity instanceof PlayerEntity ? (тот = (PlayerEntity)livingEntity) : null;
            if (!другой2.damage(who.getDamageSources().mobAttack((LivingEntity)who), сила / 2.0f)) continue;
            Fight.големНаТебе(другой2, другойНа);
            другой2.takeKnockback(0.4, who.getX() - другой2.getX(), who.getZ() - другой2.getZ());
            this.мойУрон.merge(другой2.getUuid(), Float.valueOf(Math.max(0.0f, было - другой2.getHealth())), Float::sum);
            this.побил(другой2);
            задел = true;
        }
        if (задел && who.getWorld() instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)who.getWorld();
            double кудаX = м.getX() - who.getX();
            double кудаZ = м.getZ() - who.getZ();
            double даль = Math.max(0.01, Math.hypot(кудаX, кудаZ));
            who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.0f);
            мир.spawnParticles((ParticleEffect)ParticleTypes.SWEEP_ATTACK, who.getX() + кудаX / даль, who.getBodyY(0.5), who.getZ() + кудаZ / даль, 0, кудаX / даль, 0.0, кудаZ / даль, 0.0);
        }
    }

    private boolean задел(BoryaEntity who, MobEntity м, long сейчас) {
        if (!this.бил || !(Threat.наКого(м) instanceof PlayerEntity) || !Уверенность.вплотную(м) || м.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) == null || Fight.големЦел(м)) {
            return false;
        }
        if (this.задетьВ < 0L) {
            this.задетьВ = сейчас + 60L + (long)who.getRandom().nextInt(41);
        }
        if (сейчас < this.задетьВ) {
            return false;
        }
        this.задетьВ = сейчас + 60L + (long)who.getRandom().nextInt(41);
        float угол = (float)(Math.atan2(who.getZ() - м.getZ(), who.getX() - м.getX()) * 180.0 / Math.PI) - 90.0f;
        м.setYaw(угол);
        м.setHeadYaw(угол);
        м.setBodyYaw(угол);
        м.swingHand(Hand.MAIN_HAND);
        boolean попал = м.tryAttack((Entity)who);
        McFriend.LOGGER.info("Боря: {} на тебе задел меня, попал {}, здоровье {}", new Object[]{м.getName().getString(), попал, String.format(Locale.ROOT, "%.1f", Float.valueOf(who.getHealth()))});
        return попал;
    }

    static boolean големЦел(MobEntity м) {
        return м instanceof IronGolemEntity && м.getHealth() > м.getMaxHealth() / 2.0f;
    }

    private static void големНаТебе(MobEntity м, PlayerEntity былНа) {
        if (былНа == null || !былНа.isAlive() || !Fight.големЦел(м)) {
            return;
        }
        м.setAttacker((LivingEntity)былНа);
        if (м instanceof Angerable) {
            Angerable злится = (Angerable)м;
            злится.setAngryAt(былНа.getUuid());
        }
        м.setTarget((LivingEntity)былНа);
    }

    private void вражда(BoryaEntity who, MobEntity м, long сейчас) {
        LivingEntity должен;
        boolean заТобой;
        PlayerEntity ты = combatPlayer(who);
        float мой = this.мойУрон.getOrDefault(м.getUuid(), Float.valueOf(0.0f)).floatValue();
        float твой = ты == null ? 0.0f : ownerDamage(who, м);
        boolean bl = заТобой = this.изЗаСпины && ты != null && ты.canTakeDamage();
        if (мой <= 0.0f && твой <= 0.0f && !заТобой) {
            this.наКого = Threat.наКого(м);
            return;
        }
        должен = твой > мой || заТобой ? ты : who;
        if (должен == who && ты != null && Fight.големЦел(м)) {
            должен = ты;
        }
        if (заТобой) {
            for (MobEntity другой : who.враги().злые()) {
                if (другой == м || !Threat.present(who, другой) || другой.getTarget() != who || !Уверенность.вплотную(другой)) continue;
                другой.setTarget((LivingEntity)ты);
            }
        }
        if (должен != this.наКого) {
            boolean заСпиной;
            boolean bl2 = заСпиной = ты != null && (double)who.distanceTo((Entity)ты) < 3.0;
            if (!Threat.present(who, this.наКого) || this.наКого.isSpectator()
                    || this.наКого != who && this.наКого != ты || сейчас - this.переключилВ >= (long)(заСпиной ? 20 : 100)) {
                this.наКого = должен;
                this.переключилВ = сейчас;
            }
        }
        if (Threat.present(who, this.наКого) && !this.наКого.isSpectator()
                && (this.наКого == who || this.наКого == ты) && м.getTarget() != this.наКого) {
            м.setTarget(this.наКого);
        }
    }

    private void победил(BoryaEntity who) {
        this.кончилось = true;
        boolean ещё = this.изЗаСпины && !Fight.злыхНет(who);
        double былоТруднее = this.труднее;
        if (this.бил && !this.криперРванул) {
            boolean вместе = this.цель != null && ownerDamage(who, this.цель) > 0;
            McFriend.LOGGER.info("Боря: драка кончилась, ударов {}, злых {}, здоровье {}{}", new Object[]{this.ударов, this.битые.size(), String.format(Locale.ROOT, "%.1f", Float.valueOf(who.getHealth())), вместе ? ", вместе с тобой" : ""});
            HashSet<String> метки = new HashSet<String>();
            метки.add(Уверенность.тон(this.труднее));
            метки.add(this.битые.size() > 1 ? "много злых" : "один злой");
            if (вместе) {
                метки.add("вместе");
            }
            if (this.группыБитых.size() == 1 && (this.группыБитых.contains("крипер") || this.группыБитых.contains("скелет") || this.группыБитых.contains("ведьма"))) {
                метки.addAll(this.группыБитых);
            }
            if (this.группыБитых.size() == 1 && this.группыБитых.contains("ведьма")) {
                Remark.сказать(who, Lines.БОЙ_ПОБЕДИЛ, this, метки, Set.of("ведьма"));
            } else {
                Remark.сказать(who, Lines.БОЙ_ПОБЕДИЛ, this, метки);
            }
        }
        this.забыть();
        this.изЗаСпины = ещё;
        if (ещё) {
            this.труднее = былоТруднее;
        } else {
            this.забытьБитых();
        }
    }

    private static boolean злыхНет(BoryaEntity who) {
        return who.враги().злые().stream().noneMatch(м -> м.isAlive() && (double)м.distanceTo((Entity)who) <= 40.0);
    }

    private void бросил(BoryaEntity who, MobEntity м, boolean отУдара) {
        this.кончилось = true;
        long сейчас = who.getWorld().getTime();
        this.неБратьсяДо = сейчас + 100L;
        this.бежитЗаСпинуС = сейчас;
        HashSet<String> метки = new HashSet<String>(Enemies.про(м));
        метки.add(отУдара || who.getHealth() < who.getMaxHealth() * 0.6f ? "ранен" : "ещё");
        boolean помогал = this.бил && ownerDamage(who, м) > 0;
        McFriend.LOGGER.info("Боря: бросаю драку — сумма {} из {}, здоровье {}", new Object[]{String.format(Locale.ROOT, "%.1f", Уверенность.сумма(who, м)), String.format(Locale.ROOT, "%.1f", Уверенность.запас(who)), String.format(Locale.ROOT, "%.1f", Float.valueOf(who.getHealth()))});
        Remark.сказать(who, помогал ? Lines.БОЙ_ИЗВИНИ : Lines.БОЙ_БРОСАЮ, this, метки);
        double былоТруднее = Math.min(this.труднее, Уверенность.сильнее(who, м));
        this.забыть();
        this.труднее = былоТруднее;
        this.изЗаСпины = true;
    }

    private void забыть() {
        this.цель = null;
        this.бил = false;
        this.криперРванул = false;
        this.отскокСказанПро = null;
        this.щитСказанПро = null;
        this.летятВБорю.clear();
        this.труднее = Double.MAX_VALUE;
        this.ударов = 0;
        this.наКого = null;
        this.мойУрон.clear();
        this.pendingShots.clear();
        this.задетьВ = -1L;
        this.фразаДракиВ = -1L;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончилось;
    }

    @Override
    public void end(BoryaEntity who) {
        this.сбилиВ = !this.кончилось && who.tasks().вытесняет() == null ? who.getWorld().getTime() : -1L;
        this.доСмерти = false;
        if (who.isUsingItem()) {
            who.clearActiveItem();
        }
        who.дерётся(false);
        who.безЛопаты(false);
        who.hurry(false);
        who.догоняет(false);
        who.eyes().отпустить();
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
        }
    }


    private static enum Бок {
        НЕЛЬЗЯ,
        РОВНО,
        СТУПЕНЬКА;

    }
}

