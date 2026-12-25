package it.trapanimafia.vehicles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The car radio (phase 16 [NC3-127]): what is on is written and read again, and every piece lasts as long as its file. */
class RadioTest {
	@Test
	void whatIsOn() {
		Radio.Stato s = new Radio.Stato(Radio.Stazione.FICODINDIA, "trapani_mafia:musica_marina", 123_456_789L);
		assertEquals(s, Radio.Stato.leggi(s.scrivi()));
		assertEquals(Radio.Stazione.SPENTA, Radio.Stato.leggi("").stazione());
		assertEquals(Radio.Stazione.SPENTA, Radio.Stato.leggi("NESSUNA|x|3").stazione(), "what is not known is off");
	}

	@Test
	void thePiecesLastAsTheySay() throws Exception {
		for (Radio.Brano b : Radio.Brano.values()) {
			Path file = null;
			for (String feature : new String[] {"events", "personaggi", "provincia", "vehicles"}) {
				Path sounds = Path.of("src/features/" + feature + "/client/resources/assets/trapani_mafia");
				for (String list : new String[] {"sounds.json"}) {
					Path json = sounds.resolve(list);
					JsonObject all = Files.exists(json) ? JsonParser.parseString(Files.readString(json)).getAsJsonObject() : new JsonObject();
					if (all.has(b.suono)) {
						var first = all.getAsJsonObject(b.suono).getAsJsonArray("sounds").get(0);
						String name = first.isJsonObject() ? first.getAsJsonObject().get("name").getAsString() : first.getAsString();
						for (String where : new String[] {"events", "personaggi", "provincia", "vehicles", "core"}) {
							Path ogg = Path.of("src/features/" + where + "/client/resources/assets/trapani_mafia/sounds/" + name.substring(name.indexOf(':') + 1) + ".ogg");
							file = Files.exists(ogg) ? ogg : file;
						}
					}
				}
			}
			assertTrue(file != null, "no file for " + b.suono);
			byte[] bytes = Files.readAllBytes(file);
			String text = new String(bytes, StandardCharsets.ISO_8859_1);
			ByteBuffer in = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
			int rate = in.getInt(text.indexOf("\u0001vorbis") + 12);
			long samples = in.getLong(text.lastIndexOf("OggS") + 6);
			double ticks = samples * 20.0 / rate;
			assertTrue(b.dura >= ticks - 3 && b.dura <= ticks + 40, b + " lasts " + ticks + " ticks and not " + b.dura);
		}
	}
}
