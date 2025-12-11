package com.healthcheck.service;

import com.healthcheck.model.ServerCheckResponse;
import com.healthcheck.model.ServerPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

@Service
public class HealthCheckService {

    private static final Logger logger = LoggerFactory.getLogger(HealthCheckService.class);
    private static final int TIMEOUT_MS = 5000;
    private static final int MAX_THREADS = 20;

    public List<ServerCheckResponse> checkServers(List<ServerPort> serverPorts) {
        logger.info("Starting health check for {} servers", serverPorts.size());
        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(MAX_THREADS);
        List<Future<ServerCheckResponse>> futures = new ArrayList<>();

        for (ServerPort serverPort : serverPorts) {
            futures.add(executor.submit(() -> pingServer(serverPort.getAppServerIp(), serverPort.getPortNum())));
        }

        List<ServerCheckResponse> results = new ArrayList<>();
        for (Future<ServerCheckResponse> future : futures) {
            try {
                results.add(future.get(TIMEOUT_MS + 1000, TimeUnit.MILLISECONDS));
            } catch (Exception e) {
                logger.error("Failed to get result from future: {}", e.getMessage());
                results.add(createErrorResponse("unknown", 0, "Failed to get result: " + e.getMessage()));
            }
        }

        executor.shutdown();

        long totalTime = System.currentTimeMillis() - startTime;
        long onCount = results.stream().filter(r -> "ON".equals(r.getStatus())).count();
        long offCount = results.stream().filter(r -> "OFF".equals(r.getStatus())).count();
        long errorCount = results.stream().filter(r -> "ERROR".equals(r.getStatus())).count();

        logger.info("Health check completed in {}ms - ON: {}, OFF: {}, ERROR: {}",
                totalTime, onCount, offCount, errorCount);

        return results;
    }

    private ServerCheckResponse pingServer(String ip, int port) {
        long startTime = System.currentTimeMillis();
        Socket socket = null;

        try {
            logger.debug("Attempting to connect to {}:{}", ip, port);
            socket = new Socket();
            socket.connect(new InetSocketAddress(ip, port), TIMEOUT_MS);
            long responseTime = System.currentTimeMillis() - startTime;

            logger.info("{}:{} is ON ({}ms)", ip, port, responseTime);
            ServerCheckResponse response = new ServerCheckResponse(ip, port, "ON");
            response.setResponseTimeMs(responseTime);
            return response;

        } catch (SocketTimeoutException e) {
            logger.warn("{}:{} is OFF - Connection timeout after {}ms", ip, port, TIMEOUT_MS);
            ServerCheckResponse response = new ServerCheckResponse(ip, port, "OFF");
            response.setError("Connection timeout after " + TIMEOUT_MS + "ms");
            return response;

        } catch (IOException e) {
            logger.warn("{}:{} is OFF - {}", ip, port, e.getMessage());
            ServerCheckResponse response = new ServerCheckResponse(ip, port, "OFF");
            response.setError("Connection failed: " + e.getMessage());
            return response;

        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private ServerCheckResponse createErrorResponse(String ip, int port, String error) {
        ServerCheckResponse response = new ServerCheckResponse(ip, port, "ERROR");
        response.setError(error);
        return response;
    }
}
