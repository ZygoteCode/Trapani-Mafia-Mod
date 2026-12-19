package it.trapanimafia.dialogue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;

import java.io.Reader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * All dialogue lines and NPC-to-NPC exchanges, loaded from data packs
 * ({@code data/<namespace>/dialogue/**}.json) and reloaded with {@code /reload}.
 */
public final class DialogueLibrary implements ResourceManagerReloadListener {
	public static final Identifier ID = TrapaniIds.id("dialogue");

	/** An ambient exchange: speaker A uses topic {@code a}, B answers with topic {@code b}. */
	public record Exchange(String id, String a, String b, DialogueLine.Conditions when, double weight) {
	}

	private static volatile DialogueLibrary current = new DialogueLibrary();
	private volatile Map<String, List<DialogueLine>> byTopic = Map.of();
	private volatile List<Exchange> exchanges = List.of();
	private final Map<UUID, Deque<String>> recent = new HashMap<>();

	public static DialogueLibrary get() {
		return current;
	}

	DialogueLibrary() {
		current = this;
	}

	public int lineCount() {
		return byTopic.values().stream().mapToInt(List::size).sum();
	}

	public int exchangeCount() {
		return exchanges.size();
	}

	public Map<String, List<DialogueLine>> topics() {
		return byTopic;
	}

	@Override
	public void onResourceManagerReload(ResourceManager manager) {
		Map<String, List<DialogueLine>> topics = new HashMap<>();
		List<Exchange> ex = new ArrayList<>();
		Map<Identifier, Resource> files = manager.listResources("dialogue", id -> id.getPath().endsWith(".json"));
		for (Map.Entry<Identifier, Resource> f : files.entrySet()) {
			try (Reader reader = f.getValue().openAsReader()) {
				JsonElement root = JsonParser.parseReader(reader);
				JsonObject obj = root.getAsJsonObject();
				String defaultTopic = obj.has("topic") ? obj.get("topic").getAsString() : "smalltalk";
				if (obj.has("lines")) {
					for (JsonElement e : obj.getAsJsonArray("lines")) {
						DialogueLine line = DialogueLine.parse(e.getAsJsonObject(), defaultTopic);
						if (!line.scn().isEmpty()) {
							topics.computeIfAbsent(line.topic(), k -> new ArrayList<>()).add(line);
						}
					}
				}
				if (obj.has("exchanges")) {
					for (JsonElement e : obj.getAsJsonArray("exchanges")) {
						JsonObject x = e.getAsJsonObject();
						DialogueLine.Conditions when = DialogueLine.parse(x, "x").when();
						ex.add(new Exchange(x.get("id").getAsString(), x.get("a").getAsString(), x.get("b").getAsString(), when,
								x.has("weight") ? x.get("weight").getAsDouble() : 1.0));
					}
				}
			} catch (Exception e) {
				TrapaniMafiaMod.LOGGER.error("File di dialogo non valido {}: {}", f.getKey(), e.getMessage());
			}
		}
		Map<String, List<DialogueLine>> frozen = new HashMap<>();
		topics.forEach((k, v) -> frozen.put(k, List.copyOf(v)));
		byTopic = Map.copyOf(frozen);
		exchanges = List.copyOf(ex);
		TrapaniMafiaMod.LOGGER.info("Dialoghi caricati: {} battute in {} argomenti, {} scambi", lineCount(), byTopic.size(), exchanges.size());
	}

	/** Picks a line of a topic suitable for the speaker, avoiding the speaker's last few lines. */
	public Optional<DialogueLine> pick(String topic, Resident speaker, int affinity, boolean known, double hour, Activity activity,
									   RandomSource random) {
		List<DialogueLine> lines = byTopic.get(topic);
		if (lines == null || lines.isEmpty()) {
			return Optional.empty();
		}
		Deque<String> last;
		synchronized (recent) {
			last = recent.computeIfAbsent(speaker.id(), k -> new ArrayDeque<>());
		}
		List<DialogueLine> ok = new ArrayList<>();
		double total = 0;
		for (DialogueLine l : lines) {
			if (l.when().test(speaker, affinity, known, hour, activity) && !last.contains(l.id())) {
				ok.add(l);
				total += l.weight();
			}
		}
		if (ok.isEmpty()) {
			for (DialogueLine l : lines) {
				if (l.when().test(speaker, affinity, known, hour, activity)) {
					ok.add(l);
					total += l.weight();
				}
			}
		}
		if (ok.isEmpty()) {
			return Optional.empty();
		}
		double roll = random.nextDouble() * total;
		DialogueLine chosen = ok.getLast();
		for (DialogueLine l : ok) {
			roll -= l.weight();
			if (roll <= 0) {
				chosen = l;
				break;
			}
		}
		synchronized (recent) {
			last.addLast(chosen.id());
			while (last.size() > 6) {
				last.removeFirst();
			}
		}
		return Optional.of(chosen);
	}

	public Optional<Exchange> pickExchange(Resident a, Resident b, double hour, Activity activity, RandomSource random) {
		List<Exchange> ok = new ArrayList<>();
		double total = 0;
		for (Exchange e : exchanges) {
			if (e.when().test(a, 0, false, hour, activity) && byTopic.containsKey(e.a()) && byTopic.containsKey(e.b())) {
				ok.add(e);
				total += e.weight();
			}
		}
		if (ok.isEmpty()) {
			return Optional.empty();
		}
		double roll = random.nextDouble() * total;
		for (Exchange e : ok) {
			roll -= e.weight();
			if (roll <= 0) {
				return Optional.of(e);
			}
		}
		return Optional.of(ok.getLast());
	}

	/** For tests and the audit command: lines whose Sicilian still needs native review. */
	public long uncertainCount() {
		return byTopic.values().stream().flatMap(List::stream).filter(l -> !"comune".equals(l.certainty())).count();
	}
}
