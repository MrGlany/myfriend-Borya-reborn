package net.donila.friend.task;

import java.util.Comparator;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Per-companion observations, using existing perception, cooldown, voice and face systems. */
public final class NetherRemarks {
    private static final Set<String> MOBS=Set.of("piglin","piglin_brute","zombified_piglin","hoglin","zoglin","strider","blaze","ghast","magma_cube","wither_skeleton","skeleton","enderman","wither");
    private int arrival=-1, next;
    public void arrived(BoryaEntity who) {
        arrival=who.age+40; next=who.age+40;
        who.said().забыть(McFriend.id(who.netherExpedition()?"nether_enter":"nether_return"));
    }
    public static boolean enemy(BoryaEntity who, MobEntity mob, Object task) {
        if (!who.netherExpedition() || mob==null || !mob.isAlive() || !Sights.видитЧасть(who,mob)) return false;
        var id=Registries.ENTITY_TYPE.getId(mob.getType());
        if (!id.getNamespace().equals("minecraft") || !MOBS.contains(id.getPath())) return false;
        long now=who.getWorld().getTime();
        if (who.bubble().говорит() || who.said().паузаБоя(now)) return false;
        if (Threat.угроза(mob)) {
            id=switch(id.getPath()) {
                case "piglin" -> McFriend.id("nether_piglin_angry");
                case "zombified_piglin" -> McFriend.id("nether_zpiglin_angry");
                case "enderman" -> McFriend.id("nether_enderman_angry");
                default -> id;
            };
        }
        boolean spoken=Remark.сказать(who,id,task);
        if(spoken) who.said().сказалВБою(now);
        return spoken;
    }
    public void tick(BoryaEntity who) {
        boolean nether=who.netherExpedition();
        if(arrival>=0 && who.age-arrival>1200) arrival=-1;
        if (!nether && arrival<0) return;
        var player=Threat.companionPlayer(who,12.0);
        if (player==null || !who.isAlive() || who.вОбмороке() || who.isSleeping() || who.fleeing()
                || who.выбирается() || who.ordered() || who.isOnFire() || who.isInLava()
                || who.bubble().говорит() || who.враги().настороже()
                || who.tasks().current() instanceof Fight || who.tasks().current() instanceof Foe) return;
        if (who.age<next) return;
        if(arrival>=0) {
            if(who.age>=arrival && who.canSee(player)) {
                if(Remark.сказать(who,McFriend.id(nether?"nether_enter":"nether_return"),null)) arrival=-1;
                next=who.age+40;
            }
            return;
        }
        next=who.age+100+who.getRandom().nextInt(100);
        var nearby=who.getWorld().getEntitiesByClass(MobEntity.class,who.getBoundingBox().expand(12),
                m->m!=who && m.isAlive() && Sights.видитЧасть(who,m));
        nearby = new java.util.ArrayList<>(nearby);
        nearby.sort(Comparator.comparingDouble(m->m.squaredDistanceTo(who)));
        for(var mob:nearby) {
            var id=Registries.ENTITY_TYPE.getId(mob.getType());
            if(id.getNamespace().equals("minecraft") && MOBS.contains(id.getPath()) && Remark.сказать(who,id,null)) return;
        }
        Vec3d eye=who.getEyePos();
        for(int i=0;i<5;i++){
            Vec3d ray=Vec3d.fromPolar(who.getPitch()+((i%3)-1)*15,who.getYaw()+(i-2)*22);
            var hit=who.getWorld().raycast(new RaycastContext(eye,eye.add(ray.multiply(10)),
                RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.ANY,who));
            if(hit.getType()!=HitResult.Type.BLOCK) continue;
            var state=who.getWorld().getBlockState(hit.getBlockPos());
            String kind=null;
            if(state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.LAVA))kind="nether_lava";
            else if(state.isOf(Blocks.GLOWSTONE)||state.isOf(Blocks.SHROOMLIGHT))kind="nether_glowstone";
            else if(state.isOf(Blocks.NETHER_QUARTZ_ORE))kind="nether_quartz";
            else if(state.isOf(Blocks.NETHER_GOLD_ORE))kind="nether_gold";
            else if(state.isOf(Blocks.CRIMSON_STEM)||state.isOf(Blocks.NETHER_WART_BLOCK)||state.isOf(Blocks.CRIMSON_FUNGUS))kind="nether_crimson";
            else if(state.isOf(Blocks.WARPED_STEM)||state.isOf(Blocks.WARPED_WART_BLOCK)||state.isOf(Blocks.WARPED_FUNGUS))kind="nether_warped";
            else if(state.isOf(Blocks.SOUL_SAND)||state.isOf(Blocks.SOUL_SOIL))kind="nether_soul_sand";
            else if(state.isOf(Blocks.BASALT)||state.isOf(Blocks.SMOOTH_BASALT)||state.isOf(Blocks.POLISHED_BASALT))kind="nether_basalt";
            else if(state.isOf(Blocks.BLACKSTONE))kind="nether_blackstone";
            else if(state.isOf(Blocks.NETHERRACK))kind="nether_netherrack";
            if(kind!=null && Remark.сказать(who,McFriend.id(kind),null))return;
        }
        if(who.getRandom().nextInt(4)==0)Remark.сказать(who,McFriend.id("nether_ambient"),null);
    }
}
