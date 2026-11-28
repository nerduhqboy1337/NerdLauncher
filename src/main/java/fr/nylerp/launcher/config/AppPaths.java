package fr.nylerp.launcher.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class AppPaths {

    /** Propriété système qui déplace TOUTES les données du launcher (tests, installation portable). */
    public static final String PROP_RACINE = "nerd.root";

    /** Root folder for all launcher data on the current OS. */
    public static Path rootDir() {
        String force = System.getProperty(PROP_RACINE);
        if (force != null && !force.isBlank()) return ensure(Paths.get(force));
        String os = System.getProperty("os.name").toLowerCase();
        String home = System.getProperty("user.home");
        Path p;
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            p = (appData != null ? Paths.get(appData) : Paths.get(home, "AppData", "Roaming"))
                    .resolve(Constants.APP_NAME);
        } else if (os.contains("mac")) {
            p = Paths.get(home, "Library", "Application Support", Constants.APP_NAME);
        } else {
            String xdg = System.getenv("XDG_DATA_HOME");
            p = (xdg != null ? Paths.get(xdg) : Paths.get(home, ".local", "share"))
                    .resolve(Constants.APP_NAME.toLowerCase().replace(' ', '-'));
        }
        return ensure(p);
    }

    /** Dossier de l'instance Minecraft (mods, config, sauvegardes, options). */
    public static Path gameDir()      { return ensure(rootDir().resolve("game")); }
    public static Path modsDir()      { return ensure(gameDir().resolve("mods")); }
    public static Path configDir()    { return ensure(gameDir().resolve("config")); }
    public static Path resourcePacks(){ return ensure(gameDir().resolve("resourcepacks")); }
    public static Path shaderPacks()  { return ensure(gameDir().resolve("shaderpacks")); }
    /** Runtime Java, Minecraft vanilla et NeoForge (versions, librairies, assets). */
    public static Path minecraftDir() { return ensure(rootDir().resolve("minecraft")); }
    public static Path launcherState(){ return ensure(rootDir().resolve("state")); }
    public static Path sessionFile()  { return launcherState().resolve("session.json"); }
    public static Path settingsFile() { return launcherState().resolve("settings.json"); }
    /** Le manifeste du pack tel qu'appliqué la dernière fois. */
    public static Path manifestCache(){ return launcherState().resolve("manifest.json"); }

    /** Journaux du launcher et du jeu ({@code launcher.log}, {@code minecraft.log}, plantages). */
    public static Path logsDir() {
        String force = System.getProperty(PROP_RACINE);
        if (force != null && !force.isBlank()) return ensure(Paths.get(force, "logs"));
        String os = System.getProperty("os.name").toLowerCase();
        String home = System.getProperty("user.home");
        Path p;
        if (os.contains("mac")) {
            p = Paths.get(home, "Library", "Logs", "NerdLauncher");
        } else if (os.contains("win")) {
            String la = System.getenv("LOCALAPPDATA");
            p = (la != null ? Paths.get(la) : Paths.get(home, "AppData", "Local"))
                    .resolve("NerdLauncher").resolve("Logs");
        } else {
            String xdg = System.getenv("XDG_STATE_HOME");
            p = (xdg != null ? Paths.get(xdg) : Paths.get(home, ".local", "state")).resolve("nerdlauncher");
        }
        return ensure(p);
    }

    private static Path ensure(Path p) {
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    private AppPaths() {}
}
