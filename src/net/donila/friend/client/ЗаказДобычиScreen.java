package net.donila.friend.client;

import net.donila.friend.entity.ЗаказДобычиМеню;
import net.donila.friend.net.ЗаказДобычиПакет;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@Environment(value = EnvType.CLIENT)
public final class ЗаказДобычиScreen extends HandledScreen<ЗаказДобычиМеню> {
    private static final int ШИРИНА = 176;
    private static final int ВЫСОТА = 190;
    private TextFieldWidget блокПоле;
    private TextFieldWidget число;
    private String изСлота = "";

    public ЗаказДобычиScreen(ЗаказДобычиМеню меню, PlayerInventory твой, Text title) {
        super(меню, твой, title);
        this.backgroundWidth = ШИРИНА;
        this.backgroundHeight = ВЫСОТА;
        this.playerInventoryTitleY = ВЫСОТА - 94;
    }

    @Override
    public void init() {
        String previousBlock=блокПоле==null?"stone":блокПоле.getText();
        String previousCount=число==null?"64":число.getText();
        super.init();
        this.блокПоле = new TextFieldWidget(this.textRenderer, this.x + 8, this.y + 20, 64, 16, Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.block")));
        this.блокПоле.setMaxLength(48);
        this.блокПоле.setText(previousBlock);
        this.addDrawableChild(this.блокПоле);
        this.число = new TextFieldWidget(this.textRenderer, this.x + 8, this.y + 45, 60, 16, Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.count")));
        this.число.setMaxLength(4);
        this.число.setText(previousCount);
        this.addDrawableChild(this.число);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(this.x, this.y, this.x + ШИРИНА, this.y + ВЫСОТА, 0xC8101010);
        context.drawBorder(this.x, this.y, ШИРИНА, ВЫСОТА, 0xFFB89040);
        // Раньше фон рисовался простой заливкой, поэтому слот-образец был
        // невидим до наведения. Теперь у каждого слота есть ванильная рамка.
        Identifier слот = Identifier.ofVanilla("container/slot");
        for (Slot с : this.handler.slots) {
            context.drawGuiTexture(слот, this.x + с.x - 1, this.y + с.y - 1, 18, 18);
        }
        context.drawTextWithShadow(this.textRenderer, Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.sample")), this.x + 128, this.y + 24, 0xAAAAAA);
        // Кнопки раньше были только в mouseClicked — на экране их не было
        // видно вообще. Рисуем обычные прямоугольники с подписями.
        ЗаказДобычиScreen.кнопка(context, this.textRenderer, this.x + 8, this.y + 70, 72, net.donila.friend.talk.Язык.ui("mcfriend.ui.start"), mouseX, mouseY);
        ЗаказДобычиScreen.кнопка(context, this.textRenderer, this.x + 92, this.y + 70, 72, net.donila.friend.talk.Язык.ui("mcfriend.ui.cancel"), mouseX, mouseY);
    }

    private static void кнопка(DrawContext context, net.minecraft.client.font.TextRenderer шрифт, int x, int y, int ш, String текст, int мышьX, int мышьY) {
        boolean над = мышьX >= x && мышьX < x + ш && мышьY >= y && мышьY < y + 20;
        context.fill(x, y, x + ш, y + 20, над ? 0xFF5A4A28 : 0xFF3A3020);
        context.drawBorder(x, y, ш, 20, 0xFFB89040);
        context.drawCenteredTextWithShadow(шрифт, Text.literal(текст), x + ш / 2, y + 6, над ? 0xFFFFA0 : 0xFFFFFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Блок из слота перезаписывает поле только когда слот реально изменился.
        if (this.handler.естьОбразец() && !this.handler.блок().equals(this.изСлота)) {
            this.изСлота = this.handler.блок();
            this.блокПоле.setText(this.изСлота);
        }
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(this.textRenderer, Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.block_name_or_sample_in_slot")), this.x + 8, this.y + 7, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.count_1_128_radius_48")), this.x + 8, this.y + 38, 0xAAAAAA);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if(button!=0)return super.mouseClicked(mouseX,mouseY,button);
        if(client==null || client.currentScreen!=this || client.player==null || client.player.currentScreenHandler!=handler
                || !ClientPlayNetworking.canSend(ЗаказДобычиПакет.TYPE))return false;
        int kx = this.x + 8;
        int ky = this.y + 70;
        int kx2 = this.x + 92;
        if (mouseX >= kx && mouseX < kx + 72 && mouseY >= ky && mouseY < ky + 20) {
            // Если в слоте лежит образец, он важнее текстового поля: игрок
            // мог не успеть увидеть, как поле перезаписалось.
            String блок = this.handler.естьОбразец() ? this.handler.блок() : this.блокПоле.getText().trim();
            if (блок.isEmpty()) {
                блок = "stone";
            }
            int n;
            try {
                n = Integer.parseInt(this.число.getText().trim());
            }
            catch (NumberFormatException fault) {
                n = 64;
            }
            ClientPlayNetworking.send(new ЗаказДобычиПакет(блок, Math.max(1, Math.min(128, n)), false, this.handler.syncId));
            this.close();
            return true;
        }
        if (mouseX >= kx2 && mouseX < kx2 + 72 && mouseY >= ky && mouseY < ky + 20) {
            ClientPlayNetworking.send(new ЗаказДобычиПакет("", 0, true, this.handler.syncId));
            this.close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
