package it.trapanimafia.investigation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Justice slow but not closed (phase 10 [20]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.20): a case that failed goes to the archive, and weeks of the game later it may
 * open again: when a document comes out (two to four weeks after), or sooner, when a collaborator of justice starts to speak. The case comes back to whoever had
 * it, with what was found then and one thing more.
 */
final class Archivio {
	/** Days after which a document comes out, at least and at most. */
	static final int FROM = 14, SPAN = 14;
	static final int KEPT = 3;

	record Entry(InvestigationCase file, long failed, boolean reopened) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
				InvestigationCase.CODEC.fieldOf("case").forGetter(Entry::file),
				Codec.LONG.fieldOf("failed").forGetter(Entry::failed),
				Codec.BOOL.optionalFieldOf("reopened", false).forGetter(Entry::reopened)
		).apply(i, Entry::new));

		/** The day the document comes out: the same every time for the same case. */
		long due() {
			return failed + FROM + Math.floorMod(file.id().hashCode(), SPAN);
		}

		/** Whether it opens again today: the document, or a collaborator who spoke after it failed. */
		boolean opens(long day, long spoke) {
			return !reopened && (day >= due() || spoke > failed && spoke <= day);
		}
	}

	static final Codec<List<Entry>> CODEC = Entry.CODEC.listOf();

	private static long reopenedDay = Long.MIN_VALUE;

	static void register() {
		NewsDesk.addSpecial(day -> day == reopenedDay ? "trapani_mafia.news.special.caso_riaperto" : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 133) {
				tick(server);
			}
		});
	}

	static List<Entry> of(ServerPlayer p) {
		List<Entry> l = p.getAttached(InvestigationFeature.ARCHIVIO);
		return l == null ? List.of() : l;
	}

	/** A case failed: into the archive, unless it was already a reopened one. */
	static void file(ServerPlayer p, InvestigationCase c) {
		if (NetworkCaseGenerator.KIND.equals(c.kind())) {
			return;
		}
		List<Entry> l = new ArrayList<>(of(p));
		if (l.stream().anyMatch(e -> e.file().id().equals(c.id()))) {
			return; // a second chance only
		}
		l.add(new Entry(c, CityCalendar.day(p.level().getOverworldClockTime()), false));
		while (l.size() > KEPT) {
			l.removeFirst();
		}
		p.setAttached(InvestigationFeature.ARCHIVIO, List.copyOf(l));
	}

	/** With what was found then and the next thing found now. */
	static InvestigationCase reopen(InvestigationCase c) {
		InvestigationCase out = c.withStatus(InvestigationCase.OPEN);
		for (InvestigationCase.Lead lead : c.leads()) {
			if (!lead.found()) {
				return out.withLead(new InvestigationCase.Lead(lead.id(), lead.type(), lead.witness(), lead.witnessName(), lead.x(), lead.z(),
						lead.attribute(), lead.value(), true));
			}
		}
		return out;
	}

	private static void tick(MinecraftServer server) {
		long spoke = it.trapanimafia.core.Collaboratori.lastSpoke;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			List<Entry> l = of(p);
			if (l.isEmpty() || InvestigationService.data(p).active().isPresent()) {
				continue;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			for (int i = 0; i < l.size(); i++) {
				Entry e = l.get(i);
				if (!e.opens(day, spoke)) {
					continue;
				}
				boolean collaborator = spoke > e.failed() && day < e.due();
				List<Entry> next = new ArrayList<>(l);
				next.set(i, new Entry(e.file(), e.failed(), true));
				p.setAttached(InvestigationFeature.ARCHIVIO, List.copyOf(next));
				InvestigationService.save(p, InvestigationService.data(p).withCase(reopen(e.file())));
				reopenedDay = day;
				Component why = Component.translatable(collaborator ? "trapani_mafia.archivio.collaboratore" : "trapani_mafia.archivio.documento");
				p.sendSystemMessage(Component.translatable("trapani_mafia.archivio.riaperto", e.file().place(), why).withStyle(ChatFormatting.GOLD));
				PhoneService.notify(p, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
						Component.translatable("trapani_mafia.archivio.riaperto", e.file().place(), why));
				break;
			}
		}
	}
}
