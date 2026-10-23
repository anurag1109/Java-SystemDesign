package main.java.lld3.ParkingManager;
// Parking lot

//requirement
// I should be able to park vehicle
// It should support different vehicle type
// ticket needs to be generated at entry gate
// Parking should happen at a particular slot
// At exit, fees should be calculated
// unpark should happen

// further requirements
// supports multi level
// supports multiple entry, exit gate

// Non functional requirements
// It should support multiple slot allotment strategy
// It should support multiple fee calculation strategy
// Thread saftey (will only come at entry when gate will try to allot the spot)
// can there come a case when on exit, two vehicle try to exit at the very same moment, and in that case one exit will be overridden by another because of concurrency??

// Not included

// VIP parking
// Valet parking
// Self driving car parking
// Parking Capacity
// Display board
// EV parking (with charging point)

//Doubts
// ParkingSlot should be a class or interface? By interface, I meant, We will create an Interface and we will have something concrete implementations like TWO_WHEELER_Slot, FOUR_WHEELER_Slot, HEAVY_Slot, or it should be a class? how to decide?

// Should there be a field to store Vehicle in ParkingSlot?

//-------------------------------------------------------------------------------------

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

enum VehicleType {
    TWO_WHEELER,
    FOUR_WHEELER,
    HEAVY
}

enum SlotType {
    TWO_WHEELER,
    FOUR_WHEELER,
    HEAVY,
    ELECTRIC
}

// ------------------------------------------------------------------------------------------------
class Vehicle {
    private final String vehicleNumber;
    private final VehicleType vehicleType;

    public Vehicle(String vehicleNumber, VehicleType vehicleType) {
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }
}

// ----------------------------------------------------------------------------------------------
class ParkingSlot {
    // TODO::: Should there be a field to store Vehicle in ParkingSlot?
    private final String slotId;
    private final SlotType slotType;
    private boolean isOccupied = false;
    private Vehicle vehicle = null;

    public ParkingSlot(String slotId, SlotType slotType) {
        this.slotId = slotId;
        this.slotType = slotType;
    }

    public SlotType getSlotType() {
        return slotType;
    }

    public String getSlotId() {
        return slotId;
    }

    public boolean getIsOccupied() {
        return isOccupied;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setIsOccupied(boolean isOccupied) {
        this.isOccupied = isOccupied;
    }

    void parkVehicle(Vehicle vehicle) {
        if (this.isOccupied == true) {
            System.out.println("Slot has been occupied recently by someone else");
            throw new IllegalArgumentException("Slot has been occupied recently by someone else");
        }
        this.vehicle = vehicle;
        this.setIsOccupied(true);
    }

    void unParkVehicle() {
        if (this.isOccupied == false) {
            System.out.println("Slot is empty");
            throw new IllegalArgumentException("Slot is empty");
        }
        this.vehicle = null;
        this.setIsOccupied(false);
    }
}

// ---------------------------------------------------------------------------------------------------
class Floor {
    private final String floorId;
    private final List<ParkingSlot> parkingSlots;

    public Floor(String floorId, List<ParkingSlot> parkingSlots) {
        this.floorId = floorId;
        this.parkingSlots = parkingSlots;
    }

    public String getFloorId() {
        return floorId;
    }

    public List<ParkingSlot> getParkingSlots() {
        return parkingSlots;
    }

    void addSlot(ParkingSlot slot) {
        this.parkingSlots.add(slot);
    }

}

// -----------------------------------------------------------------------------------------------------
interface FindParkingSlotStrategy {
    ParkingSlot findSlot(VehicleType vehicleType, List<Floor> floors);
}

class BestParkingSlot implements FindParkingSlotStrategy {
    public ParkingSlot findSlot(VehicleType vehicleType, List<Floor> floors) {
        System.out.println("BestParkingSlot.findSlot called for vehicleType = " + vehicleType);

        if (floors == null || floors.isEmpty()) {
            System.out.println("No floors available");
            return null;
        }

        for (Floor floor : floors) {
            if (floor == null || floor.getParkingSlots() == null) {
                System.out.println("Skipping null floor");
                continue;
            }

            for (ParkingSlot slot : floor.getParkingSlots()) {
                if (slot == null) {
                    System.out.println("Skipping null slot");
                    continue;
                }

                System.out.println("Checking slot " + slot.getSlotId()
                        + " with type " + slot.getSlotType()
                        + " | occupied = " + slot.getIsOccupied());

                if (!slot.getIsOccupied() && isCompatible(slot.getSlotType(), vehicleType)) {
                    System.out.println("Matched slot found: " + slot.getSlotId());
                    return slot;
                }
            }
        }

        return null;
    }

