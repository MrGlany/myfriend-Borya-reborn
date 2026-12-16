package net.donila.friend.task;

import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.FluidBlock;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.nbt.NbtCompound;

/** Заказ «добыть N блоков», который игрок даёт Боре через окно. */
public final class ЗаказДобычи {
    private boolean активен;
    private boolean waitingForPickaxe;
    private boolean craftSupply;
    public boolean craftSupply(){return craftSupply;}
    public void retainForCraft(){if(активен)craftSupply=true;}
    private String блок = "";
    private int надо;
    private int добыто;
    private UUID хозяин;
    private long revision;
    private long expeditionStart = -1;

    long revision() { return revision; }

    public boolean expedition() { return expeditionStart >= 0; }
    public boolean matchesTrip(СвояШахта.Поход trip) {
        return trip != null && expedition() && expeditionStart == trip.начат && хозяин != null && хозяин.equals(trip.чей);
    }
    public boolean requested(СвояШахта.Поход trip, Block block) {
        return активен && matchesTrip(trip) && matchesOrderSource(block);
    }

    /** These two output blocks are normally obtained by mining their natural source. */
    static boolean matchesSource(Block requested, Block source) {
        return requested != null && (requested == source
                || requested == net.minecraft.block.Blocks.COBBLESTONE && source == net.minecraft.block.Blocks.STONE
                || requested == net.minecraft.block.Blocks.COBBLED_DEEPSLATE && source == net.minecraft.block.Blocks.DEEPSLATE);
    }

    boolean matchesOrderSource(Block source) {
        Block target=resolve(блок);
        if(matchesSource(target,source))return true;
        if(!craftSupply||target==null)return false;
        String path=Registries.BLOCK.getId(target).getPath();
        var id=Registries.BLOCK.getId(source);
        return "minecraft".equals(id.getNamespace())&&"minecraft".equals(Registries.BLOCK.getId(target).getNamespace())
            &&path.endsWith("_ore")&&id.getPath().equals("deepslate_"+path);
    }
    boolean acceptsLoot(Block source, java.util.List<net.minecraft.item.ItemStack> loot) {
        Block target = resolve(блок);
        if (!matchesOrderSource(source) || loot.isEmpty()) return false;
        // A silk-touch pick must not credit intact stone as cobblestone.
        if (target == net.minecraft.block.Blocks.COBBLESTONE || target == net.minecraft.block.Blocks.COBBLED_DEEPSLATE)
            return loot.stream().anyMatch(stack -> stack.isOf(target.asItem()));
        return true;
    }
    public void bindExpedition(long start) { if (активен) expeditionStart = start; }
    public boolean waitingForPickaxe() { return waitingForPickaxe; }
    public void pauseForPickaxe() {
        if (активен && добыто < надо) { revision++; активен = false; waitingForPickaxe = true; }
    }
    public boolean resumeExpedition(long start) {
        if (!waitingForPickaxe || expedition() || добыто >= надо) return false;
        revision++;
        waitingForPickaxe = false;
        активен = true;
        expeditionStart = start;
        return true;
    }
    public void finish() { revision++; активен = false; waitingForPickaxe = false; }
    public void endTrip() {
        if (!waitingForPickaxe) finish();
        detachExpedition();
    }
    public void detachExpedition() { expeditionStart = -1; }


    public static Block resolve(String raw) {
        if (raw == null || raw.isBlank() || raw.length() > 256) return null;
        Identifier id = Identifier.tryParse(raw);
        if (id == null || !Registries.BLOCK.containsId(id)) return null;
        Block block = Registries.BLOCK.get(id);
        var state = block.getDefaultState();
        return state.isAir() || !HarvestTransaction.singleBlock(state) || block instanceof FluidBlock ? null : block;
    }

    public boolean активен() {
        return this.активен;
    }

    public void начать(UUID хозяин, String блок, int надо) {
        if (хозяин == null || resolve(блок) == null || надо < 1 || надо > 128) return;
        revision++;
        this.expeditionStart = -1;
        this.waitingForPickaxe = false;
        this.craftSupply = false;
        this.активен = true;
        this.хозяин = хозяин;
        this.блок = блок;
        this.надо = надо;
        this.добыто = 0;
    }

    public void сбросить() {
        revision++;
        this.активен = false;
        this.waitingForPickaxe = false;
        this.craftSupply = false;
        this.expeditionStart = -1;
        this.блок = "";
        this.надо = 0;
        this.добыто = 0;
        this.хозяин = null;
    }

    public String блок() {
        return this.блок;
    }

    public int надо() {
        return this.надо;
    }

    public int добыто() {
        return this.добыто;
    }

    public UUID хозяин() {
        return this.хозяин;
    }

    public void добыл(int n) {
        if (!активен || n <= 0) return;
        this.добыто += Math.min(n, this.надо - this.добыто);
        if (this.добыто >= this.надо) {
            this.активен = false;
        }
    }

    public void save(NbtCompound nbt) {
        NbtCompound т = new NbtCompound();
        т.putBoolean("активен", this.активен);
        т.putBoolean("WaitingForPickaxe", waitingForPickaxe);
        т.putBoolean("CraftSupply", craftSupply);
        if (expedition()) т.putLong("ExpeditionStart", expeditionStart);
        т.putString("блок", this.блок);
        т.putInt("надо", this.надо);
        т.putInt("добыто", this.добыто);
        if (this.хозяин != null) {
            т.putUuid("хозяин", this.хозяин);
        }
        nbt.put("ЗаказДобычи", (net.minecraft.nbt.NbtElement)т);
    }

    public void load(NbtCompound nbt) {
        this.сбросить();
        if (!nbt.contains("ЗаказДобычи")) {
            return;
        }
        NbtCompound т = nbt.getCompound("ЗаказДобычи");
        this.активен = т.getBoolean("активен");
        this.блок = т.getString("блок");
        this.надо = т.getInt("надо");
        this.добыто = т.getInt("добыто");
        if (т.containsUuid("хозяин")) {
            this.хозяин = т.getUuid("хозяин");
        }
        if (хозяин == null || resolve(блок) == null || надо < 1 || надо > 128) {
            сбросить();
            return;
        }
        expeditionStart = т.contains("ExpeditionStart", net.minecraft.nbt.NbtElement.LONG_TYPE) ? Math.max(-1, т.getLong("ExpeditionStart")) : -1;
        добыто = Math.max(0, Math.min(надо, добыто));
        craftSupply = т.getBoolean("CraftSupply");
        waitingForPickaxe = т.getBoolean("WaitingForPickaxe") && добыто < надо;
        активен = активен && !waitingForPickaxe && добыто < надо;
    }
}

