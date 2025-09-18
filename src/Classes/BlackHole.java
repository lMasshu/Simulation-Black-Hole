package Classes;

import java.io.InputStream;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;


public class BlackHole {

    private final double G = 6.67430e-11;
    private final double c = 299792458.0;  

    public Point3D position;
    private double masse;
    public double h_e; //Horizon des evenements

    private Sphere sprite;
    public Group root;
    private PhongMaterial material;

    public BlackHole(Point3D position, double masse, Group root){
        this.position = position;
        this.masse = masse;
        this.h_e = (2.0 * G * masse) / (c * c);
        this.root = root;
    }

    public void draw(){
        if (this.sprite == null) {
            Sphere sphere = new Sphere(h_e);

            // Création du matériau avec texture
            PhongMaterial material = new PhongMaterial();
            material.setDiffuseColor(Color.RED); 
            sphere.setMaterial(material);

            this.material = material; // garder référence
            this.sprite = sphere;
            root.getChildren().add(sphere);
            // System.out.println("rendered at : " + this.position.toString() + "/ Size of : " + this.h_e / 2);
        }

        // Mettre à jour seulement la position du sprite
        this.sprite.setTranslateX(this.position.getX());
        this.sprite.setTranslateY(this.position.getY());
        this.sprite.setTranslateZ(this.position.getZ());

        
    }
}
