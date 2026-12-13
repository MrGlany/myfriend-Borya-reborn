package net.donila.friend.client.skills;

import java.util.List;

/** Display-only groups. Actual prerequisites are always checked by the server. */
enum BoryaPages {
    TOOLS("tools",List.of("и1","и2","и3","и4","и5","защита","сила","быстро","долгожитель"),0xE2B978),
    HOME("home",List.of("грядка","звери","рыбалка","улов","подарки"),0xC4DA91),
    EXPLORE("explore",List.of("бой","шахта","добыча","фонарик","удача","дозор"),0xA7D1CF),
    NETHER("nether",List.of("nether_travel"),0xE6A58D);

    final String key;
    final List<String> ids;
    final int accent;
    BoryaPages(String key,List<String> ids,int accent) {
        this.key=key;this.ids=ids;this.accent=accent;
    }
    static final int TAB_X=10,TAB_Y=52,TAB_W=87,TAB_H=18;
    static BoryaPages tab(double x,double y) {
        if(x<TAB_X||x>=TAB_X+TAB_W*values().length||y<TAB_Y||y>=TAB_Y+TAB_H)return null;
        return values()[(int)((x-TAB_X)/TAB_W)];
    }
    int x(String id) {
        int i=ids.indexOf(id);
        if(i<0)throw new IllegalArgumentException(id);
        return switch(this){
            case TOOLS -> i<5?45+70*i:80+70*(i-5);
            case HOME -> 45+70*i;
            case EXPLORE -> 40+58*i;
            case NETHER -> 185;
        };
    }
    int y(String id) {
        int i=ids.indexOf(id);
        if(i<0)throw new IllegalArgumentException(id);
        return this==TOOLS?(i<5?94:145):this==EXPLORE?104:106;
    }
    boolean tool(String id){return this==TOOLS&&ids.indexOf(id)>=0&&ids.indexOf(id)<5;}
    boolean linked(String a,String b) {
        return tool(a)&&tool(b)&&ids.indexOf(b)==ids.indexOf(a)+1;
    }
    String key(String suffix) {return "mcfriend.ui.borya_page."+key+"."+suffix;}
    static double smooth(double value) {
        double t=Math.max(0,Math.min(1,value));return t*t*(3-2*t);
    }
    double reveal(String id,long elapsed) {
        return smooth((elapsed-38L*ids.indexOf(id))/200.0);
    }
}
