package fr.nylerp.launcher.ui.nerd;

import fr.nylerp.launcher.auth.Account;
import fr.nylerp.launcher.auth.AccountStore;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Popup;

import java.util.List;
import java.util.function.Consumer;

/**
 * Menu des comptes (3 au plus) : passer d'un compte à l'autre, en ajouter un, en retirer un
 * (deux clics : « Retirer » puis « Confirmer »), se déconnecter.
 */
final class MenuComptes {

    private final Consumer<Account> surChanger;
    private final Runnable surAjouter;
    private final Runnable surDeconnexion;

    MenuComptes(Consumer<Account> surChanger, Runnable surAjouter, Runnable surDeconnexion) {
        this.surChanger = surChanger;
        this.surAjouter = surAjouter;
        this.surDeconnexion = surDeconnexion;
    }

    void montrer(Node ancre, Account courant) {
        List<Account> roster = AccountStore.list();
        VBox boite = new VBox(2);
        boite.getStyleClass().add("menu-comptes");
        boite.getStylesheets().add(MenuComptes.class.getResource("/css/nerd.css").toExternalForm());
        boite.setMinWidth(270);
        Popup popup = new Popup();
        popup.setAutoHide(true);

        Label titre = Ui.label("COMPTES " + roster.size() + "/" + AccountStore.MAX_ACCOUNTS, "nerd-aide");
        titre.setPadding(new Insets(6, 10, 4, 10));
        boite.getChildren().add(titre);

        for (Account acc : roster) {
            boolean estCourant = memeCompte(acc, courant);
            ImageView tete = new ImageView();
            tete.setFitWidth(30);
            tete.setFitHeight(30);
            tete.setSmooth(false);
            Rectangle clip = new Rectangle(30, 30);
            clip.setArcWidth(10);
            clip.setArcHeight(10);
            tete.setClip(clip);
            Tetes.charger(acc, tete::setImage);

            Label nom = Ui.label(acc.username(), "nerd-libelle");
            Label type = Ui.label(acc.isOffline() ? "Hors-ligne" : "Microsoft", "nerd-aide");
            VBox col = new VBox(0, nom, type);
            col.setAlignment(Pos.CENTER_LEFT);
            Region pousse = new Region();
            HBox.setHgrow(pousse, Priority.ALWAYS);

            Label retirer = Ui.label("Retirer", "nerd-aide");
            retirer.setPadding(new Insets(3, 8, 3, 8));
            retirer.setStyle("-fx-border-color: #2e2e35; -fx-border-radius: 7; -fx-cursor: hand;");
            final boolean[] confirme = {false};
            retirer.setOnMouseClicked(e -> {
                e.consume();
                if (!confirme[0]) {
                    confirme[0] = true;
                    retirer.setText("Confirmer");
                    retirer.setStyle("-fx-border-color: rgba(255,107,107,0.6); -fx-border-radius: 7; -fx-text-fill: #ff8a8a; -fx-cursor: hand;");
                    return;
                }
                boolean etaitActif = AccountStore.remove(acc);
                popup.hide();
                if (etaitActif) {
                    Account suivant = AccountStore.active();
                    if (suivant != null) surChanger.accept(suivant);
                    else surDeconnexion.run();
                } else {
                    montrer(ancre, courant);
                }
            });

            HBox ligne = new HBox(10, tete, col, pousse);
            if (estCourant) ligne.getChildren().add(new Circle(4, Ui.OR));
            ligne.getChildren().add(retirer);
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.getStyleClass().add("menu-ligne");
            if (estCourant) {
                ligne.getStyleClass().add("courant");
            } else {
                ligne.setOnMouseClicked(e -> { popup.hide(); surChanger.accept(acc); });
            }
            boite.getChildren().add(ligne);
        }

        Region sep = Ui.separateur();
        VBox.setMargin(sep, new Insets(4, 6, 4, 6));
        boite.getChildren().add(sep);

        boolean plein = roster.size() >= AccountStore.MAX_ACCOUNTS;
        boite.getChildren().add(action(plein ? "Nombre maximum de comptes atteint" : "Ajouter un compte",
                Ui.ICONE_PLUS, plein ? null : () -> { popup.hide(); surAjouter.run(); }));
        boite.getChildren().add(action("Se déconnecter", Ui.ICONE_SORTIE, () -> { popup.hide(); surDeconnexion.run(); }));

        popup.getContent().add(boite);
        Bounds b = ancre.localToScreen(ancre.getBoundsInLocal());
        popup.show(ancre.getScene().getWindow(), b.getMaxX() - 270, b.getMaxY() + 8);
    }

    private static HBox action(String libelle, String icone, Runnable action) {
        Label l = Ui.label(libelle, "nerd-libelle");
        l.setStyle("-fx-font-size: 13px;" + (action == null ? " -fx-text-fill: #5c5c66;" : ""));
        HBox h = new HBox(10, Ui.icone(icone, 16, action == null ? Ui.TEXTE_3 : Ui.OR), l);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("menu-ligne");
        h.setPadding(new Insets(9, 10, 9, 12));
        if (action != null) h.setOnMouseClicked(e -> action.run());
        else h.setStyle("-fx-cursor: default;");
        return h;
    }

    static boolean memeCompte(Account a, Account b) {
        if (a == null || b == null || a.type() != b.type()) return false;
        return a.isOffline()
                ? a.username().equalsIgnoreCase(b.username())
                : a.uuid() != null && a.uuid().equalsIgnoreCase(b.uuid());
    }
}
