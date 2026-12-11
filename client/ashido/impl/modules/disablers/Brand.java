package client.ashido.impl.modules.disablers;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.cosmic.Cosmic;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.PacketEvent;

public class Brand extends BaseModule {
	public static Cosmic cosmicSession;
	public Brand() {
		setType(Type.EXPLOIT);
		setName("Brand");
	}
	@EventImpl void game(GameTickEvent event) {
		if (mc.session != null) {
			if (!mc.session.getUsername().isEmpty()&&!mc.session.getUUID().isEmpty()) {
				
			}
		}
	}
	@EventImpl void packet(PacketEvent event) {
		setSuffix("cosmic");
		//String A ="\"{\\\"name\\\":\\\"Weaning\\\",\\\"uuid\\\":\\\"1dbffc6027904460874e8f3b7bc66b17\\\",\\\"mojang_token_hash\\\":\\\"6a24f4970913883d0f760e5acb9f7e658dcc6093f8f3f727106843eb3e0af965705e4c51d043658233cc8540a3f37ebbc7621380a55d1eeab6c58057d4cfbb3a\\\",\\\"version\\\":\\\"be2cb870c03e7e73c82701735a24c85b\\\",\\\"client_time\\\":1770524838782,\\\"client_random\\\":-6471237401278119519,\\\"server_time\\\":1770524831870,\\\"server_random\\\":-8522627881626246413,\\\"lifespan\\\":21600000,\\\"hmac\\\":\\\"4de717e6545254e8f002539c9a7bd6f7fc1915102e85d21026a00c8e27d2074a8347cb2cc99a85b899d035f607461773fbc5ffe664041e600059496617b10a6b\\\"}";
		//String hmac="4de717e6545254e8f002539c9a7bd6f7fc1915102e85d21026a00c8e27d2074a8347cb2cc99a85b899d035f607461773fbc5ffe664041e600059496617b10a6b";
		//cosmicSession=Cosmic.skip(A,hmac);
		if(cosmicSession!=null)cosmicSession.packetEvent(event);
		/**
		 * lastbit needed may be validity of data constructed
		 * they may construct mojangHashfrom clienttime etc etc
		 */
	}
}
