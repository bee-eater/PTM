package de.petanqueturniermanager.algorithmen.kaskaden;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Wer nach den gespielten Kaskadenrunden in welcher Gruppe auf welcher Position steht.
 * <p>
 * Dieselben Regeln wie der {@code KaskadeRundenErgebnisLeser} der Extension, ohne Tabellenblatt: Die Sieger einer Gruppe bilden in
 * Spielreihenfolge die Gruppe {@code pfad + "S"}, die Verlierer {@code pfad + "V"}. Bei Gleichstand gewinnt Team A.
 * Das Freilos-Team geht nur bei einem Freilos-Sieg (Plus größer als Minus) zu den Siegern. Freilos-Schutz: Wer schon
 * ein Freilos hatte, steht in einer ungeraden Gruppe nie auf der letzten Position (die das nächste Freilos bekommt),
 * sondern tauscht mit dem letzten Team ohne Freilos.
 *
 * @param <T> Kennung eines Teams
 */
public final class KaskadenVerteilung<T> {

	/**
	 * Eine gespielte Zeile einer Gruppe; {@code teamB == null} ist das Freilos.
	 */
	public record Zeile<T>(T teamA, T teamB, int punkteA, int punkteB) {

		public boolean istFreilos() {
			return teamB == null;
		}
	}

	private final Set<T> bereitsFreilos = new HashSet<>();

	private KaskadenVerteilung() {
	}

	/**
	 * @param runden je gespielter Runde (in Reihenfolge) die Zeilen jeder Gruppe, je Gruppe erst die Spiele in
	 *               Reihenfolge, dann ein Freilos
	 * @return Gruppen nach der letzten übergebenen Runde: Pfad → Teams in Setzreihenfolge
	 */
	public static <T> Map<String, List<T>> nachRunden(List<Map<String, List<Zeile<T>>>> runden) {
		var verteilung = new KaskadenVerteilung<T>();
		Map<String, List<T>> gruppen = Map.of();
		for (var runde : runden) {
			gruppen = verteilung.naechsteGruppen(runde);
		}
		return gruppen;
	}

	private Map<String, List<T>> naechsteGruppen(Map<String, List<Zeile<T>>> runde) {
		var naechste = new HashMap<String, List<T>>();
		for (var gruppe : runde.entrySet()) {
			var sieger = new ArrayList<T>();
			var verlierer = new ArrayList<T>();
			for (var zeile : gruppe.getValue()) {
				if (zeile.istFreilos()) {
					bereitsFreilos.add(zeile.teamA());
					(zeile.punkteA() > zeile.punkteB() ? sieger : verlierer).add(zeile.teamA());
				} else if (zeile.punkteA() >= zeile.punkteB()) {
					sieger.add(zeile.teamA());
					verlierer.add(zeile.teamB());
				} else {
					sieger.add(zeile.teamB());
					verlierer.add(zeile.teamA());
				}
			}
			naechste.put(gruppe.getKey() + "S", ohneZweitesFreilos(sieger));
			naechste.put(gruppe.getKey() + "V", ohneZweitesFreilos(verlierer));
		}
		return naechste;
	}

	private List<T> ohneZweitesFreilos(List<T> teams) {
		if (teams.size() % 2 == 0) {
			return List.copyOf(teams);
		}
		int letzte = teams.size() - 1;
		if (bereitsFreilos.contains(teams.get(letzte))) {
			for (int i = letzte - 1; i >= 0; i--) {
				if (!bereitsFreilos.contains(teams.get(i))) {
					Collections.swap(teams, i, letzte);
					break;
				}
			}
		}
		return List.copyOf(teams);
	}
}
