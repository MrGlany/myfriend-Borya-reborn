package net.donila.friend.diary;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class DiaryTest {
    @Test void uninterruptedRoutineKeepsOnlyRecentDayInSavedJournal() {
        Diary diary = new Diary();
        diary.write(0L, "old_event", "", "", 1, "");
        for (long tick = 0; tick <= 240000L; tick++) {
            diary.мелочь(tick, "walking", "", "");
        }
        // Do not call all(): that would prune the journal and hide the regression.
        NbtCompound saved = new NbtCompound();
        diary.save(saved);
        var entries = saved.getList("Журнал", NbtElement.COMPOUND_TYPE);
        assertEquals(4, entries.size());
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i);
            assertEquals("мелочи", entry.getString("что"));
            assertTrue(entry.getLong("когда") >= 216000L);
        }
    }

    @Test void journalAmountNeverWrapsNegative() {
        Diary diary = new Diary();
        diary.write(10L, "items", "", "", Integer.MAX_VALUE - 1, "");
        diary.write(11L, "items", "", "", 10, "");
        assertEquals(Integer.MAX_VALUE, diary.amount(12L, "items", 10L));
        assertEquals(10, diary.amount(12L, "items", 1L));
    }

    @Test void clockRewindDiscardsFutureRoutineSummary() {
        Diary diary = new Diary();
        for (long tick = 10000L; tick < 10600L; tick++) diary.мелочь(tick, "walking", "", "");
        for (long tick = 0L; tick <= 6000L; tick++) diary.мелочь(tick, "walking", "", "");
        var entries = diary.all(6000L);
        assertEquals(1, entries.size());
        assertEquals(0L, entries.getFirst().when());
    }
}
