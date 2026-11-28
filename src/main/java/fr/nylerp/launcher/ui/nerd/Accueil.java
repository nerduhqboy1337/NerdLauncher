package fr.nylerp.launcher.ui.nerd;

import fr.nylerp.launcher.auth.Account;
import fr.nylerp.launcher.config.Constants;
import fr.nylerp.launcher.jeu.LanceurJeu;
import fr.nylerp.launcher.net.ServerStatus;
import fr.nylerp.launcher.ui.kit.BoutonIcone;
import fr.nylerp.launcher.ui.kit.ChromeFenetre;
import fr.nylerp.launcher.update.SelfUpdater;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.util.concurrent.ScheduledFuture;
import java.util.function.Consumer;

/**
 * L'écran d'accueil de Nerd Launcher : le serveur Nerds Nations, son état en direct (joueurs en
 * ligne, ping), son adresse, la carte en direct, et le gros bouton JOUER branché sur
 * {@link LanceurJeu} (synchro du modpack → NeoForge → lancement et connexion au serveur).
 */
public final class Accueil extends StackPane {

    /** Ce que l'accueil demande à l'application. */
    public interface Actions {
        void parametres();
        void changerCompte(Account a);
        void ajouterCompte();
        void deconnexion();
    }

    private final LanceurJeu lanceur;
    private final HBox barreGauche;
    private final HBox barreDroite;
    private final Canvas fond = new Canvas();
    private ScheduledFuture<?> sondage;

    private final Circle pastilleEtat = new Circle(5, Color.web("#7c7c86"));
    private final Label etatServeur = Ui.label("Connexion au serveur…", "nerd-libelle");
    private final Text joueurs = Ui.texte("—", Ui.police("Black", 30), Ui.TEXTE);
    private final Label detailServeur = Ui.label(" ", "nerd-aide");

    public Accueil(Account compte, LanceurJeu lanceur, Actions actions) {
        this.lanceur = lanceur;
        getStyleClass().add("nerd-accueil");
        setStyle("-fx-background-color: #0b0b0d;");

        // ── Fond : halo or, trame de points, grande marque en filigrane ──
        Pane calqueFond = new Pane(fond);
        fond.widthProperty().bind(calqueFond.widthProperty());
        fond.heightProperty().bind(calqueFond.heightProperty());
        fond.widthProperty().addListener(o -> peindreFond());
        fond.heightProperty().addListener(o -> peindreFond());
        calqueFond.setMouseTransparent(true);

        ImageView filigrane = new ImageView(Marque.fx(900));
        filigrane.setFitWidth(470);
        filigrane.setFitHeight(470);
        filigrane.setOpacity(0.07);
        filigrane.setRotate(-8);
        filigrane.setMouseTransparent(true);
        StackPane.setAlignment(filigrane, Pos.CENTER_RIGHT);
        StackPane.setMargin(filigrane, new Insets(0, -40, 80, 0));

        // ── Colonne principale ──
        Label surtitre = Ui.label(Ui.espace("SERVEUR MINECRAFT  ·  NEOFORGE " + Constants.MC_VERSION), "nerd-surtitre");
        Text t1 = Ui.texte("Nerds ", Ui.police("Black", 66), Ui.TEXTE);
        Text t2 = Ui.texteOr("Nations", Ui.police("Black", 66));
        TextFlow titre = new TextFlow(t1, t2);
        titre.setLineSpacing(-10);
        Label intro = Ui.label("Clique sur Jouer : le launcher met à jour le modpack, installe NeoForge "
                + "et te connecte directement au serveur.", "nerd-texte");
        intro.setWrapText(true);
        intro.setMaxWidth(500);

        HBox cartes = new HBox(14, carteEtat(), carteAdresse(), carteCarte());
        cartes.setAlignment(Pos.CENTER_LEFT);

        VBox colonne = new VBox(14, surtitre, titre, intro, cartes);
        VBox.setMargin(cartes, new Insets(18, 0, 0, 0));
        colonne.setAlignment(Pos.TOP_LEFT);
        colonne.setMaxWidth(Region.USE_PREF_SIZE);
        colonne.setPickOnBounds(false);
        StackPane.setAlignment(colonne, Pos.TOP_LEFT);
        StackPane.setMargin(colonne, new Insets(ChromeFenetre.hauteurBarre() + 54, 0, 0, 58));

        // ── Panneau bas : état du lancement + JOUER ──
        Region panneau = panneauLancement();
        StackPane.setAlignment(panneau, Pos.BOTTOM_CENTER);

        // ── Bannière de mise à jour du launcher (si une version plus récente est publiée) ──
        HBox banniere = banniereMiseAJour();
        StackPane.setAlignment(banniere, Pos.TOP_RIGHT);
        StackPane.setMargin(banniere, new Insets(ChromeFenetre.hauteurBarre() + 14, 24, 0, 0));

        getChildren().addAll(calqueFond, filigrane, colonne, panneau, banniere);

        // ── Barre du haut (posée dans la barre de la fenêtre par LauncherApp) ──
        barreGauche = Ui.logoCompact(22);
        barreGauche.setPadding(new Insets(0, 0, 0, 4));
        barreDroite = new HBox(10, puceCompte(compte, actions), boutonReglages(actions));
        barreDroite.setAlignment(Pos.CENTER_RIGHT);
        barreDroite.setPadding(new Insets(0, 8, 0, 0));
        barreDroite.setPickOnBounds(false);

        entree(colonne, 0);
        entree(panneau, 120);
        demarrerSondage();
    }

