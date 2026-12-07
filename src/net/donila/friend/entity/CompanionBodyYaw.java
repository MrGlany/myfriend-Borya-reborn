package net.donila.friend.entity;

import net.minecraft.util.math.MathHelper;

/** Original head/body alignment rules, without entity or world mutation. */
final class CompanionBodyYaw {
    private int stillTicks;
    private float previousHead;
    record Yaw(float body, float head) {}

    Yaw tick(double dx,double dz,float yaw,float head,float body,float limit,boolean passenger,boolean looking) {
        if(dx*dx+dz*dz>2.500000277905201E-7) {
            body=yaw;
            previousHead=head=MathHelper.clampAngle(head,body,limit);
            stillTicks=0;
        } else if(!passenger) {
            if(looking) {
                body=MathHelper.clampAngle(body,head,limit-10);
                previousHead=head;
                stillTicks=0;
            } else if(Math.abs(head-previousHead)>15) {
                previousHead=head;
                stillTicks=0;
                body=MathHelper.clampAngle(body,head,limit);
            } else if(++stillTicks>10) {
                float fraction=MathHelper.clamp((stillTicks-10)/10.0f,0,1);
                body=MathHelper.clampAngle(body,head,limit*(1-fraction));
            }
        }
        return new Yaw(body,head);
    }
}
