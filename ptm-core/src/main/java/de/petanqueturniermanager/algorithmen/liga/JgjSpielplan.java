package de.petanqueturniermanager.algorithmen.liga;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import de.petanqueturniermanager.model.LigaSpielPlan;
import de.petanqueturniermanager.model.Team;
import de.petanqueturniermanager.model.TeamMeldungen;
import de.petanqueturniermanager.model.TeamPaarung;

/**
 * Spielplan Jeder gegen Jeden: die Teams in Gruppen wie im {@code JGJGruppenAufteiler} der Extension (blockweise
 * nach Nummer, mit Setzpositionen gleiche in verschiedene Gruppen), je Gruppe {@link LigaSpielPlan} mit
 * gemischter Rundenreihenfolge, die Rückrunde mit getauschten Seiten in derselben Reihenfolge. Runde n des Turniers
 * enthält Runde n jeder Gruppe. Auch die Liga plant so, immer mit Rückrunde und ohne Gruppen.
 */
public final class JgjSpielplan {

	/** Eine Gruppe mit ihren Teamnummern; ohne Gruppen heißt die einzige Gruppe leer. */
	public record Gruppe(String name, List<Integer> teams) {

		public Gruppe {
			teams = List.copyOf(teams);
		}
	}

	/** Eine Paarung des Plans; ohne Team B ein Freispiel. */
	public record PlanPaarung(String gruppe, int teamA, Integer teamB) {
	}

	private static final int BUCHSTABEN = 26;

	private JgjSpielplan() {
		// Hilfsklasse
	}

	/**
	 * Gruppen erst, wenn die Gruppengröße gesetzt ist und es mehr Teams gibt. Ohne Setzpositionen blockweise in
	 * der Reihenfolge von {@code teams}: die ersten {@code gruppengroesse} in A, die nächsten in B, ….
	 * <p>
	 * Mit Setzpositionen: so viele Gruppen wie blockweise, die Setzgruppen
	 * aufsteigend nach Setzposition, jedes Team in die kleinste Gruppe ohne seine Setzposition (bei gleicher Größe die
	 * erste); reichen die Gruppen nicht, in die kleinste. Danach die Teams ohne Setzposition je in die kleinste Gruppe.
	 * Die Gruppen werden dadurch gleich groß, statt dass die letzte kleiner ist.
	 *
	 * @param teams die Teams mit Nummer und Setzposition, nach Nummer
	 */
	public static List<Gruppe> gruppen(List<Team> teams, int gruppengroesse) {
		if (gruppengroesse <= 0 || teams.size() <= gruppengroesse) {
			return List.of(new Gruppe("", nummern(teams)));
		}
		var aufgeteilt = teams.stream().anyMatch(team -> team.getSetzPos() > 0) ? mitSetzpositionen(teams, gruppengroesse)
				: blockweise(teams, gruppengroesse);
		var gruppen = new ArrayList<Gruppe>(aufgeteilt.size());
		for (var teamsDerGruppe : aufgeteilt) {
			gruppen.add(new Gruppe(name(gruppen.size()), nummern(teamsDerGruppe)));
		}
		return gruppen;
	}

	private static List<List<Team>> blockweise(List<Team> teams, int gruppengroesse) {
		var gruppen = new ArrayList<List<Team>>();
		for (int start = 0; start < teams.size(); start += gruppengroesse) {
			gruppen.add(teams.subList(start, Math.min(start + gruppengroesse, teams.size())));
		}
		return gruppen;
	}

	private static List<List<Team>> mitSetzpositionen(List<Team> teams, int gruppengroesse) {
		int anzahl = (teams.size() + gruppengroesse - 1) / gruppengroesse;
		var gruppen = new ArrayList<List<Team>>(anzahl);
		for (int i = 0; i < anzahl; i++) {
			gruppen.add(new ArrayList<>());
		}
		var setzgruppen = teams.stream().filter(team -> team.getSetzPos() > 0)
				.collect(Collectors.groupingBy(Team::getSetzPos, TreeMap::new, Collectors.toList()));
		for (var setzgruppe : setzgruppen.values()) {
			var belegt = new HashSet<Integer>();
			for (var team : setzgruppe) {
				int index = kleinsteGruppe(gruppen, belegt);
				gruppen.get(index).add(team);
				belegt.add(index);
			}
		}
		teams.stream().filter(team -> team.getSetzPos() <= 0)
				.forEach(team -> gruppen.get(kleinsteGruppe(gruppen, Set.of())).add(team));
		return gruppen;
	}

	/** Die kleinste Gruppe außer {@code belegt}, bei gleicher Größe die erste; sind alle belegt, die kleinste. */
	private static int kleinsteGruppe(List<List<Team>> gruppen, Set<Integer> belegt) {
		var frei = IntStream.range(0, gruppen.size()).filter(index -> !belegt.contains(index)).boxed().toList();
		var kandidaten = frei.isEmpty() ? IntStream.range(0, gruppen.size()).boxed().toList() : frei;
		return kandidaten.stream().min(Comparator.comparingInt((Integer index) -> gruppen.get(index).size()))
				.orElseThrow();
	}

	private static List<Integer> nummern(List<Team> teams) {
		return teams.stream().map(Team::getNr).toList();
	}

	/** A, B, …, Z; danach durchnummeriert, damit jede Gruppe einen eigenen Namen hat. */
	static String name(int index) {
		return index < BUCHSTABEN ? String.valueOf((char) ('A' + index)) : String.valueOf(index + 1);
	}

	/** Runden einer Gruppe: so viele wie Teams bei ungerader Zahl (mit Freispiel), sonst eins weniger. */
	public static int rundenDerGruppe(int teams, boolean rueckrunde) {
		if (teams < 2) {
			return 0;
		}
		int hinrunde = teams % 2 != 0 ? teams : teams - 1;
		return rueckrunde ? 2 * hinrunde : hinrunde;
	}

	/** Runden des Turniers: so viele wie die größte Gruppe braucht. */
	public static int anzahlRunden(List<Gruppe> gruppen, boolean rueckrunde) {
		return gruppen.stream().mapToInt(gruppe -> rundenDerGruppe(gruppe.teams().size(), rueckrunde)).max()
				.orElse(0);
	}

	/** Alle Runden des Plans; die Reihenfolge der Runden ist je Gruppe gemischt. */
	public static List<List<PlanPaarung>> runden(List<Gruppe> gruppen, boolean rueckrunde) {
		var runden = new ArrayList<List<PlanPaarung>>();
		for (var gruppe : gruppen) {
			if (gruppe.teams().size() < 2) {
				continue;
			}
			var meldungen = new TeamMeldungen();
			gruppe.teams().forEach(nr -> meldungen.addTeamWennNichtVorhanden(Team.from(nr)));
			var plan = new LigaSpielPlan(meldungen).schufflePlan();
			var alle = new ArrayList<>(plan.getSpielPlanClone());
			if (rueckrunde) {
				alle.addAll(plan.flipTeams().getSpielPlanClone());
			}
			for (int index = 0; index < alle.size(); index++) {
				if (runden.size() <= index) {
					runden.add(new ArrayList<>());
				}
				for (TeamPaarung paarung : alle.get(index)) {
					runden.get(index).add(new PlanPaarung(gruppe.name(), paarung.getA().getNr(),
							paarung.getOptionalB().map(Team::getNr).orElse(null)));
				}
			}
		}
		return runden;
	}
}
