package it.trapanimafia.world.guide;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.guide.Scene.Luogo;
import it.trapanimafia.world.guide.Scene.Quiz;
import it.trapanimafia.world.guide.Scene.Swap;
import it.trapanimafia.world.guide.Scene.Text;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The scenes of place (NC-18): whole in three languages, every answer with its source, somewhere to stand at each place. */
class SceneTest {
	/** What we never ask about: faith, the victims, the trials. */
	private static final List<String> NEVER = List.of("mafia", "vittim", "strage", "omicid", "process", "madonna è", "santo è", "cosa nostra");

	private static void whole(Text t, String where) {
		for (String s : new String[] {t.scn(), t.it(), t.en()}) {
			assertTrue(s != null && s.length() > 1 && s.length() < 190, where + ": " + s);
		}
		for (String word : NEVER) {
			assertTrue(!t.it().toLowerCase(java.util.Locale.ROOT).contains(word), where + " speaks of what it must not: " + t.it());
		}
	}

	@Test
	void theQuestions() {
		assertEquals(6, Scene.all().size(), "six places");
		Set<String> asked = new HashSet<>();
		int quizzes = 0, swaps = 0;
		for (Luogo l : Scene.all()) {
			assertNotNull(Atlante.get(l.meta()), l.id() + " is in the atlas");
			assertTrue(l.from() < l.to() && !l.jobs().isEmpty());
			assertTrue(l.quizzes().size() >= 5 && !l.swaps().isEmpty(), l.id());
			Set<Integer> rights = new HashSet<>();
			for (Quiz q : l.quizzes()) {
				quizzes++;
				String where = l.id() + ", " + q.question().it();
				whole(q.question(), where);
				whole(q.why(), where);
				assertTrue(asked.add(q.question().it()), "asked twice: " + where);
				assertEquals(3, q.answers().size(), where);
				Set<String> answers = new HashSet<>();
				for (Text a : q.answers()) {
					whole(a, where);
					answers.add(a.it());
				}
				assertEquals(3, answers.size(), where);
				assertTrue(q.right() >= 0 && q.right() < 3, where);
				rights.add(q.right());
				assertTrue(q.url().startsWith("https://") && q.source().length() > 5, where);
			}
			assertTrue(rights.size() > 1, l.id() + ": the right answer is not always in the same place");
			for (Swap s : l.swaps()) {
				swaps++;
				whole(s.text(), l.id());
				assertTrue(s.many() > 0 && s.back() > 0);
			}
		}
		System.out.println(quizzes + " questions, " + swaps + " swaps");
	}

	@Test
	void whereOneStands() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city);
		for (Luogo l : Scene.all()) {
			int[] spot = Scene.spot(city.data(), city.index(), l);
			assertNotNull(spot, l.id());
			Atlante.Meta meta = Atlante.get(l.meta());
			double far = Math.hypot(spot[0] - l.x(), spot[1] - l.z());
			System.out.println(l.id() + " at " + spot[0] + "," + spot[1] + ", " + Math.round(far) + " m from its point " + l.x() + "," + l.z() + " (" + meta.name("it_it") + "), level " + CityTerrain.streetY(spot[0], spot[1]));
			assertTrue(far <= 45 && !CityTerrain.built(city.data(), city.index(), spot[0], spot[1]), l.id());
		}
	}
}
