/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.okno;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.okno.МирКопия;
import net.donila.friend.mind.Settings;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.donila.friend.client.okno.СуществаВОкне;
import net.donila.friend.okno.ОкноБориСостояние;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSection;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

@Environment(value=EnvType.CLIENT)
public final class КамераБори {
    static ShaderProgram шейдер;
    static final float ВПОЛОБОРОТА = 40.0f;
    static final float НАКЛОН = 15.0f;
    static final float НАКЛОН_МИН = -10.0f;
    static final float НАКЛОН_МАКС = 80.0f;
    static final float ДАЛЬ = 4.2f;
    static final float ОБЗОР = 50.0f;
    static final float ТУМАН_ОТ = 22.0f;
    static final float ТУМАН_ДО = 30.0f;
    static final float ВЫРЕЗ = 1.25f;
    static final float ВЫРЕЗ_НЕ_ДОХОДЯ = 0.45f;
    static final float ВЫРЕЗ_ВЫШЕ_НОГ = 1.05f;
    static final float[] ЗЕМЛЯ;
    static final float ПОДСВЕТКА = 0.25f;
    static final int СВЕТ_БОРИ = 11;
    static final int СВЕТ_ВЕЩЕЙ = 9;
    static final int СВЕТ_СУЩЕСТВ = 9;
    private static final Identifier ДОЖДЬ;
    private static final Identifier СНЕГ;
    static final int ОСАДКИ_ВОКРУГ = 10;
    private static final float[] СТРУЙКА_X;
    private static final float[] СТРУЙКА_Z;
    static final long СТРОИТЬ_НС = 5000000L;
    private static final int MAX_MESHES_PER_FRAME = 2;
    private static final boolean PROFILE = Boolean.getBoolean("mcfriend.windowProfile");
    private static long profileStart, profileFrames, profileFrameNanos, profileMeshNanos, profileMeshes, profileMaxFrameNanos;
    static final float МЫШЬ_ВБОК = 240.0f;
    static final float МЫШЬ_ВВЕРХ = 120.0f;
    private static final float ГРАД = (float)Math.PI / 180;
    private static final Long2ObjectOpenHashMap<Сетка> СЕТКИ;
    private static BufferAllocator[] буферы;
    private static SimpleFramebuffer картинка;
    private static boolean emergencyCut;
    private static float база;
    private static float тянутоВбок;
    private static float тянутоВверх;
    private static boolean тянут;
    private static long было;
    private static float небо;
    private static float водаТиков;
    private static float водаОт;
    private static float водаДо;
    static final float ВОДА_ОТ = -8.0f;
    static final float ВОДА_ДО = 96.0f;
    private static final КамераЧастиц КАМЕРА_ЧАСТИЦ;

    private КамераБори() {
    }

    static boolean можно() {
        return шейдер != null;
    }

    static void взять() {
        тянут = true;
    }

    static void тянуть(double поШирине, double поВысоте) {
        тянутоВбок += (float)(поШирине * 240.0);
        тянутоВверх = MathHelper.clamp((float)(тянутоВверх + (float)(поВысоте * 120.0)), (float)-25.0f, (float)65.0f);
    }

    static void отпустить() {
        тянут = false;
    }

    static void закрыть() {
        reportedRenderErrors.clear();
        for (Сетка с : СЕТКИ.values()) {
            КамераБори.освободить(с);
        }
        СЕТКИ.clear();
        МирКопия.ОН.убранные.clear();
        if (буферы != null) {
            for (BufferAllocator б : буферы) {
                б.close();
            }
            буферы = null;
        }
        if (картинка != null) {
            картинка.delete();
            картинка = null;
        }
        emergencyCut = false;
        база = Float.NaN;
        небо = Float.NaN;
        водаТиков = 0.0f;
        водаДо = 0.0f;
        водаОт = 0.0f;
        тянутоВбок = 0.0f;
        тянутоВверх = 0.0f;
        тянут = false;
        было = 0L;
        profileStart = profileFrames = profileFrameNanos = profileMeshNanos = profileMeshes = profileMaxFrameNanos = 0L;
    }

    private static void освободить(Сетка с) {
        for (VertexBuffer vb : с.слои()) {
            if (vb == null) continue;
            vb.close();
        }
    }

