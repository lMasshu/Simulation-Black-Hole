import java.util.ArrayList;
import java.util.List;

import Classes.BlackHole;
import Classes.Particule;
import Classes.Physique;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;



public class SimulationBlackHole extends Application {

    public final int WIDTH = 800;
    public final int HEIGHT = 600;
    public final double SCALE_DISTANCE = 1e6;
    private final double MASSE_SOLAIRE = 1.989e30; //   1.989x10^30 kg = 1 masse solaire
    private final double MASSE_SAGITTARIUS = 4e6 * MASSE_SOLAIRE; 
    private double timeSpeed = 5_000.0;
    private final double celerity = 2.99792458e9;

    public static void main(String[] args) throws Exception {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        Group root = new Group();
        Scene scene = new Scene(root, WIDTH, HEIGHT, true);
        scene.setFill(Color.GRAY);

        BlackHole saggitarius = new BlackHole("Saggitarius", MASSE_SAGITTARIUS, new Point3D(WIDTH/2, HEIGHT/2, 0), root);
        


        List<Particule> lights = new ArrayList<>();;

        for (int i = 0; i < 500; i++){
            Particule light = new Particule(
            new Point3D(13750+i, 550-i, 0),
            new Point3D(0, 0, 0), // vitesse en pixels/s
            0.0,
            root
            );

            lights.add(light);
        }
        

        // Animation des orbites
        new AnimationTimer() {
        private long lastTime = System.nanoTime();
        private double time = 0;
        private boolean running = true;

        @Override
        public void handle(long now) {
                if (!running) return;

                double deltaT = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;

                time += deltaT / timeSpeed;

                // Utilise un iterator pour supprimer pendant la boucle
                java.util.Iterator<Particule> it = lights.iterator();
                while (it.hasNext()) {
                    Particule light = it.next();
                    Point3D acce = Physique.calculerAcceleration(light.getPosition(), saggitarius.getPosition(), saggitarius.getWeight());

                    Point3D acceScaled = new Point3D(
                        -acce.getX() / SCALE_DISTANCE,
                        -acce.getY() / SCALE_DISTANCE,
                        -acce.getZ() / SCALE_DISTANCE
                    );

                    
                    
                    

                    double distance = light.getPosition().distance(saggitarius.getPosition());
                    if(saggitarius.isInsideHorizon(light.getPosition()) == true){
                        //dilatation du temps
                        double dillatation = Physique.calculerFacteurDilatationTemps(distance, saggitarius.getRayonSchwarzschild());
                        double localDeltaT = deltaT * dillatation;
                        light.updatePosition(acceScaled, localDeltaT / timeSpeed);
                        System.out.println("here : " + saggitarius.getRayonSchwarzschild() );
                    }else{
                        light.updatePosition(acceScaled, time);
                        System.out.println("not here");
                    }

                    
                    light.render();
                    saggitarius.render();


                }
            }
        }.start();

        primaryStage.setScene(scene);
        primaryStage.show();

    }
}