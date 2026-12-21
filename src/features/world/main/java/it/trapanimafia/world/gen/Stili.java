package it.trapanimafia.world.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityFeatures.Building;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each town of the province looks like (phase 20 [PV-4]), from {@code data/trapani_mafia/comuni/stili.json}: of what its walls are, the old ones and the new, the plinth
 * under them, how many of its low houses have a roof of tiles (the importer has given it to them). A house takes the style of the comune it stands in.
 */
public final class Stili {
	/** @param tiles the share of the low houses with a roof of tiles */
	public record Stile(String id, double tiles, List<String> old, List<String> recent, String plinth) {
	}

	private static final Derivato<ConcurrentHashMap<Integer, Stile>> KEPT = new Derivato<>((data, index) -> new ConcurrentHashMap<>());
	private static final Stile NONE = new Stile("", 0, List.of(), List.of(), "");
	private static volatile Map<String, Stile> all;

	private Stili() {
	}

	/** Every style by its name, as the profiles of the comuni call it. */
	public static Map<String, Stile> all() {
		Map<String, Stile> known = all;
		if (known == null) {
			known = new HashMap<>();
			for (Map.Entry<String, JsonElement> e : Comuni.json("stili").getAsJsonObject("stili").entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject();
				known.put(e.getKey(), new Stile(e.getKey(), o.get("coppi").getAsDouble(), names(o, "vecchi"), names(o, "nuovi"), o.get("zoccolo").getAsString()));
			}
			all = known = Map.copyOf(known);
		}
		return known;
	}

	private static List<String> names(JsonObject o, String key) {
		List<String> out = new ArrayList<>();
		o.getAsJsonArray(key).forEach(n -> out.add(n.getAsString()));
		return List.copyOf(out);
	}

	/** The style of a building of the province, or null beyond its borders. */
	static Stile of(CityData data, int building) {
		Stile s = KEPT.of(data).computeIfAbsent(building, k -> {
			double[] c = data.buildings().get(k).shape().centroid();
			Comuni.Profilo town = Comuni.at(c[0] / 10, c[1] / 10);
			return town == null ? NONE : all().getOrDefault(town.stile(), NONE);
		});
		return s == NONE ? null : s;
	}

	/** Whether a house is a dammuso, the cube of lava stone with its white vault: the houses of the fields of Pantelleria. */
	static boolean dammuso(Building b) {
		return b.roof() == RoofShape.DOME && !b.kind().isReligious();
	}

	/** The palette of a lot in the materials of its town. */
	static Palette dress(Palette p, Stile s, Building b, Epoch epoch, int style) {
		if (s == null || epoch == Epoch.WORKS || epoch == Epoch.COUNCIL) {
			return p;
		}
		if (dammuso(b)) {
			return new Palette(block("muro_secco_lavico", p.wall()), block("muro_secco_lavico", p.base()), p.floor(), p.roof(), Materiali.INTONACO_BIANCO.defaultBlockState(), Materiali.INTONACO_BIANCO.defaultBlockState(), p.shutters());
		}
		if (b.kind().isReligious()) {
			// the churches: a plaster of the town on two in three, bare stone on the others, the dressed stone for what is drawn on them
			long c = CityHash.mix(b.osmRef() + 5);
			BlockState wall = Math.floorMod(c, 3) == 0 ? p.wall() : block(List.of("intonaco_crema", "intonaco_paglierino", "intonaco_ocra", "intonaco_bianco").get((int) Math.floorMod(c >> 4, 4)), p.wall());
			return new Palette(wall, p.base(), p.floor(), p.roof(), p.tiles(), p.trim(), p.shutters());
		}
		switch (b.kind()) {
			case GENERIC, RESIDENTIAL, HOUSE, APARTMENTS, TERRACE, COMMERCIAL, RETAIL, OFFICE, HOTEL, FARM -> {
			}
			default -> {
				return p;
			}
		}
		boolean old = epoch != Epoch.POSTWAR && epoch != Epoch.VILLAGE;
		List<String> walls = old ? s.old : s.recent;
		long h = CityHash.mix(b.osmRef() * 131 + style);
		BlockState wall = block(walls.get((int) Math.floorMod(h, walls.size())), p.wall());
		return new Palette(wall, old ? block(s.plinth, p.base()) : p.base(), p.floor(), p.roof(), old && s.tiles >= 0.5 ? Materiali.COPPI_VECCHI.defaultBlockState() : p.tiles(), p.trim(), p.shutters());
	}

	private static BlockState block(String name, BlockState or) {
		return BuiltInRegistries.BLOCK.getOptional(TrapaniIds.id(name)).map(Block::defaultBlockState).orElse(or);
	}
}
