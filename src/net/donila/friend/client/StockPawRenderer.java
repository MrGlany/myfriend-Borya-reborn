package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.home.StockPaws;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** A small decal on the fixed body, not the animated lid. */
public final class StockPawRenderer {
    private static final Identifier PAW=McFriend.id("textures/block/borya_paw.png");
    private static StockPaws marks;
    private StockPawRenderer(){}
    public static void accept(StockPaws packet){marks=packet;}
    public static void forget(){marks=null;}
    public static void render(WorldRenderContext context){
        var world=context.world();var buffers=context.consumers();var matrices=context.matrixStack();
        if(marks==null||world==null||buffers==null||matrices==null||!world.getRegistryKey().getValue().equals(marks.dimension()))return;
        Vec3d camera=context.camera().getPos();
        for(long packed:marks.positions()){
            BlockPos pos=BlockPos.fromLong(packed);
            if(Vec3d.ofCenter(pos).squaredDistanceTo(camera)>48*48)continue;
            var state=world.getBlockState(pos);
            String ns=Registries.BLOCK.getId(state.getBlock()).getNamespace();
            boolean chest=state.getBlock() instanceof ChestBlock||state.contains(Properties.CHEST_TYPE)&&ns.equals("sophisticatedstorage");
            boolean barrel=state.getBlock() instanceof BarrelBlock||ns.equals("sophisticatedstorage")&&!chest;
            boolean backpack=ns.equals("sophisticatedbackpacks");
            if(!chest&&!barrel&&!backpack)continue;
            if(chest&&state.contains(Properties.CHEST_TYPE)&&state.get(Properties.CHEST_TYPE)==ChestType.RIGHT)continue;
            Direction face=state.contains(Properties.HORIZONTAL_FACING)?state.get(Properties.HORIZONTAL_FACING):
                    state.contains(Properties.FACING)?state.get(Properties.FACING):Direction.NORTH;
            Vec3d n=new Vec3d(face.getOffsetX(),face.getOffsetY(),face.getOffsetZ());
            Vec3d u=face.getAxis().isVertical()?new Vec3d(1,0,0):new Vec3d(-n.z,0,n.x);
            Vec3d v=face.getAxis().isVertical()?new Vec3d(0,0,face==Direction.UP?1:-1):new Vec3d(0,-1,0);
            double front=chest?0.439:0.502;
            double offset=chest?0.24:0.22;
            Vec3d center=new Vec3d(0.5,0.5,0.5).add(n.multiply(front)).add(u.multiply(offset));
            if(!face.getAxis().isVertical())center=center.add(0,-0.18,0);
            var brush=buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(PAW));
            int light=WorldRenderer.getLightmapCoordinates(world,pos);
            matrices.push();
            matrices.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
            var entry=matrices.peek();
            float[][] uv={{0,0},{1,0},{1,1},{0,1}};
            for(float[] t:uv){
                Vec3d p=center.add(u.multiply((t[0]-.5)*.24)).add(v.multiply((t[1]-.5)*.21));
                brush.vertex(entry,(float)p.x,(float)p.y,(float)p.z).color(255,255,255,255)
                        .texture(t[0],t[1]).overlay(OverlayTexture.DEFAULT_UV).light(light)
                        .normal(entry,(float)n.x,(float)n.y,(float)n.z);
            }
            matrices.pop();
        }
    }
}
