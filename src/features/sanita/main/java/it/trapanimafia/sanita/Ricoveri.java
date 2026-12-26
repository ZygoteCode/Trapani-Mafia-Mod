package it.trapanimafia.sanita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Those of the town who are in a hospital (phase 27 [OS-17]): for some hours or some days nobody meets them in the street, one finds them in their ward at the hours of the visits; then they come home, and
 * for a while they go round with a plaster, a bandage, a crutch. Whoever has helped them is thanked. Kept with the world. Hours are absolute: day by twenty-four, and the hour. Server thread.
 */
public final class Ricoveri {
	/**
	 * One of them.
	 *
	 * @param da    since when, {@code a} until when; {@code segno} until when they wear what is left of it
	 * @param aiuto which player has helped them, empty for none; {@code detto} whether they have been thanked
	 */
	public record Ricovero(UUID chi, String condizione, String presidio, double da, double a, double segno, String aiuto, boolean detto) {
		static final Codec<Ricovero> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("chi").forGetter(Ricovero::chi), Codec.STRING.fieldOf("condizione").forGetter(Ricovero::condizione), Codec.STRING.fieldOf("presidio").forGetter(Ricovero::presidio),
				Codec.DOUBLE.fieldOf("da").forGetter(Ricovero::da), Codec.DOUBLE.fieldOf("a").forGetter(Ricovero::a), Codec.DOUBLE.fieldOf("segno").forGetter(Ricovero::segno), Codec.STRING.optionalFieldOf("aiuto", "").forGetter(Ricovero::aiuto),
				Codec.BOOL.optionalFieldOf("detto", false).forGetter(Ricovero::detto)).apply(i, Ricovero::new));

		Condizione cosa() {
			return Condizione.di(condizione);
		}

		boolean dentro(double now) {
			return now >= da && now < a;
		}

		Ricovero ringraziato() {
			return new Ricovero(chi, condizione, presidio, da, a, segno, aiuto, true);
		}
	}

	private static DelMondo<List<Ricovero>> mondo;
	private static final Map<UUID, Ricovero> INDICE = new HashMap<>();
	private static List<Ricovero> indicizzati;
	/** How many are kept at the most. */
	private static final int MASSIMO = 160;

	private Ricoveri() {
	}

	static void register() {
		mondo = new DelMondo<>("sanita_ricoveri", Ricovero.CODEC.listOf(), List.of());
		Programme.register(Ricoveri::giornata);
	}

	static double ora(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime();
		return CityCalendar.day(clock) * 24.0 + CityCalendar.hour(clock);
	}

	private static Map<UUID, Ricovero> indice() {
		List<Ricovero> now = mondo == null ? List.of() : mondo.noto();
		if (now != indicizzati) {
			INDICE.clear();
			now.forEach(r -> INDICE.put(r.chi, r));
			indicizzati = now;
		}
		return INDICE;
	}

	/** What somebody has, or has had lately; null for who is well. */
	public static Ricovero di(UUID who) {
		return indice().get(who);
	}

	/** Those who are in a hospital at an hour. */
	static List<Ricovero> dentro(Presidio p, double now) {
		return indice().values().stream().filter(r -> r.presidio.equals(p.id()) && r.dentro(now)).toList();
	}

	/** Those who have come home from a hospital with a stick or a crutch, and go back there in the mornings to walk again. */
	static List<Ricovero> tornati(Presidio p, double now) {
		return indice().values().stream().filter(r -> r.presidio.equals(p.id()) && now >= r.a && now < r.segno && r.cosa() != null && (r.cosa().segno().equals("bastone") || r.cosa().segno().equals("stampella"))).toList();
	}

	/** How a child who has just been born is called: that of the census, or one of its own. */
	static String nato(Resident mother) {
		for (UUID id : mother.family().children()) {
			Resident c = ResidentsFeature.resident(id);
			if (c != null && c.identity().age() == 0) {
				return (c.identity().female() ? "f" : "m") + c.identity().firstName();
			}
		}
		java.util.SplittableRandom rng = new java.util.SplittableRandom(mother.id().getLeastSignificantBits());
		boolean girl = rng.nextBoolean();
		return (girl ? "f" : "m") + it.trapanimafia.residents.gen.NameBank.firstName(girl, 0, rng);
	}

	/** How long one is kept, in hours: some for an observation, days for a ward. Pure. */
	static double ore(Condizione c) {
		return switch (c.esito()) {
			case DIMISSIONE -> 3.5;
			case OSSERVAZIONE -> 14;
			default -> Math.max(1, c.giorni()) * 24.0;
		};
	}

	/** How many days one goes round with what is left of it. Pure. */
	static int giorniDiSegno(String sign) {
		return switch (sign) {
			case "gesso" -> 9;
			case "stampella" -> 8;
			case "bastone" -> 16;
			case "fascia" -> 4;
			default -> 0;
		};
	}

	/** Somebody is taken in. */
	static void entra(MinecraftServer server, UUID who, String condition, String hospital, UUID helper) {
		Condizione c = Condizione.di(condition);
		if (c == null) {
			return;
		}
		double now = ora(server), out = now + ore(c);
		List<Ricovero> next = new ArrayList<>(mondo.di(server));
		next.removeIf(r -> r.chi.equals(who) || r.segno < now && r.a < now);
		next.add(new Ricovero(who, condition, hospital, now, out, out + giorniDiSegno(c.segno()) * 24.0, helper == null ? "" : helper.toString(), helper == null));
		while (next.size() > MASSIMO) {
			next.removeFirst();
		}
		mondo.salva(server, List.copyOf(next));
		Resident r = ResidentsFeature.resident(who);
		if (condition.equals("travaglio") && r != null && helper != null) { // seen by somebody: the child is really born, and written in the census of the city
			it.trapanimafia.events.Nascite.nasce(server, r);
		}
		if (r != null) { // whoever has them in their telephone is told
			Presidio p = Presidio.di(hospital);
			for (ServerPlayer q : server.getPlayerList().getPlayers()) {
				if (PhoneService.data(q).contacts().stream().anyMatch(o -> who.toString().equals(o.residentId()))) {
					PhoneService.notify(q, Component.literal(r.displayName()), who.toString(), Component.translatable(c.giorni() > 0 ? "trapani_mafia.casi.avviso.ricovero" : "trapani_mafia.casi.avviso.controllo", Component.literal(r.displayName()), Component.literal(p == null ? "" : p.nome())));
				}
			}
		}
	}

	/** Whoever is in a hospital is not in the street, nor at work. */
	private static Programme.Duty giornata(Resident r, long day, double hour) {
		Ricovero o = indice().get(r.id());
		if (o == null || !o.dentro(day * 24.0 + hour)) {
			return null;
		}
		Presidio p = Presidio.di(o.presidio);
		return p == null ? null : new Programme.Duty(Activity.HOME, p.ingresso()[0], p.ingresso()[1]);
	}

	/** What somebody wears of it now: "gesso", "fascia", "stampella", "bastone", or nothing. */
	static String segno(UUID who, double now) {
		Ricovero o = indice().get(who);
		return o == null || now < o.a || now >= o.segno || o.cosa() == null ? "" : o.cosa().segno();
	}

	/** Every two seconds: the plasters of who goes by, the thanks of who is home. */
	static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		double now = ora(server);
		List<Ricovero> all = mondo.di(server);
		if (all.isEmpty()) {
			return;
		}
		List<Ricovero> next = null;
		for (int k = 0; k < all.size(); k++) {
			Ricovero o = all.get(k);
			CittadinoEntity e = ResidentsFeature.director().entityOf(o.chi);
			if (e != null && o.dentro(now) && !e.isPassenger() && Turni.presidio(o.chi) == null && Emergenze.di(o.chi) == null && city.getNearestPlayer(e, 45) == null) {
				e.discard(); // left where the ambulance has gone out of sight: they are at the hospital
				continue;
			}
			if (e != null && now >= o.a && now < o.segno && e.occasion() == null && !e.isPassenger()) {
				veste(e, o.cosa() == null ? "" : o.cosa().segno());
			}
			boolean birth = o.condizione.equals("travaglio");
			if (now >= (birth ? o.da + 2 : o.a) && !o.detto && !o.aiuto.isEmpty()) {
				ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.aiuto));
				Resident r = ResidentsFeature.resident(o.chi);
				if (p != null && r != null) {
					PhoneService.addContact(p, o.chi.toString(), r.displayName(), r.profession().key());
					PhoneService.notify(p, Component.literal(r.displayName()), o.chi.toString(), birth ? Component.translatable("trapani_mafia.casi.nato." + nato(r).charAt(0), nato(r).substring(1)) : Component.translatable("trapani_mafia.casi.grazie." + Math.floorMod(o.chi.hashCode(), 4)));
					next = next == null ? new ArrayList<>(all) : next;
					next.set(k, o.ringraziato());
				}
			}
		}
		if (next != null) {
			mondo.salva(server, List.copyOf(next));
		}
	}

	private static void veste(CittadinoEntity e, String sign) {
		switch (sign) {
			case "gesso" -> CitizenAccessories.part(e, Abito.INGESSATO, null, null, null, null);
			case "fascia" -> CitizenAccessories.part(e, Abito.FASCIATO, null, null, null, null);
			case "stampella" -> CitizenAccessories.part(e, null, null, Accessorio.STAMPELLA, null, null);
			case "bastone" -> CitizenAccessories.part(e, null, null, Accessorio.BASTONE, null, null);
			default -> {
			}
		}
	}
}