    private boolean isCompatible(SlotType slotType, VehicleType vehicleType) {
        if (slotType == null || vehicleType == null) {
            return false;
        }

        switch (vehicleType) {
            case TWO_WHEELER:
                return slotType == SlotType.TWO_WHEELER;
            case FOUR_WHEELER:
                return slotType == SlotType.FOUR_WHEELER;
            case HEAVY:
                return slotType == SlotType.HEAVY;
            default:
                return false;
        }
    }
}

class BestParkingSlot implements FindParkingSlotStrategy {
    public ParkingSlot findSlot(VehicleType vehicleType, List<Floor> floors) {
        return null;
    }
}

// -------------------------------------------------------------------------------------------
enum FindingStrategy {
    BEST,
    WORST
}

class FindingStrategyFactory {

    public static FindParkingSlotStrategy getFindingStrategy(FindingStrategy findingStrategy) {
        switch (findingStrategy) {
            case BEST:
                return new BestParkingSlot();

            default:
                throw new IllegalArgumentException("Unknown formatter type: " + findingStrategy);
        }

    }
}

// -------------------------------------------------------------------------------------------
interface FeeCalculationStrategy {
    float getFee(long minutes);
}

class TwoWheelerStrategy implements FeeCalculationStrategy {
    public float getFee(long minutes) {
        return 10f * Math.max(1, minutes / 60);
    }
}

class FourWheelerStrategy implements FeeCalculationStrategy {
    public float getFee(long minutes) {
        return 20f * Math.max(1, minutes / 60);
    }
}

class HeavyStrategy implements FeeCalculationStrategy {
    public float getFee(long minutes) {
        return 30f * Math.max(1, minutes / 60);
    }
}

class FeeStrategyFactory {

    public static FeeCalculationStrategy getFeeStrategy(VehicleType type) {

        switch (type) {
            case TWO_WHEELER:
                return new TwoWheelerStrategy();
            case FOUR_WHEELER:
                return new FourWheelerStrategy();
            case HEAVY:
                return new HeavyStrategy();

            default:
                throw new IllegalArgumentException("Unknown formatter type: " + type);
        }

    }

}
// --------------------------------------------------------------------------------------------
// who will pick the strategy??

// user will try to find a slot using a strategy
// user will get the slot
// user will generate the ticket

// class EntryGate{
//
// private final String gateNo;
// FindParkingSlotStrategy findParkingSlotStrategy;
// Vehicle vehicle;
//
// public EntryGate( FindParkingSlotStrategy findParkingSlotStrategy, String
// gateNo ){
// this.gateNo = gateNo;
// this.findParkingSlotStrategy = findParkingSlotStrategy;
//
// }
//
// private ParkingSlot findSlot(VehicleType vehicleType){
//
// ParkingSlot slot = findParkingSlotStrategy.findSlot(vehicleType)
//
// }

// generateTicket(Vehicle vehicle, ParkingSlot slot){
//
// }

class Entrygate {
    String gateNo;
}

class Exitgate {
    String gateNo;

    void unParkVehicle(Ticket ticket) {
        ticket.getParkingSlot().unParkVehicle();
    }
}

// ------------------------------------------------------------------------------------------------
class Ticket {
    private final String id;
    private final Vehicle vehicle;
    private final ParkingSlot parkingSlot;
    private final LocalDateTime timesStamp;

    public Ticket(Vehicle vehicle, ParkingSlot slot) {
        this.vehicle = vehicle;
        this.parkingSlot = slot;
        this.id = Math.random() + "";
        timesStamp = LocalDateTime.now();

        System.out.println("Ticket created:");
        System.out.println("  Ticket ID = " + this.id);
        System.out.println("  vehicle = " + vehicle.getVehicleNumber());
        System.out.println("  vehicle type = " + vehicle.getVehicleType());
        System.out.println("  slot = " + slot.getSlotId());
        System.out.println("  time = " + timesStamp);
    }

    public ParkingSlot getParkingSlot() {
        return parkingSlot;
    }

    public LocalDateTime getParkingtime() {
        return timesStamp;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }
}

// ----------------------------------------------------------------------------------------------
class ParkingManager {
    private final List<Floor> floors;
    private final List<Entrygate> entryGates;
    private final List<Exitgate> exitGates;
    private FindParkingSlotStrategy findParkingSlotStrategy;

    public ParkingManager(FindParkingSlotStrategy findParkingSlotStrategy, List<Floor> floors) {
        this.findParkingSlotStrategy = findParkingSlotStrategy;
        this.floors = floors;
        this.entryGates = new ArrayList<>();
        this.exitGates = new ArrayList<>();

    }

