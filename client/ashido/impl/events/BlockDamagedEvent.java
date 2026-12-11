package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.util.BlockPos;

public class BlockDamagedEvent extends BaseEvent {
	   private final BlockPos blockPos;
	    
	    public BlockDamagedEvent(final BlockPos blockPos) {
	        this.blockPos = blockPos;
	    }
	    
	    public BlockPos getBlockPos() {
	        return this.blockPos;
	    }

		public boolean isCancelled() {
			// TODO Auto-generated method stub
			return false;
		}
	}

