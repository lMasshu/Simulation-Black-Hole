package Classes;

import javafx.geometry.Point3D;

public class Physique {
        public static Point3D calculerAcceleration(Point3D positionParticule, Point3D positionTrouNoir, double masseTrouNoir) {
        // Calcul du vecteur r = positionTrouNoir - positionParticule
        double rx = positionTrouNoir.getX() - positionParticule.getX();
        double ry = positionTrouNoir.getY() - positionParticule.getY();
        double rz = positionTrouNoir.getZ() - positionParticule.getZ();
        double distance = Math.sqrt(rx * rx + ry * ry + rz * rz);

        // Évite la division par zéro
        if (distance == 0) {
            return new Point3D(0, 0, 0);
        }

        // Normalisation du vecteur r
        double rUnitaireX = rx / distance;
        double rUnitaireY = ry / distance;
        double rUnitaireZ = rz / distance;

        // Calcul de l'accélération (en m/s²)
        double G = 6.67430e-11;
        double accelerationMagnitude = G * masseTrouNoir / (distance * distance);

        // Accélération dirigée vers le trou noir
        double ax = -accelerationMagnitude * rUnitaireX;
        double ay = -accelerationMagnitude * rUnitaireY;
        double az = -accelerationMagnitude * rUnitaireZ;

        return new Point3D(ax, ay, az);
    }

     public static double calculerFacteurDilatationTemps(double r, double rayonSchwarzschild) {
        if (r <= rayonSchwarzschild) {
            return 0; // À l'intérieur de l'horizon, le temps s'arrête (pour un observateur extérieur).
        }
        return Math.sqrt(1 - rayonSchwarzschild / r);
    }
}