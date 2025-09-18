package Classes;

import java.nio.FloatBuffer;
import java.util.List;
import org.jocl.*;
import static org.jocl.CL.*;

public class GPURayProcessor {
    private cl_context context;
    private cl_command_queue commandQueue;
    private cl_program program;
    private cl_kernel kernel;
    private cl_device_id device;

    // Buffers GPU
    private cl_mem positionBuffer;
    private cl_mem velocityBuffer;
    private cl_mem outputBuffer;

    private int numRays;
    private float[] positions;    // x, y, z pour chaque rayon
    private float[] velocities;   // dr, dphi, dtheta pour chaque rayon
    private float[] results;      // nouvelles positions après calcul

    // Kernel OpenCL pour les calculs de géodésique
    private static final String KERNEL_SOURCE =
        "__kernel void updateRays(__global float* positions,\n" +
        "                        __global float* velocities,\n" +
        "                        __global float* results,\n" +
        "                        const float h_e,\n" +
        "                        const float dt,\n" +
        "                        const float bx,\n" +
        "                        const float by,\n" +
        "                        const float bz,\n" +
        "                        const float c) {\n" +
        "    int gid = get_global_id(0);\n" +
        "    if (gid >= get_global_size(0)) return;\n" +
        "    \n" +
        "    int idx = gid * 3;\n" +
        "    \n" +
        "    // Récupérer les coordonnées cartésiennes\n" +
        "    float x = positions[idx];\n" +
        "    float y = positions[idx + 1];\n" +
        "    float z = positions[idx + 2];\n" +
        "    \n" +
        "    // Récupérer les vitesses polaires\n" +
        "    float dr = velocities[idx];\n" +
        "    float dphi = velocities[idx + 1];\n" +
        "    float dtheta = velocities[idx + 2];\n" +
        "    \n" +
        "    // Convertir en coordonnées polaires\n" +
        "    float dx = x - bx;\n" +
        "    float dy = y - by;\n" +
        "    float dz = z - bz;\n" +
        "    \n" +
        "    float r = sqrt(dx*dx + dy*dy + dz*dz);\n" +
        "    float phi = atan2(dy, dx);\n" +
        "    float theta = acos(dz / r);\n" +
        "    \n" +
        "    // Vérifier si le rayon est dans l'horizon des événements\n" +
        "    if (r < h_e) {\n" +
        "        results[idx] = x;\n" +
        "        results[idx + 1] = y;\n" +
        "        results[idx + 2] = z;\n" +
        "        return;\n" +
        "    }\n" +
        "    \n" +
        "    // Méthode de Runge-Kutta 4\n" +
        "    float rTemp = r;\n" +
        "    float phiTemp = phi;\n" +
        "    float drTemp = dr;\n" +
        "    float dphiTemp = dphi;\n" +
        "    \n" +
        "    // Calcul des équations de géodésique\n" +
        "    float d2r = rTemp * dphiTemp * dphiTemp - (c * c * h_e) / (2.0f * rTemp * rTemp);\n" +
        "    float d2phi = -2.0f * drTemp * dphiTemp / rTemp;\n" +
        "    \n" +
        "    // Mise à jour simple (Euler pour cet exemple, RK4 complet serait plus long)\n" +
        "    float new_r = rTemp + drTemp * dt;\n" +
        "    float new_phi = phiTemp + dphiTemp * dt;\n" +
        "    float new_dr = drTemp + d2r * dt;\n" +
        "    float new_dphi = dphiTemp + d2phi * dt;\n" +
        "    \n" +
        "    // Convertir back en cartésien\n" +
        "    float new_x = bx + new_r * cos(new_phi) * sin(theta);\n" +
        "    float new_y = by + new_r * sin(new_phi) * sin(theta);\n" +
        "    float new_z = bz + new_r * cos(theta);\n" +
        "    \n" +
        "    // Stocker les résultats\n" +
        "    results[idx] = new_x;\n" +
        "    results[idx + 1] = new_y;\n" +
        "    results[idx + 2] = new_z;\n" +
        "    \n" +
        "    // Mettre à jour les vitesses\n" +
        "    velocities[idx] = new_dr;\n" +
        "    velocities[idx + 1] = new_dphi;\n" +
        "    velocities[idx + 2] = dtheta; // theta reste constant dans cet exemple\n" +
        "}\n";

