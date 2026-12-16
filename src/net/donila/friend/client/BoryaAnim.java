package net.donila.friend.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

/**
 * Маленький проигрыватель анимаций в формате Bedrock (тот, что экспортирует
 * Blockbench). PlayerAnimator для Бори не подходит — он умеет только игроков,
 * а Боря это PathAwareEntity.
 *
 * Файл: assets/mcfriend/animations/borya.animations.json
 * Кости называются как части ванильной модели игрока: head, body, rightArm,
 * leftArm, rightLeg, leftLeg. Значения — градусы Bedrock: [x, y, z].
 * В модели: pitch = -x, yaw = -y, roll = z.
 *
 * Клипы: idle (дыхание, всегда), walk (по фазе limbSwing), attack (меч),
 * mine (кирка/топор/лопата), swim (гребки, на случай воды).
 */
@Environment(value = EnvType.CLIENT)
final class BoryaAnim {
    private static final Identifier ФАЙЛ = McFriend.id("animations/borya.animations.json");
    private static final Map<String, Клип> КЛИПЫ = new HashMap<>();
    private static boolean загружено;

    private BoryaAnim() {
    }

    private record Кадр(float время, float x, float y, float z) {
    }

    private record Клип(float длина, boolean цикл, Map<String, Кость> кости) {
    }

    private record Кость(List<Кадр> поворот, List<Кадр> смещение) {
    }

    /**
     * Вызывается из BoryaModel#setAngles после ванильных поз.
     * walk/attack/mine заменяют повороты костей, idle добавляется сверху.
     */
    static void применить(PlayerEntityModel<?> модель, WalkerEntity кто, float возраст, float доля, float шаг, float размах) {
        if (кто.isSleeping()) {
            return;
        }
        BoryaAnim.загрузить();
        if (КЛИПЫ.isEmpty()) {
            return;
        }
        // Плавание: клип «swim» в файле анимаций был, но его никто не
        // запрашивал — Боря плыл стоя, с обычными руками и ногами.
        if (кто.isInSwimmingPose() || кто.isSwimming()) {
            Клип плавание = КЛИПЫ.get("swim");
            if (плавание != null) {
                BoryaAnim.наложить(модель, плавание, возраст / 20.0f, 1.0f, true);
                return;
            }
        }
        // The renderer interpolates the swing between simulation ticks. The
        // detached preview has the same previous/current pair as the live mob.
        float прогресс = SwingPose.phase(кто.getHandSwingProgress(доля));
        ItemStack рука = кто.getStackInHand(кто.preferredHand == net.minecraft.util.Hand.OFF_HAND
                ? net.minecraft.util.Hand.OFF_HAND : net.minecraft.util.Hand.MAIN_HAND);
        String особый = null;
        if (прогресс > 0.0f && !рука.isEmpty()) {
            if (рука.isIn(ItemTags.SWORDS)) {
                особый = "attack";
            } else if (рука.isIn(ItemTags.PICKAXES) || рука.isIn(ItemTags.AXES) || рука.isIn(ItemTags.SHOVELS)) {
                особый = "mine";
            }
        }
        if (особый != null) {
            Клип клип = КЛИПЫ.get(особый);
            if (клип != null) {
                BoryaAnim.наложить(модель, клип, прогресс * клип.длина(), SwingPose.weight(прогресс), true, true,
                        кто.preferredHand == net.minecraft.util.Hand.OFF_HAND);
            }
            return;
        }
        float весХодьбы = Math.min(1.0f, размах * 2.2f);
        if (весХодьбы > 0.02f) {
            Клип ходьба = КЛИПЫ.get("walk");
            if (ходьба != null) {
                float фаза = шаг * 0.6662f / 6.2831855f;
                фаза -= (float)Math.floor(фаза);
                BoryaAnim.наложить(модель, ходьба, фаза * ходьба.длина(), весХодьбы, true);
            }
        }
        Клип покой = КЛИПЫ.get("idle");
        if (покой != null) {
            BoryaAnim.наложить(модель, покой, возраст / 20.0f, 1.0f - весХодьбы * 0.6f, false);
        }
    }

