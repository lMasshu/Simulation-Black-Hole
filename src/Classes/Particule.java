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
    
    public Particule(Point3D position, Point3D vitesse, double masse, Group root){
        this.position = position;
        this.vitesse = vitesse;
        this.masse = masse;
        this.root = root;
    }

    public void render(){
        if (this.sprite == null){
            double r = (this.radius != null) ? this.radius : 1.0;
            Sphere sphere = new Sphere(r);

            PhongMaterial material = new PhongMaterial();
            material.setDiffuseColor(Color.WHITE); 

            sphere.setMaterial(material);
            this.sprite = sphere;
            root.getChildren().add(sphere);
        }

        this.sprite.setTranslateX(this.position.getX());
        this.sprite.setTranslateY(this.position.getY());
        this.sprite.setTranslateZ(this.position.getZ());

    }

    public Point3D getPosition(){
        return position;
    }

    public void updatePosition(Point3D acceleration, double deltaT) {

        // Mise à jour de la vitesse
        double newVX = vitesse.getX() + acceleration.getX() * deltaT;
        double newVY = vitesse.getY() + acceleration.getY() * deltaT;
        double newVZ = vitesse.getZ() + acceleration.getZ() * deltaT;

        // Limite la vitesse à la célérité (vitesse de la lumière)
        double celerity = 2.99792458e9 / 1e6; // adapte à SCALE_DISTANCE si nécessaire
        double norm = Math.sqrt(newVX * newVX + newVY * newVY + newVZ * newVZ);
        if (norm > celerity) {
            double scale = celerity / norm;
            newVX *= scale;
            newVY *= scale;
            newVZ *= scale;
        }

        this.vitesse = new Point3D(newVX, newVY, newVZ);

        // Mise à jour de la position
        double newX = position.getX() + this.vitesse.getX() * deltaT;
        double newY = position.getY() + this.vitesse.getY() * deltaT;
        double newZ = position.getZ() + this.vitesse.getZ() * deltaT;
        this.position = new Point3D(newX, newY, newZ);

        // Met à jour la position graphique si le sprite existe
        if (this.sprite != null) {
            this.sprite.setTranslateX(this.position.getX());
            this.sprite.setTranslateY(this.position.getY());
            this.sprite.setTranslateZ(this.position.getZ());
        }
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
