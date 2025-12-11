package com.healthcheck.model;

public class ServerPort {
    private String appServerIp;
    private int portNum;
    private String portName;
    private String isPrimary;

    public ServerPort() {
    }

    public ServerPort(String appServerIp, int portNum) {
        this.appServerIp = appServerIp;
        this.portNum = portNum;
    }

    public String getAppServerIp() {
        return appServerIp;
    }

    public void setAppServerIp(String appServerIp) {
        this.appServerIp = appServerIp;
    }

    public int getPortNum() {
        return portNum;
    }

    public void setPortNum(int portNum) {
        this.portNum = portNum;
    }

    public String getPortName() {
        return portName;
    }

    public void setPortName(String portName) {
        this.portName = portName;
    }

    public String getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(String isPrimary) {
        this.isPrimary = isPrimary;
    }

    @Override
    public String toString() {
        return appServerIp + ":" + portNum;
    }
}