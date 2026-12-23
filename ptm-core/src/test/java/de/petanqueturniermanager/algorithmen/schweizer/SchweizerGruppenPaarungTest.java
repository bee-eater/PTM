package de.petanqueturniermanager.algorithmen.schweizer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.algorithmen.common.WiederholungsMinimum;
import de.petanqueturniermanager.model.Team;
import de.petanqueturniermanager.model.TeamPaarung;

/**
 * Paarung der Sieggruppen ({@code 03_Schweizer.md} Kapitel 4): erst möglichst wenige Gegnerwiederholungen, dann
 * möglichst wenige Paarungen über Gruppengrenzen; wer hochgespielt hat, wird geschont.
 */
class SchweizerGruppenPaarungTest {

	/** Paarungen, deren Teams sich in den Siegen unterscheiden, zählen mit ihrer quadrierten Differenz. */
	private static final long WIEDERHOLUNG = 1_000_000;

	/**
	 * Vier Teams mit 2 Siegen, 1–2 und 2–4 schon gespielt. Früher nahm Team 1 den nächsten freien Gegner (3), Team 2
	 * musste dann nach unten ausweichen und Team 4 ebenso: zwei Paarungen über die Gruppengrenze. 1–4 und 2–3 bleiben
	 * in der Gruppe.
	 */
	@Test
	void keinePaarungUeberDieGruppengrenzeWennVermeidbar() {
		Map<Integer, Integer> siege = Map.of(1, 2, 2, 2, 3, 2, 4, 2, 5, 1, 6, 1, 7, 1, 8, 1);
		List<Team> teams = teams(8);
		gespielt(teams, 1, 2);
		gespielt(teams, 2, 4);

		List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams, ergebnisse(teams, siege, Map.of()),
				3);

