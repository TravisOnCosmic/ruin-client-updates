package client.ashido.impl.modules.disablers;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.potion.Potion;

public class Regen extends BaseModule{
    public static SliderValue health = new SliderValue("Health", 15, 0, 44, .5f);
    
    public Regen() {
        setType(Type.PLAYER);
        setName("Regen");
        addValue(health);
    }
    @Override
    public void onEnable() {
        super.onEnable();
        }
    
    
    
    
    

    @EventImpl
    public void onUpdate(PlayerTickEvent e) {
        setSuffix("Cosmic");
            if (e.isPre()) {
                if (this.requiresHealth(Regen.mc.thePlayer) && Regen.mc.thePlayer.onGround && Regen.mc.thePlayer.isCollidedVertically  && !Regen.mc.thePlayer.isUsingItem()) {
                    for (int i = 0; i < 10; ++i) {
                        Regen.mc.thePlayer.sendQueue.addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(Regen.mc.thePlayer.posX, Regen.mc.thePlayer.posY, Regen.mc.thePlayer.posZ, Regen.mc.thePlayer.onGround));
          }
      }
            }
            }
      private boolean requiresHealth(final EntityPlayerSP entity) {
          return entity.getHealth() <= health.getValue();
            }
    
    }