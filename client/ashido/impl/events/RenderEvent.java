package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.entity.Entity;

public class RenderEvent {

    public static class MouseLookEvent extends BaseEvent {
        private final float partialTicks;

        public MouseLookEvent(float partialTicks) {
            this.partialTicks = partialTicks;
        }

        public float getPartialTicks() {
            return partialTicks;
        }
    }

	public static class IngameOverlayEvent extends BaseEvent {
		private byte state;
		private float scaleWidth, scaleHeight;

		public IngameOverlayEvent(byte state, float width, float height) {
			this.state = state;
			scaleWidth = width;
			scaleHeight = height;
		}

		public float getScreenWidth() {
			return scaleWidth;
		}

		public float getScreenHeight() {
			return scaleHeight;
		}

		public boolean isPre() {
			return state == 0;
		}

		public boolean isPost() {
			return state == 1;
		}
	}

	public static class RenderWorldEvent extends BaseEvent {
		private float partialTicks;

		public RenderWorldEvent(float partialTicks) {
			this.partialTicks = partialTicks;
		}

		public void setPartialTicks(float partialTicks) {
			this.partialTicks = partialTicks;
		}

		public float getPartialTicks() {
			return partialTicks;
		}
	}

	public static class RenderNameEvent extends BaseEvent {
		private Entity ent;
		private double x, y, z;

		public RenderNameEvent(Entity ent, double x, double y, double z) {
			setEntity(ent);
			setX(x);
			setY(y);
			setZ(z);
		}

		public Entity getEntity() {
			return ent;
		}

		public void setEntity(Entity ent) {
			this.ent = ent;
		}

		public double getX() {
			return x;
		}

		public void setX(double x) {
			this.x = x;
		}

		public double getY() {
			return y;
		}

		public void setY(double y) {
			this.y = y;
		}

		public double getZ() {
			return z;
		}

		public void setZ(double z) {
			this.z = z;
		}
	}

}
