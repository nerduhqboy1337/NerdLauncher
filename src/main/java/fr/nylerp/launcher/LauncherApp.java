package fr.nylerp.launcher;

import fr.nylerp.launcher.auth.Account;
import fr.nylerp.launcher.auth.AccountStore;
import fr.nylerp.launcher.config.Constants;
import fr.nylerp.launcher.fond.Fond;
import fr.nylerp.launcher.jeu.LanceurJeu;
import fr.nylerp.launcher.ui.kit.ChromeFenetre;
import fr.nylerp.launcher.ui.kit.Jetons;
import fr.nylerp.launcher.ui.nerd.Accueil;
import fr.nylerp.launcher.ui.nerd.Connexion;
import fr.nylerp.launcher.ui.nerd.Marque;
import fr.nylerp.launcher.ui.nerd.Parametres;
import fr.nylerp.launcher.util.CrashReporter;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * L'application Nerd Launcher : une fenêtre sans bordure ({@link ChromeFenetre}, coins arrondis)
 * dont la zone de contenu accueille tour à tour la connexion, l'accueil et les paramètres. La
 * croix, Cmd+W et Alt+F4 passent par {@link Fond} : la fenêtre se range dans la barre système (ou
 * le launcher quitte si l'icône n'existe pas ou si le réglage est coupé).
 */
