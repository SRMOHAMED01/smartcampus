package ma.ensa.smartcampus;

import com.sun.net.httpserver.HttpServer;
import ma.ensa.smartcampus.controllers.*;
import ma.ensa.smartcampus.http.Router;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public final class SmartCampusApp {
    public static void main(String[] args) throws IOException {
        int port = readPort(args.length > 0 ? args[0] : System.getenv("PORT"));
        String host = System.getenv().getOrDefault("BIND_ADDRESS", "0.0.0.0");
        var server = HttpServer.create(new InetSocketAddress(host, port), 0);
        var workers = Executors.newFixedThreadPool(8);
        server.setExecutor(workers);
        server.createContext("/", routes());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(1);
            workers.shutdown();
        }));
        server.start();
        System.out.println("SmartCampus · http://localhost:" + server.getAddress().getPort());
    }

    static Router routes() {
        var router = new Router();
        new HealthController().registerRoutes(router);
        new AuthController().registerRoutes(router);
        new DashboardController().registerRoutes(router);
        new AttendanceController().registerRoutes(router);
        new GradeController().registerRoutes(router);
        new RoomController().registerRoutes(router);
        new WebController().registerRoutes(router);
        return router;
    }

    private static int readPort(String value) {
        if (value == null) return 8080;
        try {
            int port = Integer.parseInt(value);
            if (port >= 0 && port <= 65535) return port;
        } catch (NumberFormatException ignored) {
            // Use the same fallback for malformed and out-of-range ports.
        }
        System.err.println("Port invalide, utilisation du port 8080.");
        return 8080;
    }
}
