package it.trapanimafia.provincia.pompieri;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.provincia.pompieri.Dissesto.Alloggio;
import it.trapanimafia.provincia.pompieri.Dissesto.Casa;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** The houses left because of a crack (phase 26 [VF-27]): kept with the world for the days of the works; who lives there comes out of another door in the meantime, and tells how it is. Server thread. */
final class Sgomberi implements DialogueOptions.Provider {
	private static final String K = Pompieri.K + "sgombero.";
	private static final Gson GSON = new Gson();
	private static DelMondo<List<String>> dati;
	private static volatile List<Casa> attive = List.of();
	private static final int INSIEME = 6;

	private Sgomberi() {
	}

	static void clear() {
		attive = List.of();
	}

	static void register() {
		dati = new DelMondo<>("vvf_sgomberi", Codec.STRING.listOf(), List.of());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> attive = dati.di(server).stream().map(one -> GSON.fromJson(one, Casa.class)).toList());
		SetUps.register((long day) -> attive.stream().filter(h -> h.attiva(day)).flatMap(h -> Dissesto.cose(h).stream()).toList());
		Programme.altrove = Sgomberi::altrove;
		DialogueOptions.register(new Sgomberi());
	}

	private static void salva(MinecraftServer server, List<Casa> all) {
		attive = List.copyOf(all);
		dati.salva(server, all.stream().map(GSON::toJson).toList());
	}

	private static Casa di(Resident r) {
		for (Casa h : attive) {
			if (r.home().doorX() == h.x && r.home().doorZ() == h.z) {
				return h;
			}
		}
		return null;
	}

	/** The door somebody comes out of while their house is shut; null for their own. */
	private static int[] altrove(Resident r) {
		if (attive.isEmpty()) {
			return null;
		}
		Casa h = di(r);
		return h == null || h.ax == 0 && h.az == 0 ? null : new int[] {h.ax, h.az};
	}

	/** The crew has gone: the house stays shut for the days of the works. Not when a player lives there, who goes on with their own life. */
	static void nuovo(ServerLevel city, Posto p, String town, long day) {
		if (RealEstateService.lotOwnerAt(city.getServer(), p.x(), p.z()) != null || attive.stream().anyMatch(h -> h.x == p.x() && h.z == p.z())) {
			return;
		}
		Casa h = new Casa();
		h.x = p.x();
		h.z = p.z();
		h.wx = p.wx();
		h.wz = p.wz();
		h.comune = town;
		h.via = p.via();
		h.dal = day;
		CityRepository.Loaded data = CityRepository.ready(p.x(), p.z());
		Poi bed = data == null ? null : Luoghi.vicini(data, p.x(), p.z(), Dissesto.VICINO, k -> k == PoiKind.HOTEL || k == PoiKind.GUEST_HOUSE || k == PoiKind.PLACE_OF_WORSHIP).stream().findFirst().orElse(null);
		if (bed != null) {
			h.ax = bed.blockX();
			h.az = bed.blockZ();
		}
		List<Casa> all = new ArrayList<>(attive);
		all.removeIf(o -> !o.attiva(day));
		all.add(h);
		while (all.size() > INSIEME) {
			all.removeFirst();
		}
		salva(city.getServer(), all);
		SetUps.again();
	}

	/** Every second: the works are over, and they come home. */
	static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (attive.stream().anyMatch(h -> !h.attiva(day))) {
			salva(city.getServer(), attive.stream().filter(h -> h.attiva(day)).toList());
		}
	}

	/** What the board of a station says of them, at its end. */
	static Pagina aggiunge(Pagina board, Sedi.Sede s, long day) {
		List<Casa> mine = attive.stream().filter(h -> h.attiva(day) && Sedi.vicina(h.x, h.z).id().equals(s.id())).toList();
		return board == null || mine.isEmpty() ? board : righe(board, mine, day);
	}

	/** Pure. */
	static Pagina righe(Pagina board, List<Casa> houses, long day) {
		Pagina.Penna w = new Pagina.Penna().riga().testo(Component.translatable(K + "titolo"));
		for (Casa h : houses) {
			w.dato(Component.translatable(K + "dove", h.via.isEmpty() ? Component.translatable(K + "senza_nome") : Component.literal(h.via), Comuni.of(h.comune).nome()), Component.translatable(K + "rientro", PaginaTerre.giorni(h.dal + Dissesto.GIORNI - day)));
		}
		w.piccolo(Component.translatable(K + "tutti"));
		List<Pagina.Voce> all = new ArrayList<>(board.voci());
		all.addAll(w.pagina("vvf").voci());
		return new Pagina(board.id(), List.copyOf(all.subList(0, Math.min(all.size(), Pagina.MASSIMO))));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!attive.isEmpty() && di(r) != null) {
			out.add(new DialogueOptions.Option("vvf_sgombero", Component.translatable(K + "opzione"), 14));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Casa h = id.equals("vvf_sgombero") ? di(r) : null;
		if (h == null) {
			return null;
		}
		Alloggio where = Dissesto.alloggio(r.home().household(), h.ax != 0 || h.az != 0);
		r.relation(p.getUUID()).changeAffinity(1);
		return Dialogue.say(npc, r, p, "sgombero." + where.id(), null).map(DialogueOptions.Reply::of).orElse(null);
	}
}
