package it.trapanimafia.quotidiano.studi;

import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.Fatti;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoFeature;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.voci.Gazzettino;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One's own degree (phase 32 [AD-30]): on one of the days the town graduates somebody, before the same steps, with relatives of somebody else and one's own friends. The commission lets one begin, one says the first sentence, and then there is a number,
 * a laurel, and the papiro, that tells the truth in rhyme with what one has really done. Server thread, but for the pages.
 */
final class Laurea {
	static final double DALLE = 10.6, ALLE = 13;
	private static final double VICINO = 18;
	private static final int PAUSA = 20 * 6;
	static final String FOGLIO = "laurea", K = "trapani_mafia.laurea.";
	/** What the three first sentences are worth. */
	static final int[] INIZI = {2, 0, 1};
	/** How many couplets the papiro has. */
	static final int VERSI = 5;

	/** Where one is in it: since when, which sentence one began with (or −1), whether it has been said out loud. */
	private static final class Seduta {
		long da;
		int inizio = -1;
	}

	private static final Map<UUID, Seduta> SEDUTE = new HashMap<>();

	private Laurea() {
	}

	static void clear() {
		SEDUTE.clear();
	}

	/** The next day of degrees, from one on. */
	static long prossima(long day) {
		Momento m = Polo.giorno();
		return m == null ? day + 1 : m.prossimo(day);
	}

