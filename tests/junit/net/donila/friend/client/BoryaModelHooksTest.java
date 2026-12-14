package net.donila.friend.client;

import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** The named Yarn callbacks must actually override the vanilla renderer's erased methods. */
final class BoryaModelHooksTest {
    @Test
    void rendererDispatchesToBoryaModel() throws Exception {
        Class<?> model=Class.forName("net.donila.friend.client.BoryaModel",false,getClass().getClassLoader());
        assertTrue(PlayerEntityModel.class.isAssignableFrom(model));
        var angles=model.getDeclaredMethod("setAngles",WalkerEntity.class,
                float.class,float.class,float.class,float.class,float.class);
        var prepare=model.getDeclaredMethod("animateModel",WalkerEntity.class,
                float.class,float.class,float.class);
        assertEquals(void.class,angles.getReturnType());
        assertEquals(void.class,prepare.getReturnType());
        var bridge=model.getMethod("setAngles",LivingEntity.class,
                float.class,float.class,float.class,float.class,float.class);
        var prepareBridge=model.getMethod("animateModel",LivingEntity.class,
                float.class,float.class,float.class);
        assertEquals(model,bridge.getDeclaringClass(),"renderer bypasses custom body animation");
        assertEquals(model,prepareBridge.getDeclaringClass(),"renderer bypasses custom model preparation");
        assertTrue(bridge.isBridge());
        assertTrue(prepareBridge.isBridge());
    }
}
