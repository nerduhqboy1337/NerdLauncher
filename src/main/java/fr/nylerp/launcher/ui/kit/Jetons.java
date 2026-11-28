package fr.nylerp.launcher.ui.kit;

import javafx.animation.Interpolator;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

/**
 * Jetons de design du launcher : échelle (rem), palette noir / jaune-or, courbes d'animation.
 *
 * <p>Échelle : le site mesure tout en rem, 1 rem = 19,2 px à 1440 px de large. Ici {@link #rem(double)} rend la même
 * mesure en pixels JavaFX ; {@link #setEchelle(double)} réduit ou agrandit tout le kit d'un coup (1 = taille du site à
 * 1440, la référence des captures ; la coquille du launcher choisit la sienne AVANT de construire ses écrans).
 */
public final class Jetons {

    /** 1 rem du site à 1440 px de large. */
    public static final double REM_SITE = 19.2;
    private static double echelle = 1.0;

    /** Fixe l'échelle de tout le kit (à appeler avant de construire les composants). */
    public static void setEchelle(double e) { echelle = e > 0 ? e : 1.0; }
    public static double getEchelle() { return echelle; }

    /** Une mesure du site en rem → pixels JavaFX à l'échelle courante. */
    public static double rem(double r) { return r * REM_SITE * echelle; }

    // ── couleurs Nerd Launcher (noir / jaune-or) ───────────────────────────────────────────────────
    /** Texte principal (sur fond noir). */
    public static final Color ENCRE        = Color.web("#f2f2f4");
    /** Texte secondaire. */
    public static final Color ENCRE_2      = Color.web("#b4b4bc");
    /** Texte discret (légendes, aides). */
    public static final Color ENCRE_3      = Color.web("#7c7c86");
    /** Accent : jaune or. */
    public static final Color ACTIF        = Color.web("#FFD700");
    /** Accent profond (fin des dégradés). */
    public static final Color ACTIF_SOMBRE = Color.web("#FFAA00");
    /** Fond de la fenêtre. */
    public static final Color CIEL         = Color.web("#0b0b0d");
    /** Surfaces (cartes, panneaux). */
    public static final Color CIEL_2       = Color.web("#141417");
    /** Bordures et séparateurs. */
    public static final Color ARDOISE      = Color.web("#26262c");
    public static final Color ONGLET_CHOISI = Color.web("#FFD700");
    /** Icônes de la barre au repos. */
    public static final Color ICONE        = Color.web("#9a9aa4");
    /** Anneau de focus. */
    public static final Color FOCUS        = Color.web("#FFD700");

    /** Dégradé or de l'accent (haut → bas). */
    public static LinearGradient or() { return vertical("#FFE45C", "#FFAA00"); }

    public static LinearGradient vertical(String haut, String bas) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web(haut)), new Stop(1, Color.web(bas)));
    }

    /** Dégradé CSS « linear-gradient(Ndeg, couleurs régulièrement espacées) » en coordonnées proportionnelles. */
    public static LinearGradient degradeCss(double angleDeg, String... couleurs) {
        Stop[] s = new Stop[couleurs.length];
        for (int i = 0; i < couleurs.length; i++) s[i] = new Stop(couleurs.length == 1 ? 0 : (double) i / (couleurs.length - 1), Color.web(couleurs[i]));
        return degradeCss(angleDeg, s);
    }

    /** Dégradé CSS orienté : 0° = vers le haut, 90° = vers la droite, 180° = vers le bas (boîte carrée normalisée). */
    public static LinearGradient degradeCss(double angleDeg, Stop... stops) {
        double a = Math.toRadians(angleDeg);
        double dx = Math.sin(a), dy = -Math.cos(a);
        // segment centré sur (0,5 ; 0,5), demi-longueur projetée pour couvrir les coins (comme CSS)
        double demi = (Math.abs(dx) + Math.abs(dy)) / 2;
        return new LinearGradient(0.5 - dx * demi, 0.5 - dy * demi, 0.5 + dx * demi, 0.5 + dy * demi, true, CycleMethod.NO_CYCLE, stops);
    }

    // ── courbes du site ─────────────────────────────────────────────────────────────────────────────
    /** --sortie : cubic-bezier(0.22, 1, 0.36, 1) — entrées, glissements. */
    public static final Interpolator SORTIE = new CourbeBezier(0.22, 1, 0.36, 1);
    /** cubic-bezier(.3, 1.6, .5, 1) — le petit rebond des survols (soulèvement des boutons). */
    public static final Interpolator REBOND = new CourbeBezier(0.3, 1.6, 0.5, 1);
    /** cubic-bezier(.3, .6, .3, 1) — le reflet qui balaie une pilule. */
    public static final Interpolator BALAYE = new CourbeBezier(0.3, 0.6, 0.3, 1);
    /** cubic-bezier(.5, 0, .3, 1) — la flèche qui tombe dans le bac (icône launcher). */
    public static final Interpolator TOMBE  = new CourbeBezier(0.5, 0, 0.3, 1);
    /** cubic-bezier(.3, .7, .3, 1) — l'anneau qui se remplit, la bascule du logo. */
    public static final Interpolator DOUX   = new CourbeBezier(0.3, 0.7, 0.3, 1);

    private Jetons() {}
}
