package net.donila.friend.task;

import java.util.List;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.build.Чертёж;
import net.donila.friend.build.WoodPalette;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Blocks;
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

/** Боря строит выбранный чертёж из реальных материалов. */
public final class Строит implements Task {
    private long идтиДо = -1L;
    private long спросилВ = -4611686018427387904L;
    private final ConstructionMaterialSearch supply = new ConstructionMaterialSearch();
    private final ConstructionSmelting smelting = new ConstructionSmelting();
    private final FarmApproach workAim = new FarmApproach(600);
    private BlockPos workCell;
    private final FarmApproach clearAim = new FarmApproach(600);
    private BlockPos clearCell;
    private final ДоСундука stockVisit = new ДоСундука();
    private final SophisticatedStock modStock = new SophisticatedStock();
    private boolean visitingStock;
    private boolean visitingModStock;
    private Item stockItem;
    private boolean stockPlain, stockTool;
    private int stockLimit=16;
    private boolean woodPrepared;
    private int woodShortage;
    private final java.util.Set<BlockPos> triedStock = new java.util.HashSet<>();
    private final java.util.Set<Item> exhaustedStock = new java.util.HashSet<>();
    private List<BlockPos> homeStores = List.of();
    private List<BlockPos> modHomeStores = List.of();
    private long refreshHomeAt = -1L;
    private long nextCraftAt;
    private int trip = -1;
    private long следующая = -1L;
    private long проверкаВ = -1L;
    private BlockPos routeTarget;
    private int pauseUntil;
    private Проект active;
    private Проект reportOrder, watchedOrder;
    private Item reportTool;
    private boolean reportLocked;
    private int reportDeadline, watchedStep=-1, stalledTicks;
    private final FarmApproach reportAim=new FarmApproach(240);
    private String phase="mcfriend.status.building";
    private Item phaseItem=Items.OAK_PLANKS;

    private void phase(String key,Item item) { phase="mcfriend.status."+key;phaseItem=item; }
    public String statusKey() { return phase; }
    public Item statusItem() { return phaseItem; }
    @Override public String doing() { return phase; }

    @Override
    public String name() {
        return "строит";
    }

    @Override
    public int rank() {
        // Выше Follow (10) и Поесть (11): иначе «иди за мной» и голод
        // перебивали заказ, и Боря начинал строить только после того, как
        // игрок подходил и бросал ему блоки. Голод ниже 2 всё равно
        // останавливает стройку через done().
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world = who.getWorld();
        Проект project = who.стройки().первый();
        return world instanceof ServerWorld server && eligible(who, server, project)
            && who.age - pauseUntil >= 0 && !who.isSleeping() && !who.вОбмороке() && !who.ordered() && !Weather.rainInArea(who)
            && Поесть.сытость(who) >= 2.0;
    }

    private static boolean eligible(BoryaEntity who, ServerWorld world, Проект project) {
        if (!BuildSkills.buildings(who) || project == null || project.хозяин() == null || !project.хозяин().equals(who.хозяин())
                || !project.inDimension(world.getRegistryKey().getValue().toString())) return false;
        var player = world.getServer().getPlayerManager().getPlayer(project.хозяин());
        return player != null && player.isAlive() && !player.isSpectator() && player.canModifyBlocks() && player.getWorld() == world;
    }

    private void pause(BoryaEntity who) {
        pauseUntil = who.age + 100;
        stopOwned(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.active = who.стройки().первый();
        if(reportOrder!=active) { reportOrder=null;reportTool=null; }
        if(watchedOrder!=active) { watchedOrder=active;watchedStep=-1;stalledTicks=0;supply.resetWood(); }
        if(reportOrder!=null)reportAim.begin(who);
        phase("building",Items.OAK_PLANKS);
        woodPrepared=false;woodShortage=Integer.MAX_VALUE;
        clearCell=null; clearAim.begin(who);
        workCell=null; workAim.begin(who); visitingStock=false; visitingModStock=false; stockItem=null; triedStock.clear(); exhaustedStock.clear();
        this.refreshHomeAt = -1L;
        this.homeStores = List.of();
        this.modHomeStores = List.of();
        this.следующая = -1L;
        who.пешком(false);who.строить(true);
        // Пока строим — не прокапываем поставленные блоки. Иначе Боря
        // прокладывал дорогу сквозь собственные брёвна и стены (issue #5).
        who.копатьЗаБлоками(true);
        this.trip = -1;
        this.идтиДо = -1L;
        this.проверкаВ = -1L;
        this.routeTarget = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.active = null;
        reportAim.stop(who);
        if(reportOrder!=who.стройки().первый()) { reportOrder=null;reportTool=null; }
        workAim.stop(who); workCell=null; who.clearOffhand(this);
        clearAim.stop(who); clearCell=null;
        if(who.getWorld() instanceof ServerWorld clearWorld) Burrow.clearDig(who,clearWorld,clearAim);
        if(visitingStock) stopStock(who);
        supply.stop(who); smelting.suspend(who);
        this.homeStores = List.of();
        this.modHomeStores = List.of();
        who.пешком(false);who.строить(false);
        who.копатьЗаБлоками(false);
        stopOwned(who);
        this.trip = -1;
        this.проверкаВ = -1L;
        this.routeTarget = null;
    }

    private void stopOwned(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip && !who.ordered() && !who.fleeing() && !who.выбирается()) who.stop();
    }

