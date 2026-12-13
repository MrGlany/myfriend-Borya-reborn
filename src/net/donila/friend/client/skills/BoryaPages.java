package net.donila.friend.client.skills;

import java.util.List;

/** Display-only groups. Skill IDs and purchase prerequisites live on the server. */
enum BoryaPages {
    TOOLS("tools",List.of("и1","и2","и3","и4","и5"),0xD6B47A),
    HOME("home",List.of("грядка","звери","рыбалка","улов","подарки"),0xA8CF83),
    EXPLORE("explore",List.of("бой","шахта","добыча","фонарик","удача","дозор"),0x8ABCCB),
    BODY("body",List.of("защита","сила","быстро","долгожитель"),0xE2A18B),
    NETHER("nether",List.of("nether_travel"),0xE19480);

    final String key;
    final List<String> ids;
    final int accent;
    BoryaPages(String key,List<String> ids,int accent) {
        this.key=key;this.ids=ids;this.accent=accent;
    }
    static final int TAB_X=10,TAB_Y=51,TAB_W=70,TAB_H=20;
    static BoryaPages tab(double x,double y) {
        if(x<TAB_X||x>=TAB_X+TAB_W*values().length||y<TAB_Y||y>=TAB_Y+TAB_H)return null;
        return values()[(int)((x-TAB_X)/TAB_W)];
    }
    int x(String id) {
        int i=ids.indexOf(id);
        if(i<0)throw new IllegalArgumentException(id);
        if(this==TOOLS)return 45+70*i;
        if(this==NETHER)return 241;
        return 164+76*(i%3);
    }
    int y(String id) {
        int i=ids.indexOf(id);
        if(i<0)throw new IllegalArgumentException(id);
        return this==TOOLS?109:this==NETHER?116:105+76*(i/3);
    }
    boolean linked(String a,String b) {
        return this==TOOLS&&ids.indexOf(a)>=0&&ids.indexOf(b)==ids.indexOf(a)+1;
    }
    String key(String suffix) {return "mcfriend.ui.borya_page."+key+"."+suffix;}
    static double smooth(double value) {
        double t=Math.max(0,Math.min(1,value));return t*t*(3-2*t);
    }
    double reveal(String id,long elapsed) {
        return smooth((elapsed-55L*ids.indexOf(id))/220.0);
    }
}
