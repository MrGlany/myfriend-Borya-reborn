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
        return switch(this){
            case TOOLS -> i<5?95:145;
            case HOME, EXPLORE -> 103;
            case NETHER -> 94;
        };
    }
    // The visible ring and its caption share one anchor; these are also the hit bounds.
    static final int NODE_RADIUS=18, LABEL_OFFSET=19, LABEL_HEIGHT=20;
    static final int BODY_LEFT=10,BODY_RIGHT=360,BODY_TOP=73,BODY_BOTTOM=235;
    static final int NETHER_NOTICE_Y=135;
    int labelWidth(String id) {
        return tool(id)?30:switch(this){
            case EXPLORE -> 54;
            case NETHER -> 138;
            default -> 66;
        };
    }
    int labelTop(String id){return y(id)+LABEL_OFFSET;}
    int captionBottom(){return ids.stream().mapToInt(id->labelTop(id)+LABEL_HEIGHT).max().orElse(BODY_TOP);}
    int sceneTop(){return this==NETHER?151:captionBottom()+10;}
    boolean contains(String id,double px,double py){
        int cx=x(id),cy=y(id),half=labelWidth(id)/2;
        return Math.hypot(px-cx,py-cy)<=NODE_RADIUS
                ||px>=cx-half&&px<cx+half&&py>=labelTop(id)&&py<labelTop(id)+LABEL_HEIGHT;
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
