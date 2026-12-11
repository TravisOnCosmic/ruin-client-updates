package client.ashido.impl.modules.render;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.lwjgl.input.Keyboard;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;

public class NoHurtCam extends BaseModule {
	public NoHurtCam() {
		setType(Type.RENDER);
		setName("NoHurtCam");
	}

	@Override
	public void onEnable() {

	}

	@Override
	public void onDisable() {

	}
}
