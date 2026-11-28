package fr.nylerp.launcher.ui.nerd;

import fr.nylerp.launcher.config.AppPaths;
import fr.nylerp.launcher.config.Constants;
import fr.nylerp.launcher.config.Settings;
import fr.nylerp.launcher.fond.Fond;
import fr.nylerp.launcher.jeu.LanceurJeu;
import fr.nylerp.launcher.launch.MinecraftLauncher;
import fr.nylerp.launcher.ui.kit.ChromeFenetre;
import fr.nylerp.launcher.update.SelfUpdater;
import fr.nylerp.launcher.util.Downloader;
import fr.nylerp.launcher.util.SystemRam;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Paramètres du launcher : mémoire, jeu (connexion directe, fenêtre, arguments JVM), comportement
 * du launcher (barre système, démarrage avec le système), modpack (source du manifeste, resynchro,
 * réinstallation de NeoForge), dossiers, et à propos. Chaque réglage est enregistré dès qu'il change.
 */
public final class Parametres extends StackPane {

    private final Settings reglages = Settings.get();
    private final LanceurJeu lanceur;
    private final StackPane contenu = new StackPane();
    private final List<Button> onglets = new ArrayList<>();

    public Parametres(LanceurJeu lanceur, Runnable surRetour) {
        this.lanceur = lanceur;
        setStyle("-fx-background-color: #0b0b0d;");

        // ── Colonne de navigation ──
        Button retour = Ui.bouton("Retour", "bouton-fantome", Ui.ICONE_RETOUR, Ui.TEXTE_2, surRetour);
        retour.setStyle("-fx-padding: 8 14 8 8;");
        Label titre = Ui.label("Paramètres", "nerd-titre");
        VBox nav = new VBox(4);
        nav.getChildren().addAll(retour, titre);
        VBox.setMargin(titre, new Insets(10, 0, 16, 6));

        ajouterOnglet(nav, "Mémoire", Ui.ICONE_MEMOIRE, this::pageMemoire);
        ajouterOnglet(nav, "Jeu", Ui.ICONE_MANETTE, this::pageJeu);
        ajouterOnglet(nav, "Launcher", Ui.ICONE_FENETRE, this::pageLauncher);
        ajouterOnglet(nav, "Modpack", Ui.ICONE_PAQUET, this::pageModpack);
        ajouterOnglet(nav, "Dépannage", Ui.ICONE_OUTIL, this::pageDepannage);
        ajouterOnglet(nav, "À propos", Ui.ICONE_INFO, this::pageAPropos);

        nav.setPadding(new Insets(ChromeFenetre.hauteurBarre() + 8, 18, 24, 22));
        nav.setPrefWidth(250);
        nav.setMinWidth(250);
        nav.setStyle("-fx-background-color: #0e0e11; -fx-border-color: transparent #1f1f25 transparent transparent; -fx-border-width: 0 1 0 0;");

        contenu.setPadding(new Insets(ChromeFenetre.hauteurBarre() + 22, 0, 0, 0));
        HBox.setHgrow(contenu, Priority.ALWAYS);
        HBox racine = new HBox(nav, contenu);
        getChildren().add(racine);

        choisir(0);
    }

    private interface Page { Node construire(); }

    private void ajouterOnglet(VBox nav, String nom, String icone, Page page) {
        Button b = new Button(nom);
        b.getStyleClass().add("nav-item");
        b.setMaxWidth(Double.MAX_VALUE);
        int index = onglets.size();
        b.setUserData(page);
        b.setGraphic(Ui.icone(icone, 18, Ui.TEXTE_2));
        b.setOnAction(e -> choisir(index));
        onglets.add(b);
        nav.getChildren().add(b);
    }

    private void choisir(int index) {
        for (int i = 0; i < onglets.size(); i++) {
            Button b = onglets.get(i);
            boolean actif = i == index;
            b.getStyleClass().remove("actif");
            if (actif) b.getStyleClass().add("actif");
            String dessin = switch (i) {
                case 0 -> Ui.ICONE_MEMOIRE; case 1 -> Ui.ICONE_MANETTE; case 2 -> Ui.ICONE_FENETRE;
                case 3 -> Ui.ICONE_PAQUET; case 4 -> Ui.ICONE_OUTIL; default -> Ui.ICONE_INFO;
            };
            b.setGraphic(Ui.icone(dessin, 18, actif ? Ui.OR : Ui.TEXTE_2));
        }
        Node page = ((Page) onglets.get(index).getUserData()).construire();
        ScrollPane defile = new ScrollPane(page);
        defile.setFitToWidth(true);
        defile.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contenu.getChildren().setAll(defile);
    }

