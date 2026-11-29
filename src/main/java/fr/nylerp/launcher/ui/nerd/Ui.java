package fr.nylerp.launcher.ui.nerd;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.Path;

/** Petites briques de l'interface Nerd Launcher : textes, boutons, icônes, interrupteur, logo. */
public final class Ui {

    public static final Color OR = Color.web("#FFD700");
    public static final Color OR_FONCE = Color.web("#FFAA00");
    public static final Color TEXTE = Color.web("#f2f2f4");
    public static final Color TEXTE_2 = Color.web("#b4b4bc");
    public static final Color TEXTE_3 = Color.web("#7c7c86");
    public static final Color VERT = Color.web("#5ee38a");
    public static final Color ROUGE = Color.web("#ff6b6b");

    // Icônes en traits arrondis, viewBox 24, trait de 1,8 : mêmes coins (rayon 1,5) et mêmes
    // marges (2 à 4 unités) partout, pour qu'elles aient le même poids côte à côte.
    public static final String ICONE_REGLAGES = "M4 7h9M17 7h3M4 17h3M11 17h9M15 9a2 2 0 1 0 0-4 2 2 0 0 0 0 4ZM9 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4Z";
    public static final String ICONE_CARTE = "M9 5 4 7v12l5-2 6 2 5-2V5l-5 2-6-2ZM9 5v12M15 7v12";
    public static final String ICONE_COPIER = "M10 9h8.5a1.5 1.5 0 0 1 1.5 1.5V19a1.5 1.5 0 0 1-1.5 1.5H10A1.5 1.5 0 0 1 8.5 19v-8.5A1.5 1.5 0 0 1 10 9ZM15.5 9V5.5A1.5 1.5 0 0 0 14 4H5.5A1.5 1.5 0 0 0 4 5.5V14a1.5 1.5 0 0 0 1.5 1.5h3";
    public static final String ICONE_DOSSIER = "M4 7.5A1.5 1.5 0 0 1 5.5 6h3.8l2 2h7.2A1.5 1.5 0 0 1 20 9.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5Z";
    public static final String ICONE_MEMOIRE = "M7.5 7h9A1.5 1.5 0 0 1 18 8.5v7a1.5 1.5 0 0 1-1.5 1.5h-9A1.5 1.5 0 0 1 6 15.5v-7A1.5 1.5 0 0 1 7.5 7ZM9.5 7V4M14.5 7V4M9.5 20v-3M14.5 20v-3M6 10H3M6 14H3M21 10h-3M21 14h-3";
    public static final String ICONE_MANETTE = "M8 7.5h8a4.5 4.5 0 0 1 0 9H8a4.5 4.5 0 0 1 0-9ZM8 10.5v3M6.5 12h3M15 11h.01M17 13h.01";
    public static final String ICONE_FENETRE = "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v11a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5v-11A1.5 1.5 0 0 1 5.5 5ZM4 9h16";
    public static final String ICONE_PAQUET = "M12 3.5 19.5 7.5v9L12 20.5l-7.5-4v-9L12 3.5ZM4.5 7.5 12 11.5l7.5-4M12 11.5v9";
    public static final String ICONE_BOUEE = "M12 20.5a8.5 8.5 0 1 0 0-17 8.5 8.5 0 0 0 0 17ZM12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7ZM6 6l3.5 3.5M14.5 14.5 18 18M18 6l-3.5 3.5M9.5 14.5 6 18";
    public static final String ICONE_INFO = "M12 20.5a8.5 8.5 0 1 0 0-17 8.5 8.5 0 0 0 0 17ZM12 11v5M12 8h.01";
    public static final String ICONE_RETOUR = "M14.5 6 8.5 12l6 6";
    public static final String ICONE_CHEVRON = "M7 10l5 5 5-5";
    public static final String ICONE_JOUER = "M8 6.2v11.6a1 1 0 0 0 1.5.86l9.4-5.8a1 1 0 0 0 0-1.72L9.5 5.34A1 1 0 0 0 8 6.2Z";
    public static final String ICONE_PLUS = "M12 5v14M5 12h14";
    public static final String ICONE_SORTIE = "M10 4.5H6A1.5 1.5 0 0 0 4.5 6v12A1.5 1.5 0 0 0 6 19.5h4M15 8l4 4-4 4M19 12H9.5";

    private Ui() { }

    // ── Texte ─────────────────────────────────────────────────────────────────────────────────

