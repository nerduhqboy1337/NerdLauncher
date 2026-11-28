package fr.nylerp.launcher.ui.nerd;

import fr.nylerp.launcher.auth.Account;
import fr.nylerp.launcher.auth.AuthErrorExplainer;
import fr.nylerp.launcher.auth.MicrosoftAuth;
import fr.nylerp.launcher.auth.OfflineAuth;
import fr.nylerp.launcher.config.Constants;
import fr.nylerp.launcher.ui.Icons;
import fr.nylerp.launcher.ui.NyleErrorDialog;
import fr.nylerp.launcher.ui.kit.ChromeFenetre;
import fr.nylerp.launcher.update.SelfUpdater;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * Écran de connexion : à gauche la marque et le serveur, à droite une carte avec deux chemins —
 * compte Microsoft (connexion embarquée {@link MicrosoftAuth#loginWithWebview()}) ou pseudo
 * hors-ligne ({@link OfflineAuth#login(String)} : 3 à 16 caractères, lettres, chiffres, _).
 * En mode « Ajouter un compte » ({@code surRetour} non nul) un bouton Retour ramène à l'accueil.
 */
public final class Connexion extends StackPane {

    private final Consumer<Account> surConnexion;
    private final Button boutonMicrosoft;
    private final TextField champPseudo = new TextField();
    private final Button boutonPseudo;
    private final Label message = Ui.label("", "nerd-erreur");
    private final Canvas fond = new Canvas();

    public Connexion(Consumer<Account> surConnexion, Runnable surRetour) {
        this.surConnexion = surConnexion;
        setStyle("-fx-background-color: #0b0b0d;");
        boolean ajout = surRetour != null;

        Pane calque = new Pane(fond);
        fond.widthProperty().bind(calque.widthProperty());
        fond.heightProperty().bind(calque.heightProperty());
        fond.widthProperty().addListener(o -> peindre());
        fond.heightProperty().addListener(o -> peindre());
        calque.setMouseTransparent(true);

        // ── Gauche : marque + serveur ──
        VBox logo = Ui.logoGrand(92);
        Text a = Ui.texte("Le launcher du serveur ", Ui.police("SemiBold", 17), Ui.TEXTE_2);
        Text b = Ui.texteOr(Constants.SERVER_NAME, Ui.police("Bold", 17));
        TextFlow accroche = new TextFlow(a, b);
        accroche.setMaxWidth(420);
        Label points = Ui.label("•  Modpack NeoForge " + Constants.MC_VERSION + " installé et mis à jour tout seul\n"
                + "•  Connexion directe au serveur\n•  Jusqu'à 3 comptes", "nerd-texte");
        points.setLineSpacing(6);
        VBox gauche = new VBox(26, logo, accroche, points);
        gauche.setAlignment(Pos.CENTER_LEFT);
        gauche.setMaxWidth(470);

        // ── Droite : carte de connexion ──
        Label titre = Ui.label(ajout ? "Ajouter un compte" : "Connexion", "nerd-titre");
        Label sous = Ui.label("Choisis comment tu joues à Minecraft.", "nerd-texte");

        boutonMicrosoft = new Button("Se connecter avec Microsoft");
        boutonMicrosoft.getStyleClass().add("bouton-or");
        boutonMicrosoft.setGraphic(Icons.microsoftLogo(16));
        boutonMicrosoft.setGraphicTextGap(12);
        boutonMicrosoft.setMaxWidth(Double.MAX_VALUE);
        boutonMicrosoft.setPrefHeight(46);
        boutonMicrosoft.setId("bouton-microsoft");
        boutonMicrosoft.setOnAction(e -> connexionMicrosoft());
        Label aideMs = Ui.label("Tu as acheté Minecraft : ton skin et ton pseudo officiels.", "nerd-aide");
        aideMs.setWrapText(true);

        Region l1 = Ui.separateur(), l2 = Ui.separateur();
        HBox.setHgrow(l1, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(l2, javafx.scene.layout.Priority.ALWAYS);
        Label ou = Ui.label("OU", "nerd-aide");
        HBox separation = new HBox(12, l1, ou, l2);
        separation.setAlignment(Pos.CENTER);

        champPseudo.setPromptText("Ton pseudo");
        champPseudo.setId("champ-pseudo");
        champPseudo.setOnAction(e -> connexionPseudo());
        champPseudo.textProperty().addListener((o, x, y) -> message.setText(""));
        boutonPseudo = Ui.bouton("Jouer hors-ligne", "bouton-contour", this::connexionPseudo);
        boutonPseudo.setMaxWidth(Double.MAX_VALUE);
        boutonPseudo.setPrefHeight(44);
        boutonPseudo.setId("bouton-pseudo");
        Label aidePseudo = Ui.label("Sans compte Microsoft : juste un pseudo (3 à 16 caractères).", "nerd-aide");
        aidePseudo.setWrapText(true);
        message.setWrapText(true);
        message.managedProperty().bind(message.textProperty().isNotEmpty());

        VBox carte = new VBox(14, titre, sous, boutonMicrosoft, aideMs, separation, champPseudo, boutonPseudo, aidePseudo, message);
        VBox.setMargin(boutonMicrosoft, new Insets(10, 0, 0, 0));
        VBox.setMargin(separation, new Insets(8, 0, 8, 0));
        carte.getStyleClass().add("nerd-carte");
        carte.setStyle("-fx-background-color: rgba(18,18,21,0.94); -fx-border-color: rgba(255,215,0,0.22);");
        carte.setPadding(new Insets(30, 32, 30, 32));
        carte.setPrefWidth(400);
        carte.setMaxWidth(400);
        carte.setMaxHeight(Region.USE_PREF_SIZE);

        HBox colonnes = new HBox(70, gauche, carte);
        colonnes.setAlignment(Pos.CENTER);
        colonnes.setPadding(new Insets(ChromeFenetre.hauteurBarre(), 40, 0, 40));

        Label version = Ui.label("v" + SelfUpdater.installedVersion(), "nerd-aide");
        StackPane.setAlignment(version, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(version, new Insets(0, 18, 12, 0));

        getChildren().addAll(calque, colonnes, version);

        if (ajout) {
            Button retour = Ui.bouton("Retour", "bouton-fantome", Ui.ICONE_RETOUR, Ui.TEXTE_2, surRetour);
            retour.setId("retour-accueil");
            StackPane.setAlignment(retour, Pos.TOP_LEFT);
            StackPane.setMargin(retour, new Insets(ChromeFenetre.hauteurBarre() + 8, 0, 0, 18));
            getChildren().add(retour);
        }

        entree(gauche, 0);
        entree(carte, 110);
    }

    // ── Microsoft : flux embarqué inchangé ──────────────────────────────────────────────────

    private void connexionMicrosoft() {
        boutonMicrosoft.setDisable(true);
        boutonPseudo.setDisable(true);
        boutonMicrosoft.setText("Connexion…");
        MicrosoftAuth.loginWithWebview().whenComplete((acc, err) -> Platform.runLater(() -> {
            boutonMicrosoft.setDisable(false);
            boutonPseudo.setDisable(false);
            boutonMicrosoft.setText("Se connecter avec Microsoft");
            if (err != null) {
                Throwable c = err.getCause() != null ? err.getCause() : err;
                String m = c.getMessage() != null ? c.getMessage() : c.toString();
                String low = m.toLowerCase();
                // Fenêtre fermée par le joueur : annulation, pas une erreur.
                if (low.contains("closed") || low.contains("cancel") || low.contains("annul") || low.contains("aborted")) return;
                var explique = AuthErrorExplainer.explain(m);
                NyleErrorDialog.show(explique.title(), explique.message(), explique.steps(), explique.technical());
            } else {
                surConnexion.accept(acc);
            }
        }));
    }

    // ── Hors-ligne ──────────────────────────────────────────────────────────────────────────

    private void connexionPseudo() {
        Account compte;
        try {
            compte = OfflineAuth.login(champPseudo.getText());
        } catch (IllegalArgumentException ex) {
            message.setText("Pseudo invalide : 3 à 16 caractères, lettres, chiffres ou _.");
            champPseudo.requestFocus();
            return;
        }
        surConnexion.accept(compte);
    }

    // ── Décor ───────────────────────────────────────────────────────────────────────────────

    private void peindre() {
        double w = fond.getWidth(), h = fond.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext g = fond.getGraphicsContext2D();
        g.setFill(Color.web("#0b0b0d"));
        g.fillRect(0, 0, w, h);
        g.setFill(new RadialGradient(0, 0, w * 0.22, h * 0.45, w * 0.55, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 200, 0, 0.13)), new Stop(0.5, Color.rgb(255, 170, 0, 0.04)), new Stop(1, Color.TRANSPARENT)));
        g.fillRect(0, 0, w, h);
        double pas = 24;
        for (double y = pas; y < h; y += pas) {
            for (double x = pas; x < w; x += pas) {
                double dx = (x / w) - 0.22, dy = (y / h) - 0.45;
                double a = 0.02 + 0.07 * Math.max(0, 1 - Math.sqrt(dx * dx + dy * dy) * 1.8);
                g.setFill(Color.rgb(255, 230, 150, a));
                g.fillRect(x, y, 1.6, 1.6);
            }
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
}
