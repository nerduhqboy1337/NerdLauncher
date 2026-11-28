package fr.nylerp.launcher.ui.nerd;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * La marque Nerd Launcher : le visage à lunettes de {@code /images/logo.png} (emoji 🤓 de Twemoji,
 * CC-BY 4.0). Réduite à la taille demandée, elle sert partout : logo de l'interface, icône de la
 * fenêtre, icône de la barre système, et {@link #main(String[])} en tire les icônes des
 * installeurs ({@code app_icon.png/.ico/.icns}).
 */
public final class Marque {

    private static final Logger LOG = LoggerFactory.getLogger(Marque.class);
    private static volatile BufferedImage source;

    private Marque() { }

    private static BufferedImage source() {
        BufferedImage s = source;
        if (s != null) return s;
        synchronized (Marque.class) {
            if (source != null) return source;
            try (InputStream in = Marque.class.getResourceAsStream("/images/logo.png")) {
                BufferedImage lu = in == null ? null : ImageIO.read(in);
                if (lu == null) throw new IOException("/images/logo.png introuvable");
                BufferedImage argb = new BufferedImage(lu.getWidth(), lu.getHeight(), BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = argb.createGraphics();
                g.drawImage(lu, 0, 0, null);
                g.dispose();
                source = argb;
            } catch (IOException e) {
                LOG.warn("Logo illisible : {}", e.toString());
                source = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            }
            return source;
        }
    }

    /** La marque en image AWT carrée de {@code taille} pixels (fond transparent autour). Réduite
     *  par moitiés successives puis en bicubique : une seule réduction de 1024 à 16 px crénelerait
     *  les lunettes. */
    public static BufferedImage dessiner(int taille) {
        BufferedImage img = source();
        int cote = img.getWidth();
        while (cote / 2 >= taille && cote / 2 >= 1) {
            cote /= 2;
            img = redimensionner(img, cote);
        }
        return img.getWidth() == taille ? copie(img) : redimensionner(img, taille);
    }

    private static BufferedImage redimensionner(BufferedImage src, int taille) {
        BufferedImage out = new BufferedImage(taille, taille, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(src, 0, 0, taille, taille, null);
        g.dispose();
        return out;
    }

    /** L'image source est partagée : les appelants (gabarit macOS…) peuvent modifier leur copie. */
    private static BufferedImage copie(BufferedImage src) {
        return redimensionner(src, src.getWidth());
    }

    /** La marque en image JavaFX. */
    public static Image fx(int taille) {
        return SwingFXUtils.toFXImage(dessiner(taille), null);
    }

    /** Icônes de fenêtre, de la plus petite à la plus grande : le système choisit la plus proche. */
    public static List<Image> iconesFenetre() {
        List<Image> l = new ArrayList<>();
        for (int t : new int[]{16, 24, 32, 48, 64, 128, 256}) l.add(fx(t));
        return l;
    }

    // ── Génération des icônes d'installeur ─────────────────────────────────────────────────────────

    /**
     * Écrit {@code app_icon.png} (512), {@code app_icon.ico} (16 → 256) et {@code app_icon.icns}
     * (128 → 1024) dans le dossier donné (par défaut {@code src/main/resources/images}).
     */
    public static void main(String[] args) throws IOException {
        Path dossier = Path.of(args.length > 0 ? args[0] : "src/main/resources/images");
        Files.createDirectories(dossier);
        ImageIO.write(dessiner(512), "png", dossier.resolve("app_icon.png").toFile());
        Files.write(dossier.resolve("app_icon.ico"), ico(new int[]{16, 24, 32, 48, 64, 128, 256}));
        Files.write(dossier.resolve("app_icon.icns"), icns());
        System.out.println("Icônes écrites dans " + dossier.toAbsolutePath());
    }

    private static byte[] png(int taille) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        ImageIO.write(dessiner(taille), "png", b);
        return b.toByteArray();
    }

    /** ICO à entrées PNG (accepté par Windows Vista et suivants, et par jpackage). */
    static byte[] ico(int[] tailles) throws IOException {
        List<byte[]> pngs = new ArrayList<>();
        for (int t : tailles) pngs.add(png(t));
        int entete = 6 + 16 * tailles.length;
        int total = entete + pngs.stream().mapToInt(p -> p.length).sum();
        ByteBuffer bb = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        bb.putShort((short) 0).putShort((short) 1).putShort((short) tailles.length);
        int decalage = entete;
        for (int i = 0; i < tailles.length; i++) {
            int t = tailles[i];
            bb.put((byte) (t >= 256 ? 0 : t)).put((byte) (t >= 256 ? 0 : t));
            bb.put((byte) 0).put((byte) 0);
            bb.putShort((short) 1).putShort((short) 32);
            bb.putInt(pngs.get(i).length).putInt(decalage);
            decalage += pngs.get(i).length;
        }
        for (byte[] p : pngs) bb.put(p);
        return bb.array();
    }

    /** ICNS à entrées PNG : ic07 (128), ic08 (256), ic09 (512), ic10 (1024). */
    static byte[] icns() throws IOException {
        String[] types = {"ic07", "ic08", "ic09", "ic10"};
        int[] tailles = {128, 256, 512, 1024};
        ByteArrayOutputStream corps = new ByteArrayOutputStream();
        DataOutputStream c = new DataOutputStream(corps);
        for (int i = 0; i < types.length; i++) {
            byte[] p = png(tailles[i]);
            c.writeBytes(types[i]);
            c.writeInt(8 + p.length);
            c.write(p);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(out);
        o.writeBytes("icns");
        o.writeInt(8 + corps.size());
        o.write(corps.toByteArray());
        return out.toByteArray();
    }
}
