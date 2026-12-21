package it.trapanimafia.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

/**
 * The names of real mafia bosses that nobody may use in the mod (docs/studi/MAFIA_E_ANTIMAFIA.md, 5.2 and 5.6: "nomi di boss reali, anche nei nomi scelti dai
 * giocatori"): in the chat of a server and in the messages of the phone. The mod does not carry the names: only their SHA-256, of the name in small letters without
 * accents, so that it never shows them; the full names, not the surnames alone, which many honest people have.
 */
public final class NomiBloccati {
	private static final Set<String> HASHES = new HashSet<>(Set.of(
			"03534b35811d10bac9cba6c502e9e3a257c6fd903a8c5eaef3a6b450ad161b36",
			"085a5774e586da1cf874c2a83ff1454653e7345a21d783820d56856d4303b624",
			"0919800e2a013130b575b2aa2160b67f91b6a3783be8fd49efff62eed3d1c965",
			"0cceeccfb11c5326a610d3799d5429bbcf5161e7d808edaee98f3d629dc7bdb5",
			"0e6191df76fe820004e1577d37dd9228717586ac6049b769a1011d61617d79b6",
			"1175f0b7e2e0f246124ab6271f5485958fa1582db777e16ce412863dc351a4b2",
			"14612edfa55ed33f2f68b56d0889c88e2a674e45832031c9f0634426937e6e55",
			"223c1f5feade9ac7beb30299f2c24dfe584ae99872f46d1e6890afc1985ab95e",
			"244bec1cf3839d44f0c0907b92056e71e8647c07f043dca81938421f3034d336",
			"2670f9d349eacbe5d1b9a356d856a001291a3b11b59a496bcd72a74bb4c867be",
			"3879d8378a442586622a22035c2dec2d1f883725d3de76008191d46424716b4a",
			"41155364c5f947ac4b2bea82c0e0f66141f438b55f14409c8ad7d211970aacee",
			"44eedc920e00f51aa1fbd8833e0d170ae8f30fa65bd3591442e54b4b9d75ee46",
			"4635e0efa46fa559a0b1ed2c96f680a42d8b40e15678d83e6c7431ea641cbbd3",
			"57bbc4967fcc5bf182781f474bdeecd27eb040d576ee507fdd2487fbc70d9eae",
			"6622c071f35b3c062b13273b757b365c1185446b55a78681a31e66aea873d661",
			"7465ed6e8d4e8cc3dc4cacb1fee1caeed637822e3b040a27a7b7a37fe25919df",
			"7894f459d427a703ab2051785cdd02ed9a2383ea7e21fd1f487568e2dd44eeb3",
			"8ea9fbd69a7157ed37c20bd215d12c5c72c1fddb4e77ebfc9d538ac3c118f0fa",
			"9b02cfe488cb6e4573d56fd623276648cf86799eda58b6f99a61c0f7d11dfa87",
			"9fa1223bced671570c690bd1ce28450d4db75ce7cc1cc8c197f100ea4976ac7e",
			"a3e0f17728eae2d813c1dc958b37d910d1a9326cd47751bfa606816771728bc9",
			"c135acf408e4f26f66327319c1db2873383d670423cd67a6aae8c41131e6f588",
			"c747bd4953f1d7632d1a1ec405cb2f4c1676aaf56132bdacce9bdc806ba6abcf",
			"c7ad45da5fa1b0a12bae11cd5e3937edc96dd4e7b8fc9a5525641c716154c366",
			"d7455f85cd5648165086c10a8a2399ad5a38fc25711185522f2d4627929cc2ff",
			"d940afab9064ef71e077f3c0663f6ef7ab929ffd92f55e1e68ef1cbcb6eef0cd",
			"e185e27923a5d325700f336dfd442d8e0dbee4d3b5420e3100ebd28f19e28070",
			"e57c6eeb3a762a4934f940cbc1dbdb184bde05db9056aba997a4f95e511e202f",
			"f09bc5e2bd81ec24bf31cd1d400f2a42f248af60648cdf4df0ec5f0e0510a77a"));

	private NomiBloccati() {
	}

	/** The text as the hashes were made: small letters, no accents, words of letters only, one space between them. */
	public static String normalise(String text) {
		String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return plain.replaceAll("[^a-z]+", " ").trim();
	}

	public static String hash(String words) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(words.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Whether a text has one of the names in it, as two, three or four words together. */
	public static boolean contains(String text) {
		String[] words = normalise(text).split(" ");
		for (int from = 0; from < words.length; from++) {
			StringBuilder run = new StringBuilder(words[from]);
			for (int to = from + 1; to < Math.min(words.length, from + 4); to++) {
				run.append(' ').append(words[to]);
				if (HASHES.contains(hash(run.toString()))) {
					return true;
				}
			}
		}
		return false;
	}

	/** For the tests: a name of their own. */
	static void add(String name) {
		HASHES.add(hash(normalise(name)));
	}
}
