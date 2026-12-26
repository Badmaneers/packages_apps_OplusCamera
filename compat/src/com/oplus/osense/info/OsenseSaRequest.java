package com.oplus.osense.info;

public class OsenseSaRequest {
    public String scene;
    public String action;
    public int timeout;

    public OsenseSaRequest(String scene, String action, int timeout) {
        this.scene = scene;
        this.action = action;
        this.timeout = timeout;
    }
}
