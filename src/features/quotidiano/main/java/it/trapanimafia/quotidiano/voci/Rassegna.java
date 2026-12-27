package it.trapanimafia.quotidiano.voci;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The press of the bar (phase 32 [AD-66]): in the morning somebody reads the Gazzetta aloud, whether one has asked or not, and everybody has the solution. Server thread. */
final class Rassegna {
	/** How many comments there are, and how many of them are for the end. */
	static final int COMMENTI = 16;
	private static final double DA = 7, A = 11;

	/** One who reads near a player: what comes next, and when. */
	private static final class Lettura {
		CittadinoEntity legge;
		int titolo, passo;
		long quando;
	}

	private static final Map<UUID, Lettura> ORA = new HashMap<>();
	private static final Map<UUID, Long> FATTA = new HashMap<>();

	private Rassegna() {
	}

	static void clear() {
		ORA.clear();
		FATTA.clear();
	}

	/** The paper is folded and put down. */
	private static void posa(Lettura l) {
		if (!l.legge.isRemoved()) {
			CitizenAccessories.release(l.legge);
		}
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (hour < DA || hour > A) {
			ORA.values().forEach(Rassegna::posa);
			ORA.clear();
			return;
		}
		ORA.entrySet().removeIf(e -> { // whoever was listening has left the world
			boolean gone = city.getPlayerByUUID(e.getKey()) == null;
			if (gone) {
				posa(e.getValue());
			}
			return gone;
		});
		long now = city.getGameTime();
		for (ServerPlayer p : city.players()) {
			Lettura l = ORA.get(p.getUUID());
			List<CittadinoEntity> bar = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(8, 2.5, 8), c -> c.resident() != null && c.activity() == Activity.BAR && c.resident().identity().age() > 17);
			if (l == null) {
				if (bar.size() >= 2 && FATTA.getOrDefault(p.getUUID(), -1L) != day && p.getRandom().nextInt(5) == 0) {
					l = new Lettura();
					l.legge = bar.stream().max(java.util.Comparator.comparingInt(c -> c.resident().identity().age())).orElseThrow();
					l.quando = now;
					ORA.put(p.getUUID(), l);
					FATTA.put(p.getUUID(), day);
				}
				continue;
			}
			if (l.legge.isRemoved() || l.legge.distanceTo(p) > 14) {
				ORA.remove(p.getUUID());
				posa(l);
				continue;
			}
			if (now < l.quando) {
				continue;
			}
			List<String> news = PhoneService.data(p).news();
			if (l.passo % 2 == 0) {
				if (l.titolo >= 3 || l.titolo >= news.size()) {
					ORA.remove(p.getUUID());
					posa(l);
					continue;
				}
				CitizenAccessories.part(l.legge, null, null, Accessorio.GIORNALE, null, Gesto.LEGGE);
				Vita.dice(l.legge, l.titolo == 0 ? "rassegna.apre" : "rassegna.legge", Voci.titolo(news.get(l.titolo)));
				l.titolo++;
			} else {
				List<CittadinoEntity> others = new java.util.ArrayList<>(bar);
				others.remove(l.legge);
				if (!others.isEmpty()) {
					CittadinoEntity c = others.get(p.getRandom().nextInt(others.size()));
					c.face(l.legge, 80);
					c.gesture(p.getRandom().nextBoolean() ? Gesto.MANO_A_CARCIOFO : Gesto.NZU);
					Vita.dice(c, "rassegna.commento." + Math.floorMod(day * 5 + l.passo * 7 + c.getId(), (long) COMMENTI));
				}
			}
			l.passo++;
			l.quando = now + 90;
		}
	}
}
