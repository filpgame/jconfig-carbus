package com.desaysv.ivi.vdb.event.id.cabin.bean;

import android.os.Bundle;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLDisplayRequestInfo {
    int reqExtend;
    int displayId = -1;
    int requesterId = -1;

    public int getDisplayId() {
        return this.displayId;
    }

    public void setDisplayId(int i) {
        this.displayId = i;
    }

    public int getRequesterId() {
        return this.requesterId;
    }

    public void setRequesterId(int i) {
        this.requesterId = i;
    }

    public int getReqExtend() {
        return this.reqExtend;
    }

    public void setReqExtend(int i) {
        this.reqExtend = i;
    }

    public String toString() {
        return "VDCLDisplayRequestInfo{displayId=" + this.displayId + ", requesterId=" + this.requesterId + ", reqExtend=" + this.reqExtend + '}';
    }

    public static Bundle createPayload(VDCLDisplayRequestInfo vDCLDisplayRequestInfo) {
        Bundle bundle = new Bundle();
        bundle.putInt(VDValueCabinLan.CABIN_ID, vDCLDisplayRequestInfo.getDisplayId());
        return bundle;
    }

    public static VDEvent createEvent(int i, VDCLDisplayRequestInfo vDCLDisplayRequestInfo) {
        return new VDEvent(i, createPayload(vDCLDisplayRequestInfo));
    }

    public static VDEvent createGetEvent(int i, VDCLDisplayRequestInfo vDCLDisplayRequestInfo) {
        Bundle bundle = new Bundle();
        bundle.putInt(VDValueCabinLan.CABIN_ID, vDCLDisplayRequestInfo.getDisplayId());
        return new VDEvent(i, bundle);
    }
}
