import java.util.*;

/**
 * ============================================================
 * TRAFFIC ROUTING & OPTIMIZATION SYSTEM
 * ============================================================
 *
 * CONCEPT: Graph-based traffic routing using Dijkstra, A*, and
 * dynamic traffic-aware routing. Simulates a city road network
 * with real-time congestion, multiple route suggestions, and ETA.
 *
 * SYSTEM DESIGN INTERVIEW — "Design Google Maps / Navigation":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Components:                                              │
 * │ 1. Graph Service — road network as weighted graph       │
 * │ 2. Routing Engine — Dijkstra / A* / Contraction Hier.  │
 * │ 3. Traffic Service — real-time traffic data             │
 * │ 4. ETA Service — time estimates using live data         │
 * │ 5. Geocoding — address ↔ coordinates                   │
 * │ 6. Map Tiles — rendering the visual map                │
 * └──────────────────────────────────────────────────────────┘
 *
 * ROUTING ALGORITHMS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Dijkstra             │ Optimal, O((V+E) log V)         │
 * │ A*                   │ Heuristic-guided, faster in practice│
 * │ Contraction Hierarchy│ Precomputed shortcuts, microseconds│
 * │ Bidirectional Search │ Search from both ends            │
 * │ ALT (Landmarks)      │ Triangle inequality heuristic    │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * TRAFFIC MODELING:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Free flow            │ No congestion, speed limit       │
 * │ Moderate             │ 70-90% of free flow speed        │
 * │ Heavy                │ 40-70% of free flow speed        │
 * │ Gridlock             │ < 40% of free flow speed         │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class TrafficRoutingSystem {

    // ==================== DATA MODELS ====================

    enum RoadType { HIGHWAY, ARTERIAL, LOCAL, RESIDENTIAL }
    enum TrafficLevel { FREE_FLOW, MODERATE, HEAVY, GRIDLOCK }

    static class Intersection {
        String id, name;
        double lat, lng;

        Intersection(String id, String name, double lat, double lng) {
            this.id = id; this.name = name; this.lat = lat; this.lng = lng;
        }
    }

    static class Road {
        String id, name;
        String fromId, toId;
        double distanceKm;
        int speedLimitKph;
        RoadType type;
        double trafficMultiplier; // 1.0 = free flow, > 1 = slower
        boolean bidirectional;

        Road(String id, String name, String from, String to, double distKm,
             int speedLimit, RoadType type, boolean bidirectional) {
            this.id = id; this.name = name; this.fromId = from; this.toId = to;
            this.distanceKm = distKm; this.speedLimitKph = speedLimit;
            this.type = type; this.bidirectional = bidirectional;
            this.trafficMultiplier = 1.0;
        }

        /** Travel time in minutes considering traffic */
        double getTravelTimeMin() {
            double effectiveSpeed = speedLimitKph / trafficMultiplier;
            return (distanceKm / effectiveSpeed) * 60;
        }

        TrafficLevel getTrafficLevel() {
            if (trafficMultiplier <= 1.1) return TrafficLevel.FREE_FLOW;
            if (trafficMultiplier <= 1.5) return TrafficLevel.MODERATE;
            if (trafficMultiplier <= 2.5) return TrafficLevel.HEAVY;
            return TrafficLevel.GRIDLOCK;
        }
    }

    static class Route {
        List<String> path;
        List<Road> roads;
        double totalDistanceKm;
        double totalTimeMin;
        String description;

        Route(List<String> path, List<Road> roads, double dist, double time) {
            this.path = path; this.roads = roads;
            this.totalDistanceKm = dist; this.totalTimeMin = time;
        }
    }

    // ==================== GRAPH ====================

    private Map<String, Intersection> intersections = new LinkedHashMap<>();

    /** Adjacency list: intersectionId → list of roads */
    private Map<String, List<Road>> adjacency = new HashMap<>();

    private Map<String, Road> roads = new LinkedHashMap<>();
    private int roadCounter = 0;

    // ==================== BUILD NETWORK ====================

    public void addIntersection(String id, String name, double lat, double lng) {
        intersections.put(id, new Intersection(id, name, lat, lng));
        adjacency.putIfAbsent(id, new ArrayList<>());
    }

    public Road addRoad(String name, String from, String to, double distKm,
                        int speedLimit, RoadType type, boolean bidirectional) {
        String id = "road-" + (++roadCounter);
        Road road = new Road(id, name, from, to, distKm, speedLimit, type, bidirectional);
        roads.put(id, road);

        adjacency.computeIfAbsent(from, k -> new ArrayList<>()).add(road);
        if (bidirectional) {
            Road reverse = new Road(id + "-rev", name, to, from, distKm, speedLimit, type, false);
            reverse.trafficMultiplier = road.trafficMultiplier;
            adjacency.computeIfAbsent(to, k -> new ArrayList<>()).add(reverse);
        }
        return road;
    }

    // ==================== TRAFFIC SIMULATION ====================

    /**
     * UPDATE TRAFFIC — Simulate real-time traffic conditions
     *
     * INTERVIEW: In production:
     * - GPS data from millions of phones → speed on each road segment
     * - Historical patterns (rush hour, weekends)
     * - Real-time events (accidents, construction)
     * - ML models for prediction
     */
    public void updateTraffic(String roadId, double multiplier) {
        Road road = roads.get(roadId);
        if (road != null) {
            road.trafficMultiplier = multiplier;
        }
    }

    public void simulateRushHour() {
        Random rand = new Random(42);
        System.out.println("  [TRAFFIC] Simulating rush hour conditions...");
        for (Road road : roads.values()) {
            switch (road.type) {
                case HIGHWAY: road.trafficMultiplier = 1.5 + rand.nextDouble() * 1.5; break;
                case ARTERIAL: road.trafficMultiplier = 1.3 + rand.nextDouble() * 1.2; break;
                case LOCAL: road.trafficMultiplier = 1.0 + rand.nextDouble() * 0.5; break;
                case RESIDENTIAL: road.trafficMultiplier = 1.0 + rand.nextDouble() * 0.2; break;
            }
        }
    }

    public void clearTraffic() {
        for (Road road : roads.values()) road.trafficMultiplier = 1.0;
        System.out.println("  [TRAFFIC] All roads cleared to free flow.");
    }

    // ==================== ROUTING ALGORITHMS ====================

    /**
     * DIJKSTRA — Shortest path by travel time (traffic-aware)
     *
     * INTERVIEW: Classic single-source shortest path.
     * Weight = travel time (not distance!) considering traffic.
     *
     * Time: O((V + E) log V) with priority queue
     * Space: O(V)
     */
    public Route dijkstra(String startId, String endId) {
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Map<String, Road> prevRoad = new HashMap<>();
        PriorityQueue<String[]> pq = new PriorityQueue<>(
            Comparator.comparingDouble(a -> Double.parseDouble(a[1])));

        for (String id : intersections.keySet()) dist.put(id, Double.MAX_VALUE);
        dist.put(startId, 0.0);
        pq.offer(new String[]{startId, "0"});

        while (!pq.isEmpty()) {
            String[] current = pq.poll();
            String nodeId = current[0];
            double nodeDist = Double.parseDouble(current[1]);

            if (nodeId.equals(endId)) break;
            if (nodeDist > dist.get(nodeId)) continue; // Stale entry

            for (Road road : adjacency.getOrDefault(nodeId, Collections.emptyList())) {
                String neighbor = road.toId;
                double newDist = dist.get(nodeId) + road.getTravelTimeMin();

                if (newDist < dist.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    dist.put(neighbor, newDist);
                    prev.put(neighbor, nodeId);
                    prevRoad.put(neighbor, road);
                    pq.offer(new String[]{neighbor, String.valueOf(newDist)});
                }
            }
        }

        return buildRoute(startId, endId, prev, prevRoad, dist);
    }

    /**
     * A* SEARCH — Heuristic-guided shortest path
     *
     * INTERVIEW: A* uses f(n) = g(n) + h(n)
     * g(n) = actual cost from start to n
     * h(n) = heuristic estimate from n to goal
     *
     * Heuristic must be admissible (never overestimate).
     * We use straight-line distance / max_speed as heuristic.
     * A* explores fewer nodes than Dijkstra for point-to-point.
     */
    public Route aStarSearch(String startId, String endId) {
        Intersection goal = intersections.get(endId);
        if (goal == null) return null;

        Map<String, Double> gScore = new HashMap<>();
        Map<String, Double> fScore = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Map<String, Road> prevRoad = new HashMap<>();

        PriorityQueue<String[]> openSet = new PriorityQueue<>(
            Comparator.comparingDouble(a -> Double.parseDouble(a[1])));

        for (String id : intersections.keySet()) {
            gScore.put(id, Double.MAX_VALUE);
            fScore.put(id, Double.MAX_VALUE);
        }

        gScore.put(startId, 0.0);
        fScore.put(startId, heuristic(startId, endId));
        openSet.offer(new String[]{startId, String.valueOf(fScore.get(startId))});

        Set<String> closed = new HashSet<>();

        while (!openSet.isEmpty()) {
            String current = openSet.poll()[0];
            if (current.equals(endId)) break;
            if (closed.contains(current)) continue;
            closed.add(current);

            for (Road road : adjacency.getOrDefault(current, Collections.emptyList())) {
                String neighbor = road.toId;
                if (closed.contains(neighbor)) continue;

                double tentativeG = gScore.get(current) + road.getTravelTimeMin();
                if (tentativeG < gScore.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    gScore.put(neighbor, tentativeG);
                    fScore.put(neighbor, tentativeG + heuristic(neighbor, endId));
                    prev.put(neighbor, current);
                    prevRoad.put(neighbor, road);
                    openSet.offer(new String[]{neighbor, String.valueOf(fScore.get(neighbor))});
                }
            }
        }

        return buildRoute(startId, endId, prev, prevRoad, gScore);
    }

    /** Heuristic: straight-line distance / max speed → min possible time */
    private double heuristic(String fromId, String toId) {
        Intersection from = intersections.get(fromId);
        Intersection to = intersections.get(toId);
        double dist = haversineDistance(from.lat, from.lng, to.lat, to.lng);
        return (dist / 120) * 60; // Optimistic: 120 kph max speed
    }

    /** Haversine distance in km */
    private double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLng/2) * Math.sin(dLng/2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
    }

    // ==================== ALTERNATIVE ROUTES ====================

    /**
     * FIND ALTERNATIVE ROUTES — K shortest paths
     *
     * INTERVIEW: Google Maps shows 3 routes. Approach:
     * 1. Find shortest path
     * 2. Penalize edges on shortest path
     * 3. Find next shortest path
     * 4. Repeat
     *
     * More sophisticated: Yen's K-Shortest Paths algorithm
     */
    public List<Route> findAlternativeRoutes(String startId, String endId, int k) {
        List<Route> routes = new ArrayList<>();

        // Save original traffic
        Map<String, Double> originalTraffic = new HashMap<>();
        for (Road road : roads.values()) originalTraffic.put(road.id, road.trafficMultiplier);

        for (int i = 0; i < k; i++) {
            Route route = dijkstra(startId, endId);
            if (route != null) {
                routes.add(route);
                // Penalize roads used in this route
                for (Road road : route.roads) {
                    road.trafficMultiplier *= 2.0;
                }
            }
        }

        // Restore original traffic
        for (Road road : roads.values()) {
            road.trafficMultiplier = originalTraffic.getOrDefault(road.id, 1.0);
        }

        return routes;
    }

    // ==================== HELPERS ====================

    private Route buildRoute(String start, String end, Map<String, String> prev,
                              Map<String, Road> prevRoad, Map<String, Double> dist) {
        if (!prev.containsKey(end) && !start.equals(end)) return null;

        List<String> path = new ArrayList<>();
        List<Road> routeRoads = new ArrayList<>();
        String current = end;

        while (current != null) {
            path.add(current);
            Road road = prevRoad.get(current);
            if (road != null) routeRoads.add(road);
            current = prev.get(current);
        }

        Collections.reverse(path);
        Collections.reverse(routeRoads);

        double totalDist = routeRoads.stream().mapToDouble(r -> r.distanceKm).sum();
        double totalTime = dist.getOrDefault(end, 0.0);

        return new Route(path, routeRoads, totalDist, totalTime);
    }

    // ==================== DISPLAY ====================

    public void showRoute(Route route, String label) {
        if (route == null) { System.out.println("  No route found!"); return; }

        System.out.printf("\n  Route (%s): %.1f km, ETA %.0f min%n", label,
            route.totalDistanceKm, route.totalTimeMin);

        for (int i = 0; i < route.roads.size(); i++) {
            Road road = route.roads.get(i);
            Intersection from = intersections.get(road.fromId);
            String traffic = road.getTrafficLevel().toString();
            System.out.printf("  %2d. %-20s → %-15s (%.1f km, %.1f min) [%s]%n",
                i + 1, from.name, road.name, road.distanceKm,
                road.getTravelTimeMin(), traffic);
        }
        Intersection last = intersections.get(route.path.get(route.path.size() - 1));
        System.out.printf("  Arrive at: %s%n", last.name);
    }

    public void showTrafficMap() {
        System.out.println("\n  Traffic Map:");
        for (Road road : roads.values()) {
            String color = road.getTrafficLevel() == TrafficLevel.FREE_FLOW ? "🟢" :
                          road.getTrafficLevel() == TrafficLevel.MODERATE ? "🟡" :
                          road.getTrafficLevel() == TrafficLevel.HEAVY ? "🟠" : "🔴";
            System.out.printf("  %s %-25s %-10s %3d kph → %3d kph  %.1f min%n",
                color, road.name, road.type,
                road.speedLimitKph, (int)(road.speedLimitKph / road.trafficMultiplier),
                road.getTravelTimeMin());
        }
    }

    public void showNetwork() {
        System.out.println("\n  ╔═══════════════════════════════════╗");
        System.out.println("  ║   Traffic Routing Dashboard       ║");
        System.out.println("  ╠═══════════════════════════════════╣");
        System.out.printf("  ║  Intersections:  %-17d ║%n", intersections.size());
        System.out.printf("  ║  Roads:          %-17d ║%n", roads.size());
        long congested = roads.values().stream().filter(r -> r.trafficMultiplier > 1.5).count();
        System.out.printf("  ║  Congested roads: %-16d ║%n", congested);
        System.out.println("  ╚═══════════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Traffic Routing & Optimization System =====\n");

        TrafficRoutingSystem system = new TrafficRoutingSystem();

        // Build city road network (simplified San Francisco-like grid)
        system.addIntersection("A", "Downtown", 37.7749, -122.4194);
        system.addIntersection("B", "Financial Dist", 37.7929, -122.3971);
        system.addIntersection("C", "SoMa", 37.7749, -122.4094);
        system.addIntersection("D", "Mission", 37.7599, -122.4148);
        system.addIntersection("E", "Castro", 37.7609, -122.4350);
        system.addIntersection("F", "Sunset", 37.7549, -122.4894);
        system.addIntersection("G", "Richmond", 37.7799, -122.4794);
        system.addIntersection("H", "Marina", 37.8009, -122.4364);
        system.addIntersection("I", "North Beach", 37.8060, -122.4103);
        system.addIntersection("J", "Bayview", 37.7349, -122.3894);

        // Roads (name, from, to, distance, speed, type, bidirectional)
        system.addRoad("Market St", "A", "C", 1.2, 40, RoadType.ARTERIAL, true);
        system.addRoad("Mission St", "A", "D", 2.0, 40, RoadType.ARTERIAL, true);
        system.addRoad("Van Ness Ave", "A", "H", 3.0, 45, RoadType.ARTERIAL, true);
        system.addRoad("I-280 South", "C", "J", 5.0, 100, RoadType.HIGHWAY, true);
        system.addRoad("Embarcadero", "B", "I", 2.5, 40, RoadType.ARTERIAL, true);
        system.addRoad("Bay Bridge On", "B", "C", 1.5, 35, RoadType.ARTERIAL, true);
        system.addRoad("Castro St", "D", "E", 1.0, 30, RoadType.LOCAL, true);
        system.addRoad("19th Ave", "E", "F", 3.5, 55, RoadType.ARTERIAL, true);
        system.addRoad("Geary Blvd", "G", "A", 4.0, 45, RoadType.ARTERIAL, true);
        system.addRoad("Sunset Blvd", "F", "G", 3.0, 50, RoadType.ARTERIAL, true);
        system.addRoad("Lombard St", "H", "I", 1.5, 25, RoadType.LOCAL, true);
        system.addRoad("3rd St", "C", "D", 1.8, 35, RoadType.ARTERIAL, true);
        system.addRoad("Cesar Chavez", "D", "J", 3.0, 40, RoadType.ARTERIAL, true);
        system.addRoad("Golden Gate", "H", "G", 2.5, 55, RoadType.HIGHWAY, true);

        // Route: Downtown to Bayview (no traffic)
        System.out.println("--- Route: Downtown → Bayview (Free Flow) ---");
        Route route1 = system.dijkstra("A", "J");
        system.showRoute(route1, "Dijkstra");

        Route routeAStar = system.aStarSearch("A", "J");
        system.showRoute(routeAStar, "A*");

        // Simulate rush hour
        System.out.println("\n--- Rush Hour Traffic ---");
        system.simulateRushHour();
        system.showTrafficMap();

        // Route with traffic
        Route routeTraffic = system.dijkstra("A", "J");
        system.showRoute(routeTraffic, "With Traffic");

        // Alternative routes
        System.out.println("\n--- Alternative Routes (Downtown → Sunset) ---");
        List<Route> alternatives = system.findAlternativeRoutes("A", "F", 3);
        for (int i = 0; i < alternatives.size(); i++) {
            system.showRoute(alternatives.get(i), "Option " + (i + 1));
        }

        system.showNetwork();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Route  2. Traffic map  3. Rush hour  4. Clear traffic  5. Alt routes  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("From: "); String from = scanner.nextLine();
                    System.out.print("To: "); String to = scanner.nextLine();
                    system.showRoute(system.dijkstra(from, to), "Dijkstra"); break;
                case 2: system.showTrafficMap(); break;
                case 3: system.simulateRushHour(); system.showTrafficMap(); break;
                case 4: system.clearTraffic(); break;
                case 5:
                    System.out.print("From: "); String af = scanner.nextLine();
                    System.out.print("To: "); String at = scanner.nextLine();
                    List<Route> alts = system.findAlternativeRoutes(af, at, 3);
                    for (int i = 0; i < alts.size(); i++) system.showRoute(alts.get(i), "Option " + (i+1));
                    break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