    private void releaseRoute(BoryaEntity who) {
        stopOwned(who);
        trip=-1;
        routeTarget=null;
        идтиДо=-1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        // Совсем голодный Боря бросает стройку и идёт есть; при сытости 3
        // и выше стройка важнее, как и просили в issue #5.
        return !(who.getWorld() instanceof ServerWorld world) || active != who.стройки().первый()
                || Weather.rainInArea(who) || !eligible(who, world, active) || who.age - pauseUntil < 0 || Поесть.сытость(who) < 2.0;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (Weather.rainInArea(who)) return;
        ServerWorld мир = (ServerWorld)who.getWorld();
        Проект проект = who.стройки().первый();
        if (проект != active || !eligible(who, мир, проект)) return;
        if(reportOrder==проект) { reportToOwner(who,мир,проект);return; }
        // Bound time on one blueprint cell across ordinary task interruptions.
        // Never fail a long build just because it has many successful placements.
        if(watchedStep!=проект.шаг()) { watchedStep=проект.шаг();stalledTicks=0; }
        if(++stalledTicks>3600) {
            failProject(who,мир,проект,"mcfriend.build.failure.stalled");
            return;
        }
        if (!BehaviorMining.canChange(мир, проект.место())) {
            unavailable(who, мир, проект);
            return;
        }
        if(visitingStock) { continueStock(who,мир); return; }
        if(supply.finishPendingDrops(who,мир)){phase("build_gather",проект.wood().log);return;}
        if(!проект.woodSelected()&&!selectWood(who,мир,проект))return;
        List<Чертёж.Элемент> элементы = проект.elements();
        long сейчас = мир.getTime();
        if (проект.шаг() >= элементы.size()) {
            if(!workAim.finishBlueprint(who,мир))return;
            // Перед «готово» проверяем, что стройка цела. Боря мог утоптать
            // грядку или сломать своё бревно, пока ходил вокруг: тогда шаг
            // откатывается на первый испорченный блок и он его возвращает.
            if (сейчас < this.проверкаВ) {
                return;
            }
            this.проверкаВ = сейчас + 20L;
            verifyCompletion(who, мир, проект);
            return;
        }
        // IV procurement first prepares the whole remaining wood budget, not one block.
        if(!woodPrepared && BuildSkills.procurement(who)) {
            if(!workAim.finishBlueprint(who,мир))return;
            if(!woodReady(who,мир,проект)) {who.clearOffhand(this);return;}
            woodPrepared=true;stalledTicks=0;
        }
        Чертёж.Элемент э = элементы.get(проект.шаг());
        BlockPos где = проект.место().add(э.смещение());
        if (!permissionForElement(мир, проект, где, э)) { unavailable(who, мир, проект); return; }
        if (matchesAt(мир, где, э.состояние())) {
            проект.шаг(проект.шаг() + 1);
            return;
        }
        boolean farmland=э.состояние().isOf(Blocks.FARMLAND);
        boolean soilReady=farmland && GardenRepair.needsTilling(мир.getBlockState(где).getBlock());
        boolean fenceRepair=э.состояние().getBlock() instanceof net.minecraft.block.FenceBlock
                && мир.getBlockState(где).isOf(э.состояние().getBlock());
        if (!soilReady && !prepareSite(who,мир,проект,где,э)) return;
        if(farmland&&!workAim.finishBlueprint(who,мир))return;
        if(farmland && !hoeReady(who,мир,проект)) { who.clearOffhand(this); return; }
        // Fetch materials before walking to the target, so two routes do not compete.
        if (!soilReady && !fenceRepair && э.ресурс() != null && !materialReady(who, мир, проект, э.ресурс())) {
            who.clearOffhand(this);
            return;
        }
        phase("building",э.ресурс()==null?Items.OAK_PLANKS:э.ресурс());
        if (soilReady) {
            phase("build_tilling",Items.WOODEN_HOE);
            var hoe=ConstructionToolRules.hoe(who);
            if(hoe==null)return;
            if(hoe.hand()==Hand.OFF_HAND)who.showOffhand(this,hoe.stack());
            else who.clearOffhand(this);
        } else if (э.ресурс()!=null && !fenceRepair) who.showOffhand(this,new ItemStack(э.ресурс()));
        // Local building approaches may use only an explicitly planned temporary pillar.
        who.пешком(true);who.строить(false);who.копатьЗаБлоками(false);
        if (!hasPlacementSupport(мир,где,э)) {
            if(!workAim.finishBlueprint(who,мир))return;
            if (!проект.retryRoute()) failProject(who,мир,проект,"mcfriend.build.failure.placement");
            else pause(who);
            return;
        }
        if (!где.equals(workCell)) { workCell=где.toImmutable(); workAim.begin(who); }
        if (workAim.expired(who)) { if(!workAim.finishBlueprint(who,мир))return; if (!проект.retryRoute()) failProject(who,мир,проект,"mcfriend.build.failure.approach"); else pause(who); return; }
        boolean door = э.состояние().getBlock() instanceof DoorBlock;
        if (soilReady) {
            if(!workAim.readyOutside(who,мир,GardenRepair.tillPoint(где),где,new net.minecraft.util.math.Box(где),
                    BuildSkills.placementTicks(who)))return;
        } else if (!workAim.readyBlueprintPlacement(who,мир,где,э,проект,BuildSkills.placementTicks(who))) return;
        if (!who.isOnGround() || occupied(мир,где,door)) {
            if (workAim.expired(who)) pause(who);
            return;
        }
        if (сейчас < this.следующая) return;
        this.следующая = сейчас + BuildSkills.placementTicks(who);
        if(farmland && soilReady) {
            var hoe=ConstructionToolRules.hoe(who);
            if(hoe==null)return;
            if(!tillBlueprint(who,мир,где)) {
                if (!проект.retryRoute()) failProject(who,мир,проект,"mcfriend.build.failure.placement");
                else pause(who);
                return;
            }
            who.swingHand(hoe.hand());
            мир.playSound(null,где,SoundEvents.ITEM_HOE_TILL,SoundCategory.BLOCKS,1,1);
            Placed.of(мир).отметить(где);
            проект.шаг(проект.шаг()+1);
            return;
        }
        // Soil preparation is a separate paid placement; the order stays on this
        // cell until a later physical hoe action succeeds.
        var placement=farmland?new Чертёж.Элемент(э.x(),э.y(),э.z(),Blocks.DIRT.getDefaultState(),Items.DIRT):э;
        if (!placeElement(мир, где, placement, who.bag())) {
            if(!workAim.finishBlueprint(who,мир))return;
            if (!проект.retryRoute()) failProject(who, мир, проект, "mcfriend.build.failure.placement");
            else pause(who);
            return;
        }
        who.swingHand(Hand.OFF_HAND);
        var sound=placement.состояние().getSoundGroup();
        мир.playSound(null, где, sound.getPlaceSound(), SoundCategory.BLOCKS, sound.getVolume()*0.7f, sound.getPitch());
        Placed.of(мир).отметить(где);
        if (э.состояние().getBlock() instanceof DoorBlock) {
            Placed.of(мир).отметить(э.состояние().get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? где.up() : где.down());
        }
        if(!farmland) проект.шаг(проект.шаг() + 1);
        else { workAim.stop(who); workCell=null; }
    }

