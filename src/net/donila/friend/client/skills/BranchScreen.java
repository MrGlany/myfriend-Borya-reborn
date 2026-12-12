/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.Branches;
import net.donila.friend.client.skills.FightScreen;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

@Environment(value=EnvType.CLIENT)
public class BranchScreen
extends Screen {
    private static final int ШИР = 370;
    private static final int ВЫС = 244;
    private static final int РАМКА = 9;
    private static final int ШАПКА = 40;
    private static final int КОЛ = 70;
    private static final int ШАГ = 46;
    private static final int КАРТ_Ш = 374;
    private static final int КАРТ_В = 253;
    private static final Identifier КРИТ = Identifier.ofVanilla((String)"textures/particle/critical_hit.png");
    private static final Identifier ВЗМАХ = Identifier.ofVanilla((String)"textures/particle/sweep_3.png");
    private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla((String)"hud/experience_bar_background");
    private static final Identifier ОПЫТ = Identifier.ofVanilla((String)"hud/experience_bar_progress");
    private final Screen родитель;
    private Branches.Ветка ветка;
    private final BranchWindowTheme theme;
    private float pageX,pageY,pageScale;
    private boolean netherPage() { return this.ветка==Branches.БОРЯ_АД; }
    private static final int ВЫЕЗД = 160;
    private static final int ВОЗВРАТ = 120;
    private static final int ПОДСКАЗКА_МС = 160;
    private static final float РОСТ_ЗНАЧКА = 0.12f;
    private final Map<String, Ход> ход = new HashMap<String, Ход>();
    private Branches.Узел под;
    private long подсказкаС;

    public BranchScreen(Screen родитель, Branches.Ветка ветка) {
        super((Text)Text.literal((String)ветка.название()));
        this.родитель = родитель;
        this.ветка = ветка;
        this.theme = switch (ветка.id()) {
            case "garden" -> new GardenArt();
            case "herd" -> new HusbandryWindowArt();
            case "build" -> new ConstructionWindowArt();
            case "friend" -> new FriendshipWindowArt();
            default -> null;
        };
    }

    public void close() {
        this.client.setScreen(this.родитель);
    }

    public boolean shouldPause() {
        return false;
    }

    private Branches.Вид вид(Branches.Узел n) {
        if (n.вид() == Branches.Вид.ПУСТО) {
            return Branches.Вид.ПУСТО;
        }
        return OpenSkills.открыт(this.ветка.id(), n.id()) ? Branches.Вид.ЕСТЬ : Branches.Вид.МОЖНО;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (theme != null && button == 0) {
            if (pageScale <= 0 || !theme.animation().ready(Util.getMeasuringTimeMs())) return true;
            this.под = this.найти((mouseX - pageX) / pageScale, (mouseY - pageY) / pageScale);
        }
        if(button==0 && "borya".equals(this.ветка.id()) && pageScale>0) {
            double x=(mouseX-pageX)/pageScale,y=(mouseY-pageY)/pageScale;
            if(y>=20&&y<=35 && (netherPage()?x>=24&&x<=86:x>=284&&x<=346)) {
                this.ветка=netherPage()?Branches.БОРЯ:Branches.БОРЯ_АД;
                this.под=null; this.ход.clear();
                SkillSounds.звук(SoundEvents.ITEM_BOOK_PAGE_TURN,0.5,1.0);
                return true;
            }
        }
        if (button == 0 && this.под != null && this.вид(this.под) == Branches.Вид.МОЖНО && this.можно(this.под)) {
            final Branches.Узел selected = this.под;
            ClientSkillSync.purchase(this.ветка.id(), selected.id(), взято -> {
            if (взято) {
                if (theme != null && this.client.currentScreen == this) {
                    theme.animation().purchased(selected.ст(), Util.getMeasuringTimeMs());
                    SkillSounds.звук(theme.purchaseSound(), 0.25, 1.25);
                }
                this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                SkillSounds.звук(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1);
                SkillSounds.звук(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.5, 1.0);
            } else {
                SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.35, 0.7);
            }
            });
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int цх(Branches.Узел n) {
        return 10 + n.ст() * 70 - 35;
    }

    private int цу(Branches.Узел n) {
        return theme != null ? 108 : 72 + n.ряд() * 46;
    }

    private float масштаб() {
        Window окно = this.client.getWindow();
        return (float)((double)FightScreen.пикселейНаТочку(окно, 370, 244) / окно.getScaleFactor());
    }

    private Ход ход(Branches.Узел n) {
        return this.ход.computeIfAbsent(n.id(), id -> new Ход());
    }

    private static double сПерелётом(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static int рост(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    private void навести(Branches.Узел над, long now) {
        for (Branches.Узел n : this.ветка.узлы()) {
            Ход х = this.ход(n);
            int цель = n == над ? 1 : 0;
            if (х.цель == цель) continue;
            х.цель = цель;
            х.от = х.v;
            х.t0 = now;
            х.идёт = true;
        }
    }

    private void шаг(long now) {
        for (Ход х : this.ход.values()) {
            if (!х.идёт) continue;
            double t = Math.min(1.0, (double)(now - х.t0) / (double)(х.цель == 1 ? 160 : 120));
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * BranchScreen.сПерелётом(t) : х.от * (1.0 - BranchScreen.плавно(t));
            х.идёт = t < 1.0;
        }
    }

    private Branches.Узел найти(double x, double y) {
        if (this.под != null && Math.hypot(x + 0.5 - (double)BranchScreen.цх(this.под), y + 0.5 - (double)this.цу(this.под)) <= 19.0) {
            return this.под;
        }
        for (Branches.Узел n : this.ветка.узлы()) {
            if (!(Math.hypot(x + 0.5 - (double)BranchScreen.цх(n), y + 0.5 - (double)this.цу(n)) <= 16.0)) continue;
            return n;
        }
        return null;
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        long now = Util.getMeasuringTimeMs();
        float k = this.масштаб();
        Window окно = this.client.getWindow();
        double gs = окно.getScaleFactor();
        double p = (double)k * gs;
        float x0 = (float)(Math.floor(((double)окно.getFramebufferWidth() - 370.0 * p) / 2.0) / gs);
        float y0 = (float)(Math.floor(((double)окно.getFramebufferHeight() - 244.0 * p) / 2.0 + 3.0 * p) / gs);
        if (theme != null) {
            theme.animation().start(now);
            float animated = k * theme.animation().windowScale(now);
            x0 += (k - animated) * 185;
            y0 += (k - animated) * 122;
            k = animated;
        }
        pageX=x0; pageY=y0; pageScale=k;
        Branches.Узел над = theme != null && !theme.animation().ready(now) ? null
                : this.найти(((float)mouseX - x0) / k, ((float)mouseY - y0) / k);
        if (над != this.под) {
            this.под = над;
            this.навести(над, now);
            if (над != null) {
                SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.15, 1.6 * ((double)SkillSounds.разброс() * 0.05 + 1.0));
                this.подсказкаС = now;
            }
        }
        this.шаг(now);
        MatrixStack pose = context.getMatrices();
        pose.push();
        pose.translate(x0, y0, 0.0f);
        pose.scale(k, k, 1.0f);
        RenderSystem.enableBlend();
        if (theme != null) {
            theme.background(context, this.textRenderer, this.ветка.название(), now);
            for (Branches.Узел n : this.ветка.узлы()) {
                theme.scene(context, this.textRenderer, n.ст(), this.вид(n) == Branches.Вид.ЕСТЬ, this.можно(n), now);
            }
        } else {
            context.drawTexture(this.ветка.окно(), -2, -7, 0.0f, 0.0f, 374, 253, 374, 253);
            if(netherPage()) netherBackground(context);
            this.шапка(context);
        }
        this.связи(context);
        if(netherPage()) netherLocks(context);
        if("borya".equals(this.ветка.id())) pages(context);
        for (Branches.Узел n : this.ветка.узлы()) {
            if (!themeNodeTransform(context, n, now)) continue;
            this.кружок(context, n, BranchScreen.рост(this.ход((Branches.Узел)n).v));
            if (theme != null) pose.pop();
        }
        ArrayList<Branches.Узел> поПорядку = new ArrayList<Branches.Узел>(this.ветка.узлы());
        поПорядку.sort((a, b) -> Double.compare(this.ход((Branches.Узел)a).v, this.ход((Branches.Узел)b).v));
        for (Branches.Узел n : поПорядку) {
            if (!themeNodeTransform(context, n, now)) continue;
            this.значок(context, n, this.ход((Branches.Узел)n).v);
            if (theme != null) pose.pop();
        }
        this.опыт(context);
        if (this.под != null) {
            this.подсказка(context, this.под, now, ((float)this.width - x0) / k);
        }
        pose.pop();
    }

    private boolean themeNodeTransform(DrawContext g, Branches.Узел n, long now) {
        if (theme == null) return true;
        float scale = theme.animation().nodeScale(n.ст(), now);
        if (scale <= 0.01f) return false;
        MatrixStack matrix = g.getMatrices();
        matrix.push();
        matrix.translate(цх(n), цу(n), 0);
        matrix.scale(scale, scale, 1);
        matrix.translate(-цх(n), -цу(n), 0);
        return true;
    }

    /**
     * В текстуре окна наверху запечена табличка «Боря», и она оставалась
     * одинаковой во всех ветках. Закрашиваем её и пишем название ветки.
     * Ширина с запасом: «Животноводство» длиннее старой таблички.
     */
    private void netherBackground(DrawContext g) {
        // Match the exact five vertical strips of the original Borya frame.
        // Reuse its first grey strip for the four unreleased tiers.
        for(int col=1;col<5;col++) {
            int x=10+col*70;
            int w=col==4?71:70;
            g.drawTexture(Branches.БОРЯ.окно(),x,49,12.0f,56.0f,w,186,374,253);
        }
        // Nether tier: native block texture, nearest pixel rendering, subtle dark tint.
        Identifier rock=Identifier.ofVanilla("textures/block/netherrack.png");
        for(int y=49;y<235;y+=16) for(int x=9;x<80;x+=16)
            g.drawTexture(rock,x,y,0.0f,0.0f,Math.min(16,80-x),Math.min(16,235-y),16,16);
        g.fill(9,49,80,235,0x390F0507);
        g.fill(9,49,10,235,0x80000000);
        for(int col=1;col<5;col++) g.fill(10+col*70,49,11+col*70,235,0x80000000);
    }
    private void pages(DrawContext g) {
        int x=netherPage()?24:284;
        g.fill(x,20,x+62,35,0xFF241A10);
        g.drawBorder(x,20,62,15,0xFFC9A24A);
        g.drawCenteredTextWithShadow(this.textRenderer,netherPage()?"< 2 / 2":"1 / 2 >",x+31,24,0xFFFFD966);
    }
    private int netherMissing(int column) {
        int missing=0;
        for(int row=0;row<4;row++) {
            Branches.Узел n=this.узел(row,column);
            if(n==null || n.вид()==Branches.Вид.ПУСТО || this.вид(n)!=Branches.Вид.ЕСТЬ) missing++;
        }
        return missing;
    }

    private void netherLocks(DrawContext g) {
        // Original combat branch's 6x12 chain and vanilla 10x14 lock sprite,
        // at the original wall coordinates. A full preceding column is required.
        Identifier lock=Identifier.ofVanilla("container/cartography_table/locked");
        for(int col=1;col<5;col++) {
            int missing=netherMissing(col);
            if(missing==0) continue;
            int x=10+col*70;
            for(int y=49;y<235;y+=12) {
                int h=Math.min(12,235-y);
                g.drawTexture(FightScreen.ЦЕПЬ,x-3,y,0.0f,0.0f,6,h,6,12);
            }
            g.drawGuiTexture(lock,x-10,128,20,28);
            g.drawCenteredTextWithShadow(this.textRenderer,String.valueOf(missing),x,145,0xFFFFFF);
        }
    }

    private void шапка(DrawContext g) {
        int x1 = 137;
        int x2 = 233;
        int y1 = -5;
        int y2 = 17;
        g.fill(x1, y1, x2, y2, 0xFF1B1409);
        g.drawBorder(x1, y1, x2 - x1, y2 - y1, 0xFFC9A24A);
        g.drawBorder(x1 + 1, y1 + 1, x2 - x1 - 2, y2 - y1 - 2, 0xFF5A4520);
        String имя = this.ветка.название();
        g.drawCenteredTextWithShadow(this.textRenderer, имя, (x1 + x2) / 2, (y1 + y2) / 2 - 4, 0xFFFFD966);
    }

    private void связи(DrawContext g) {
        for (int r = 0; r < 4; ++r) {
            if (this.ветка.безСвязей().contains(r)) continue;
            Branches.Узел пред = null;
            for (int ст = 1; ст <= 5; ++ст) {
                Branches.Узел n = this.узел(r, ст);
                if (n == null) continue;
                if (пред != null) {
                    int x1 = BranchScreen.цх(пред);
                    int x2 = BranchScreen.цх(n);
                    int y = this.цу(n);
                    boolean вкл = this.вид(пред) == Branches.Вид.ЕСТЬ && this.вид(n) == Branches.Вид.ЕСТЬ;
                    if (theme != null) theme.link(g, x1, x2, y, вкл);
                    else {
                        g.fill(x1 - 1, y - 1, x2 + 2, y + 2, -956301312);
                        g.fill(x1, y, x2 + 1, y + 1, вкл ? -1 : -8224120);
                    }
                }
                пред = n;
            }
        }
    }

    private Branches.Узел узел(int ряд, int ст) {
        for (Branches.Узел n : this.ветка.узлы()) {
            if (n.ряд() != ряд || n.ст() != ст) continue;
            return n;
        }
        return null;
    }

    private void кружок(DrawContext g, Branches.Узел n, int рост) {
        int cx = BranchScreen.цх(n);
        int cy = this.цу(n);
        g.draw();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (theme != null) {
            theme.node(g, cx, cy, рост, this.вид(n) == Branches.Вид.ЕСТЬ, this.можно(n));
            return;
        }
        g.drawGuiTexture(McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
        Branches.Вид в = this.вид(n);
        if (в == Branches.Вид.ЕСТЬ) {
            g.drawGuiTexture(McFriend.id("skills/branch_gold_" + рост), cx - 24, cy - 24, 48, 48);
        }
        g.drawGuiTexture(McFriend.id(в == Branches.Вид.ПУСТО ? (netherPage()?"skills/branch_locked_":"skills/branch_empty_") + рост : "skills/borya_3_" + рост), cx - 24, cy - 24, 48, 48);
    }

    private void значок(DrawContext g, Branches.Узел n, double f) {
        boolean веер;
        if (n.вид() == Branches.Вид.ПУСТО) {
            g.drawText(this.textRenderer, "?", BranchScreen.цх(n) - 2, this.цу(n) - 4, 0x9A9A9A, true);
            return;
        }
        float cx = (float)BranchScreen.цх(n) + n.sx();
        float cy = (float)this.цу(n) + n.sy() - (float)Math.max(0.0, f);
        float к = 1.0f + 0.12f * (float)f;
        if (n.иконка() != null) {
            // Спрайты сердец/лиц — не предметы, рисуем их самой текстурой.
            // f здесь — анимация наведения (0 у обычного узла), поэтому
            // альфу от неё брать нельзя: иконки «Дружбы» были невидимы.
            int sz = (int)(32.0f * к);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (theme instanceof FriendshipWindowArt) {
                // Keep the visible heart, not the asymmetric transparent sprite canvas, centered.
                FriendshipWindowArt.centeredHeart(g, n.иконка(), цх(n), цу(n), sz);
            } else {
                g.drawGuiTexture(n.иконка(), (int)(cx - (float)sz / 2.0f), (int)(cy - (float)sz / 2.0f), sz, sz);
            }
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            return;
        }
        float кт = 1.0f + 0.04f * (float)f;
        float сдв = 2.0f + (float)Math.max(0.0, f);
        float ал = (float)Math.min(1.0, Math.max(0.0, f * 4.0));
        float тень = 0.6f - 0.1f * (float)Math.max(0.0, f);
        boolean bl = веер = !n.веер().isEmpty() && f > 0.001;
        if (веер) {
            for (Branches.Веер в : n.веер()) {
                this.предмет(g, в.что(), cx + сдв, cy + сдв, кт, в.угол() * (float)f, n.рукX(), n.рукY(), 0.0f, 0.0f, 0.0f, 0.0f, ал * тень);
            }
        }
        this.предмет(g, n.значок(), cx + сдв, cy + сдв, кт, 0.0f, n.рукX(), n.рукY(), 1.0f, 0.0f, 0.0f, 0.0f, тень);
        if (веер) {
            for (Branches.Веер в : n.веер()) {
                this.предмет(g, в.что(), cx, cy, к, в.угол() * (float)f, n.рукX(), n.рукY(), 2.0f, 1.0f, 1.0f, 1.0f, ал);
            }
        }
        if (n.знак() == Branches.Знак.ВЗМАХ) {
            this.поверх(g, ВЗМАХ, cx, cy, к, 0, 0, 16, 32, 3.0f, 0.75f);
        }
        this.предмет(g, n.значок(), cx, cy, к, 0.0f, n.рукX(), n.рукY(), 4.0f, 1.0f, 1.0f, 1.0f, 1.0f);
        if (n.знак() == Branches.Знак.КРИТ) {
            this.поверх(g, КРИТ, cx, cy, к, 8, 0, 8, 8, 400.0f, 1.0f);
        }
    }

    private void предмет(DrawContext g, ItemStack s, float x, float y, float мас, float угол, float px, float py, float z, float r, float gg, float b, float a) {
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(x + px * мас, y + py * мас, z);
        if (угол != 0.0f) {
            pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(угол));
        }
        pose.translate(-16.0f * мас - px * мас, -16.0f * мас - py * мас, 0.0f);
        pose.scale(2.0f * мас, 2.0f * мас, 1.0f);
        RenderSystem.setShaderColor((float)r, (float)gg, (float)b, (float)a);
        g.drawItem(s, 0, 0);
        g.draw();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        pose.pop();
    }

    private void поверх(DrawContext g, Identifier tex, float x, float y, float мас, int u, int v, int размер, int текстура, float z, float a) {
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(x - 16.0f * мас, y - 16.0f * мас, z);
        pose.scale(2.0f * мас, 2.0f * мас, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)a);
        g.drawTexture(tex, u, v, размер, размер, 0.0f, 0.0f, текстура, текстура, текстура, текстура);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        pose.pop();
    }

    private void опыт(DrawContext g) {
        int очки;
        int ox = 185;
        int oy = 40;
        g.draw();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.drawGuiTexture(ОПЫТ_ФОН, ox - 91, oy, 182, 5);
        boolean своя = BranchPoints.своя(this.ветка.id());
        // Показываем заработанные очки ветки (неистраченные + покупки), а не
        // «ступень»: она упиралась в 3, хотя узлов пять, и три очка всё ещё
        // выглядели как первый уровень. Шкала — из пяти делений.
        int заработано = своя ? Math.min(5, BranchPoints.заработано(this.ветка.id())) : BoryaProgress.заработано();
        float доля = своя ? (float)заработано / 5.0f : BoryaProgress.доля();
        int пw = (int)Math.floor(182.0f * доля);
        if (пw > 0) {
            g.drawGuiTexture(ОПЫТ, 182, 5, 0, 0, ox - 91, oy, пw, 5);
        }
        очки = своя ? BranchPoints.очки(this.ветка.id()) : BoryaProgress.очки();
        if (очки > 0) {
            String тк = net.donila.friend.talk.Язык.ui("mcfriend.ui.points") + очки;
            g.drawText(this.textRenderer, тк, 353 - this.textRenderer.getWidth(тк), oy - 2, 8453920, true);
        }
        String ур = String.valueOf(заработано);
        int ux = ox - this.textRenderer.getWidth(ур) / 2 + 1;
        int uy = oy - 9;
        g.drawText(this.textRenderer, ур, ux + 1, uy, 0, false);
        g.drawText(this.textRenderer, ур, ux - 1, uy, 0, false);
        g.drawText(this.textRenderer, ур, ux, uy + 1, 0, false);
        g.drawText(this.textRenderer, ур, ux, uy - 1, 0, false);
        g.drawText(this.textRenderer, ур, ux, uy, 8453920, false);
    }

    private String предыдущий(Branches.Узел n) {
        Branches.Узел пред = this.узел(n.ряд(), n.ст() - 1);
        // Не понижаем регистр: в «Дружбе» римские цифры должны оставаться
        // заглавными — «Сначала: Сердце II», как и название ступени.
        return пред == null ? "" : пред.имя();
    }

    /**
     * Ветки сада/стада/дружбы покупаются по порядку. Исключение — старые
     * сохранения, где из-за прежней ошибки уже куплен узел дальше: тогда
     * недостающий узел разрешаем докупить, чтобы не запереть прогресс.
     */
    private String предок(Branches.Узел n) {
        if (this.ужеДальше(n)) {
            return null;
        }
        Branches.Узел пред = this.узел(n.ряд(), n.ст() - 1);
        return пред == null ? null : пред.id();
    }

    private boolean ужеДальше(Branches.Узел n) {
        for (Branches.Узел m : this.ветка.узлы()) {
            if (m.ряд() == n.ряд() && m.ст() > n.ст()
                && OpenSkills.открыт(this.ветка.id(), m.id())) {
                return true;
            }
        }
        return false;
    }

    private boolean можно(Branches.Узел n) {
        if (BranchPoints.своя(this.ветка.id())) {
            return BranchPoints.доступен(this.ветка.id(), n.id(), this.предок(n));
        }
        return BoryaProgress.доступен(this.ветка.id(), n.id());
    }

    private List<FightScreen.Строка> строки(Branches.Узел n) {
        FightScreen.Строка как;
        if (n.вид() == Branches.Вид.ПУСТО) {
            if(netherPage()) return List.of(new FightScreen.Строка(n.имя(),0xFFFFFF),new FightScreen.Строка(n.что(),0xAAAAAA),new FightScreen.Строка(net.donila.friend.talk.Язык.т(n.ст()==1?"mcfriend.skill_text.locked_for_now":"mcfriend.skill_text.learn_all_four_skills_in_the_previous_column_first"),0xD4B47A));
            return List.of(new FightScreen.Строка(net.donila.friend.talk.Язык.т(this.ветка.ряды().get(n.ряд())) + net.donila.friend.talk.Язык.ui("mcfriend.ui.tier") + n.ст(), 0xFFFFFF), new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.what_goes_here_we_ll_decide"), 0xAAAAAA));
        }
        if (this.вид(n) == Branches.Вид.ЕСТЬ) {
            как = new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.taken"), 0x55FF55);
        } else if (!this.можно(n)) {
            как = new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.first") + this.предыдущий(n), 0x8A8A8A);
        } else {
            int очки = BranchPoints.своя(this.ветка.id()) ? BranchPoints.очки(this.ветка.id()) : BoryaProgress.очки();
            if (очки <= 0) {
                String чем = net.donila.friend.talk.Язык.т(switch (this.ветка.id()) {
                    case "build" -> "mcfriend.skill_text.fill_a_hole_or_finish_a_building";
                    case "friend" -> "mcfriend.skill_text.stay_near_borya";
                    case "garden" -> "mcfriend.skill_text.work_the_garden_beds";
                    case "herd" -> "mcfriend.skill_text.feed_the_animals";
                    default -> "mcfriend.skill_text.earn_his_branch_perk";
                });
                как = new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.need_point") + чем, 0xFFAA00);
            } else {
                как = new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.can_take_need_a_point"), 0xFFAA00);
                как.хвост = net.donila.friend.talk.Язык.ui("mcfriend.ui.your");
                как.хвост2 = net.donila.friend.talk.Язык.ui("mcfriend.ui.crouch");
            }
        }
        ArrayList<FightScreen.Строка> стр = new ArrayList<FightScreen.Строка>();
        стр.add(new FightScreen.Строка(n.имя(), 0xFFFFFF));
        // Длинные описания (особенно «Строительство») не влезали в 370 px
        // и уезжали за край экрана — переносим по словам.
        for (net.minecraft.text.OrderedText кусок : this.textRenderer.wrapLines(Text.literal(n.что()), 220)) {
            стр.add(new FightScreen.Строка(BranchScreen.строка(кусок), 0xAAAAAA));
        }
        // В ветке Бори навыки идут по рядам, но сами ряды друг от друга
        // независимы: «Защита» не требует «Инструментов». Игроки этого
        // не понимали и думали, что всё надо качать строго по порядку.
        if ("borya".equals(this.ветка.id()) && !netherPage()) {
            for (net.minecraft.text.OrderedText кусок : this.textRenderer.wrapLines(Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.rows_are_independent_any_can_be_started_first")), 220)) {
                стр.add(new FightScreen.Строка(BranchScreen.строка(кусок), 0x7A7A7A));
            }
        }
        стр.add(как);
        return стр;
    }

    private void подсказка(DrawContext g, Branches.Узел n, long now, float справа) {
        List<FightScreen.Строка> строки = this.строки(n);
        double τ = (double)(now - this.подсказкаС) - 6000.0;
        for (FightScreen.Строка строка : строки) {
            if (строка.хвост == null) continue;
            строка.шире = FightScreen.зажать(τ / 300.0, 0.0, 1.0);
            строка.хвостА = BranchScreen.плавно(FightScreen.зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
            double τ2 = τ - 7800.0;
            строка.шире2 = FightScreen.зажать(τ2 / 300.0, 0.0, 1.0);
            строка.хвост2А = BranchScreen.плавно(FightScreen.зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
        }
        int w = 0;
        for (FightScreen.Строка s : строки) {
            w = Math.max(w, this.ширина(s));
        }
        int n2 = строки.size() == 1 ? 8 : строки.size() * 10;
        int cx = BranchScreen.цх(n);
        int cy = this.цу(n);
        int ay = cy - 12;
        boolean вправо = (float)(cx + 12 + w + 8) <= справа;
        int ox = вправо ? cx + 12 : cx - 12;
        int x = вправо ? ox + 4 : ox - w - 4;
        // Не даём подсказке уйти за край окна.
        int правыйКрай = (int)справа - w - 2;
        if (правыйКрай < 2) {
            правыйКрай = 2;
        }
        x = Math.max(2, Math.min(x, правыйКрай));
        int y = Math.max(2, ay - n2 - 4);
        double p = Math.min(1.0, (double)(now - this.подсказкаС) / 160.0);
        double м = Math.max(0.0, BranchScreen.сПерелётом(p));
        if (м < 0.01) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float)ox, (float)ay, 400.0f);
        pose.scale((float)м, (float)м, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        FightScreen.skillTooltipPanel(g, x, y, w, n2 + 2);
        int yy = y;
        for (int i = 0; i < строки.size(); ++i) {
            FightScreen.Строка s = строки.get(i);
            int c = 0xFF000000 | s.c;
            g.drawText(this.textRenderer, s.t, x, yy, c, true);
            if (s.хвост != null) {
                this.текст(g, s.хвост, x + this.textRenderer.getWidth(s.t) + 4, yy, FightScreen.сАльфой(c, s.хвостА));
            }
            if (s.хвост2 != null && s.хвост2А > 0.0) {
                int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
                this.текст(g, s.хвост2, x2, yy, FightScreen.сАльфой(c, s.хвост2А));
                RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)((float)s.хвост2А));
                FightScreen.картинка(g, FightScreen.ТРОЛЛЬ, x2 + this.textRenderer.getWidth(s.хвост2) + 4, (double)(yy + 4) - 6.0, FightScreen.КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64);
                RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            }
            yy += 10 + (i == 0 ? 2 : 0);
        }
        pose.pop();
    }

    private static String строка(net.minecraft.text.OrderedText t) {
        StringBuilder s = new StringBuilder();
        t.accept((i, style, cp) -> {
            s.appendCodePoint(cp);
            return true;
        });
        return s.toString();
    }

    private int ширина(FightScreen.Строка s) {
        int w = this.textRenderer.getWidth(s.t);
        if (s.хвост != null && s.шире > 0.0) {
            w += (int)Math.round((double)(4 + this.textRenderer.getWidth(s.хвост)) * s.шире);
        }
        if (s.хвост2 != null && s.шире2 > 0.0) {
            w += (int)Math.round((double)(this.textRenderer.getWidth(s.хвост2) + 4 + FightScreen.КАРТИНКА_Ш) * s.шире2);
        }
        return w;
    }

    private void текст(DrawContext g, String s, int x, int y, int argb) {
        if (argb >>> 24 >= 4) {
            g.drawText(this.textRenderer, s, x, y, argb, true);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Ход {
        int цель;
        double от;
        double v;
        long t0 = -1L;
        boolean идёт;

        private Ход() {
        }
    }
}

