package it.trapanimafia.usi.client;

import it.trapanimafia.usi.Merce;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.Map;

/** What the shops in sight have for sale, as the server has told: asked again every half a minute, a few shops at a time. */
final class Vetrina {
	private static final long FRESH = 30_000, AGAIN = 4_000, BREATH = 60;
	private static final Map<Long, Merce> KNOWN = new HashMap<>();
	private static final Map<Long, Long> TOLD = new HashMap<>(), ASKED = new HashMap<>();
	private static long last;

	private Vetrina() {
	}

	/** The goods of a shop, null while nobody has answered yet. */
	static Merce of(long shop) {
		long now = Util.getMillis();
		if (now - TOLD.getOrDefault(shop, -FRESH) >= FRESH && now - ASKED.getOrDefault(shop, -AGAIN) >= AGAIN && now - last >= BREATH && ClientPlayNetworking.canSend(Merce.Chiede.TYPE)) {
			last = now;
			ASKED.put(shop, now);
			ClientPlayNetworking.send(new Merce.Chiede(shop));
		}
		return KNOWN.get(shop);
	}

	static void told(Merce goods) {
		KNOWN.put(goods.shop(), goods);
		TOLD.put(goods.shop(), Util.getMillis());
	}

	static void clear() {
		KNOWN.clear();
		TOLD.clear();
		ASKED.clear();
	}
}