    /** Work only at blueprint cells; never tunnel through surrounding terrain. */
    static boolean siteObstruction(ServerWorld world, BlockPos pos, BlockState expected) {
        if (!BehaviorMining.canChange(world,pos) || Placed.of(world).есть(pos)) return false;
        BlockState actual = world.getBlockState(pos);
        return !matches(actual,expected)
                && !(expected.isOf(Blocks.FARMLAND) && GardenRepair.needsTilling(actual.getBlock()))
                && СтройкаКоманда.расчистка(actual);
    }

    private boolean prepareSite(BoryaEntity who, ServerWorld world, Проект project, BlockPos pos, Чертёж.Элемент element) {
        BlockPos target = siteObstruction(world,pos,element.состояние()) ? pos : null;
        if (element.состояние().getBlock() instanceof DoorBlock
                && element.состояние().get(DoorBlock.HALF)==DoubleBlockHalf.LOWER
                && siteObstruction(world,pos.up(),element.состояние().with(DoorBlock.HALF,DoubleBlockHalf.UPPER)))
            target=pos.up();
        if (target==null) {
            // Clear surrounding blueprint cells above the foundation first when they
            // could block the approach. Do not remove supporting ground outside it.
            double nearest=Double.MAX_VALUE;
            for (Чертёж.Элемент next : project.elements()) {
                if (next.y()<=0) continue;
                BlockPos candidate=project.место().add(next.смещение());
                if (candidate.getSquaredDistance(pos)>4 || !siteObstruction(world,candidate,next.состояние())) continue;
                double distance=candidate.equals(clearCell) ? -1 : Vec3d.ofCenter(candidate).squaredDistanceTo(who.getPos());
                if (distance<nearest) { nearest=distance; target=candidate; }
            }
        }
        if (target==null) {
            if(clearCell!=null) {
                Burrow.clearDig(who,world,clearAim); clearAim.stop(who); clearCell=null;
                workCell=null;
            }
            return true;
        }
        if (!workAim.finishBlueprint(who,world)) return false;
        if (!target.equals(clearCell)) {
            workAim.stop(who); workCell=null; releaseRoute(who);
            Burrow.clearDig(who,world,clearAim); clearAim.begin(who); clearCell=target.toImmutable();
        }
        who.clearOffhand(this);
        who.пешком(true); who.строить(false); who.копатьЗаБлоками(false);
        phase("build_clear",Items.WOODEN_SHOVEL);
        var access=net.donila.friend.net.WorldAccess.Action.BREAK;
        if (!net.donila.friend.net.WorldAccess.explicit(world,project.хозяин(),target,access)
                || !net.donila.friend.net.WorldAccess.autonomous(who,world,target,access)) {
            unavailable(who,world,project); return false;
        }
        var avoid=new net.minecraft.util.math.Box(target).stretch(0,1,0);
        if (clearAim.expired(who)) {
            Burrow.clearDig(who,world,clearAim); clearAim.stop(who); clearCell=null;
            if(!project.retryRoute()) failProject(who,world,project,"mcfriend.build.failure.approach");
            else pause(who);
            return false;
        }
        if (!clearAim.readyOutside(who,world,Vec3d.ofCenter(target),target,avoid)) return false;
        // Never pull a block out from under another player/entity, or trigger a
        // falling block directly above an occupied work spot.
        if (!world.getOtherEntities(who,avoid,e -> e instanceof net.minecraft.entity.LivingEntity && e.isAlive()).isEmpty()
                || world.getBlockState(target.up()).getBlock() instanceof net.minecraft.block.FallingBlock
                || world.getBlockState(target.up()).hasBlockEntity()
                || Placed.of(world).есть(target.up())
                || world.getBlockState(target.up()).getBlock() instanceof net.minecraft.block.CropBlock) return false;
        var before=world.getBlockState(target);
        if (!СтройкаКоманда.расчистка(before) || Placed.of(world).есть(target)) return false;
        if (Burrow.выкопать(who,world,target,clearAim,true)) {
            var tool=who.getMainHandStack();
            if(tool.isDamageable() && before.getHardness(world,target)>0)
                tool.damage(tool.getItem() instanceof net.minecraft.item.SwordItem ? 2 : 1,
                        who,net.minecraft.entity.EquipmentSlot.MAINHAND);
            clearAim.stop(who); clearCell=null; stalledTicks=0;
            net.donila.friend.McFriend.LOGGER.info("Боря: стройка — расчистил площадку в {}",target.toShortString());
        }
        return false;
    }

