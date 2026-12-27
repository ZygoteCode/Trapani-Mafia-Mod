package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.core.Corrente;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * An hour without light (phase 32 [AD-3]): the crossings flash amber, the lifts stop, the windows go dark all together, and the people come down. Before the doors somebody puts two candles in a glass; one hears who lives there. Who
 * sells ice cream would rather give it away than throw it away: three cones for three neighbours, before they melt. When the light comes back everybody says «ah!», and goes in. Server thread.
 */
final class AlBuio implements DialogueOptions.Provider {
	/** What a player is doing in the dark. */
	private static final class Ora {
		final long giorno;
		boolean detto, stelle;
		int coni, portati;
		long squaglia = -1;
		final Set<UUID> serviti = new HashSet<>();
		List<int[]> porte = List.of();
		long cercate = Long.MIN_VALUE;

		Ora(long giorno) {
			this.giorno = giorno;
		}
	}

	private static final String T = "trapani_mafia.buio.", KEY = "buio/";
	/** How many neighbours come down about a player, from how far; how long a cone lasts, in ticks. */
	private static final int VICINI = 5, LONTANO = 46, CONI = 3, SQUAGLIA = 20 * 100;
	private static final Map<UUID, Ora> ORE = new HashMap<>();
	private static final Set<UUID> CON_CONO = new HashSet<>();

	private AlBuio() {
	}

	static void clear() {
		ORE.clear();
		CON_CONO.clear();
	}

	static void register() {
		DialogueOptions.register(new AlBuio());
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		for (Map.Entry<UUID, Ora> e : Map.copyOf(ORE).entrySet()) { // whoever has left the world in the dark
			if (city.getPlayerByUUID(e.getKey()) == null) {
				ORE.remove(e.getKey());
				rientrano(e.getValue());
			}
		}
		for (ServerPlayer p : city.players()) {
			boolean dark = Corrente.manca(p.getX(), p.getZ(), day, hour);
			Ora o = ORE.get(p.getUUID());
			if (!dark) {
				if (o != null) {
					ORE.remove(p.getUUID());
					rientrano(o);
					if (!Corrente.manca(p.getX(), p.getZ(), o.giorno, hour) && o.detto) {
						Vita.sotto(p, ChatFormatting.YELLOW, "buio.torna");
						Vita.suona(p, it.trapanimafia.quotidiano.QuotidianoSuoni.AH, 0.8f, 1);
					}
				}
				continue;
			}
			if (o == null) {
				ORE.put(p.getUUID(), o = new Ora(day));
			}
			if (!o.detto) {
				o.detto = true;
				Vita.scrive(p, ChatFormatting.GRAY, "buio.va_via");
				it.trapanimafia.world.CityRepository.Loaded near = it.trapanimafia.world.CityRepository.ready(p.getBlockX(), p.getBlockZ());
				String street = near == null ? "" : it.trapanimafia.world.guide.Guida.street(near, p.getBlockX(), p.getBlockZ());
				it.trapanimafia.quotidiano.voci.Gazzettino.buio(city.getServer(), day, hour, street == null ? "" : street);
			}
			boolean night = hour >= 20 || hour < 6;
			if (night && !o.stelle && city.canSeeSky(p.blockPosition()) && it.trapanimafia.core.provincia.Allerte.piove(day, hour) == 0) {
				o.stelle = true;
				Vita.sotto(p, ChatFormatting.AQUA, "buio.stelle");
			}
			vicini(city, p, o, day, hour);
			if (o.squaglia >= 0 && city.getGameTime() > o.squaglia) {
				o.squaglia = -1;
				if (o.coni > 0) {
					Vita.scrive(p, ChatFormatting.GOLD, "buio.squagliati", o.coni);
					o.coni = 0;
				}
			} else if (o.coni > 0 && city.getGameTime() % 200 < 20) {
				Vita.sotto(p, ChatFormatting.WHITE, "buio.coni", o.coni, (o.squaglia - city.getGameTime()) / 20);
			}
		}
	}

	/** Those who had come down for somebody go in again, but for the ones who are still down for somebody else. */
	private static void rientrano(Ora o) {
		for (int[] d : o.porte) {
			if (ORE.values().stream().noneMatch(q -> q.porte.stream().anyMatch(b -> b[0] == d[0] && b[1] == d[1]))) {
				Custodi.lascia(KEY + d[0] + "/" + d[1]);
			}
		}
		CON_CONO.removeAll(o.serviti);
	}

