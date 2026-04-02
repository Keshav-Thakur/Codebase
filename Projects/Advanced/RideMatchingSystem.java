import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * RIDE MATCHING SYSTEM (like Ola/Uber)
 * ============================================================
 *
 * CONCEPT: Matches riders with nearby drivers using geospatial
 * indexing, priority-based assignment, surge pricing, and
 * real-time location tracking.
 *
 * SYSTEM DESIGN INTERVIEW — "Design Uber":
 * ┌──────────────────────────────────────────────────────────┐
 * │ 1. Geospatial Index: Grid-based / QuadTree / GeoHash    │
 * │ 2. Matching: Nearest driver + ETA + driver rating       │
 * │ 3. Surge Pricing: demand/supply ratio per zone          │
 * │ 4. Trip Lifecycle: REQUESTED→MATCHED→PICKED→COMPLETED  │
 * │ 5. Location Updates: Frequent GPS pings (every 3-5 sec) │
 * │ 6. ETA Calculation: Haversine distance + road factor    │
 * └──────────────────────────────────────────────────────────┘
 *
 * KEY DS/ALGO:
 * - Grid-based spatial indexing (HashMap<gridCell, List<Driver>>)
 * - PriorityQueue for nearest driver selection
 * - Haversine formula for geo-distance
 * - State machine for trip lifecycle
 *
 * COMPLEXITY:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Find nearest driver  │ O(K) K = drivers in nearby cells │
 * │ Location update      │ O(1) grid cell reassignment      │
 * │ Match rider          │ O(K log K) sort nearby drivers   │
 * │ Surge calculation    │ O(1) per zone                    │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class RideMatchingSystem {

    // ==================== DATA MODEL ====================

    enum RideType { MINI, SEDAN, SUV, PREMIUM }
    enum TripStatus { REQUESTED, SEARCHING, MATCHED, DRIVER_ARRIVING,
                      IN_PROGRESS, COMPLETED, CANCELLED }

    static class Location {
        double lat, lng;
        Location(double lat, double lng) { this.lat = lat; this.lng = lng; }

        /** HAVERSINE FORMULA — Great-circle distance on a sphere
         *  INTERVIEW: Standard geo-distance calculation.
         *  Returns distance in kilometers. */
        double distanceTo(Location other) {
            double R = 6371; // Earth radius in km
            double dLat = Math.toRadians(other.lat - this.lat);
            double dLng = Math.toRadians(other.lng - this.lng);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                       Math.cos(Math.toRadians(this.lat)) * Math.cos(Math.toRadians(other.lat)) *
                       Math.sin(dLng / 2) * Math.sin(dLng / 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            return R * c;
        }

        String gridCell(double cellSize) {
            int gridX = (int) (lat / cellSize);
            int gridY = (int) (lng / cellSize);
            return gridX + ":" + gridY;
        }

        @Override
        public String toString() { return String.format("(%.4f, %.4f)", lat, lng); }
    }

    static class Driver {
        String id, name;
        Location location;
        RideType vehicleType;
        double rating;
        boolean available;
        int totalTrips;

        Driver(String id, String name, double lat, double lng, RideType type) {
            this.id = id; this.name = name;
            this.location = new Location(lat, lng);
            this.vehicleType = type;
            this.rating = 4.5 + new Random().nextDouble() * 0.5;
            this.available = true;
            this.totalTrips = 0;
        }
    }

    static class Rider {
        String id, name;
        Location location;
        double rating;
        Rider(String id, String name, double lat, double lng) {
            this.id = id; this.name = name;
            this.location = new Location(lat, lng);
            this.rating = 4.0 + new Random().nextDouble();
        }
    }

    static class Trip {
        String id;
        Rider rider;
        Driver driver;
        Location pickup, dropoff;
        TripStatus status;
        RideType type;
        double fare, distance, surgeMultiplier;
        long requestTime, matchTime, completionTime;

        Trip(String id, Rider rider, Location pickup, Location dropoff, RideType type) {
            this.id = id; this.rider = rider;
            this.pickup = pickup; this.dropoff = dropoff;
            this.type = type; this.status = TripStatus.REQUESTED;
            this.requestTime = System.currentTimeMillis();
            this.distance = pickup.distanceTo(dropoff);
        }
    }

    // ==================== CORE STORAGE ====================

    private Map<String, Driver> drivers = new HashMap<>();
    private Map<String, Rider> riders = new HashMap<>();
    private Map<String, Trip> activeTrips = new HashMap<>();
    private List<Trip> completedTrips = new ArrayList<>();

    /**
     * SPATIAL INDEX — Grid-based driver lookup
     * INTERVIEW: Divide the map into cells. Each cell holds nearby drivers.
     * When a rider requests, check their cell + neighbors.
     * Alternative: QuadTree, GeoHash, R-Tree
     */
    private Map<String, Set<String>> spatialIndex = new HashMap<>();
    private double gridCellSize = 0.01; // ~1km grid cells

    // Zone-based demand/supply for surge pricing
    private Map<String, int[]> zoneDemandSupply = new HashMap<>(); // zone → [demand, supply]

    private int tripCounter = 0;

    // ==================== DRIVER MANAGEMENT ====================

    public void registerDriver(String id, String name, double lat, double lng, RideType type) {
        Driver driver = new Driver(id, name, lat, lng, type);
        drivers.put(id, driver);
        addToSpatialIndex(driver);
        updateZoneSupply(driver.location, 1);
    }

    /**
     * UPDATE DRIVER LOCATION — O(1)
     * INTERVIEW: Drivers send GPS pings every 3-5 seconds.
     * On each update: remove from old grid cell, add to new.
     */
    public void updateDriverLocation(String driverId, double lat, double lng) {
        Driver driver = drivers.get(driverId);
        if (driver == null) return;
        removeFromSpatialIndex(driver);
        driver.location = new Location(lat, lng);
        addToSpatialIndex(driver);
    }

    private void addToSpatialIndex(Driver driver) {
        String cell = driver.location.gridCell(gridCellSize);
        spatialIndex.computeIfAbsent(cell, k -> new HashSet<>()).add(driver.id);
    }

    private void removeFromSpatialIndex(Driver driver) {
        String cell = driver.location.gridCell(gridCellSize);
        Set<String> set = spatialIndex.get(cell);
        if (set != null) { set.remove(driver.id); if (set.isEmpty()) spatialIndex.remove(cell); }
    }

    // ==================== RIDE MATCHING ====================

    /**
     * FIND NEAREST DRIVERS — Search grid cells around rider
     *
     * INTERVIEW: Expanding ring search.
     * 1. Check rider's grid cell (radius 0)
     * 2. Expand to neighboring cells (radius 1, 2, ...)
     * 3. For each available driver, calculate distance
     * 4. Use PriorityQueue to rank by distance, rating, ETA
     */
    public List<Driver> findNearestDrivers(Location riderLoc, RideType type, int maxResults, double maxDistKm) {
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[0]));
        Map<String, Driver> candidates = new HashMap<>();

        int searchRadius = 3; // Check 7x7 grid around rider
        int centerX = (int) (riderLoc.lat / gridCellSize);
        int centerY = (int) (riderLoc.lng / gridCellSize);

        for (int dx = -searchRadius; dx <= searchRadius; dx++) {
            for (int dy = -searchRadius; dy <= searchRadius; dy++) {
                String cell = (centerX + dx) + ":" + (centerY + dy);
                Set<String> driverIds = spatialIndex.get(cell);
                if (driverIds == null) continue;

                for (String driverId : driverIds) {
                    Driver driver = drivers.get(driverId);
                    if (!driver.available) continue;
                    if (type != null && driver.vehicleType != type) continue;

                    double dist = riderLoc.distanceTo(driver.location);
                    if (dist <= maxDistKm) {
                        // Score: distance (lower better) - rating bonus
                        double score = dist - (driver.rating - 4.0) * 0.5;
                        pq.offer(new double[]{score, dist});
                        candidates.put(driverId, driver);
                    }
                }
            }
        }

        List<Driver> result = new ArrayList<>();
        while (!pq.isEmpty() && result.size() < maxResults) {
            pq.poll();
            // Pop candidates in order
        }
        // Simpler: sort candidates by distance
        List<Driver> sorted = new ArrayList<>(candidates.values());
        sorted.sort(Comparator.comparingDouble(d -> riderLoc.distanceTo(d.location)));
        return sorted.subList(0, Math.min(maxResults, sorted.size()));
    }

    /**
     * REQUEST RIDE — Full matching flow
     * INTERVIEW: Trip lifecycle state machine:
     * REQUESTED → SEARCHING → MATCHED → DRIVER_ARRIVING → IN_PROGRESS → COMPLETED
     */
    public Trip requestRide(String riderId, double destLat, double destLng, RideType type) {
        Rider rider = riders.get(riderId);
        if (rider == null) { System.out.println("Rider not found!"); return null; }

        Location dropoff = new Location(destLat, destLng);
        Trip trip = new Trip("TRIP-" + (++tripCounter), rider, rider.location, dropoff, type);
        trip.status = TripStatus.SEARCHING;

        // Calculate surge
        trip.surgeMultiplier = calculateSurge(rider.location);
        updateZoneDemand(rider.location, 1);

        System.out.println("\n  🚗 Ride Request: " + trip.id);
        System.out.println("  Pickup:  " + trip.pickup + "  →  Dropoff: " + trip.dropoff);
        System.out.printf("  Distance: %.2f km  |  Surge: %.1fx%n", trip.distance, trip.surgeMultiplier);

        // Find nearest driver
        List<Driver> nearby = findNearestDrivers(rider.location, type, 5, 10.0);
        if (nearby.isEmpty()) {
            trip.status = TripStatus.CANCELLED;
            System.out.println("  ✗ No drivers available nearby!");
            return trip;
        }

        // Match with best driver
        Driver matched = nearby.get(0);
        trip.driver = matched;
        trip.status = TripStatus.MATCHED;
        trip.matchTime = System.currentTimeMillis();
        matched.available = false;

        // Calculate fare
        trip.fare = calculateFare(trip);

        System.out.printf("  ✓ Matched with %s (%.1f ★, %.2f km away)%n",
            matched.name, matched.rating, rider.location.distanceTo(matched.location));
        System.out.printf("  ETA: %.0f min  |  Fare: $%.2f%n",
            estimateETA(rider.location, matched.location), trip.fare);

        activeTrips.put(trip.id, trip);
        return trip;
    }

    // ==================== SURGE PRICING ====================

    /**
     * SURGE PRICING — Based on demand/supply ratio
     * INTERVIEW: Key system design component.
     * Surge = max(1.0, demand / supply)
     * Capped to avoid extreme prices.
     */
    public double calculateSurge(Location loc) {
        String zone = loc.gridCell(gridCellSize * 5); // Larger zone for surge
        int[] ds = zoneDemandSupply.getOrDefault(zone, new int[]{0, 1});
        int demand = ds[0] + 1; // Current request adds demand
        int supply = Math.max(ds[1], 1);

        double ratio = (double) demand / supply;
        if (ratio <= 1.0) return 1.0;
        if (ratio <= 2.0) return 1.5;
        if (ratio <= 3.0) return 2.0;
        return Math.min(ratio, 3.0); // Cap at 3x
    }

    /**
     * FARE CALCULATION — Base + distance + time + surge
     */
    private double calculateFare(Trip trip) {
        double baseFare;
        switch (trip.type) {
            case MINI: baseFare = 3.0; break;
            case SEDAN: baseFare = 5.0; break;
            case SUV: baseFare = 8.0; break;
            case PREMIUM: baseFare = 12.0; break;
            default: baseFare = 5.0;
        }
        double distanceFare = trip.distance * 1.5; // $1.5/km
        double timeFare = estimateETA(trip.pickup, trip.dropoff) * 0.2; // $0.2/min
        return (baseFare + distanceFare + timeFare) * trip.surgeMultiplier;
    }

    private double estimateETA(Location from, Location to) {
        double distKm = from.distanceTo(to);
        double avgSpeedKmH = 30; // City driving
        return (distKm / avgSpeedKmH) * 60; // Minutes
    }

    private void updateZoneDemand(Location loc, int delta) {
        String zone = loc.gridCell(gridCellSize * 5);
        int[] ds = zoneDemandSupply.computeIfAbsent(zone, k -> new int[]{0, 0});
        ds[0] += delta;
    }

    private void updateZoneSupply(Location loc, int delta) {
        String zone = loc.gridCell(gridCellSize * 5);
        int[] ds = zoneDemandSupply.computeIfAbsent(zone, k -> new int[]{0, 0});
        ds[1] += delta;
    }

    // ==================== TRIP LIFECYCLE ====================

    public void completeTrip(String tripId) {
        Trip trip = activeTrips.remove(tripId);
        if (trip == null) return;
        trip.status = TripStatus.COMPLETED;
        trip.completionTime = System.currentTimeMillis();
        trip.driver.available = true;
        trip.driver.totalTrips++;
        completedTrips.add(trip);
        updateZoneDemand(trip.pickup, -1);
        System.out.printf("  ✓ Trip %s completed! Fare: $%.2f%n", tripId, trip.fare);
    }

    public void cancelTrip(String tripId) {
        Trip trip = activeTrips.remove(tripId);
        if (trip == null) return;
        trip.status = TripStatus.CANCELLED;
        if (trip.driver != null) trip.driver.available = true;
        updateZoneDemand(trip.pickup, -1);
        System.out.println("  ✗ Trip " + tripId + " cancelled");
    }

    // ==================== ANALYTICS ====================

    public void showDashboard() {
        System.out.println("\n  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║         RIDE MATCHING DASHBOARD              ║");
        System.out.println("  ╠══════════════════════════════════════════════╣");
        long available = drivers.values().stream().filter(d -> d.available).count();
        System.out.printf("  ║  Total Drivers:     %-25d ║%n", drivers.size());
        System.out.printf("  ║  Available:         %-25d ║%n", available);
        System.out.printf("  ║  Active Trips:      %-25d ║%n", activeTrips.size());
        System.out.printf("  ║  Completed Trips:   %-25d ║%n", completedTrips.size());
        if (!completedTrips.isEmpty()) {
            double avgFare = completedTrips.stream().mapToDouble(t -> t.fare).average().orElse(0);
            double totalRev = completedTrips.stream().mapToDouble(t -> t.fare).sum();
            System.out.printf("  ║  Average Fare:      $%-24.2f ║%n", avgFare);
            System.out.printf("  ║  Total Revenue:     $%-24.2f ║%n", totalRev);
        }
        System.out.println("  ╚══════════════════════════════════════════════╝");
    }

    public void registerRider(String id, String name, double lat, double lng) {
        riders.put(id, new Rider(id, name, lat, lng));
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Ride Matching System (Ola/Uber) =====\n");

        RideMatchingSystem system = new RideMatchingSystem();

        // Register drivers around Bangalore coordinates
        system.registerDriver("d1", "Ravi",    12.9716, 77.5946, RideType.SEDAN);
        system.registerDriver("d2", "Suresh",  12.9720, 77.5950, RideType.MINI);
        system.registerDriver("d3", "Priya",   12.9750, 77.5980, RideType.SUV);
        system.registerDriver("d4", "Amit",    12.9700, 77.5920, RideType.PREMIUM);
        system.registerDriver("d5", "Neha",    12.9780, 77.6010, RideType.SEDAN);
        system.registerDriver("d6", "Kumar",   12.9690, 77.5900, RideType.MINI);
        system.registerDriver("d7", "Divya",   12.9730, 77.5970, RideType.SEDAN);
        system.registerDriver("d8", "Raj",     12.9760, 77.5990, RideType.SUV);

        // Register riders
        system.registerRider("r1", "Alice", 12.9715, 77.5945);
        system.registerRider("r2", "Bob",   12.9740, 77.5965);
        system.registerRider("r3", "Carol", 12.9700, 77.5930);

        // Request rides
        Trip t1 = system.requestRide("r1", 12.9800, 77.6050, RideType.SEDAN);
        Trip t2 = system.requestRide("r2", 12.9850, 77.6100, RideType.MINI);
        Trip t3 = system.requestRide("r3", 12.9900, 77.6150, RideType.SUV);

        system.showDashboard();

        // Complete trips
        if (t1 != null && t1.status == TripStatus.MATCHED) system.completeTrip(t1.id);
        if (t2 != null && t2.status == TripStatus.MATCHED) system.completeTrip(t2.id);
        if (t3 != null && t3.status == TripStatus.MATCHED) system.completeTrip(t3.id);

        system.showDashboard();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Request ride  2. Complete trip  3. Cancel trip  4. Dashboard  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Rider ID: "); String rid = scanner.nextLine();
                    System.out.print("Dest lat lng: "); double lat = scanner.nextDouble(); double lng = scanner.nextDouble(); scanner.nextLine();
                    System.out.print("Type (MINI/SEDAN/SUV/PREMIUM): ");
                    system.requestRide(rid, lat, lng, RideType.valueOf(scanner.nextLine().toUpperCase())); break;
                case 2: System.out.print("Trip ID: "); system.completeTrip(scanner.nextLine()); break;
                case 3: System.out.print("Trip ID: "); system.cancelTrip(scanner.nextLine()); break;
                case 4: system.showDashboard(); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
