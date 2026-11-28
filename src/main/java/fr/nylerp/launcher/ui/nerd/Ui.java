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
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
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

    // Icônes en traits arrondis, viewBox 24.
    public static final String ICONE_REGLAGES = "M12 8.6a3.4 3.4 0 1 0 0 6.8 3.4 3.4 0 0 0 0-6.8ZM12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7";
    public static final String ICONE_CARTE = "M9 4 3.5 6v14L9 18l6 2 5.5-2V4L15 6 9 4ZM9 4v14M15 6v14";
    public static final String ICONE_COPIER = "M9 9h10v11H9zM5 15V4h10";
    public static final String ICONE_DOSSIER = "M3.5 6.5a1.5 1.5 0 0 1 1.5-1.5h4l2 2.2h8a1.5 1.5 0 0 1 1.5 1.5v9.3a1.5 1.5 0 0 1-1.5 1.5H5a1.5 1.5 0 0 1-1.5-1.5Z";
    public static final String ICONE_MEMOIRE = "M5 7h14v10H5zM8 7V4.5M12 7V4.5M16 7V4.5M8 19.5V17M12 19.5V17M16 19.5V17";
    public static final String ICONE_MANETTE = "M7 9h10a4 4 0 0 1 4 4v1.5a2.5 2.5 0 0 1-4.4 1.6L15 14H9l-1.6 2.1A2.5 2.5 0 0 1 3 14.5V13a4 4 0 0 1 4-4ZM8 11v3M6.5 12.5h3M15.5 12h.01M17.5 13.5h.01";
    public static final String ICONE_FENETRE = "M4 5h16v14H4zM4 9h16";
    public static final String ICONE_PAQUET = "M12 3 20 7.5v9L12 21l-8-4.5v-9L12 3ZM4 7.5l8 4.5 8-4.5M12 12v9";
    public static final String ICONE_OUTIL = "M14.5 6.5a4 4 0 0 0 5 5L13 18a2.1 2.1 0 0 1-3-3l6.5-6.5M14.5 6.5 17 4l3 3-2.5 2.5";
    public static final String ICONE_INFO = "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18ZM12 11v5M12 7.8h.01";
    public static final String ICONE_RETOUR = "M15 5l-7 7 7 7";
    public static final String ICONE_CHEVRON = "M7 10l5 5 5-5";
    public static final String ICONE_JOUER = "M8 5.5v13l10.5-6.5L8 5.5Z";
    public static final String ICONE_SERVEUR = "M4 5h16v6H4zM4 13h16v6H4zM8 8h.01M8 16h.01";
    public static final String ICONE_PLUS = "M12 5v14M5 12h14";
    public static final String ICONE_SORTIE = "M10 5H6a1 1 0 0 0-1 1v12a1 1 0 0 0 1 1h4M14 8l4 4-4 4M18 12H9";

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

    /** Texte en dégradé or (titres). */
    public static Text texteOr(String s, Font f) {
        Text t = new Text(s);
        t.setFont(f);
        t.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#FFE45C")), new Stop(1, Color.web("#FFAA00"))));
        return t;
    }

    public static Text texte(String s, Font f, Color c) {
        Text t = new Text(s);
        t.setFont(f);
        t.setFill(c);
        return t;
    }

    // ── Icônes ────────────────────────────────────────────────────────────────────────────────

    /** Icône en traits arrondis (viewBox 24) mise à la taille voulue. */
    public static Node icone(String dessin, double taille, Color couleur) {
        SVGPath p = new SVGPath();
        p.setContent(dessin);
        p.setFill(null);
        p.setStroke(couleur);
        p.setStrokeWidth(2);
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
        Text launcher = texte("LAUNCHER", police("Bold", taille * 0.2), TEXTE_2);
        VBox mot = new VBox(-taille * 0.06, nerd, espacement(launcher, taille * 0.2 * 0.42));
        mot.setAlignment(Pos.CENTER_LEFT);
        HBox ligne = new HBox(taille * 0.28, m, mot);
        ligne.setAlignment(Pos.CENTER_LEFT);
        VBox v = new VBox(ligne);
        v.setAlignment(Pos.CENTER_LEFT);
        return v;
    }

    /** Lettres espacées (JavaFX n'a pas de letter-spacing : on insère des espaces fines). */
    private static Node espacement(Text t, double ignore) {
        String s = t.getText();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { b.append(s.charAt(i)); if (i < s.length() - 1) b.append(' '); }
        t.setText(b.toString());
        return t;
    }

    /** Texte espacé (surtitres en capitales). */
    public static String espace(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { b.append(s.charAt(i)); if (i < s.length() - 1 && s.charAt(i) != ' ') b.append(' '); }
        return b.toString();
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
