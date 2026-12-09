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
}
