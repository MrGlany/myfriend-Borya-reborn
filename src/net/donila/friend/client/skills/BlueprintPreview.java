package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.build.Чертёж;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.joml.Matrix4f;

/** Small textured axonometric view of the real blueprint, with visible front and side faces. */
final class BlueprintPreview {
    private record Model(List<Чертёж.Элемент> blocks,Map<BlockPos,Чертёж.Элемент> byPos){}
    private static final Map<Чертёж.Вид,Model> MODELS=new java.util.EnumMap<>(Чертёж.Вид.class);
    private static final Map<String,Identifier> TEXTURES=new HashMap<>();
    private BlueprintPreview(){}
    private static Model model(Чертёж.Вид kind){
        var blocks=new ArrayList<>(Чертёж.of(kind).элементы());
        blocks.sort(Comparator.comparingInt((Чертёж.Элемент e)->e.x()-e.z()+e.y()).thenComparingInt(Чертёж.Элемент::y));
        Map<BlockPos,Чертёж.Элемент> map=new HashMap<>();
        for(var e:blocks)map.put(e.смещение(),e);
        return new Model(List.copyOf(blocks),Map.copyOf(map));
    }
    private record View(double cx,double cy,double u,double v,double h){
        double x(double x,double z){return cx+(x+z)*u;}
        double y(double x,double y,double z){return cy+(x-z)*v-y*h;}
    }
    static void draw(DrawContext g,Чертёж.Вид kind,int cx,int cy){
        Model m=MODELS.computeIfAbsent(kind,BlueprintPreview::model);
        View v=kind==Чертёж.Вид.ДОМ?new View(cx,cy+18,6.6,2.4,6.3):new View(cx,cy+9,4.7,2,6);
        for(var e:m.blocks()){
            var b=e.состояние();
            double x=e.x(),y=e.y(),z=e.z();
            // GUI item icons bypass the axonometric occlusion order. The
            // closed house's two interior torches are not exterior details.
            if(kind==Чертёж.Вид.ДОМ&&b.isOf(Blocks.WALL_TORCH))continue;
            if(b.isOf(Blocks.WHEAT)){
                // A mature crop is illustrative: planting still uses real seeds.
                sprite(g,v,x+.5,y,z+.5,"wheat_stage7",5.5,8);
            } else if(b.isOf(Blocks.OAK_FENCE)||b.isOf(Blocks.OAK_FENCE_GATE)){
                // Two rails and a central post give a recognisable fence instead of a solid wall.
                if(b.isOf(Blocks.OAK_FENCE)){
                    cuboid(g,v,x+.36,y,z+.36,.28,1.15,.28,"oak_log","oak_log_top",true,true,true);
                }
                boolean alongX=m.byPos().containsKey(e.смещение().east())||m.byPos().containsKey(e.смещение().west());
                boolean alongZ=m.byPos().containsKey(e.смещение().north())||m.byPos().containsKey(e.смещение().south());
                for(double rail:new double[]{.3,.73}){
                    if(alongX)cuboid(g,v,x,y+rail,z+.42,1,.16,.16,"oak_planks","oak_planks",true,true,true);
                    if(alongZ)cuboid(g,v,x+.42,y+rail,z,.16,.16,1,"oak_planks","oak_planks",true,true,true);
                }
            } else if(b.isOf(Blocks.WATER)){
                flat(g,v,x,y+.92,z,0xFF4485BB);
            } else if(b.isOf(Blocks.LANTERN)||b.isOf(Blocks.CHEST)||b.isOf(Blocks.BARREL)||b.isOf(Blocks.WALL_TORCH)){
                if(e.ресурс()!=null){
                    var pose=g.getMatrices();pose.push();
                    pose.translate(v.x(x+.5,z+.5)-4,v.y(x+.5,y,z+.5)-8,0);pose.scale(.5f,.5f,1);
                    g.drawItem(new ItemStack(e.ресурс()),0,0);pose.pop();
                }
            } else if(b.isOf(Blocks.RED_CARPET)||b.isOf(Blocks.BLUE_CARPET)){
                cuboid(g,v,x,y,z,1,.08,1,b.isOf(Blocks.RED_CARPET)?"red_wool":"blue_wool",
                        b.isOf(Blocks.RED_CARPET)?"red_wool":"blue_wool",true,true,true);
            } else {
                String side="oak_planks",top=side;
                double height=1;
                if(b.isOf(Blocks.OAK_LOG)){side="oak_log";top="oak_log_top";}
                else if(b.isOf(Blocks.GLASS)){side="glass";top=side;}
                else if(b.isOf(Blocks.DIRT)){side="dirt";top=side;}
                else if(b.isOf(Blocks.FARMLAND)){side="dirt";top="farmland_moist";height=.94;}
                else if(b.isOf(Blocks.OAK_DOOR)){
                    side=b.get(net.minecraft.block.DoorBlock.HALF)==net.minecraft.block.enums.DoubleBlockHalf.UPPER?"oak_door_top":"oak_door_bottom";
                    // Thin door plane in the actual front wall rather than a full cube.
                    cuboid(g,v,x,y,z,1,1,.12,side,"oak_planks",true,true,true);continue;
                }
                boolean up=!solid(m,e.смещение().up()),east=!solid(m,e.смещение().east()),north=!solid(m,e.смещение().north());
                cuboid(g,v,x,y,z,1,height,1,side,top,up,east,north);
            }
        }
    }
    private static boolean solid(Model m,BlockPos p){
        var e=m.byPos().get(p);
        if(e==null)return false;
        var b=e.состояние();
        return b.isOf(Blocks.OAK_LOG)||b.isOf(Blocks.OAK_PLANKS)||b.isOf(Blocks.GLASS)||b.isOf(Blocks.FARMLAND)||b.isOf(Blocks.DIRT);
    }
    private static void cuboid(DrawContext g,View v,double x,double y,double z,double w,double h,double d,
                               String side,String top,boolean up,boolean east,boolean north){
        double t=y+h;
        if(north)face(g,v.x(x,z),v.y(x,t,z),w*v.u,w*v.v,0,h*v.h,side,0x16000000);
        if(east)face(g,v.x(x+w,z),v.y(x+w,t,z),d*v.u,-d*v.v,0,h*v.h,side,0x40000000);
        if(up)face(g,v.x(x,z),v.y(x,t,z),d*v.u,-d*v.v,w*v.u,w*v.v,top,0);
    }
    private static void sprite(DrawContext g,View v,double x,double y,double z,String name,double w,double h){
        face(g,v.x(x,z)-w/2,v.y(x,y,z)-h,w,0,0,h,name,0);
    }
    private static void flat(DrawContext g,View v,double x,double y,double z,int color){
        var p=g.getMatrices();p.push();
        transform(p.peek().getPositionMatrix(),v.x(x,z),v.y(x,y,z),v.u,-v.v,v.u,v.v);
        g.fill(0,0,16,16,color);p.pop();
    }
    private static void face(DrawContext g,double x,double y,double ax,double ay,double bx,double by,String name,int shade){
        var p=g.getMatrices();p.push();
        transform(p.peek().getPositionMatrix(),x,y,ax,ay,bx,by);
        Identifier id=TEXTURES.computeIfAbsent(name,n->Identifier.ofVanilla("textures/block/"+n+".png"));
        g.drawTexture(id,0,0,16,16,0f,0f,16,16,16,16);
        if(shade!=0)g.fill(0,0,16,16,shade);
        p.pop();
    }
    private static void transform(Matrix4f matrix,double x,double y,double ax,double ay,double bx,double by){
        matrix.mul(new Matrix4f().m00((float)(ax/16)).m01((float)(ay/16))
                .m10((float)(bx/16)).m11((float)(by/16)).m30((float)x).m31((float)y));
    }
}
