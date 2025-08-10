# SmartHealthSimulation

## Required Setup
- Java JDK: 1.8  
- Eclipse: 2020-12  
- CloudSim Plus: 4.3.1  
- Build Tool: Maven  

## Entry Points
This simulation uses three classes inside the same package:  
- `SmartHealthSimulation.java` – main simulation logic  
- `HealthNodeFactory.java` – creates edge, fog, and cloud datacenters plus VMs  
- `PatientDataTask.java` – generates patient monitoring tasks with priority levels  

**Package:** `org.simcare.prioritymonitor`  

**Main class to run:** `SmartHealthSimulation`  

## Running from Eclipse
1. Import as **Maven → Existing Maven Project**.  
2. Set Java build path to **JDK 1.8**.  
3. In `org.simcare.prioritymonitor`, open `SmartHealthSimulation.java`.  
4. Right-click → **Run As → Java Application**. 