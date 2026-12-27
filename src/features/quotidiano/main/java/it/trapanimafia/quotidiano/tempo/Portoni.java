package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.VillaMargherita;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The sheets on the front doors (phase 32 [AD-80]) and what an alert changes in the town (phase 32 [AD-1]): on an orange or a red day the Thursday market stays in the lorries and the gates of the Villa have a board; on the doors of the
 * blocks of flats somebody has stuck what the mayor says. On all the other days one door in twenty has a sheet of its own, about bicycles, about cooking smells, about who has not shut the terrace. Server thread, but for what is pure.
 */
final class Portoni {
	static final String KIND = "portone", T = "trapani_mafia.portone.";
	/** How many sheets there are of the ordinary sort. */
	static final int ORDINARI = 12;

	private Portoni() {
	}

	/** Whether the stalls stay at home: heavy rain or a gale. Pure. */
	static boolean ferma(long day) {
		Allerte.Allerta a = Allerte.di(day);
		return a.motivo() != Motivo.CALDO && a.almeno(Livello.ARANCIONE);
	}

	/** What is on a door on a day: what the mayor says, one of the ordinary sheets, or null. Pure. */
	static String foglio(int doorX, int doorZ, long day) {
		long own = CityHash.mix(doorX * 73_856_093L ^ doorZ * 19_349_663L);
		Allerte.Allerta now = Allerte.di(day), next = Allerte.di(day + 1);
		Allerte.Allerta a = now.almeno(Livello.ARANCIONE) ? now : next.almeno(Livello.ARANCIONE) ? next : null;
		if (a != null && Math.floorMod(own, 5L) == 0) {
			return a.motivo().name().toLowerCase(java.util.Locale.ROOT);
		}
		if (now.motivo() == Motivo.CALDO && now.almeno(Livello.GIALLA) && Math.floorMod(own, 6L) == 1) {
			return "caldo";
		}
		// an ordinary one stays up for a week, then somebody tears it off, or answers it
		return Math.floorMod(CityHash.mix(own + Math.floorDiv(day, 7L) * 31), 20L) == 0 ? String.valueOf(Math.floorMod(own >>> 9, (long) ORDINARI)) : null;
	}

	static void register() {
		DailyEvents.marketOff = Portoni::ferma;
		SetUps.register(Portoni::intorno);
		SetUps.register(Portoni::villa);
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, KIND + ":" + leggi(p, pos));
			return true;
		}, "avviso_portone");
		Usi.on((p, level, pos, state) -> {
			Vita.sotto(p, net.minecraft.ChatFormatting.GOLD, "portone.villa");
			return true;
		}, "cartello_villa_chiusa");
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return about.isEmpty() ? null : Portoni.pagina(about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.chiudi(p);
			}
		});
	}

	/** Which sheet hangs there: that of the nearest door. */
	private static String leggi(ServerPlayer p, BlockPos at) {
		CityRepository.Loaded l = CityRepository.at(at.getX(), at.getZ());
		long day = Vita.giorno(p);
		if (l != null) {
			for (int b : l.index().buildings(at.getX() - 4, at.getZ() - 4, at.getX() + 4, at.getZ() + 4)) {
				for (Lot door : l.data().buildings().get(b).lots()) {
					if (Math.hypot(door.doorX() - at.getX(), door.doorZ() - at.getZ()) < 4 && foglio(door.doorX(), door.doorZ(), day) != null) {
						return foglio(door.doorX(), door.doorZ(), day);
					}
				}
			}
		}
		return "0";
	}

	/** The sheet, close up. Pure. */
	static Pagina pagina(String which) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(T + (which.matches("\\d+") ? "condominio" : "sindaco"))).testo(Component.translatable(T + "foglio." + which));
		if (which.matches("\\d+")) {
			w.riga().piccolo(Component.translatable(T + "sotto." + which)); // what somebody has added with another pen
		} else {
			w.riga().piccolo(Component.translatable(T + "firma"));
		}
		return w.pagina("portone");
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded l = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (l == null) {
			return CityRepository.at(x0 + side / 2, z0 + side / 2) == null ? List.of() : null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int b : l.index().buildings(x0, z0, x0 + side, z0 + side)) {
			Building bd = l.data().buildings().get(b);
			if (bd.kind() != BuildingKind.APARTMENTS && bd.kind() != BuildingKind.RESIDENTIAL && bd.kind() != BuildingKind.GENERIC) {
				continue;
			}
			for (Lot door : bd.lots()) {
				int dx = door.doorX(), dz = door.doorZ();
				if (dx < x0 || dx >= x0 + side || dz < z0 || dz >= z0 + side || foglio(dx, dz, day) == null) {
					continue;
				}
				int[] outside = CityTerrain.doorSide(l.data(), l.index(), dx, dz);
				if (outside == null) {
					continue;
				}
				int ox = Integer.signum(outside[0] - dx), oz = Integer.signum(outside[1] - dz), way = it.trapanimafia.armi.Largo.verso(ox, oz);
				for (int s : new int[] {1, -1}) { // beside the door, where there is wall behind
					int wx = dx + oz * s, wz = dz - ox * s;
					if (CityLocator.buildingAt(l, wx, wz) == b && CityLocator.buildingAt(l, wx + ox, wz + oz) < 0) {
						int x = wx + ox, z = wz + oz, y = CityTerrain.standY(x, z);
						out.add(new SetUps.SetUp("portone/" + dx + "/" + dz, x, z, 0, 24, () -> new Pieces().add("avviso_portone", x, y + 1, z, way).blocks()));
						break;
					}
				}
			}
		}
		return out;
	}

	/** The board on the gates of the Villa on the days of a gale: a branch weighs. */
	private static List<SetUps.SetUp> villa(long day) {
		CityRepository.Loaded l = ferma(day) ? CityRepository.get() : null;
		VillaMargherita v = l == null ? null : VillaMargherita.of(l.data());
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; v != null && k < v.gates().size(); k++) {
			double[] g = v.gates().get(k);
			int x = (int) Math.floor(g[0]), z = (int) Math.floor(g[1]), way = Math.abs(g[2]) > Math.abs(g[3]) ? 2 : 1;
			out.add(new SetUps.SetUp("villa_chiusa/" + k, x, z, 7, 24, () -> new Pieces().add("cartello_villa_chiusa", x, CityTerrain.standY(x, z), z, way).blocks()).vicino(4));
		}
		return out;
	}

	/** Whether the market would have been there today, had it not been for the weather. Pure. */
	static boolean mancato(long day) {
		return ferma(day) && CityCalendar.weekday(day) == 3 && !DailyEvents.feast(day);
	}
}