    static boolean рисовать(DrawContext g, LivingEntity кого, int x1, int y1, int x2, int y2, float доля) {
        float[] фон;
        MinecraftClient игра = MinecraftClient.getInstance();
        int w = x2 - x1;
        int h = y2 - y1;
        if (w <= 0 || h <= 0 || шейдер == null) {
            return false;
        }
        long frameStart = PROFILE ? System.nanoTime() : 0L;
        g.draw();
        long сейчас = Util.getMeasuringTimeMs();
        float dt = было == 0L ? 0.0f : Math.min(0.1f, (float)(сейчас - было) / 1000.0f);
        было = сейчас;
        Vec3d он = кого.getLerpedPos(доля);
        float цель = MathHelper.lerpAngleDegrees(доля, кого.prevBodyYaw, кого.bodyYaw) - 35.0f;
        if (кого.isSleeping()) цель += 90.0f;
        float f = база = Float.isNaN(база) ? цель : база + MathHelper.wrapDegrees((float)(цель - база)) * (1.0f - (float)Math.exp(-dt / 0.5f));
        if (!тянут) {
            float тает = (float)Math.exp(-dt / 0.25f);
            тянутоВбок *= тает;
            тянутоВверх *= тает;
        }
        float поворот = база + тянутоВбок;
        float наклон = MathHelper.clamp((кого.isSleeping() ? 55.0f : 30.0f) + тянутоВверх, -10.0f, 80.0f);
        Vec3d середина = он.add(0.0, кого.isSleeping() ? 0.25 : кого.getHeight() * 0.55, 0.0);
        CameraPlacement placement = chooseCamera(МирКопия.ОН, середина, поворот, наклон);
        if (placement == null) {
            // Snapshot not ready or no safe free position: use the screen's model fallback.
            return false;
        }
        поворот = placement.yaw();
        наклон = placement.pitch();
        Vec3d камера = placement.position();
        emergencyCut = placement.cut();
        КамераБори.строить(камера);
        ОкноБориСостояние с = ОкноБориScreen.состояние;
        float солнце = с == null ? 0.0f : с.солнце();
        float дождь = с == null ? 0.0f : с.дождь();
        float гроза = с == null ? 0.0f : с.гроза();
        МирКопия мир = МирКопия.ОН;
        int надГоловой = мир.getLightLevel(LightType.SKY, BlockPos.ofFloored((double)он.x, (double)(он.y + (double)кого.getStandingEyeHeight()), (double)он.z));
        небо = Float.isNaN(небо) ? (float)надГоловой : небо + ((float)надГоловой - небо) * (1.0f - (float)Math.exp(-dt / 0.6f));
        float[] вода = КамераБори.вода(мир, камера, dt);
        float[] fArray = фон = вода != null ? вода : КамераБори.фон(мир, он, солнце, дождь, гроза, небо / 15.0f);
        if (картинка == null) {
            картинка = new SimpleFramebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
        } else if (КамераБори.картинка.textureWidth != w || КамераБори.картинка.textureHeight != h) {
            картинка.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        }
        картинка.setClearColor(фон[0], фон[1], фон[2], 1.0f);
        картинка.clear(MinecraftClient.IS_SYSTEM_MAC);
        картинка.beginWrite(true);
        try {
        Matrix4f проекция = new Matrix4f().perspective(0.87266463f, (float)w / (float)h, 0.05f, 128.0f);
        Matrix4f вид = new Matrix4f().rotateX(наклон * ((float)Math.PI / 180)).rotateY((поворот + 180.0f) * ((float)Math.PI / 180));
        КамераБори.мир(игра, проекция, вид, камера, середина, он, фон, солнце, дождь, гроза, w, h);
        КамераБори.вещиИБоря(игра, кого, проекция, вид, камера, середина, он, доля, поворот, наклон, фон);
        КамераБори.портрет(игра, кого, проекция, вид, камера, он, доля, поворот, наклон);
        КамераБори.прозрачное(игра, проекция, вид, камера);
        КамераБори.частицы(игра, проекция, вид, камера, поворот, наклон, доля, фон);
        } finally {
            игра.getFramebuffer().beginWrite(true);
        }
        КамераБори.вставить(g, игра, x1, y1, x2, y2);
        if (PROFILE) recordFrame(frameStart);
        return true;
    }

    private record CameraPlacement(Vec3d position, float yaw, float pitch, boolean cut) {}
    private static final float[] CAMERA_YAW_OFFSETS = {0, 40, -40, 90, -90, 180};
    private static final double[] CAMERA_DISTANCES = {4.2, 3.2, 2.4, 1.65};

    // Work only with the server-authorized snapshot; unknown cells are not air.
    private static boolean clearAt(МирКопия world, Vec3d point, double margin) {
        var volume = new net.minecraft.util.math.Box(point.x-margin, point.y-margin, point.z-margin,
                point.x+margin, point.y+margin, point.z+margin);
        for (BlockPos pos : BlockPos.iterate(BlockPos.ofFloored(volume.minX, volume.minY, volume.minZ),
                BlockPos.ofFloored(volume.maxX, volume.maxY, volume.maxZ))) {
            if (!world.есть(pos)) return false;
            var shape = world.getBlockState(pos).getCollisionShape(world, pos);
            for (var box : shape.getBoundingBoxes())
                if (volume.intersects(box.offset(pos.getX(), pos.getY(), pos.getZ()))) return false;
        }
        return true;
    }

    private static boolean visible(МирКопия world, Vec3d from, Vec3d focus) {
        int steps = Math.max(1, (int)Math.ceil(from.distanceTo(focus) / 0.20));
        for (int i = 1; i < steps; i++) {
            Vec3d at = from.lerp(focus, (double)i / steps);
            if (!clearAt(world, at, 0.10)) return false;
        }
        return true;
    }

    private static CameraPlacement chooseCamera(МирКопия world, Vec3d focus, float yaw, float pitch) {
        CameraPlacement fallback = null;
        // Prefer normal third-person distance, try side angles, then bring the camera closer.
        // Look down more steeply in tight rooms and while sleeping.
        for (double distance : CAMERA_DISTANCES) {
            for (int level = 0; level < 2; level++) {
                float tilt = level == 0 ? pitch : Math.min(75.0f, Math.max(pitch + 20.0f, 50.0f));
                for (float offset : CAMERA_YAW_OFFSETS) {
                    float angle = yaw + offset;
                    Vec3d at = focus.subtract(Vec3d.fromPolar(tilt, angle).multiply(distance));
                    if (!clearAt(world, at, 0.18)) continue;
                    if (visible(world, at, focus)) return new CameraPlacement(at, angle, tilt, false);
                    if (fallback == null) fallback = new CameraPlacement(at, angle, tilt, true);
                }
            }
        }
        return fallback;
    }

    private static void recordFrame(long start) {
        long end = System.nanoTime();
        if (profileStart == 0L) profileStart = start;
        long elapsed = end - start;
        profileFrames++;
        profileFrameNanos += elapsed;
        profileMaxFrameNanos = Math.max(profileMaxFrameNanos, elapsed);
        if (end - profileStart < 5_000_000_000L) return;
        net.donila.friend.McFriend.LOGGER.info("Borya window CPU wall time: frames={}, avg={} ms, max={} ms, mesh attempts={}, mesh total={} ms, pending={}, cached={}",
            profileFrames, profileFrameNanos / (profileFrames * 1_000_000.0), profileMaxFrameNanos / 1_000_000.0,
            profileMeshes, profileMeshNanos / 1_000_000.0, МирКопия.ОН.грязные.size(), СЕТКИ.size());
        profileStart = end;
        profileFrames = profileFrameNanos = profileMeshNanos = profileMeshes = profileMaxFrameNanos = 0L;
    }