    public void setFindParkingSlotStrategy(FindParkingSlotStrategy findParkingSlotStrategy) {
        this.findParkingSlotStrategy = findParkingSlotStrategy;
    }

    Ticket parkVehicle(Vehicle vehicle) {
        System.out.println(
                "Trying to park vehicle: " + vehicle.getVehicleNumber() + " type = " + vehicle.getVehicleType());

        ParkingSlot slot = findParkingSlotStrategy.findSlot(vehicle.getVehicleType(), floors);

        if (slot == null) {
            System.out.println("No slot assigned for vehicle " + vehicle.getVehicleNumber());
            return null;
        }

        System.out.println("Slot assigned = " + slot.getSlotId());
        slot.parkVehicle(vehicle);
        Ticket ticket = generateTicket(vehicle, slot);
        return ticket;
    }

    Ticket generateTicket(Vehicle vehicle, ParkingSlot slot) {
        System.out.println(
                "Generating ticket for vehicle " + vehicle.getVehicleNumber() + " at slot " + slot.getSlotId());
        Ticket ticket = new Ticket(vehicle, slot);
        return ticket;
    }

    void unParkVehicle(Ticket ticket) {
        ParkingSlot slot = ticket.getParkingSlot();
        System.out.println("Unparking vehicle from slot: " + slot.getSlotId());

        if (slot.getIsOccupied()) {
            System.out.println("Vehicle successfully unparked");
            calculateFee(ticket);
            slot.unParkVehicle();
            return;
        }

        System.out.println("Slot is already empty");
    }

    float calculateFee(Ticket ticket) {
        System.out.println("Calculating fee for ticket: " + ticket.getParkingSlot().getSlotId());

        FeeCalculationStrategy feeStrategy = FeeStrategyFactory.getFeeStrategy(ticket.getVehicle().getVehicleType());
        LocalDateTime parkingTime = ticket.getParkingtime();
        LocalDateTime currentTime = LocalDateTime.now();
        long minutes = java.time.Duration.between(parkingTime, currentTime).toMinutes();

        System.out.println("Parking duration in minutes = " + minutes);

        float priceToPay = feeStrategy.getFee(minutes);
        System.out.println("Final price to pay = " + priceToPay);
        return priceToPay;
    }
}

// ---------------------------------------------------------------------------------------------------
public class WithoutEntryGate {
    public static void main(String[] args) {
        System.out.println("Main started");
        System.out.println("----------------------------------------------");

        ParkingSlot p1 = new ParkingSlot("s1", SlotType.TWO_WHEELER);
        ParkingSlot p2 = new ParkingSlot("s2", SlotType.FOUR_WHEELER);
        ParkingSlot p3 = new ParkingSlot("s3", SlotType.HEAVY);
        ParkingSlot p4 = new ParkingSlot("s4", SlotType.FOUR_WHEELER);
        ParkingSlot p5 = new ParkingSlot("s5", SlotType.TWO_WHEELER);
        ParkingSlot p6 = new ParkingSlot("s6", SlotType.HEAVY);

        List<ParkingSlot> pl1 = new ArrayList<>();
        pl1.add(p1);
        pl1.add(p2);
        pl1.add(p3);
        pl1.add(p4);
        pl1.add(p5);
        pl1.add(p6);

        Floor f1 = new Floor("f1", pl1);
        Floor f2 = new Floor("f2", pl1);

        List<Floor> fl1 = new ArrayList<>();
        fl1.add(f1);
        fl1.add(f2);

        Vehicle v1 = new Vehicle("v1", VehicleType.TWO_WHEELER);
        Vehicle v2 = new Vehicle("v2", VehicleType.HEAVY);
        Vehicle v3 = new Vehicle("v3", VehicleType.FOUR_WHEELER);

        FindParkingSlotStrategy s1 = FindingStrategyFactory.getFindingStrategy(FindingStrategy.BEST);
        ParkingManager myParkingLot = new ParkingManager(s1, fl1);

        Ticket t1 = myParkingLot.parkVehicle(v1);
        System.out.println("----------------------------------------------");
        Ticket t2 = myParkingLot.parkVehicle(v2);
        System.out.println("----------------------------------------------");
        Ticket t3 = myParkingLot.parkVehicle(v3);
        System.out.println("----------------------------------------------");

        myParkingLot.unParkVehicle(t1);
        System.out.println("----------------------------------------------");

        myParkingLot.unParkVehicle(t2);
        System.out.println("----------------------------------------------");

        Vehicle v4 = new Vehicle("v4", VehicleType.TWO_WHEELER);
        Ticket t4 = myParkingLot.parkVehicle(v4);

        System.out.println("----------------------------------------------");
        System.out.println("Main ended");
    }
}