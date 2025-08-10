package org.simcare.prioritymonitor;

import org.cloudbus.cloudsim.cloudlets.Cloudlet;
import org.cloudbus.cloudsim.cloudlets.CloudletSimple;
import org.cloudbus.cloudsim.utilizationmodels.UtilizationModelDynamic;


import java.util.*;

public class PatientDataTask {

    private static final int TASK_LENGTH = 3000;
    private static final int NUM_CORES = 2;
    private static final long INPUT_SIZE = 512;

    public List<Cloudlet> generateTasks() {
        List<Cloudlet> taskList = new ArrayList<>();
        UtilizationModelDynamic usage = new UtilizationModelDynamic(0.7);

        for (int i = 0; i < 15; i++) {
            CloudletSimple task = new CloudletSimple(TASK_LENGTH, NUM_CORES, usage);
            task.setSizes(INPUT_SIZE);

            if (i % 2 == 0) {
                task.setPriority(1); 
            } else {
                task.setPriority(2); 
            }

            taskList.add(task);
        }

        return taskList;
    }
}
