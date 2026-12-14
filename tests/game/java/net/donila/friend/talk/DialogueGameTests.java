package net.donila.friend.talk;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class DialogueGameTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "speechStyle")
    public void boryaSpeechPreservesAuthoredCaseAndNewContinuations(TestContext c) {
        var who=net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(who!=null,"companion fixture");
        try {
            var phrase=Lines.parseDialogue("О, корова! МУУУ! [пауза 0.5] ну ладно.");
            who.bubble().сказать(phrase,null);
            c.assertTrue(who.bubble().текст().equals("О, корова!"),"original opening was lowercased");
            c.assertTrue(who.bubble().прозвучали().getFirst().текст().equals("О, корова! МУУУ! ну ладно."),"history lost authored case");
            for(int i=0;i<Bubble.висеть(phrase.куски().getFirst());i++) who.bubble().tick();
            c.assertTrue(who.bubble().текст().equals("МУУУ!"),"original emphatic caps lost");
            c.assertTrue(phrase.куски().getLast().пауза()==10,"pause changed");
            for(int i=0;i<Bubble.висеть(phrase.куски().get(1))+10;i++) who.bubble().tick();
            c.assertTrue(who.bubble().текст().equals("ну ладно."),"continuation or pause lost");
            who.bubble().замолчать();
            var english=Lines.parseDialogue("Wow! I am in the Nether. look!");
            who.bubble().сказать(english,null);
            c.assertTrue(who.bubble().прозвучали().getFirst().текст().equals("Wow! I am in the Nether. look!"),"English names or pronouns changed");
            try(var scope=Язык.scope("ru_ru")) {
                var old=Lines.все(net.donila.friend.McFriend.id("bed_go"));
                c.assertTrue(old.stream().anyMatch(p->p.текст().equals("Ночь. Пора в кровать.")),"original catalog capitalization changed");
                var newLines=Lines.все(net.donila.friend.McFriend.id("nether_enter"));
                c.assertTrue(newLines.stream().anyMatch(p->p.текст().equals("О-о-о! вот это да. смотри, тут всё светится!")),"new continuation style missing");
            }
            c.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "experiencedMineDialogue")
    public void unlockedMineInvitationsNeverClaimInexperience(TestContext c) {
        String[] files={"mine_ask_along","mine_ask_yes","mine_ask_no","ask_mine_day","ask_mine_day_yes","ask_mine_day_no"};
        for(String locale:new String[]{"ru_ru","en_us"})try(var scope=Язык.scope(locale)){
            for(String file:files){
                var phrases=Lines.все(net.donila.friend.McFriend.id(file));
                c.assertTrue(phrases.size()==(file.equals("mine_ask_along")?13:15),"missing invitation variants: "+locale+"/"+file);
                for(var phrase:phrases){
                    String line=phrase.текст().toLowerCase(java.util.Locale.ROOT);
                    for(String bad:new String[]{"науч", "учи меня", "ни разу", "ещё не умею", "моя первая шахта", "теперь и я хожу", "learn", "teach me", "never been", "first mine", "don't know how", "now i go"})
                        c.assertFalse(line.contains(bad),"inexperienced mining dialogue: "+locale+"/"+file+": "+line);
                }
            }
        }
        c.complete();
    }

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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "viewerLocale")
    public void sameBubbleUsesViewerLanguage(TestContext c) {
        var who = net.donila.friend.entity.ModEntities.BORYA.create(c.getWorld());
        try (var scope = Язык.scope("ru_ru")) {
            var phrase = Lines.все(net.donila.friend.McFriend.id("idle_thought")).get(3);
            who.bubble().сказать(phrase, null);
            c.assertTrue(who.bubble().текстДля("ru_ru").equals("Вот бы сейчас рыбку."), "Russian viewer got wrong line");
            c.assertTrue(who.bubble().текстДля("en_us").equals("Could really go for a fish right now."), "English viewer got wrong line");
            who.bubble().замолчать();
            c.assertTrue(who.bubble().текстДля("ru_ru").isEmpty() && who.bubble().текстДля("en_us").isEmpty(), "stale localized subtitles");
            try (var english = Язык.scope("en_us")) {
                var other = Lines.все(net.donila.friend.McFriend.id("idle_thought")).get(3);
                who.bubble().сказать(other, null);
                c.assertTrue(who.bubble().текстДля("ru_ru").equals("Вот бы сейчас рыбку."), "English owner leaked locale");
                c.assertTrue(who.bubble().текстДля("en_us").equals("Could really go for a fish right now."), "English owner line changed");
            }
            c.complete();
        } finally { who.discard(); }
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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherDialogue")
    public void netherCatalogHasAllMobsAndBothLanguages(TestContext c) {
        for (String language : java.util.List.of("ru_ru","en_us")) {
            try (var scope = Язык.scope(language)) {
                for (String mob : java.util.List.of("piglin","piglin_brute","zombified_piglin","hoglin","zoglin","strider","blaze","ghast","magma_cube","wither_skeleton","skeleton","enderman","wither")) {
                    var id=net.minecraft.util.Identifier.ofVanilla(mob);
                    c.assertTrue(Lines.все(id).size()>=4,"missing variants "+language+" "+mob);
                }
                for (String event : java.util.List.of("nether_enter","nether_return","nether_portal_ready","nether_lava","nether_glowstone","nether_quartz","nether_gold","nether_crimson","nether_warped","nether_soul_sand","nether_basalt","nether_blackstone","nether_netherrack","nether_ambient","nether_wait","nether_piglin_angry","nether_zpiglin_angry","nether_enderman_angry")) {
                    var id=net.donila.friend.McFriend.id(event);
                    c.assertTrue(Lines.все(id).size()>=4,"missing variants "+language+" "+event);
                }
                c.assertTrue(Lines.взгляд(net.donila.friend.McFriend.id("nether_enter"))==6,"arrival expression");
            }
        }
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "netherLanding")
    public void portalLandingRejectsLavaFireMagmaAndMissingFloor(TestContext c) {
        var world=c.getWorld();
        var p=c.getAbsolutePos(new net.minecraft.util.math.BlockPos(2,2,2));
        var blocks=net.minecraft.block.Blocks.STONE.getDefaultState();
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            world.setBlockState(p.add(x,-1,z),blocks);
            for(int y=0;y<=3;y++)world.setBlockState(p.add(x,y,z),net.minecraft.block.Blocks.AIR.getDefaultState());
        }
        var heat=net.donila.friend.move.Heat.NONE;
        c.assertTrue(net.donila.friend.task.NetherJourney.safe(world,p,0.6,1.8,null,heat),"solid dry floor rejected");
        for (var bad:java.util.List.of(net.minecraft.block.Blocks.LAVA,net.minecraft.block.Blocks.FIRE,net.minecraft.block.Blocks.STONE)) {
            world.setBlockState(p,bad.getDefaultState());
            c.assertFalse(net.donila.friend.task.NetherJourney.safe(world,p,0.6,1.8,null,heat),"unsafe feet "+bad);
        }
        world.setBlockState(p,net.minecraft.block.Blocks.AIR.getDefaultState());
        for(var bad:java.util.List.of(net.minecraft.block.Blocks.AIR,net.minecraft.block.Blocks.MAGMA_BLOCK,net.minecraft.block.Blocks.LAVA)){
            world.setBlockState(p.down(),bad.getDefaultState());
            c.assertFalse(net.donila.friend.task.NetherJourney.safe(world,p,0.6,1.8,null,heat),"unsafe support "+bad);
        }
        world.setBlockState(p.down(),blocks);
        world.setBlockState(p.east(),net.minecraft.block.Blocks.LAVA.getDefaultState());
        c.assertFalse(net.donila.friend.task.NetherJourney.safe(world,p,0.6,1.8,null,heat),"adjacent lava accepted");
        c.complete();
    }

}
