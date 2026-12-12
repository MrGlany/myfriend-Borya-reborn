package net.donila.friend.client.skills;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;

/** Presentation of a five-node branch; purchasing and input remain in BranchScreen. */
interface BranchWindowTheme {
    BranchAnimation animation();
    void background(DrawContext g, TextRenderer text, String title, long now);
    void scene(DrawContext g, TextRenderer text, int column, boolean owned, boolean available, long now);
    void link(DrawContext g, int x1, int x2, int y, boolean owned);
    void node(DrawContext g, int x, int y, int hover, boolean owned, boolean available);
    SoundEvent purchaseSound();
}
