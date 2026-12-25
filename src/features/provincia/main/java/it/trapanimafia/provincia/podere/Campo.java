package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** What there is in the open country at the edge of the towns (phase 25 [IT-21]): where the wild herbs are and when; and an orchard as it would be, for who looks at it from outside the game. Pure but for the ground. */
public final class Campo {
	/** How many tufts of each round a piece of land; how many days before they are there again; how much a tuft gives. */
	static final int CIUFFI = 3, TORNA = 7, MANCIATA = 3;

	private Campo() {
	}

	/** Whether a herb is out in a month. Pure. */
	static boolean cresce(String herb, int month) {
		return herb.equals("origano") ? month >= 5 && month <= 7 : month >= 3 && month <= 5;
	}

	static String nome(Appezzamento a, String herb, int k) {
		return SetUps.FAR + "erbe/" + a.id() + "/" + herb + "/" + k;
	}

	/** The tufts round a piece of land on a day. @param picked when each was picked last, by its name */
	static List<SetUps.SetUp> ciuffi(Appezzamento a, long day, Map<String, Long> picked) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (String herb : List.of("origano", "finocchietto")) {
			for (int k = 0; k < CIUFFI && cresce(herb, Tempo.mese(day)); k++) {
				String id = nome(a, herb, k);
				if (day - picked.getOrDefault(id, Long.MIN_VALUE / 2) < TORNA) {
					continue;
				}
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
				int x = 0, z = 0;
				for (int n = 0; n < 6; n++) { // outside the piece of land, some steps from it
					long h = CityHash.mix(a.x() * 31L + a.z() * 17L + herb.hashCode() + k * 101L + n * 1_009L);
					double way = Math.floorMod(h, 360L) * Math.PI / 180, far = 18 + Math.floorMod(h >>> 10, 34L);
					int px = a.x() + 12 + (int) Math.round(Math.cos(way) * far), pz = a.z() + 9 + (int) Math.round(Math.sin(way) * far);
					if (a.dentro(px, pz)) {
						continue;
					}
					if (places.isEmpty()) {
						x = px;
						z = pz;
					}
					places.add(() -> new Pieces().add(herb + "_selvatico", px, CityTerrain.groundY(px, pz) + 1, pz, 0).blocks());
				}
				if (!places.isEmpty()) {
					out.add(new SetUps.SetUp(id, x, z, 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size()))));
				}
			}
		}
		return out;
	}

	/** The wild herbs round a piece of bare land on a day, when nobody has picked any. */
	public static List<SetUps.SetUp> erbe(Appezzamento a, long day) {
		return ciuffi(a, day, Map.of());
	}

	/** Everything that can stand at the gate of a farm, all of it together: for the tests. */
	public static List<SetUps.SetUp> podere(Particella q, long day) {
		Podere o = Podere.nuovo("x", "Pina", q, Podere.PROPRIETA, day);
		o.cassette = 1_700;
		o.attesi = 900;
		o.pozzo = o.consorzio = true;
		o.cantina = q.coltura() == Coltura.VITE ? new Cantina() : null;
		o.frantoio = q.coltura() == Coltura.OLIVO ? new Frantoio() : null;
		o.minaccia.che = Minaccia.FUOCO;
		o.minaccia.quando = day;
		return Fondo.cose(q, o, day);
	}

	/** An orchard with a tree of every kind, all as old as that: for the pictures. */
	public static List<SetUps.SetUp> frutteto(Appezzamento a, long day, int years) {
		Frutteto f = Frutteto.nuovo("x", "Pina", a, day);
		for (int k = 0; k < Frutteto.POSTI - 1; k++) {
			Specie s = Specie.values()[k % Specie.values().length];
			Albero t = Albero.nuovo(s, day - 28L * (years + k % 2), false);
			t.avanza(day, 60);
			f.piante.set(k, t);
		}
		return Chioma.cose(a, f, day);
	}
}
