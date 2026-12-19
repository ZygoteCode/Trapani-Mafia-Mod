package it.trapanimafia.viaggi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.civic.CivicData;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.investigation.InvestigationData;
import it.trapanimafia.justice.JusticeData;
import it.trapanimafia.missions.Mission;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Migrations between versions (phase 18): the worlds saved with an older version must load in the new one. The guard: the fields every saved player
 * carries are only those of the first versions; whatever was added since is optional, with a default. Who adds a required field to these records breaks
 * the saves and this test.
 */
class MigrazioniTest {
	/** The fields whose absence a codec does not forgive. */
	static <T> Set<String> required(Codec<T> codec, T sample) {
		JsonElement encoded = codec.encodeStart(JsonOps.INSTANCE, sample).getOrThrow();
		JsonObject full = encoded.getAsJsonObject();
		Set<String> out = new TreeSet<>();
		for (String k : full.keySet()) {
			JsonObject without = full.deepCopy();
			without.remove(k);
			if (codec.parse(JsonOps.INSTANCE, without).isError()) {
				out.add(k);
			}
		}
		return out;
	}

	@Test
	void oldSavesStillLoad() {
		Map<String, Set<String>> found = new java.util.LinkedHashMap<>();
		found.put("profile", required(Profile.CODEC, Profile.NONE));
		found.put("wallet", required(Wallet.CODEC, new Wallet(0, 0, List.of(), List.of(), 1, true)));
		found.put("justice", required(JusticeData.CODEC, new JusticeData(List.of(), 1, 0, "", 0, 0)));
		found.put("missions", required(Mission.Log.CODEC, Mission.Log.EMPTY));
		found.put("investigation", required(InvestigationData.CODEC, new InvestigationData(Optional.empty(), 0, 0, 1, -1, InvestigationData.NEVER)));
		found.put("civic", required(CivicData.CODEC, new CivicData(List.of(), 1)));
		System.out.println("campi obbligatori: " + found);
		Map<String, Set<String>> expected = new java.util.LinkedHashMap<>();
		// the fields of the first versions (v0.1-v0.2), there in every save
		expected.put("profile", new TreeSet<>(Set.of("chosen")));
		expected.put("wallet", new TreeSet<>(Set.of("bank", "cash")));
		expected.put("justice", new TreeSet<>());
		expected.put("missions", new TreeSet<>());
		expected.put("investigation", new TreeSet<>());
		expected.put("civic", new TreeSet<>());
		assertEquals(expected.toString(), found.toString(), "a field that old saves do not have became required");
	}
}
