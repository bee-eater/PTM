package de.petanqueturniermanager.algorithmen.liga;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.helper.random.RandomSource;
import de.petanqueturniermanager.model.Team;
import de.petanqueturniermanager.algorithmen.liga.JgjSpielplan.Gruppe;
import de.petanqueturniermanager.algorithmen.liga.JgjSpielplan.PlanPaarung;

class JgjSpielplanTest {

	@BeforeEach
	void festerZufall() {
		RandomSource.setSeed(42L);
	}

	@AfterEach
	void zufallZurueck() {
		RandomSource.reset();
	}

	@Test
	void gruppen_blockweiseNachNummer_wiePtm() {
		var teams = teams(10);

		assertThat(JgjSpielplan.gruppen(teams, 0)).containsExactly(new Gruppe("", nummern(10)));
		assertThat(JgjSpielplan.gruppen(teams, 10)).containsExactly(new Gruppe("", nummern(10)));
		assertThat(JgjSpielplan.gruppen(teams, 4)).containsExactly(new Gruppe("A", List.of(1, 2, 3, 4)),
				new Gruppe("B", List.of(5, 6, 7, 8)), new Gruppe("C", List.of(9, 10)));
	}

	/** Gleiche Setzposition in verschiedene Gruppen, die übrigen auffüllen. */
	@Test
	void gruppen_mitSetzpositionen_gleicheInVerschiedeneGruppen_gleichGross() {
		var teams = teams(10);
		setze(teams, 1, 1, 2, 3);
		setze(teams, 2, 4, 5);

		assertThat(JgjSpielplan.gruppen(teams, 4)).containsExactly(new Gruppe("A", List.of(1, 4, 7, 10)),
				new Gruppe("B", List.of(2, 5, 8)), new Gruppe("C", List.of(3, 6, 9)));
	}

	@Test
	void gruppen_zuVieleGleicheSetzpositionen_ueberzaehligeInDieKleinsteGruppe() {
		var teams = teams(6);
		setze(teams, 1, 1, 2, 3);

		assertThat(JgjSpielplan.gruppen(teams, 3)).containsExactly(new Gruppe("A", List.of(1, 3, 5)),
				new Gruppe("B", List.of(2, 4, 6)));
	}

	@Test
	void gruppenNamen_nachZ_durchnummeriert() {
		assertThat(JgjSpielplan.name(0)).isEqualTo("A");
		assertThat(JgjSpielplan.name(25)).isEqualTo("Z");
		assertThat(JgjSpielplan.name(26)).isEqualTo("27");
	}

	@Test
	void anzahlRunden_ungeradeMitFreispiel_rueckrundeDoppelt() {
		assertThat(JgjSpielplan.rundenDerGruppe(6, false)).isEqualTo(5);
		assertThat(JgjSpielplan.rundenDerGruppe(5, false)).isEqualTo(5);
		assertThat(JgjSpielplan.rundenDerGruppe(4, true)).isEqualTo(6);
		assertThat(JgjSpielplan.rundenDerGruppe(1, false)).isZero();
		assertThat(JgjSpielplan.anzahlRunden(JgjSpielplan.gruppen(teams(17), 6), false)).isEqualTo(5);
	}

	@Test
	void runden_jederSpieltEinmalGegenJeden_ungeradeMitEinemFreispielJeRunde() {
		var runden = JgjSpielplan.runden(JgjSpielplan.gruppen(teams(5), 0), false);

		assertThat(runden).hasSize(5).allSatisfy(runde -> {
			assertThat(runde).hasSize(3);
			assertThat(runde.stream().filter(paarung -> paarung.teamB() == null)).hasSize(1);
			assertThat(teamsDerRunde(runde)).containsExactlyInAnyOrderElementsOf(nummern(5));
		});
		assertThat(paare(runden)).hasSize(10);
		var freispiele = runden.stream().flatMap(List::stream).filter(paarung -> paarung.teamB() == null)
				.map(PlanPaarung::teamA).toList();
		assertThat(freispiele).containsExactlyInAnyOrderElementsOf(nummern(5));
	}

	@Test
	void rueckrunde_wiederholtDieHinrundeMitGetauschtenSeiten() {
		var runden = JgjSpielplan.runden(JgjSpielplan.gruppen(teams(4), 0), true);

		assertThat(runden).hasSize(6);
		for (int index = 0; index < 3; index++) {
			var hin = runden.get(index);
			var rueck = runden.get(index + 3);
			for (int paarung = 0; paarung < hin.size(); paarung++) {
				assertThat(rueck.get(paarung).teamA()).isEqualTo(hin.get(paarung).teamB());
				assertThat(rueck.get(paarung).teamB()).isEqualTo(hin.get(paarung).teamA());
			}
		}
	}

	@Test
	void gruppen_spielenNurUntereinander_rundeEnthaeltJedeGruppe() {
		var runden = JgjSpielplan.runden(JgjSpielplan.gruppen(teams(8), 4), false);

		assertThat(runden).hasSize(3).allSatisfy(runde -> {
			assertThat(runde).extracting(PlanPaarung::gruppe).containsExactly("A", "A", "B", "B");
			assertThat(runde).allSatisfy(paarung -> assertThat((paarung.teamA() - 1) / 4)
					.isEqualTo((paarung.teamB() - 1) / 4));
		});
		assertThat(paare(runden)).hasSize(12);
	}

	private static List<Integer> nummern(int anzahl) {
		return IntStream.rangeClosed(1, anzahl).boxed().toList();
	}

	/** Teams 1 bis {@code anzahl} ohne Setzposition, nach Nummer. */
	private static List<Team> teams(int anzahl) {
		return nummern(anzahl).stream().map(Team::from).toList();
	}

	private static void setze(List<Team> teams, int setzposition, int... nummern) {
		for (int nr : nummern) {
			teams.get(nr - 1).setSetzPos(setzposition);
		}
	}

	private static List<Integer> teamsDerRunde(List<PlanPaarung> runde) {
		var teams = new ArrayList<Integer>();
		runde.forEach(paarung -> {
			teams.add(paarung.teamA());
			if (paarung.teamB() != null) {
				teams.add(paarung.teamB());
			}
		});
		return teams;
	}

	private static Set<Set<Integer>> paare(List<List<PlanPaarung>> runden) {
		var paare = new HashSet<Set<Integer>>();
		runden.stream().flatMap(List::stream).filter(paarung -> paarung.teamB() != null)
				.forEach(paarung -> assertThat(paare.add(Set.of(paarung.teamA(), paarung.teamB()))).isTrue());
		return paare;
	}
}
