package Classes;

import javafx.geometry.Point3D;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;
import javafx.scene.Group;

public class Particule {

    private Point3D position;
    private Point3D vitesse;
    private double masse;
    private Sphere sprite;
    private Group root;
    private Double radius; 
    
    private final double SCALE_DISTANCE = 1e6;


    public Particule(Point3D position, Point3D vitesse, double masse, Group root){
        this.position = position;
        this.vitesse = vitesse;
        this.masse = masse;
        this.root = root;
    }

    public void render() {
        if (this.sprite == null) {
            double r = (this.radius != null) ? this.radius : 1.0;
            Sphere sphere = new Sphere(r);
            PhongMaterial material = new PhongMaterial();
            material.setDiffuseColor(Color.WHITE);
            sphere.setMaterial(material);
            this.sprite = sphere;
            root.getChildren().add(sphere);
        }
        // Met à jour la position graphique SANS multiplier par deltaTLocal
        this.sprite.setTranslateX(this.position.getX());
        this.sprite.setTranslateY(this.position.getY());
        this.sprite.setTranslateZ(this.position.getZ());
    }

    public Point3D getPosition(){
        return position;
    }

    public void updatePosition(Point3D acceleration, double deltaT, double rayonSchwarzschild, Point3D positionTrouNoir) {
        // Calcule la distance actuelle au trou noir
        double distance = this.getPosition().distance(positionTrouNoir);

        // Calcule le facteur de dilatation du temps
        double facteurDilatation = Physique.calculerFacteurDilatationTemps(distance, rayonSchwarzschild);

        // Applique la dilatation au pas de temps
        double deltaTLocal = deltaT * facteurDilatation;

        // Mise à jour de la vitesse (avec accélération)
        double newVX = vitesse.getX() + acceleration.getX() * deltaTLocal;
        double newVY = vitesse.getY() + acceleration.getY() * deltaTLocal;
        double newVZ = vitesse.getZ() + acceleration.getZ() * deltaTLocal;

        // Limite la vitesse à la vitesse de la lumière (adaptée à l'échelle)
        double celerity = 2.99792458e8 / SCALE_DISTANCE; // Vitesse de la lumière en pixels/s
        double norm = Math.sqrt(newVX * newVX + newVY * newVY + newVZ * newVZ);
        if (norm > celerity) {
            double scale = celerity / norm;
            newVX *= scale;
            newVY *= scale;
            newVZ *= scale;
        }

        // Met à jour la vitesse
        this.vitesse = new Point3D(newVX, newVY, newVZ);

        // Mise à jour de la position
        double newX = position.getX() + this.vitesse.getX() * deltaTLocal;
        double newY = position.getY() + this.vitesse.getY() * deltaTLocal;
        double newZ = position.getZ() + this.vitesse.getZ() * deltaTLocal;

        // Met à jour la position
        this.position = new Point3D(newX, newY, newZ);
    }



    

    public void discard() {
        if (sprite != null && root != null) {
            root.getChildren().remove(sprite);
            sprite = null;
        }
        // Déréférence les autres attributs pour faciliter le nettoyage
        position = null;
        vitesse = null;
        root = null;
        radius = null;
    }
}
