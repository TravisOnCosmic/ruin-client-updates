package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.block.Block;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;

public class BoundingBoxEvent extends BaseEvent 
{
    private Block block;
    private BlockPos blockPos;
    private AxisAlignedBB boundingBox;

	public BoundingBoxEvent(Block block, BlockPos pos, AxisAlignedBB boundingBox)
    {
    	setBlock(block);
    	setBlockPos(pos);
    	setBoundingBox(boundingBox);
    }
    
    public Block getBlock() {
		return block;
	}

	public void setBlock(Block block) {
		this.block = block;
	}

	public BlockPos getBlockPos() {
		return blockPos;
	}

	public void setBlockPos(BlockPos blockPos) {
		this.blockPos = blockPos;
	}

	public AxisAlignedBB getBoundingBox() {
		return boundingBox;
	}

	public void setBoundingBox(AxisAlignedBB boundingBox) {
		this.boundingBox = boundingBox;
	}
}
