package net.donila.friend.task;

import java.util.UUID;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Persistent server-owned manufacturing order. Produced items are reserved separately. */
public final class CraftOrder {
    private UUID owner;
    private Item item=Items.AIR;
    private int count, done, revision;
    private boolean active;
    private String phase="idle";
    private Item current=Items.AIR;
    private int missing;
    public UUID owner(){return owner;}
    public Item item(){return item;}
    public int count(){return count;}
    public int done(){return done;}
    public int revision(){return revision;}
    public boolean active(){return active;}
    public String phase(){return phase;}
    public Item current(){return current;}
    public int missing(){return missing;}
    public static Item resolve(String raw){
        if(raw==null||raw.length()>256)return Items.AIR;
        Identifier id=Identifier.tryParse(raw);
        return id!=null&&Registries.ITEM.containsId(id)?Registries.ITEM.get(id):Items.AIR;
    }
    public boolean start(UUID owner,Item item,int count){
        if(active||owner==null||item==null||item==Items.AIR||count<1||count>128)return false;
        this.owner=owner;this.item=item;this.count=count;done=0;active=true;revision++;
        phase("search",item,count);return true;
    }
    public void phase(String key,Item item,int amount){phase=key;current=item;missing=Math.max(0,amount);}
    public void credit(int n){
        if(!active||n<=0)return;
        done+=Math.min(n,count-done);
        if(done==count){active=false;phase("finished",item,0);}
    }
    public void cancel(){active=false;revision++;phase("cancelled",item,0);}
    public void save(NbtCompound root){
        if(owner==null)return;
        NbtCompound tag=new NbtCompound();
        tag.putUuid("Owner",owner);tag.putString("Item",Registries.ITEM.getId(item).toString());
        tag.putInt("Count",count);tag.putInt("Done",done);tag.putBoolean("Active",active);
        root.put("CraftOrderV1",tag);
    }
    public void load(NbtCompound root){
        cancel();owner=null;item=Items.AIR;count=done=0;
        var tag=root.getCompound("CraftOrderV1");
        if(!tag.containsUuid("Owner"))return;
        if(!start(tag.getUuid("Owner"),resolve(tag.getString("Item")),tag.getInt("Count")))return;
        done=Math.max(0,Math.min(count,tag.getInt("Done")));
        active=tag.getBoolean("Active")&&done<count;
        phase(active?"search":done==count?"finished":"cancelled",item,0);
    }
}
