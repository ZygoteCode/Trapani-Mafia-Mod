package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.live.FalceNuova;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Civic plaques (phase 10 [21]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.21): the council names a small square after an imaginary person of the town who resisted, when
 * the town does something worthy of them. The plaques of the real victims stay in the Memoria app, with their sources: these people never lived, and their names
 * are nobody's. Three of them: the tobacconist who said no to the envelope (the first report confirmed in court), the worker who did not leave the works (the
 * cooperative of Falce Nuova), the clerk who did not sign (an official who refuses the envelope of a contract).
 */
final class Targhe {
	/** An imaginary person, what they did, where the plaque goes (beside which door), and what makes the town remember them. */
	enum Persona {
		MALTESE("LARGO NUNZIA MALTESE", "tabaccaia", "disse no alla busta", "1931 - 2009"),
		BARBERA("PIAZZETTA SALVO BARBERA", "operaio", "non lasciò la sua impresa", "1948 - 2016"),
		SAMMARTANO("LARGO IGNAZIO SAMMARTANO", "impiegato comunale", "non firmò", "1926 - 2001");

		final String name, trade, deed, years;

		Persona(String name, String trade, String deed, String years) {
			this.name = name;
			this.trade = trade;
			this.deed = deed;
			this.years = years;
		}

		List<String> lines() {
			return List.of(name, trade + ", " + years, deed, "la città riconoscente");
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	static final Codec<List<String>> CODEC = Codec.STRING.listOf();
	private static long namedDay = Long.MIN_VALUE;
	private static String namedKey;

	static void register() {
		NewsDesk.addSpecial(day -> day == namedDay ? namedKey : null);
		// an official who will not take the envelope of a contract
		TrapaniEvents.MISSION_COMPLETED.register((player, id, template, success) -> {
			if (!success && "appalto".equals(template)) {
				name(player.level().getServer(), Persona.SAMMARTANO);
			}
		});
	}

	static List<String> named(MinecraftServer server) {
		List<String> l = server.overworld().getAttached(CivicFeature.TARGHE);
		return l == null ? List.of() : l;
	}

	/** The council names the place: once, with the news and a word to everybody. */
	static void name(MinecraftServer server, Persona who) {
		List<String> l = new ArrayList<>(named(server));
		if (l.contains(who.id())) {
			return;
		}
		l.add(who.id());
		server.overworld().setAttached(CivicFeature.TARGHE, List.copyOf(l));
		namedDay = CityCalendar.day(server.overworld().getOverworldClockTime()) + 1;
		namedKey = "trapani_mafia.news.special.targa." + who.id();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.literal("Comune di Trapani"), "comune", Component.translatable("trapani_mafia.targa.intitolata", who.name, who.deed));
		}
	}

	/** Every so often: what the town did, and the plaques by their doors. */
	static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		if (Antiracket.data(server).cases().stream().anyMatch(c -> "confermata".equals(c.outcome()))) {
			name(server, Persona.MALTESE);
		}
		if (Impresa.data(server).cooperative()) {
			name(server, Persona.BARBERA);
		}
		for (String id : named(server)) {
			Persona who = Persona.valueOf(id.toUpperCase(java.util.Locale.ROOT));
			int[] door = door(who);
			if (door != null) {
				place(city, who, door[0], door[1]);
			}
		}
	}

	/** Beside which door: the help desk against the racket, the gate of the works, the town hall. */
	static int[] door(Persona who) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		switch (who) {
			case MALTESE -> {
				for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
					if (p.trade() == it.trapanimafia.world.gen.interior.Trade.ANTIRACKET) {
						return new int[] {p.doorX(), p.doorZ()};
					}
				}
				return null;
			}
			case BARBERA -> {
				return new int[] {FalceNuova.X0 + FalceNuova.DOOR_U - 2, FalceNuova.Z0 + FalceNuova.OFFICE_V1 + 1};
			}
			default -> {
				for (var p : city.data().pois()) {
					if (p.kind() == PoiKind.TOWNHALL) {
						return new int[] {p.blockX(), p.blockZ()};
					}
				}
				return null;
			}
		}
	}

	/** The marble plaque on the nearest free stretch of wall, at the height of the eyes, written with the person's words. */
	private static void place(ServerLevel city, Persona who, int x, int z) {
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return;
		}
		Block plaque = it.trapanimafia.arredi.ArrediInterni.all().get("targa_restituita");
		if (plaque == null) {
			return;
		}
		int y = CityTerrain.standY(x, z);
		BlockPos best = null;
		Direction facing = null;
		for (int r = 0; r <= 4 && best == null; r++) {
			for (int dx = -r; dx <= r && best == null; dx++) {
				for (int dz = -r; dz <= r && best == null; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r || r == 0) {
						continue;
					}
					for (int up = 1; up <= 2 && best == null; up++) {
						BlockPos cell = new BlockPos(x + dx, y + up, z + dz);
						if (city.getBlockEntity(cell) instanceof it.trapanimafia.arredi.ScrittaEntity words && words.lines().equals(who.lines())) {
							return; // already there
						}
						if (!city.getBlockState(cell).isAir()) {
							continue;
						}
						for (Direction d : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
							BlockPos wall = cell.relative(d.getOpposite());
							if (city.getBlockState(wall).isCollisionShapeFullBlock(city, wall) && city.getBlockState(cell.relative(d)).isAir()) {
								best = cell;
								facing = d;
								break;
							}
						}
					}
				}
			}
		}
		if (best == null) {
			return;
		}
		city.setBlock(best, plaque.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing), Block.UPDATE_ALL);
		if (city.getBlockEntity(best) instanceof it.trapanimafia.arredi.ScrittaEntity words) {
			words.write(who.lines(), 0, "");
		}
	}
}
