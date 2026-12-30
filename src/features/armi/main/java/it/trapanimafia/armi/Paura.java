package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What people do when somebody walks about a town with a gun in their hand (phase 29 [AR-33]): who is afraid runs, who has a child with them takes it away, a shopkeeper pulls the shutter down, who is honest steps back and calls the 112 within a few seconds.
 * Those of the organisations never call anybody. The patrol says «put it down and let's talk», and waits; whoever puts it away is stopped without a hand being laid on them. Who does what is pure; the rest on the server thread.
 */
final class Paura {
	enum Reazione {
		SCAPPA, PORTA_VIA, CHIUDE, CHIAMA, SI_SCOSTA, INTERVIENE
	}

	/** Somebody who sees it. {@code figli} whether a child of theirs is by them, {@code bottega} whether they are at work in a shop. */
	record Chi(int anni, boolean organizzazione, boolean divisa, boolean bottega, boolean figli, List<String> carattere, int affinita) {
	}

	/** Somebody with a gun in their hand among people. */
	private static final class Allarme {
		final long da;
		final Set<UUID> visti = new HashSet<>();
		long chiamata = Long.MAX_VALUE, ultimo, parlano = -1;
		int testimoni;
		boolean segnalato;

		Allarme(long since) {
			da = since;
		}
	}

	private static final String T = "trapani_mafia.armi.paura.";
	/** How far one sees it; for how long a shutter stays down; how long an officer waits. */
	private static final double VEDONO = 22;
	private static final int GIU = 700, ASPETTA = 8;
	private static final Map<UUID, Allarme> ALLARMI = new HashMap<>();
	/** The doors whose shutter is down in a hurry, until when. */
	private static final Map<Long, Long> SERRANDE = new java.util.concurrent.ConcurrentHashMap<>();

	private Paura() {
	}

	static void clear() {
		ALLARMI.clear();
		SERRANDE.clear();
	}

	// ------------------------------------------------------------------ who does what

	/** What somebody does. Pure. */
	static Reazione reagisce(Chi c) {
		return c.divisa ? Reazione.INTERVIENE : c.anni < 14 ? Reazione.SCAPPA : c.figli ? Reazione.PORTA_VIA : c.bottega ? Reazione.CHIUDE : c.carattere.contains("PAUROSO") ? Reazione.SCAPPA : telefona(c) ? Reazione.CHIAMA : Reazione.SI_SCOSTA;
	}

	/** Whether they call as well, from wherever they have got to: never one of an organisation, nor a child, nor who minds only their own business, nor a dear friend. Pure. */
	static boolean telefona(Chi c) {
		return !c.organizzazione && !c.divisa && c.anni >= 14 && !(c.carattere.contains("OPPORTUNISTA") && !c.carattere.contains("ONESTO")) && c.affinita < 60;
	}

	/** After how many ticks the call goes through: from three to eight seconds. Pure. */
	static int dopo(long seed) {
		return 60 + (int) Math.floorMod(CityHash.mix(seed), 101L);
	}

	// ------------------------------------------------------------------ in the street

	static void register() {
		LotLife.impaurita = (x, z) -> SERRANDE.containsKey((long) x << 32 | z & 0xFFFFFFFFL);
		JusticeService.FERMI.add(Paura::ferma);
	}

