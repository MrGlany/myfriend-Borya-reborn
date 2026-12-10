package net.donila.friend.talk;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class DialogueGameTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dialoguePause")
    public void trailingAndFractionalPausesPreserveSpeech(TestContext c) {
        var phrase = Lines.parseDialogue("Oops. Well... let's go. [пауза 1] [взгляд испуг] [неуверенный] [пятится]");
        c.assertFalse(phrase.пусто(), "original English phrase discarded");
        c.assertTrue(phrase.текст().equals("Oops. Well... let's go."), "subtitle changed");
        c.assertTrue(phrase.пятится(), "behavior tag lost");
        var tail = phrase.куски().getLast();
        c.assertTrue(tail.текст().isEmpty() && tail.пауза() == 20 && !tail.мурчит(), "missing silent final pause");
        c.assertTrue(Bubble.висеть(tail) == 0, "silent pause adds extra subtitle time");
        var inline = Lines.parseDialogue("Привет! [пауза 0.5] Пошли.");
        c.assertTrue(inline.куски().size()==2 && inline.куски().get(1).пауза()==10, "decimal pause split at punctuation");
        c.assertTrue(Lines.parseDialogue("Привет! [пауза 0,5] Пошли.").куски().get(1).пауза()==10, "comma pause");
        c.complete();
    }

    private static void locale(net.minecraft.server.network.ServerPlayerEntity player, String language) {
        var old = player.getClientOptions();
        player.setClientOptions(new net.minecraft.network.packet.c2s.common.SyncedClientOptions(
                language, old.viewDistance(), old.chatVisibility(), old.chatColorsEnabled(),
                old.playerModelParts(), old.mainArm(), old.filtersText(), old.allowsServerListing()));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ownerLocale")
    public void twoOwnersKeepIndependentCatalogsAndRestoreScope(TestContext c) {
        var ru = net.donila.friend.test.ConnectedTestPlayer.create(c);
        var en = net.donila.friend.test.ConnectedTestPlayer.create(c);
        var a = net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        var b = net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        try {
            locale(ru, "ru_ru");
            locale(en, "en_us");
            a.хозяин(ru.getUuid());
            b.хозяин(en.getUuid());
            var id = net.donila.friend.McFriend.id("idle_thought");
            String outer = Язык.код();
            try (var scope = Язык.scope(a)) {
                var russian = Lines.все(id);
                c.assertTrue(!russian.isEmpty() && russian.stream().anyMatch(p -> p.текст().contains("рыбку")), "Russian catalog absent");
                try (var nested = Язык.scope(b)) {
                    var english = Lines.все(id);
                    c.assertTrue(!english.isEmpty() && english.stream().anyMatch(p -> p.текст().contains("fish")), "English catalog absent");
                    c.assertTrue(!english.equals(russian), "catalogs mixed");
                    c.assertTrue(Lines.все(id).size() == russian.size(), "approved translations differ in count");
                }
                c.assertTrue(Lines.все(id).equals(russian), "nested scope changed Russian catalog");
            }
            c.assertTrue(Язык.код().equals(outer), "locale leaked after scope");
            locale(en, "ru_ru");
            c.assertTrue(b.dialogueLanguage().equals("ru_ru"), "live language change ignored");
            locale(en, "en_us");
            c.assertTrue(b.dialogueLanguage().equals("en_us") && a.dialogueLanguage().equals("ru_ru"), "owner language crossed");
            var tag = new net.minecraft.nbt.NbtCompound();
            b.writeCustomDataToNbt(tag);
            c.assertTrue(tag.getString("OwnerLanguage").equals("en_us"), "offline locale not saved");
            b.хозяин(java.util.UUID.randomUUID());
            c.assertTrue(b.dialogueLanguage().equals("ru_ru"), "new owner inherited old locale");
            c.complete();
        } finally {
            a.discard();
            b.discard();
            c.getWorld().getServer().getPlayerManager().remove(en);
            c.getWorld().getServer().getPlayerManager().remove(ru);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "literalSubstitution")
    public void dialogueValuesAreLiteralAndNeverRecursivelyExpanded(TestContext c) {
        var phrase = new Lines.Фраза(java.util.List.of(new Lines.Кусок("{item}! {item} / {unknown} / {other}", 3, "спокойно", 5)), 3, "спокойно");
        var replaced = phrase.подставить(java.util.Map.of("item", "{item}", "other", "{item}$"));
        c.assertTrue(replaced.текст().equals("{item}! {item} / {unknown} / {item}$"), "replacement expanded inserted text or lost unknown token");
        var normal = phrase.подставить(java.util.Map.of("item", "stone", "other", "wood"));
        c.assertTrue(normal.текст().equals("Stone! Stone / {unknown} / wood"), "normal substitution or capitalization changed");
        c.assertTrue(normal.куски().getFirst().пауза() == 5 && normal.куски().getFirst().взгляд() == 3, "presentation metadata lost");
        c.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherMemory")
    public void netherMemoryKeepsHomeButNotOldInventory(TestContext c) {
        var memory = new net.donila.friend.task.NetherMemory();
        var original = new net.minecraft.nbt.NbtCompound();
        original.putString("Дом", "overworld-house");
        original.putInt("Инвентарь", 7);
        memory.write(original, "minecraft:overworld", true);
        var away = new net.donila.friend.task.NetherMemory();
        var nether = away.read(original, "minecraft:the_nether");
        c.assertTrue(away.authorized() && !nether.contains("Дом"), "Overworld coordinates leaked");
        nether.putInt("Инвентарь", 19);
        away.write(nether, "minecraft:the_nether", false);
        var restored = new net.donila.friend.task.NetherMemory().read(nether, "minecraft:overworld");
        c.assertTrue(restored.getString("Дом").equals("overworld-house"), "home lost");
        c.assertTrue(restored.getInt("Инвентарь")==19, "inventory rolled back");
        c.complete();
    }

}