		assertThat(paarungen).extracting(SchweizerGruppenPaarungTest::text).containsExactly("1–4", "2–3", "5–6",
				"7–8");
	}

	/** Ohne Historie spielt der Floater (Team 3) gegen das bestplatzierte Team der tieferen Gruppe. */
	@Test
	void floaterSpieltGegenDasBesteTeamDerTieferenGruppe() {
		List<Team> teams = teams(6);

		List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams,
				ergebnisse(teams, ZWEI_UND_EINS, Map.of()), 4);

		assertThat(paarungen).extracting(SchweizerGruppenPaarungTest::text).containsExactly("1–2", "3–4", "5–6");
	}

	/** Team 4 hat in der letzten Runde hochgespielt: der Floater spielt gegen Team 5. */
	@Test
	void werZuletztHochgespieltHatWirdGeschont() {
		List<Team> teams = teams(6);

		List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams,
				ergebnisse(teams, ZWEI_UND_EINS, Map.of(4, List.of(3))), 4);

		assertThat(paarungen).extracting(SchweizerGruppenPaarungTest::text).containsExactly("1–2", "3–5", "4–6");
	}

	/** Die letzte Runde wiegt schwerer als die vorletzte, die vorletzte schwerer als die Häufigkeit. */
	@Test
	void schonungNachLetzterVorletzterRundeUndHaeufigkeit() {
		// Runde 5: 4 und 6 haben in Runde 4 hochgespielt, 5 nur in Runde 3
		assertThat(gegnerDesFloaters(Map.of(4, List.of(4), 5, List.of(3), 6, List.of(4)))).isEqualTo(5);
		// 4 und 6 in Runde 3, 5 zweimal, aber früher
		assertThat(gegnerDesFloaters(Map.of(4, List.of(3), 5, List.of(1, 2), 6, List.of(3)))).isEqualTo(5);
		// keiner zuletzt: das am seltensten hochgespielte Team
		assertThat(gegnerDesFloaters(Map.of(4, List.of(1, 2), 5, List.of(1), 6, List.of(1, 2)))).isEqualTo(5);
	}

	/** Die Schonung ist nur eine Vorliebe: Kostet sie eine Wiederholung, spielt das geschonte Team doch hoch. */
	@Test
	void schonungErzwingtKeineWiederholung() {
		List<Team> teams = teams(6);
		gespielt(teams, 3, 5);
		gespielt(teams, 3, 6);

		List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams,
				ergebnisse(teams, ZWEI_UND_EINS, Map.of(4, List.of(3))), 4);

		assertThat(paarungen).extracting(SchweizerGruppenPaarungTest::text).containsExactly("1–2", "3–4", "5–6");
	}

	/** Ein einzelnes Team bekommt das Freilos, gepaart wird niemand. */
	@Test
	void einzelnesTeamBekommtNurDasFreilos() {
		List<Team> teams = teams(1);

		List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams,
				ergebnisse(teams, Map.of(1, 1), Map.of()), 2);

		assertThat(paarungen).singleElement().satisfies(paarung -> assertThat(paarung.isFreilos()).isTrue());
	}

	/**
	 * Zufällige Felder mit 6–12 Teams und bis zu 6 gespielten Runden: Die Auslosung erreicht immer das Optimum der
	 * vollständigen Suche, zuerst bei den Wiederholungen, dann beim Abstand der Sieggruppen.
	 */
	@Test
	void erreichtImmerDasOptimumDerVollstaendigenSuche() {
		Random zufall = new Random(38);
		for (int durchlauf = 0; durchlauf < 400; durchlauf++) {
			int anzahl = 6 + 2 * zufall.nextInt(4);
			int runden = 1 + zufall.nextInt(6);
			boolean[][] historie = WiederholungsMinimum.zufaelligeHistorie(anzahl, runden, zufall);
			int[] siegeJeIndex = IntStream.range(0, anzahl).map(i -> zufall.nextInt(runden + 1)).toArray();
			List<Team> teams = new ArrayList<>(teams(anzahl));
			teams.sort(Comparator.comparingInt((Team team) -> siegeJeIndex[team.getNr() - 1]).reversed());
			for (int a = 0; a < anzahl; a++) {
				for (int b = a + 1; b < anzahl; b++) {
					if (historie[a][b]) {
						gespielt(teams(teams, a + 1), teams(teams, b + 1));
					}
				}
			}
			Map<Integer, Integer> siege = new java.util.HashMap<>();
			IntStream.range(0, anzahl).forEach(i -> siege.put(i + 1, siegeJeIndex[i]));

			List<TeamPaarung> paarungen = new SchweizerSystem().weitereRunde(teams,
					ergebnisse(teams, siege, Map.of()), runden + 1);

			long erreicht = paarungen.stream().mapToLong(paarung -> kosten(paarung.getA(), paarung.getB(), siege,
					historie)).sum();
			long[][] kosten = new long[anzahl][anzahl];
			for (int a = 0; a < anzahl; a++) {
				for (int b = 0; b < anzahl; b++) {
					kosten[a][b] = a == b ? 0 : kosten(Team.from(a + 1), Team.from(b + 1), siege, historie);
				}
			}
			assertThat(erreicht).as("Durchlauf %s", durchlauf).isEqualTo(minimumPerSuche(kosten, new boolean[anzahl]));
		}
	}

	/** Teams 1–3 mit 2 Siegen (ungerade Gruppe, Team 3 floatet), Teams 4–6 mit 1 Sieg. */
	private static final Map<Integer, Integer> ZWEI_UND_EINS = Map.of(1, 2, 2, 2, 3, 2, 4, 1, 5, 1, 6, 1);

	private static int gegnerDesFloaters(Map<Integer, List<Integer>> hochgespielt) {
		List<Team> teams = teams(6);
		return new SchweizerSystem().weitereRunde(teams, ergebnisse(teams, ZWEI_UND_EINS, hochgespielt), 5).stream()
				.filter(paarung -> paarung.getA().getNr() == 3).findFirst().orElseThrow().getB().getNr();
	}

	private static long kosten(Team a, Team b, Map<Integer, Integer> siege, boolean[][] historie) {
		long abstand = Math.abs(siege.get(a.getNr()) - siege.get(b.getNr()));
		return (historie[a.getNr() - 1][b.getNr() - 1] ? WIEDERHOLUNG : 0) + abstand * abstand;
	}

	private static long minimumPerSuche(long[][] kosten, boolean[] vergeben) {
		int erstes = IntStream.range(0, vergeben.length).filter(i -> !vergeben[i]).findFirst().orElse(-1);
		if (erstes < 0) {
			return 0;
		}
		vergeben[erstes] = true;
		long minimum = Long.MAX_VALUE;
		for (int gegner = erstes + 1; gegner < vergeben.length; gegner++) {
			if (!vergeben[gegner]) {
				vergeben[gegner] = true;
				minimum = Math.min(minimum, kosten[erstes][gegner] + minimumPerSuche(kosten, vergeben));
				vergeben[gegner] = false;
			}
		}
		vergeben[erstes] = false;
		return minimum;
	}

	private static List<SchweizerTeamErgebnis> ergebnisse(List<Team> teams, Map<Integer, Integer> siege,
			Map<Integer, List<Integer>> hochgespielt) {
		return teams.stream().map(team -> new SchweizerTeamErgebnis(team.getNr(), siege.get(team.getNr()), 0, 0,
				List.copyOf(team.getGegner()), List.of(), 0, List.of(),
				hochgespielt.getOrDefault(team.getNr(), List.of()))).toList();
	}

	private static List<Team> teams(int anzahl) {
		return IntStream.rangeClosed(1, anzahl).mapToObj(Team::from).toList();
	}

	private static Team teams(List<Team> teams, int nr) {
		return teams.stream().filter(team -> team.getNr() == nr).findFirst().orElseThrow();
	}

	private static void gespielt(List<Team> teams, int nrA, int nrB) {
		gespielt(teams(teams, nrA), teams(teams, nrB));
	}

	private static void gespielt(Team a, Team b) {
		a.addGegner(b);
		b.addGegner(a);
	}

	private static String text(TeamPaarung paarung) {
		return paarung.getA().getNr() + "–" + paarung.getB().getNr();
	}
}
