package it.trapanimafia.provincia.prevenzione;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.pompieri.Pompieri;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who stands by at a feast (phase 26 [VF-37]): the pumper by the kerb, two of them beside it, four extinguishers about the square. A volunteer may do the round: four to look over, one or two are low and are changed. Server thread.
 */
public final class Presidio implements DialogueOptions.Provider {
	private static final String K = PaginaPrevenzione.K + "presidio.";
	private static final Oggi FATTO = new Oggi("vvf_vigilanza");

	private static final Map<String, java.util.Optional<Vigilanza.Sul>> POSTI = new java.util.concurrent.ConcurrentHashMap<>();
	private static long giorno = Long.MIN_VALUE;
	/** Who does the round: which they have looked over, by the service. */
	private static final Map<UUID, Set<Integer>> RONDE = new HashMap<>();
	private static final Map<UUID, String> DOVE = new HashMap<>();
	private static final Map<UUID, UUID> GUARDIE = new HashMap<>();

	private Presidio() {
	}

	static void register() {
		DialogueOptions.register(new Presidio());
		Soste.register(day -> {
			List<Soste.Sosta> out = new ArrayList<>();
			for (Vigilanza.Sul p : di(day)) {
				out.add(new Soste.Sosta(p.furgone() ? VehicleType.FURGONE_VVF : VehicleType.AUTOPOMPA, p.furgone() ? 0 : 1, p.mezzo()[0], p.mezzo()[1], (float) p.mezzo()[2], false, "", p.s().dalle(), Math.min(24, p.s().alle())));
			}
			return out;
		});
	}

	static void clear() {
		POSTI.clear();
		RONDE.clear();
		DOVE.clear();
		GUARDIE.clear();
		giorno = Long.MIN_VALUE;
	}

	/** Those that have found their place. */
	private static List<Vigilanza.Sul> posti() {
		return POSTI.values().stream().flatMap(java.util.Optional::stream).toList();
	}

	/** Those of a day whose square is on the maps by now. */
	private static List<Vigilanza.Sul> di(long day) {
		if (day != giorno) {
			clear();
			giorno = day;
		}
		List<Vigilanza.Sul> out = new ArrayList<>();
		for (Vigilanza.Servizio s : Vigilanza.del(day)) {
			java.util.Optional<Vigilanza.Sul> known = it.trapanimafia.world.Preparativi.aparte(POSTI, s.id(), k -> {
				CityRepository.Loaded data = CityRepository.at(s.x(), s.z());
				return java.util.Optional.ofNullable(data == null ? null : Vigilanza.posto(data, s));
			});
			if (known != null) {
				known.ifPresent(out::add);
			}
		}
		return out;
	}

	/** Every tick; every two seconds it does something. */
	static void tick(ServerLevel city, long now) {
		if (now % 40 != 11) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Vigilanza.Sul p : di(day)) {
			boolean on = hour >= p.s().dalle() && hour < p.s().alle();
			for (int k = 0; k < p.estintori().size(); k++) {
				int[] at = p.estintori().get(k);
				if (on) {
					SetUps.add(new SetUps.SetUp("vvf/vigilanza/" + p.s().id() + "/" + k, at[0], at[1], 0, 24, () -> new Pieces().add("estintore", at[0], CityTerrain.standY(at[0], at[1]), at[1], 0).blocks()));
				} else {
					SetUps.toglie("vvf/vigilanza/" + p.s().id() + "/" + k);
				}
			}
			if (!on) {
				continue;
			}
			double a = Math.toRadians(p.mezzo()[2]), fx = -Math.sin(a), fz = Math.cos(a), rx = -Math.cos(a), rz = -Math.sin(a); // before the truck, on the side of the pavement
			for (int k = 0; k < 2; k++) {
				int x = (int) Math.floor(p.mezzo()[0] + fx * (5.6 + k) + rx * (1.6 - 1.3 * k)), z = (int) Math.floor(p.mezzo()[1] + fz * (5.6 + k) + rz * (1.6 - 1.3 * k));
				CittadinoEntity e = InServizio.tiene(city, "vigilanza/" + p.s().id() + "/" + k, x, z, null, null);
				if (e != null) {
					CitizenAccessories.part(e, Abito.POMPIERE, k == 0 ? Accessorio.ELMO_POMPIERE : null, null, null, k == 0 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA);
					e.getLookControl().setLookAt(p.s().x() + 0.5, e.getEyeY(), p.s().z() + 0.5);
					GUARDIE.put(e.residentId(), e.residentId());
				}
			}
		}
	}

	/** A click on an extinguisher that is not of a call. @return whether it is one of a round */
	public static boolean clic(ServerPlayer p, ServerLevel city, BlockPos pos) {
		String where = DOVE.get(p.getUUID());
		for (Vigilanza.Sul s : posti()) {
			for (int k = 0; k < s.estintori().size(); k++) {
				int[] at = s.estintori().get(k);
				if (Math.abs(at[0] - pos.getX()) > 2 || Math.abs(at[1] - pos.getZ()) > 2) {
					continue;
				}
				if (!s.s().id().equals(where)) {
					p.sendOverlayMessage(Component.translatable(K + "non_toccare"));
					return true;
				}
				Set<Integer> done = RONDE.computeIfAbsent(p.getUUID(), u -> new HashSet<>());
				if (!done.add(k)) {
					p.sendOverlayMessage(Component.translatable(K + "gia"));
					return true;
				}
				boolean low = Math.floorMod(at[0] * 31L + at[1] * 17L + giorno, 3L) == 0;
				city.playSound(null, pos, low ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6f, low ? 1.6f : 1.3f);
				p.sendOverlayMessage(Component.translatable(K + (low ? "scarico" : "carico"), done.size(), s.estintori().size()).withStyle(low ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
				if (done.size() >= s.estintori().size()) {
					RONDE.remove(p.getUUID());
					DOVE.remove(p.getUUID());
					long pay = Divieto.numero("paga_vigilanza");
					EconomyService.earn(p, pay, true, "trapani_mafia.ledger.vigile_volontario", "Vigili del fuoco");
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
					p.sendSystemMessage(Component.translatable(K + "fatto", Money.format(pay)).withStyle(ChatFormatting.GREEN));
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (GUARDIE.containsKey(r.id()) && !DOVE.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("vvf_ronda", Component.translatable(K + "opzione"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("vvf_ronda")) {
			return null;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Vigilanza.Sul here = posti().stream().filter(s -> Math.hypot(s.mezzo()[0] - npc.getX(), s.mezzo()[1] - npc.getZ()) < 24).findFirst().orElse(null);
		String key = K + (here == null || here.estintori().isEmpty() ? "niente" : !Pompieri.volontario(p) ? "corso" : FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day ? "basta" : "vai");
		if (key.endsWith(".vai")) {
			FATTO.put(p.getUUID(), day);
			DOVE.put(p.getUUID(), here.s().id());
			RONDE.put(p.getUUID(), new HashSet<>());
		}
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
