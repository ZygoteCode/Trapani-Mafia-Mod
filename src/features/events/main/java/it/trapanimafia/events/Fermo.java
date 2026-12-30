package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.Marineria;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The days when the fishing boats stay ashore because the fuel costs more than the fish ({@link Marineria#stopped}), as in 2026: the fishermen stand before the
 * Capitaneria with their banner, quietly, from nine to noon; one can sign for them. And on the mornings like the others, an officer of the Capitaneria on the
 * quay, who looks at what comes ashore.
 */
final class Fermo implements DialogueOptions.Provider {
	private static final String SIGN = "firma_gasolio";
	private static final double FROM = 9, TO = 12.4;
	private static final int ROWS = 3, WIDE = 7;

	private static Object of;
	/** The middle of those who stand there, and the way they look: 0 north, 1 east, 2 south, 3 west. */
	private static int[] square;

	private Fermo() {
	}

	static void register() {
		Premises.open(Fermo::place);
		it.trapanimafia.world.Preparativi.aggiungi("piazza dei pescatori", city -> square());
		Programme.register(Fermo::duty);
		SetUps.register(Fermo::banner);
		DialogueOptions.register(new Fermo());
		NewsDesk.addSpecial(day -> Marineria.turn(day) == 1 ? "trapani_mafia.news.special.gasolio" : Marineria.turn(day) == -1 ? "trapani_mafia.news.special.gasolio_tavolo"
				: Marineria.turn(day - 1) == -1 ? "trapani_mafia.news.special.gasolio_fine" : !Marineria.stopped(day) && Marineria.without(day) >= 2 ? "trapani_mafia.news.special.pesce_caro"
				: CityCalendar.cycleDay(day) == 10 ? "trapani_mafia.news.special.quota_tonno" : null);
	}

	/** Open ground before the door of the Capitaneria, or null when there is none: {x, z, way}. */
	static synchronized int[] square() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return square;
		}
		of = city.data();
		square = null;
		for (Poi p : city.data().pois()) {
			String name = city.data().string(p.name());
			if (p.kind() != PoiKind.POLICE || name == null || !name.startsWith("Capitaneria") || p.building() < 0) {
				continue;
			}
			Building b = city.data().buildings().get(p.building());
			if (b.ingresso() == null) {
				continue;
			}
			int[] door = {b.ingresso().doorX(), b.ingresso().doorZ()};
			double best = Double.MAX_VALUE;
			for (int dz = -34; dz <= 34; dz++) {
				for (int dx = -34; dx <= 34; dx++) {
					double d = Math.hypot(dx, dz);
					if (d < 5 || d >= best) {
						continue;
					}
					int x = door[0] + dx, z = door[1] + dz, way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 3 : 1 : dz > 0 ? 0 : 2;
					boolean across = way == 0 || way == 2;
					int w = across ? WIDE / 2 + 1 : ROWS, h = across ? ROWS : WIDE / 2 + 1;
					if (OpenGround.level(city.data(), city.index(), x - w, z - h, x + w, z + h, OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE) {
						best = d;
						square = new int[] {x, z, way};
					}
				}
			}
			if (square != null) {
				break;
			}
		}
		return square;
	}

	private static List<Spot> crowd(int[] s) {
		List<Spot> out = new ArrayList<>();
		boolean across = s[2] == 0 || s[2] == 2;
		int back = s[2] == 0 || s[2] == 3 ? 1 : -1;
		for (int row = 0; row < ROWS; row++) {
			for (int k = -WIDE / 2; k <= WIDE / 2; k += 2) {
				int u = k + row % 2, v = back * (row + 1);
				int x = s[0] + (across ? u : v), z = s[1] + (across ? v : u);
				out.add(new Spot(x, CityTerrain.streetStandY(x, z), z, s[2], false));
			}
		}
		return out;
	}

	private static Premises.Place place(int x, int z) {
		int[] s = square();
		if (s != null && s[0] == x && s[1] == z) {
			return new Premises.Place(0, crowd(s), List.of());
		}
		Spot desk = controls();
		return desk != null && desk.x() == x && desk.z() == z ? new Premises.Place(0, List.of(desk), List.of()) : null;
	}

	/** Where the officer stands while the fish is sold: at the end of the stands, looking along them. */
	private static Spot controls() {
		if (Fairs.LANDING.stalls().isEmpty()) {
			return null;
		}
		Spot last = Fairs.LANDING.stalls().getLast().customers().getFirst();
		return new Spot(last.x() + 2, last.y(), last.z(), 3, false);
	}

	private static List<SetUps.SetUp> banner(long day) {
		int[] s = Marineria.stopped(day) ? square() : null;
		if (s == null) {
			return List.of();
		}
		// before the first row, its words for who comes along the street
		int way = s[2] + 2 & 3, right = way + 1 & 3;
		int x = s[0] - (right == 1 ? 1 : right == 3 ? -1 : 0), z = s[1] - (right == 2 ? 1 : right == 0 ? -1 : 0);
		return List.of(new SetUps.SetUp("gasolio/striscione", s[0], s[1], FROM - 0.4, TO + 0.2, () -> new Pieces().add("striscione_gasolio", x, CityTerrain.streetStandY(x, z), z, way).blocks()));
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() == Profession.PESCATORE && Marineria.stopped(day) && hour >= FROM && hour < TO && CityHash.mix(r.id().getLeastSignificantBits() ^ day) % 10 < 7) {
			int[] s = square();
			return s == null ? null : new Programme.Duty(Activity.WORK, s[0], s[1]);
		}
		if (r.profession() == Profession.GUARDIA_COSTIERA && Marineria.landing(day) && hour >= 8.4 && hour < 9.6) {
			Spot desk = controls();
			return desk == null ? null : new Programme.Duty(Activity.WORK, desk.x(), desk.z());
		}
		return null;
	}

	// ------------------------------------------------------------------ a signature

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		if (r.profession() == Profession.PESCATORE && Marineria.stopped(day) && !r.relation(p.getUUID()).memories.contains(SIGN + ":" + day / CityCalendar.CYCLE)) {
			out.add(new DialogueOptions.Option(SIGN, Component.translatable("trapani_mafia.gasolio.option"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals(SIGN)) {
			return null;
		}
		Resident.Relation rel = r.relation(p.getUUID());
		rel.remember(SIGN + ":" + CityCalendar.day(npc.level().getOverworldClockTime()) / CityCalendar.CYCLE);
		rel.changeAffinity(6);
		rel.changeTrust(2);
		ResidentsFeature.markDirty();
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "gasolio_firma", Map.of()).orElse(null));
	}
}
