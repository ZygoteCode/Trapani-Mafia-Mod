package it.trapanimafia.client.test;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/** While the game is being tried: every text of the mod that is asked for and has no words. Whoever plays would read {@code trapani_mafia.oggi.sbarco} in the middle of a page. */
final class ParoleMancanti extends Language {
	private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();
	private static final ConcurrentLinkedQueue<String> NEW = new ConcurrentLinkedQueue<>();
	private final Language real;

	private ParoleMancanti(Language real) {
		this.real = real;
	}

	/** Stands before the language of the game, again after each time it has been changed; gives what has been missed since the last time. */
	static List<String> guarda() {
		if (!(Language.getInstance() instanceof ParoleMancanti)) {
			Language.inject(new ParoleMancanti(Language.getInstance()));
		}
		List<String> out = new java.util.ArrayList<>();
		for (String one = NEW.poll(); one != null; one = NEW.poll()) {
			out.add(one);
		}
		return out;
	}

	@Override
	public String getOrDefault(String key, String otherwise) {
		if (key.startsWith("trapani_mafia.") && key.equals(otherwise) && !real.has(key) && SEEN.add(key)) {
			NEW.add(key);
		}
		return real.getOrDefault(key, otherwise);
	}

	@Override
	public boolean has(String key) {
		return real.has(key);
	}

	@Override
	public boolean isDefaultRightToLeft() {
		return real.isDefaultRightToLeft();
	}

	@Override
	public FormattedCharSequence getVisualOrder(FormattedText text) {
		return real.getVisualOrder(text);
	}
}