    private VBox page(String titre, String sousTitre) {
        Label t = Ui.label(titre, "nerd-titre");
        t.setStyle("-fx-font-size: 24px;");
        Label s = Ui.label(sousTitre, "nerd-texte");
        s.setWrapText(true);
        VBox v = new VBox(6, t, s);
        v.setPadding(new Insets(0, 44, 36, 40));
        v.setMaxWidth(760);
        return v;
    }

    private VBox carte(Node... lignes) {
        VBox c = new VBox(16);
        c.getStyleClass().add("nerd-carte");
        c.setPadding(new Insets(18, 20, 18, 20));
        for (int i = 0; i < lignes.length; i++) {
            if (i > 0) c.getChildren().add(Ui.separateur());
            c.getChildren().add(lignes[i]);
        }
        VBox.setMargin(c, new Insets(16, 0, 0, 0));
        return c;
    }

    private void enregistrer() { reglages.save(); }

    // ── Mémoire ───────────────────────────────────────────────────────────────────────────────

    private Node pageMemoire() {
        VBox p = page("Mémoire", "Quantité de mémoire vive (RAM) réservée à Minecraft. Un modpack NeoForge "
                + "a besoin de 4 à 6 Go ; trop de mémoire n'accélère pas le jeu.");
        long physique = SystemRam.totalMb();
        String ram = physique > 0 ? String.format(Locale.FRANCE, "%.1f Go", physique / 1024.0) : "inconnue";

        Ui.Bascule auto = new Ui.Bascule(reglages.ramAuto);
        Label valeurAuto = Ui.label("", "nerd-aide");

        int maxGo = physique > 0 ? (int) Math.max(4, Math.min(32, Math.floor((physique - 1024) / 1024.0))) : 16;
        Slider curseur = new Slider(2, maxGo, Math.max(2, Math.min(maxGo, reglages.ramMb / 1024.0)));
        curseur.setMajorTickUnit(2);
        curseur.setMinorTickCount(3);
        curseur.setBlockIncrement(0.5);
        curseur.setSnapToTicks(true);
        curseur.setShowTickLabels(true);
        curseur.setPrefWidth(420);
        Label valeur = Ui.label("", "nerd-section");
        valeur.setStyle("-fx-text-fill: #FFD700;");
        valeur.setMinWidth(70);

        Runnable maj = () -> {
            int demande = reglages.requestedRamMb(physique);
            int effectif = MinecraftLauncher.clampHeapMb(demande, physique);
            valeurAuto.setText("RAM du PC : " + ram + "  ·  allouée au jeu : " + go(effectif));
            valeur.setText(go((int) Math.round(curseur.getValue() * 1024)));
            curseur.setDisable(reglages.ramAuto);
        };
        auto.valeurProperty().addListener((o, a, v) -> { reglages.ramAuto = v; enregistrer(); maj.run(); });
        curseur.valueProperty().addListener((o, a, v) -> {
            reglages.ramMb = (int) Math.round(v.doubleValue() * 2) * 512;
            enregistrer();
            maj.run();
        });
        maj.run();

        HBox ligneCurseur = new HBox(16, curseur, valeur);
        ligneCurseur.setAlignment(Pos.CENTER_LEFT);
        VBox manuel = new VBox(10, Ui.label("Mémoire manuelle", "nerd-libelle"), ligneCurseur,
                Ui.label("Le launcher garde toujours 2 Go pour le système : la valeur réelle peut être plus basse.", "nerd-aide"));

        p.getChildren().add(carte(
                Ui.ligneReglage("Mémoire automatique", "Choisie selon la RAM du PC (6 Go dès 16 Go de RAM).", auto),
                valeurAuto,
                manuel));
        return p;
    }

    private static String go(int mo) {
        double g = mo / 1024.0;
        return (g == Math.floor(g) ? String.format(Locale.FRANCE, "%.0f Go", g) : String.format(Locale.FRANCE, "%.1f Go", g));
    }

    // ── Jeu ───────────────────────────────────────────────────────────────────────────────────