    public GPURayProcessor(int numRays) {
        if (numRays <= 0) {
            throw new IllegalArgumentException("numRays doit être supérieur à 0");
        }
        this.numRays = numRays;
        this.positions = new float[numRays * 3];
        this.velocities = new float[numRays * 3];
        this.results = new float[numRays * 3];

        initializeOpenCL();
    }

    private void initializeOpenCL() {
        try {
            CL.setExceptionsEnabled(true);

            // Obtenir les plateformes disponibles
            int[] numPlatformsArray = new int[1];
            clGetPlatformIDs(0, null, numPlatformsArray);
            int numPlatforms = numPlatformsArray[0];
            if (numPlatforms == 0) {
                throw new RuntimeException("Aucune plateforme OpenCL trouvée");
            }

            cl_platform_id[] platforms = new cl_platform_id[numPlatforms];
            clGetPlatformIDs(platforms.length, platforms, null);
            cl_platform_id platform = platforms[0];

            // Obtenir les dispositifs GPU
            cl_context_properties contextProperties = new cl_context_properties();
            contextProperties.addProperty(CL_CONTEXT_PLATFORM, platform);

            int[] numDevicesArray = new int[1];
            clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 0, null, numDevicesArray);
            int numDevices = numDevicesArray[0];
            if (numDevices == 0) {
                throw new RuntimeException("Aucun dispositif GPU OpenCL trouvé");
            }

            cl_device_id[] devices = new cl_device_id[numDevices];
            clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, numDevices, devices, null);
            device = devices[0];

            // Créer le contexte
            context = clCreateContext(contextProperties, 1, new cl_device_id[]{device}, null, null, null);
            if (context == null) {
                throw new RuntimeException("Impossible de créer le contexte OpenCL");
            }

            // Créer la queue de commandes
            commandQueue = clCreateCommandQueue(context, device, 0, null);
            if (commandQueue == null) {
                throw new RuntimeException("Impossible de créer la queue de commandes OpenCL");
            }

            // Créer et compiler le programme
            program = clCreateProgramWithSource(context, 1, new String[]{KERNEL_SOURCE}, null, null);
            if (program == null) {
                throw new RuntimeException("Impossible de créer le programme OpenCL");
            }

            int err = clBuildProgram(program, 0, null, null, null, null);
            if (err != CL_SUCCESS) {
                String log = getProgramBuildLog(program, device);
                throw new RuntimeException("Erreur de compilation du programme OpenCL: " + log);
            }

            // Créer le kernel
            kernel = clCreateKernel(program, "updateRays", null);
            if (kernel == null) {
                throw new RuntimeException("Impossible de créer le kernel OpenCL");
            }

            // Créer les buffers GPU
            positionBuffer = clCreateBuffer(context, CL_MEM_READ_WRITE, Sizeof.cl_float * numRays * 3, null, null);
            velocityBuffer = clCreateBuffer(context, CL_MEM_READ_WRITE, Sizeof.cl_float * numRays * 3, null, null);
            outputBuffer = clCreateBuffer(context, CL_MEM_WRITE_ONLY, Sizeof.cl_float * numRays * 3, null, null);

