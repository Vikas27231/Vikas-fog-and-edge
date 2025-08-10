package org.simcare.prioritymonitor;

import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.datacenters.Datacenter;
import org.cloudbus.cloudsim.datacenters.DatacenterSimple;
import org.cloudbus.cloudsim.hosts.Host;
import org.cloudbus.cloudsim.hosts.HostSimple;
import org.cloudbus.cloudsim.resources.Pe;
import org.cloudbus.cloudsim.resources.PeSimple;
import org.cloudbus.cloudsim.schedulers.vm.VmSchedulerTimeShared;
import org.cloudbus.cloudsim.vms.Vm;
import org.cloudbus.cloudsim.vms.VmSimple;

import java.util.ArrayList;
import java.util.List;

public class HealthNodeFactory {

    private CloudSim simLink;
    private static final int MIPS = 1000;
    private static final int RAM = 4096;
    private static final long BW = 2000;
    private static final long STORAGE = 10000;

    public HealthNodeFactory(CloudSim sim) {
        this.simLink = sim;
    }

    public Datacenter makeEdgeClinic() {
        return new DatacenterSimple(simLink, buildHostList(1));
    }

    public Datacenter makeFogCenter() {
        return new DatacenterSimple(simLink, buildHostList(2));
    }

    public Datacenter makeCloudFacility() {
        return new DatacenterSimple(simLink, buildHostList(3));
    }

    public List<Vm> generateCareVMs() {
    	List<Vm> vmList = new ArrayList<>();


        for (int i = 0; i < 6; i++) {
        	Vm vm = new VmSimple(MIPS, 1)
                    .setRam(RAM)
                    .setBw(BW)
                    .setSize(STORAGE);
            vmList.add(vm);
        }

        return vmList;
    }

    private List<Host> buildHostList(int count) {
        List<Host> hostList = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            List<Pe> coreList = new ArrayList<>();
            coreList.add(new PeSimple(MIPS));
            Host host = new HostSimple(RAM, BW, STORAGE, coreList)
                    .setVmScheduler(new VmSchedulerTimeShared());
            hostList.add(host);
        }

        return hostList;
    }
}
