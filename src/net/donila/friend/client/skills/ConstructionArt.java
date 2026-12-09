package net.donila.friend.client.skills;

import net.minecraft.util.Identifier;

/** Draw existing vanilla block faces in the same pixel-art scale as skill items.
 * No baked illustration or external texture; honors the active resource pack. */
final class ConstructionArt {
    // Match SkillArt's 128px animation texture at the source, not by enlarging
    // a lossy 32px projection. Keep the same 32 GUI-unit footprint.
    private static final int SIZE = 128;
    private static final double GUI_SIZE = 32.0;

    private ConstructionArt() {}

    static boolean isCube(String name) {
        return "dirt".equals(name) || "oak_log".equals(name) || "bricks".equals(name) || "barrel".equals(name);
    }

    static SkillArt.Картинка cube(SkillArt art, String name) {
        String top = switch (name) {
            case "oak_log" -> "oak_log_top";
            case "barrel" -> "barrel_top";
            default -> name;
        };
        String side = "barrel".equals(name) ? "barrel_side" : name;
        SkillArt.Картинка a = art.картинка(Identifier.ofVanilla("textures/block/" + top + ".png"));
        SkillArt.Картинка b = art.картинка(Identifier.ofVanilla("textures/block/" + side + ".png"));
        return a == null || b == null ? null : project(a,b);
    }

    static SkillArt.Картинка project(SkillArt.Картинка top, SkillArt.Картинка side) {
        int[] pixels = new int[SIZE * SIZE];
        for (int y=0;y<SIZE;y++) for (int x=0;x<SIZE;x++) {
            // Work in the original 32-unit geometry at native raster resolution.
            double px = (x + 0.5) * GUI_SIZE / SIZE;
            double py = (y + 0.5) * GUI_SIZE / SIZE;
            double dx=(px-16)/14, dy=(py-2)/7;
            double u=(dy+dx)/2, v=(dy-dx)/2;
            if (inside(u,v)) {
                pixels[y*SIZE+x]=sample(top,u,v,1.0);
                continue;
            }
            if (px<16) {
                u=(px-2)/14;
                v=(py-9-7*u)/14;
                if (inside(u,v)) pixels[y*SIZE+x]=sample(side,u,v,0.82);
            } else {
                u=(px-16)/14;
                v=(py-16+7*u)/14;
                if (inside(u,v)) pixels[y*SIZE+x]=sample(side,u,v,0.64);
            }
        }
        return new SkillArt.Картинка(SIZE,SIZE,pixels);
    }

    private static boolean inside(double u,double v) {
        return u>=0 && u<1 && v>=0 && v<1;
    }

    private static int sample(SkillArt.Картинка image,double u,double v,double shade) {
        int c=image.p()[(int)(v*image.h())*image.w()+(int)(u*image.w())];
        int r=(int)((c>>>16&255)*shade), g=(int)((c>>>8&255)*shade), b=(int)((c&255)*shade);
        return (c&0xff000000)|(r<<16)|(g<<8)|b;
    }
}