    private static float[] фон(МирКопия мир, Vec3d он, float солнце, float дождь, float гроза, float открыто) {
        float k;
        float серый;
        Biome место = мир.место(MathHelper.floor((double)он.x), MathHelper.floor((double)он.y), MathHelper.floor((double)он.z));
        int цвет = место != null ? место.getSkyColor() : 7907327;
        float яр = 0.18f + 0.82f * MathHelper.clamp((float)(MathHelper.cos((float)(солнце * ((float)Math.PI * 2))) * 2.0f + 0.5f), (float)0.0f, (float)1.0f);
        float r = (float)(цвет >> 16 & 0xFF) / 255.0f * яр;
        float g = (float)(цвет >> 8 & 0xFF) / 255.0f * яр;
        float b = (float)(цвет & 0xFF) / 255.0f * яр;
        if (дождь > 0.0f) {
            серый = (r * 0.3f + g * 0.59f + b * 0.11f) * 0.6f;
            k = 1.0f - дождь * 0.75f;
            r = r * k + серый * (1.0f - k);
            g = g * k + серый * (1.0f - k);
            b = b * k + серый * (1.0f - k);
        }
        if (гроза > 0.0f) {
            серый = (r * 0.3f + g * 0.59f + b * 0.11f) * 0.2f;
            k = 1.0f - гроза * 0.75f;
            r = r * k + серый * (1.0f - k);
            g = g * k + серый * (1.0f - k);
            b = b * k + серый * (1.0f - k);
        }
        float пещера = 0.035f;
        return new float[]{MathHelper.lerp((float)открыто, (float)пещера, (float)r), MathHelper.lerp((float)открыто, (float)пещера, (float)g), MathHelper.lerp((float)открыто, (float)(пещера * 1.25f), (float)b)};
    }

    private static float[] вода(МирКопия мир, Vec3d камера, float dt) {
        BlockPos где = BlockPos.ofFloored((Position)камера);
        FluidState в = мир.getFluidState(где);
        boolean вВоде = в.isIn(FluidTags.WATER) && камера.y < (double)((float)где.getY() + в.getHeight((BlockView)мир, где));
        float тиков = dt * 20.0f;
        float f = водаТиков = вВоде ? Math.min(600.0f, водаТиков + тиков) : Math.max(0.0f, водаТиков - 10.0f * тиков);
        if (!вВоде) {
            водаДо = 0.0f;
            водаОт = 0.0f;
            return null;
        }
        float зрение = водаТиков >= 600.0f ? 1.0f : MathHelper.clamp((float)(водаТиков / 100.0f), (float)0.0f, (float)1.0f) * 0.6f + (водаТиков < 100.0f ? 0.0f : MathHelper.clamp((float)((водаТиков - 100.0f) / 500.0f), (float)0.0f, (float)1.0f)) * 0.39999998f;
        водаОт = -8.0f;
        водаДо = 96.0f * Math.max(0.25f, зрение);
        Biome место = мир.место(где.getX(), где.getY(), где.getZ());
        int цвет = место != null ? место.getWaterFogColor() : 329011;
        float r = (float)(цвет >> 16 & 0xFF) / 255.0f;
        float g = (float)(цвет >> 8 & 0xFF) / 255.0f;
        float b = (float)(цвет & 0xFF) / 255.0f;
        if (r > 0.0f && g > 0.0f && b > 0.0f) {
            float w = Math.min(1.0f / r, Math.min(1.0f / g, 1.0f / b));
            r = r * (1.0f - зрение) + r * w * зрение;
            g = g * (1.0f - зрение) + g * w * зрение;
            b = b * (1.0f - зрение) + b * w * зрение;
        }
        return new float[]{r, g, b};
    }

    private static float водаДоля(double отКамеры) {
        return водаДо > водаОт ? (float)КамераБори.зажать((отКамеры - (double)водаОт) / (double)(водаДо - водаОт), 0.0, 1.0) : 0.0f;
    }

    private static void строить(Vec3d камера) {
        МирКопия мир = МирКопия.ОН;
        for (long где : мир.убранные.toLongArray()) {
            Сетка с = (Сетка)СЕТКИ.remove(где);
            if (с == null) continue;
            КамераБори.освободить(с);
        }
        мир.убранные.clear();
        long начало = System.nanoTime();
        int attempts = 0;
        while (!мир.грязные.isEmpty() && attempts < MAX_MESHES_PER_FRAME && System.nanoTime() - начало < СТРОИТЬ_НС) {
            attempts++;
            Сетка новая;
            long где = КамераБори.ближний(мир.грязные, камера);
            мир.грязные.remove(где);
            Сетка старая = (Сетка)СЕТКИ.remove(где);
            if (старая != null) {
                КамераБори.освободить(старая);
            }
            long meshStart = PROFILE ? System.nanoTime() : 0L;
            try {
                новая = КамераБори.построить(мир, где, камера);
            } finally {
                if (PROFILE) {
                    profileMeshes++;
                    profileMeshNanos += System.nanoTime() - meshStart;
                }
            }
            if (новая == null) continue;
            СЕТКИ.put(где, новая);
        }
    }

