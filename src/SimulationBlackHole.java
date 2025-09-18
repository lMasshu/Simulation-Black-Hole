import java.util.ArrayList;
import java.util.List;

import Classes.BlackHole;
import Classes.Ray;
import Classes.GPURayProcessor;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Transform;
import javafx.stage.Stage;
import Classes.BlackHole;


public class SimulationBlackHole extends Application {

    public final double WIDTH = 800;
    public final double HEIGHT = 600;
    public final double width = 1e11;   // width of the viexport
    public final double height =7.5e10; // height of the viewport

    private final double c = 299792458.0;  
    private final double bhWeight = 7e27;
    
    private PerspectiveCamera camera;
    private double mouseXold, mouseYold;
    private double cameraXangle = 0;
    private double cameraYangle = 0;
    private double cameraDistance = 500; // Distance de la caméra
    private boolean isRightClickPressed = false;
    private Point3D blackHolePosition;

    //gestion du rendering par PGU
    private GPURayProcessor gpuProcessor;
    private boolean useGPU = true; // Flag pour activer/désactiver le GPU
   
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        Group root = new Group();
        Scene scene = new Scene(root, WIDTH, HEIGHT, true);
        scene.setFill(Color.BLACK);

        blackHolePosition  = new Point3D(WIDTH /2, HEIGHT / 2, 0);

        // Créer le trou noir
        BlackHole sag = new BlackHole(blackHolePosition, bhWeight, root);
        sag.draw();

          // Configuration de la caméra
        camera = new PerspectiveCamera(true);
        camera.setNearClip(0.1);
        camera.setFarClip(10000);
        scene.setCamera(camera);

        // Créer le rayon avec une direction normalisée
        Point3D dir = new Point3D(0, 0, 0).normalize();

        List<Ray> rays = new ArrayList<>();    

        for (double i = 0  ; i < HEIGHT; i += 10) { 
                for (double  j = 0; j < WIDTH; j +=10) { 
                    // for (double k = -HEIGHT; k < HEIGHT*2; j+= 150){
                    //     Ray ray = new Ray(j, i, k, dir, root, sag.position);
                    //     rays.add(ray);
                    // }
                    Ray ray = new Ray(j, i, 0, dir, root, sag.position);
                    rays.add(ray);
                    
                }
            }

       

         // Initialiser le processeur GPU
        try {
            gpuProcessor = new GPURayProcessor(rays.size());
            System.out.println("GPU processor initialisé avec succès!");
        } catch (Exception e) {
            System.err.println("Impossible d'initialiser le GPU, utilisation du CPU: " + e.getMessage());
            useGPU = false;
        }

        // Gestion des événements de la souris
        scene.setOnMousePressed(this::handleMousePressed);
        scene.setOnMouseDragged(this::handleMouseDragged);
        scene.setOnMouseReleased(this::handleMouseReleased);
        scene.setOnScroll(this::handleScroll);

        // Position initiale de la caméra
        positionCamera();

        // Animation
        new AnimationTimer() {
            private long lastTime = 0;
            private int frameCount = 0;
            
            @Override
            public void handle(long now) {
                // Calculer le FPS
                if (now - lastTime >= 1_000_000_000) { // 1 seconde en nanosecondes
                    System.out.println("FPS: " + frameCount + " (GPU: " + useGPU + ")");
                    frameCount = 0;
                    lastTime = now;
                }
                frameCount++;

                

                // Effacer les anciennes traînées de tous les rayons
                for (Ray ray : rays) {
                    root.getChildren().removeAll(ray.getTrailNodes());
                    ray.getTrailNodes().clear();
                }

                if (useGPU && gpuProcessor != null) {
                    // Utiliser le GPU pour tous les calculs
                    double dt = 1e-7;
                    gpuProcessor.updateRaysGPU(rays, sag.h_e, dt, 
                                             blackHolePosition.getX(), 
                                             blackHolePosition.getY(), 
                                             blackHolePosition.getZ(), c);
                    
                    // Les positions sont déjà mises à jour par le GPU, pas besoin de draw() supplémentaire
                } else {
                    // Utiliser le CPU (méthode originale)
                    for (Ray ray : rays) {
                        double dt = 1e-7;
                        // ray.draw();
                        ray.step(sag.h_e, dt);
                    }
                }
            }
        }.start();


