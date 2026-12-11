package client.ashido.impl.modules.render;

import client.ashido.base.module.BaseModule;

/** Cosmetic dropped-item poses only; never alters entity physics. */
public final class ItemPhysics extends BaseModule {
    private static ItemPhysics instance;
    public ItemPhysics() {
        instance = this;
        setName("Item Physics");
        setType(Type.RENDER);
    }
    public static boolean active() {
        return instance != null && instance.isEnabled();
    }
}
