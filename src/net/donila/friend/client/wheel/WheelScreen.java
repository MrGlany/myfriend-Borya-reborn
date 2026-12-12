/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.wheel;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

@Environment(value=EnvType.CLIENT)
public class WheelScreen
extends Screen {
    private static final int ВЫСОТА = 20;
    private static final int ПОЛЕ = 10;
    private static final int МИН = 64;
    private static final int МАКС = 200;
    private static final float ВОПРОС = 1.3333334f;
    private static final int СТРОКА = 15;
    private static final int ВОПРОС_МАКС = 150;
    private static final int КОЛЬЦО = 6;
    private static final int ЩЕЛЬ = 5;
    private static final int ОТ_ЦЕНТРА = 24;
    private static final int Р_МИН = 52;
    private static final int Р_МАКС = 700;
    private static final float ОВАЛ = 1.3f;
    private static final float ПОДРАСТАЕТ = 0.06f;
    private static final int ЗАТЕМНЕНИЕ = 0x40000000;
    private static final int НАЗАД = 10;
    private static final float НАЗАД_ШРИФТ = 0.8888889f;
    private static final String НАЗАД_ТЕКСТ = "mcfriend.text.back";
    private static final int СМЕНА_УХОД = 140;
    private static final int СМЕНА_ВЫХОД = 120;
    private static final Identifier КНОПКА = Identifier.ofVanilla((String)"widget/button");
    private static final Identifier КНОПКА_НАД = Identifier.ofVanilla((String)"widget/button_highlighted");
    private static final Identifier КНОПКА_НЕЛЬЗЯ = Identifier.ofVanilla((String)"widget/button_disabled");
    public static KeyBinding клавиша;
    private static boolean ждётОтпускания;
    private boolean клавишаОтпущена;
    private static final int ВЫХОД = 0;
    private static final int ВХОД = 1;
    private final WheelShow колесо;
    private final net.donila.friend.client.ClientSession session;
    private final List<Кнопка> кнопки = new ArrayList<Кнопка>();
    private String папка = "";
    private final List<Кнопка> уходят = new ArrayList<Кнопка>();
    private long сменаВ = -1L;
    private boolean назадВидно;
    private boolean начато;
    private final Тело вопрос = new Тело();
    private List<String> строкиВопроса = List.of();
    private float центрW;
    private float центрH;
    private float радиус;
    private float доля = 1.0f;
    private float cx;
    private float cy;
    private boolean уходит;
    private long выбранВ = -1L;

    public static boolean можноОткрыть(MinecraftClient игра) {
        if (ждётОтпускания && !WheelScreen.клавишаНажата(игра)) {
            ждётОтпускания = false;
        }
        return !ждётОтпускания;
    }

    private static boolean клавишаНажата(MinecraftClient игра) {
        return net.donila.friend.client.BoundKeyState.pressed(игра, клавиша);
    }

    private static float изогнуть(int изгиб, float p) {
        if (изгиб == 0) {
            float c1 = 1.35f;
            float c3 = c1 + 1.0f;
            return 1.0f + c3 * (float)Math.pow(p - 1.0f, 3.0) + c1 * (float)Math.pow(p - 1.0f, 2.0);
        }
        return p * p * p;
    }

    public WheelScreen(WheelShow колесо) {
        super((Text)Text.literal((String)net.donila.friend.talk.Язык.т(колесо.вопрос())));
        this.колесо = колесо;
        var game=MinecraftClient.getInstance();
        this.session=new net.donila.friend.client.ClientSession(game.player,game.world,game.getNetworkHandler());
        this.клавишаОтпущена = !клавишаНажата(MinecraftClient.getInstance());
    }

    public boolean shouldPause() {
        return false;
    }

    protected void init() {
        boolean впервые = !this.начато;
        this.начато = true;
        this.cx = (float)this.width / 2.0f;
        this.cy = (float)this.height / 2.0f;
        long сейчас = Util.getMeasuringTimeMs();
        if (this.сменаВ >= 0L) {
            this.расставитьПапку(сейчас);
            return;
        }
        this.разложить();
        if (впервые) {
            for (WheelShow.Ответ о : WheelShow.вПапке(this.колесо.ответы(), this.папка)) {
                this.кнопки.add(new Кнопка(о));
            }
            this.разложить();
            this.вопрос.x = this.cx;
            this.вопрос.y = this.cy;
            this.вопрос.o = 0.0f;
            this.вопрос.m = 0.85f;
            this.вопрос.повести(this.cx, this.cy, 1.0f, 1.0f, 180, 0, 0, сейчас);
            for (int i = 0; i < this.кнопки.size(); ++i) {
                Кнопка к = this.кнопки.get(i);
                к.тело.x = this.cx;
                к.тело.y = this.cy;
                к.тело.o = 0.0f;
                к.тело.m = 0.55f;
                к.тело.повести(к.местоX, к.местоY, 1.0f, 1.0f, 260, i * 32, 0, сейчас);
            }
        } else {
            this.вопрос.x = this.cx;
            this.вопрос.y = this.cy;
            for (Кнопка к : this.кнопки) {
                к.тело.x = к.местоX;
                к.тело.y = к.местоY;
            }
        }
    }

    private void разложить() {
        int i;
        this.назадВидно = !this.папка.isEmpty();
        this.строкиВопроса = this.перенести(this.назадВидно ? net.donila.friend.talk.Язык.т(WheelShow.имяПапки(this.папка)) : net.donila.friend.talk.Язык.т(this.колесо.вопрос()));
        this.центрW = this.назадВидно ? (float)this.textRenderer.getWidth(net.donila.friend.talk.Язык.т(НАЗАД_ТЕКСТ)) * 0.8888889f : 0.0f;
        for (String с : this.строкиВопроса) {
            this.центрW = Math.max(this.центрW, (float)this.textRenderer.getWidth(с) * 1.3333334f);
        }
        this.центрH = this.строкиВопроса.size() * 15 + (this.назадВидно ? 10 : 0);
        this.радиус = Math.max(this.центрW, this.центрH) / 2.0f + 6.0f;
        float запрет = 2.0f * this.радиус;
        int n = this.кнопки.size();
        float[] x = new float[n];
        float[] y = new float[n];
        int[] w = new int[n];
        for (int i2 = 0; i2 < n; ++i2) {
            Кнопка к = this.кнопки.get(i2);
            w[i2] = к.w = Math.min(200, Math.max(64, this.textRenderer.getWidth(net.donila.friend.talk.Язык.т(к.ответ.текст())) + 20));
        }
        for (int r = 52; r <= 700; r += 2) {
            for (int i3 = 0; i3 < n; ++i3) {
                double θ = Math.PI * 2 * (double)i3 / (double)n;
                x[i3] = (float)((double)(1.3f * (float)r) * Math.sin(θ));
                y[i3] = (float)((double)(-r) * Math.cos(θ));
            }
            if (!WheelScreen.пересеклись(x, y, w, запрет)) break;
        }
        float шир = запрет / 2.0f;
        float выс = запрет / 2.0f;
        for (i = 0; i < n; ++i) {
            шир = Math.max(шир, Math.abs(x[i]) + (float)w[i] / 2.0f);
            выс = Math.max(выс, Math.abs(y[i]) + 10.0f);
        }
        this.доля = Math.max(0.35f, Math.min(1.0f, Math.min(((float)this.width / 2.0f - 12.0f) / (шир + 6.0f), ((float)this.height / 2.0f - 12.0f) / (выс + 6.0f))));
        for (i = 0; i < n; ++i) {
            Кнопка к = this.кнопки.get(i);
            к.местоX = this.cx + x[i] * this.доля;
            к.местоY = this.cy + y[i] * this.доля;
        }
    }

    private static boolean пересеклись(float[] x, float[] y, int[] w, float запрет) {
        for (int i = 0; i < x.length; ++i) {
            if (Math.abs(x[i]) < ((float)w[i] + запрет) / 2.0f + 24.0f && Math.abs(y[i]) < (20.0f + запрет) / 2.0f + 24.0f) {
                return true;
            }
            for (int j = i + 1; j < x.length; ++j) {
                if (!(Math.abs(x[i] - x[j]) < (float)(w[i] + w[j]) / 2.0f + 5.0f) || !(Math.abs(y[i] - y[j]) < 25.0f)) continue;
                return true;
            }
        }
        return false;
    }

    private List<String> перенести(String текст) {
        ArrayList<String> строки = new ArrayList<String>();
        String сейчас = "";
        for (String слово : текст.trim().split("\\s+")) {
            String проба;
            String string = проба = сейчас.isEmpty() ? слово : сейчас + " " + слово;
            if (сейчас.isEmpty() || (float)this.textRenderer.getWidth(проба) * 1.3333334f <= 150.0f) {
                сейчас = проба;
                continue;
            }
            строки.add(сейчас);
            сейчас = слово;
        }
        строки.add(сейчас);
        return строки;
    }

    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x40000000);
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long сейчас = Util.getMeasuringTimeMs();
        if (this.сменаВ >= 0L && сейчас >= this.сменаВ) {
            this.расставитьПапку(сейчас);
        }
        this.вопрос.шаг(сейчас);
        for (Кнопка к2 : this.уходят) {
            к2.тело.шаг(сейчас);
            this.навести(к2, false, сейчас);
            this.шагНаведения(к2, сейчас);
        }
        this.уходят.removeIf(к -> к.тело.изгиб < 0 && к.тело.o <= 0.01f);
        for (Кнопка к2 : this.кнопки) {
            к2.тело.шаг(сейчас);
            boolean над = !this.уходит && this.сменаВ < 0L && this.под(к2, mouseX, mouseY);
            this.навести(к2, над || к2.нажата, сейчас);
            this.шагНаведения(к2, сейчас);
        }
        this.renderBackground(context, mouseX, mouseY, delta);
        this.рисоватьЛинии(context);
        for (Кнопка к2 : this.уходят) {
            this.рисоватьКнопку(context, к2);
        }
        for (Кнопка к2 : this.кнопки) {
            this.рисоватьКнопку(context, к2);
        }
        this.рисоватьВопрос(context);
        if (!this.уходит) {
            for (Кнопка к2 : this.кнопки) {
                if (к2.ответ.можно() || к2.ответ.почему().isEmpty() || !this.под(к2, mouseX, mouseY)) continue;
                context.drawTooltip(this.textRenderer, (Text)Text.literal((String)net.donila.friend.talk.Язык.т(к2.ответ.почему())), mouseX, mouseY);
            }
        }
    }

    private boolean под(Кнопка к, double мышьX, double мышьY) {
        float s = к.рост() * this.доля;
        return к.тело.o > 0.5f && Math.abs(мышьX - (double)к.тело.x) <= (double)((float)к.w * s / 2.0f) && Math.abs(мышьY - (double)к.тело.y) <= (double)(20.0f * s / 2.0f);
    }

    private void навести(Кнопка к, boolean над, long сейчас) {
        float цель;
        float f = цель = над ? 1.0f : 0.0f;
        if (цель == к.нДо && к.нНачало >= 0L) {
            return;
        }
        к.нОт = к.н;
        к.нДо = цель;
        к.нНачало = сейчас;
    }

    private void шагНаведения(Кнопка к, long сейчас) {
        if (к.нНачало < 0L) {
            return;
        }
        float p = Math.min(1.0f, (float)(сейчас - к.нНачало) / 150.0f);
        к.н = к.нОт + (к.нДо - к.нОт) * (1.0f - (float)Math.pow(1.0f - p, 3.0));
    }

    private void рисоватьКнопку(DrawContext g, Кнопка к) {
        float o = Math.max(0.0f, Math.min(1.0f, к.тело.o));
        if (o < 0.02f) {
            return;
        }
        float s = к.рост() * this.доля;
        int w = к.w;
        int h = 20;
        boolean можно = к.ответ.можно();
        boolean наведена = можно && к.н > 0.5f;
        g.getMatrices().push();
        g.getMatrices().translate(к.тело.x, к.тело.y, 0.0f);
        g.getMatrices().scale(s, s, 1.0f);
        int сдвиг = наведена ? 3 : 2;
        g.fill(-w / 2 + сдвиг, -h / 2 + сдвиг, w - w / 2 + сдвиг, h - h / 2 + сдвиг, WheelScreen.argb(0.55f * o, 0.0f, 0.0f, 0.0f));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setShaderColor(1.0f, 1.0f, 1.0f, o);
        g.drawGuiTexture(!можно ? КНОПКА_НЕЛЬЗЯ : (наведена ? КНОПКА_НАД : КНОПКА), -w / 2, -h / 2, w, h);
        g.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        if (o > 0.1f) {
            String текст = net.donila.friend.talk.Язык.т(к.ответ.текст());
            int цвет = можно ? 0xFFFFFF : 0xA0A0A0;
            g.drawText(this.textRenderer, текст, -this.textRenderer.getWidth(текст) / 2, -4, WheelScreen.argbЦвет(o, цвет), true);
        }
        g.getMatrices().pop();
    }

    private void рисоватьВопрос(DrawContext g) {
        float o = Math.max(0.0f, Math.min(1.0f, this.вопрос.o));
        if (o < 0.1f) {
            return;
        }
        float подъём = this.назадВидно ? 5.0f * this.вопрос.m * this.доля : 0.0f;
        float s = 1.3333334f * this.вопрос.m * this.доля;
        g.getMatrices().push();
        g.getMatrices().translate(this.cx, this.cy - подъём, 0.0f);
        g.getMatrices().scale(s, s, 1.0f);
        float всего = (float)(this.строкиВопроса.size() * 15) / 1.3333334f;
        for (int i = 0; i < this.строкиВопроса.size(); ++i) {
            String с = this.строкиВопроса.get(i);
            int y = Math.round(-всего / 2.0f + (float)(i * 15) / 1.3333334f + 1.625f);
            g.drawText(this.textRenderer, с, -this.textRenderer.getWidth(с) / 2, y, WheelScreen.argbЦвет(o, 0xFFFFFF), true);
        }
        g.getMatrices().pop();
        if (this.назадВидно) {
            float sн = 0.8888889f * this.вопрос.m * this.доля;
            float низ = (float)(this.строкиВопроса.size() * 15) / 2.0f * this.вопрос.m * this.доля - подъём;
            g.getMatrices().push();
            g.getMatrices().translate(this.cx, this.cy + низ + 5.0f * this.вопрос.m * this.доля, 0.0f);
            g.getMatrices().scale(sн, sн, 1.0f);
            g.drawText(this.textRenderer, net.donila.friend.talk.Язык.т(НАЗАД_ТЕКСТ), -this.textRenderer.getWidth(net.donila.friend.talk.Язык.т(НАЗАД_ТЕКСТ)) / 2, -4, WheelScreen.argbЦвет(o, 0xA0A0A0), true);
            g.getMatrices().pop();
        }
    }

    private void рисоватьЛинии(DrawContext g) {
        float qo = Math.max(0.0f, Math.min(1.0f, this.вопрос.o));
        float R = this.радиус * this.вопрос.m * this.доля;
        Matrix4f м = g.getMatrices().peek().getPositionMatrix();
        VertexConsumer кисть = g.getVertexConsumers().getBuffer(RenderLayer.getGui());
        if (qo > 0.03f) {
            float r0 = Math.max(R, (float)Math.hypot(this.центрW * this.доля / 2.0f + 4.0f, this.центрH * this.доля / 2.0f + 4.0f)) * 1.8f;
            WheelScreen.пятно(кисть, м, this.cx, this.cy, r0, 0.34f * qo);
        }
        ArrayList<float[]> лучи = new ArrayList<float[]>();
        ArrayList<Кнопка> чьи = new ArrayList<Кнопка>();
        ArrayList<Кнопка> все = new ArrayList<Кнопка>(this.уходят);
        все.addAll(this.кнопки);
        for (Кнопка к : все) {
            float dy;
            float dx;
            float d;
            if (к.тело.o < 0.03f || (d = (float)Math.hypot(dx = к.тело.x - this.cx, dy = к.тело.y - this.cy)) < 1.0f) continue;
            float ux = dx / d;
            float uy = dy / d;
            float s = к.рост() * this.доля;
            float hw = (float)к.w * s / 2.0f;
            float hh = 20.0f * s / 2.0f;
            float f = ux != 0.0f ? hw / Math.abs(ux) : Float.MAX_VALUE;
            float f2 = uy != 0.0f ? hh / Math.abs(uy) : Float.MAX_VALUE;
            float t1 = d - Math.min(f, f2) - 3.0f;
            if (!(t1 - R >= 2.0f)) continue;
            лучи.add(new float[]{ux, uy, R, t1});
            чьи.add(к);
        }
        List<float[]> дуги = qo > 0.03f ? this.дугиКольца(лучи, чьи, R) : List.of();
        for (int проход = 0; проход < 3; ++проход) {
            float сдвиг = проход == 0 ? 1.5f : 0.0f;
            for (float[] дуга : дуги) {
                float толщина;
                float f = толщина = проход == 1 ? 3.0f : 1.0f;
                int цвет = проход == 0 ? WheelScreen.argb(0.6f * qo, 0.0f, 0.0f, 0.0f) : (проход == 1 ? WheelScreen.argb(0.38f * qo, 0.0f, 0.0f, 0.0f) : WheelScreen.argb(0.62f * qo, 1.0f, 1.0f, 1.0f));
                WheelScreen.дуга(кисть, м, this.cx + сдвиг, this.cy + сдвиг, R, дуга[0], дуга[1], толщина, цвет);
            }
            for (int i = 0; i < лучи.size(); ++i) {
                float толщина;
                float[] л = (float[])лучи.get(i);
                Кнопка к = (Кнопка)чьи.get(i);
                float o = Math.min(1.0f, к.тело.o);
                float светло = 0.62f + 0.38f * к.н;
                float f = толщина = проход == 1 ? 3.0f : 1.0f + 0.6f * к.н;
                int цвет = проход == 0 ? WheelScreen.argb(0.6f * o, 0.0f, 0.0f, 0.0f) : (проход == 1 ? WheelScreen.argb(0.38f * o, 0.0f, 0.0f, 0.0f) : WheelScreen.argb(светло * o, 1.0f, 1.0f, 1.0f));
                WheelScreen.линия(кисть, м, this.cx + л[0] * л[2] + сдвиг, this.cy + л[1] * л[2] + сдвиг, this.cx + л[0] * л[3] + сдвиг, this.cy + л[1] * л[3] + сдвиг, толщина, цвет);
            }
        }
        g.draw();
    }

    private List<float[]> дугиКольца(List<float[]> лучи, List<Кнопка> чьи, float R) {
        ArrayList<float[]> разрывы = new ArrayList<float[]>();
        for (int i = 0; i < лучи.size(); ++i) {
            float[] л = лучи.get(i);
            Кнопка к = чьи.get(i);
            float пол = 4.0f * (1.0f + 0.5f * к.н) * Math.min(1.0f, к.тело.o) / Math.max(1.0f, R);
            float φ = (float)Math.atan2((double)л[1], (double)л[0]);
            разрывы.add(new float[]{φ - пол, φ + пол});
        }
        разрывы.sort((а, б) -> Float.compare(а[0], б[0]));
        ArrayList<float[]> слитые = new ArrayList<float[]>();
        Iterator<float[]> и = разрывы.iterator();
        while (и.hasNext()) {
            float[] последний;
            float[] р = и.next();
            float[] fArray = последний = слитые.isEmpty() ? null : (float[])слитые.get(слитые.size() - 1);
            if (последний != null && р[0] <= последний[1]) {
                последний[1] = Math.max(последний[1], р[1]);
                continue;
            }
            слитые.add(new float[]{р[0], р[1]});
        }
        float круг = (float)Math.PI * 2;
        if (слитые.size() > 1 && ((float[])слитые.get(слитые.size() - 1))[1] >= ((float[])слитые.get(0))[0] + круг) {
            ((float[])слитые.get((int)0))[0] = ((float[])слитые.remove(слитые.size() - 1))[0] - круг;
        }
        ArrayList<float[]> дуги = new ArrayList<float[]>();
        if (слитые.isEmpty()) {
            дуги.add(new float[]{0.0f, круг});
            return дуги;
        }
        for (int i = 0; i < слитые.size(); ++i) {
            float до;
            float от = ((float[])слитые.get(i))[1];
            float f = до = i + 1 < слитые.size() ? ((float[])слитые.get(i + 1))[0] : ((float[])слитые.get(0))[0] + круг;
            if (!(до > от)) continue;
            дуги.add(new float[]{от, до});
        }
        return дуги;
    }

    private static void линия(VertexConsumer кисть, Matrix4f м, float x0, float y0, float x1, float y1, float толщина, int цвет) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float d = (float)Math.hypot(dx, dy);
        if (d < 0.01f) {
            return;
        }
        float nx = -dy / d * толщина / 2.0f;
        float ny = dx / d * толщина / 2.0f;
        кисть.vertex(м, x0 + nx, y0 + ny, 0.0f).color(цвет);
        кисть.vertex(м, x0 - nx, y0 - ny, 0.0f).color(цвет);
        кисть.vertex(м, x1 - nx, y1 - ny, 0.0f).color(цвет);
        кисть.vertex(м, x1 + nx, y1 + ny, 0.0f).color(цвет);
    }

    private static void дуга(VertexConsumer кисть, Matrix4f м, float cx, float cy, float R, float от, float до, float толщина, int цвет) {
        int кусков = Math.max(1, (int)Math.ceil((double)(до - от) / Math.toRadians(4.0)));
        float шаг = (до - от) / (float)кусков;
        for (int i = 0; i < кусков; ++i) {
            float а = от + (float)i * шаг;
            float б = а + шаг;
            WheelScreen.линия(кисть, м, cx + R * (float)Math.cos(а - 0.002f), cy + R * (float)Math.sin(а - 0.002f), cx + R * (float)Math.cos(б + 0.002f), cy + R * (float)Math.sin(б + 0.002f), толщина, цвет);
        }
    }

    private static void пятно(VertexConsumer кисть, Matrix4f м, float cx, float cy, float r, float альфа) {
        int кусков = 48;
        int середина = WheelScreen.argb(альфа, 0.0f, 0.0f, 0.0f);
        int край = WheelScreen.argb(0.0f, 0.0f, 0.0f, 0.0f);
        for (int i = 0; i < кусков; ++i) {
            double а = Math.PI * 2 * (double)i / (double)кусков;
            double б = Math.PI * 2 * (double)(i + 1) / (double)кусков;
            кисть.vertex(м, cx, cy, 0.0f).color(середина);
            кисть.vertex(м, cx + r * (float)Math.cos(а), cy + r * (float)Math.sin(а), 0.0f).color(край);
            кисть.vertex(м, cx + r * (float)Math.cos(б), cy + r * (float)Math.sin(б), 0.0f).color(край);
            кисть.vertex(м, cx, cy, 0.0f).color(середина);
        }
    }

    private static int argb(float a, float r, float g, float b) {
        return (int)(Math.max(0.0f, Math.min(1.0f, a)) * 255.0f) << 24 | (int)(r * 255.0f) << 16 | (int)(g * 255.0f) << 8 | (int)(b * 255.0f);
    }

    private static int argbЦвет(float a, int rgb) {
        return Math.max(4, (int)(Math.max(0.0f, Math.min(1.0f, a)) * 255.0f)) << 24 | rgb;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (клавиша != null && клавиша.matchesMouse(button)) {
            if (клавишаОтпущена) {
                ждётОтпускания = true;
                this.close();
            }
            return true;
        }
        if (this.уходит || this.выбранВ >= 0L || this.сменаВ >= 0L) {
            return true;
        }
        if (button == 1) {
            if (!this.папка.isEmpty()) {
                this.открытьПапку(WheelShow.выше(this.папка));
            }
            return true;
        }
        if (button != 0) {
            return true;
        }
        for (Кнопка к : this.кнопки) {
            if (!this.под(к, mouseX, mouseY) || !к.ответ.можно()) continue;
            if (к.ответ.папкаЛи()) {
                this.открытьПапку(к.ответ.открывает());
            } else {
                this.выбрать(к);
            }
            return true;
        }
        if (!this.папка.isEmpty() && Math.hypot(mouseX - (double)this.cx, mouseY - (double)this.cy) <= (double)(this.радиус * this.доля)) {
            this.открытьПапку(WheelShow.выше(this.папка));
        }
        return true;
    }

    private void открытьПапку(String путь) {
        long сейчас = Util.getMeasuringTimeMs();
        this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        for (Кнопка к : this.кнопки) {
            к.тело.повести(this.cx, this.cy, 0.0f, 0.55f, 140, 0, 1, сейчас);
            this.уходят.add(к);
        }
        this.кнопки.clear();
        this.вопрос.повести(this.cx, this.cy, 0.0f, 0.85f, 120, 0, 1, сейчас);
        this.папка = путь;
        for (WheelShow.Ответ о : WheelShow.вПапке(this.колесо.ответы(), путь)) {
            Кнопка к = new Кнопка(о);
            к.тело.x = this.cx;
            к.тело.y = this.cy;
            к.тело.o = 0.0f;
            к.тело.m = 0.55f;
            this.кнопки.add(к);
        }
        this.сменаВ = сейчас + 120L;
    }

    private void расставитьПапку(long сейчас) {
        this.сменаВ = -1L;
        this.разложить();
        this.вопрос.x = this.cx;
        this.вопрос.y = this.cy;
        this.вопрос.o = 0.0f;
        this.вопрос.m = 0.85f;
        this.вопрос.повести(this.cx, this.cy, 1.0f, 1.0f, 180, 0, 0, сейчас);
        for (int i = 0; i < this.кнопки.size(); ++i) {
            Кнопка к = this.кнопки.get(i);
            к.тело.x = this.cx;
            к.тело.y = this.cy;
            к.тело.o = 0.0f;
            к.тело.m = 0.55f;
            к.тело.повести(к.местоX, к.местоY, 1.0f, 1.0f, 260, i * 32, 0, сейчас);
        }
    }

    private boolean live() {
        return client!=null && client.currentScreen==this && session.live(client.player,client.world,client.getNetworkHandler());
    }

    private void выбрать(Кнопка к) {
        if (!live() || !ClientPlayNetworking.canSend(WheelPick.TYPE)) {
            this.close();
            return;
        }
        this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        к.нажата = true;
        this.выбранВ = Util.getMeasuringTimeMs();
        ClientPlayNetworking.send((CustomPayload)new WheelPick(к.ответ.id(), this.колесо.кровать(), this.колесо.session()));
        if (this.client.player != null) {
            this.client.player.sendMessage((Text)Text.literal((String)(net.donila.friend.talk.Язык.ui("mcfriend.ui.selected") + net.donila.friend.talk.Язык.т(к.ответ.текст()))), true);
        }
    }

    public void tick() {
        if(!live()){if(client!=null && client.currentScreen==this)client.setScreen(null);return;}
        long сейчас = Util.getMeasuringTimeMs();
        if (this.выбранВ >= 0L && !this.уходит && сейчас - this.выбранВ >= 140L) {
            this.уйти();
        }
        if (this.уходит && this.вопрос.изгиб < 0 && this.кнопки.stream().allMatch(к -> к.тело.изгиб < 0) && this.уходят.stream().allMatch(к -> к.тело.изгиб < 0)) {
            this.client.setScreen(null);
        }
    }

    private void уйти() {
        if (this.уходит) {
            return;
        }
        this.уходит = true;
        this.сменаВ = -1L;
        long сейчас = Util.getMeasuringTimeMs();
        this.вопрос.повести(this.cx, this.cy, 0.0f, 0.85f, 150, 0, 1, сейчас);
        for (Кнопка к : this.кнопки) {
            к.тело.повести(this.cx, this.cy, 0.0f, 0.55f, 150, 0, 1, сейчас);
        }
    }

    public void close() {
        this.уйти();
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (клавиша != null && клавиша.matchesKey(keyCode, scanCode)) {
            if (this.клавишаОтпущена) {
                ждётОтпускания = true;
                this.уйти();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (клавиша != null && клавиша.matchesMouse(button)) {
            клавишаОтпущена = true;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public static void resetInput() {
        ждётОтпускания = false;
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (клавиша != null && клавиша.matchesKey(keyCode, scanCode)) {
            this.клавишаОтпущена = true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Тело {
        float x;
        float y;
        float o;
        float m;
        float отX;
        float отY;
        float отO;
        float отM;
        float доX;
        float доY;
        float доO;
        float доM;
        long начало;
        int длина;
        int задержка;
        int изгиб = -1;

        private Тело() {
        }

        void повести(float x, float y, float o, float m, int длина, int задержка, int изгиб, long сейчас) {
            this.отX = this.x;
            this.отY = this.y;
            this.отO = this.o;
            this.отM = this.m;
            this.доX = x;
            this.доY = y;
            this.доO = o;
            this.доM = m;
            this.длина = длина;
            this.задержка = задержка;
            this.изгиб = изгиб;
            this.начало = сейчас;
        }

        boolean шаг(long сейчас) {
            if (this.изгиб < 0) {
                return false;
            }
            float p = this.длина <= 0 ? 1.0f : Math.min(1.0f, Math.max(0.0f, (float)(сейчас - this.начало - (long)this.задержка) / (float)this.длина));
            float e = WheelScreen.изогнуть(this.изгиб, p);
            this.x = this.отX + (this.доX - this.отX) * e;
            this.y = this.отY + (this.доY - this.отY) * e;
            this.m = this.отM + (this.доM - this.отM) * e;
            float q = this.доO > this.отO ? Math.min(1.0f, p * 1.7f) : p;
            this.o = this.отO + (this.доO - this.отO) * q;
            if (p >= 1.0f) {
                this.изгиб = -1;
                return false;
            }
            return true;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Кнопка {
        final WheelShow.Ответ ответ;
        final Тело тело = new Тело();
        int w;
        float местоX;
        float местоY;
        float н;
        float нОт;
        float нДо;
        long нНачало = -1L;
        boolean нажата;

        Кнопка(WheelShow.Ответ ответ) {
            this.ответ = ответ;
        }

        float рост() {
            return this.тело.m * (1.0f + 0.06f * this.н);
        }
    }
}