    private static long ближний(LongOpenHashSet какие, Vec3d камера) {
        long лучший = 0L;
        double ближе = Double.MAX_VALUE;
        LongIterator it = какие.iterator();
        while (it.hasNext()) {
            double dz;
            double dy;
            long где = it.nextLong();
            double dx = (double)(ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackX((long)где)) + 8) - камера.x;
            double d = dx * dx + (dy = (double)(ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackY((long)где)) + 8) - камера.y) * dy + (dz = (double)(ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackZ((long)где)) + 8) - камера.z) * dz;
            if (!(d < ближе)) continue;
            ближе = d;
            лучший = где;
        }
        return лучший;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static Сетка построить(МирКопия мир, long где, Vec3d камера) {
        ChunkSection секция = мир.секция(где);
        if (секция == null || секция.isEmpty()) {
            return null;
        }
        MinecraftClient игра = MinecraftClient.getInstance();
        BlockRenderManager блоки = игра.getBlockRenderManager();
        List<RenderLayer> слои = RenderLayer.getBlockLayers();
        if (буферы == null) {
            буферы = new BufferAllocator[слои.size()];
            for (int i = 0; i < слои.size(); ++i) {
                КамераБори.буферы[i] = new BufferAllocator(((RenderLayer)слои.get(i)).getExpectedBufferSize());
            }
        }
        BufferBuilder[] строят = new BufferBuilder[слои.size()];
        MatrixStack поза = new MatrixStack();
        Random случай = Random.create();
        int ox = ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackX((long)где));
        int oy = ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackY((long)где));
        int oz = ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackZ((long)где));
        BlockPos.Mutable p = new BlockPos.Mutable();
        ArrayList<BlockEntity> вещи = new ArrayList<BlockEntity>();
        BlockModelRenderer.enableBrightnessCache();
        try {
            for (int y = 0; y < 16; ++y) {
                for (int z = 0; z < 16; ++z) {
                    for (int x = 0; x < 16; ++x) {
                        BlockEntityProvider сущ;
                        BlockEntity вещь;
                        Block i3;
                        BlockRenderType форма;
                        BlockState блок = секция.getBlockState(x, y, z);
                        if (блок.isAir()) continue;
                        p.set(ox + x, oy + y, oz + z);
                        FluidState вода = блок.getFluidState();
                        if (!вода.isEmpty()) {
                            int i2 = КамераБори.слой(слои, RenderLayers.getFluidLayer((FluidState)вода));
                            блоки.renderFluid((BlockPos)p, (BlockRenderView)мир, (VertexConsumer)КамераБори.строитель(строят, i2), блок, вода);
                        }
                        if ((форма = блок.getRenderType()) == BlockRenderType.MODEL) {
                            int слойБлока = КамераБори.слой(слои, RenderLayers.getBlockLayer((BlockState)блок));
                            поза.push();
                            поза.translate((float)x, (float)y, (float)z);
                            блоки.renderBlock(блок, (BlockPos)p, (BlockRenderView)мир, поза, (VertexConsumer)КамераБори.строитель(строят, слойБлока), true, случай);
                            поза.pop();
                            continue;
                        }
                        if (форма != BlockRenderType.ENTITYBLOCK_ANIMATED || !((i3 = блок.getBlock()) instanceof BlockEntityProvider) || (вещь = (сущ = (BlockEntityProvider)i3).createBlockEntity(p.toImmutable(), блок)) == null) continue;
                        вещь.setWorld((World)игра.world);
                        вещи.add(вещь);
                    }
                }
            }
        }
        finally {
            BlockModelRenderer.disableBrightnessCache();
        }
        VertexBuffer[] готово = new VertexBuffer[слои.size()];
        for (int i = 0; i < слои.size(); ++i) {
            BuiltBuffer сетка;
            BuiltBuffer builtBuffer = сетка = строят[i] == null ? null : строят[i].endNullable();
            if (сетка == null) continue;
            if (слои.get(i) == RenderLayer.getTranslucent()) {
                сетка.sortQuads(буферы[i], VertexSorter.byDistance((float)((float)(камера.x - (double)ox)), (float)((float)(камера.y - (double)oy)), (float)((float)(камера.z - (double)oz))));
            }
            VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
            vb.bind();
            vb.upload(сетка);
            готово[i] = vb;
        }
        VertexBuffer.unbind();
        for (BufferAllocator б : буферы) {
            б.clear();
        }
        return new Сетка(готово, вещи);
    }

    private static BufferBuilder строитель(BufferBuilder[] строят, int i) {
        if (строят[i] == null) {
            строят[i] = new BufferBuilder(буферы[i], VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL);
        }
        return строят[i];
    }

    private static int слой(List<RenderLayer> слои, RenderLayer какой) {
        int i = слои.indexOf(какой);
        return i < 0 ? 0 : i;
    }

    private static void мир(MinecraftClient игра, Matrix4f проекция, Matrix4f вид, Vec3d камера, Vec3d середина, Vec3d он, float[] фон, float солнце, float дождь, float гроза, int w, int h) {
        int i;
        ShaderProgram sh = шейдер;
        List<RenderLayer> слои = RenderLayer.getBlockLayers();
        float д = 1.0f - MathHelper.clamp((float)(1.0f - (MathHelper.cos((float)(солнце * ((float)Math.PI * 2))) * 2.0f + 0.2f)), (float)0.0f, (float)1.0f);
        д *= 1.0f - дождь * 5.0f / 16.0f;
        float темнота = (д *= 1.0f - гроза * 5.0f / 16.0f) * 0.8f + 0.2f;
        float оттенок = MathHelper.lerp((float)0.35f, (float)темнота, (float)1.0f);
        Vec3d к = середина.subtract(камера);
        sh.getUniformOrDefault("SkyFactor").set(темнота * 0.95f + 0.05f);
        sh.getUniformOrDefault("SkyTint").set(оттенок, оттенок, 1.0f);
        sh.getUniformOrDefault("Gamma").set(1.0f);
        sh.getUniformOrDefault("Lift").set(0.25f);
        sh.getUniformOrDefault("CutTo").set((float)к.x, (float)к.y, (float)к.z);
        sh.getUniformOrDefault("CutRadius").set(emergencyCut ? 0.95f : 0.0f);
        sh.getUniformOrDefault("CutEnd").set(1.0f - 0.45f / (float)к.length());
        sh.getUniformOrDefault("CutFeet").set((float)(он.y - камера.y) + 1.05f);
        sh.getUniformOrDefault("CapTint").setAndFlip(ЗЕМЛЯ[0], ЗЕМЛЯ[1], ЗЕМЛЯ[2], 1.0f);
        sh.getUniformOrDefault("MaskSize").set((float)w, (float)h);
        sh.getUniformOrDefault("FogCenter").set((float)(он.x - камера.x), (float)(середина.y - камера.y), (float)(он.z - камера.z));
        sh.getUniformOrDefault("FogFrom").set(22.0f);
        sh.getUniformOrDefault("FogTo").set(30.0f);
        sh.getUniformOrDefault("FogTint").setAndFlip(фон[0], фон[1], фон[2], 1.0f);
        sh.getUniformOrDefault("WaterFrom").set(водаОт);
        sh.getUniformOrDefault("WaterTo").set(водаДо);
        RenderSystem.setShaderTexture((int)0, (Identifier)PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        int атлас = игра.getTextureManager().getTexture(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).getGlId();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        картинка.beginWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        for (i = 0; i < слои.size(); ++i) {
            if (КамераБори.сквозь(слои.get(i))) continue;
            КамераБори.нарисовать(игра, sh, слои, i, 0.0f, атлас, проекция, вид, камера);
        }
        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void частицы(MinecraftClient игра, Matrix4f проекция, Matrix4f вид, Vec3d камера, float поворот, float наклон, float доля, float[] фон) {
        if (игра.world == null) {
            return;
        }
        картинка.beginWrite(true);
        Matrix4f былаПроекция = new Matrix4f((Matrix4fc)RenderSystem.getProjectionMatrix());
        VertexSorter былаСортировка = RenderSystem.getVertexSorting();
        float туманОт = RenderSystem.getShaderFogStart();
        float туманДо = RenderSystem.getShaderFogEnd();
        float[] туманЦвет = (float[])RenderSystem.getShaderFogColor().clone();
        FogShape туманФорма = RenderSystem.getShaderFogShape();
        Matrix4fStack стек = RenderSystem.getModelViewStack();
        RenderSystem.setProjectionMatrix((Matrix4f)проекция, (VertexSorter)VertexSorter.BY_DISTANCE);
        стек.pushMatrix();
        стек.identity();
        стек.mul((Matrix4fc)вид);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderFogStart((float)(водаДо > водаОт ? водаОт : 26.2f));
        RenderSystem.setShaderFogEnd((float)(водаДо > водаОт ? Math.min(водаДо, 34.2f) : 34.2f));
        RenderSystem.setShaderFogColor((float)фон[0], (float)фон[1], (float)фон[2], (float)1.0f);
        RenderSystem.setShaderFogShape((FogShape)FogShape.SPHERE);
        RenderSystem.enableDepthTest();
        КАМЕРА_ЧАСТИЦ.поставить(камера, поворот, наклон);
        try {
            игра.particleManager.renderParticles(игра.gameRenderer.getLightmapTextureManager(), (Camera)КАМЕРА_ЧАСТИЦ, доля);
        }
        finally {
            стек.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix((Matrix4f)былаПроекция, (VertexSorter)былаСортировка);
            RenderSystem.setShaderFogStart((float)туманОт);
            RenderSystem.setShaderFogEnd((float)туманДо);
            RenderSystem.setShaderFogColor((float)туманЦвет[0], (float)туманЦвет[1], (float)туманЦвет[2], (float)туманЦвет[3]);
            RenderSystem.setShaderFogShape((FogShape)туманФорма);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask((boolean)true);
        }
    }

    private static void прозрачное(MinecraftClient игра, Matrix4f проекция, Matrix4f вид, Vec3d камера) {
        ShaderProgram sh = шейдер;
        List<RenderLayer> слои = RenderLayer.getBlockLayers();
        картинка.beginWrite(true);
        RenderSystem.setShaderTexture((int)0, (Identifier)PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        int атлас = игра.getTextureManager().getTexture(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).getGlId();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc((int)515);
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate((int)770, (int)771, (int)1, (int)771);
        sh.getUniformOrDefault("CutRadius").set(0.0f);
        for (int i = 0; i < слои.size(); ++i) {
            if (!КамераБори.сквозь((RenderLayer)слои.get(i))) continue;
            КамераБори.нарисовать(игра, sh, слои, i, 0.0f, атлас, проекция, вид, камера);
        }
        sh.getUniformOrDefault("CutRadius").set(emergencyCut ? 0.95f : 0.0f);
        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static boolean сквозь(RenderLayer слой) {
        return слой == RenderLayer.getTranslucent() || слой == RenderLayer.getTripwire();
    }

    private static void нарисовать(MinecraftClient игра, ShaderProgram sh, List<RenderLayer> слои, int i, float режим, int вМаске, Matrix4f проекция, Matrix4f вид, Vec3d камера) {
        if (i < 0 || Settings.get().lowGraphics) {
            return;
        }
        RenderLayer слой = слои.get(i);
        игра.getTextureManager().getTexture(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).setFilter(false, слой != RenderLayer.getCutout());
        sh.initializeUniforms(VertexFormat.DrawMode.QUADS, вид, проекция, игра.getWindow());
        sh.getUniformOrDefault("ColorModulator").setAndFlip(1.0f, 1.0f, 1.0f, 1.0f);
        sh.getUniformOrDefault("AlphaCut").set(слой == RenderLayer.getCutoutMipped() ? 0.5f : (слой == RenderLayer.getCutout() || слой == RenderLayer.getTripwire() ? 0.1f : 0.0f));
        sh.getUniformOrDefault("Mode").set(режим);
        sh.addSampler("MaskSampler", вМаске);
        sh.bind();
        GlUniform сдвиг = sh.chunkOffset;
        for (Long2ObjectMap.Entry<Сетка> е : СЕТКИ.long2ObjectEntrySet()) {
            VertexBuffer vb = е.getValue().слои()[i];
            if (vb == null) continue;
            long где = е.getLongKey();
            if (сдвиг != null) {
                сдвиг.set((float)((double)ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackX((long)где)) - камера.x), (float)((double)ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackY((long)где)) - камера.y), (float)((double)ChunkSectionPos.getBlockCoord((int)ChunkSectionPos.unpackZ((long)где)) - камера.z));
                сдвиг.upload();
            }
            vb.bind();
            vb.draw();
        }
        if (сдвиг != null) {
            сдвиг.set(0.0f, 0.0f, 0.0f);
        }
        sh.unbind();
    }

    private static float дымка(Vec3d т, Vec3d камера, Vec3d он, Vec3d середина) {
        double dx = т.x - (он.x - камера.x);
        double dy = т.y - (середина.y - камера.y);
        double dz = т.z - (он.z - камера.z);
        double d = Math.max(Math.sqrt(dx * dx + dz * dz), Math.abs(dy));
        double q = КамераБори.зажать((d - 22.0) / 8.0, 0.0, 1.0);
        return Math.max((float)(q * q * (3.0 - 2.0 * q)), КамераБори.водаДоля(т.length()));
    }

    private static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static void вДымке(VertexConsumerProvider.Immediate буфер, float доля, float[] фон, Runnable что) {
        if (доля <= 0.001f) {
            что.run();
            буфер.draw();
            return;
        }
        float былоОт = RenderSystem.getShaderFogStart();
        float былоДо = RenderSystem.getShaderFogEnd();
        float[] былЦвет = (float[])RenderSystem.getShaderFogColor().clone();
        RenderSystem.setShaderFogStart((float)-1.0f);
        RenderSystem.setShaderFogEnd((float)0.0f);
        RenderSystem.setShaderFogColor((float)фон[0], (float)фон[1], (float)фон[2], (float)доля);
        try {
            что.run();
            буфер.draw();
        } finally {
            RenderSystem.setShaderFogStart(былоОт);
            RenderSystem.setShaderFogEnd(былоДо);
            RenderSystem.setShaderFogColor(былЦвет[0], былЦвет[1], былЦвет[2], былЦвет[3]);
        }
    }

    private static final java.util.Set<String> reportedRenderErrors = new java.util.HashSet<>();

    static void renderFailure(String kind, RuntimeException fault) {
        if (reportedRenderErrors.size() < 32 && reportedRenderErrors.add(kind))
            net.donila.friend.McFriend.LOGGER.warn("Borya preview could not render {}", kind, fault);
    }

    private static void вещиИБоря(MinecraftClient игра, LivingEntity кого, Matrix4f проекция, Matrix4f вид, Vec3d камера, Vec3d середина, Vec3d он, float доля, float поворот, float наклон, float[] фон) {
        Matrix4f былаПроекция = new Matrix4f((Matrix4fc)RenderSystem.getProjectionMatrix());
        VertexSorter былаСортировка = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix((Matrix4f)проекция, (VertexSorter)VertexSorter.BY_DISTANCE);
        Matrix4fStack стопка = RenderSystem.getModelViewStack();
        стопка.pushMatrix();
        стопка.set((Matrix4fc)вид);
        RenderSystem.applyModelViewMatrix();
        EntityRenderDispatcher рисуетСуществ = игра.getEntityRenderDispatcher();
        Quaternionf oldRotation = new Quaternionf(рисуетСуществ.getRotation());
        try {
        DiffuseLighting.disableForLevel();
        VertexConsumerProvider.Immediate буфер = игра.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack поза = new MatrixStack();
        МирКопия мир = МирКопия.ОН;
        Vec3d к = середина.subtract(камера);
        float ноги = (float)(он.y - камера.y);
        BlockEntityRenderDispatcher рисуетВещи = игра.getBlockEntityRenderDispatcher();
        for (Object с : СЕТКИ.values()) {
            for (BlockEntity вещь : ((Сетка)с).вещи()) {
                BlockEntityRenderer<BlockEntity> р = рисуетВещи.get(вещь);
                BlockPos p = вещь.getPos();
                float туман = КамераБори.дымка(p.toCenterPos().subtract(камера), камера, он, середина);
                if (р == null || туман >= 0.999f || КамераБори.вырезано(p.toCenterPos().subtract(камера), к, ноги)) continue;
                поза.push();
                поза.translate((double)p.getX() - камера.x, (double)p.getY() - камера.y, (double)p.getZ() - камера.z);
                КамераБори.вДымке(буфер, туман, фон, () -> {
                    try {
                        р.render(вещь, доля, поза, (VertexConsumerProvider)буфер, КамераБори.свет(мир, p, 9), OverlayTexture.DEFAULT_UV);
                    }
                    catch (RuntimeException runtimeException) {
                        renderFailure("block:" + вещь.getType(), runtimeException);
                    }
                });
                поза.pop();
            }
        }
        рисуетСуществ.setRotation(new Quaternionf().rotationYXZ((float)Math.PI - поворот * ((float)Math.PI / 180), -наклон * ((float)Math.PI / 180), 0.0f));
        рисуетСуществ.setRenderShadows(false);
        for (Entity кто : СуществаВОкне.кого()) {
            Vec3d где = кто.getLerpedPos(доля);
            Vec3d серединаКто = где.add(0.0, (double)кто.getHeight() * 0.5, 0.0).subtract(камера);
            float туман = КамераБори.дымка(серединаКто, камера, он, середина);
            // Only blocks are cut away; entities were already visibility-filtered by the server.
            // Actual terrain depth still occludes their geometry, including partial blocks.
            if (туман >= 0.999f) continue;
            int светКто = КамераБори.свет(мир, BlockPos.ofFloored((double)где.x, (double)(где.y + (double)кто.getStandingEyeHeight()), (double)где.z), 9);
            КамераБори.вДымке(буфер, туман, фон, () -> {
                try {
                    renderAsFancy(() -> рисуетСуществ.render(кто, где.x - камера.x, где.y - камера.y, где.z - камера.z, MathHelper.lerp((float)доля, (float)кто.prevYaw, (float)кто.getYaw()), доля, поза, (VertexConsumerProvider)буфер, светКто));
                }
                catch (RuntimeException runtimeException) {
                    renderFailure("entity:" + кто.getType(), runtimeException);
                }
            });
        }
        буфер.draw();
        КамераБори.осадки(игра, мир, камера, доля);
        } finally {
            рисуетСуществ.setRenderShadows(true);
            рисуетСуществ.setRotation(oldRotation);
            DiffuseLighting.enableGuiDepthLighting();
            стопка.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(былаПроекция, былаСортировка);
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Render the authorized companion snapshot into the same depth-tested scene.
     * The cutaway cap is decorative; actual terrain and entities still occlude the model. */
    private static void портрет(MinecraftClient game, LivingEntity actor, Matrix4f projection, Matrix4f view,
                                  Vec3d camera, Vec3d position, float delta, float yaw, float pitch) {
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorter oldSorter = RenderSystem.getVertexSorting();
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        EntityRenderDispatcher dispatcher = game.getEntityRenderDispatcher();
        Quaternionf oldRotation = new Quaternionf(dispatcher.getRotation());
        var buffers = game.getBufferBuilders().getEntityVertexConsumers();
        buffers.draw();
        // Render layers may restore Minecraft's main target. Rebind the private
        // target and viewport without discarding the scene's existing depth.
        картинка.beginWrite(true);
        stack.pushMatrix();
        try {
            RenderSystem.setProjectionMatrix(projection, VertexSorter.BY_DISTANCE);
            stack.set(view);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            DiffuseLighting.disableForLevel();
            dispatcher.setRotation(new Quaternionf().rotationYXZ((float)Math.PI - yaw * ((float)Math.PI / 180), -pitch * ((float)Math.PI / 180), 0.0f));
            dispatcher.setRenderShadows(false);
            int light = свет(МирКопия.ОН, BlockPos.ofFloored(position.x, position.y + actor.getStandingEyeHeight(), position.z), 0);
            renderAsFancy(() -> {
                картинка.beginWrite(true);
                dispatcher.render(actor, position.x - camera.x, position.y - camera.y,
                        position.z - camera.z, MathHelper.lerp(delta, actor.prevYaw, actor.getYaw()), delta,
                        new MatrixStack(), buffers, light);
                // Keep Fancy active through submission, not just vertex collection.
                картинка.beginWrite(true);
                buffers.draw();
            });
        } finally {
            dispatcher.setRenderShadows(true);
            dispatcher.setRotation(oldRotation);
            DiffuseLighting.enableGuiDepthLighting();
            stack.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorter);
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
        }
    }

    // Fabulous renders some layers into a separate target. Our private
    // framebuffer needs the same temporary Fancy mode as vanilla runAsFancy.
    private static void renderAsFancy(Runnable render) {
        if (!MinecraftClient.isFabulousGraphicsOrBetter()) {
            render.run();
            return;
        }
        var option = MinecraftClient.getInstance().options.getGraphicsMode();
        GraphicsMode previous = option.getValue();
        option.setValue(GraphicsMode.FANCY);
        try {
            render.run();
        } finally {
            option.setValue(previous);
        }
    }

    private static void осадки(MinecraftClient игра, МирКопия мир, Vec3d камера, float доля) {
        float сила;
        ОкноБориСостояние с = ОкноБориScreen.состояние;
        float f = сила = с == null ? 0.0f : с.дождь();
        if (сила <= 0.0f) {
            return;
        }
        игра.gameRenderer.getLightmapTextureManager().enable();
        int i = MathHelper.floor((double)камера.x);
        int j = MathHelper.floor((double)камера.y);
        int k = MathHelper.floor((double)камера.z);
        int l = 10;
        int m = -1;
        long тики = Util.getMeasuringTimeMs() / 50L;
        float g = (float)тики + доля;
        Tessellator т = Tessellator.getInstance();
        BufferBuilder б = null;
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.setShader(GameRenderer::getParticleProgram);
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int n = k - l; n <= k + l; ++n) {
            for (int o = i - l; o <= i + l; ++o) {
                Biome место = мир.место(o, j, n);
                int q = мир.верх(o, n);
                if (место == null || !место.hasPrecipitation() || q == Integer.MIN_VALUE) continue;
                int по = (n - k + 16) * 32 + o - i + 16;
                double d = (double)СТРУЙКА_X[по] * 0.5;
                double e = (double)СТРУЙКА_Z[по] * 0.5;
                int r = Math.max(j - l, q);
                int s = Math.max(j + l, q);
                int t = Math.max(q, j);
                if (r == s) continue;
                Random случай = Random.create((long)(o * o * 3121 + o * 45238971 ^ n * n * 418711 + n * 13761));
                p.set(o, r, n);
                Biome.Precipitation что = место.getPrecipitation((BlockPos)p);
                float x1 = (float)((double)o - камера.x - d + 0.5);
                float z1 = (float)((double)n - камера.z - e + 0.5);
                float x2 = (float)((double)o - камера.x + d + 0.5);
                float z2 = (float)((double)n - камера.z + e + 0.5);
                float верх = (float)((double)s - камера.y);
                float низ = (float)((double)r - камера.y);
                double dx = (double)o + 0.5 - камера.x;
                double dz = (double)n + 0.5 - камера.z;
                float даль = (float)Math.sqrt(dx * dx + dz * dz) / (float)l;
                p.set(o, t, n);
                int свет = WorldRenderer.getLightmapCoordinates((BlockRenderView)мир, (BlockPos)p);
                if (что == Biome.Precipitation.RAIN) {
                    if (m != 0) {
                        if (m >= 0) {
                            BufferRenderer.drawWithGlobalProgram((BuiltBuffer)б.end());
                        }
                        m = 0;
                        RenderSystem.setShaderTexture((int)0, (Identifier)ДОЖДЬ);
                        б = т.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
                    }
                    int u = (int)(тики & 0x1FFFFL);
                    int v = o * o * 3121 + o * 45238971 + n * n * 418711 + n * 13761 & 0xFF;
                    float h = 3.0f + случай.nextFloat();
                    float сдвиг = -((float)(u + v) + доля) / 32.0f * h % 32.0f;
                    float а = ((1.0f - даль * даль) * 0.5f + 0.5f) * сила;
                    б.vertex(x1, верх, z1).texture(0.0f, (float)r * 0.25f + сдвиг).color(1.0f, 1.0f, 1.0f, а).light(свет);
                    б.vertex(x2, верх, z2).texture(1.0f, (float)r * 0.25f + сдвиг).color(1.0f, 1.0f, 1.0f, а).light(свет);
                    б.vertex(x2, низ, z2).texture(1.0f, (float)s * 0.25f + сдвиг).color(1.0f, 1.0f, 1.0f, а).light(свет);
                    б.vertex(x1, низ, z1).texture(0.0f, (float)s * 0.25f + сдвиг).color(1.0f, 1.0f, 1.0f, а).light(свет);
                    continue;
                }
                if (что != Biome.Precipitation.SNOW) continue;
                if (m != 1) {
                    if (m >= 0) {
                        BufferRenderer.drawWithGlobalProgram((BuiltBuffer)б.end());
                    }
                    m = 1;
                    RenderSystem.setShaderTexture((int)0, (Identifier)СНЕГ);
                    б = т.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
                }
                float падает = -((float)(тики & 0x1FFL) + доля) / 512.0f;
                float вбок = (float)(случай.nextDouble() + (double)g * 0.01 * (double)((float)случай.nextGaussian()));
                float вниз = (float)(случай.nextDouble() + (double)(g * (float)случай.nextGaussian()) * 0.001);
                float а = ((1.0f - даль * даль) * 0.3f + 0.5f) * сила;
                int небо = ((свет >> 16 & 0xFFFF) * 3 + 240) / 4;
                int факел = ((свет & 0xFFFF) * 3 + 240) / 4;
                б.vertex(x1, верх, z1).texture(0.0f + вбок, (float)r * 0.25f + падает + вниз).color(1.0f, 1.0f, 1.0f, а).light(факел, небо);
                б.vertex(x2, верх, z2).texture(1.0f + вбок, (float)r * 0.25f + падает + вниз).color(1.0f, 1.0f, 1.0f, а).light(факел, небо);
                б.vertex(x2, низ, z2).texture(1.0f + вбок, (float)s * 0.25f + падает + вниз).color(1.0f, 1.0f, 1.0f, а).light(факел, небо);
                б.vertex(x1, низ, z1).texture(0.0f + вбок, (float)s * 0.25f + падает + вниз).color(1.0f, 1.0f, 1.0f, а).light(факел, небо);
            }
        }
        if (m >= 0) {
            BufferRenderer.drawWithGlobalProgram((BuiltBuffer)б.end());
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask((boolean)true);
        игра.gameRenderer.getLightmapTextureManager().disable();
    }

    private static int свет(МирКопия мир, BlockPos p, int неТемнее) {
        return LightmapTextureManager.pack((int)Math.max(мир.getLightLevel(LightType.BLOCK, p), неТемнее), (int)мир.getLightLevel(LightType.SKY, p));
    }

    private static boolean вырезано(Vec3d т, Vec3d к, float ноги) {
        double l2 = к.lengthSquared();
        if (!emergencyCut || l2 < 1.0E-4 || т.y <= (double)(ноги + 1.05f)) {
            return false;
        }
        double t = т.dotProduct(к) / l2;
        return t > 0.0 && t < 1.0 - (double)0.45f / Math.sqrt(l2) && т.distanceTo(к.multiply(t)) < 0.95;
    }

    private static void вставить(DrawContext g, MinecraftClient игра, int x1, int y1, int x2, int y2) {
        float gs = (float)игра.getWindow().getScaleFactor();
        float ax = (float)x1 / gs;
        float ay = (float)y1 / gs;
        float bx = (float)x2 / gs;
        float by = (float)y2 / gs;
        Matrix4f m = g.getMatrices().peek().getPositionMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture((int)0, (int)картинка.getColorAttachment());
        BufferBuilder б = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        б.vertex(m, ax, ay, 0.0f).texture(0.0f, 1.0f);
        б.vertex(m, ax, by, 0.0f).texture(0.0f, 0.0f);
        б.vertex(m, bx, by, 0.0f).texture(1.0f, 0.0f);
        б.vertex(m, bx, ay, 0.0f).texture(1.0f, 1.0f);
        BufferRenderer.drawWithGlobalProgram((BuiltBuffer)б.end());
        RenderSystem.enableDepthTest();
    }

    static {
        ЗЕМЛЯ = new float[]{0.07f, 0.06f, 0.055f};
        ДОЖДЬ = Identifier.ofVanilla((String)"textures/environment/rain.png");
        СНЕГ = Identifier.ofVanilla((String)"textures/environment/snow.png");
        СТРУЙКА_X = new float[1024];
        СТРУЙКА_Z = new float[1024];
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = j - 16;
                float g = i - 16;
                float h = MathHelper.sqrt((float)(f * f + g * g));
                КамераБори.СТРУЙКА_X[i << 5 | j] = -g / h;
                КамераБори.СТРУЙКА_Z[i << 5 | j] = f / h;
            }
        }
        СЕТКИ = new Long2ObjectOpenHashMap<>();
        база = Float.NaN;
        небо = Float.NaN;
        КАМЕРА_ЧАСТИЦ = new КамераЧастиц();
    }

    @Environment(value=EnvType.CLIENT)
    private record Сетка(VertexBuffer[] слои, List<BlockEntity> вещи) {
    }

    @Environment(value=EnvType.CLIENT)
    private static final class КамераЧастиц
    extends Camera {
        private КамераЧастиц() {
        }

        void поставить(Vec3d где, float поворот, float наклон) {
            this.setPos(где);
            this.setRotation(поворот, наклон);
        }
    }
}