    public static Label label(String texte, String... classes) {
        Label l = new Label(texte);
        l.getStyleClass().addAll(classes);
        return l;
    }

    public static Font police(String graisse, double taille) {
        return Font.font("Montserrat" + (graisse == null || graisse.isEmpty() ? "" : " " + graisse), taille);
    }

    /** Texte or (titres, marque). */
    public static Text texteOr(String s, Font f) {
        return texte(s, f, OR);
    }

    public static Text texte(String s, Font f, Color c) {
        Text t = new Text(s);
        t.setFont(f);
        t.setFill(c);
        return t;
    }

    // ── Icônes ────────────────────────────────────────────────────────────────────────────────

    /** Épaisseur du trait des icônes, en unités de la viewBox 24. */
    public static final double TRAIT_ICONE = 1.8;

    /** Icône en traits arrondis (viewBox 24) mise à la taille voulue. */
    public static Node icone(String dessin, double taille, Color couleur) {
        SVGPath p = new SVGPath();
        p.setContent(dessin);
        p.setFill(null);
        p.setStroke(couleur);
        p.setStrokeWidth(TRAIT_ICONE);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        Group g = new Group(new Rectangle(24, 24, Color.TRANSPARENT), p);
        g.setScaleX(taille / 24);
        g.setScaleY(taille / 24);
        return new Group(g);
    }

    /** Icône pleine (viewBox 24). */
    public static Node iconePleine(String dessin, double taille, Color couleur) {
        SVGPath p = new SVGPath();
        p.setContent(dessin);
        p.setFill(couleur);
        p.setStroke(null);
        Group g = new Group(new Rectangle(24, 24, Color.TRANSPARENT), p);
        g.setScaleX(taille / 24);
        g.setScaleY(taille / 24);
        return new Group(g);
    }

    // ── Boutons ───────────────────────────────────────────────────────────────────────────────

    public static Button bouton(String texte, String classe, Runnable action) {
        Button b = new Button(texte);
        b.getStyleClass().add(classe);
        // jamais tronqué en « Revéri… » : c'est le texte voisin qui passe à la ligne
        b.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        if (action != null) b.setOnAction(e -> action.run());
        return b;
    }

    public static Button bouton(String texte, String classe, String icone, Color couleurIcone, Runnable action) {
        Button b = bouton(texte, classe, action);
        b.setGraphic(icone(icone, 16, couleurIcone));
        b.setGraphicTextGap(8);
        return b;
    }

    public static void infobulle(Node n, String texte) {
        Tooltip t = new Tooltip(texte);
        t.setShowDelay(Duration.millis(300));
        Tooltip.install(n, t);
    }

    // ── Logo ──────────────────────────────────────────────────────────────────────────────────

    /** Marque + « NERD LAUNCHER » sur une ligne (barre du haut). */
    public static HBox logoCompact(double hauteur) {
        ImageView m = new ImageView(Marque.fx((int) Math.round(hauteur * 2)));
        m.setFitWidth(hauteur);
        m.setFitHeight(hauteur);
        m.setSmooth(true);
        Text nerd = texteOr("NERD", police("Black", hauteur * 0.62));
        Text launcher = texte(" LAUNCHER", police("Bold", hauteur * 0.62), TEXTE);
        HBox mot = new HBox(0, nerd, launcher);
        mot.setAlignment(Pos.CENTER_LEFT);
        HBox h = new HBox(hauteur * 0.38, m, mot);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMouseTransparent(true);
        return h;
    }

    /** Grande version (écran de connexion, À propos). */
    public static VBox logoGrand(double taille) {
        ImageView m = new ImageView(Marque.fx((int) Math.round(taille * 2)));
        m.setFitWidth(taille);
        m.setFitHeight(taille);
        m.setSmooth(true);
        Text nerd = texteOr("NERD", police("Black", taille * 0.52));
        Text launcher = texte("LAUNCHER", police("Bold", taille * 0.22), TEXTE_2);
        VBox mot = new VBox(-taille * 0.06, nerd, launcher);
        mot.setAlignment(Pos.CENTER_LEFT);
        HBox ligne = new HBox(taille * 0.28, m, mot);
        ligne.setAlignment(Pos.CENTER_LEFT);
        VBox v = new VBox(ligne);
        v.setAlignment(Pos.CENTER_LEFT);
        return v;
    }

    // ── Interrupteur ──────────────────────────────────────────────────────────────────────────

