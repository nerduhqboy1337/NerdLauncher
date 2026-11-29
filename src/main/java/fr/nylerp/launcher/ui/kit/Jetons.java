package fr.nylerp.launcher.ui.kit;

import javafx.scene.paint.Color;

/**
 * Jetons de design du launcher : échelle (rem) et couleurs du cadre de fenêtre. Les couleurs des
 * écrans eux-mêmes sont dans {@code nerd.css} et {@code Ui}.
 *
 * <p>{@link #rem(double)} rend une mesure en pixels JavaFX ; {@link #setEchelle(double)} agrandit
 * ou réduit tout le kit d'un coup (la coquille choisit l'échelle AVANT de construire ses écrans).
 */
public final class Jetons {

    /** 1 rem à l'échelle 1. */
    public static final double REM_SITE = 19.2;
    private static double echelle = 1.0;

    /** Fixe l'échelle de tout le kit (à appeler avant de construire les composants). */
    public static void setEchelle(double e) { echelle = e > 0 ? e : 1.0; }
    public static double getEchelle() { return echelle; }

    /** Une mesure en rem → pixels JavaFX à l'échelle courante. */
    public static double rem(double r) { return r * REM_SITE * echelle; }

    /** Accent : jaune or. */
    public static final Color ACTIF = Color.web("#FFD700");
    /** Fond de la fenêtre. */
    public static final Color CIEL  = Color.web("#0b0b0d");
    /** Icônes de la barre au repos. */
    public static final Color ICONE = Color.web("#9a9aa4");
    /** Anneau de focus. */
    public static final Color FOCUS = Color.web("#FFD700");

    private Jetons() {}
}
