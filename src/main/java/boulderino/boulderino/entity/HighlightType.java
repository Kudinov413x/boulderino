package boulderino.boulderino.entity;

/**
 * Defines the different types of achievements and highlights
 * that can be identified during bouldering sessions.
 * Highlights are shown in the dashboard section of the Frontend.
 *
 * <p>Highlights represent notable climbing performances,
 * personal progress, training milestones, and session
 * characteristics. Each type provides a human-readable
 * display name for presentation in the user interface.</p>
 */
public enum HighlightType {
    HARD_SEND("Schwieriger Boulder getoppt"),
    HARD_FLASH("Schwieriger Flash"),
    NEW_MAXGRADE_FOR_ATTRIBUTE("Neuer Bestwert in einem Attribut"),
    PROJECT_ZONE("Projekt-Zone erreicht"),
    PROJECT_SEND("Projekt erfolgreich abgeschlossen"),
    SESSION_TRIES("Besonders viele Versuche"),
    SESSION_PEAK("Persönlicher Session-Bestwert"),
    SESSION_FUN("Abwechslungsreiche Session"),
    SESSION_PROJECT("Projektlastige Session"),
    SESSION_HOT_STREAK("Erfolgsserie"),
    PROGRESS("Persönlicher Fortschritt"),
    EFFICIENCY("Besonders effizient geklettert"),
    CONSISTENCY("Konstante Leistung"),
    MILESTONE("Meilenstein erreicht"),
    FLASHRATE("Starke Flash-Rate");

    private final String displayName;

    HighlightType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
