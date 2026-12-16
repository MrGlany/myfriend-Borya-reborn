/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.РудуТебе;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class Wheel {
    public static final String ИДИ = "иди";
    public static final String НЕ_ХОДИ = "не_ходи";
    public static final String ДОМОЙ = "домой";
    public static final String STOCK_DENY = "stock_deny";
    public static final String STOCK_ALLOW = "stock_allow";
    public static final String GROVE_PAUSE = "grove_pause";
    public static final String GROVE_RESUME = "grove_resume";
    public static final String КРОВАТЬ = "кровать";
    public static final String РАЗБУДИТЬ = "разбудить";
    public static final String ДЕРЕВО = "дерево";
    public static final String ЕДЫ = "еды";
    public static final String ПРОВОЖУ = "провожу";
    public static final String НЕ_ПРОВОЖУ = "не_провожу";
    public static final String ШАХТА_ПОШЛИ = "шахта_пошли";
    public static final String ШАХТА_НЕТ = "шахта_нет";
    public static final String ОТДАЙ_РУДУ = "отдай_руду";
    public static final String В_ШАХТУ = "в_шахту";
    public static final String РЫБАЛКА = "рыбалка";
    public static final String ПОПРОСИТЬ = "Попросить…";
    public static final String ЗАСЫПЬ_ЯМУ = "fill_pit";
    public static final double РАЗБУДИТЬ_РЯДОМ = 4.0;
    public static final double БОРЯ_ДАЛЬШЕ = 128.0;
    public static final double РУКА = 6.0;
    static final String ПОКАЖИ_МЕСТО = "mcfriend.text.show_me_the_spot_first";
    public static final String ВЕРСТАК_ПОКАЖУ = "верстак_покажу";
    public static final String ВЕРСТАК_ГДЕ_ХОЧЕШЬ = "верстак_где_хочешь";
    public static final String ПОКА_ТАК = "снаряжение_пока";
    public static final String ЕДА_НЕТ = "еда_нет";
    public static final String ЭТО_ТЕБЕ = "это_тебе";
    public static final String ХВАТИТ = "дрова_хватит";
    public static final String РУКАМИ = "дрова_руками";
    public static final String МОЖНО = "дрова_можно";
    public static final String НЕЛЬЗЯ = "дрова_нельзя";
    public static final String ОТДАЙ = "дрова_отдай";
    public static final String ПУСТЬ = "дрова_пусть";
    public static final String НЕ_НАДО = "дрова_не_надо";
    public static final String ИДИ_К_БЛОКУ = "иди_к_блоку";
    public static final String ЛУТАЙ_ДАНЖ = "лутай_данж";
    public static final String СОБЕРИ_РУДУ = "collect_nearby_ore";
    static final String В_ШАХТУ_УЖЕ = "mcfriend.text.borya_s_already_doing_that";
    static final String В_ШАХТУ_ПОСЛЕ_ДОЖДЯ = "mcfriend.text.will_go_after_the_rain";
    static final String В_ШАХТУ_РАНЕН = "mcfriend.text.borya_is_injured";
    static final String ЕДЫ_УЖЕ = "mcfriend.text.borya_s_already_doing_that";
    private static final String ПРОВОДЫ_ОТВЕТЬ = "mcfriend.text.answer_borya_first";
    static final String ШАХТА_ЗАПЕРТА = "mcfriend.text.leave_the_mine_first";
    static final String ДАЛЕКО_ОТ_ДОМА = "mcfriend.text.return_home_first";
    static final long ПРОСЬБЫ_ПОСЛЕ = 3600L;
    static final String[] ПРОСЬБЫ_РАНО = new String[]{"mcfriend.text.do_something_yourself_first", "mcfriend.text.just_got_here_and_already_asking", "mcfriend.text.play_by_yourself_for_a_few_minutes", "mcfriend.text.start_yourself_requests_can_wait", "mcfriend.text.borya_will_just_watch_you_do_it_yourself", "mcfriend.text.you_re_in_charge_here_so_you_start", "mcfriend.text.got_hands_then_get_to_it", "mcfriend.text.first_show_me_what_you_can_do", "mcfriend.text.first_prove_you_re_not_lazy", "mcfriend.text.at_least_a_few_minutes_without_requests", "mcfriend.text.you_first_then_borya"};
    public static boolean первыеМинутыНаСтенде;
    private static final boolean НА_СТЕНДЕ;
    static final String ГЛУБОКО_В_ШАХТЕ = "mcfriend.text.we_re_deep_in_a_mine";

    private Wheel() {
    }

    public static BoryaEntity ближний(ServerPlayerEntity игрок) {
        List<BoryaEntity> все = new ArrayList<BoryaEntity>(игрок.getServerWorld().getEntitiesByType(ModEntities.BORYA,
            б -> net.donila.friend.net.BoryaAccess.owns(игрок, б) && б.squaredDistanceTo((Entity)игрок) <= 16384.0));
        Comparator<BoryaEntity> поБлилости = Comparator.comparingDouble(б -> игрок.squaredDistanceTo((Entity)б));
        return все.stream().min(поБлилости).orElse(null);
    }

    public static BlockPos кровать(ServerPlayerEntity игрок, long смотрю) {
        if (смотрю == Long.MIN_VALUE) {
            return null;
        }
        BlockPos где = BlockPos.fromLong((long)смотрю);
        ServerWorld мир = игрок.getServerWorld();
        if (!мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4) || !мир.canSetBlock(где) || !мир.canPlayerModifyAt(игрок, где) || игрок.getEyePos().distanceTo(где.toCenterPos()) > 6.0) {
            return null;
        }
        BlockState s = мир.getBlockState(где);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }
        BlockPos head = s.get(BedBlock.PART) == BedPart.HEAD ? где : где.offset((Direction)s.get(BedBlock.FACING));
        return мир.isChunkLoaded(head.getX() >> 4, head.getZ() >> 4) && мир.canSetBlock(head)
                && мир.getWorldBorder().contains(head) && мир.canPlayerModifyAt(игрок, head) ? head : null;
    }

    public static List<WheelShow.Ответ> ответы(ServerPlayerEntity игрок, BoryaEntity боря, BlockPos кровать, BlockPos цель) {
        String пойти;
        ArrayList<WheelShow.Ответ> ответы = new ArrayList<WheelShow.Ответ>();
        if(net.donila.friend.home.StockAccess.manageable(игрок,боря,цель)) {
            boolean enabled=net.donila.friend.home.StockAccess.enabled(игрок.getServerWorld(),цель,игрок.getUuid());
            ответы.add(new WheelShow.Ответ(enabled?STOCK_DENY:STOCK_ALLOW,enabled?"mcfriend.wheel_text.stock_deny":"mcfriend.wheel_text.stock_allow",true,""));
        }
        if (боря.reunion().restricted()) {
            if (боря.reunion().canApologize(боря,игрок))
                ответы.add(new WheelShow.Ответ("reunion_apologize","mcfriend.reunion.apologize",true,""));
            return ответы;
        }
        String ждёшь = Wheel.ждёшь(боря);
        boolean вАду = боря.netherExpedition();
        boolean вДанже = !вАду && (net.donila.friend.diary.Where.вШахте(игрок.getServerWorld(), игрок.getBlockPos())
            || net.donila.friend.home.Structures.какая(игрок.getServerWorld(), игрок.getBlockPos()) != null);
        boolean рядомЛут = !вАду && боря.getWorld()==игрок.getWorld() && боря.squaredDistanceTo(игрок)<=24*24
                && (вДанже || net.donila.friend.task.ЛутаетДанж.nearbyLoot(игрок.getServerWorld(),игрок.getBlockPos()));
        if (рядомЛут && !боря.плохоОтносится() && net.donila.friend.net.BoryaAccess.owns(игрок,боря)) {
            String reason = боря.лутатьДанж() ? В_ШАХТУ_УЖЕ : боря.isSleeping() ? "mcfriend.text.borya_is_sleeping"
                    : боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" : боря.злится() ? "mcfriend.text.borya_is_angry"
                    : боря.замуровал()!=null ? "mcfriend.text.borya_is_walled_in" : ждёшь;
            ответы.add(new WheelShow.Ответ(ЛУТАЙ_ДАНЖ, "mcfriend.wheel_text.loot_the_dungeon_and_bring_the_loot", reason.isEmpty(), reason));
        }
        if (вДанже && !боря.плохоОтносится()) {
            String reason = боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" : боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" :
                    боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" : боря.свояШахта().вПоходе() ? В_ШАХТУ_УЖЕ :
                    !Кирка.умеет() ? "mcfriend.text.borya_has_not_learned_to_mine_ore_yet" :
                    !боря.естьКирка() ? "mcfriend.text.a_pickaxe_is_needed" : ждёшь;
            ответы.add(new WheelShow.Ответ(СОБЕРИ_РУДУ, "mcfriend.wheel_text.mine_nearby_ore", reason.isEmpty(), reason, ПОПРОСИТЬ));
        }
        if (цель != null && !боря.isSleeping() && !боря.вОбмороке() && боря.замуровал() == null && ждёшь.isEmpty()) {
            ответы.add(new WheelShow.Ответ(ИДИ_К_БЛОКУ, "mcfriend.wheel_text.go_to_that_block", true, ""));
        }
        var current = боря.tasks().current();
        if (net.donila.friend.net.BoryaAccess.owns(игрок, боря)) {
            if (боря.роща().plantingPaused(игрок.getServerWorld().getTime())) {
                ответы.add(new WheelShow.Ответ(GROVE_RESUME, "mcfriend.wheel_text.you_can_plant_trees_again", true, ""));
            } else if (net.donila.friend.task.Роща.plantingActive(боря)) {
                ответы.add(new WheelShow.Ответ(GROVE_PAUSE, "mcfriend.wheel_text.stop_planting_trees_for_now", true, ""));
            }
        }
        boolean recall = боря.идтиК() != null || боря.рудуПросили() || боря.лутатьДанж()
                || current instanceof net.donila.friend.task.Добывает
                || current instanceof net.donila.friend.task.ПодбираетРуду
                || current instanceof net.donila.friend.task.КБлоку
                || current instanceof net.donila.friend.task.ЛутаетДанж;
        boolean caveHome = боря.шахта().заперта() || вДанже || боря.ведётДомойИзШахты();
        if (caveHome && !боря.ведётДомойИзШахты()) {
            String reason = боря.дом().дом() == null ? "mcfriend.text.no_home" : боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" :
                    боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" : боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" :
                    боря.свояШахта().вПоходе() ? В_ШАХТУ_УЖЕ : ждёшь;
            ответы.add(new WheelShow.Ответ(ДОМОЙ, "mcfriend.wheel_text.go_home", reason.isEmpty(), reason));
        }
        if (боря.switched("ходить за мной") && !recall && !боря.ведётДомойИзШахты()) {
            boolean заперта = боря.шахта().заперта();
            boolean далеко = !вАду && боря.заМнойДалеко();
            if (далеко && !caveHome) {
                boolean спит = боря.isSleeping();
                boolean обморок = боря.вОбмороке();
                boolean замурован = боря.замуровал() != null;
                ответы.add(new WheelShow.Ответ(ДОМОЙ, "mcfriend.wheel_text.go_home", !заперта && !спит && !обморок && !замурован && ждёшь.isEmpty(), заперта ? ШАХТА_ЗАПЕРТА : (замурован ? "mcfriend.text.borya_is_walled_in" : (обморок ? "mcfriend.text.borya_has_fainted" : (спит ? "mcfriend.text.borya_is_sleeping" : ждёшь)))));
            } else if (!caveHome) {
                ответы.add(new WheelShow.Ответ(НЕ_ХОДИ, "mcfriend.wheel_text.you_don_t_have_to_follow_me", !заперта && ждёшь.isEmpty(), заперта ? ШАХТА_ЗАПЕРТА : ждёшь));
            }
        } else {
            boolean спит = боря.isSleeping();
            boolean обморок = боря.вОбмороке();
            boolean отказал = Tiredness.отдыхает(боря) && боря.усталость().отказалЗаМной() && Sleep.естьГдеЛечь(боря);
            boolean злой = боря.злится() && боря.злойОтказал();
            boolean провожаешь = боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ;
            boolean просит = !ждёшь.isEmpty();
            boolean замурован = боря.замуровал() != null;
            // «Иди за мной» больше не прячется в первый день (issue #5): кнопка
            // видна всегда, а привязь в первый день всё равно короткая (16 блоков).
            ответы.add(new WheelShow.Ответ(ИДИ, "mcfriend.wheel_text.follow_me", !спит && !обморок && !отказал && !злой && !провожаешь && !просит && !замурован, замурован ? "mcfriend.text.borya_is_walled_in" : (обморок ? "mcfriend.text.borya_has_fainted" : (спит ? "mcfriend.text.borya_is_sleeping" : (злой ? "mcfriend.text.borya_is_angry" : (отказал ? "mcfriend.text.borya_is_exhausted" : (провожаешь ? "mcfriend.text.borya_is_already_nearby" : ждёшь)))))));
        }
        // Automatic companionship can follow even with the explicit switch off.
        // Give the owner a way to leave Borya at home in that state as well.
        if (!caveHome && боря.дом().дом() != null && !боря.домойПоКнопке()
                && ответы.stream().noneMatch(answer -> ДОМОЙ.equals(answer.id()))) {
            String reason = боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" : боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" :
                    боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" :
                    боря.свояШахта().вПоходе() ? В_ШАХТУ_УЖЕ : ждёшь;
            ответы.add(new WheelShow.Ответ(ДОМОЙ, "mcfriend.wheel_text.go_home", reason.isEmpty(), reason));
        }
        if (Кирка.умеет() && боря.шахта().заперта()) {
            boolean есть = !боря.кирка().своя(боря).isEmpty();
            boolean спит = боря.isSleeping();
            boolean обморок = боря.вОбмороке();
            ответы.add(new WheelShow.Ответ(ОТДАЙ_РУДУ, "mcfriend.wheel_text.give_me_the_ore", есть && !спит && !обморок && ждёшь.isEmpty(), обморок ? "mcfriend.text.borya_has_fainted" : (спит ? "mcfriend.text.borya_is_sleeping" : (!есть ? "mcfriend.text.borya_has_no_ore" : ждёшь))));
        }
        if (боря.isSleeping()) {
            String нельзя = (double)игрок.distanceTo((Entity)боря) > 4.0 ? "mcfriend.text.come_closer_to_him" : ждёшь;
            ответы.add(new WheelShow.Ответ(РАЗБУДИТЬ, "mcfriend.wheel_text.wake_borya_up", нельзя.isEmpty(), нельзя));
        }
        if (кровать != null) {
            HomeMemory.Дом дом = боря.дом().дом();
            String нельзя = "";
            нельзя = дом == null ? "mcfriend.text.no_home" : (!BoryaBed.вДоме(дом, кровать) ? "mcfriend.text.bed_not_in_home" : (кровать.equals(боря.кровать().где()) ? "mcfriend.text.he_already_has_it" : ждёшь));
            ответы.add(new WheelShow.Ответ(КРОВАТЬ, "mcfriend.wheel_text.this_is_your_bed", нельзя.isEmpty(), нельзя));
        }
        String string = пойти = боря.дом().дом() != null ? "mcfriend.text.escorting" : "mcfriend.wheel_text.let_s_go";
        if (боря.шахта().ждётОтвета()) {
            ответы.add(new WheelShow.Ответ(ШАХТА_ПОШЛИ, "mcfriend.wheel_text.let_s_go", true, ""));
            ответы.add(new WheelShow.Ответ(ШАХТА_НЕТ, "mcfriend.wheel_text.no", true, ""));
        }
        if (боря.проводить() == BoryaEntity.Проводить.ПРОСИТ) {
            ответы.add(new WheelShow.Ответ(ПРОВОЖУ, пойти, true, ""));
            ответы.add(new WheelShow.Ответ(НЕ_ПРОВОЖУ, "mcfriend.wheel_text.no", true, ""));
        } else if (Foe.вНоре(боря) && игрок.getWorld().isNight() && (double)игрок.distanceTo((Entity)боря) <= 6.0) {
            ответы.add(new WheelShow.Ответ(ПРОВОЖУ, пойти, ждёшь.isEmpty(), ждёшь));
        }
        if (боря.снаряжение().ждёт()) {
            ответы.add(new WheelShow.Ответ(ПОКА_ТАК, боря.снаряжение().ждётБроню() ? "mcfriend.wheel_text.not_now" : "mcfriend.wheel_text.not_with_fists", true, ""));
        }
        if (боря.голод().ждётОтвета()) {
            ответы.add(new WheelShow.Ответ(ЕДА_НЕТ, "mcfriend.wheel_text.no", true, ""));
        }
        if (боря.запасДерева().ждётТвоегоОтвета()) {
            ответы.add(new WheelShow.Ответ(ВЕРСТАК_ПОКАЖУ, "mcfriend.wheel_text.i_ll_show_you_now", true, ""));
            ответы.add(new WheelShow.Ответ(ВЕРСТАК_ГДЕ_ХОЧЕШЬ, "mcfriend.wheel_text.place_it_wherever_you_want", true, ""));
        }
        if (боря.броски().мусорРядом((PlayerEntity)игрок, боря)) {
            ответы.add(new WheelShow.Ответ(ЭТО_ТЕБЕ, "mcfriend.wheel_text.this_is_for_you", ждёшь.isEmpty(), ждёшь));
        }
        var repair = боря.tasks().find(net.donila.friend.task.CraterRepair.class);
        if (repair.waiting(боря, игрок)) {
            ответы.add(new WheelShow.Ответ(repair.yesId(), "mcfriend.wheel_text.go_ahead_fill_the_crater", true, ""));
            ответы.add(new WheelShow.Ответ(repair.noId(), "mcfriend.wheel_text.leave_it_alone", true, ""));
        } else if (repair.activeFor(боря, игрок)) {
            ответы.add(new WheelShow.Ответ(repair.cancelId(), "mcfriend.wheel_text.stop_repairing", true, ""));
        }
        if (net.donila.friend.build.BuildSkills.unlocked(боря)) {
            String reason = !ждёшь.isEmpty() ? ждёшь : repair.canRequest(боря,игрок,цель) ? "" :
                    repair.activeFor(боря,игрок) ? "mcfriend.text.borya_is_already_filling_a_hole" : "mcfriend.text.look_at_the_bottom_of_the_hole";
            ответы.add(new WheelShow.Ответ(ЗАСЫПЬ_ЯМУ,"mcfriend.wheel_text.fill_this_hole",reason.isEmpty(),reason,ПОПРОСИТЬ));
        }
        if (вАду) {
            ответы.removeIf(answer -> !java.util.Set.of(ИДИ,НЕ_ХОДИ,ПОКА_ТАК,ЕДА_НЕТ,ЭТО_ТЕБЕ,STOCK_DENY,STOCK_ALLOW).contains(answer.id()));
            return ответы;
        }
        Wheel.дрова(боря, ответы, ждёшь);
        return ответы;
    }

    static String ждёшь(BoryaEntity боря) {
        return Wheel.ждётОтвета(боря) ? ПРОВОДЫ_ОТВЕТЬ : (боря.запасДерева().показЖдёт() ? ПОКАЖИ_МЕСТО : "");
    }

    public static boolean ждётОтвета(BoryaEntity боря) {
        Request р = боря.дрова();
        return боря.проводить() == BoryaEntity.Проводить.ПРОСИТ || р != null && !р.вопрос.isEmpty() && р.ответ.isEmpty() || боря.снаряжение().ждёт() || боря.голод().ждётОтвета() || боря.шахта().ждётОтвета() || боря.запасДерева().ждётТвоегоОтвета()
                || боря.tasks().find(net.donila.friend.task.CraterRepair.class).waiting(боря);
    }

    private static void дрова(BoryaEntity боря, List<WheelShow.Ответ> ответы, String ждёшь) {
        Request р = боря.дрова();
        if (р != null && р.идёт() && !р.себе) {
            ответы.add(new WheelShow.Ответ(ДЕРЕВО, "mcfriend.wheel_text.get_some_wood", !р.ужеГоворил && ждёшь.isEmpty(), р.ужеГоворил ? "mcfriend.text.leave_borya_alone_he_s_already_doing_it" : ждёшь, ПОПРОСИТЬ));
            ответы.add(р.помощь ? new WheelShow.Ответ(НЕ_НАДО, "mcfriend.wheel_text.don_t", true, "") : new WheelShow.Ответ(ХВАТИТ, "mcfriend.wheel_text.stop", true, ""));
            if ("топор".equals(р.вопрос)) {
                ответы.add(new WheelShow.Ответ(РУКАМИ, "mcfriend.wheel_text.chop_by_hand", true, ""));
            }
            if ("твоё".equals(р.вопрос)) {
                ответы.add(new WheelShow.Ответ(МОЖНО, "mcfriend.wheel_text.can_chop", true, ""));
                ответы.add(new WheelShow.Ответ(НЕЛЬЗЯ, "mcfriend.wheel_text.don_t_touch", true, ""));
            }
            Wheel.вШахту(боря, ответы, Wheel.проводы(боря), ждёшь);
            return;
        }
        if (р != null && "сундук".equals(р.вопрос)) {
            ответы.add(new WheelShow.Ответ(ОТДАЙ, "mcfriend.wheel_text.give_it", true, ""));
            ответы.add(new WheelShow.Ответ(ПУСТЬ, "mcfriend.wheel_text.leave_it", true, ""));
        }
        String отказ = боря.дроваОтказ();
        String проводы = Wheel.проводы(боря);
        String нельзя = !Wheel.рано(боря, 0).isEmpty() ? Wheel.рано(боря, 0) : (!проводы.isEmpty() ? проводы : (боря.шахта().глубоко(боря) ? ГЛУБОКО_В_ШАХТЕ : (боря.шахта().заперта() ? ШАХТА_ЗАПЕРТА : (боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" : (боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" : (боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" : (боря.злится() && боря.злойОтказал() ? "mcfriend.text.borya_is_angry" : ("дождь".equals(отказ) ? "mcfriend.text.it_s_raining" : ("устал".equals(отказ) ? "mcfriend.text.borya_is_tired" : ждёшь)))))))));
        int ступень = Axes.ступеньУ(боря);
        if (нельзя.isEmpty() && ступень >= 4) {
            int[] nArray;
            if (ступень >= 5) {
                int[] nArray2 = new int[4];
                nArray2[0] = 16;
                nArray2[1] = 32;
                nArray2[2] = 64;
                nArray = nArray2;
                nArray2[3] = 128;
            } else {
                int[] nArray3 = new int[3];
                nArray3[0] = 16;
                nArray3[1] = 32;
                nArray = nArray3;
                nArray3[2] = 64;
            }
            for (int сколько : nArray) {
                ответы.add(new WheelShow.Ответ("дерево:" + сколько, String.valueOf(сколько), true, "", "Попросить…/Добудь дерева"));
            }
            ответы.add(Wheel.еды(боря, проводы, ждёшь));
            ответы.add(Wheel.рыбалка(боря, проводы, ждёшь));
            Wheel.вШахту(боря, ответы, проводы, ждёшь);
            return;
        }
        ответы.add(new WheelShow.Ответ(ДЕРЕВО, "mcfriend.wheel_text.get_some_wood", нельзя.isEmpty(), нельзя, ПОПРОСИТЬ));
        ответы.add(Wheel.еды(боря, проводы, ждёшь));
        ответы.add(Wheel.рыбалка(боря, проводы, ждёшь));
        Wheel.вШахту(боря, ответы, проводы, ждёшь);
    }

    /** «Поймай рыбы» в колесе: раньше рыбалка была только автоматической. */
    private static WheelShow.Ответ рыбалка(BoryaEntity боря, String проводы, String ждёшь) {
        String нельзя = "";
        if (!BoryaSkills.есть(BoryaSkills.РЫБАЛКА)) {
            нельзя = "mcfriend.text.learn_fishing_first";
        } else if (!Wheel.естьУдочка(боря)) {
            нельзя = "mcfriend.text.need_a_fishing_rod";
        } else if (боря.рыбачитьПросили()) {
            нельзя = "mcfriend.text.borya_s_already_doing_that";
        } else if (!проводы.isEmpty()) {
            нельзя = проводы;
        } else if (боря.isSleeping()) {
            нельзя = "mcfriend.text.borya_is_sleeping";
        } else if (боря.вОбмороке()) {
            нельзя = "mcfriend.text.borya_has_fainted";
        } else if (!Wheel.естьВодаРядом(боря)) {
            нельзя = "mcfriend.text.no_water_nearby";
        } else if (!ждёшь.isEmpty()) {
            нельзя = ждёшь;
        }
        return new WheelShow.Ответ(РЫБАЛКА, "mcfriend.wheel_text.catch_fish", нельзя.isEmpty(), нельзя, ПОПРОСИТЬ);
    }

    private static boolean естьУдочка(BoryaEntity боря) {
        for (int i = 0; i < боря.bag().size(); ++i) {
            ItemStack стек = боря.bag().getStack(i);
            if (!стек.isEmpty() && стек.isOf(Items.FISHING_ROD)) {
                return true;
            }
        }
        return false;
    }

    private static boolean естьВодаРядом(BoryaEntity боря) {
        BlockPos центр = боря.getBlockPos();
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                for (int dy = -2; dy <= 2; ++dy) {
                    if (боря.getWorld().getFluidState(центр.add(dx, dy, dz)).isIn(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void вШахту(BoryaEntity боря, List<WheelShow.Ответ> ответы, String проводы, String ждёшь) {
        String нельзя;
        if (!MineProgress.взят("сам")) {
            return;
        }
        String string = нельзя = !проводы.isEmpty() ? проводы : Wheel.вШахтуНельзя(боря);
        if (нельзя.isEmpty()) {
            нельзя = боря.свояШахта().ждётДождя() ? В_ШАХТУ_ПОСЛЕ_ДОЖДЯ : ждёшь;
        }
        ответы.add(new WheelShow.Ответ(В_ШАХТУ, "mcfriend.wheel_text.go_to_the_mine", нельзя.isEmpty(), нельзя, ПОПРОСИТЬ));
    }

    public static String вШахтуНельзя(BoryaEntity боря) {
        String проводы = Wheel.проводы(боря);
        return !проводы.isEmpty() ? проводы : (боря.шахта().заперта() ? ШАХТА_ЗАПЕРТА : (боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" : (боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" : (боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" : (боря.злится() ? "mcfriend.text.borya_is_angry" : (боря.свояШахта().вПоходе() ? "mcfriend.text.borya_s_already_doing_that" : (!боря.естьКирка() ? "mcfriend.text.borya_has_no_pickaxe" : (Tiredness.устал(боря) ? "mcfriend.text.borya_is_tired" : (боря.getHealth() <= боря.getMaxHealth() / 2.0f ? В_ШАХТУ_РАНЕН : "")))))))));
    }

    private static boolean вШахтуНачать(ServerPlayerEntity игрок, BoryaEntity боря) {
        ServerWorld мир = игрок.getServerWorld();
        if (Wood.дождь(мир, боря)) {
            боря.свояШахта().послеДождя(игрок.getUuid(), мир.getTime());
            боря.ответить(Lines.САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ, (PlayerEntity)игрок);
            McFriend.LOGGER.info("Боря: колесо — «Сходи в шахту» в дождь: подожду и пойду сам, когда кончится");
            return true;
        }
        Wheel.вШахтуПойти(боря, игрок.getUuid(), мир.getTime());
        боря.ответить(Lines.САМ_В_ШАХТУ_ИДУ, (PlayerEntity)игрок);
        return true;
    }

    public static void вШахтуПойти(BoryaEntity боря, UUID чей, long сейчас) {
        double до;
        СвояШахта ш;
        boolean заМной = боря.switched("ходить за мной");
        if (заМной) {
            боря.flip("ходить за мной", false);
        }
        if ((ш = боря.свояШахта()).есть() && (до = Math.hypot((double)ш.вход().getX() + 0.5 - боря.getX(), (double)ш.вход().getZ() + 0.5 - боря.getZ())) > 200.0) {
            McFriend.LOGGER.info("Боря: своя шахта осталась далеко ({} бл, вход {}): выкопаю новую", ((int)до), ш.вход().toShortString());
            ш.забыть();
        }
        int норма = СвояШахта.норма(MineProgress.уровень(), MineProgress.ПОСЛЕДНИЙ);
        ш.начать(чей, сейчас, норма, заМной);
        McFriend.LOGGER.info("Боря: колесо — «Сходи в шахту»: норма {} блоков руды, своя шахта {}", норма, (ш.есть() ? "есть" : "ещё не выкопана"));
    }

    private static WheelShow.Ответ еды(BoryaEntity боря, String проводы, String ждёшь) {
        String нельзя = !Wheel.рано(боря, 1).isEmpty() ? Wheel.рано(боря, 1) : (!проводы.isEmpty() ? проводы : (боря.шахта().глубоко(боря) ? ГЛУБОКО_В_ШАХТЕ : (боря.шахта().заперта() ? ШАХТА_ЗАПЕРТА : (боря.замуровал() != null ? "mcfriend.text.borya_is_walled_in" : (боря.вОбмороке() ? "mcfriend.text.borya_has_fainted" : (боря.isSleeping() ? "mcfriend.text.borya_is_sleeping" : (боря.злится() && боря.злойОтказал() ? "mcfriend.text.borya_is_angry" : ("дождь".equals(боря.едаОтказ()) ? "mcfriend.text.it_s_raining" : ("устал".equals(боря.едаОтказ()) ? "mcfriend.text.borya_is_tired" : (боря.найдиЕды() != null ? "mcfriend.text.borya_s_already_doing_that" : ждёшь))))))))));
        return new WheelShow.Ответ(ЕДЫ, "mcfriend.wheel_text.find_food", нельзя.isEmpty(), нельзя, ПОПРОСИТЬ);
    }

    private static String проводы(BoryaEntity боря) {
        return боря.проводить() == BoryaEntity.Проводить.ПРОСИТ || боря.шахта().ждётОтвета() ? ПРОВОДЫ_ОТВЕТЬ : (боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ ? "mcfriend.text.lead_borya_first" : "");
    }

    static String рано(BoryaEntity боря, int какая) {
        ServerWorld мир;
        World world;
        if (НА_СТЕНДЕ && !первыеМинутыНаСтенде || !((world = боря.getWorld()) instanceof ServerWorld) || (мир = (ServerWorld)world).getTime() >= 3600L) {
            return "";
        }
        return Wheel.подпись(мир.getSeed(), какая);
    }

    public static String подпись(long зерно, int какая) {
        return ПРОСЬБЫ_РАНО[Math.floorMod(Long.hashCode(зерно) + какая, ПРОСЬБЫ_РАНО.length)];
    }

    private static boolean дроваНачать(ServerPlayerEntity игрок, BoryaEntity боря, int выбрано) {
        Request новая;
        boolean старыеВСундуке;
        if (боря.замуровал() != null) {
            return true;
        }
        Request р = боря.дрова();
        if (р != null && р.идёт() && !р.себе) {
            р.ужеГоворил = true;
            боря.ответить(р.помощь ? Lines.ДРОВА_УЖЕ_ПОМОГАЮ : Lines.ДРОВА_УЖЕ, (PlayerEntity)игрок);
            return true;
        }
        if (Foe.рядомОпасно(боря)) {
            боря.ответить(Lines.БОЙ_ОПАСНО, (PlayerEntity)игрок, Foe.тонОтказа(боря));
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а рядом злой: сейчас опасно");
            return true;
        }
        if (боря.злится()) {
            боря.злойОтказал(боря.обиделсяДо());
            боря.ворчать(боря.злитсяЗаСтену() ? Lines.ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ : (боря.злитсяЗаДобычу() ? Lines.ДОБЫЧА_ДРОВА_ЗЛЮСЬ : (боря.злитсяЗаПечку() ? Lines.ПЕЧКА_ДРОВА_ЗЛЮСЬ : (боря.злитсяЗаВоду() ? Lines.ВОДА_ДРОВА_ЗЛЮСЬ : Lines.ДРОВА_ЗЛЮСЬ))), Set.of(), (PlayerEntity)игрок);
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а он злится: не пойду");
            return true;
        }
        if (Tiredness.устал(боря)) {
            боря.ответить(Lines.ДРОВА_БЕЗ_СИЛ, (PlayerEntity)игрок);
            боря.дроваОтказ("устал");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }
        ServerWorld мир = игрок.getServerWorld();
        if (Wood.дождь(мир, боря)) {
            боря.ответить(Lines.ДРОВА_ДОЖДЬ, (PlayerEntity)игрок);
            боря.дроваОтказ("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а на улице дождь: до конца дождя кнопка серая");
            return true;
        }
        boolean bl = старыеВСундуке = р != null && р.шаг == Request.Шаг.ДОЛОЖИТЬ && р.вСундуке > 0;
        if (р != null && р.себе) {
            новая = р;
            Wood.себеВТвою(боря, р, игрок, выбрано);
        } else {
            новая = new Request(игрок.getUuid(), игрок.getBlockPos());
            новая.выбрано = выбрано;
        }
        новая.заМной = боря.switched("ходить за мной");
        if (новая.заМной) {
            боря.flip("ходить за мной", false);
        }
        боря.дрова(новая);
        if (старыеВСундуке) {
            боря.ответить(Lines.ДРОВА_ЕЩЁ_А_В_СУНДУКЕ, (PlayerEntity)игрок);
        } else if (!(Wood.будетПроситьТопор(боря) || !мир.isDay() && боря.ответить(Lines.ДРОВА_НОЧЬЮ, (PlayerEntity)игрок))) {
            боря.ответить(Lines.ДРОВА_ИДУ, (PlayerEntity)игрок);
        }
        McFriend.LOGGER.info("Боря: колесо — «Добудь дерева»{}", выбрано > 0 ? " (" + выбрано + ")" : "");
        return true;
    }

    private static boolean едыНачать(ServerPlayerEntity игрок, BoryaEntity боря) {
        if (боря.замуровал() != null) {
            return true;
        }
        if (боря.злится()) {
            боря.злойОтказал(боря.обиделсяДо());
            боря.ворчать(боря.злитсяЗаСтену() ? Lines.НАЙДИ_ЗЛЮСЬ_СТЕНА : (боря.злитсяЗаДобычу() ? Lines.НАЙДИ_ЗЛЮСЬ_ДОБЫЧА : (боря.злитсяЗаПечку() ? Lines.НАЙДИ_ЗЛЮСЬ_ПЕЧКА : (боря.злитсяЗаВоду() ? Lines.НАЙДИ_ЗЛЮСЬ_ВОДА : Lines.НАЙДИ_ЗЛЮСЬ_УДАРЫ))), Set.of(), (PlayerEntity)игрок);
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а он злится: не пойду");
            return true;
        }
        ServerWorld мир = игрок.getServerWorld();
        if (Wood.дождь(мир, боря)) {
            боря.ответить(Lines.НАЙДИ_ДОЖДЬ, (PlayerEntity)игрок, Set.of("охота"));
            боря.едаОтказ("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а на улице дождь: не пойду, до конца дождя кнопка серая");
            return true;
        }
        if (Tiredness.устал(боря)) {
            боря.ответить(Lines.НАЙДИ_УСТАЛ, (PlayerEntity)игрок, Set.of("охота"));
            боря.едаОтказ("устал");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }
        boolean заМной = боря.switched("ходить за мной");
        if (заМной) {
            боря.flip("ходить за мной", false);
        }
        боря.найдиЕды(игрок.getUuid(), мир.getTime(), заМной);
        боря.ответить(Lines.НАЙДИ_ИДУ, (PlayerEntity)игрок, Set.of("охота"));
        McFriend.LOGGER.info("Боря: колесо — «Найди еды»");
        return true;
    }

    public static void открыть(ServerPlayerEntity игрок, WheelAsk просьба) {
        WheelShow show = prepare(игрок, просьба);
        if (show == null) {
            игрок.sendMessage(Text.translatable(net.donila.friend.entity.Появление.storedWithPlayer(игрок)
                    ? "mcfriend.ui.borya_stored_with_player" : "mcfriend.ui.borya_isn_t_nearby"), true);
            return;
        }
        ServerPlayNetworking.send(игрок, show);
    }

    /** Exercise the real session and selection path without sending a UI packet in a debug scenario. */
    public static boolean selectForScenario(ServerPlayerEntity player, String action) {
        return selectForScenario(player,action,null);
    }

    public static boolean selectForScenario(ServerPlayerEntity player, String action, BlockPos target) {
        WheelShow show = prepare(player, new WheelAsk(target==null ? WheelAsk.НИКУДА : target.asLong()));
        return show != null && выбрал(player, new WheelPick(action, show.кровать(), show.session()));
    }

    private static WheelShow prepare(ServerPlayerEntity игрок, WheelAsk просьба) {
        BoryaEntity боря = Wheel.ближний(игрок);
        WheelSession.forget(игрок);
        if (боря == null) return null;
        BlockPos кровать = Wheel.кровать(игрок, просьба.смотрю());
        BlockPos цель = кровать != null || просьба.смотрю() == WheelAsk.НИКУДА ? null : BlockPos.fromLong(просьба.смотрю());
        if (цель != null && !validTarget(игрок, цель)) {
            цель = null;
        }
        long поле = кровать != null ? кровать.asLong() : (цель != null ? цель.asLong() : Long.MIN_VALUE);
        List<WheelShow.Ответ> answers = Wheel.ответы(игрок, боря, кровать, цель);
        UUID token = WheelSession.open(игрок, боря, поле, answers);
        return new WheelShow(боря.getName().getString(), answers, поле, token);
    }

    private static boolean validTarget(ServerPlayerEntity player, BlockPos target) {
        ServerWorld world = player.getServerWorld();
        return player.getEyePos().distanceTo(target.toCenterPos()) <= 32.0
                && world.canSetBlock(target) && world.getWorldBorder().contains(target)
                && world.isChunkLoaded(target.getX() >> 4, target.getZ() >> 4);
    }

    public static boolean выбрал(ServerPlayerEntity игрок, WheelPick выбор) {
        BoryaEntity боря = WheelSession.consume(игрок, выбор);
        if (боря == null) {
            return false;
        }
        BlockPos кровать = выбор.кровать() == Long.MIN_VALUE ? null : Wheel.кровать(игрок, выбор.кровать());
        BlockPos цель = выбор.кровать() == Long.MIN_VALUE || кровать != null ? null : BlockPos.fromLong(выбор.кровать());
        if (цель != null && !validTarget(игрок, цель)) return false;
        WheelShow.Ответ ответ = Wheel.ответы(игрок, боря, кровать, цель).stream().filter(о -> о.id().equals(выбор.id())).findFirst().orElse(null);
        if (ответ == null || !ответ.можно()) {
            McFriend.LOGGER.info("Боря: колесо — «{}» уже нельзя", выбор.id());
            return false;
        }
        var repair = боря.tasks().find(net.donila.friend.task.CraterRepair.class);
        if (ЗАСЫПЬ_ЯМУ.equals(ответ.id())) return repair.request(боря,игрок,цель);
        if (ответ.id().startsWith("crater_")) return repair.answer(боря, игрок, ответ.id());
        if ("reunion_apologize".equals(ответ.id())) return боря.reunion().apologize(боря,игрок);
        switch (ответ.id()) {
            case STOCK_DENY, STOCK_ALLOW: {
                return net.donila.friend.home.StockAccess.toggle(игрок,боря,цель,STOCK_ALLOW.equals(ответ.id()));
            }
            case GROVE_PAUSE: {
                if (!net.donila.friend.task.Роща.plantingActive(боря)) return false;
                боря.роща().pausePlanting(игрок.getServerWorld().getTime());
                боря.tasks().прервать(боря, "попросили пока не сажать деревья");
                боря.said().забыть(Lines.GROVE_PAUSE);
                боря.ответить(Lines.GROVE_PAUSE, (PlayerEntity)игрок);
                return true;
            }
            case GROVE_RESUME: {
                боря.роща().resumePlanting();
                боря.said().забыть(Lines.GROVE_RESUME);
                боря.ответить(Lines.GROVE_RESUME, (PlayerEntity)игрок);
                return true;
            }
            case ЛУТАЙ_ДАНЖ: {
                if (боря.плохоОтносится()) {
                    боря.ответить(Lines.ОТНОШЕНИЯ_ПЛОХО, (PlayerEntity)игрок);
                    return true;
                }
                боря.закончитьИдти();
                боря.закончитьРуду();
                боря.попроситьЛутать();
                боря.ответить(Lines.ДАНЖ_ЛУТ, (PlayerEntity)игрок);
                McFriend.LOGGER.info("Боря: колесо — «Лутай данж»");
                return true;
            }
            case СОБЕРИ_РУДУ: {
                боря.попроситьРуду();
                McFriend.LOGGER.info("Боря: колесо — «Добудь руду рядом»");
                return true;
            }
            case ИДИ_К_БЛОКУ: {
                if (цель == null) {
                    return false;
                }
                боря.попроситьИдти(цель);
                боря.ответить(Lines.К_БЛОКУ, (PlayerEntity)игрок);
                McFriend.LOGGER.info("Боря: колесо — «Иди к блоку» {}", цель.toShortString());
                return true;
            }
            case "иди": {
                if (боря.шахта().нельзяЗаТобой() && !OpenSkills.шахта()) {
                    боря.said().забыть(Lines.ШАХТА_НЕ_ПОЛЕЗУ);
                    боря.ворчать(Lines.ШАХТА_НЕ_ПОЛЕЗУ, Set.of(), (PlayerEntity)игрок);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а ты в шахте и навыка шахты нет: не полезу");
                    return true;
                }
                if (боря.злится()) {
                    боря.злойОтказал(боря.обиделсяДо());
                    Identifier злюсь = боря.злитсяЗаСтену() ? Lines.ЗАМУРОВАН_ЗЛЮСЬ : (боря.злитсяЗаДобычу() ? Lines.ДОБЫЧА_ЗЛЮСЬ : (боря.злитсяЗаПечку() ? Lines.ПЕЧКА_ЗЛЮСЬ : (боря.злитсяЗаВоду() ? Lines.ВОДА_ЗЛЮСЬ : Lines.ЗЛЮСЬ)));
                    боря.said().забыть(злюсь);
                    боря.ворчать(злюсь, Set.of(), (PlayerEntity)игрок);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а он злится: не пойду");
                    return true;
                }
                if (Tiredness.отдыхает(боря) && Sleep.естьГдеЛечь(боря)) {
                    боря.усталость().отказалЗаМной(true);
                    боря.said().забыть(Lines.НЕ_ПОЙДУ);
                    Remark.сказать(боря, Lines.НЕ_ПОЙДУ, null);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а сил нет: не пойду, пока не отдохну");
                    return true;
                }
                if (боря.свояШахта().вПоходе()) {
                    СвояШахта.Поход поход = боря.свояШахта().поход();
                    поход.заМной = true;
                    if (поход.бросил.isEmpty()) {
                        поход.бросил = "за мной";
                    }
                    боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, (PlayerEntity)игрок);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди похода в шахту: поднимусь, отдам, что накопал, и пойду ({} из {})", поход.всего(), поход.норма);
                    return true;
                }
                Request р = боря.дрова();
                if (р != null && р.себе) {
                    Wood.себеБросить(боря);
                } else if (р != null && (р.идёт() || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ)) {
                    р.заМной = true;
                    р.неРаньше = -1L;
                    if (р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ) {
                        р.шаг = Request.Шаг.ОТДАТЬ;
                    }
                    if (р.бросил.isEmpty() || "топор".equals(р.бросил)) {
                        р.бросил = "за мной";
                    }
                    боря.шахта().позвал(боря);
                    боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, (PlayerEntity)игрок);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди дров: отдам, что успел, и пойду ({}/{})", р.нарублено, р.сколько);
                    return true;
                }
                if (боря.найдиЕды() != null) {
                    боря.найдиЕдыПозвать();
                    боря.шахта().позвал(боря);
                    боря.ответить(Lines.ИДУ_ЗА_ТОБОЙ, (PlayerEntity)игрок);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди «Найди еды»: отдам, что добыл, и пойду");
                    return true;
                }
                боря.отозватьКСебе();
                боря.flip("ходить за мной", true);
                боря.шахта().позвал(боря);
                Remark.сказать(боря, боря.кровать().несёт() ? Lines.НЕСУ_А_ТЫ_ЗОВЁШЬ : Lines.ИДУ_ЗА_ТОБОЙ, null);
                break;
            }
            case "домой": {
                boolean изШахты = боря.шахта().заперта()
                        || net.donila.friend.diary.Where.вШахте(игрок.getServerWorld(), игрок.getBlockPos())
                        || net.donila.friend.home.Structures.какая(игрок.getServerWorld(), игрок.getBlockPos()) != null;
                боря.закончитьИдти();
                боря.закончитьРуду();
                боря.закончитьЛутать();
                боря.flip("ходить за мной", false);
                боря.запасБлоков().отпустил();
                if (изШахты) боря.проводиДомойИзШахты();
                else боря.домой();
                if (боря.злится()) {
                    боря.said().забыть(Lines.ДОМОЙ_ЗЛОЙ);
                    боря.ворчать(Lines.ДОМОЙ_ЗЛОЙ, Set.of(), (PlayerEntity)игрок);
                } else if (Tiredness.отдыхает(боря)) {
                    боря.ответить(Lines.ДОМОЙ_БЕЗ_СИЛ, (PlayerEntity)игрок);
                } else {
                    боря.ответить(Lines.ДОМОЙ_ИДУ, (PlayerEntity)игрок);
                }
                McFriend.LOGGER.info("Боря: колесо — «Иди домой»");
                break;
            }
            case "не_ходи": {
                боря.flip("ходить за мной", false);
                боря.запасБлоков().отпустил();
                break;
            }
            case "кровать": {
                boolean новая = !кровать.equals(боря.кровать().где());
                боря.кровать().назначить(боря, кровать);
                if (!новая) break;
                Remark.сказать(боря, Lines.НОВАЯ_КРОВАТЬ, null, Set.of("колесом"));
                break;
            }
            case "разбудить": {
                Sleep.разбудить(боря, (PlayerEntity)игрок);
                break;
            }
            case "провожу": 
            case "не_провожу": {
                боря.ответПроводить(ответ.id());
                break;
            }
            case "шахта_пошли": {
                боря.шахта().ответ(боря, true);
                break;
            }
            case "шахта_нет": {
                боря.шахта().ответ(боря, false);
                break;
            }
            case "отдай_руду": {
                РудуТебе.нажал(боря, (PlayerEntity)игрок);
                break;
            }
            case "в_шахту": {
                return Wheel.вШахтуНачать(игрок, боря);
            }
            case "рыбалка": {
                боря.flip("ходить за мной", false);
                боря.stop();
                боря.рыбачить(боря.getWorld().getTime() + 2400L);
                McFriend.LOGGER.info("Боря: колесо — «Поймай рыбы»");
                break;
            }
            case "дерево": {
                return Wheel.дроваНачать(игрок, боря, 0);
            }
            case "еды": {
                return Wheel.едыНачать(игрок, боря);
            }
            case "дрова_хватит": {
                боря.дрова().бросил = "хватит";
                break;
            }
            case "дрова_не_надо": {
                боря.дрова().бросил = "не надо";
                боря.помощьНеНадо(Chops.серия(игрок.getUuid()));
                break;
            }
            case "снаряжение_пока": {
                боря.снаряжение().покаТак(боря, (PlayerEntity)игрок);
                break;
            }
            case "еда_нет": {
                боря.голод().ответНет((PlayerEntity)игрок);
                break;
            }
            case "верстак_покажу": {
                боря.запасДерева().ответил("покажу");
                break;
            }
            case "верстак_где_хочешь": {
                боря.запасДерева().ответил("где хочешь");
                break;
            }
            case "это_тебе": {
                if (боря.плохоОтносится()) {
                    боря.ответить(Lines.ОТНОШЕНИЯ_ПЛОХО, (PlayerEntity)игрок);
                    break;
                }
                боря.броски().этоТебе((PlayerEntity)игрок, боря);
                break;
            }
            case "дрова_руками": {
                боря.дрова().ответ = "руками";
                break;
            }
            case "дрова_можно": {
                боря.дрова().ответ = "можно";
                break;
            }
            case "дрова_нельзя": {
                боря.дрова().ответ = "нельзя";
                break;
            }
            case "дрова_отдай": {
                боря.дрова().ответ = "отдай";
                break;
            }
            case "дрова_пусть": {
                боря.дрова().ответ = "пусть";
                break;
            }
            default: {
                if (ответ.id().startsWith("дерево:")) {
                    return Wheel.дроваНачать(игрок, боря, Integer.parseInt(ответ.id().substring(ДЕРЕВО.length() + 1)));
                }
                return false;
            }
        }
        McFriend.LOGGER.info("Боря: колесо — «{}»", ответ.текст());
        return true;
    }

    static {
        НА_СТЕНДЕ = System.getProperty("fabric-api.gametest") != null;
    }
}