    /**
     * @param замена true — подменить ванильный поворот (ходьба, удары),
     *               false — добавить к ванильному (дыхание).
     * @param вес    степень влияния клипа, 0..1.
     */
    private static void наложить(PlayerEntityModel<?> модель, Клип клип, float t, float вес, boolean замена) {
        наложить(модель, клип, t, вес, замена, false, false);
    }

    private static void наложить(PlayerEntityModel<?> модель, Клип клип, float t, float вес, boolean замена,
                                 boolean swing, boolean mirror) {
        for (Map.Entry<String, Кость> запись : клип.кости().entrySet()) {
            String name=mirror ? SwingPose.mirrorBone(запись.getKey()) : запись.getKey();
            ModelPart часть = BoryaAnim.часть(модель, name);
            if (часть == null) {
                continue;
            }
            Кость кость = запись.getValue();
            if (!кость.поворот().isEmpty()) {
                float[] в = BoryaAnim.значение(кость.поворот(), t, клип.цикл(), клип.длина());
                if (в != null) {
                    float x = (float)Math.toRadians(-в[0]);
                    float y = (float)Math.toRadians(mirror ? в[1] : -в[1]);
                    float z = (float)Math.toRadians(mirror ? -в[2] : в[2]);
                    // Mining must preserve the real target gaze; head motion is
                    // a small additive reaction, not an absolute forward pose.
                    if (замена && !(swing && name.equals("head"))) {
                        часть.pitch += (x - часть.pitch) * вес;
                        часть.yaw += (y - часть.yaw) * вес;
                        часть.roll += (z - часть.roll) * вес;
                    } else {
                        часть.pitch += x * вес;
                        часть.yaw += y * вес;
                        часть.roll += z * вес;
                    }
                }
            }
            if (!кость.смещение().isEmpty()) {
                float[] п = BoryaAnim.значение(кость.смещение(), t, клип.цикл(), клип.длина());
                if (п != null) {
                    // Bedrock-смещение задаётся в пикселях модели (16 = блок),
                    // как и pivot у ModelPart.
                    часть.pivotX += (mirror ? -п[0] : п[0]) * вес;
                    часть.pivotY += п[1] * вес;
                    часть.pivotZ += п[2] * вес;
                }
            }
        }
    }

    private static ModelPart часть(PlayerEntityModel<?> модель, String имя) {
        return switch (имя) {
            case "head" -> модель.head;
            case "body" -> модель.body;
            case "rightArm" -> модель.rightArm;
            case "leftArm" -> модель.leftArm;
            case "rightLeg" -> модель.rightLeg;
            case "leftLeg" -> модель.leftLeg;
            default -> null;
        };
    }

    /** Линейная интерполяция между соседними кадрами, с зацикливанием. */
    private static float[] значение(List<Кадр> кадры, float t, boolean цикл, float длина) {
        if (кадры.isEmpty()) {
            return null;
        }
        if (цикл && длина > 0.0f) {
            t %= длина;
            if (t < 0.0f) {
                t += длина;
            }
        }
        Кадр первый = кадры.get(0);
        if (t <= первый.время()) {
            return new float[]{первый.x(), первый.y(), первый.z()};
        }
        for (int i = 1; i < кадры.size(); ++i) {
            Кадр б = кадры.get(i);
            if (t > б.время()) {
                continue;
            }
            Кадр а = кадры.get(i - 1);
            float span = б.время() - а.время();
            float k = span <= 1.0E-5f ? 0.0f : (t - а.время()) / span;
            return new float[]{
                а.x() + (б.x() - а.x()) * k,
                а.y() + (б.y() - а.y()) * k,
                а.z() + (б.z() - а.z()) * k
            };
        }
        Кадр последний = кадры.get(кадры.size() - 1);
        return new float[]{последний.x(), последний.y(), последний.z()};
    }

