package com.oplus.uah.info;

import java.util.ArrayList;

/**
 * AOSP compat data holder for com.oplus.uah.info.UAHEventRequest.
 */
public class UAHEventRequest {
    public int eventId;
    public String packageName;
    public int timeout;
    public ArrayList<?> extra;

    public UAHEventRequest(int eventId, String packageName, int timeout, ArrayList<?> extra) {
        this.eventId = eventId;
        this.packageName = packageName;
        this.timeout = timeout;
        this.extra = extra;
    }
}