	/** Whether somebody has one out of its case in their hand. */
	static boolean pronta(ServerPlayer p) {
		for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem())) {
			if (s.getItem() instanceof ArmaItem && !Carica.di(s).custodia()) {
				return true;
			}
		}
		return false;
	}

	private static boolean traLaGente(ServerPlayer p) {
		Luogo where = Luoghi.di(p).luogo();
		return where == Luogo.STRADA || where == Luogo.VIETATO && Caccia.dove(p).che() == Zone.Che.ABITATO;
	}

	/** Twice a second. */
	static void tick(ServerLevel city, long now) {
		SERRANDE.values().removeIf(until -> until < now);
		if (!Parte.MODULO.acceso()) {
			ALLARMI.clear();
			return;
		}
		for (ServerPlayer p : city.players()) {
			Allarme a = ALLARMI.get(p.getUUID());
			boolean out = !p.isCreative() && !p.isSpectator() && pronta(p) && traLaGente(p);
			if (!out) {
				if (a != null && !a.segnalato && now - a.ultimo > 200) {
					ALLARMI.remove(p.getUUID());
				} else if (a != null && a.segnalato && JusticeService.heat(p) <= 0 && now - a.ultimo > 200) {
					ALLARMI.remove(p.getUUID());
				}
				if (a == null || a.segnalato || now < a.chiamata) {
					continue;
				}
			}
			if (a == null) {
				ALLARMI.put(p.getUUID(), a = new Allarme(now));
				p.sendOverlayMessage(Component.translatable(T + "in_custodia").withStyle(ChatFormatting.YELLOW));
			}
			if (out) {
				a.ultimo = now;
				if (now - a.da >= 20) { // a second to understand what one is seeing
					guardano(city, p, a, now);
				}
			}
			if (!a.segnalato && now >= a.chiamata) {
				a.segnalato = true;
				JusticeService.report(p, CrimeKind.PORTO_ABUSIVO.id(), CrimeKind.PORTO_ABUSIVO.severity(), Math.max(1, a.testimoni), false);
			}
		}
	}

	private static void guardano(ServerLevel city, ServerPlayer p, Allarme a, long now) {
		for (CittadinoEntity e : List.copyOf(ResidentsFeature.director().activeEntities())) {
			Resident r = e.resident();
			if (r == null || !r.alive || a.visti.contains(r.id()) || e.level() != city || e.distanceToSqr(p) > VEDONO * VEDONO || !e.hasLineOfSight(p)) {
				continue;
			}
			a.visti.add(r.id());
			Resident.Relation rel = r.relationOrNull(p.getUUID());
			CittadinoEntity child = figlio(r, e);
			boolean shop = r.activity == Activity.WORK && e.place() != null && r.work().hasPlace();
			Chi who = new Chi(r.identity().age(), !r.faction.isEmpty(), r.profession().lawEnforcement(), shop, child != null, r.identity().traits(), rel == null ? 0 : rel.affinity);
			Reazione what = reagisce(who);
			switch (what) {
				case SCAPPA -> e.scappa(p.position(), 140);
				case PORTA_VIA -> {
					e.scappa(p.position(), 150);
					child.scappa(p.position(), 150);
					a.visti.add(child.resident().id());
				}
				case CHIUDE -> {
					SERRANDE.put((long) r.work().x() << 32 | r.work().z() & 0xFFFFFFFFL, now + GIU);
					porta(r, now);
				}
				case CHIAMA -> {
					e.scappa(p.position(), 46);
					e.gesture(Gesto.TELEFONO);
				}
				case SI_SCOSTA -> e.scappa(p.position(), 46);
				case INTERVIENE -> {
					a.chiamata = Math.min(a.chiamata, now + 10);
					a.testimoni++;
				}
			}
			if (telefona(who)) {
				a.testimoni++;
				a.chiamata = Math.min(a.chiamata, now + dopo(r.id().getLeastSignificantBits() ^ now));
			}
			if (a.visti.size() % 2 == 1) { // not everybody at once
				int line = (int) Math.floorMod(r.id().getMostSignificantBits(), 3L);
				String key = T + "dice." + what.name().toLowerCase(java.util.Locale.ROOT) + "." + (what == Reazione.INTERVIENE ? 0 : line);
				p.sendSystemMessage(Component.translatable(T + "voce", Component.translatable(key)).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** The door of the shop somebody works in: that is what the shutters go by. */
	private static void porta(Resident r, long now) {
		var city = it.trapanimafia.world.CityRepository.ready(r.work().x(), r.work().z());
		if (city != null) {
			int[] door = it.trapanimafia.world.CityLocator.porta(city, r.work().x(), r.work().z());
			SERRANDE.put((long) door[0] << 32 | door[1] & 0xFFFFFFFFL, now + GIU);
		}
	}

	/** A child of theirs who is by them, or null. */
	private static CittadinoEntity figlio(Resident r, CittadinoEntity e) {
		for (UUID id : r.family().children()) {
			CittadinoEntity c = ResidentsFeature.director().entityOf(id);
			if (c != null && c.resident() != null && c.resident().identity().age() < 14 && c.distanceToSqr(e) < 36) {
				return c;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ the patrol

	/** The officer is in front of them: first the words, then some seconds, then the stop; without a hand on anybody when it has been put away. */
	private static boolean ferma(ServerPlayer p, Resident officer) {
		Allarme a = ALLARMI.get(p.getUUID());
		if (a == null || !a.segnalato) {
			return false;
		}
		long now = p.level().getGameTime() / 20;
		if (!pronta(p)) {
			ALLARMI.remove(p.getUUID());
			p.sendSystemMessage(Component.translatable(T + (a.parlano < 0 ? "gia_via" : "grazie")).withStyle(ChatFormatting.AQUA));
			JusticeService.arrest(p, Component.literal(officer.fullName()), true, officer.profession());
			return true;
		}
		if (a.parlano < 0) {
			a.parlano = now;
			p.sendSystemMessage(Component.translatable(T + "posi").withStyle(ChatFormatting.GOLD));
			p.sendOverlayMessage(Component.translatable(T + "posi_come").withStyle(ChatFormatting.GOLD));
		}
		if (now - a.parlano < ASPETTA) {
			return true;
		}
		ALLARMI.remove(p.getUUID());
		return false;
	}
}