    private boolean selectWood(BoryaEntity who,ServerWorld world,Проект project) {
        // Existing legacy partial orders already have an oak palette.
        WoodPalette choice=project.шаг()>0?WoodPalette.OAK:WoodPalette.best(who.bag());
        if(choice==null) {
            if(takeStock(who,world,Items.AIR,false))return false;
            if(BuildSkills.procurement(who)) {
                phase("build_search",Items.OAK_LOG);
                choice=supply.chooseWood(who,world,project);
                if(choice==null&&!supply.woodSearchDone())return false;
            }
        }
        if(choice==null) {
            if(world.getTime()-спросилВ>600) {
                спросилВ=world.getTime();
                var owner=world.getServer().getPlayerManager().getPlayer(project.хозяин());
                if(owner!=null)owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.build.wood_needed"),false);
            }
            supply.resetWood();exhaustedStock.clear();pause(who);pauseUntil=who.age+600;return false;
        }
        project.selectWood(choice);
        exhaustedStock.clear();stockItem=null;
        net.donila.friend.McFriend.LOGGER.info("Боря: стройка {} — порода {}",project.вид(),choice);
        var owner=world.getServer().getPlayerManager().getPlayer(project.хозяин());
        if(owner!=null)owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.build.wood_selected",choice.planks.getName()),false);
        return true;
    }

    /** Collect the raw wood for all unfinished wooden parts before starting placement.
     * Ready components and planks from the bag/home reduce the log requirement. */
    boolean woodReady(BoryaEntity who,ServerWorld world,Проект project) {
        var remaining=new java.util.LinkedHashMap<Item,Integer>();
        var wood=project.wood();
        for(var element:project.elements()) {
            Item item=element.ресурс();
            if(item==null || !(WoodPalette.forItem(item)==wood||item==Items.CHEST||item==Items.BARREL))continue;
            BlockPos pos=project.место().add(element.смещение());
            if(matchesAt(world,pos,element.состояние()))continue;
            // A correctly placed lower door half can be repaired without another door;
            // likewise vanilla fence connections can be repaired without another post.
            if(BehaviorMining.canChange(world,pos) && (element.состояние().getBlock() instanceof DoorBlock
                    ||element.состояние().getBlock() instanceof net.minecraft.block.FenceBlock)
                    && matches(world.getBlockState(pos),element.состояние()))continue;
            remaining.merge(item,1,Integer::sum);
        }
        var budget=ConstructionRecipes.woodBudget(who.bag(),wood,remaining);
        int target=budget.getOrDefault(wood.log,0);
        int shortage=Math.max(0,target-ConstructionRecipes.count(who.bag(),wood.log));
        if(shortage<woodShortage) {woodShortage=shortage;stalledTicks=0;}
        if(supply.finishPendingDrops(who,world))return false;
        if(finishStartedWood(who,world,project))return false;
        if(shortage==0) {if(!supply.finishWood(who,world))return false;supply.stop(who);exhaustedStock.clear();stockItem=null;return true;}
        // Do not hand movement to a chest/crafting route while the wood worker
        // is on a temporary column. Finish or safely descend first.
        if(supply.hasTreePillar()) {
            supply.tick(who,world,project,wood.log);
            return false;
        }
        // Prefer useful ready-made components over converting more trees to wood.
        for(var need:budget.entrySet()) {
            if(need.getKey()==wood.log)continue;
            int missing=need.getValue()-ConstructionRecipes.count(who.bag(),need.getKey());
            if(missing>0 && takeStock(who,world,need.getKey(),true,false,missing))return false;
        }
        materialReady(who,world,project,wood.log,false,target);
        // Recalculate the budget after any physical transfer or tool craft.
        return false;
    }

