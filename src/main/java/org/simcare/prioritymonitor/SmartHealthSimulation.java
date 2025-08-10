package org.simcare.prioritymonitor;

import org.cloudbus.cloudsim.brokers.DatacenterBrokerSimple;
import org.cloudbus.cloudsim.cloudlets.Cloudlet;
import org.cloudbus.cloudsim.cloudlets.CloudletSimple;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.datacenters.Datacenter;
import org.cloudbus.cloudsim.vms.Vm;

import java.util.*;

public class SmartHealthSimulation {

    private CloudSim simulator;
    private DatacenterBrokerSimple coordinator;

    private Datacenter edgeClinic;
    private Datacenter fogNode;
    private Datacenter cloudHospital;

    private List<Vm> allCareVMs;
    private List<Cloudlet> incomingPatientTasks;

    public static void main(String[] args) {
        new SmartHealthSimulation().runScenario();
    }

    private void runScenario() {
        simulator = new CloudSim();
        coordinator = new DatacenterBrokerSimple(simulator);

        edgeClinic = new HealthNodeFactory(simulator).makeEdgeClinic();
        fogNode = new HealthNodeFactory(simulator).makeFogCenter();
        cloudHospital = new HealthNodeFactory(simulator).makeCloudFacility();

        allCareVMs = new HealthNodeFactory(simulator).generateCareVMs();
        incomingPatientTasks = new PatientDataTask().generateTasks();

        // VM groups (implicit by ID ranges)
        List<Vm> edgeVMs = allCareVMs.subList(0, 2);
        List<Vm> fogVMs = allCareVMs.subList(2, 4);
        List<Vm> cloudVMs = allCareVMs.subList(4, 6);

        coordinator.submitVmList(allCareVMs);

        sortTasksByHealthUrgency(incomingPatientTasks);
        assignTasksToSpecificTier(incomingPatientTasks, allCareVMs);
        logTierLoadDistribution(incomingPatientTasks);

        simulator.start();

        // === New: cloud-only baseline + extra KPIs ===
        double cloudOnlyMRT = runCloudOnlyBaseline(incomingPatientTasks);

        displaySummary();
        computeExtraKpis(cloudOnlyMRT);
    }

    private void displaySummary() {
        System.out.println("\n==== Patient Monitoring Task Summary ====");
        System.out.printf("%-10s %-6s %-12s %-10s %-10s %-10s%n",
                "TaskID", "VM", "Status", "Start", "Finish", "Duration");

        for (Cloudlet task : coordinator.getCloudletFinishedList()) {
            double duration = task.getFinishTime() - task.getExecStartTime();

            System.out.printf("%-10d %-6d %-12s %-10.2f %-10.2f %-10.2f%n",
                    task.getId(),
                    task.getVm().getId(),
                    task.getStatus().toString(),
                    task.getExecStartTime(),
                    task.getFinishTime(),
                    duration);

            if (duration > 3.0) {
                System.out.println("SLA breach detected for TaskID " + task.getId() + " [>3s response]");
            }
        }

        computeLayerWiseInsights();
        printReportToFile();
    }

    private void sortTasksByHealthUrgency(List<Cloudlet> tasks) {
        tasks.sort(Comparator.comparingInt(Cloudlet::getPriority));
    }

    private void assignTasksToSpecificTier(List<Cloudlet> tasks, List<Vm> vmFleet) {
        List<Cloudlet> acceptedTasks = new ArrayList<>();

        int edgeCapacity = 5;
        int fogCapacity = 6;
        int cloudCapacity = 10;

        int edgeCount = 0, fogCount = 0, cloudCount = 0;

        for (Cloudlet task : tasks) {
            Vm chosenVm = null;

            if (task.getPriority() == 1 && edgeCount < edgeCapacity) {
                chosenVm = vmFleet.get(new Random().nextInt(2)); 
                edgeCount++;
            } else if (task.getPriority() == 2 && fogCount < fogCapacity) {
                chosenVm = vmFleet.get(2 + new Random().nextInt(2)); 
                fogCount++;
            } else if (cloudCount < cloudCapacity) {
                chosenVm = vmFleet.get(4 + new Random().nextInt(2)); 
                cloudCount++;
            } else {
                System.out.println("Task " + task.getId() + " rejected (no available queue slots)");
                continue;
            }

            task.setVm(chosenVm);
            acceptedTasks.add(task);
        }

        coordinator.submitCloudletList(acceptedTasks);
    }

    private void logTierLoadDistribution(List<Cloudlet> tasks) {
        int edgeCount = 0, fogCount = 0, cloudCount = 0;
        for (Cloudlet task : tasks) {
            long id = task.getVm().getId();
            if (id < 2) edgeCount++;
            else if (id < 4) fogCount++;
            else cloudCount++;
        }

        System.out.println("\nEdge Tasks: " + edgeCount +
                " |Fog Tasks: " + fogCount +
                " |Cloud Tasks: " + cloudCount);
    }

