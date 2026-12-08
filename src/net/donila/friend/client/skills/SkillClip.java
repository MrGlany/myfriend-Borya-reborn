/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;

@Environment(value=EnvType.CLIENT)
final class SkillClip {
    final int fps;
    final int кадров;
    final int удар;
    final int замер;
    final float[][] меч;
    final float эx;
    final float эy;
    final float эw;
    final float эh;
    final boolean[] эффект;
    final boolean под;

    private SkillClip(JsonObject д) {
        int k;
        this.fps = д.get("fps").getAsInt();
        this.кадров = д.get("кадров").getAsInt();
        if (fps < 1 || fps > 240 || кадров < 1 || кадров > 4096)
            throw new IllegalArgumentException("Invalid skill animation dimensions");
        JsonElement у = д.get("удар");
        this.удар = у == null || у.isJsonNull() ? Integer.MAX_VALUE : у.getAsInt();
        JsonArray м = д.getAsJsonArray("меч");
        if (м == null || м.size() != кадров) throw new IllegalArgumentException("Invalid skill frame count");
        this.меч = new float[this.кадров][7];
        for (int i = 0; i < this.кадров; ++i) {
            JsonArray к = м.get(i).getAsJsonArray();
            if (к.size() != 7) throw new IllegalArgumentException("Invalid skill frame geometry");
            for (int j = 0; j < 7; ++j) {
                this.меч[i][j] = finite(к.get(j));
            }
        }
        this.эффект = new boolean[this.кадров];
        JsonElement э = д.get("эффекты");
        if (э != null && э.isJsonObject()) {
            JsonObject о = э.getAsJsonObject();
            this.эx = finite(о.get("x"));
            this.эy = finite(о.get("y"));
            this.эw = finite(о.get("w"));
            this.эh = finite(о.get("h"));
            for (JsonElement k2 : о.getAsJsonArray("кадры")) {
                int i = k2.getAsInt();
                if (i < 0 || i >= this.кадров) continue;
                this.эффект[i] = true;
            }
            this.под = о.get("под").getAsBoolean();
        } else {
            this.эh = 0.0f;
            this.эw = 0.0f;
            this.эy = 0.0f;
            this.эx = 0.0f;
            this.под = false;
        }
        int n = this.кадров;
        for (k = n - 1; k > 0 && SkillClip.одинаковы(this.меч[k - 1], this.меч[n - 1]); --k) {
        }
        for (int i = n - 1; i >= 0; --i) {
            if (!this.эффект[i]) continue;
            k = Math.max(k, i + 1);
            break;
        }
        this.замер = Math.min(k, n - 1);
    }

    private static boolean одинаковы(float[] а, float[] б) {
        for (int j = 0; j < 7; ++j) {
            if (!((double)Math.abs(а[j] - б[j]) >= 0.001)) continue;
            return false;
        }
        return true;
    }

    static SkillClip загрузить(ResourceManager ресурсы) {
        try {
            Optional<Resource> r = ресурсы.getResource(McFriend.id("skills/clip.json"));
            if (r.isEmpty()) {
                return null;
            }
            try (InputStream in = r.get().getInputStream()) {
                return SkillClip.прочитать(in);
            }
        }
        catch (Exception беда) {
            McFriend.LOGGER.warn("Навыки: удар меча не прочитался — {}", беда.toString());
            return null;
        }
    }

    static SkillClip прочитать(InputStream in) throws java.io.IOException {
        final int max = 1024 * 1024;
        byte[] bytes = in.readNBytes(max + 1);
        if (bytes.length > max) throw new java.io.IOException("Skill animation exceeds size limit");
        return new SkillClip(JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject());
    }

    private static float finite(JsonElement element) {
        float value = element.getAsFloat();
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Invalid skill animation value");
        return value;
    }

    static Разбор разобрать(double[] т) {
        double ux = т[2] - т[0];
        double uy = т[3] - т[1];
        double vx = т[4] - т[0];
        double vy = т[5] - т[1];
        double з = Math.signum(ux * vy - uy * vx);
        return new Разбор(т[0] + (ux + vx) / 2.0, т[1] + (uy + vy) / 2.0, Math.atan2(uy, ux), Math.hypot(ux, uy), Math.hypot(vx, vy), з == 0.0 ? 1.0 : з);
    }

    static double[] собрать(Разбор р) {
        double c = Math.cos(р.a());
        double s = Math.sin(р.a());
        double ux = c * р.su();
        double uy = s * р.su();
        double vx = -s * р.sv() * р.зерк();
        double vy = c * р.sv() * р.зерк();
        double x0 = р.x() - (ux + vx) / 2.0;
        double y0 = р.y() - (uy + vy) / 2.0;
        return new double[]{x0, y0, x0 + ux, y0 + uy, x0 + vx, y0 + vy};
    }

    static Разбор смешать(Разбор а, Разбор б, double e) {
        double да = ((б.a() - а.a() + Math.PI) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2) - Math.PI;
        return new Разбор(а.x() + (б.x() - а.x()) * e, а.y() + (б.y() - а.y()) * e, а.a() + да * e, а.su() + (б.su() - а.su()) * e, а.sv() + (б.sv() - а.sv()) * e, e < 0.5 ? а.зерк() : б.зерк());
    }

    @Environment(value=EnvType.CLIENT)
    record Разбор(double x, double y, double a, double su, double sv, double зерк) {
    }
}

