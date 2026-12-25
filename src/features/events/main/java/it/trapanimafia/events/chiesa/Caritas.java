package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The larders of the parishes and who works for them (phase 23 [CC-14, CC-15, CC-16, CC-31]). On Tuesdays and Fridays a table with the parcels, two volunteers, some people who wait and whose names nobody
 * reads aloud. A player gives, carries, or, when things go badly, is listened to like everybody else. The rules are in {@link Dispensa} and {@link Giro}. Server thread.
 */
public final class Caritas {
	private static final String K = PaginaParrocchia.K;
	private static final DelMondo<Map<String, Dispensa>> DISPENSE = new DelMondo<>("dispense", Codec.unboundedMap(Codec.STRING, Dispensa.CODEC), Map.of());
	private static final DelMondo<Map<String, Giro>> GIRI = new DelMondo<>("giri_parrocchia", Codec.unboundedMap(Codec.STRING, Giro.CODEC), Map.of());
	/** When each player was last listened to. */
	private static final DelMondo<Map<String, Long>> ASCOLTATI = new DelMondo<>("ascolto_caritas", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	/** Under how much money one is in difficulty; every how many days a parcel; what a day of help is thanked with, in affinity of the neighbours. */
	private static final long POCO = 5_000;
	private static final int OGNI = 7;

	private Caritas() {
	}

	public static void register() {
		Programme.register(Banco::duty);
		SetUps.register(Banco::intorno);
		Pagine.register("parrocchia", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiesa c = chiesa(p, about);
				long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				return c == null ? null : PaginaParrocchia.di(c, dispensa(p.level().getServer(), c.ref(), day), GIRI.di(p.level().getServer()).get(p.getUUID().toString()), difficolta(p, day) || CentroAscolto.di(p) != null, cibo(p).size(), Canonica.turno(p, day), FoglioSettimana.di(c, day), day, CityCalendar.hour(clock));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Caritas.tasto(p, about, action);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 9) {
				server.getPlayerList().getPlayers().forEach(p -> cammina(server, p));
			}
		});
	}

	/** The board of the nearest parish: what one reads on it. */
	public static boolean bacheca(ServerPlayer p, int x, int z) {
		Chiesa c = Parrocchie.vicine(x, z, 70).stream().filter(q -> q.comunita() == Comunita.PARROCCHIA).min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.sagrato()[0] - x, q.sagrato()[1] - z))).orElse(null);
		if (c == null) {
			return false;
		}
		apri(p, c);
		return true;
	}

	static void apri(ServerPlayer p, Chiesa c) {
		Pagine.mostra(p, "parrocchia:" + c.x() + "," + c.z());
	}

	static Chiesa chiesa(ServerPlayer p, String about) {
		String[] at = about.split(",");
		Chiesa c = at.length == 2 ? Parrocchie.di(Integer.parseInt(at[0]), Integer.parseInt(at[1])) : null;
		return c == null || c.comunita() != Comunita.PARROCCHIA ? null : c;
	}

	static Dispensa dispensa(MinecraftServer server, long parish, long day) {
		Dispensa d = DISPENSE.di(server).get(String.valueOf(parish));
		return (d == null ? Dispensa.nuova(parish, day) : d).fino(parish, day);
	}

	private static void salva(MinecraftServer server, long parish, Dispensa d) {
		Map<String, Dispensa> all = new HashMap<>(DISPENSE.di(server));
		all.put(String.valueOf(parish), d);
		DISPENSE.salva(server, Map.copyOf(all));
	}

	/** Something for the larder of the nearest parish: from the box of the offerings. */
	public static void offerta(ServerPlayer p, int x, int z, long cents) {
		Chiesa c = Parrocchie.vicine(x, z, 60).stream().filter(q -> q.comunita() == Comunita.PARROCCHIA).findFirst().orElse(null);
		if (c == null || !EconomyService.pay(p, cents, "trapani_mafia.ledger.offerta", c.nome())) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		salva(server, c.ref(), dispensa(server, c.ref(), day).entra(cents / (double) Dispensa.PACCO));
		p.sendOverlayMessage(Component.translatable(K + "msg.offerta", Money.format(cents)).withStyle(ChatFormatting.YELLOW));
		p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35f, 0.7f);
	}

	/** Whether somebody could do with being listened to: little money, or bills they cannot pay; once a week. */
	static boolean difficolta(ServerPlayer p, long day) {
		long have = EconomyService.wallet(p).total(), owed = it.trapanimafia.realestate.abitare.Abitare.daPagare(p).stream().mapToLong(it.trapanimafia.realestate.abitare.Abitare.DaPagare::cents).sum();
		return (have < POCO || owed > have) && ASCOLTATI.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), Long.MIN_VALUE / 2) + OGNI <= day;
	}

	/** Somebody has been listened to today. */
	static void ascoltato(ServerPlayer p, long day) {
		Map<String, Long> all = new HashMap<>(ASCOLTATI.di(p.level().getServer()));
		all.put(p.getUUID().toString(), day);
		ASCOLTATI.salva(p.level().getServer(), Map.copyOf(all));
	}

	/** A parcel out of a larder, for a home. @return whether there was one */
	static boolean pacco(MinecraftServer server, long parish, long day) {
		Dispensa d = dispensa(server, parish, day);
		if (d.scorte() < 1) {
			return false;
		}
		salva(server, parish, new Dispensa(d.scorte() - 1, d.giorno(), d.entrati(), d.dati() + 1, d.ultima()));
		return true;
	}

	/** Something that comes into a larder, in parcels. */
	static void entra(MinecraftServer server, long parish, double parcels) {
		salva(server, parish, dispensa(server, parish, CityCalendar.day(server.overworld().getOverworldClockTime())).entra(parcels));
	}

	/** The things to eat a player has in the bag: one of each pile would be asked for, not all. */
	private static List<ItemStack> cibo(ServerPlayer p) {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 0; i < p.getInventory().getContainerSize() && out.size() < 8; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.isEmpty() && s.has(DataComponents.FOOD)) {
				out.add(s);
			}
		}
		return out;
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	static Giro giro(ServerPlayer p) {
		return GIRI.di(p.level().getServer()).get(p.getUUID().toString());
	}

	static void giro(MinecraftServer server, ServerPlayer p, Giro g) {
		Map<String, Giro> all = new HashMap<>(GIRI.di(server));
		if (g == null) {
			all.remove(p.getUUID().toString());
		} else {
			all.put(p.getUUID().toString(), g);
		}
		GIRI.salva(server, Map.copyOf(all));
	}

	private static void tasto(ServerPlayer p, String about, String action) {
		Chiesa c = chiesa(p, about);
		if (c == null || Math.hypot(p.getX() - c.sagrato()[0], p.getZ() - c.sagrato()[1]) > 80) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		String[] w = action.split(":");
		if (w[0].equals("rete")) {
			Pagine.apri(p, "rete:" + about);
			return;
		}
		if (Canonica.tasto(p, c, w, day, hour)) {
			return;
		}
		switch (w[0]) {
			case "offri" -> {
				for (long cents : PaginaParrocchia.OFFERTE) {
					if (w.length > 1 && w[1].equals(String.valueOf(cents))) {
						offerta(p, c.x(), c.z(), cents);
					}
				}
			}
			case "spesa" -> {
				int n = 0;
				for (ItemStack s : cibo(p)) {
					s.shrink(1);
					n++;
				}
				if (n > 0) {
					salva(server, c.ref(), dispensa(server, c.ref(), day).entra(n * Dispensa.COSA));
					if (Solidale.prima(p, "spesa", day)) { // the neighbours notice it once a day [NC3-320]
						vicini(p, 1);
					}
					Solidale.con(server, c.ref(), Rete.Filo.CIBO, n * 0.6, day);
					Ricorrenze.servizio(p, day);
					dice(p, ChatFormatting.GREEN, "msg.spesa", n);
				}
			}
			case "invenduto" -> {
				if (GIRI.di(server).containsKey(p.getUUID().toString()) || hour < Giro.DALLE - 1 || hour >= Giro.ALLE) {
					return;
				}
				List<Giro.Tappa> stops = Banco.tappe(c, day);
				if (stops.size() < 2) {
					dice(p, ChatFormatting.GRAY, "msg.nessuna_bottega");
					return;
				}
				stops.add(new Giro.Tappa(c.nome(), c.sagrato()[0], c.sagrato()[1]));
				giro(server, p, new Giro("invenduto", c.ref(), List.copyOf(stops), 0, day * 24 + Math.max(hour, Giro.DALLE) + Giro.DURA, 0));
				dice(p, ChatFormatting.GREEN, "msg.invenduto");
				for (Giro.Tappa t : stops) {
					dice(p, ChatFormatting.GRAY, "msg.tappa", t.nome(), t.x(), t.z());
				}
			}
			case "pacco" -> {
				if (GIRI.di(server).containsKey(p.getUUID().toString()) || hour < 9 || hour >= 19) {
					return;
				}
				Dispensa d = dispensa(server, c.ref(), day);
				Resident old = d.scorte() < 1 ? null : Paesani.neighbours(c.x(), c.z(), 700, r -> r.identity().age() >= 72 && Math.floorMod(r.id().getLeastSignificantBits() ^ day, 3L) == 0, 12).stream()
						.skip(Math.floorMod(p.getUUID().hashCode() + day, 4L)).findFirst().orElse(null);
				if (old == null) {
					dice(p, ChatFormatting.GRAY, "msg.niente_pacchi");
					return;
				}
				salva(server, c.ref(), new Dispensa(d.scorte() - 1, d.giorno(), d.entrati(), d.dati() + 1, d.ultima()));
				p.getInventory().placeItemBackInInventory(pacco(), net.minecraft.util.Prediction.SERVER_ONLY);
				giro(server, p, new Giro("pacco", c.ref(), List.of(new Giro.Tappa(old.fullName(), old.home().doorX(), old.home().doorZ())), 0, day * 24 + hour + 5, old.id().getLeastSignificantBits()));
				dice(p, ChatFormatting.GREEN, "msg.pacco", old.fullName(), old.home().doorX(), old.home().doorZ());
			}
			case "lascia" -> giro(server, p, null);
			case "ascolto" -> Pagine.apri(p, "ascolto:" + about);
			default -> {
			}
		}
	}

	private static ItemStack pacco() {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("trapani_mafia:pacco_viveri")));
	}

	/** Those about who see somebody help think a little better of them. */
	static void vicini(ServerPlayer p, int d) {
		int n = 0;
		for (CittadinoEntity e : p.level().getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(16, 4, 16), e -> e.resident() != null)) {
			if (n++ < 6) {
				e.resident().relation(p.getUUID()).changeAffinity(d);
			}
		}
		if (n > 0) {
			ResidentsFeature.markDirty();
		}
	}

	private static void cammina(MinecraftServer server, ServerPlayer p) {
		Giro g = GIRI.di(server).get(p.getUUID().toString());
		if (g == null) {
			return;
		}
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double now = day * 24 + CityCalendar.hour(clock);
		if (now > g.entro()) {
			giro(server, p, null);
			dice(p, ChatFormatting.GOLD, "msg.tardi." + g.tipo());
			return;
		}
		if (p.level().dimension() != TrapaniWorld.LEVEL || p.isPassenger()) {
			return;
		}
		int k = g.arrivato(p.getX(), p.getZ());
		if (k < 0) {
			return;
		}
		Giro.Tappa at = g.tappe().get(k);
		if (g.tipo().equals("pacco")) {
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				if (p.getInventory().getItem(i).is(pacco().getItem())) {
					p.getInventory().getItem(i).shrink(1);
					giro(server, p, null);
					p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6f, 1.4f);
					dice(p, ChatFormatting.GREEN, "msg.pacco_dato", at.nome());
					Ricorrenze.servizio(p, day);
					Paesani.neighbours(at.x(), at.z(), 40, r -> r.id().getLeastSignificantBits() == g.chi(), 1).forEach(r -> {
						r.relation(p.getUUID()).changeAffinity(8);
						r.relation(p.getUUID()).changeTrust(3);
						ResidentsFeature.markDirty();
					});
					return;
				}
			}
			return;
		}
		if (!g.tipo().equals("invenduto")) {
			Giro left = g.senza(k);
			giro(server, p, left);
			Solidale.tappa(p, g, at, left == null, day);
			return;
		}
		Giro next = g.senza(k);
		giro(server, p, next);
		p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.7f, 1);
		if (next == null) {
			salva(server, g.parrocchia(), dispensa(server, g.parrocchia(), day).entra(g.raccolte() * Dispensa.CASSETTA));
			vicini(p, 2);
			dice(p, ChatFormatting.GREEN, "msg.invenduto_fatto", g.raccolte());
			Solidale.con(server, g.parrocchia(), Rete.Filo.CIBO, 6, day);
			Ricorrenze.servizio(p, day);
		} else {
			dice(p, ChatFormatting.YELLOW, next.tappe().size() > 1 ? "msg.cassetta" : "msg.ultima_cassetta", at.nome());
		}
	}
}