public class LauncherApp extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(LauncherApp.class);

    /** Taille de référence de la fenêtre (contenu) ; réduite si l'écran est plus petit. */
    public static final double LARGEUR = 1180, HAUTEUR = 700;
    private static final double REM_FENETRE = 20.6136 / 19.2;

    private Stage stage;
    private ChromeFenetre chrome;
    private double echelle = 1;
    private Account account;
    /** Le lancement du jeu (état, progression, bouton) : un seul pour toute la session. */
    private final LanceurJeu lanceur = new LanceurJeu();
    private Accueil accueil;
    private boolean fermetureEnCours;

    @Override
    public void start(Stage stage) {
        loadFonts();
        String installedBs = fr.nylerp.launcher.update.SelfUpdater.installedVersion();
        LOG.info("{} {} — bootstrap {} (min requis {})", Constants.APP_NAME, Constants.APP_VERSION,
                installedBs, fr.nylerp.launcher.update.BrokenBootstrapDialog.MIN_REQUIRED_BOOTSTRAP);
        if (fr.nylerp.launcher.update.BrokenBootstrapDialog.showIfBootstrapTooOld(
                System.getProperty("nyleauth.installedVersion"))) {
            LOG.warn("Bootstrap trop ancien — fenêtre de re-téléchargement");
            return;
        }
        // RAM du PC détectée en tâche de fond (sous Windows elle peut passer par PowerShell, ~1 s).
        Thread ram = new Thread(fr.nylerp.launcher.util.SystemRam::totalMb, "nerd-ram-detect");
        ram.setDaemon(true);
        ram.start();
        CrashReporter.promptIfPending();

        this.stage = stage;
        stage.setTitle(Constants.APP_NAME);
        stage.getIcons().setAll(Marque.iconesFenetre());

        echelle = calculerEchelle();
        Jetons.setEchelle(echelle * REM_FENETRE);
        LOG.info("Fenêtre : échelle {} ({} × {})", String.format("%.3f", echelle),
                Math.round(LARGEUR * echelle), Math.round(HAUTEUR * echelle));
        chrome = ChromeFenetre.installer(stage, null, LARGEUR * echelle, HAUTEUR * echelle);
        chrome.setSurFermer(() -> {
            if (fermetureEnCours) return;
            fermetureEnCours = true;
            try { stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST)); }
            finally { fermetureEnCours = false; }
        });

        Fond.surMasquage(() -> { if (accueil != null) accueil.suspendre(); });
        Fond.surAffichage(() -> { if (accueil != null) accueil.reprendre(); });
        Fond.surNavigation(cible -> {
            if ("reglages".equalsIgnoreCase(cible) && account != null) showSettings();
        });

        lanceur.demarrerVerifications();

        // Mode fond (démarrage automatique) : icône de barre seulement, interface construite à la
        // première ouverture. Sinon : démarrage habituel.
        if (Fond.installer(stage, this::construireEtAfficher)) return;
        construireEtAfficher();
    }

    /** L'échelle qui fait tenir la fenêtre (ombre comprise) dans l'écran principal, sans jamais agrandir. */
    private static double calculerEchelle() {
        try {
            Rectangle2D vb = Screen.getPrimary().getVisualBounds();
            double marge = 2 * ChromeFenetre.MARGE + 24;
            return Math.max(0.6, Math.min(1.0, Math.min((vb.getWidth() - marge) / LARGEUR, (vb.getHeight() - marge) / HAUTEUR)));
        } catch (Throwable t) {
            return 1.0;
        }
    }

    private void construireEtAfficher() {
        Account saved = AccountStore.active();
        if (saved != null) {
            LOG.info("Session reprise pour {} ({})", saved.username(), saved.type());
            this.account = saved;
            nouvelAccueil(saved);
            silentRefresh(saved);
        } else {
            showLogin();
        }
        stage.show();
        stage.centerOnScreen();
    }

    /** Rafraîchit en fond le jeton Microsoft (rien pour un compte hors-ligne). Jeton révoqué : le
     *  compte est retiré ; échec passager : le jeton en cache est gardé. */
    private void silentRefresh(Account acc) {
        if (acc.type() != Account.Type.MICROSOFT || acc.refreshToken() == null) return;
        fr.nylerp.launcher.auth.MicrosoftAuth.refresh(acc.refreshToken())
                .whenComplete((refreshed, err) -> Platform.runLater(() -> {
                    if (err != null) {
                        String msg = err.toString();
                        if (msg.contains("invalid_grant") || msg.contains("expired") || msg.contains("revoked")) {
                            LOG.warn("Jeton Microsoft refusé — compte retiré : {}", msg);
                            if (account != null && !account.isOffline()
                                    && acc.uuid() != null && acc.uuid().equals(account.uuid())) {
                                onLogout();
                            }
                        } else {
                            LOG.warn("Rafraîchissement Microsoft échoué (jeton en cache gardé) : {}", msg);
                        }
                    } else {
                        LOG.info("Jeton Microsoft rafraîchi pour {}", refreshed.username());
                        AccountStore.updateActive(refreshed);
                        this.account = refreshed;
                    }
                }));
    }

    public void showLogin() {
        libererAccueil();
        show(new Connexion(this::onAuthenticated, null));
    }

    /** « Ajouter un compte » : connexion avec un bouton Retour vers l'accueil. */
    public void showAddAccount() {
        show(new Connexion(this::onAuthenticated, () -> {
            if (account != null && accueil != null) show(accueil);
            else showLogin();
        }));
    }

    public void onAuthenticated(Account compte) {
        if (!AccountStore.addAndActivate(compte)) {
            Alert a = new Alert(Alert.AlertType.WARNING,
                    "Tu as déjà " + AccountStore.MAX_ACCOUNTS + " comptes enregistrés. Retire un compte avant d'en ajouter un nouveau.");
            a.setTitle("Comptes");
            a.setHeaderText(null);
            a.showAndWait();
            return;
        }
        this.account = AccountStore.active();
        nouvelAccueil(this.account);
    }

    /** Passe à un autre compte enregistré (menu des comptes). */
    public void switchAccount(Account target) {
        AccountStore.setActive(target);
        this.account = AccountStore.active();
        nouvelAccueil(this.account);
        silentRefresh(this.account);
    }

    public void showSettings() {
        if (accueil != null) accueil.suspendre();
        show(new Parametres(lanceur, () -> {
            if (account == null) { showLogin(); return; }
            if (accueil == null) nouvelAccueil(account);
            else { show(accueil); accueil.reprendre(); }
        }));
    }

    /** « Se déconnecter » : retire le compte ACTIF ; s'il en reste, le premier prend la main. */
    public void onLogout() {
        AccountStore.removeActive();
        Account next = AccountStore.active();
        if (next != null) {
            this.account = next;
            nouvelAccueil(next);
        } else {
            this.account = null;
            showLogin();
        }
    }

    private void nouvelAccueil(Account compte) {
        libererAccueil();
        accueil = new Accueil(compte, lanceur, new Accueil.Actions() {
            @Override public void parametres() { showSettings(); }
            @Override public void changerCompte(Account a) { switchAccount(a); }
            @Override public void ajouterCompte() { showAddAccount(); }
            @Override public void deconnexion() { onLogout(); }
        });
        show(accueil);
    }

    private void libererAccueil() {
        if (accueil != null) accueil.liberer();
        accueil = null;
    }

    /** Remplace l'écran ; les éléments de l'accueil ne vivent dans la barre que quand il est affiché. */
    private void show(Parent root) {
        var barre = chrome.getBarre().getChildren();
        barre.removeIf(n -> n.getProperties().containsKey("accueil"));
        chrome.setContenu(root);
        if (root instanceof Accueil a) {
            var g = a.barreGauche();
            var d = a.barreDroite();
            g.getProperties().put("accueil", true);
            d.getProperties().put("accueil", true);
            barre.add(0, g);
            // juste après la poignée, avant réduire / fermer
            barre.add(barre.size() - 2, d);
        }
    }

    public static void loadFonts() {
        String[] files = {
                "Montserrat-Regular.ttf",
                "Montserrat-Medium.ttf",
                "Montserrat-SemiBold.ttf",
                "Montserrat-Bold.ttf",
                "Montserrat-Black.ttf"
        };
        for (String f : files) {
            try {
                javafx.scene.text.Font font = javafx.scene.text.Font.loadFont(
                        LauncherApp.class.getResourceAsStream("/fonts/" + f), 14);
                if (font == null) LOG.warn("Font.loadFont returned null for {}", f);
            } catch (Exception e) {
                LOG.warn("Could not load font {}: {}", f, e.toString());
            }
        }
    }
}