    private void computeLayerWiseInsights() {
        double totalEdgeTime = 0, totalFogTime = 0, totalCloudTime = 0;
        int edgeTasks = 0, fogTasks = 0, cloudTasks = 0;

        for (Cloudlet task : coordinator.getCloudletFinishedList()) {
            double timeTaken = task.getFinishTime() - task.getExecStartTime();
            long vmID = task.getVm().getId();

            if (vmID < 2) {
                totalEdgeTime += timeTaken;
                edgeTasks++;
            } else if (vmID < 4) {
                totalFogTime += timeTaken;
                fogTasks++;
            } else {
                totalCloudTime += timeTaken;
                cloudTasks++;
            }
        }

        double edgeAvg = edgeTasks > 0 ? totalEdgeTime / edgeTasks : 0;
        double fogAvg = fogTasks > 0 ? totalFogTime / fogTasks : 0;
        double cloudAvg = cloudTasks > 0 ? totalCloudTime / cloudTasks : 0;

        double finalMRT = (edgeAvg * edgeTasks + fogAvg * fogTasks + cloudAvg * cloudTasks) /
                (edgeTasks + fogTasks + cloudTasks);

        System.out.println("\n==== Layer-Wise Response Times (in seconds) ====");
        System.out.printf("Edge Average Time   : %.2f (%d tasks)%n", edgeAvg, edgeTasks);
        System.out.printf("Fog  Average Time   : %.2f (%d tasks)%n", fogAvg, fogTasks);
        System.out.printf("Cloud Average Time  : %.2f (%d tasks)%n", cloudAvg, cloudTasks);
        System.out.printf("System Mean Response: %.2f seconds%n", finalMRT);
    }

    private void printReportToFile() {
        try (java.io.FileWriter reportCard = new java.io.FileWriter("smartcare_metrics.csv")) {
            reportCard.write("TaskID,VM_ID,Priority,Start,Finish,Duration\n");
            for (Cloudlet task : coordinator.getCloudletFinishedList()) {
                reportCard.write(String.format(Locale.US, "%d,%d,%d,%.2f,%.2f,%.2f\n",
                        task.getId(),
                        task.getVm().getId(),
                        task.getPriority(),
                        task.getExecStartTime(),
                        task.getFinishTime(),
                        task.getFinishTime() - task.getExecStartTime()
                ));
            }
            System.out.println("\nMetrics written to smartcare_metrics.csv");
        } catch (Exception troubleLog) {
            System.out.println("Report write failed: " + troubleLog.getMessage());
        }
    }

    // ===================== EXTRA KPI METHODS =====================

    /** Runs a second, isolated simulation where ALL tasks are forced to Cloud VMs only. */
    private double runCloudOnlyBaseline(final List<Cloudlet> originalTasks) {
        CloudSim sim2 = new CloudSim();
        DatacenterBrokerSimple broker2 = new DatacenterBrokerSimple(sim2);
        HealthNodeFactory f2 = new HealthNodeFactory(sim2);
        Datacenter cloudOnly = f2.makeCloudFacility(); 
        List<Vm> cloudVMs = new ArrayList<>(f2.generateCareVMs().subList(4, 6)); 
        broker2.submitVmList(cloudVMs);
        List<Cloudlet> cloned = new ArrayList<>();
        Random r = new Random();
        for (Cloudlet t : originalTasks) {
        	CloudletSimple c = new CloudletSimple(
        	        t.getLength(),
        	        (int) t.getNumberOfPes(),
        	        t.getUtilizationModelCpu()
        	);

            c.setSizes(t.getFileSize()); 
            c.setPriority(t.getPriority());
            c.setVm(cloudVMs.get(r.nextInt(cloudVMs.size()))); 
            cloned.add(c);
        }

        broker2.submitCloudletList(cloned);
        sim2.start();

        double sum = 0;
        for (Cloudlet c : broker2.getCloudletFinishedList()) {
            sum += (c.getFinishTime() - c.getExecStartTime());
        }
        return broker2.getCloudletFinishedList().isEmpty() ? 0.0 : sum / broker2.getCloudletFinishedList().size();
    }

    /** Computes extra KPIs using the finished list from the main run + the cloud-only baseline. */
    private void computeExtraKpis(double cloudOnlyMRT) {
        int edgeTasks = 0, fogTasks = 0, cloudTasks = 0;
        double edgeSum = 0, fogSum = 0, cloudSum = 0;

        for (Cloudlet task : coordinator.getCloudletFinishedList()) {
            double dur = task.getFinishTime() - task.getExecStartTime();
            long vmId = task.getVm().getId();
            if (vmId < 2) { edgeTasks++; edgeSum += dur; }
            else if (vmId < 4) { fogTasks++; fogSum += dur; }
            else { cloudTasks++; cloudSum += dur; }
        }

        int total = edgeTasks + fogTasks + cloudTasks;
        double observedMRT = total > 0 ? (edgeSum + fogSum + cloudSum) / total : 0.0;
        double latencyReductionPct = (cloudOnlyMRT > 0)
                ? 100.0 * (cloudOnlyMRT - observedMRT) / cloudOnlyMRT
                : 0.0;

       
        long inputPerTask = 512; 
        long totalInput = (long) total * inputPerTask;
        long avoidedUploadAtEdge = (long) edgeTasks * inputPerTask;
        double edgeDataReductionPct = totalInput > 0 ? (100.0 * avoidedUploadAtEdge / totalInput) : 0.0;

        double edgeAvg = edgeTasks > 0 ? edgeSum / edgeTasks : 0;
        double fogAvg  = fogTasks  > 0 ? fogSum  / fogTasks  : 0;
        double cloudAvg= cloudTasks> 0 ? cloudSum/ cloudTasks: 0;

        System.out.println("\n==== Extra KPIs ====");
        System.out.printf("Cloud-Only Baseline MRT : %.2f s%n", cloudOnlyMRT);
        System.out.printf("Observed System MRT      : %.2f s%n", observedMRT);
        System.out.printf("Latency Reduction vs Cloud-Only : %.2f %%%n", latencyReductionPct);
        System.out.printf("Edge Data Reduction (input avoided upstream) : %.2f %%%n", edgeDataReductionPct);
        System.out.printf("Avg Edge Proc Time : %.2f s | Avg Fog : %.2f s | Avg Cloud : %.2f s%n",
                edgeAvg, fogAvg, cloudAvg);
    }
}