    /** Interrupteur on/off (piste arrondie, pastille qui glisse ; or quand actif). */
    public static final class Bascule extends Pane {
        private final BooleanProperty valeur = new SimpleBooleanProperty();
        private final Rectangle piste = new Rectangle(40, 22);
        private final Circle pastille = new Circle(8);
        private Timeline anim;

        public Bascule(boolean initial) {
            setPrefSize(40, 22);
            setMinSize(40, 22);
            setMaxSize(40, 22);
            piste.setArcWidth(22);
            piste.setArcHeight(22);
            pastille.setCenterY(11);
            getChildren().addAll(piste, pastille);
            setCursor(javafx.scene.Cursor.HAND);
            setFocusTraversable(true);
            valeur.set(initial);
            appliquer(false);
            valeur.addListener((o, a, b) -> appliquer(true));
            setOnMouseClicked(e -> { if (!isDisabled()) valeur.set(!valeur.get()); });
            setOnKeyPressed(e -> {
                if (!isDisabled() && (e.getCode() == javafx.scene.input.KeyCode.SPACE || e.getCode() == javafx.scene.input.KeyCode.ENTER)) {
                    valeur.set(!valeur.get());
                    e.consume();
                }
            });
            disabledProperty().addListener((o, a, b) -> setOpacity(b ? 0.4 : 1));
            focusedProperty().addListener((o, a, b) -> piste.setStroke(b ? Color.rgb(255, 215, 0, 0.7) : null));
        }

        private void appliquer(boolean anime) {
            boolean on = valeur.get();
            Color fond = on ? OR : Color.web("#2a2a31");
            Color rond = on ? Color.web("#0b0b0d") : Color.web("#9a9aa4");
            double x = on ? 29 : 11;
            if (anim != null) anim.stop();
            if (!anime) {
                piste.setFill(fond);
                pastille.setFill(rond);
                pastille.setCenterX(x);
                return;
            }
            anim = new Timeline(new KeyFrame(Duration.millis(160),
                    new KeyValue(pastille.centerXProperty(), x, javafx.animation.Interpolator.EASE_BOTH),
                    new KeyValue(piste.fillProperty(), fond),
                    new KeyValue(pastille.fillProperty(), rond)));
            anim.play();
        }

        public BooleanProperty valeurProperty() { return valeur; }
        public boolean getValeur() { return valeur.get(); }
        public void setValeur(boolean v) { valeur.set(v); }
    }

    /** Ligne de réglage : titre + aide à gauche, contrôle à droite. */
    public static HBox ligneReglage(String titre, String aide, Node controle) {
        Label t = label(titre, "nerd-libelle");
        VBox gauche = new VBox(3, t);
        if (aide != null && !aide.isBlank()) {
            Label a = label(aide, "nerd-aide");
            a.setWrapText(true);
            gauche.getChildren().add(a);
        }
        HBox.setHgrow(gauche, Priority.ALWAYS);
        gauche.setMaxWidth(Double.MAX_VALUE);
        HBox h = new HBox(18, gauche, controle);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMinHeight(Region.USE_PREF_SIZE);
        return h;
    }

    /** Séparateur horizontal discret. */
    public static Region separateur() {
        Region r = new Region();
        r.setMinHeight(1);
        r.setPrefHeight(1);
        r.setMaxHeight(1);
        r.setStyle("-fx-background-color: #222228;");
        return r;
    }

    public static Region ressort() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    // ── Système ───────────────────────────────────────────────────────────────────────────────

    /** Ouvre une adresse dans le navigateur (hors du fil JavaFX). */
    public static void ouvrirUrl(String url) {
        Thread t = new Thread(() -> {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(new URI(url));
                } else if (System.getProperty("os.name", "").toLowerCase().contains("nux")) {
                    new ProcessBuilder("xdg-open", url).start();
                }
            } catch (Exception ignored) { }
        }, "nerd-ouvrir-url");
        t.setDaemon(true);
        t.start();
    }

    /** Ouvre un dossier dans l'explorateur de fichiers (hors du fil JavaFX). */
    public static void ouvrirDossier(Path dossier) {
        Thread t = new Thread(() -> {
            try {
                java.nio.file.Files.createDirectories(dossier);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(dossier.toFile());
                } else if (System.getProperty("os.name", "").toLowerCase().contains("nux")) {
                    new ProcessBuilder("xdg-open", dossier.toString()).start();
                }
            } catch (Exception ignored) { }
        }, "nerd-ouvrir-dossier");
        t.setDaemon(true);
        t.start();
    }
}