            if (positionBuffer == null || velocityBuffer == null || outputBuffer == null) {
                throw new RuntimeException("Impossible de créer les buffers OpenCL");
            }

        } catch (Exception e) {
            System.err.println("Erreur lors de l'initialisation OpenCL: " + e.getMessage());
            e.printStackTrace();
            throw e; // Relancer l'exception pour informer l'appelant
        }
    }

    private String getProgramBuildLog(cl_program program, cl_device_id device) {
        long[] logSize = new long[1];
        clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, 0, null, logSize);
        byte[] logBytes = new byte[(int) logSize[0]];
        clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, logBytes.length, Pointer.to(logBytes), null);
        return new String(logBytes);
    }

    public void updateRaysGPU(List<Ray> rays, double h_e, double dt,
                             double bx, double by, double bz, double c) {
        if (rays == null || rays.isEmpty()) {
            System.err.println("Aucun rayon à traiter");
            return;
        }

        // Copier les données des rayons vers les tableaux
        for (int i = 0; i < rays.size() && i < numRays; i++) {
            Ray ray = rays.get(i);
            int idx = i * 3;

            // S'assurer que le sprite existe en appelant draw() d'abord
            if (ray.sprite == null) {
                ray.draw();
            }

            // Position cartésienne actuelle
            positions[idx] = (float) ray.getX();
            positions[idx + 1] = (float) ray.getY();
            positions[idx + 2] = (float) ray.getZ();

            // Vitesses polaires
            velocities[idx] = (float) ray.dr;
            velocities[idx + 1] = (float) ray.dphi;
            velocities[idx + 2] = (float) ray.dtheta;
        }

        try {
            // Transférer les données vers le GPU
            int err = clEnqueueWriteBuffer(commandQueue, positionBuffer, CL_TRUE, 0,
                                         Sizeof.cl_float * numRays * 3,
                                         Pointer.to(positions), 0, null, null);
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de l'écriture du buffer de positions: " );
            }

            err = clEnqueueWriteBuffer(commandQueue, velocityBuffer, CL_TRUE, 0,
                                      Sizeof.cl_float * numRays * 3,
                                      Pointer.to(velocities), 0, null, null);
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de l'écriture du buffer de vitesses: " );
            }

            // Définir les arguments du kernel
            err = clSetKernelArg(kernel, 0, Sizeof.cl_mem, Pointer.to(positionBuffer));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 0: " );
            }

            err = clSetKernelArg(kernel, 1, Sizeof.cl_mem, Pointer.to(velocityBuffer));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 1: " );
            }

            err = clSetKernelArg(kernel, 2, Sizeof.cl_mem, Pointer.to(outputBuffer));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 2: " );
            }

            err = clSetKernelArg(kernel, 3, Sizeof.cl_float, Pointer.to(new float[]{(float) h_e}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 3: " );
            }

            err = clSetKernelArg(kernel, 4, Sizeof.cl_float, Pointer.to(new float[]{(float) dt}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 4: " );
            }

            err = clSetKernelArg(kernel, 5, Sizeof.cl_float, Pointer.to(new float[]{(float) bx}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 5: " );
            }

            err = clSetKernelArg(kernel, 6, Sizeof.cl_float, Pointer.to(new float[]{(float) by}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 6: " );
            }

            err = clSetKernelArg(kernel, 7, Sizeof.cl_float, Pointer.to(new float[]{(float) bz}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 7: " );
            }

            err = clSetKernelArg(kernel, 8, Sizeof.cl_float, Pointer.to(new float[]{(float) c}));
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la définition de l'argument 8: " );
            }

            // Exécuter le kernel
            long[] global_work_size = new long[]{numRays};
            err = clEnqueueNDRangeKernel(commandQueue, kernel, 1, null,
                                        global_work_size, null, 0, null, null);
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de l'exécution du kernel: " );
            }

            // Lire les résultats
            err = clEnqueueReadBuffer(commandQueue, outputBuffer, CL_TRUE, 0,
                                     Sizeof.cl_float * numRays * 3,
                                     Pointer.to(results), 0, null, null);
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la lecture du buffer de résultats: " );
            }

            // Lire les vitesses mises à jour
            err = clEnqueueReadBuffer(commandQueue, velocityBuffer, CL_TRUE, 0,
                                     Sizeof.cl_float * numRays * 3,
                                     Pointer.to(velocities), 0, null, null);
            if (err != CL_SUCCESS) {
                throw new RuntimeException("Erreur lors de la lecture du buffer de vitesses: " );
            }

            // Mettre à jour les objets Ray avec les résultats
            for (int i = 0; i < rays.size() && i < numRays; i++) {
                Ray ray = rays.get(i);
                int idx = i * 3;

                // Mettre à jour la position
                ray.setPosition(results[idx], results[idx + 1], results[idx + 2]);

                // Mettre à jour les vitesses
                ray.dr = velocities[idx];
                ray.dphi = velocities[idx + 1];
                ray.dtheta = velocities[idx + 2];
            }

        } catch (Exception e) {
            System.err.println("Erreur lors de l'exécution GPU: " + e.getMessage());
            e.printStackTrace();
            throw e; // Relancer l'exception pour informer l'appelant
        }
    }

    public void cleanup() {
        try {
            if (positionBuffer != null) clReleaseMemObject(positionBuffer);
            if (velocityBuffer != null) clReleaseMemObject(velocityBuffer);
            if (outputBuffer != null) clReleaseMemObject(outputBuffer);
            if (kernel != null) clReleaseKernel(kernel);
            if (program != null) clReleaseProgram(program);
            if (commandQueue != null) clReleaseCommandQueue(commandQueue);
            if (context != null) clReleaseContext(context);
        } catch (Exception e) {
            System.err.println("Erreur lors de la libération des ressources OpenCL: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
