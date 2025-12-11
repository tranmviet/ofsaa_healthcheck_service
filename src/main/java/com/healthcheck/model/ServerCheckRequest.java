package com.healthcheck.model;

import java.util.List;

public class ServerCheckRequest {
    private List<ServerTarget> servers;

    public List<ServerTarget> getServers() {
        return servers;
    }

    public void setServers(List<ServerTarget> servers) {
        this.servers = servers;
    }

    public static class ServerTarget {
        private String ip;
        private int port;

        public String getIp() {
            return ip;
        }

        public void setIp(String ip) {
            this.ip = ip;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }
    }
}