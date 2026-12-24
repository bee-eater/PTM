package de.petanqueturniermanager.algorithmen.formulex;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.petanqueturniermanager.algorithmen.common.GewerteteRunde;
import de.petanqueturniermanager.algorithmen.formulex.FormuleXTeamErgebnis.SpielErgebnisGegen;

/**
 * Summiert aus den gewerteten Runden eines Turniers in Formule X je Team Siege, Wertung und Punkte. Rechnet wie
 * {@code FormuleXAbstractSpielrundeSheet.gespieltenRundenEinlesen} und {@code FormuleXRanglisteSheet.leseAlleRunden}
 * der Extension, aber ohne Tabellenblatt:
 * <ul>
 * <li>Sieg: Siegaufschlag + eigene Punkte + Differenz, Niederlage: eigene Punkte. Der Siegaufschlag hängt an der
 * Rundenzahl und gilt rückwirkend für alle Siege.</li>
 * <li>Freilos: ein Sieg mit Siegaufschlag + Plus + (Plus − Minus); seine Punkte zählen nicht als Spielpunkte.</li>
 * <li>Ein Gegner zählt ab der Paarung (keine Wiederholung), Punkte und Wertung erst mit Ergebnis.</li>
 * <li>Zu übergeben sind alle Teams, auch ausgestiegene: Ihre Spiele zählen für die Gegner weiter.</li>
 * </ul>
 */
public final class FormuleXWertung {

	private final Map<Integer, Summen> summen;
	private final Set<Integer> teamsMitPartie;
	private final boolean gespielt;

	private FormuleXWertung(Map<Integer, Summen> summen, Set<Integer> teamsMitPartie, boolean gespielt) {
		this.summen = summen;
		this.teamsMitPartie = teamsMitPartie;
		this.gespielt = gespielt;
	}

	/**
	 * @param runden     gewertete Runden, aufsteigend nach Nummer
	 * @param teams      Nummern aller Teams; jede Partie darf nur diese Teams enthalten
	 * @param freilos    Punkte eines Freiloses wie eingestellt
	 * @param rundenZahl die Rundenzahl, nach der sich der Siegaufschlag richtet
	 */
	public static FormuleXWertung berechne(List<GewerteteRunde> runden, Collection<Integer> teams,
			FreilosPunkte freilos, int rundenZahl) {
		var formuleX = new FormuleX();
		int siegaufschlag = formuleX.getSiegaufschlag(rundenZahl);
		int freilosWertung = formuleX.getFreilosWertung(rundenZahl, freilos);
		var summen = new HashMap<Integer, Summen>();
		teams.forEach(nr -> summen.put(nr, new Summen()));
		var teamsMitPartie = new HashSet<Integer>();
		boolean gespielt = false;

		for (var runde : runden) {
			for (var partie : runde.partien()) {
				int nrA = partie.teamA();
				if (partie.istFreilos()) {
					teamsMitPartie.add(nrA);
					summen.get(nrA).freilos(runde.nr(), freilosWertung);
					continue;
				}
				int nrB = partie.teamB();
				teamsMitPartie.add(nrA);
				teamsMitPartie.add(nrB);
				var a = summen.get(nrA);
				var b = summen.get(nrB);
				a.gegner.add(nrB);
				b.gegner.add(nrA);
				if (partie.hatErgebnis()) {
					gespielt = true;
					a.spiel(nrB, partie.punkteA(), partie.punkteB(), siegaufschlag);
					b.spiel(nrA, partie.punkteB(), partie.punkteA(), siegaufschlag);
				}
			}
		}
		return new FormuleXWertung(summen, teamsMitPartie, gespielt);
	}

	/** Die Ergebnisse aller Teams, sortiert nach Siegen, Wertung, Differenz, Pluspunkten und Direktvergleich. */
	public List<FormuleXTeamErgebnis> sortiert() {
		return new FormuleXRanglisteRechner().sortiere(summen.entrySet().stream()
				.sorted(Map.Entry.comparingByKey()).map(eintrag -> eintrag.getValue().ergebnis(eintrag.getKey()))
				.toList());
	}

	/**
	 * Die Teams {@code nummern} in der Reihenfolge der Rangliste, mit ihren Gegnern und Freilosen: die Vorlage für
	 * {@link FormuleX#weitereRunde(List)}.
	 */
	public List<FormuleXErgebnis> fuerAuslosung(Set<Integer> nummern) {
		return sortiert().stream().filter(ergebnis -> nummern.contains(ergebnis.teamNr())).map(ergebnis -> {
			var team = summen.get(ergebnis.teamNr());
			return new FormuleXErgebnis(ergebnis.teamNr(), team.plus, team.minus, List.copyOf(team.gegner),
					!team.freilosRunden.isEmpty());
		}).toList();
	}

	/** Runden, in denen das Team ein Freilos hatte. */
	public List<Integer> freilosRunden(int nr) {
		return List.copyOf(summen.get(nr).freilosRunden);
	}

	/** Teams mit einer Partie oder einem Freilos in einer gewerteten Runde. */
	public Set<Integer> teamsMitPartie() {
		return Set.copyOf(teamsMitPartie);
	}

	/** Ob es schon ein Ergebnis gibt. */
	public boolean gespielt() {
		return gespielt;
	}

	/** Die laufenden Summen eines Teams. */
	private static final class Summen {

		private int siege;
		private int wertung;
		private int plus;
		private int minus;
		private final List<Integer> gegner = new ArrayList<>();
		private final List<Integer> freilosRunden = new ArrayList<>();
		private final List<SpielErgebnisGegen> spiele = new ArrayList<>();

		void freilos(int runde, int freilosWertung) {
			siege++;
			wertung += freilosWertung;
			freilosRunden.add(runde);
		}

		void spiel(int gegnerNr, int eigene, int kassiert, int siegaufschlag) {
			plus += eigene;
			minus += kassiert;
			spiele.add(new SpielErgebnisGegen(gegnerNr, eigene, kassiert));
			if (eigene > kassiert) {
				siege++;
				wertung += siegaufschlag + eigene + (eigene - kassiert);
			} else {
				wertung += eigene;
			}
		}

		FormuleXTeamErgebnis ergebnis(int nr) {
			return new FormuleXTeamErgebnis(nr, siege, wertung, plus - minus, plus, spiele);
		}
	}
}
