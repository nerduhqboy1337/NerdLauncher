package fr.nylerp.launcher.net;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.nylerp.launcher.config.Constants;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * État du serveur Nerds Nations, interrogé DIRECTEMENT par le protocole « Server List Ping » de
 * Minecraft (celui de la liste multijoueur) : aucun service tiers, la réponse vient du serveur
 * lui-même. Rafraîchi toutes les 30 s par un fil démon.
 */
public final class ServerStatus {

    /** Résultat d'un ping. {@code enLigne == false} : serveur injoignable. */
    public record Etat(boolean enLigne, int joueurs, int max, String version, long latenceMs) {
        static Etat horsLigne() { return new Etat(false, 0, 0, "", -1); }
    }

    private static final long REFRESH_SECONDS = 30;
    private static final int TIMEOUT_MS = 5000;
    private static final ScheduledExecutorService EXEC = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ServerStatus");
        t.setDaemon(true);
        return t;
    });

    private ServerStatus() {}

    /** Interroge le serveur maintenant puis toutes les 30 s ; {@code cancel} sur le retour arrête. */
    public static ScheduledFuture<?> start(Consumer<Etat> surEtat) {
        return EXEC.scheduleAtFixedRate(() -> surEtat.accept(ping(Constants.serverHost(), Constants.serverPort())),
                0, REFRESH_SECONDS, TimeUnit.SECONDS);
    }

    /** Un ping immédiat, bloquant (au plus ~5 s). */
    public static Etat ping(String hote, int port) {
        long t0 = System.nanoTime();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(hote, port), TIMEOUT_MS);
            s.setSoTimeout(TIMEOUT_MS);
            OutputStream out = s.getOutputStream();
            DataInputStream in = new DataInputStream(s.getInputStream());

            // Handshake : id 0x00, protocole -1 (ping de statut), hôte, port, état suivant 1 (statut)
            ByteArrayOutputStream hs = new ByteArrayOutputStream();
            hs.write(0x00);
            ecrireVarInt(hs, -1);
            byte[] h = hote.getBytes(StandardCharsets.UTF_8);
            ecrireVarInt(hs, h.length);
            hs.write(h);
            hs.write((port >> 8) & 0xFF);
            hs.write(port & 0xFF);
            ecrireVarInt(hs, 1);
            envoyer(out, hs.toByteArray());
            envoyer(out, new byte[]{0x00});            // requête de statut

            lireVarInt(in);                            // longueur du paquet
            int id = lireVarInt(in);
            if (id != 0x00) return Etat.horsLigne();
            int n = lireVarInt(in);
            if (n <= 0 || n > 1 << 21) return Etat.horsLigne();
            byte[] json = new byte[n];
            in.readFully(json);
            long latence = (System.nanoTime() - t0) / 1_000_000;

            JsonObject o = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
            int joueurs = 0, max = 0;
            if (o.has("players") && o.get("players").isJsonObject()) {
                JsonObject p = o.getAsJsonObject("players");
                joueurs = p.has("online") ? p.get("online").getAsInt() : 0;
                max = p.has("max") ? p.get("max").getAsInt() : 0;
            }
            String version = o.has("version") && o.get("version").isJsonObject()
                    && o.getAsJsonObject("version").has("name")
                    ? o.getAsJsonObject("version").get("name").getAsString() : "";
            return new Etat(true, joueurs, max, version, latence);
        } catch (Throwable t) {
            return Etat.horsLigne();
        }
    }

    private static void envoyer(OutputStream out, byte[] paquet) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        ecrireVarInt(b, paquet.length);
        b.write(paquet);
        out.write(b.toByteArray());
        out.flush();
    }

    static void ecrireVarInt(ByteArrayOutputStream out, int valeur) {
        int v = valeur;
        while (true) {
            if ((v & ~0x7F) == 0) { out.write(v); return; }
            out.write((v & 0x7F) | 0x80);
            v >>>= 7;
        }
    }

    static int lireVarInt(DataInputStream in) throws IOException {
        int valeur = 0, decalage = 0;
        while (true) {
            int b = in.readUnsignedByte();
            valeur |= (b & 0x7F) << decalage;
            if ((b & 0x80) == 0) return valeur;
            decalage += 7;
            if (decalage > 35) throw new IOException("VarInt trop long");
        }
    }
}
