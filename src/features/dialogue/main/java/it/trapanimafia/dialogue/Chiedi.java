package it.trapanimafia.dialogue;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * «Ask in Sicilian» (phase 16 [NC-24]): a question written freely in the dialogue, in Sicilian, Italian or English, without any AI: the words are matched
 * against the things the citizen can answer now (the options offered), and the first that fits is answered as if chosen. What is not understood gets an
 * honest «I didn't understand». Nothing leaves the server.
 */
final class Chiedi {
	/** The words that lead to each option, accents and capitals aside: Sicilian, Italian and English. */
	static final Map<String, List<String>> WORDS = new LinkedHashMap<>();

	static {
		WORDS.put("presentati", List.of("chiami", "chiamu", "chiama", "nome", "nomu", "cu si", "chi sei", "who are you", "your name", "name"));
		WORDS.put("voci", List.of("si dici", "si dice", "in giro", "voci", "chiacchier", "gossip", "rumour", "rumor", "what are people saying"));
		WORDS.put("notizie", List.of("novita", "nnovita", "nuovo", "news", "what's new", "whats new", "chi c'e di novu"));
		WORDS.put("proverbio", List.of("proverbio", "pruverbiu", "detto", "muttu", "proverb", "saying"));
		WORDS.put("leggenda", List.of("leggenda", "liggenna", "cunta", "racconta", "legend", "story", "storia"));
		WORDS.put("visita", List.of("dottore", "dutturi", "male", "ferito", "firutu", "malatu", "sick", "hurt", "doctor", "visita"));
		WORDS.put("favore_chiedi", List.of("serve", "servi", "aiuto", "aiutu", "favore", "favuri", "spesa", "spisa", "help", "favour", "favor"));
		WORDS.put("chiacchiera", List.of("come va", "comu va", "come sta", "comu sta", "how are you", "tuttu a postu", "tutto bene"));
		WORDS.put("condoglianze", List.of("condoglianze", "cunnuglianzi", "mi dispiace", "sorry for your loss"));
		WORDS.put("latitante_vicini", List.of("strano", "stranu", "latitante", "latitanti", "vicinato", "vicinatu", "suspicious", "fugitive"));
		WORDS.put("paura_coraggio", List.of("coraggio", "curaggiu", "non e solo", "nun e sulu", "denunci", "dinunzi", "not alone", "report it"));
		WORDS.put("borseggio_ferma", List.of("ridammi", "portafoglio", "purtafogghiu", "wallet", "give it back"));
		WORDS.put("white_list", List.of("white list", "lista bianca", "prefettura"));
		WORDS.put("vossia", List.of("vossia", "voscienza", "lei", "rispetto"));
		WORDS.put("saluta", List.of("ciao", "arrivederci", "a prossima", "salutamu", "statti bonu", "bye", "goodbye", "addio"));
	}

	private Chiedi() {
	}

	/** The text as the matching reads it: lower case, without accents, letters and spaces. */
	static String normal(String text) {
		String s = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return " " + s.replaceAll("[^a-z' ]", " ").replaceAll(" +", " ").trim() + " ";
	}

	/** The option a question leads to, among those offered now, or null. */
	static String match(String text, List<String> offered) {
		String n = normal(text);
		for (Map.Entry<String, List<String>> e : WORDS.entrySet()) {
			if (!offered.contains(e.getKey())) {
				continue;
			}
			for (String w : e.getValue()) {
				if (n.contains(w.length() <= 4 ? " " + w + " " : w)) {
					return e.getKey();
				}
			}
		}
		return null;
	}

	static void ask(ServerPlayer player, int entityId, String text) {
		Entity e = player.level().getEntity(entityId);
		if (!(e instanceof CittadinoEntity npc) || !npc.isAlive() || npc.distanceToSqr(player) > Conversation.MAX_DISTANCE_SQ || text.isBlank()) {
			return;
		}
		Resident r = npc.resident();
		if (r == null) {
			return;
		}
		List<String> offered = Conversation.options(player, npc, r).stream().map(o -> o.id()).toList();
		String option = match(text, offered);
		if (option != null) {
			Conversation.choose(player, entityId, option);
			return;
		}
		Spoken s = Conversation.say(npc, r, player, "non_capito", null).orElse(null);
		if (s != null) {
			npc.say(s.main(), s.it(), s.en(), 100);
		}
		Conversation.send(player, npc, r, s);
	}
}
