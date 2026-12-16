package net.donila.friend.home;
import net.donila.friend.McFriend;
import net.donila.friend.net.PacketBounds;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record StockPaws(Identifier dimension,long[] positions) implements CustomPayload {
    public static final Id<StockPaws> TYPE=new Id<>(McFriend.id("stock_paws"));
    public static final PacketCodec<PacketByteBuf,StockPaws> CODEC=CustomPayload.codecOf(StockPaws::write,StockPaws::read);
    public Id<? extends CustomPayload> getId(){return TYPE;}
    private void write(PacketByteBuf buf){buf.writeIdentifier(dimension);buf.writeLongArray(positions);}
    private static StockPaws read(PacketByteBuf buf){
        Identifier dimension=buf.readIdentifier();
        int n=PacketBounds.count(buf,512,Long.BYTES,"stock paw positions");
        long[] positions=new long[n];for(int i=0;i<n;i++)positions[i]=buf.readLong();
        return new StockPaws(dimension,positions);
    }
}