    private Node pageJeu() {
        VBox p = page("Jeu", "Comment Minecraft démarre quand tu cliques sur Jouer.");

        Ui.Bascule rejoindre = new Ui.Bascule(reglages.rejoindreServeur);
        rejoindre.valeurProperty().addListener((o, a, v) -> { reglages.rejoindreServeur = v; enregistrer(); });
        Ui.Bascule plein = new Ui.Bascule(reglages.jeuPleinEcran);
        plein.valeurProperty().addListener((o, a, v) -> { reglages.jeuPleinEcran = v; enregistrer(); });

        TextField largeur = champNombre(reglages.jeuLargeur, "Largeur");
        TextField hauteur = champNombre(reglages.jeuHauteur, "Hauteur");
        Label erreurTaille = Ui.label("", "nerd-erreur");
        erreurTaille.managedProperty().bind(erreurTaille.textProperty().isNotEmpty());
        Runnable tailles = () -> {
            int l = lireEntier(largeur.getText()), h = lireEntier(hauteur.getText());
            boolean vide = largeur.getText().isBlank() && hauteur.getText().isBlank();
            if (vide) { reglages.jeuLargeur = 0; reglages.jeuHauteur = 0; erreurTaille.setText(""); enregistrer(); return; }
            if (l < 640 || h < 360 || l > 7680 || h > 4320) { erreurTaille.setText("Entre 640 × 360 et 7680 × 4320."); return; }
            erreurTaille.setText("");
            reglages.jeuLargeur = l;
            reglages.jeuHauteur = h;
            enregistrer();
        };
        largeur.textProperty().addListener((o, a, v) -> tailles.run());
        hauteur.textProperty().addListener((o, a, v) -> tailles.run());
        Label fois = Ui.label("×", "nerd-texte");
        Button defaut = Ui.bouton("Par défaut", "bouton-fantome", () -> { largeur.setText(""); hauteur.setText(""); });
        HBox ligneTaille = new HBox(10, largeur, fois, hauteur, defaut);
        ligneTaille.setAlignment(Pos.CENTER_LEFT);
        VBox taille = new VBox(8, Ui.label("Taille de la fenêtre du jeu", "nerd-libelle"),
                Ui.label("Vide = taille par défaut de Minecraft (854 × 480).", "nerd-aide"), ligneTaille, erreurTaille);

        TextField jvm = new TextField(reglages.jvmArgsSupplementaires);
        jvm.setPromptText("ex. -XX:+UseZGC -Dfml.earlyprogresswindow=false");
        jvm.textProperty().addListener((o, a, v) -> { reglages.jvmArgsSupplementaires = v == null ? "" : v.trim(); enregistrer(); });
        VBox argsJvm = new VBox(8, Ui.label("Arguments JVM supplémentaires", "nerd-libelle"),
                Ui.label("Pour joueurs avertis. Ajoutés après ceux du launcher.", "nerd-aide"), jvm);

        p.getChildren().add(carte(
                Ui.ligneReglage("Rejoindre " + Constants.SERVER_NAME + " directement",
                        "Le jeu se connecte à " + Constants.serverAddress() + " dès le menu principal.", rejoindre),
                Ui.ligneReglage("Plein écran", "Démarrer Minecraft en plein écran.", plein),
                taille,
                argsJvm));
        return p;
    }

    private static TextField champNombre(int valeur, String invite) {
        TextField t = new TextField(valeur > 0 ? String.valueOf(valeur) : "");
        t.setPromptText(invite);
        t.setPrefWidth(110);
        t.setTextFormatter(new javafx.scene.control.TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,4}") ? c : null));
        return t;
    }

