package de.petanqueturniermanager.algorithmen.schweizer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.petanqueturniermanager.algorithmen.common.GewerteteRunde;

/**
 * Berechnet aus den gewerteten Runden eines Turniers im Schweizer System je Team Siege, Punkte, Gegner, Freilose,
 * Herunterlosungen und Runden des Hochspielens. Rechnet wie der {@code SchweizerRundenLeser} (Rangliste) und
 * {@code SchweizerAbstractSpielrundeSheet.gespieltenRundenEinlesen} (Auslosung) der Extension, aber ohne
 * Tabellenblatt. Zu übergeben sind alle Teams, auch ausgestiegene, damit bereits gespielte Begegnungen für die Gegner
 * weiter zählen ({@code 03_Schweizer.md} §5.5).
 */
public final class SchweizerRundenRechner {

	/** Wofür gelesen wird; davon hängt ab, ab wann ein Gegner zählt. */
	public enum Zweck {
		/** Ein Gegner zählt ab der Paarung: Er soll nicht noch einmal gelost werden. */
		AUSLOSUNG,
		/** Ein Gegner zählt erst mit Ergebnis: Eine ungespielte Paarung darf die Buchholz-Werte nicht ändern. */
		RANGLISTE
	}

	private static final int SIEGE = 0;
	private static final int PLUS = 1;
	private static final int MINUS = 2;

	private SchweizerRundenRechner() {
		// Hilfsklasse
	}

	/**
	 * @param runden       gewertete Runden, aufsteigend nach Nummer
	 * @param teams        Nummern aller Teams; jede Partie darf nur diese Teams enthalten
	 * @param freilosPlus  eigene Punkte eines Freiloses; ein Freilos zählt immer als Sieg
	 * @param freilosMinus kassierte Punkte eines Freiloses
	 */
	public static SchweizerAuswertung berechne(List<GewerteteRunde> runden, Collection<Integer> teams, int freilosPlus,
			int freilosMinus, Zweck zweck) {
		var werte = new HashMap<Integer, int[]>();
		var gegner = new HashMap<Integer, List<Integer>>();
		teams.forEach(nr -> {
			werte.put(nr, new int[3]);
			gegner.put(nr, new ArrayList<>());
		});
		var chronik = new HerunterlosChronik();
		var freiloseJeTeam = new HashMap<Integer, Integer>();
		var freilosRundenJeTeam = new HashMap<Integer, List<Integer>>();
		Set<Integer> teamsMitPartie = new HashSet<>();
		int gewerteteRunden = 0;

		for (var runde : runden) {
			var siegeVorRunde = new HashMap<Integer, Integer>();
			werte.forEach((nr, summen) -> siegeVorRunde.put(nr, summen[SIEGE]));
			var begegnungen = new ArrayList<HerunterlosChronik.Begegnung>();
			var freilosTeams = new ArrayList<Integer>();
			boolean hatErgebnis = false;
			for (var partie : runde.partien()) {
				int nrA = partie.teamA();
				if (partie.istFreilos()) {
					freilosTeams.add(nrA);
					zaehle(werte, nrA, freilosPlus, freilosMinus, true);
					continue;
				}
				int nrB = partie.teamB();
				begegnungen.add(new HerunterlosChronik.Begegnung(nrA, nrB));
				if (zweck == Zweck.AUSLOSUNG || partie.hatErgebnis()) {
					gegner.get(nrA).add(nrB);
					gegner.get(nrB).add(nrA);
				}
				if (partie.hatErgebnis()) {
					hatErgebnis = true;
					zaehle(werte, nrA, partie.punkteA(), partie.punkteB(), partie.punkteA() > partie.punkteB());
					zaehle(werte, nrB, partie.punkteB(), partie.punkteA(), partie.punkteB() > partie.punkteA());
				}
			}
			begegnungen.forEach(begegnung -> {
				teamsMitPartie.add(begegnung.nrA());
				teamsMitPartie.add(begegnung.nrB());
			});
			teamsMitPartie.addAll(freilosTeams);
			chronik.vermerkeRunde(runde.nr(), begegnungen, freilosTeams, siegeVorRunde);
			freilosTeams.forEach(nr -> freilosRundenJeTeam.computeIfAbsent(nr, k -> new ArrayList<>()).add(runde.nr()));
			if (hatErgebnis) {
				gewerteteRunden++;
				freilosTeams.forEach(nr -> freiloseJeTeam.merge(nr, 1, Integer::sum));
			}
		}

		var ergebnisse = teams.stream().sorted().map(nr -> {
			var summen = werte.get(nr);
			return new SchweizerTeamErgebnis(nr, summen[SIEGE], summen[PLUS] - summen[MINUS], summen[PLUS],
					gegner.get(nr), chronik.rundenFuer(nr), freiloseJeTeam.getOrDefault(nr, 0),
					freilosRundenJeTeam.getOrDefault(nr, List.of()), chronik.hochgespieltRundenFuer(nr));
		}).toList();
		return new SchweizerAuswertung(ergebnisse, gewerteteRunden, teamsMitPartie);
	}

	private static void zaehle(Map<Integer, int[]> werte, int nr, int plus, int minus, boolean sieg) {
		var summen = werte.get(nr);
		summen[SIEGE] += sieg ? 1 : 0;
		summen[PLUS] += plus;
		summen[MINUS] += minus;
	}
}
