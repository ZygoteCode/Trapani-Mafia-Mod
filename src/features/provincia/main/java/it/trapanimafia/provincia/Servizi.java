package it.trapanimafia.provincia;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.provincia.Piazze.Largo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * What a town still has and what it has lost (phase 20 [PV-16, PV-29, PV-30]): the bank that has shut its counter comes once a week with a small bus, and the old people of the town are
 * there before it opens; the post office three days in six, the doctor two days a week when one is waited for. Whoever lives there tells how it is, with the numbers of today.
 */
final class Servizi implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.servizi.";
	/** From when to when the counter on wheels is in the square, and which of the places of the town it has. */
	static final double APRE = 9, CHIUDE = 12.5;
	private static final int POSTO = 7;

	static void register() {
		DialogueOptions.register(new Servizi());
		Soste.register(day -> {
			StatoProvincia s = ProvinciaServer.seen;
			List<Soste.Sosta> out = new ArrayList<>();
			for (Comuni.Profilo c : s == null ? List.<Comuni.Profilo>of() : Comuni.all()) {
				Largo l = Demografia.bancaMobile(s, c, day) ? Piazze.di(c.id(), POSTO) : null;
				if (l != null) {
					double[] at = l.accosto();
					out.add(new Soste.Sosta(VehicleType.MINIBUS, 1, at[0], at[1], l.yaw(), false, "Banca", APRE - 0.6, CHIUDE + 0.3));
				}
			}
			return out;
		});
		Paesani.register(Servizi::fila);
		Paesani.register(Servizi::daldottore);
	}

	/** The mornings of the doctor who stands in: the old people of the town are at the surgery before it opens. */
	private static Programme.Duty daldottore(Resident r, long day, double hour) {
		if (r.identity().age() < 60 || hour < 8 || hour >= 11.8) {
			return null;
		}
		String town = Paesani.town(r.id());
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null || Demografia.di(s, town).medici > 0 || !Demografia.ambulatorio(s, Comuni.of(town), day)) {
			return null;
		}
		int h = (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 7919), 1000L);
		double at = 8 + (h % 100) / 100.0 * 2.6;
		if (h >= 380 || hour < at || hour >= at + 1.1) {
			return null;
		}
		int[] door = AMBULATORI.computeIfAbsent(town, t -> {
			int[] middle = Piazze.centro(t);
			return Luoghi.vicini(middle[0], middle[1], 1_500, k -> k == PoiKind.DOCTORS || k == PoiKind.CLINIC || k == PoiKind.PHARMACY).stream()
					.min(java.util.Comparator.comparingInt(p -> p.kind() == PoiKind.PHARMACY ? 1 : 0)).map(p -> Luoghi.davanti(p, middle[0], middle[1])).orElse(null);
		});
		return door == null ? null : new Programme.Duty(Activity.VISIT, door[0], door[1]);
	}

	private static final java.util.Map<String, int[]> AMBULATORI = new java.util.concurrent.ConcurrentHashMap<>();

	/** On the day of the counter some of the old people of the town have something to pay or to draw: each in their half hour. */
	private static Programme.Duty fila(Resident r, long day, double hour) {
		if (r.identity().age() < 58 || hour < APRE - 0.3 || hour >= CHIUDE) {
			return null;
		}
		String town = Paesani.town(r.id());
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null || !Demografia.bancaMobile(s, Comuni.of(town), day)) {
			return null;
		}
		int h = (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 6151), 1000L);
		double at = APRE - 0.3 + (h % 100) / 100.0 * 2.9;
		if (h >= 420 || hour < at || hour >= at + 0.7) {
			return null;
		}
		Largo l = Piazze.di(town, POSTO);
		if (l == null) {
			return null;
		}
		// on the pavement side of it, one behind the other
		double[] van = l.accosto();
		double along = 1 - (h % 7) * 0.9, across = 2.1;
		return new Programme.Duty(Activity.MARKET, (int) Math.floor(van[0] + l.ux() * along - l.uz() * across), (int) Math.floor(van[1] + l.uz() * along + l.ux() * across));
	}

	// ------------------------------------------------------------------ a word about it

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		if (town == null || r.identity().age() < 16 || npc.distanceTo(p) > 8 || ProvinciaServer.seen == null) {
			return;
		}
		// one thing or the other, so that not everybody is asked the same
		if (r.identity().index() % 2 == 0) {
			out.add(new DialogueOptions.Option("paese_case", Component.translatable(KEY + "opzione.case"), 35));
		} else {
			out.add(new DialogueOptions.Option("paese_servizi", Component.translatable(KEY + "opzione.servizi"), 35));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String town = id.equals("paese_case") || id.equals("paese_servizi") ? Paesani.town(r.id()) : null;
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null) {
			return null;
		}
		Comuni.Profilo c = Comuni.of(town);
		java.util.function.Function<Racconto<String>, String> says = id.equals("paese_case") ? in -> case_(in, s, c, r.identity().age()) : in -> servizi(in, s, c, r.identity().age());
		return DialogueOptions.Reply.of(new Spoken(says.apply(Racconto.voce(ModLang.SICILIAN)), says.apply(Racconto.voce(ModLang.ITALIAN)), says.apply(Racconto.voce(ModLang.ENGLISH)), "comune"));
	}

	/** Of the shut houses: how many in a hundred, and what one thinks of it. */
	static String case_(Racconto<String> in, StatoProvincia s, Comuni.Profilo c, int age) {
		int shut = (int) Math.round(Demografia.di(s, c.id()).case_ / 10);
		return in.say(KEY + "case." + (shut >= 24 ? "tante." : c.costa() && Demografia.seconde(c) >= 180 ? "mare." : "poche.") + age % 3, String.valueOf(shut), c.nome());
	}

	/** The doctor, the bank and the post office of the town, as they are today. */
	static String servizi(Racconto<String> in, StatoProvincia s, Comuni.Profilo c, int age) {
		Demografia.Vita v = Demografia.di(s, c.id());
		int[] days = Demografia.giorni(c);
		String doctor = v.medici >= v.medici_dovuti ? in.say(KEY + "medico.si." + age % 2) : v.medici > 0 ? in.say(KEY + "medico.pochi", String.valueOf(v.medici_dovuti - v.medici))
				: in.say(KEY + "medico.giorni", in.say("trapani_mafia.provincia.giorno." + days[0]), in.say("trapani_mafia.provincia.giorno." + days[1]));
		String bank = v.banca == null ? in.say(KEY + "banca.si") : in.say(KEY + "banca.mobile", in.say("trapani_mafia.provincia.giorno." + Demografia.sportelloMobile(c)));
		String post = Demografia.postaRidotta(c) ? in.say(KEY + "posta.ridotta") : v.pluriclassi > 0 ? in.say(KEY + "scuola.insieme", String.valueOf(Demografia.alunni(v))) : in.say(KEY + "posta.si." + age % 2);
		return doctor + " " + bank + " " + post;
	}
}
