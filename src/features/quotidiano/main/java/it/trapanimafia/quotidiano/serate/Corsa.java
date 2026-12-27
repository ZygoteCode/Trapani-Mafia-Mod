package it.trapanimafia.quotidiano.serate;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Fatti;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.motori.Traccia;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.quotidiano.ritmo.Ritmo;
import it.trapanimafia.quotidiano.voci.Gazzettino;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.route.RouteFinder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The run along the sea (phase 32 [AD-41]): one Sunday of the year, at ten, from the beach along the front. One puts one's name down and runs, minding one's breath, with eleven people of the town; or stays at the table and hands out water to who goes
 * by. It is a kilometre; at the bar it becomes ten. Server thread; the legs are in {@link Gara}.
 */
final class Corsa {
	static final String GIOCO = "corsa", MOMENTO = "corsa_lungomare";
	static final double PARTE = 10, ISCRIZIONI = 9;
	/** From where to where, along the front; how far beside the way one may be; from how far one sees the others. */
	static final int[][] VIA = {{2145, -2023}, {1342, -1239}};
	private static final double LARGO = 15, VISTA = 58;
	private static final int VISIBILI = 6;

	/** One of us in it. */
	private static final class Atleta {
		double s, fiato = Gara.PIENO;
		Vec3 prima;
		boolean arrivato, rotto;
		int acqua;
	}

	private static final class Gara1 {
		final long giorno, via;
		final CompletableFuture<Traccia> strada;
		final Map<UUID, Atleta> nostri = new HashMap<>();
		boolean detto;

		Gara1(long day, long starts, CompletableFuture<Traccia> way) {
			giorno = day;
			via = starts;
			strada = way;
		}
	}

	private static final AttachmentType<Integer> MIGLIORE = AttachmentRegistry.create(TrapaniIds.id("corsa_migliore"), b -> b.persistent(Codec.INT).copyOnDeath());
	private static Gara1 ora;

	private Corsa() {
	}

	static void clear() {
		ora = null;
	}

	static void register() {
		MIGLIORE.identifier();
		Giornate.gioco(GIOCO, Corsa::chiede);
	}

	/** The way, off the server thread; null without a map. */
	static Traccia strada(CityRepository.Loaded l) {
		List<double[]> way = RouteFinder.route(l.data(), l.index(), List.of(VIA[0], VIA[1]));
		return way.size() < 2 ? null : new Traccia(way);
	}