    private static int lireEntier(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    // ── Launcher ──────────────────────────────────────────────────────────────────────────────

    private Node pageLauncher() {
        VBox p = page("Launcher", "Ce que fait le launcher quand tu le fermes ou quand le jeu démarre.");
        Ui.Bascule fermer = new Ui.Bascule(reglages.closeOnLaunch);
        fermer.valeurProperty().addListener((o, a, v) -> { reglages.closeOnLaunch = v; enregistrer(); });
        Ui.Bascule fond = new Ui.Bascule(reglages.fondActif);
        fond.valeurProperty().addListener((o, a, v) -> { reglages.fondActif = v; enregistrer(); Fond.appliquerReglages(); });
        Ui.Bascule demarrage = new Ui.Bascule(reglages.demarrageAuto);
        demarrage.valeurProperty().addListener((o, a, v) -> { reglages.demarrageAuto = v; enregistrer(); Fond.appliquerReglages(); });

        p.getChildren().add(carte(
                Ui.ligneReglage("Ranger le launcher au lancement du jeu",
                        "La fenêtre se ferme quelques secondes après le démarrage de Minecraft.", fermer),
                Ui.ligneReglage("Garder dans la barre système",
                        "Fermer la fenêtre la range près de l'horloge au lieu de quitter.", fond),
                Ui.ligneReglage("Démarrer avec l'ordinateur",
                        "Le launcher se lance discrètement dans la barre système à l'ouverture de session.", demarrage)));
        return p;
    }

    // ── Modpack ───────────────────────────────────────────────────────────────────────────────

    private Node pageModpack() {
        VBox p = page("Modpack", "D'où vient le modpack et comment le remettre en état.");

        TextField url = new TextField(reglages.manifestUrl);
        url.setPromptText(Constants.defaultManifestUrl());
        Label resultat = Ui.label("", "nerd-aide");
        resultat.managedProperty().bind(resultat.textProperty().isNotEmpty());
        resultat.setWrapText(true);
        Button tester = Ui.bouton("Tester", "bouton-contour", null);
        Button enregistrerUrl = Ui.bouton("Enregistrer", "bouton-or", null);
        Button defaut = Ui.bouton("Par défaut", "bouton-fantome", null);
        enregistrerUrl.setOnAction(e -> {
            String v = url.getText() == null ? "" : url.getText().trim();
            if (!v.isEmpty() && !v.matches("(?i)^https?://.+")) {
                afficher(resultat, false, "L'adresse doit commencer par http:// ou https://");
                return;
            }
            reglages.manifestUrl = v;
            enregistrer();
            afficher(resultat, true, v.isEmpty() ? "Source par défaut rétablie." : "Source enregistrée.");
            lanceur.apresChangementUnivers();
        });
        defaut.setOnAction(e -> { url.setText(""); enregistrerUrl.fire(); });
        tester.setOnAction(e -> {
            String cible = url.getText() == null || url.getText().isBlank() ? Constants.defaultManifestUrl() : url.getText().trim();
            tester.setDisable(true);
            afficher(resultat, true, "Test en cours…");
            CompletableFuture.supplyAsync(() -> {
                try {
                    String json = Downloader.toStringPatient(cible + (cible.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis(), 20, 1);
                    var o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                    int n = o.has("files") ? o.getAsJsonArray("files").size() : 0;
                    String version = o.has("version") ? o.get("version").getAsString() : "?";
                    String loader = o.has("loader") ? o.getAsJsonObject("loader").get("type").getAsString() + " "
                            + o.getAsJsonObject("loader").get("version").getAsString() : "loader non précisé";
                    return "OK — version " + version + ", " + n + " fichiers, " + loader + ".";
                } catch (Exception ex) {
                    return "ERREUR " + ex.getMessage();
                }
            }).thenAccept(r -> Platform.runLater(() -> {
                tester.setDisable(false);
                afficher(resultat, !r.startsWith("ERREUR"), r.startsWith("ERREUR") ? "Manifeste injoignable ou invalide : " + r.substring(7) : r);
            }));
        });
        HBox.setHgrow(url, Priority.ALWAYS);
        HBox boutons = new HBox(10, tester, defaut, Ui.ressort(), enregistrerUrl);
        boutons.setAlignment(Pos.CENTER_LEFT);
        VBox source = new VBox(10, Ui.label("Source du manifeste", "nerd-libelle"),
                Ui.label("Vide = release « " + Constants.PACK_TAG + " » du dépôt " + Constants.PACK_REPO
                        + ". Mets une URL http(s) pour un pack hébergé ailleurs (sur le serveur, par exemple).", "nerd-aide"),
                url, boutons, resultat);
        ((Label) source.getChildren().get(1)).setWrapText(true);

        Label infoResync = Ui.label("", "nerd-aide");
        infoResync.managedProperty().bind(infoResync.textProperty().isNotEmpty());
        Button resync = Ui.bouton("Revérifier", "bouton-contour", () -> {
            try {
                Files.deleteIfExists(AppPaths.manifestCache());
                Files.deleteIfExists(AppPaths.launcherState().resolve("hashcache.json"));
                lanceur.apresChangementUnivers();
                afficher(infoResync, true, "Chaque fichier sera revérifié au prochain clic sur Jouer / Mettre à jour.");
            } catch (Exception ex) {
                afficher(infoResync, false, "Impossible : " + ex.getMessage());
            }
        });
        VBox ligneResync = new VBox(6, Ui.ligneReglage("Forcer la resynchronisation",
                "Revérifie tous les fichiers du pack et retélécharge ceux qui sont abîmés ou manquants.", resync), infoResync);

        Label infoNeo = Ui.label("", "nerd-aide");
        infoNeo.managedProperty().bind(infoNeo.textProperty().isNotEmpty());
        Button reinstaller = Ui.bouton("Réinstaller", "bouton-contour", () -> {
            try {
                Path versions = AppPaths.minecraftDir().resolve("versions");
                int n = 0;
                if (Files.isDirectory(versions)) {
                    try (Stream<Path> s = Files.list(versions)) {
                        for (Path d : s.filter(x -> x.getFileName().toString().startsWith("neoforge-")).toList()) {
                            supprimerDossier(d);
                            n++;
                        }
                    }
                }
                afficher(infoNeo, true, n == 0 ? "NeoForge n'était pas encore installé." : "NeoForge sera réinstallé au prochain lancement.");
            } catch (Exception ex) {
                afficher(infoNeo, false, "Impossible : " + ex.getMessage());
            }
        });
        VBox ligneNeo = new VBox(6, Ui.ligneReglage("Réinstaller NeoForge",
                "Relance l'installeur officiel NeoForge " + Constants.NEOFORGE_VERSION + " au prochain clic sur Jouer.", reinstaller), infoNeo);

        p.getChildren().addAll(carte(source), carte(ligneResync, ligneNeo));
        return p;
    }

    private static void afficher(Label l, boolean ok, String texte) {
        l.getStyleClass().removeAll("nerd-aide", "nerd-ok", "nerd-erreur");
        l.getStyleClass().add(ok ? "nerd-ok" : "nerd-erreur");
        l.setText(texte);
    }

    private static void supprimerDossier(Path d) throws java.io.IOException {
        try (Stream<Path> s = Files.walk(d)) {
            for (Path x : s.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(x);
        }
    }

    // ── Dépannage ─────────────────────────────────────────────────────────────────────────────

    private Node pageDepannage() {
        VBox p = page("Dépannage", "Les dossiers utiles quand quelque chose ne va pas.");
        p.getChildren().add(carte(
                ligneDossier("Dossier du jeu", "Sauvegardes, captures d'écran, options, mods.", AppPaths.gameDir()),
                ligneDossier("Mods", "Les mods du pack (et ceux que tu ajoutes toi-même).", AppPaths.modsDir()),
                ligneDossier("Journaux", "launcher.log, minecraft.log et rapports de plantage — à envoyer au staff en cas de souci.", AppPaths.logsDir())));

        Label info = Ui.label("", "nerd-aide");
        info.managedProperty().bind(info.textProperty().isNotEmpty());
        Button reinit = Ui.bouton("Réinitialiser", "bouton-danger", null);
        final boolean[] confirme = {false};
        reinit.setOnAction(e -> {
            if (!confirme[0]) { confirme[0] = true; reinit.setText("Confirmer"); return; }
            Settings.reinitialiser();
            Fond.appliquerReglages();
            afficher(info, true, "Paramètres remis par défaut. Rouvre les paramètres pour les voir à jour.");
            reinit.setDisable(true);
        });
        p.getChildren().add(carte(new VBox(6, Ui.ligneReglage("Réinitialiser les paramètres",
                "Remet tous les réglages du launcher par défaut. Tes comptes et ton jeu ne sont pas touchés.", reinit), info)));
        return p;
    }

    private Node ligneDossier(String titre, String aide, Path dossier) {
        Button ouvrir = Ui.bouton("Ouvrir", "bouton-contour", Ui.ICONE_DOSSIER, Ui.OR, () -> Ui.ouvrirDossier(dossier));
        HBox l = Ui.ligneReglage(titre, aide, ouvrir);
        Ui.infobulle(ouvrir, dossier.toString());
        return l;
    }

    // ── À propos ──────────────────────────────────────────────────────────────────────────────

    private Node pageAPropos() {
        VBox p = page("À propos", "Le launcher officiel du serveur " + Constants.SERVER_NAME + ".");
        VBox logo = Ui.logoGrand(78);
        VBox infos = new VBox(8,
                info("Version du launcher", "v" + SelfUpdater.installedVersion()),
                info("Minecraft", Constants.MC_VERSION),
                info("NeoForge", Constants.NEOFORGE_VERSION),
                info("Serveur", Constants.serverAddress()),
                info("Dossier des données", AppPaths.rootDir().toString()));
        Button carte = Ui.bouton("Carte en direct", "bouton-contour", Ui.ICONE_CARTE, Ui.OR, () -> Ui.ouvrirUrl(Constants.MAP_URL));
        Label licence = Ui.label("Fork de NyleLauncher, sous licence MIT. Logo : emoji « nerd face » de Twemoji (Twitter), sous licence CC-BY 4.0.", "nerd-aide");
        licence.setWrapText(true);
        VBox c = carte(logo, infos, new HBox(10, carte), licence);
        p.getChildren().add(c);
        return p;
    }

    private static HBox info(String cle, String valeur) {
        Label k = Ui.label(cle, "nerd-aide");
        k.setMinWidth(180);
        Label v = Ui.label(valeur, "nerd-libelle");
        v.setStyle("-fx-font-size: 13px;");
        HBox h = new HBox(12, k, v);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
}