	/** What the thesis is worth, from two to four, and the first sentence. Pure. */
	static int tesi(UUID who, int thesis, int beginning) {
		return 2 + (int) Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ thesis * 7_919L), 3L) + INIZI[Math.clamp(beginning, 0, 2)];
	}

	static void register() {
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Studente s = Polo.di(p);
				if (about.equals("papiro")) {
					return papiro(p.getGameProfile().name(), conti(p), s.finale());
				}
				return SEDUTE.containsKey(p.getUUID()) ? inizio(s.tesi()) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Seduta now = SEDUTE.get(p.getUUID());
				if (now != null && now.inizio < 0 && action.matches("[0-2]")) {
					now.inizio = Integer.parseInt(action);
					now.da = p.level().getGameTime();
					Pagine.chiudi(p);
					Corpo.fa(p, Gesto.CHIACCHIERA);
					Vita.scrive(p, ChatFormatting.GRAY, "laurea.effetto." + now.inizio);
				}
			}
		});
	}

	/** The commission, and the first sentence. Pure. */
	static Pagina inizio(int thesis) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).piccolo(Component.translatable("trapani_mafia.studi.tesi." + Math.max(0, thesis))).testo(Component.translatable(K + "commissione"));
		for (int k = 0; k < INIZI.length; k++) {
			w.tasto(Component.translatable(K + "inizio." + k), FOGLIO + ":" + k);
		}
		return w.pagina(FOGLIO);
	}

	/** What one has really done: coffees, kilometres on foot, arancine, matches lost, faints. */
	static int[] conti(ServerPlayer p) {
		var s = p.getStats();
		it.trapanimafia.quotidiano.sport.Carriera c = it.trapanimafia.quotidiano.sport.Carriera.di(p);
		int lost = c.giocate().values().stream().mapToInt(Integer::intValue).sum() - c.vinte().values().stream().mapToInt(Integer::intValue).sum();
		return new int[] {usato(p, "caffe"), (s.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) + s.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM))) / 100_000, usato(p, "arancina"), Math.max(0, lost), s.getValue(Stats.CUSTOM.get(Stats.DEATHS))};
	}

	private static int usato(ServerPlayer p, String thing) {
		return p.getStats().getValue(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(thing))));
	}

	/** The papiro: a couplet for each thing, one way when there is much to say of it and another when there is nothing. Pure. */
	static Pagina papiro(String name, int[] counts, int mark) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "papiro", name)).piccolo(Component.translatable(K + "papiro_nota"));
		for (int k = 0; k < VERSI; k++) {
			w.testo(Component.translatable(K + "verso." + k + (counts[k] > 0 ? ".si" : ".no"), counts[k]));
		}
		return w.riga().buono(Component.translatable(K + "congedo." + (mark >= 110 ? "alto" : mark >= 100 ? "medio" : "basso"))).pagina(FOGLIO);
	}

	static void secondo(ServerLevel city, long day, double hour) {
		Momento m = Polo.giorno();
		if (m == null || m.posto() == null) {
			return;
		}
		long now = city.getGameTime();
		for (ServerPlayer p : city.players()) {
			Studente s = Polo.di(p);
			if (!s.studia() || s.discute() < 0) {
				continue;
			}
			if (s.discute() < day || s.discute() == day && hour >= ALLE && !SEDUTE.containsKey(p.getUUID())) { // one was not there: there is another day
				long when = prossima(day + 1);
				Polo.metti(p, s.sceglie(s.tesi(), when));
				it.trapanimafia.phone.Agenda.segna(p, when, DALLE, Polo.K + "agenda");
				Vita.scrive(p, ChatFormatting.GOLD, "laurea.rimandata", it.trapanimafia.phone.Agenda.data(when));
				continue;
			}
			boolean there = s.discute() == day && Math.hypot(p.getX() - m.posto().x(), p.getZ() - m.posto().z()) < VICINO;
			Seduta sit = SEDUTE.get(p.getUUID());
			if (sit == null && there && hour >= DALLE && hour < ALLE) {
				sit = new Seduta();
				sit.da = now;
				SEDUTE.put(p.getUUID(), sit);
				Vita.scrive(p, ChatFormatting.AQUA, "laurea.chiama", p.getGameProfile().name());
				Pagine.mostra(p, FOGLIO + ":");
			} else if (sit != null && !there) {
				SEDUTE.remove(p.getUUID());
			} else if (sit != null && sit.inizio < 0 && now - sit.da > 20 * 40) { // one has forgotten one's words: somebody coughs
				sit.inizio = 1;
				sit.da = now;
				Pagine.chiudi(p);
			} else if (sit != null && sit.inizio >= 0 && now - sit.da >= PAUSA) {
				SEDUTE.remove(p.getUUID());
				proclama(city, p, s, m, sit.inizio, day);
			}
		}
	}

	private static void proclama(ServerLevel city, ServerPlayer p, Studente s, Momento m, int beginning, long day) {
		int mark = Esame.laurea(s.voti().values(), tesi(p.getUUID(), s.tesi(), beginning));
		Polo.metti(p, s.proclamato(day, mark));
		String said = mark == Esame.CENTODIECI_E_LODE ? "110 e lode" : String.valueOf(mark);
		Vita.scrive(p, ChatFormatting.GOLD, "laurea.proclama", p.getGameProfile().name(), said);
		ItemStack crown = new ItemStack(PersonaggiFeature.item(Accessorio.CORONA_ALLORO));
		if (p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
			p.setItemSlot(EquipmentSlot.HEAD, crown);
		} else {
			p.getInventory().placeItemBackInInventory(crown, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		ItemStack parchment = new ItemStack(QuotidianoFeature.PERGAMENA);
		parchment.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(p.getGameProfile().name()), Component.translatable("trapani_mafia.studi.corso"), Component.literal(said + (mark > 110 ? "" : "/110")), it.trapanimafia.phone.Agenda.data(day))));
		p.getInventory().placeItemBackInInventory(parchment, net.minecraft.util.Prediction.SERVER_ONLY);
		city.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.6, p.getZ(), 26, 1.4, 0.9, 1.4, 0.1);
		city.playSound(null, p.blockPosition(), QuotidianoSuoni.APPLAUSI, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 1);
		int n = 0;
		for (CittadinoEntity e : Giornate.chi(city, m)) {
			e.face(p, 160);
			e.gesture(Gesto.APPLAUDE);
			if (n < 3) {
				Vita.dice(e, "laurea.grida." + n++);
			}
		}
		Corpo.fa(p, Gesto.ABBRACCIA);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, mark >= 110 ? 5 : 3));
		PhoneService.detta(p, "mamma", "trapani_mafia.phone.mamma", "trapani_mafia.laurea.mamma." + Math.floorMod(p.getUUID().hashCode(), 2));
		Fatti.chi(p, who -> Gazzettino.fatto(city.getServer(), NewsDesk.Foglio.CRONACA, "laurea/" + p.getUUID(), "laurea", who, "=" + said));
		Pagine.mostra(p, FOGLIO + ":papiro");
	}
}