	private static void chiede(ServerPlayer p, Momento m) {
		long day = Vita.giorno(p);
		double hour = Vita.ora(p);
		String k = "trapani_mafia.corsa.";
		List<Scelte.Opzione> options = new ArrayList<>();
		if (hour < PARTE && ora != null && ora.giorno == day) {
			options.add(new Scelte.Opzione(Component.translatable(k + "scelta.corro"), who -> {
				if (ora != null && ora.giorno == day && who.level().getGameTime() < ora.via) {
					ora.nostri.put(who.getUUID(), new Atleta());
					Vita.scrive(who, ChatFormatting.AQUA, "corsa.pettorale", 100 + Math.floorMod(who.getUUID().hashCode(), 800));
				}
			}));
		}
		options.add(new Scelte.Opzione(Component.translatable(k + "scelta.ristoro"), who -> ristoro(who, m)));
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(k + (hour < PARTE ? "domanda" : "gia_partiti")), options);
	}

	/** Glasses of water to who goes by: some come, some do not, and one does not hold a glass before an empty road. */
	private static void ristoro(ServerPlayer p, Momento m) {
		boolean[] come = new boolean[30];
		java.util.Random r = new java.util.Random(Vita.giorno(p) * 31 + p.getUUID().hashCode());
		int many = 0;
		for (int k = 3; k < come.length; k++) {
			come[k] = !(come[k - 1] && come[k - 2]) && r.nextInt(100) < 52;
			many += come[k] ? 1 : 0;
		}
		int total = many;
		AlTempo.comincia(p, m.chiave("nome"), new Ritmo(p.level().getGameTime() + 40, 15, come, 5), Gesto.PORGE, p.getX(), p.getY(), p.getZ(), 7, new AlTempo.Ascolto() {
			@Override
			public void suona(ServerPlayer who, int beat, boolean pull) {
				if (pull) {
					who.level().playSound(null, who.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.9f, 1.3f);
				}
			}

			@Override
			public void fine(ServerPlayer who, double how, boolean stayed) {
				if (stayed) {
					Vita.scrive(who, ChatFormatting.AQUA, "corsa.ristoro.fine", Math.round(how * total), total);
					if (how > 0.3) {
						Giornate.compiuta(who, m.id(), Vita.giorno(who));
					}
				}
			}
		});
	}

	static void secondo(ServerLevel city, long day, double hour) {
		Momento m = Momento.di(MOMENTO);
		if (m == null || m.posto() == null || !m.on(day)) {
			ora = null;
			return;
		}
		if ((ora == null || ora.giorno != day) && hour >= ISCRIZIONI && hour < PARTE && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - m.posto().x(), p.getZ() - m.posto().z()) < 140)) {
			CityRepository.Loaded l = CityRepository.get();
			if (l != null) {
				ora = new Gara1(day, city.getGameTime() + Math.round((PARTE - hour) * 1_000), CompletableFuture.supplyAsync(() -> strada(l), Util.backgroundExecutor()));
			}
		}
		if (ora == null || !ora.strada.isDone() || ora.strada.isCompletedExceptionally() || ora.strada.join() == null) {
			return;
		}
		Traccia way = ora.strada.join();
		double t = (city.getGameTime() - ora.via) / 20.0;
		if (t > -10 && t < 0) {
			for (UUID id : ora.nostri.keySet()) {
				if (city.getPlayerByUUID(id) instanceof ServerPlayer p) {
					Vita.sotto(p, ChatFormatting.YELLOW, "corsa.pronti", (int) Math.ceil(-t));
				}
			}
		}
		if (t > Gara.arriva(day, 0, way.lunga()) + 40) {
			return;
		}
		for (int k = 1; k <= 2; k++) { // the two tables, with somebody who holds out a glass
			double[] at = way.a(way.lunga() * k / 3);
			double yaw = Math.toRadians(at[2]), x = at[0] - Math.cos(yaw) * 3.2, z = at[1] - Math.sin(yaw) * 3.2;
			if (t > -30 && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < 70)) {
				Custodi.tiene(city, "corsa/ristoro/" + k, 5_000, Custodi.ADULTI, (int) Math.floor(x), CityTerrain.surfaceY(city, x, z), (int) Math.floor(z), Math.floorMod(Math.round(((float) at[2] - 90 + 180) / 90f), 4), null, null, Accessorio.BICCHIERE, Gesto.PORGE);
			}
		}
	}

	static void tick(ServerLevel city) {
		Gara1 g = ora;
		if (g == null || !g.strada.isDone() || g.strada.isCompletedExceptionally() || g.strada.join() == null) {
			return;
		}
		Traccia way = g.strada.join();
		long now = city.getGameTime();
		double t = (now - g.via) / 20.0;
		if (t < -40 || t > Gara.arriva(g.giorno, 0, way.lunga()) + 20) {
			return;
		}
		if (t >= 0 && !g.detto) {
			g.detto = true;
			city.playSound(null, VIA[0][0], CityTerrain.standY(VIA[0][0], VIA[0][1]), VIA[0][1], QuotidianoSuoni.FISCHIO, SoundSource.PLAYERS, 3, 1);
		}
		altri(city, g, way, t);
		for (Map.Entry<UUID, Atleta> e : Map.copyOf(g.nostri).entrySet()) {
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)) {
				g.nostri.remove(e.getKey());
			} else if (t >= 0 && !e.getValue().arrivato) {
				nostro(city, p, e.getValue(), g, way, t, now);
			}
		}
	}

	/** The people of the town: those nearest to somebody who looks have a body, the others are only numbers. */
	private static void altri(ServerLevel city, Gara1 g, Traccia way, double t) {
		List<double[]> all = new ArrayList<>();
		for (int k = 0; k < Gara.CORRONO; k++) {
			double s = Math.min(way.lunga(), Gara.dove(g.giorno, k, t)) + (t <= 0 ? -1.5 * (k / 3) : 0);
			double[] at = way.a(Math.max(0, s));
			double yaw = Math.toRadians(at[2]), side = (k % 3 - 1) * 1.5 + (k % 2) * 0.4, back = t <= 0 ? 1.4 * (k / 3) : 0;
			double x = at[0] + Math.cos(yaw) * side + Math.sin(yaw) * back, z = at[1] + Math.sin(yaw) * side - Math.cos(yaw) * back;
			double far = city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - x, p.getZ() - z)).min().orElse(1e9);
			if (far < VISTA && (t <= 0 || s < way.lunga())) {
				all.add(new double[] {far, k, x, z, at[2]});
			}
		}
		all.sort(Comparator.comparingDouble(a -> a[0]));
		for (int n = 0; n < Math.min(VISIBILI, all.size()); n++) {
			double[] a = all.get(n);
			int k = (int) a[1];
			double y = CityTerrain.surfaceY(city, a[2], a[3]);
			CittadinoEntity c = city.getGameTime() % 10 == n ? Custodi.tiene(city, "corsa/" + k, 6_000, r -> r.faction.isEmpty() && r.identity().age() >= 18 && r.identity().age() <= 64, (int) Math.floor(a[2]), y, (int) Math.floor(a[3]), 0,
					k % 2 == 0 ? Abito.CANOTTA_ROSSA : Abito.CANOTTA_BIANCA, null, null, null) : Vita.al("corsa/" + k);
			if (c != null && !c.isRemoved()) {
				c.condotto(a[2], y, a[3], (float) a[4]);
			}
		}
	}

	/** One of us: how far they are, how much breath is left. */
	private static void nostro(ServerLevel city, ServerPlayer p, Atleta a, Gara1 g, Traccia way, double t, long now) {
		Vec3 at = p.position();
		double best = 1e9, where = a.s;
		for (double s = Math.max(0, a.s - 3); s <= Math.min(way.lunga(), a.s + 9); s += 0.5) {
			double[] q = way.a(s);
			double far = Math.hypot(q[0] - at.x, q[1] - at.z);
			if (far < best) {
				best = far;
				where = s;
			}
		}
		if (p.isPassenger() || best > LARGO * 3) {
			g.nostri.remove(p.getUUID());
			Vita.scrive(p, ChatFormatting.GOLD, p.isPassenger() ? "corsa.in_macchina" : "corsa.fuori");
			return;
		}
		if (best <= LARGO) {
			a.s = Math.max(a.s, where);
		}
		double step = a.prima == null ? 0 : Math.hypot(at.x - a.prima.x, at.z - a.prima.z) * 20;
		a.prima = at;
		a.fiato = Gara.fiato(a.fiato, step > 4.9, step < 0.6, 0.05);
		if (a.fiato <= 0 && !a.rotto) {
			a.rotto = true;
			p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 6, 1, false, false, true));
			Vita.sotto(p, ChatFormatting.RED, "corsa.senza_fiato");
		} else if (a.fiato > 25) {
			a.rotto = false;
		}
		if (a.acqua < 2 && a.s > way.lunga() * (a.acqua + 1) / 3 - 2) {
			a.acqua++;
			a.fiato = Math.min(Gara.PIENO, a.fiato + Gara.ACQUA);
			Vita.scrive(p, ChatFormatting.AQUA, "corsa.acqua." + a.acqua);
			city.playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
		}
		if (a.s >= way.lunga() - 2) {
			arrivato(city, p, a, g, way, t);
			return;
		}
		if (now % 8 == 0) {
			int full = (int) Math.round(a.fiato / 10);
			Component breath = Component.literal("|".repeat(full)).withStyle(full > 5 ? ChatFormatting.GREEN : full > 2 ? ChatFormatting.YELLOW : ChatFormatting.RED).append(Component.literal("|".repeat(10 - full)).withStyle(ChatFormatting.DARK_GRAY));
			Vita.sotto(p, ChatFormatting.WHITE, best > LARGO ? "corsa.torna" : "corsa.stato", Gara.posto(g.giorno, t, a.s), Gara.CORRONO + 1, Math.round(way.lunga() - a.s), breath);
		}
	}

	private static void arrivato(ServerLevel city, ServerPlayer p, Atleta a, Gara1 g, Traccia way, double t) {
		a.arrivato = true;
		int place = Gara.arrivo(g.giorno, t, way.lunga()), took = (int) Math.round(t), best = p.getAttachedOrElse(MIGLIORE, Integer.MAX_VALUE);
		String time = took / 60 + ":" + String.format("%02d", took % 60);
		Vita.scrive(p, place <= 3 ? ChatFormatting.GOLD : ChatFormatting.GREEN, "corsa.arrivo." + (place == 1 ? "primo" : place <= 3 ? "podio" : place >= Gara.CORRONO ? "ultimo" : "gruppo"), place, time);
		if (took < best) {
			p.setAttached(MIGLIORE, took);
			if (best != Integer.MAX_VALUE) {
				Vita.scrive(p, ChatFormatting.AQUA, "corsa.migliore", time);
			}
		}
		Corpo.fa(p, place <= 3 ? Gesto.ALZA_LA_MANO : Gesto.GINOCCHIA);
		Vita.suona(p, QuotidianoSuoni.APPLAUSI, 0.9f, 1);
		Giornate.compiuta(p, MOMENTO, CityCalendar.day(city.getServer().overworld().getOverworldClockTime()));
		Fatti.chi(p, who -> Gazzettino.fatto(city.getServer(), NewsDesk.Foglio.SPORT, "corsa/" + p.getUUID(), place == 1 ? "corsa_prima" : "corsa", who, "=" + place, "=" + time));
	}
}