        // Ajouter un gestionnaire de fermeture pour nettoyer les ressources GPU
        primaryStage.setOnCloseRequest(e -> {
            if (gpuProcessor != null) {
                gpuProcessor.cleanup();
            }
        });

        primaryStage.setTitle("Black Hole Simulation " + (useGPU ? "(GPU)" : "(CPU)"));
        primaryStage.setScene(scene);
        primaryStage.show();
    }

     // Toggle entre GPU et CPU avec une touche (optionnel)
    private void toggleGPUMode() {
        useGPU = !useGPU;
        System.out.println("Mode switched to: " + (useGPU ? "GPU" : "CPU"));
    }

    private void handleMousePressed(MouseEvent event) {
        if (event.getButton() == MouseButton.SECONDARY) { // Clic droit
            isRightClickPressed = true;
            mouseXold = event.getSceneX();
            mouseYold = event.getSceneY();
        }
    }

    private void handleMouseDragged(MouseEvent event) {
        if (isRightClickPressed) {
            double deltaX = event.getSceneX() - mouseXold;
            double deltaY = event.getSceneY() - mouseYold;

            // Rotation horizontale (autour de l'axe Y)
            cameraYangle += deltaX * 0.5;
            
            // Rotation verticale (autour de l'axe X) avec limitation
            cameraXangle += deltaY * 0.5;
            
            // Limiter l'angle vertical pour éviter le retournement
            cameraXangle = Math.max(-89, Math.min(89, cameraXangle));

            mouseXold = event.getSceneX();
            mouseYold = event.getSceneY();
            
            // Mettre à jour la position de la caméra
            positionCamera();
        }
    }

    private void handleMouseReleased(MouseEvent event) {
        if (event.getButton() == MouseButton.SECONDARY) { // Clic droit relâché
            isRightClickPressed = false;
        }
    }

    private void handleScroll(ScrollEvent event) {
        // Zoom avec la molette de la souris
        double zoomFactor = 1.1;
        if (event.getDeltaY() > 0) {
            cameraDistance /= zoomFactor;
        } else {
            cameraDistance *= zoomFactor;
        }
        
        // Limiter la distance de zoom
        cameraDistance = Math.max(50, Math.min(2000, cameraDistance));
        
        positionCamera();
    }

    private void positionCamera() {
        // Convertir les angles en radians
        double xRad = Math.toRadians(cameraXangle);
        double yRad = Math.toRadians(cameraYangle);
        
        // Calculer la position de la caméra en coordonnées sphériques
        double x = blackHolePosition.getX() + cameraDistance * Math.cos(xRad) * Math.sin(yRad);
        double y = blackHolePosition.getY() - cameraDistance * Math.sin(xRad);
        double z = blackHolePosition.getZ() + cameraDistance * Math.cos(xRad) * Math.cos(yRad);
        
        // Positionner la caméra
        camera.getTransforms().clear();
        camera.setTranslateX(x);
        camera.setTranslateY(y);
        camera.setTranslateZ(z);
        
        // Orienter la caméra vers le trou noir
        Point3D cameraPos = new Point3D(x, y, z);
        Point3D direction = blackHolePosition.subtract(cameraPos).normalize();
        
        // Calculer les rotations pour orienter la caméra vers le trou noir
        double pitch = Math.toDegrees(Math.asin(-direction.getY()));
        double yaw = Math.toDegrees(Math.atan2(direction.getX(), direction.getZ()));
        
        Rotate rx = new Rotate(pitch, Rotate.X_AXIS);
        Rotate ry = new Rotate(yaw, Rotate.Y_AXIS);
        camera.getTransforms().addAll(ry, rx);
    }
}