    public HBox barreGauche() { return barreGauche; }
    public HBox barreDroite() { return barreDroite; }

    /** Arrête le sondage du serveur (changement de compte, déconnexion). */
    public void liberer() {
        if (sondage != null) sondage.cancel(false);
        sondage = null;
    }

    /** Fenêtre rangée : inutile d'interroger le serveur. */
    public void suspendre() { liberer(); }

    /** Fenêtre réaffichée : on reprend le sondage. */
    public void reprendre() { if (sondage == null) demarrerSondage(); }

    // ── Cartes ────────────────────────────────────────────────────────────────────────────────

    private VBox carteEtat() {
        HBox l1 = new HBox(8, pastilleEtat, etatServeur);
        l1.setAlignment(Pos.CENTER_LEFT);
        Text sur = Ui.texte(" joueurs", Ui.police("SemiBold", 14), Ui.TEXTE_2);
        TextFlow l2 = new TextFlow(joueurs, sur);
        VBox v = new VBox(6, l1, l2, detailServeur);
        v.getStyleClass().add("nerd-carte");
        v.setPadding(new Insets(16, 18, 16, 18));
        v.setPrefWidth(214);
        return v;
    }

    private VBox carteAdresse() {
        Label titre = Ui.label("ADRESSE DU SERVEUR", "nerd-aide");
        Label adresse = Ui.label(Constants.serverAddress(), "nerd-libelle");
        adresse.setStyle("-fx-font-family: 'Montserrat Bold'; -fx-font-size: 16px;");
        Button copier = Ui.bouton("Copier", "bouton-fantome", Ui.ICONE_COPIER, Ui.TEXTE_2, null);
        copier.setStyle("-fx-padding: 6 10 6 8;");
        copier.setOnAction(e -> {
            ClipboardContent c = new ClipboardContent();
            c.putString(Constants.serverAddress());
            Clipboard.getSystemClipboard().setContent(c);
            copier.setText("Copié !");
            PauseTransition p = new PauseTransition(Duration.seconds(1.6));
            p.setOnFinished(x -> copier.setText("Copier"));
            p.play();
        });
        VBox v = new VBox(6, titre, adresse, copier);
        VBox.setMargin(copier, new Insets(2, 0, -6, -10));
        v.getStyleClass().add("nerd-carte");
        v.setPadding(new Insets(16, 18, 16, 18));
        v.setPrefWidth(214);
        return v;
    }

    private VBox carteCarte() {
        StackPane pastille = new StackPane(Ui.icone(Ui.ICONE_CARTE, 22, Color.web("#0b0b0d")));
        pastille.setMinSize(42, 42);
        pastille.setMaxSize(42, 42);
        pastille.setStyle("-fx-background-color: linear-gradient(to bottom, #FFE45C, #FFAA00); -fx-background-radius: 12;");
        Label titre = Ui.label("Carte en direct", "nerd-libelle");
        titre.setStyle("-fx-font-family: 'Montserrat Bold'; -fx-font-size: 15px;");
        Label aide = Ui.label("Le monde en temps réel  →", "nerd-aide");
        VBox v = new VBox(8, pastille, titre, aide);
        v.getStyleClass().addAll("nerd-carte", "nerd-carte-cliquable");
        v.setPadding(new Insets(16, 18, 16, 18));
        v.setPrefWidth(196);
        v.setCursor(javafx.scene.Cursor.HAND);
        v.setOnMouseClicked(e -> Ui.ouvrirUrl(Constants.MAP_URL));
        Ui.infobulle(v, Constants.MAP_URL);
        survolSouleve(v);
        return v;
    }

    // ── Lancement ─────────────────────────────────────────────────────────────────────────────