	/** The people of the doors about here come down, with their candles. */
	private static void vicini(ServerLevel city, ServerPlayer p, Ora o, long day, double hour) {
		if (o.porte.isEmpty() || city.getGameTime() - o.cercate > 400) {
			o.cercate = city.getGameTime();
			o.porte = porte(p, day);
		}
		CityRepository.Loaded l = CityRepository.at(p.getBlockX(), p.getBlockZ());
		if (l == null) {
			return;
		}
		for (int[] d : o.porte) {
			int[] out = CityTerrain.doorSide(l.data(), l.index(), d[0], d[1]);
			if (out == null) {
				continue;
			}
			int ox = Integer.signum(out[0] - d[0]), oz = Integer.signum(out[1] - d[1]), way = it.trapanimafia.armi.Largo.verso(ox, oz);
			int x = out[0] + oz, z = out[1] - ox, cx = out[0] - oz, cz = out[1] + ox;
			boolean old = d[2] >= 60;
			CittadinoEntity e = Custodi.tiene(city, KEY + d[0] + "/" + d[1], 60, r -> r.home().doorX() == d[0] && r.home().doorZ() == d[1] && r.identity().age() >= 18 && r.faction.isEmpty(), x, CityTerrain.standY(x, z), z, way,
					hour >= 21 && old ? Abito.VESTAGLIA : null, null, CON_CONO.stream().anyMatch(id -> id.equals(Custodi.chi(KEY + d[0] + "/" + d[1]))) ? Accessorio.CONO_GELATO : old ? Accessorio.VENTAGLIO : null, old ? Gesto.SVENTOLA : Gesto.CHIACCHIERA);
			if (e != null && !e.speaking() && e.getRandom().nextInt(16) == 0) {
				Vita.dice(e, "buio.dice." + e.getRandom().nextInt(BATTUTE));
			}
			String candle = "candele/" + d[0] + "/" + d[1];
			if (hour >= 18.5 && !SetUps.up(candle)) {
				SetUps.add(new SetUps.SetUp(candle, cx, cz, hour - 0.1, Math.min(24, hour + 0.7), () -> new Pieces().add("candele_soglia", cx, CityTerrain.standY(cx, cz), cz, way).blocks()));
			}
		}
	}

	static final int BATTUTE = 9;

	/** The nearest doors where somebody lives, as {x, z, the age of the oldest}. */
	private static List<int[]> porte(ServerPlayer p, long day) {
		Map<Long, int[]> all = new HashMap<>();
		if (ResidentsFeature.census() == null) {
			return List.of();
		}
		for (Resident r : ResidentsFeature.census().residents()) {
			if (r.alive && r.faction.isEmpty() && r.identity().age() >= 18 && Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ()) < LONTANO) {
				all.merge((long) r.home().doorX() << 32 | r.home().doorZ() & 0xFFFFFFFFL, new int[] {r.home().doorX(), r.home().doorZ(), r.identity().age()}, (a, b) -> a[2] >= b[2] ? a : b);
			}
		}
		List<int[]> out = new ArrayList<>(all.values());
		out.sort(Comparator.comparingLong(d -> CityHash.mix(d[0] * 31L ^ d[1] * 7_919L ^ day)));
		return List.copyOf(out.subList(0, Math.min(VICINI, out.size())));
	}

	// ------------------------------------------------------------------ the ice cream

	private static boolean gelataio(CittadinoEntity npc, Resident r) {
		return (r.profession() == Profession.BARISTA || r.profession() == Profession.PASTICCERE) && npc.activity() == Activity.WORK;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Ora o = ORE.get(p.getUUID());
		if (o == null) {
			return;
		}
		if (gelataio(npc, r) && o.squaglia < 0 && o.portati == 0) {
			out.add(new DialogueOptions.Option("buio/gelati", Component.translatable(T + "opzione.gelati"), 2));
		} else if (o.coni > 0 && String.valueOf(Custodi.chiave(r.id())).startsWith(KEY) && !o.serviti.contains(r.id())) {
			out.add(new DialogueOptions.Option("buio/cono", Component.translatable(T + "opzione.cono"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Ora o = id.startsWith("buio/") ? ORE.get(p.getUUID()) : null;
		if (o == null) {
			return null;
		}
		if (id.equals("buio/gelati") && o.squaglia < 0) {
			o.coni = CONI;
			o.squaglia = p.level().getGameTime() + SQUAGLIA;
			npc.gesture(Gesto.PORGE);
			return new DialogueOptions.Reply(Spoken.key(T + "gelati"), true);
		}
		if (id.equals("buio/cono") && o.coni > 0 && o.serviti.add(r.id())) {
			o.coni--;
			o.portati++;
			CON_CONO.add(r.id());
			CitizenAccessories.part(npc, null, null, Accessorio.CONO_GELATO, null, Gesto.MANGIA);
			Vita.affetto(p, r, 4);
			if (o.portati >= CONI) {
				o.squaglia = Long.MAX_VALUE;
				Vita.scrive(p, ChatFormatting.GREEN, "buio.consegnati");
			}
			return DialogueOptions.Reply.of(Spoken.key(T + "grazie." + Math.floorMod(r.id().getLeastSignificantBits(), 3L)));
		}
		return null;
	}
}
