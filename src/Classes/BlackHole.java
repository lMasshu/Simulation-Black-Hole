package Classes;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;

import javax.swing.text.MaskFormatter;

import javafx.geometry.Point3D;
public class BlackHole {

    public String nom;
    private Double weight; // en kg
    private Point3D position; 
    private Double radius;
    private Group root;
    private double rayonSchwarzschild;

    private final double MASSE_SOLAIRE = 1.989e30; // Correction: 1.989e30 kg = 1 masse solaire
    private final double SCALE_DISTANCE = 1e6;      // 1 pixel = 1 000 000 km
    private final double G = 6.67e-11;      // 1 pixel = 1 000 000 km
    private final double celerity = 2.99792458e9;


    protected Sphere sprite;

    public BlackHole(String nom , Double weight, Point3D position, Group root){
        this.nom = nom;
        this.position = position;
        this.root = root;
        this.weight = weight;
        this.rayonSchwarzschild = (2 * 6.67430e-11 * weight / Math.pow(2.99792458e8, 2)) / SCALE_DISTANCE;

        // Calcul du rayon en km : 1 masse solaire = 6 km
        double rayonKm = (weight / MASSE_SOLAIRE) * 6;

        // Conversion en pixels (ou unités graphiques)
        this.radius = rayonKm / SCALE_DISTANCE;

        System.out.println("Rayon calculé : " + rayonKm + " km (" + this.radius + " px)");
    }

    // méthode qui calcule l'attration d'un troue noir sur un autres astre et qui retourne cette force en NEWTON
    public double calculateAttraction(double poidsAstre, double distance){
        
        double top = G * poidsAstre * this.weight;

        double bottom = distance * distance;
    
        return (top/bottom);
    }

    public double getRayonSchwarzschild() {
            return rayonSchwarzschild;
        }

    

    public Point3D getPosition(){
        return this.position;
    }

    public double getWeight(){
        return this.weight;
    }

    public double getRadius(){
        return this.radius;
    }



    public boolean render(){
        if (this.sprite == null){
            double r = (this.radius != null) ? this.radius : 1.0;
            Sphere sphere = new Sphere(r);

            PhongMaterial material = new PhongMaterial();
            material.setDiffuseColor(Color.BLACK); 

            sphere.setMaterial(material);
            this.sprite = sphere;
            root.getChildren().add(sphere);
        }

        this.sprite.setTranslateX(this.position.getX());
        this.sprite.setTranslateY(this.position.getY());
        this.sprite.setTranslateZ(this.position.getZ());

        return true;
    }

    public boolean isInsideHorizon(Point3D posParticule){
        double dx = posParticule.getX() - this.position.getX();
        double dy = posParticule.getY() - this.position.getY();
        double dz = posParticule.getZ() - this.position.getZ();
        double distance = Math.sqrt(dx*dx + dy*dy + dz*dz);
        return distance <= this.rayonSchwarzschild;

    }
}