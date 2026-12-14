/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.client.Heads;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Aim;
import net.donila.friend.face.Clip;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Face;
import net.donila.friend.face.Faced;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(value=EnvType.CLIENT)
public class FaceLayer<T extends LivingEntity, M extends BipedEntityModel<T>>
extends FeatureRenderer<T, M> {
    private static final Identifier EYES = McFriend.id("textures/entity/peeper_eyes.png");
    private static final Identifier VEIN = McFriend.id("textures/entity/vein.png");
    private static final float ВЕНА_X = 2.4f;
    private static final float ВЕНА_Y = -6.4f;
    private static final float ВЕНА_РАЗМЕР = 1.6f;
    private static final double CANVAS_W = 900.0;
    private static final double CANVAS_H = 420.0;
    private static final float FACE_Z = -4.0f;
    private static final float FACE_MID_Y = -4.0f;
    private static final float PUPIL_AHEAD = 0.1f;
    private static final float ШОВ = 0.5f;
    private static final float SHEET = 256.0f;
    private static final float WHITE_U = 0.0f;
    private static final float WHITE_V = 0.0f;
    private static final float WHITE_W = 176.0f;
    private static final float WHITE_H = 252.0f;
    private static final float PUPIL_U = 176.0f;
    private static final float PUPIL_V = 0.0f;
    private static final float PUPIL_W = 80.0f;
    private static final float PUPIL_H = 80.0f;
    private static final float GLINT_U = 176.0f;
    private static final float GLINT_V = 80.0f;
    private static final float GLINT_W = 40.0f;
    private static final float GLINT_H = 40.0f;
    private static final float БЛИК_ВПЕРЁД = 0.05f;
    private static volatile boolean lasers;
    private static final float LASER = 640.0f;
    private static final double НАПЛЫВ = 40.0;
    private static final double СЖАТИЕ = 0.05;

    public static void lasers(boolean on) {
        lasers = on;
    }

    public FaceLayer(FeatureRendererContext<T, M> parent) {
        super(parent);
    }

    public void render(MatrixStack pose, VertexConsumerProvider buffers, int packedLight, T who, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        BoryaEntity боря;
        float м;
        int e;
        Faced лицастый;
        block20: {
            block19: {
                if (!(who instanceof Faced)) break block19;
                лицастый = (Faced)who;
                if (!who.isInvisible()) break block20;
            }
            return;
        }
        Eyes глаза = лицастый.eyes();
        Face face = глаза.face();
        if (face == null) {
            return;
        }
        double scale = (double)face.spread() / 900.0;
        int light = 0xF000F0;
        float blink = глаза.blinkAmount();
        if (who instanceof BoryaEntity cat && cat.catnipSceneTick()>0)
            blink=Math.max(blink,net.donila.friend.entity.CatnipScene.eyelids(cat.catnipSceneTick()+partialTick));
        VertexConsumer buffer = buffers.getBuffer(RenderLayer.getEntityCutoutNoCull((Identifier)EYES));
        pose.push();
        ((BipedEntityModel)this.getContextModel()).head.rotate(pose);
        MatrixStack.Entry spot = pose.peek();
        Clip.Rect[] гдеГлаз = new Clip.Rect[2];
        Clip.Rect[] гдеЗрачок = new Clip.Rect[2];
        Vec3d точка = new Vec3d((double)face.aimX(), (double)face.aimY(), (double)face.aimZ());
        int кто = глаза.цельКто();
        if (face.aiming() && кто >= 0) {
            Vec3d голова;
            Entity зверь = who.getWorld().getEntityById(кто);
            Vec3d vec3d = голова = зверь == null ? null : Heads.где(зверь, partialTick);
            if (голова != null) {
                точка = голова;
            }
        }
        float[] цельЛ = this.куда(who, face, точка, true, partialTick, headPitch);
        float[] цельП = this.куда(who, face, точка, false, partialTick, headPitch);
        глаза.вестиЗрачки(цельЛ[0], цельЛ[1], цельП[0], цельП[1], face.eyeSpeed(), face.sweep());
        глаза.вестиРазмер(face.pupilW(), face.pupilH(), face.pupilTime());
        глаза.вестиВеки(face, face.lidTime());
        глаза.вестиВыходку(face);
        глаза.вестиПлавание(face);
        for (e = 0; e < 2; ++e) {
            Ступенька ступенька;
            boolean left = e == 0;
            Clip.Rect eye = face.eye(left);
            float up = Math.min(100.0f, глаза.векоВерх(left) + глаза.выходкаВерх(left) + blink);
            float upTilt = глаза.наклонВерх(left) + глаза.выходкаНаклонВерх(left);
            float down = глаза.векоНиз(left) + глаза.выходкаНиз(left);
            float downTilt = глаза.наклонНиз(left) + глаза.выходкаНаклонНиз(left);
            double вылет = scale > 0.0 ? (double)face.flare() / scale : 0.0;
            float ходХ = глаза.зрачокХ(left) + (глаза.плаваниеВбок() + глаза.выходкаВбок()) * face.sweep();
            if (face.aiming()) {
                ходХ = FaceLayer.зажать(ходХ, face);
            }
            float ходУ = глаза.зрачокУ(left) + (глаза.плаваниеВвысь() + глаза.выходкаВвысь()) * face.sweep();
            float щель = глаза.выходкаЩель();
            float зрачокШ = глаза.ширинаЗрачка() + (28.0f - глаза.ширинаЗрачка()) * щель;
            float зрачокВ = глаза.высотаЗрачка() + (293.0f - глаза.высотаЗрачка()) * щель;
            float шире = 1.0f + 0.35f * глаза.выходкаШире();
            Clip.Rect pupil = Clip.pupil(eye, ходХ, ходУ, зрачокШ *= шире, зрачокВ *= шире, вылет * (double)face.reach(), left);
            гдеГлаз[e] = eye;
            гдеЗрачок[e] = pupil;
            List<Clip.Point> window = Clip.window(eye, up, upTilt, down, downTilt);
            double запас = eye.h() * 0.5 / 100.0;
            List<Clip.Point> окноЗрачка = FaceLayer.дляЗрачка(window, Clip.window(eye, up - 0.5f, upTilt, down - 0.5f, downTilt), запас);
            if (window.size() < 3) continue;
            float back = -4.0f - face.ahead();
            float z = back - face.thick();
            float zУступа = z - face.bump();
            this.fan(spot, buffer, window, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, face.lift(), z, light);
            double кромка = left ? eye.x() : eye.right();
            List<Clip.Point> крыло = List.of();
            List<Clip.Point> крылоЗрачка = List.of();
            if (вылет > 0.0 && face.flareH() > 0.0f) {
                Clip.Rect сбоку = new Clip.Rect(left ? кромка - вылет : кромка, eye.midY() - (double)(face.flareH() / 2.0f), вылет, face.flareH());
                крыло = Clip.window(сбоку, eye, up, upTilt, down, downTilt);
                крылоЗрачка = FaceLayer.дляЗрачка(крыло, Clip.window(сбоку, eye, up - 0.5f, upTilt, down - 0.5f, downTilt), запас);
            }
            Ступенька ступенька2 = ступенька = крыло.size() >= 3 ? new Ступенька(кромка, eye.midY() - (double)(face.flareH() / 2.0f), eye.midY() + (double)(face.flareH() / 2.0f), face.rimWhole()) : null;
            if (face.thick() > 0.0f) {
                this.rim(spot, buffer, window, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, face.lift(), z, back, light, pupil, face.rimPupil(), z - 0.1f, ступенька);
            }
            if (крыло.size() >= 3) {
                this.fan(spot, buffer, крыло, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, face.lift(), z, light);
                this.rim(spot, buffer, крыло, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, face.lift(), z, back, light, кромка, pupil, face.rimPupil(), z - 0.1f, null);
            }
            double верх = eye.midY() - (double)(face.band() / 2.0f);
            double низ = eye.midY() + (double)(face.band() / 2.0f);
            Clip.Rect линза = new Clip.Rect(pupil.x() - (double)face.lensPad(), pupil.y() - (double)face.lensPad(), pupil.w() + (double)(2.0f * face.lensPad()), pupil.h() + (double)(2.0f * face.lensPad()));
            boolean поднимаем = face.bump() > 0.0f;
            List<Clip.Point> уступ = List.of();
            List<Clip.Point> уступНаВылете = List.of();
            if (поднимаем && face.lensPupil()) {
                уступ = Clip.inside(window, линза);
                уступНаВылете = Clip.inside(крыло, линза);
            } else if (поднимаем && face.band() > 0.0f) {
                уступ = Clip.strip(window, верх, низ);
            }
            this.поднять(spot, buffer, уступ, eye, scale, face.lift(), zУступа, z, light, pupil, face.rimPupil(), zУступа - 0.1f);
            this.поднять(spot, buffer, уступНаВылете, eye, scale, face.lift(), zУступа, z, light, pupil, face.rimPupil(), zУступа - 0.1f);
            if (face.lensPupil() && поднимаем) {
                this.зрачокНа(spot, buffer, Clip.inside(окноЗрачка, pupil), pupil, scale, face.lift(), zУступа - 0.1f, light);
                this.зрачокНа(spot, buffer, Clip.inside(крылоЗрачка, pupil), pupil, scale, face.lift(), zУступа - 0.1f, light);
                this.блики(spot, buffer, окноЗрачка, крылоЗрачка, pupil, face, scale, zУступа - 0.1f - 0.05f, light);
                continue;
            }
            this.зрачокНа(spot, buffer, Clip.inside(крылоЗрачка, pupil), pupil, scale, face.lift(), z - 0.1f, light);
            List<Clip.Point> seen = Clip.inside(окноЗрачка, pupil);
            if (seen.size() < 3) continue;
            if (уступ.isEmpty()) {
                this.fan(spot, buffer, seen, pupil, 176.0f, 0.0f, 80.0f, 80.0f, scale, face.lift(), z - 0.1f, light);
                this.блики(spot, buffer, окноЗрачка, крылоЗрачка, pupil, face, scale, z - 0.1f - 0.05f, light);
                continue;
            }
            this.зрачокНа(spot, buffer, Clip.strip(seen, верх, низ), pupil, scale, face.lift(), zУступа - 0.1f, light);
            this.зрачокНа(spot, buffer, Clip.above(seen, верх), pupil, scale, face.lift(), z - 0.1f, light);
            this.зрачокНа(spot, buffer, Clip.below(seen, низ), pupil, scale, face.lift(), z - 0.1f, light);
            this.блики(spot, buffer, окноЗрачка, крылоЗрачка, pupil, face, scale, zУступа - 0.1f - 0.05f, light);
        }
        if (lasers) {
            for (e = 0; e < 2; ++e) {
                if (гдеГлаз[e] == null) continue;
                this.laser(spot, buffers, гдеГлаз[e], гдеЗрачок[e], scale, face.lift(), -4.0f - face.ahead() - face.thick(), face.sweep(), e == 0);
            }
        }
        if (who instanceof BoryaEntity && (м = (боря = (BoryaEntity)who).венаМасштаб()) > 0.0f) {
            this.вена(spot, buffers, м);
        }
        pose.pop();
    }

    private void вена(MatrixStack.Entry spot, VertexConsumerProvider buffers, float масштаб) {
        VertexConsumer buffer = buffers.getBuffer(RenderLayer.getEntityCutoutNoCull((Identifier)VEIN));
        float h = 1.6f * масштаб / 2.0f;
        float z = -0.28875f;
        float x0 = (2.4f - h) / 16.0f;
        float x1 = (2.4f + h) / 16.0f;
        float y0 = (-6.4f - h) / 16.0f;
        float y1 = (-6.4f + h) / 16.0f;
        int light = 0xF000F0;
        buffer.vertex(spot, x0, y0, z).color(-1).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot, 0.0f, 0.0f, -1.0f);
        buffer.vertex(spot, x0, y1, z).color(-1).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot, 0.0f, 0.0f, -1.0f);
        buffer.vertex(spot, x1, y1, z).color(-1).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot, 0.0f, 0.0f, -1.0f);
        buffer.vertex(spot, x1, y0, z).color(-1).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot, 0.0f, 0.0f, -1.0f);
    }

    private static List<Clip.Point> дляЗрачка(List<Clip.Point> строгое, List<Clip.Point> вольное, double запас) {
        if (строгое.size() < 3 || вольное.size() < 3) {
            return строгое;
        }
        double верх = Double.MAX_VALUE;
        double низ = -1.7976931348623157E308;
        for (Clip.Point т : строгое) {
            верх = Math.min(верх, т.y());
            низ = Math.max(низ, т.y());
        }
        List<Clip.Point> out = Clip.below(вольное, верх - запас);
        return (out = Clip.above(out, низ + запас)).size() < 3 ? строгое : out;
    }

    private static double размерБлика(double ширинаЗрачка, double высотаЗрачка, Face лицо) {
        double доля = (ширинаЗрачка - (double)лицо.glintFrom()) / 40.0;
        if (доля <= 0.0 || лицо.glintSize() <= 0.0f) {
            return 0.0;
        }
        double размер = ширинаЗрачка * (double)лицо.glintSize() / 100.0 * Math.min(1.0, доля);
        return Math.min(размер, Math.min(ширинаЗрачка, высотаЗрачка) * 0.8);
    }

    private static Clip.Rect блик(Clip.Rect зрачок, double размер, Face лицо, boolean дальний) {
        double вбок = лицо.glintX() * (float)(дальний ? -1 : 1);
        double ввысь = лицо.glintY() * (float)(дальний ? -1 : 1);
        double сx = зрачок.midX() + вбок * (зрачок.w() - размер) / 2.0;
        double сy = зрачок.midY() + ввысь * (зрачок.h() - размер) / 2.0;
        return new Clip.Rect(сx - размер / 2.0, сy - размер / 2.0, размер, размер);
    }

    private void блики(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> окно, List<Clip.Point> крыло, Clip.Rect зрачок, Face лицо, double scale, float z, int light) {
        double[] dArray;
        double размер = FaceLayer.размерБлика(зрачок.w(), зрачок.h(), лицо);
        if (размер <= 0.0) {
            return;
        }
        if (лицо.glintSecond() > 0.0f) {
            double[] dArray2 = new double[2];
            dArray2[0] = размер;
            dArray = dArray2;
            dArray2[1] = размер * (double)лицо.glintSecond() / 100.0;
        } else {
            double[] dArray3 = new double[1];
            dArray = dArray3;
            dArray3[0] = размер;
        }
        double[] размеры = dArray;
        for (int i = 0; i < размеры.length; ++i) {
            if (размеры[i] <= 0.0) continue;
            Clip.Rect где = FaceLayer.блик(зрачок, размеры[i], лицо, i == 1);
            this.fan(spot, buffer, Clip.inside(окно, где), где, 176.0f, 80.0f, 40.0f, 40.0f, scale, лицо.lift(), z, light);
            this.fan(spot, buffer, Clip.inside(крыло, где), где, 176.0f, 80.0f, 40.0f, 40.0f, scale, лицо.lift(), z, light);
        }
    }

    private void fan(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> poly, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float z, int light) {
        for (int i = 2; i < poly.size(); ++i) {
            this.put(spot, buffer, poly.get(0), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(spot, buffer, poly.get(i - 1), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(spot, buffer, poly.get(i), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(spot, buffer, poly.get(i), from, u0, v0, uw, vh, scale, lift, z, light);
        }
    }

    private float[] куда(T who, Face face, Vec3d точка, boolean left, float partialTick, float headPitch) {
        if (!face.aiming()) {
            return new float[]{face.pupilX(), face.pupilY()};
        }
        float[] углы = Aim.pupil(MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevX, (double)who.getX()), MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevY, (double)who.getY()) + 1.501, MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevZ, (double)who.getZ()), точка.x, точка.y, точка.z, MathHelper.lerpAngleDegrees((float)partialTick, (float)((LivingEntity)who).prevHeadYaw, (float)((LivingEntity)who).headYaw), headPitch, face.eyeSideX(left), face.eyeSideY(left), face.sweep());
        return new float[]{FaceLayer.зажать(углы[0], face), углы[1]};
    }

    private static float зажать(float вбок, Face face) {
        float предел = face.pupilReach() * face.sweep();
        return Math.max(-предел, Math.min(предел, вбок));
    }

    private static double загнуть(double что, double от, double до) {
        if (что < от) {
            return от + (от - что) * 0.05;
        }
        if (что > до) {
            return до - (что - до) * 0.05;
        }
        return что;
    }

    private void laser(MatrixStack.Entry spot, VertexConsumerProvider buffers, Clip.Rect eye, Clip.Rect pupil, double scale, float lift, float z, float sweep, boolean left) {
        double вбок = sweep > 0.0f ? (pupil.midX() - eye.midX()) / (double)sweep : 0.0;
        double ввысь = sweep > 0.0f ? (eye.midY() - pupil.midY()) / (double)sweep : 0.0;
        double a = Math.toRadians(вбок);
        double b = Math.toRadians(ввысь);
        float dx = (float)(Math.sin(a) * Math.cos(b));
        float dy = (float)(-Math.sin(b));
        float dz = (float)(-Math.cos(a) * Math.cos(b));
        float x0 = (float)((pupil.midX() - 450.0) * scale);
        float y0 = (float)((pupil.midY() - 210.0) * scale) + -4.0f - lift;
        VertexConsumer lines = buffers.getBuffer(RenderLayer.getLines());
        int r = left ? 255 : 64;
        int g = left ? 64 : 255;
        lines.vertex(spot, x0 / 16.0f, y0 / 16.0f, z / 16.0f).color(r, g, 64, 255).normal(spot, dx, dy, dz);
        lines.vertex(spot, (x0 + dx * 640.0f) / 16.0f, (y0 + dy * 640.0f) / 16.0f, (z + dz * 640.0f) / 16.0f).color(r, g, 64, 255).normal(spot, dx, dy, dz);
    }

    private void поднять(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> кусок, Clip.Rect eye, double scale, float lift, float верх, float низ, int light, Clip.Rect зрачок, boolean зрачкомТоже, float передЗрачка) {
        if (кусок.size() < 3) {
            return;
        }
        this.fan(spot, buffer, кусок, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, lift, верх, light);
        this.rim(spot, buffer, кусок, eye, 0.0f, 0.0f, 176.0f, 252.0f, scale, lift, верх, низ, light, зрачок, зрачкомТоже, передЗрачка, null);
    }

    private void зрачокНа(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> кусок, Clip.Rect pupil, double scale, float lift, float z, int light) {
        if (кусок.size() >= 3) {
            this.fan(spot, buffer, кусок, pupil, 176.0f, 0.0f, 80.0f, 80.0f, scale, lift, z, light);
        }
    }

    private void rim(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> poly, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float front, float back, int light, Clip.Rect зрачок, boolean зрачкомТоже, float передЗрачка, Ступенька ступенька) {
        this.rim(spot, buffer, poly, from, u0, v0, uw, vh, scale, lift, front, back, light, Double.NaN, зрачок, зрачкомТоже, передЗрачка, ступенька);
    }

    private void rim(MatrixStack.Entry spot, VertexConsumer buffer, List<Clip.Point> poly, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float front, float back, int light, double пропустить, Clip.Rect зрачок, boolean зрачкомТоже, float передЗрачка, Ступенька ступенька) {
        for (int i = 0; i < poly.size(); ++i) {
            double[] кусок;
            double dy;
            Clip.Point a = poly.get(i);
            Clip.Point b = poly.get((i + 1) % poly.size());
            double dx = b.x() - a.x();
            double длина = Math.hypot(dx, dy = b.y() - a.y());
            if (длина < 1.0E-6 || !Double.isNaN(пропустить) && Math.abs(a.x() - пропустить) < 1.0E-6 && Math.abs(b.x() - пропустить) < 1.0E-6) continue;
            float nx = (float)(dy / длина);
            float ny = (float)(-dx / длина);
            if (ступенька != null && Math.abs(a.x() - ступенька.кромка()) < 1.0E-6 && Math.abs(b.x() - ступенька.кромка()) < 1.0E-6) {
                this.ступенькой(spot, buffer, a, b, ступенька, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny, зрачок, зрачкомТоже, передЗрачка);
                continue;
            }
            double[] dArray = кусок = зрачкомТоже && зрачок != null ? Clip.onSegment(a, b, зрачок) : null;
            if (кусок == null) {
                this.стенка(spot, buffer, a, b, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                continue;
            }
            Clip.Point с0 = Clip.along(a, b, кусок[0]);
            Clip.Point с1 = Clip.along(a, b, кусок[1]);
            if (кусок[0] > 1.0E-6) {
                this.стенка(spot, buffer, a, с0, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
            }
            this.стенка(spot, buffer, с0, с1, зрачок, 176.0f, 0.0f, 80.0f, 80.0f, scale, lift, передЗрачка, back, light, nx, ny);
            if (!(кусок[1] < 0.999999)) continue;
            this.стенка(spot, buffer, с1, b, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
        }
    }

    private void ступенькой(MatrixStack.Entry spot, VertexConsumer buffer, Clip.Point a, Clip.Point b, Ступенька с, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float front, float back, int light, float nx, float ny, Clip.Rect зрачок, boolean зрачкомТоже, float передЗрачка) {
        double[] полоса = Clip.band(a, b, с.верх(), с.низ());
        for (double[] край : new double[][]{{0.0, полоса[0]}, {полоса[1], 1.0}}) {
            double[] накрыт;
            if (край[1] - край[0] < 1.0E-6) continue;
            Clip.Point п0 = Clip.along(a, b, край[0]);
            Clip.Point п1 = Clip.along(a, b, край[1]);
            double[] dArray = накрыт = зрачкомТоже && зрачок != null ? Clip.onSegment(п0, п1, зрачок) : null;
            if (накрыт == null) {
                this.стенка(spot, buffer, п0, п1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                continue;
            }
            if (с.целиком()) {
                if (Clip.wholeOn(п0, п1, зрачок)) {
                    this.стенка(spot, buffer, п0, п1, зрачок, 176.0f, 0.0f, 80.0f, 80.0f, scale, lift, передЗрачка, back, light, nx, ny);
                    continue;
                }
                this.стенка(spot, buffer, п0, п1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                continue;
            }
            Clip.Point с0 = Clip.along(п0, п1, накрыт[0]);
            Clip.Point с1 = Clip.along(п0, п1, накрыт[1]);
            if (накрыт[0] > 1.0E-6) {
                this.стенка(spot, buffer, п0, с0, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
            }
            this.стенка(spot, buffer, с0, с1, зрачок, 176.0f, 0.0f, 80.0f, 80.0f, scale, lift, передЗрачка, back, light, nx, ny);
            if (!(накрыт[1] < 0.999999)) continue;
            this.стенка(spot, buffer, с1, п1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
        }
    }

    private void стенка(MatrixStack.Entry spot, VertexConsumer buffer, Clip.Point a, Clip.Point b, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float front, float back, int light, float nx, float ny) {
        if (Math.hypot(b.x() - a.x(), b.y() - a.y()) < 1.0E-6) {
            return;
        }
        double вглубь = 0.04 * Math.min(from.w(), from.h());
        Clip.Point аГлубже = new Clip.Point(a.x() - (double)nx * вглубь, a.y() - (double)ny * вглубь);
        Clip.Point бГлубже = new Clip.Point(b.x() - (double)nx * вглубь, b.y() - (double)ny * вглубь);
        this.put(spot, buffer, a, a, from, u0, v0, uw, vh, scale, lift, front, light, nx, ny, 0.0f);
        this.put(spot, buffer, b, b, from, u0, v0, uw, vh, scale, lift, front, light, nx, ny, 0.0f);
        this.put(spot, buffer, b, бГлубже, from, u0, v0, uw, vh, scale, lift, back, light, nx, ny, 0.0f);
        this.put(spot, buffer, a, аГлубже, from, u0, v0, uw, vh, scale, lift, back, light, nx, ny, 0.0f);
    }

    private void put(MatrixStack.Entry spot, VertexConsumer buffer, Clip.Point point, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float z, int light) {
        this.put(spot, buffer, point, point, from, u0, v0, uw, vh, scale, lift, z, light, 0.0f, 0.0f, -1.0f);
    }

    private void put(MatrixStack.Entry spot, VertexConsumer buffer, Clip.Point место, Clip.Point откуда, Clip.Rect from, float u0, float v0, float uw, float vh, double scale, float lift, float z, int light, float nx, float ny, float nz) {
        float x = (float)((место.x() - 450.0) * scale);
        float y = (float)((место.y() - 210.0) * scale) + -4.0f - lift;
        double ux = FaceLayer.загнуть(откуда.x(), from.x(), from.right());
        double uy = FaceLayer.загнуть(откуда.y(), from.y(), from.bottom());
        float u = (u0 + (float)((ux - from.x()) / from.w()) * uw) / 256.0f;
        float v = (v0 + (float)((uy - from.y()) / from.h()) * vh) / 256.0f;
        buffer.vertex(spot, x / 16.0f, y / 16.0f, z / 16.0f).color(-1).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot, nx, ny, nz);
    }

    @Environment(value=EnvType.CLIENT)
    private record Ступенька(double кромка, double верх, double низ, boolean целиком) {
    }
}

