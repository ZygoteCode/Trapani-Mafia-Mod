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

	/** What everybody has to do now is worked out for the whole town in a couple of seconds of work, spread over some ticks: one wakes up in a town that is up already (phase 33). */
	@Test
	void theDayOfTheWholeTownIsPlannedInAMoment() throws Exception {
		List<String> out = avvia("programmi");
		List<String> said = out.stream().filter(l -> l.startsWith("PROGRAMMI")).toList();
		said.forEach(System.out::println);
		if (!out.getLast().equals("USCITA 0")) {
			out.stream().skip(Math.max(0, out.size() - 40)).forEach(System.out::println);
		}
		assertEquals("USCITA 0", out.getLast());
		assertEquals(4, said.size());
		for (String l : said) {
			int ms = Integer.parseInt(l.replaceAll("^.* in ([0-9]+) ms .*$", "$1"));
			org.junit.jupiter.api.Assertions.assertTrue(ms < 3000, l);
		}
	}

	@Test
	void theWholeModStarts() throws Exception {
		List<String> out = avvia("client");
		out.stream().filter(l -> l.contains("AVVIO") || l.contains("ERRORE") || l.contains("USCITA")).forEach(System.out::println);
		if (!out.getLast().equals("USCITA 0")) {
			for (int k = 0; k < out.size(); k++) { // what the game says of a file it cannot read
				if (out.get(k).contains("Errors in") || out.get(k).contains("Couldn't") || out.get(k).contains("Failed to")) {
					out.subList(k, Math.min(out.size(), k + 40)).forEach(l -> System.out.println("DICE " + (l.length() > 1500 ? l.substring(0, 1500) : l)));
				}
			}
			out.stream().skip(Math.max(0, out.size() - 70)).forEach(l -> System.out.println("FINE " + (l.length() > 1500 ? l.substring(0, 1500) : l)));
		}
		assertEquals("USCITA 0", out.getLast());
		List<String> said = out.stream().filter(l -> (l.contains("/ERROR]") || l.contains("/WARN]")) && l.contains("trapani_mafia") && !l.contains("No data fixer registered")).distinct().toList();
		said.stream().limit(60).forEach(l -> System.out.println("AVVISO " + (l.length() > 500 ? l.substring(0, 500) : l)));
		assertEquals(List.of(), said, "what the game complains of while it reads the files of the mod");
	}
}
