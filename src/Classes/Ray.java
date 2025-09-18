package Classes;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Line;

public class Ray {
    // Coordonnées cartésiennes - maintenant stockées séparément des sprites
    public double x;
    public double y;
    public double z;
    
    // Coordonnées polaires
    public double r;
    public double phi;
    public double theta;
    // Vitesse des coordonnées polaires
    public double dr;
    public double dphi;
    public double dtheta;
    // Accélération des coordonnées polaires
    private double d2r;
    private double d2phi;
    private double d2theta;
    private Group root;
    public Rectangle sprite;
    private PhongMaterial material;
    private final double c = 299792458.0;
    private List<Point3D> trail = new ArrayList<>();
    private List<Line> trailNodes = new ArrayList<>();
    // Position du trou noir
    private double bx;
    private double by;
    private double bz;
    public Point3D dir;

    public Ray(double x, double y, double z, Point3D dir, Group root, Point3D blackHolePosition) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.dir = dir.normalize();
        this.root = root;
        // Position du trou noir
        this.bx = blackHolePosition.getX();
        this.by = blackHolePosition.getY();
        this.bz = blackHolePosition.getZ();
        // Initialiser les coordonnées polaires
        this.r = Math.sqrt((x - bx) * (x - bx) + (y - by) * (y - by) + (z - bz) * (z - bz));
        this.phi = Math.atan2(y - by, x - bx);
        this.theta = Math.acos((z - bz) / r);
        // Initialiser les vitesses et accélérations
        this.dr = 0;
        this.dphi = 0.01; // Une petite vitesse angulaire initiale
        this.dtheta = 0;
        this.d2r = 0;
        this.d2phi = 0;
        this.d2theta = 0;
    }

    public void draw() {
        if (this.sprite == null) {
            // Créer un petit carré au lieu d'une sphère
            Rectangle square = new Rectangle(10.0, 10.0);
            square.setFill(Color.WHITE);
            this.sprite = square;
            root.getChildren().add(square);
        }
        // Utiliser les variables internes x, y, z au lieu des translations du sprite
        this.sprite.setTranslateX(this.x);
        this.sprite.setTranslateY(this.y);
        this.sprite.setTranslateZ(this.z);
    }

    // Méthode pour obtenir la position X (utilisée par GPU processor)
    public double getX() {
        return x;
    }
    
    public double getY() {
        return y;
    }
    
    public double getZ() {
        return z;
    }
    
    // Méthode pour mettre à jour la position (utilisée par GPU processor)
    public void setPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        if (sprite != null) {
            sprite.setTranslateX(x);
            sprite.setTranslateY(y);
            sprite.setTranslateZ(z);
        }
    }

    public void step(double h_e, double dt) {

        // Si le rayon est à l'intérieur de l'horizon des événements, il est avalé
        if (r < h_e) {
            return;
        }

        // Calculer les coordonnées polaires
        this.r = Math.sqrt((x - bx) * (x - bx) + (y - by) * (y - by) + (z - bz) * (z - bz));
        this.phi = Math.atan2(y - by, x - bx);
        this.theta = Math.acos((z - bz) / r);

        // Utiliser la méthode de Runge-Kutta d'ordre 4 pour mettre à jour les coordonnées polaires
        rungeKutta4(h_e, dt);

        

        // Convertir les coordonnées polaires en coordonnées cartésiennes
        x = bx + r * Math.cos(phi) * Math.sin(theta);
        y = by + r * Math.sin(phi) * Math.sin(theta);
        z = bz + r * Math.cos(theta);

        // Ajouter la position actuelle à la traînée
        trail.add(new Point3D(x, y, z));

        // Limiter la taille de la traînée
        if (trail.size() > 10) {
            trail.remove(0);
        }
    }

    private void rungeKutta4(double h_e, double dt) {
        // Variables temporaires pour stocker les états
        double rTemp = r;
        double phiTemp = phi;
        double drTemp = dr;
        double dphiTemp = dphi;

        // Variables pour les pentes de Runge-Kutta
        double k1_r, k1_dr, k1_phi, k1_dphi;
        double k2_r, k2_dr, k2_phi, k2_dphi;
        double k3_r, k3_dr, k3_phi, k3_dphi;
        double k4_r, k4_dr, k4_phi, k4_dphi;

        // Calcul des pentes k1
        geodesic(h_e, rTemp, phiTemp, drTemp, dphiTemp);
        k1_r = drTemp;
        k1_dr = d2r;
        k1_phi = dphiTemp;
        k1_dphi = d2phi;

        // Calcul des pentes k2
        geodesic(h_e, rTemp + 0.5 * dt * k1_r, phiTemp + 0.5 * dt * k1_phi, drTemp + 0.5 * dt * k1_dr, dphiTemp + 0.5 * dt * k1_dphi);
        k2_r = drTemp + 0.5 * dt * k1_dr;
        k2_dr = d2r;
        k2_phi = dphiTemp + 0.5 * dt * k1_dphi;
        k2_dphi = d2phi;

        // Calcul des pentes k3
        geodesic(h_e, rTemp + 0.5 * dt * k2_r, phiTemp + 0.5 * dt * k2_phi, drTemp + 0.5 * dt * k2_dr, dphiTemp + 0.5 * dt * k2_dphi);
        k3_r = drTemp + 0.5 * dt * k2_dr;
        k3_dr = d2r;
        k3_phi = dphiTemp + 0.5 * dt * k2_dphi;
        k3_dphi = d2phi;

        // Calcul des pentes k4
        geodesic(h_e, rTemp + dt * k3_r, phiTemp + dt * k3_phi, drTemp + dt * k3_dr, dphiTemp + dt * k3_dphi);
        k4_r = drTemp + dt * k3_dr;
        k4_dr = d2r;
        k4_phi = dphiTemp + dt * k3_dphi;
        k4_dphi = d2phi;

        // Mise à jour des variables avec la méthode de Runge-Kutta d'ordre 4
        r += (dt / 6.0) * (k1_r + 2.0 * k2_r + 2.0 * k3_r + k4_r);
        dr += (dt / 6.0) * (k1_dr + 2.0 * k2_dr + 2.0 * k3_dr + k4_dr);
        phi += (dt / 6.0) * (k1_phi + 2.0 * k2_phi + 2.0 * k3_phi + k4_phi);
        dphi += (dt / 6.0) * (k1_dphi + 2.0 * k2_dphi + 2.0 * k3_dphi + k4_dphi);
    }

    private void geodesic(double h_e, double r, double phi, double dr, double dphi) {
        // Équations de géodésique simplifiées pour un mouvement dans le plan (theta = π/2)
        d2r = r * dphi * dphi - (c * c * h_e) / (2.0 * r * r);
        d2phi = -2.0 * dr * dphi / r;
    }

    public void drawTrail() {
        // Supprimer les anciennes lignes de la traînée
        root.getChildren().removeAll(trailNodes);
        trailNodes.clear();

        // Dessiner la traînée avec des lignes reliant les points consécutifs
        for (int i = 1; i < trail.size(); i++) {
            Point3D prevPoint = trail.get(i - 1);
            Point3D currentPoint = trail.get(i);

            Line line = new Line(
                prevPoint.getX(), prevPoint.getY(),
                currentPoint.getX(), currentPoint.getY()
            );

            // Calculer l'opacité en fonction de la position dans la liste
            double opacity = 1.0 - (double) (i - 1) / (trail.size() - 1);
            line.setStroke(Color.rgb(200, 200, 200, opacity));
            line.setStrokeWidth(1.0);

            trailNodes.add(line);
            root.getChildren().add(line);
        }
    }

    public List<Line> getTrailNodes() {
        return trailNodes;
    }
}