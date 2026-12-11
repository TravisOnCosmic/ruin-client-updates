package client.ashido.impl.modules.world;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

public class AutoRegen extends BaseModule {
   
    private Minecraft mc = Minecraft.getMinecraft();
    private Block activatedBlock;
    private int start;
    private int y;
    private boolean moved = false;
    public static OptionValue fly = new OptionValue("Fly", true);
    
    public AutoRegen() {
    	
    	setType(Type.WORLD);
    	
    	addValue(fly);
    }
}