    private Region panneauLancement() {
        Label etat = Ui.label("", "nerd-libelle");
        etat.setStyle("-fx-font-family: 'Montserrat Bold'; -fx-font-size: 15px;");
        etat.textProperty().bind(lanceur.etat().textProperty());
        etat.setMaxWidth(640);
        Label detail = Ui.label("Minecraft " + Constants.MC_VERSION + "  ·  NeoForge  ·  " + Constants.SERVER_NAME,
                "nerd-aide");

        ProgressBar barre = new ProgressBar();
        barre.progressProperty().bind(lanceur.avancement().progressProperty());
        barre.setMaxWidth(Double.MAX_VALUE);
        barre.setPrefHeight(8);
        barre.visibleProperty().bind(lanceur.occupeProperty().or(lanceur.avancement().progressProperty().greaterThan(0)));

        VBox gauche = new VBox(6, etat, detail, barre);
        VBox.setMargin(barre, new Insets(6, 0, 0, 0));
        gauche.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(gauche, Priority.ALWAYS);
        gauche.setMaxWidth(Double.MAX_VALUE);

        Button jouer = boutonJouer();

        HBox ligne = new HBox(36, gauche, jouer);
        ligne.setAlignment(Pos.CENTER_LEFT);
        ligne.setPadding(new Insets(0, 40, 0, 58));
        ligne.getStyleClass().add("nerd-panneau-bas");
        ligne.setPrefHeight(118);
        ligne.setMaxHeight(118);
        return ligne;
    }

    private Button boutonJouer() {
        Button b = new Button();
        b.getStyleClass().add("bouton-jouer");
        b.setMinSize(260, 66);
        b.setPrefSize(260, 66);
        b.textProperty().bind(lanceur.libelle().textProperty());
        b.disableProperty().bind(lanceur.desactiveProperty());
        b.setOnAction(e -> lanceur.jouer());

        Node icone = Ui.iconePleine(Ui.ICONE_JOUER, 22, Color.web("#0b0b0d"));
        Arc anneau = new Arc(0, 0, 10, 10, 90, 260);
        anneau.setType(ArcType.OPEN);
        anneau.setFill(null);
        anneau.setStroke(Color.web("#0b0b0d"));
        anneau.setStrokeWidth(3);
        anneau.setStrokeLineCap(StrokeLineCap.ROUND);
        Group attente = new Group(new Circle(0, 0, 12, Color.TRANSPARENT), anneau);
        RotateTransition tourne = new RotateTransition(Duration.millis(900), attente);
        tourne.setByAngle(360);
        tourne.setCycleCount(Animation.INDEFINITE);
        tourne.setInterpolator(Interpolator.LINEAR);

        Runnable maj = () -> {
            boolean occupe = lanceur.occupeProperty().get();
            String txt = lanceur.libelle().getText();
            boolean jouerSimple = "JOUER".equals(txt);
            if (occupe) {
                b.setGraphic(attente);
                tourne.play();
            } else {
                tourne.stop();
                b.setGraphic(jouerSimple ? icone : null);
            }
            b.getStyleClass().remove("maj");
            if (txt != null && txt.length() > 7) b.getStyleClass().add("maj");
        };
        lanceur.occupeProperty().addListener((o, a, v) -> maj.run());
        lanceur.libelle().textProperty().addListener((o, a, v) -> maj.run());
        maj.run();

        b.hoverProperty().addListener((o, a, dessus) -> {
            ScaleTransition s = new ScaleTransition(Duration.millis(160), b);
            s.setToX(dessus && !b.isDisabled() ? 1.03 : 1);
            s.setToY(dessus && !b.isDisabled() ? 1.03 : 1);
            s.play();
        });
        return b;
    }

    private HBox banniereMiseAJour() {
        Label texte = Ui.label("", "nerd-libelle");
        texte.setStyle("-fx-font-size: 13px;");
        Button maj = Ui.bouton("Mettre à jour", "bouton-or", null);
        maj.setStyle("-fx-padding: 7 14 7 14; -fx-font-size: 12.5px;");
        maj.setOnAction(e -> lanceur.telechargerMiseAJour(maj));
        HBox h = new HBox(14, Ui.icone(Ui.ICONE_INFO, 18, Ui.OR), texte, maj);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("nerd-carte");
        h.setStyle("-fx-border-color: rgba(255,215,0,0.45);");
        h.setPadding(new Insets(8, 8, 8, 14));
        h.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        Consumer<SelfUpdater.Info> appliquer = info -> {
            boolean dispo = info != null && info.hasUpdate();
            h.setVisible(dispo);
            h.setManaged(dispo);
            if (dispo) texte.setText("Nouvelle version du launcher : " + info.latestTag());
        };
        appliquer.accept(lanceur.miseAJourProperty().get());
        lanceur.miseAJourProperty().addListener((o, a, v) -> appliquer.accept(v));
        return h;
    }

    // ── Barre du haut ─────────────────────────────────────────────────────────────────────────

