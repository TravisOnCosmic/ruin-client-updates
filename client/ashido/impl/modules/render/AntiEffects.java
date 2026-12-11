package client.ashido.impl.modules.render;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.value.types.OptionValue;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class AntiEffects extends BaseModule {
	public static OptionValue J = new OptionValue("Jump Boost", true);
	public static OptionValue S = new OptionValue("Slowness", true);
	public static OptionValue N = new OptionValue("Nausea", true);
	public static OptionValue M = new OptionValue("Mine Fatigue", true);
	public static OptionValue B = new OptionValue("Blindness", true);

	public AntiEffects() {
		setType(Type.RENDER);
        setVisible(false);
		addValue(J);
		addValue(S);
		addValue(N);
		addValue(M);
		addValue(B);
	}
	
	@Override
	public void onEnable() {
		super.onEnable();
	}
	
	@Override
	public void onDisable() {
		super.onDisable();
	}
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
			if (J.getValue()) {
				mc.thePlayer.removePotionEffect(Potion.jump.id);
			}
			if (S.getValue()) {
				mc.thePlayer.removePotionEffect(Potion.moveSlowdown.id);
			}
			if (N.getValue()){
				mc.thePlayer.removePotionEffect(Potion.confusion.id);
			}
			if (B.getValue()) {
				mc.thePlayer.removePotionEffect(Potion.blindness.id);
				//mc.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, 100, 0));
			}
			if (M.getValue()) {
				mc.thePlayer.removePotionEffect(Potion.digSlowdown.id);
			}
		}
	}
}