    private static void загрузить() {
        if (загружено) {
            return;
        }
        загружено = true;
        MinecraftClient клиент = MinecraftClient.getInstance();
        if (клиент == null) {
            return;
        }
        var ресурс = клиент.getResourceManager().getResource(ФАЙЛ);
        if (ресурс.isEmpty()) {
            McFriend.LOGGER.warn("Боря: нет анимаций {}", ФАЙЛ);
            return;
        }
        try (InputStream поток = ресурс.get().getInputStream();
             InputStreamReader читатель = new InputStreamReader(поток, StandardCharsets.UTF_8)) {
            JsonObject корень = JsonParser.parseReader(читатель).getAsJsonObject();
            JsonObject анимации = корень.getAsJsonObject("animations");
            if (анимации == null) {
                return;
            }
            for (Map.Entry<String, JsonElement> вход : анимации.entrySet()) {
                if (!вход.getValue().isJsonObject()) {
                    continue;
                }
                String ключ = вход.getKey();
                Клип клип = BoryaAnim.разобрать(вход.getValue().getAsJsonObject());
                if (клип == null) {
                    continue;
                }
                КЛИПЫ.put(ключ, клип);
                // "animation.borya.walk" -> "walk"
                int точка = ключ.lastIndexOf('.');
                if (точка >= 0 && точка + 1 < ключ.length()) {
                    КЛИПЫ.put(ключ.substring(точка + 1), клип);
                }
            }
            McFriend.LOGGER.info("Боря: загружено анимаций {}", КЛИПЫ.size());
        } catch (Exception ошибка) {
            McFriend.LOGGER.warn("Боря: не удалось прочитать анимации", ошибка);
        }
    }

    private static Клип разобрать(JsonObject объект) {
        float длина = объект.has("animation_length") ? объект.get("animation_length").getAsFloat() : 1.0f;
        boolean цикл = объект.has("loop") && объект.get("loop").getAsBoolean();
        JsonObject кости = объект.getAsJsonObject("bones");
        if (кости == null) {
            return null;
        }
        Map<String, Кость> карта = new HashMap<>();
        for (Map.Entry<String, JsonElement> вход : кости.entrySet()) {
            if (!вход.getValue().isJsonObject()) {
                continue;
            }
            JsonObject поворот = вход.getValue().getAsJsonObject();
            JsonElement вращение = поворот.get("rotation");
            JsonElement смещение = поворот.get("position");
            List<Кадр> кадры = вращение == null ? List.of() : BoryaAnim.кадры(вращение);
            List<Кадр> сдвиг = смещение == null ? List.of() : BoryaAnim.кадры(смещение);
            if (!кадры.isEmpty() || !сдвиг.isEmpty()) {
                карта.put(вход.getKey(), new Кость(кадры, сдвиг));
            }
        }
        return new Клип(длина, цикл, карта);
    }

    private static List<Кадр> кадры(JsonElement элемент) {
        ArrayList<Кадр> кадры = new ArrayList<>();
        if (элемент.isJsonArray()) {
            float[] в = BoryaAnim.тройка(элемент.getAsJsonArray());
            кадры.add(new Кадр(0.0f, в[0], в[1], в[2]));
        } else if (элемент.isJsonObject()) {
            for (Map.Entry<String, JsonElement> вход : элемент.getAsJsonObject().entrySet()) {
                float t;
                try {
                    t = Float.parseFloat(вход.getKey());
                } catch (NumberFormatException ошибка) {
                    continue;
                }
                JsonElement значение = вход.getValue();
                if (значение.isJsonObject()) {
                    JsonObject объект = значение.getAsJsonObject();
                    значение = объект.has("post") ? объект.get("post") : объект.get("pre");
                    if (значение == null) {
                        continue;
                    }
                }
                if (!значение.isJsonArray()) {
                    continue;
                }
                float[] в = BoryaAnim.тройка(значение.getAsJsonArray());
                кадры.add(new Кадр(t, в[0], в[1], в[2]));
            }
        }
        кадры.sort(Comparator.comparingDouble(Кадр::время));
        return кадры;
    }

    private static float[] тройка(JsonArray массив) {
        return new float[]{
            массив.size() > 0 ? массив.get(0).getAsFloat() : 0.0f,
            массив.size() > 1 ? массив.get(1).getAsFloat() : 0.0f,
            массив.size() > 2 ? массив.get(2).getAsFloat() : 0.0f
        };
    }
}