    static boolean tillBlueprint(BoryaEntity who,ServerWorld world,BlockPos pos) {
        var hoe=ConstructionToolRules.hoe(who);
        if(hoe==null || !BoryaAccess.canPlace(world,who.хозяин(),pos))return false;
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try {
            if(!GardenRepair.till(who,world,pos,hoe.stack()))return false;
            who.bag().markDirty();
            return true;
        } finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    private boolean hoeReady(BoryaEntity who,ServerWorld world,Проект project) {
        if(ConstructionToolRules.hoe(who)!=null)return true;
        if(!ConstructionToolRules.allows(who,Items.WOODEN_HOE)) {
            missingTool(who,world,project,Items.WOODEN_HOE,true);
            return false;
        }
        if(takeToolStock(who,world,Items.WOODEN_HOE))return false;
        // A normal gear-crafting skill may make a hoe even without IV supplies.
        // IV allows gathering for the tool but cannot unlock its material tier.
        return materialReady(who,world,project,Items.WOODEN_HOE,true);
    }

    /** A terminal tool blocker is reported once. Approach the owner if reachable;
     * a failed route must not trap the order in yet another infinite wait. */
    void missingTool(BoryaEntity who,ServerWorld world,Проект project,Item tool,boolean locked) {
        if(who.стройки().первый()!=project)return;
        if(reportOrder!=project) {
            if(visitingStock) stopStock(who);
            supply.stop(who);smelting.suspend(who);workAim.stop(who);workCell=null;
            releaseRoute(who);who.clearOffhand(this);
            reportOrder=project;reportTool=tool;reportLocked=locked;
            reportAim.begin(who);reportDeadline=who.age+240;
            net.donila.friend.McFriend.LOGGER.info("Боря: стройка {} — не хватает инструмента {} (навык закрыт: {})",
                    project.вид(),net.minecraft.registry.Registries.ITEM.getId(tool),locked);
        }
        reportToOwner(who,world,project);
    }

    private void reportToOwner(BoryaEntity who,ServerWorld world,Проект project) {
        phase("build_reporting",reportTool);
        var owner=world.getServer().getPlayerManager().getPlayer(project.хозяин());
        boolean near=owner!=null && owner.getWorld()==world && who.squaredDistanceTo(owner)<=9 && who.canSee(owner);
        if(!near && owner!=null && owner.getWorld()==world && who.age-reportDeadline<0 && !reportAim.expired(who)) {
            reportAim.ready(who,world,owner.getBoundingBox().getCenter(),null,null,null);
            return;
        }
        reportAim.stop(who);
        if(near) {
            Gaze.глазами(who,owner.getEyePos());
            String toolName;
            try(var scope=net.donila.friend.talk.Язык.scope(who)) {
                toolName=net.donila.friend.talk.Язык.ui("mcfriend.build.tool."+net.minecraft.registry.Registries.ITEM.getId(reportTool).getPath());
            }
            Remark.сказать(who,net.donila.friend.McFriend.id("build_tool_missing"),null,
                    java.util.Set.of(),java.util.Set.of(),java.util.Map.of("tool",toolName));
        }
        if(owner!=null)owner.sendMessage(net.minecraft.text.Text.translatable(
                reportLocked?"mcfriend.build.failure.tool_skill":"mcfriend.build.failure.tool",
                new ItemStack(reportTool).getName()),false);
        who.стройки().убрать(project);
        who.clearOffhand(this);who.строить(false);who.копатьЗаБлоками(false);
        reportOrder=null;reportTool=null;
    }

    private static boolean permissionForElement(ServerWorld world, Проект project, BlockPos pos, Чертёж.Элемент element) {
        if (!BoryaAccess.canPlace(world, project.хозяин(), pos)) return false;
        BlockState state = element.состояние();
        return !(state.getBlock() instanceof DoorBlock) || BoryaAccess.canPlace(world, project.хозяин(),
                state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down());
    }

    private static boolean matches(BlockState actual, BlockState expected) {
        if (actual.getBlock() != expected.getBlock()) return false;
        if (expected.getBlock() instanceof DoorBlock) {
            return actual.get(DoorBlock.HALF) == expected.get(DoorBlock.HALF)
                    && actual.get(DoorBlock.FACING) == expected.get(DoorBlock.FACING);
        }
        if (expected.getBlock() instanceof net.minecraft.block.WallTorchBlock) {
            return actual.get(net.minecraft.block.WallTorchBlock.FACING) == expected.get(net.minecraft.block.WallTorchBlock.FACING);
        }
        return !expected.isOf(Blocks.WATER) || actual.getFluidState().isStill();
    }

    private static boolean matchesAt(ServerWorld world, BlockPos pos, BlockState expected) {
        if (!BehaviorMining.canChange(world, pos) || !matches(world.getBlockState(pos), expected)) return false;
        if(expected.getBlock() instanceof net.minecraft.block.FenceBlock) {
            BlockState actual=world.getBlockState(pos);
            return actual.equals(connectedFence(world,pos,actual));
        }
        if (!(expected.getBlock() instanceof DoorBlock)) return true;
        boolean lower = expected.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        BlockPos other = lower ? pos.up() : pos.down();
        return BehaviorMining.canChange(world, other) && matches(world.getBlockState(other),
                expected.with(DoorBlock.HALF, lower ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER));
    }

    private void unavailable(BoryaEntity who, ServerWorld world, Проект project) {
        if (!project.retryUnavailable()) failProject(who, world, project, "mcfriend.build.failure.unavailable");
        else pause(who);
    }

    private void failProject(BoryaEntity who, ServerWorld world, Проект project, String message) {
        stopOwned(who);
        who.стройки().убрать(project);
        workAim.stop(who);
        who.clearOffhand(this);
        var player = world.getServer().getPlayerManager().getPlayer(project.хозяин());
        if (player != null) player.sendMessage(net.minecraft.text.Text.translatable(message), false);
    }

    private boolean approach(BoryaEntity who, ServerWorld world, Проект project, BlockPos target, double reachSquared) {
        if (who.squaredDistanceTo(Vec3d.ofCenter(target)) <= reachSquared) {
            stopOwned(who);
            trip = -1;
            routeTarget = null;
            return true;
        }
        long now = world.getTime();
        if (!target.equals(routeTarget)) {
            stopOwned(who);
            routeTarget = target.toImmutable();
            trip = -1;
            идтиДо = -1;
        }
        if (trip >= 0 && who.trip() == trip && now < идтиДо) return false;
        if (trip < 0 && now < идтиДо) return false;
        if (trip >= 0 && !project.retryRoute()) {
            failProject(who, world, project, "mcfriend.build.failure.route");
            return false;
        }
        stopOwned(who);
        boolean accepted = who.WalkTo(target);
        trip = accepted ? who.trip() : -1;
        идтиДо = now + (accepted ? 600L : 20L);
        if (!accepted && !project.retryRoute()) {
            failProject(who, world, project, "mcfriend.build.failure.route");
        }
        return false;
    }

    boolean materialReady(BoryaEntity who, ServerWorld world, Проект project, Item item) {
        return materialReady(who,world,project,item,false);
    }

    private boolean materialReady(BoryaEntity who, ServerWorld world, Проект project, Item item,boolean gear) {
        return materialReady(who,world,project,item,gear,0);
    }

    private boolean materialAvailable(BoryaEntity who,Item item,int required) {
        return required==0?materialSlot(who.bag(),item)>=0:ConstructionRecipes.count(who.bag(),item)>=required;
    }

    private boolean finishStartedWood(BoryaEntity who,ServerWorld world,Проект project) {
        if(!supply.finishStartedWood(who,world,project))return false;
        phase("build_gather",project.wood().log);
        return true;
    }

    private boolean materialReady(BoryaEntity who, ServerWorld world, Проект project, Item item,boolean gear,int requiredCount) {
        if (visitingStock) { continueStock(who,world); return false; }
        if(supply.finishPendingDrops(who,world))return false;
        if(finishStartedWood(who,world,project))return false;
        if (smelting.active() && smelting.resume(who,world,project)) {phase("build_smelting",Items.FURNACE);return false;}
        if (materialAvailable(who,item,requiredCount)) { if(!supply.finishWood(who,world))return false; supply.stop(who); smelting.suspend(who); exhaustedStock.clear(); stockItem=null; return true; }
        if(!workAim.finishBlueprint(who,world))return false;
        who.пешком(false);who.строить(true);who.копатьЗаБлоками(true);
        // A supply trip must not inherit the placement route or its deadline.
        if (workCell!=null) { workAim.stop(who); workCell=null; }
        if (ConstructionToolRules.equipment(item)?takeToolStock(who,world,item):requiredCount>0
                ?takeStock(who,world,item,true,false,Math.max(1,requiredCount-ConstructionRecipes.count(who.bag(),item)))
                :takeStock(who,world,item,false)) return false;
        Item missing=item;
        Item equipment=ConstructionToolRules.equipment(item)?item:null;
        phase("build_search",item);
        int amount=1;
        if (BuildSkills.procurement(who) || gear && ConstructionToolRules.gearCraft(who)) {
            List<ConstructionRecipes.Need> needs=ConstructionRecipes.needs(who,world,item,Math.max(1,requiredCount),project.wood());
            for (int i=1;i<needs.size();i++) {
                Item ingredient=needs.get(i).item();
                if(ConstructionToolRules.equipment(ingredient)) {
                    if(BuildSkills.procurement(who)||equipment==null)equipment=ingredient;
                    if(takeToolStock(who,world,ingredient))return false;
                } else if (takeStock(who,world,ingredient,true)) return false;
                if (ingredient==Items.RAW_IRON && (takeStock(who,world,Items.IRON_ORE,true)
                        ||takeStock(who,world,Items.DEEPSLATE_IRON_ORE,true))) return false;
                if (ingredient==Items.SAND && takeStock(who,world,Items.RED_SAND,true)) return false;
                if (ingredient==Items.CORNFLOWER && takeStock(who,world,Items.LAPIS_LAZULI,true)) return false;
            }
            var need=needs.get(needs.size()-1);
            missing=need.item();
            amount=Math.max(1,need.count()-ConstructionRecipes.count(who.bag(),missing));
            if (world.getTime()<nextCraftAt) return false;
            releaseRoute(who);
            Item required=ConstructionToolRules.missingForRaw(who,missing);
            if(required!=null && BuildSkills.procurement(who)) {
                if(takeToolStock(who,world,required))return false;
                missingTool(who,world,project,required,!ConstructionToolRules.allows(who,required));
                return false;
            }
            if (ConstructionRecipes.craft(who,world,missing,gear,project.wood())) {
                nextCraftAt=world.getTime()+8;
                phase("build_crafting",missing);
                supply.stop(who);
                return materialAvailable(who,item,requiredCount);
            }
            if (BuildSkills.procurement(who) && ConstructionSmelting.input(who,missing)!=null) {
                supply.stop(who);
                if (smelting.tick(who,world,project,missing)) {phase("build_smelting",Items.FURNACE);return false;}
            }
            if (supply.tick(who,world,project,missing)==ConstructionMaterialSearch.Result.WORKING) {
                phase(supply.hasTarget()?"build_gather":"build_search",missing);
                return false;
            }
        } else supply.stop(who);
        // Tool acquisition failed (including its recipe dependencies). Ask for
        // the usable tool rather than restarting the same impossible chain.
        if(equipment!=null && !ConstructionToolRules.hasEquipment(who,equipment)) {
            missingTool(who,world,project,equipment,!ConstructionToolRules.allows(who,equipment));
            return false;
        }
        if (world.getTime() - спросилВ > 600L) {
            спросилВ = world.getTime();
            Remark.сказать(who, Lines.СТРОЙ_ДАЙ, null);
            var owner = world.getServer().getPlayerManager().getPlayer(project.хозяин());
            if (missing==item && requiredCount>0) amount=Math.max(1,requiredCount-ConstructionRecipes.count(who.bag(),item));
            else if (missing==item) {
                int remaining=0;
                for(var element:project.elements()) {
                    if(element.ресурс()==item && !matchesAt(world,project.место().add(element.смещение()),element.состояние())) remaining++;
                }
                amount=Math.max(1,remaining-net.donila.friend.box.Box.count(who.bag(),stack->stack.isOf(item)));
            }
            if (owner != null) owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.build.missing_material",new ItemStack(missing).getName(),amount), false);
        }
        // Ordinary materials can still be supplied by the owner; do not
        // re-scan the world every five seconds while waiting for them.
        pause(who);
        pauseUntil=who.age+600;
        return false;
    }

    /** True means a stock operation owns this tick (including a retry or a route). */
    private boolean takeToolStock(BoryaEntity who,ServerWorld world,Item tool) {
        if(!ConstructionToolRules.allows(who,tool))return false;
        return takeStock(who,world,tool,false,true);
    }
    private boolean takeStock(BoryaEntity who, ServerWorld world, Item item, boolean plain) {
        return takeStock(who,world,item,plain,false);
    }
    private boolean takeStock(BoryaEntity who, ServerWorld world, Item item, boolean plain,boolean tool) {
        return takeStock(who,world,item,plain,tool,tool?1:16);
    }
    private boolean takeStock(BoryaEntity who, ServerWorld world, Item item, boolean plain,boolean tool,int limit) {
        if (visitingStock) { continueStock(who,world); return true; }
        if(exhaustedStock.contains(item)) return false;
        if(stockItem!=item || stockPlain!=plain || stockTool!=tool) { stockItem=item; stockPlain=plain;stockTool=tool;triedStock.clear(); }
        stockLimit=Math.max(1,limit);
        java.util.function.Predicate<ItemStack> wanted = stack -> item==Items.AIR?WoodPalette.material(stack)
                :tool?ConstructionToolRules.satisfies(who,stack,item)
                :plain?ConstructionRecipes.plain(stack,item):stack.isOf(item);
        if (world.getTime()>=refreshHomeAt) {
            homeStores=ДеревянныеВещи.сундукиДома(who,world);
            modHomeStores=SophisticatedStock.nearHome(who,world);
            refreshHomeAt=world.getTime()+40;
        }
        // Prefer remembered supplies, then physically revisit previously empty
        // home containers too: the player may have just restocked them.
        var candidates=new java.util.LinkedHashSet<>(ChestKnowledge.candidates(who,world,homeStores,wanted));
        candidates.addAll(homeStores);
        for (BlockPos home:candidates) {
            if (triedStock.contains(home) || net.donila.friend.box.Box.autonomousAt(who,world,home)==null) continue;
            triedStock.add(home); workAim.stop(who); supply.stop(who); smelting.suspend(who); releaseRoute(who);
            stockVisit.начать(who,home); visitingStock=true;phase("build_stock",Items.CHEST);return true;
        }
        for (BlockPos home:modHomeStores) {
            if (triedStock.contains(home)) continue;
            triedStock.add(home);
            workAim.stop(who); supply.stop(who); smelting.suspend(who); releaseRoute(who);
            if (!modStock.begin(who,world,home)) continue;
            visitingModStock=true; visitingStock=true; phase("build_stock",Items.CHEST); return true;
        }
        exhaustedStock.add(item);
        return false;
    }

    private void continueStock(BoryaEntity who,ServerWorld world) {
        if (visitingModStock) {
            if (modStock.tick(who,world,stack -> stockItem==Items.AIR?WoodPalette.material(stack)
                    :stockTool?ConstructionToolRules.satisfies(who,stack,stockItem)
                    :stockPlain?ConstructionRecipes.plain(stack,stockItem):stack.isOf(stockItem),
                    stockLimit,stockItem==Items.AIR)) stopStock(who);
            return;
        }
        var result=stockVisit.тик(world,who,inv->{
            if(stockItem==Items.AIR) {
                var wood=WoodPalette.best(inv);
                if(wood!=null)net.donila.friend.box.Box.move(inv,who.bag(),
                    stack->WoodPalette.material(stack)&&WoodPalette.forItem(stack.getItem())==wood,16);
                return;
            }
            net.donila.friend.box.Box.move(inv,who.bag(),
                stack->stockTool?ConstructionToolRules.satisfies(who,stack,stockItem)
                    :stockPlain?ConstructionRecipes.plain(stack,stockItem):stack.isOf(stockItem),stockLimit);
        });
        if(result==ДоСундука.Итог.ИДЁТ) return;
        stopStock(who);
    }

    private void stopStock(BoryaEntity who) {
        if (visitingModStock) modStock.stop(who);
        else {
            stockVisit.стоп(who);
            if (who.getWorld() instanceof ServerWorld world) stockVisit.закрыть(world);
        }
        visitingModStock=false; visitingStock=false;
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

    private static boolean replaceable(ServerWorld world, BlockPos pos, BlockState before, boolean floor) {
        return !before.hasBlockEntity() && (!Placed.of(world).есть(pos) || before.isAir())
                && (before.isReplaceable() || floor && СтройкаКоманда.природное(before));
    }

    private static void restoreMaterial(ServerWorld world, BlockPos pos, Inventory source, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack left = net.donila.friend.box.Box.insert(source, stack);
        if (!left.isEmpty() && !net.donila.friend.drop.DeathReturns.spawn(world, pos, left, null))
            net.donila.friend.drop.DeathReturns.of(world).retain(pos, left, null);
    }

    private static boolean occupied(ServerWorld world, BlockPos pos, boolean door) {
        var box=new net.minecraft.util.math.Box(pos);
        if (door) box=box.stretch(0,1,0);
        return !world.getOtherEntities(null,box,e -> e.isAlive() && e instanceof net.minecraft.entity.LivingEntity).isEmpty();
    }

    /** Vanilla permits floating full blocks in setBlockState; actual building
     * needs an existing adjacent support, with floor blocks supported below. */
    static boolean hasPlacementSupport(ServerWorld world,BlockPos pos,Чертёж.Элемент e) {
        if (!BehaviorMining.canChange(world,pos)) return false;
        if (e.y()==0) {
            var below=pos.down();
            return BehaviorMining.canChange(world,below)
                    && world.getBlockState(below).isSideSolidFullSquare(world,below,net.minecraft.util.math.Direction.UP);
        }
        for (var dir:net.minecraft.util.math.Direction.values()) {
            if (dir==net.minecraft.util.math.Direction.UP) continue;
            var adjacent=pos.offset(dir);
            if (BehaviorMining.canChange(world,adjacent)
                    && !world.getBlockState(adjacent).getCollisionShape(world,adjacent).isEmpty()) return true;
        }
        return false;
    }

    /** Ask vanilla for the exact horizontal connections (including gate axis). */
    static BlockState connectedFence(ServerWorld world,BlockPos pos,BlockState state) {
        if(!(state.getBlock() instanceof net.minecraft.block.FenceBlock))return state;
        for(var direction:net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            var neighbor=pos.offset(direction);
            if(BehaviorMining.canChange(world,neighbor))
                state=state.getStateForNeighborUpdate(direction,world.getBlockState(neighbor),world,pos,neighbor);
        }
        return state;
    }

    /** Called only after the explicit order's permission and reach checks. */
    static boolean placeElement(ServerWorld world, BlockPos pos, Чертёж.Элемент element, Inventory source) {
        if (!BehaviorMining.canChange(world, pos)) return false;
        BlockState before = world.getBlockState(pos);
        BlockState expected = element.состояние();
        if (matchesAt(world, pos, expected)) return true;
        if(expected.isOf(Blocks.FARMLAND))return false; // only the real hoe transaction may create farmland
        if(expected.getBlock() instanceof net.minecraft.block.FenceBlock) {
            if(before.isOf(expected.getBlock())) {
                // Repair a legacy isolated post in an active order without spending another fence.
                var fixed=connectedFence(world,pos,before);
                return !fixed.equals(before)&&world.setBlockState(pos,fixed,3)&&matchesAt(world,pos,expected);
            }
            expected=connectedFence(world,pos,expected);
        }
        boolean door = expected.getBlock() instanceof DoorBlock;
        if (door && expected.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) return false;
        boolean lowerAlready = door && matches(before, expected);
        if (!lowerAlready && !replaceable(world, pos, before, element.y() == 0)) return false;
        if (!hasPlacementSupport(world,pos,element) || !expected.canPlaceAt(world, pos)) return false;
        BlockPos upper = pos.up();
        BlockState upperBefore = null;
        BlockState upperExpected = null;
        if (door) {
            if (!BehaviorMining.canChange(world, upper)) return false;
            upperBefore = world.getBlockState(upper);
            upperExpected = expected.with(DoorBlock.HALF, DoubleBlockHalf.UPPER);
            if (!matches(upperBefore, upperExpected) && !replaceable(world, upper, upperBefore, false)) return false;
        }
        int slot = lowerAlready ? -1 : materialSlot(source, element.ресурс());
        if (!lowerAlready && element.ресурс() != null && slot < 0) return false;
        ItemStack reserved = ItemStack.EMPTY;
        if (slot >= 0) {
            ItemStack exact = source.getStack(slot).copyWithCount(1);
            reserved = source.removeStack(slot, 1);
            if (reserved.getCount() != 1 || !ItemStack.areItemsAndComponentsEqual(reserved, exact)) {
                restoreMaterial(world, pos, source, reserved);
                return false;
            }
            source.markDirty();
        }
        boolean success = false;
        try {
            if (door) {
                // Place both halves without intermediate neighbor-state updates.
                if (!lowerAlready && !world.setBlockState(pos, expected, 18)) return false;
                if (!matches(world.getBlockState(upper), upperExpected)
                        && !world.setBlockState(upper, upperExpected, 18)) return false;
                world.updateNeighbors(pos, expected.getBlock());
                world.updateNeighbors(upper, expected.getBlock());
            } else if (!world.setBlockState(pos, expected, 3)) {
                return false;
            }
            success = matchesAt(world, pos, expected);
            if (success && element.ресурс() == Items.WATER_BUCKET) restoreMaterial(world, pos, source, new ItemStack(Items.BUCKET));
            return success;
        } finally {
            if (!success) {
                // Roll back only our own changed states, never an unrelated replacement.
                if (door && !upperBefore.equals(world.getBlockState(upper))
                        && matches(world.getBlockState(upper), upperExpected)) world.setBlockState(upper, upperBefore, 18);
                if (!before.equals(world.getBlockState(pos)) && matches(world.getBlockState(pos), expected)) {
                    world.setBlockState(pos, before, door ? 18 : 3);
                }
                restoreMaterial(world, pos, source, reserved);
            }
        }
    }

    /** First missing or unverifiable block; unloaded is not completed. */
    static int первыйСломанный(ServerWorld мир, Проект проект, List<Чертёж.Элемент> элементы) {
        for (int i = 0; i < элементы.size(); ++i) {
            Чертёж.Элемент э = элементы.get(i);
            BlockPos где = проект.место().add(э.смещение());
            if (!matchesAt(мир, где, э.состояние())) {
                return i;
            }
        }
        return -1;
    }

    /** Shared final acceptance path: only a complete, queued project can earn the reward.
     * Failure removes the order without marking it as complete. */
    void verifyCompletion(BoryaEntity who, ServerWorld world, Проект project) {
        if (!BuildSkills.buildings(who) || who.getWorld() != world || project == null || project.готов()
                || who.стройки().первый() != project || !java.util.Objects.equals(who.хозяин(), project.хозяин())
                || !project.inDimension(world.getRegistryKey().getValue().toString())) return;
        List<Чертёж.Элемент> elements = project.elements();
        if (project.шаг() < elements.size()) return;
        int broken = первыйСломанный(world, project, elements);
        if (broken < 0) {
            готово(who, world, project);
        } else if (!BehaviorMining.canChange(world, project.место().add(elements.get(broken).смещение()))) {
            unavailable(who, world, project);
        } else if (project.tryRepair()) {
            project.шаг(broken);
            woodPrepared=false;woodShortage=Integer.MAX_VALUE;
        } else {
            failProject(who, world, project, "mcfriend.build.failure.repair");
        }
    }

    private void готово(BoryaEntity who, ServerWorld мир, Проект проект) {
        проект.готов(true);
        if (проект.вид() == Чертёж.Вид.ТОРГ && BuildSkills.trader(who)) {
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
        this.routeTarget = null;
    }

}