    private HBox puceCompte(Account compte, Actions actions) {
        ImageView tete = new ImageView();
        tete.setFitWidth(26);
        tete.setFitHeight(26);
        tete.setSmooth(false);
        Rectangle clip = new Rectangle(26, 26);
        clip.setArcWidth(26);
        clip.setArcHeight(26);
        tete.setClip(clip);
        Tetes.charger(compte, tete::setImage);
        Label nom = Ui.label(compte == null ? "Compte" : compte.username(), "nerd-libelle");
        nom.setStyle("-fx-font-size: 13px;");
        HBox puce = new HBox(9, tete, nom, Ui.icone(Ui.ICONE_CHEVRON, 14, Ui.TEXTE_2));
        puce.setAlignment(Pos.CENTER_LEFT);
        puce.getStyleClass().add("puce-compte");
        puce.setMaxHeight(Region.USE_PREF_SIZE);
        MenuComptes menu = new MenuComptes(actions::changerCompte, actions::ajouterCompte, actions::deconnexion);
        puce.setOnMouseClicked(e -> menu.montrer(puce, compte));
        Ui.infobulle(puce, "Comptes");
        return puce;
    }

    private Node boutonReglages(Actions actions) {
        BoutonIcone b = new BoutonIcone(BoutonIcone.REGLAGES);
        b.setOnAction(e -> actions.parametres());
        Ui.infobulle(b, "Paramètres");
        return b;
    }

    // ── État du serveur ───────────────────────────────────────────────────────────────────────

    private void demarrerSondage() {
        sondage = ServerStatus.start(etat -> Platform.runLater(() -> afficherEtat(etat)));
    }

    private void afficherEtat(ServerStatus.Etat e) {
        if (e.enLigne()) {
            pastilleEtat.setFill(Ui.VERT);
            pastilleEtat.setEffect(new javafx.scene.effect.DropShadow(8, Ui.VERT));
            etatServeur.setText("En ligne");
            joueurs.setText(e.max() > 0 ? e.joueurs() + " / " + e.max() : String.valueOf(e.joueurs()));
            String v = e.version() == null || e.version().isBlank() ? "" : "  ·  " + e.version();
            detailServeur.setText("Ping " + e.latenceMs() + " ms" + v);
        } else {
            pastilleEtat.setFill(Ui.ROUGE);
            pastilleEtat.setEffect(null);
            etatServeur.setText("Hors ligne");
            joueurs.setText("—");
            detailServeur.setText("Serveur injoignable pour le moment");
        }
    }

    // ── Décor ─────────────────────────────────────────────────────────────────────────────────

    private void peindreFond() {
        double w = fond.getWidth(), h = fond.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext g = fond.getGraphicsContext2D();
        g.setFill(Color.web("#0b0b0d"));
        g.fillRect(0, 0, w, h);
        g.setFill(new RadialGradient(0, 0, w * 0.86, h * 0.12, w * 0.62, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 200, 0, 0.16)), new Stop(0.45, Color.rgb(255, 170, 0, 0.05)), new Stop(1, Color.TRANSPARENT)));
        g.fillRect(0, 0, w, h);
        g.setFill(new RadialGradient(0, 0, w * 0.05, h * 1.05, w * 0.5, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 170, 0, 0.08)), new Stop(1, Color.TRANSPARENT)));
        g.fillRect(0, 0, w, h);
        // trame de points, plus dense en haut à droite
        double pas = 24;
        for (double y = pas; y < h; y += pas) {
            for (double x = pas; x < w; x += pas) {
                double fx = x / w, fy = 1 - y / h;
                double a = 0.025 + 0.06 * Math.pow(fx * fy, 1.4);
                g.setFill(Color.rgb(255, 230, 150, a));
                g.fillRect(x, y, 1.6, 1.6);
            }
        }
        // quelques « pixels » or épars (clin d'œil à la marque)
        double[][] pixels = {{0.62, 0.20, 10}, {0.66, 0.26, 6}, {0.93, 0.48, 8}, {0.57, 0.62, 5}, {0.97, 0.18, 6}};
        for (double[] p : pixels) {
            g.setFill(Color.rgb(255, 215, 0, 0.22));
            g.fillRect(w * p[0], h * p[1], p[2], p[2]);
        }
    }

    private static void entree(Node n, int delaiMs) {
        n.setOpacity(0);
        n.setTranslateY(14);
        FadeTransition f = new FadeTransition(Duration.millis(420), n);
        f.setToValue(1);
        f.setDelay(Duration.millis(60 + delaiMs));
        TranslateTransition t = new TranslateTransition(Duration.millis(520), n);
        t.setToY(0);
        t.setDelay(Duration.millis(60 + delaiMs));
        t.setInterpolator(Interpolator.SPLINE(0.22, 1, 0.36, 1));
        f.play();
        t.play();
    }

    private static void survolSouleve(Node n) {
        n.hoverProperty().addListener((o, a, dessus) -> {
            TranslateTransition t = new TranslateTransition(Duration.millis(180), n);
            t.setToY(dessus ? -3 : 0);
            t.play();
        });
    }
}
