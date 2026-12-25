package it.trapanimafia.arredi;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The mod starts: all its parts, one after the other, in a process of their own ({@link Avvio}). On 25 December 2026 it did not, and no test knew: a postcard was registered twice. */
class AvvioTest {
	static List<String> avvia(String... args) throws Exception {
		Path file = Files.createTempFile("avvio", ".txt");
		Files.writeString(file, "-cp\n\"" + System.getProperty("java.class.path").replace("\\", "\\\\") + "\"\n");
		List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xmx3g", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "@" + file, Avvio.class.getName()));
		command.addAll(List.of(args));
		Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
		List<String> out = new ArrayList<>();
		try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
			for (String line = r.readLine(); line != null; line = r.readLine()) {
				out.add(line);
				if (line.contains("CISTA")) { // a long one: as it goes
					System.out.println(line);
				}
			}
		}
		out.add("USCITA " + p.waitFor());
		Files.deleteIfExists(file);
		return out;
	}

	/** Only when asked ({@code TRAPANI_CISTA=1}, some minutes): all that is put up in the streets, on the ground as it is built. */
	@Test
	void everythingFindsItsRoom() throws Exception {
		if (System.getenv("TRAPANI_CISTA") == null) {
			return;
		}
		List<String> out = avvia("cose");
		out.stream().filter(l -> l.contains("ERRORE") || l.contains("USCITA")).forEach(System.out::println);
		assertEquals("USCITA 0", out.getLast());
		assertEquals(List.of(), out.stream().filter(l -> l.contains("CISTA MAI ")).toList(), "what would never be seen in the game");
	}

	@Test
	void theWholeModStarts() throws Exception {
		List<String> out = avvia("client");
		out.stream().filter(l -> l.contains("AVVIO") || l.contains("ERRORE") || l.contains("USCITA")).forEach(System.out::println);
		if (out.stream().noneMatch(l -> l.contains("AVVIO"))) {
			out.stream().skip(Math.max(0, out.size() - 30)).forEach(l -> System.out.println("  " + l));
		}
		assertEquals("USCITA 0", out.getLast());
	}
}
