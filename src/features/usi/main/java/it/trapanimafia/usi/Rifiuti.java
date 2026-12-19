package it.trapanimafia.usi;

import java.util.List;

/**
 * Which bin a thing goes in, by the colours the town collects ({@link it.trapanimafia.world.live.Mastelli}): brown for what rots, blue for paper, green for glass, yellow for plastic and tins, grey for
 * the rest. Pure, by the name of the thing.
 */
final class Rifiuti {
	private static final List<String> PAPER = List.of("paper", "book", "map", "giornale", "pizzino", "opuscolo", "painting", "carte_", "fascicolo", "pacco"), GLASS = List.of("glass", "bottle", "potion", "bicchiere"),
			TIN = List.of("iron", "gold", "copper", "bucket", "chain", "nugget", "ingot", "minecart", "lantern", "slime", "netherite", "pallone", "trolley"),
			ORGANIC = List.of("seeds", "leaves", "sapling", "bone", "egg", "poppy", "tulip", "rose", "flower", "wheat", "sugar", "kelp", "grass", "stick", "bowl", "semola", "busiate", "basilico", "caffe_macinato", "cuscusu", "aglio",
					"coffa", "dandelion", "orchid", "mushroom", "feather", "string");

	private Rifiuti() {
	}

	/** @param food whether it can be eaten */
	static String bin(String id, boolean food) {
		String name = id.substring(id.indexOf(':') + 1);
		return has(name, GLASS) ? "verde" : food ? "marrone" : has(name, PAPER) ? "azzurro" : has(name, ORGANIC) ? "marrone" : has(name, TIN) ? "giallo" : "grigio";
	}

	private static boolean has(String name, List<String> words) {
		return words.stream().anyMatch(name::contains);
	}

	/** The colour of a bin, or null for the basket of the street, where everything goes. */
	static String colour(String piece) {
		return piece.startsWith("cassonetto_") || piece.startsWith("mastello_") ? piece.substring(piece.indexOf('_') + 1) : null;
	}
}
