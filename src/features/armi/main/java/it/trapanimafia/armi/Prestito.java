package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.UUID;

/**
 * «Would you like to try mine?» (phase 29 [AR-21]): a friend who takes things lightly offers theirs, or asks one to keep it for a day. It is not lent, not even to a brother: who says no and says why has a friend who thinks about it; who says yes has
 * a message from the station the next morning. The rules are pure, the rest on the server thread.
 */
final class Prestito {
	enum Stato {
		CHIESTO, RIFIUTATO, ACCETTATO, FINITO, SCADUTO
	}

	/** One of these: who asks, whether they want it kept ({@code tieni}) or tried, how it stands, since when, its number. */
	record Offerta(String chi, boolean tieni, Stato stato, long giorno, int numero) {
		static final Codec<Offerta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("chi").forGetter(Offerta::chi), Codec.BOOL.fieldOf("tieni").forGetter(Offerta::tieni), Codec.STRING.xmap(Stato::valueOf, Stato::name).fieldOf("stato").forGetter(Offerta::stato),
				Codec.LONG.fieldOf("giorno").forGetter(Offerta::giorno), Codec.INT.fieldOf("numero").forGetter(Offerta::numero)).apply(i, Offerta::new));

		Offerta in(Stato s, long day) {
			return new Offerta(chi, tieni, s, day, numero);
		}
	}

	static final Offerta NIENTE = new Offerta("", false, Stato.FINITO, Long.MIN_VALUE / 2, 0);
	/** For how many days they wait for an answer. */
	static final int ATTESA = 3;

	private Prestito() {
	}

	/** Whether that is a day on which somebody asks: once every two cycles. Pure. */
	static boolean oggi(UUID who, long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE), h = CityHash.mix(who.getMostSignificantBits() ^ cycle * 0x7A2921L);
		return Math.floorMod(h, 2L) == 0 && CityCalendar.cycleDay(day) == 2 + Math.floorMod(h >>> 8, 22L);
	}

	/** Who would ask such a thing: somebody who looks for the short way, or who gives without thinking. Pure. */
	static boolean leggero(Resident r) {
		return r.alive && r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 25 && r.identity().age() <= 72 && (r.identity().traits().contains("OPPORTUNISTA") || r.identity().traits().contains("GENEROSO") || r.identity().traits().contains("CURIOSO"));
	}

	static boolean chiede(ServerPlayer p, Resident r) {
		Offerta o = Carte.offerta(p);
		return o.stato == Stato.CHIESTO && o.chi.equals(r.id().toString());
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p, long day, double hour) {
		Offerta o = Carte.offerta(p);
		if (o.stato == Stato.CHIESTO && day - o.giorno >= ATTESA) {
			Carte.salva(p, o.in(Stato.SCADUTO, day));
		} else if (o.stato == Stato.ACCETTATO && day > o.giorno && hour >= 8) {
			scoperto(p, o, day);
		} else if (o.stato != Stato.CHIESTO && o.stato != Stato.ACCETTATO && hour >= 10 && hour < 19 && day - o.giorno > 2 && oggi(p.getUUID(), day) && Parte.CACCIA.acceso() && ResidentsFeature.census() != null) {
			Resident friend = ResidentsFeature.census().residents().stream().filter(r -> leggero(r) && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).knowsName && r.relationOrNull(p.getUUID()).affinity >= 15)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ day))).orElse(null);
			if (friend == null) {
				Carte.salva(p, new Offerta("", false, Stato.SCADUTO, day, 0)); // nobody would: not to be looked for again today
				return;
			}
			long h = CityHash.mix(friend.id().getLeastSignificantBits() ^ day * 31);
			Carte.salva(p, new Offerta(friend.id().toString(), Math.floorMod(h, 2L) == 0, Stato.CHIESTO, day, 300_000 + (int) Math.floorMod(h >>> 5, 90_000L)));
			PhoneService.notify(p, Component.literal(friend.displayName()), "amico", Component.translatable("trapani_mafia.armi.prestito.sms." + (Math.floorMod(h, 2L) == 0 ? "tieni" : "prova")));
		}
	}

	/** What one answers. @return what they say to that: the end of a key */
	static String risponde(ServerPlayer p, Resident r, boolean yes) {
		Offerta o = Carte.offerta(p);
		long day = Carte.giorno(p);
		Resident.Relation rel = r.relation(p.getUUID());
		Carte.salva(p, o.in(yes ? Stato.ACCETTATO : Stato.RIFIUTATO, day));
		if (!yes) {
			rel.changeAffinity(4);
			rel.changeTrust(6);
			ResidentsFeature.markDirty();
			return "no." + (r.identity().traits().contains("OPPORTUNISTA") ? "furbo" : "ingenuo");
		}
		ItemStack gun = new ItemStack(ArmiFeature.FUCILE);
		Carica.metti(gun, Carica.NUOVA.matricola(o.numero));
		InMano.rende(p, gun);
		return "si." + (o.tieni ? "tieni" : "prova");
	}

	/** Somebody has seen, somebody has said so: both of them have lent what may not be lent. */
	private static void scoperto(ServerPlayer p, Offerta o, long day) {
		Carte.salva(p, o.in(Stato.FINITO, day));
		Custodia.togli(p, o.numero);
		Carte.salva(p, Carte.fascicolo(p).cerca(o.numero, "fucile_caccia", day));
		Carte.salva(p, Carte.di(p).sospendi(day + CityCalendar.CYCLE));
		Provvedimenti.denuncia(p, CrimeKind.CESSIONE_ARMA, 2, 60_000, day);
		Resident friend = ResidentsFeature.resident(UUID.fromString(o.chi));
		PhoneService.notify(p, Component.translatable("trapani_mafia.armi.carabinieri"), "caserma", Component.translatable("trapani_mafia.armi.prestito.scoperto", friend == null ? "" : friend.displayName()));
		if (friend != null) {
			friend.relation(p.getUUID()).changeAffinity(-15);
			ResidentsFeature.markDirty();
		}
	}
}
