package fr.nylerp.launcher.config;

/**
 * Constantes du fork Nerd Launcher (serveur Nerds Nations).
 *
 * <p>Le fork n'a qu'un seul « univers » : un serveur, un pack, un dossier de jeu. Les accesseurs
 * {@link #serverHost()}, {@link #serverPort()} et {@link #packTag()} restent des méthodes pour que
 * les appelants historiques compilent tels quels.
 */
public final class Constants {

    /** true sur un build DEV (voir {@link Channel}). */
    public static final boolean DEV = Channel.isDev();

    public static final String APP_NAME     = DEV ? "Nerd Launcher DEV" : "Nerd Launcher";
    public static final String APP_VERSION  = "1.0.0";
    /** Version du payload affichée dans « À propos » (le bootstrap peut en injecter une autre). */
    public static final String PAYLOAD_VERSION = "1.0.0";

    public static String runningPayloadVersion() {
        String injected = System.getProperty("nyleauth.payloadVersion");
        return (injected != null && !injected.isBlank()) ? injected : PAYLOAD_VERSION;
    }

    public static final String SERVER_NAME  = "Nerds Nations";
    public static final String MC_VERSION   = "1.21.1";
    /** Loader du serveur : NeoForge pour Minecraft 1.21.1. */
    public static final String LOADER       = "neoforge";
    /** Version NeoForge par défaut (le manifeste du pack peut en imposer une autre). */
    public static final String NEOFORGE_VERSION = "21.1.268";

    // ── Serveur de jeu ──────────────────────────────────────────────────────────────────────
    public static final String SERVER_HOST  = "5.180.34.96";
    public static final int    SERVER_PORT  = 10705;
    /** Carte en direct du serveur. */
    public static final String MAP_URL      = "http://5.180.34.96:10706";

    public static String serverHost() { return SERVER_HOST; }
    public static int    serverPort() { return SERVER_PORT; }
    public static String serverAddress() { return SERVER_HOST + ":" + SERVER_PORT; }

    // ── Modpack & mises à jour ──────────────────────────────────────────────────────────────
    /**
     * Dépôt GitHub qui héberge les releases du modpack ({@code pack-latest}) et du launcher
     * ({@code vX.Y.Z}). <b>À remplacer par ton dépôt avant publication.</b> Tant que la valeur
     * contient {@code YOUR-USER}, la recherche de mise à jour du launcher est désactivée.
     */
    public static final String PACK_REPO = "nerduhqboy1337/NerdLauncher";
    /** Tag de la release GitHub qui porte le pack. */
    public static final String PACK_TAG  = "pack-latest";

    public static String packTag() { return PACK_TAG; }

    /** Le dépôt est-il encore le gabarit (pas de vraie publication possible) ? */
    public static boolean depotNonConfigure() { return PACK_REPO.contains("YOUR-USER"); }

    /** URL par défaut du manifeste (release GitHub du dépôt). */
    public static String defaultManifestUrl() {
        return "https://github.com/" + PACK_REPO + "/releases/download/" + PACK_TAG + "/manifest.json";
    }

    /**
     * URL effective du manifeste : celle saisie dans Paramètres → Avancé si elle existe (pack
     * auto-hébergé sur le serveur, par exemple), sinon la release GitHub du dépôt.
     */
    public static String manifestUrl() {
        String perso = Settings.get().manifestUrl;
        return (perso != null && !perso.isBlank()) ? perso.trim() : defaultManifestUrl();
    }

    /** Microsoft Minecraft public client id — used by MultiMC, Prism, etc. */
    public static final String MS_CLIENT_ID = "00000000402b5328";

    private Constants() {}
}
