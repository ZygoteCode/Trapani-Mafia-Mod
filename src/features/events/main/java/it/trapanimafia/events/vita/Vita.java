package it.trapanimafia.events.vita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.events.Lutto;
import it.trapanimafia.events.chiesa.Cerimonie;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Messe;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The life of the town that goes by (leftover of the second phase [NC-28]): at midnight the register is brought up to date ({@link Anagrafe}), the friendships and the quarrels too ({@link Legami});
 * in the morning whoever has an acquaintance among those of the day hears of it by telephone. What has happened in the last weeks stays written, for the notice board of the parish and for the graves.
 */
public final class Vita {
	/** Something that has happened to somebody: {@code lutto}, {@code nascita}, {@code nozze}; to whom, with whom, how old they were, when. */
	public record Nota(String che, UUID chi, UUID altro, int eta, long giorno) {
		static final Codec<Nota> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("che").forGetter(Nota::che), UUIDUtil.CODEC.fieldOf("chi").forGetter(Nota::chi),
				UUIDUtil.CODEC.fieldOf("altro").forGetter(Nota::altro), Codec.INT.fieldOf("eta").forGetter(Nota::eta), Codec.LONG.fieldOf("giorno").forGetter(Nota::giorno)).apply(i, Nota::new));
	}

	/** What is kept: the last day worked out, how many people the town has, the work that waits, the families of the players, what has happened. */
	record Registro(long ultimo, int quanti, List<Resident.Work> posti, List<UUID> cari, List<Nota> note) {
		static final Registro NUOVO = new Registro(Long.MIN_VALUE, 0, List.of(), List.of(), List.of());
		static final Codec<Registro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("ultimo").forGetter(Registro::ultimo), Codec.INT.fieldOf("quanti").forGetter(Registro::quanti),
				Resident.Work.CODEC.listOf().optionalFieldOf("posti", List.of()).forGetter(Registro::posti), UUIDUtil.CODEC.listOf().optionalFieldOf("cari", List.of()).forGetter(Registro::cari),
				Nota.CODEC.listOf().optionalFieldOf("note", List.of()).forGetter(Registro::note)).apply(i, Registro::new));
	}

	/** How many days are made up for at the most when the clock has jumped, how long a note is kept and how many. */
	private static final int INDIETRO = 28, NOTE_GIORNI = 28 * 3, NOTE = 240;
	private static final UUID NESSUNO = new UUID(0, 0);

	private static DelMondo<Registro> registro;
	/** The day each player has last been told what has happened. */
	private static final Map<UUID, Long> DETTO = new HashMap<>();

	private Vita() {
	}

	public static void register() {
		registro = new DelMondo<>("anagrafe_vita", Registro.CODEC, Registro.NUOVO);
		Legami.register();
		Compleanni.register();
		Festicciola.register();
		PaginaAgenda.register();
		Gruppi.register();
		Cassetto.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> DETTO.clear());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	/** What has happened since a day, the newest first. */
	public static List<Nota> note(long since) {
		List<Nota> out = new ArrayList<>();
		for (Nota n : registro == null ? List.<Nota>of() : registro.noto().note()) {
			if (n.giorno() >= since) {
				out.addFirst(n);
			}
		}
		return out;
	}

	private static void tick(ServerLevel city) {
		Census census = ResidentsFeature.census();
		if (census == null || census.size() < 400) {
			return;
		}
		MinecraftServer server = city.getServer();
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Registro r = registro.di(server);
		if (r.ultimo() == Long.MIN_VALUE) {
			registro.salva(server, new Registro(day, Anagrafe.vivi(census), List.of(), List.of(), List.of()));
			return;
		}
		if (day > r.ultimo()) {
			giorni(server, census, r, day);
		}
		if (city.getGameTime() % 100 == 71 && CityCalendar.hour(clock) >= 8) {
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (DETTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
					DETTO.put(p.getUUID(), day);
					racconta(p, day);
				}
			}
		}
	}

	/** The days that have gone by, one after the other. */
	private static void giorni(MinecraftServer server, Census census, Registro r, long day) {
		Set<UUID> cari = new LinkedHashSet<>(r.cari());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			cari.addAll(FactionsFeature.profile(p).family());
		}
		List<Resident.Work> posti = new ArrayList<>(r.posti());
		List<Nota> note = new ArrayList<>(r.note());
		CityRepository.Loaded data = CityRepository.get();
		for (long d = Math.max(r.ultimo() + 1, day - INDIETRO); d <= day; d++) {
			List<UUID[]> nozze = new ArrayList<>();
			if (data != null) {
				for (Cerimonie.Festa f : Cerimonie.di(census, data, d - 1)) {
					if (f.che().tipo() == Messe.Tipo.MATRIMONIO && f.festeggiati().size() == 2) {
						nozze.add(new UUID[] {f.festeggiati().get(0), f.festeggiati().get(1)});
					}
				}
			}
			Anagrafe.Giornata g = Anagrafe.passa(census, d, nozze, posti, cari, r.quanti());
			for (Resident o : g.mancati()) {
				note.add(new Nota("lutto", o.id(), NESSUNO, o.identity().age(), d));
			}
			for (Resident o : g.nati()) {
				note.add(new Nota("nascita", o.id(), o.family().parents().getFirst(), 0, d));
			}
			for (Resident[] two : g.sposi()) {
				note.add(new Nota("nozze", two[0].id(), two[1].id(), 0, d));
			}
			Legami.giorno(server, census, d);
		}
		note.removeIf(n -> n.giorno() < day - NOTE_GIORNI);
		while (note.size() > NOTE) {
			note.removeFirst();
		}
		registro.salva(server, new Registro(day, r.quanti(), List.copyOf(posti), List.copyOf(cari), List.copyOf(note)));
		ResidentsFeature.markDirty();
		piange(server, census, day);
	}

	/** Who has died today and was dear to somebody who is playing: the town mourns them, with the notices and the funeral, when nobody else is being mourned. */
	private static void piange(MinecraftServer server, Census census, long day) {
		Resident dear = null;
		int most = 24;
		for (Nota n : note(day)) {
			Resident r = "lutto".equals(n.che()) ? census.get(n.chi()) : null;
			for (ServerPlayer p : r == null ? List.<ServerPlayer>of() : server.getPlayerList().getPlayers()) {
				Resident.Relation rel = r.relationOrNull(p.getUUID());
				if (rel != null && rel.affinity > most) {
					most = rel.affinity;
					dear = r;
				}
			}
		}
		ServerLevel city = dear == null ? null : TrapaniWorld.level(server);
		if (city != null) {
			Lutto.piange(city, dear, day);
		}
	}

	private static boolean conosce(Resident r, ServerPlayer p) {
		Resident.Relation rel = r == null ? null : r.relationOrNull(p.getUUID());
		return rel != null && rel.knowsName && rel.affinity >= 8;
	}

	/** What one hears in the morning of those one knows. */
	private static void racconta(ServerPlayer p, long day) {
		int told = 0;
		Set<UUID> done = new HashSet<>();
		for (Nota n : note(day)) {
			Resident chi = ResidentsFeature.resident(n.chi()), altro = ResidentsFeature.resident(n.altro());
			Resident noto = conosce(chi, p) ? chi : altro != null && conosce(altro, p) ? altro : null;
			if (chi == null || noto == null || told >= 3 || !done.add(noto.id())) {
				continue;
			}
			told++;
			Component from = Component.literal(noto.displayName());
			switch (n.che()) {
				case "lutto" -> {
					Resident home = casa(chi);
					PhoneService.notify(p, home == null ? from : Component.literal(home.displayName()), "lutto", Component.translatable("trapani_mafia.vita.lutto." + (chi.identity().female() ? "lei" : "lui"), chi.fullName(), n.eta()));
				}
				case "nascita" -> PhoneService.notify(p, from, "famiglia", Component.translatable("trapani_mafia.vita.nascita." + (chi.identity().female() ? "lei" : "lui"), chi.identity().firstName()));
				case "nozze" -> PhoneService.notify(p, from, "famiglia", Component.translatable("trapani_mafia.vita.nozze", (noto == chi ? altro : chi).identity().firstName()));
				default -> told--;
			}
		}
	}

	/** Who of the family of the dead sends the message: the husband or the wife, else a child. */
	private static Resident casa(Resident dead) {
		Resident r = dead.family().spouse() == null ? null : ResidentsFeature.resident(dead.family().spouse());
		if (r != null && r.alive) {
			return r;
		}
		for (UUID child : dead.family().children()) {
			Resident o = ResidentsFeature.resident(child);
			if (o != null && o.alive && o.identity().age() >= 18) {
				return o;
			}
		}
		return null;
	}
}
