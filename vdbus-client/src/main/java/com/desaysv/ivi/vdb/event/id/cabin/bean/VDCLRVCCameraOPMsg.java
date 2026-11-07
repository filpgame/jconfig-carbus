package com.desaysv.ivi.vdb.event.id.cabin.bean;

import android.os.Bundle;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLRVCCameraOPMsg {
    private String cameraOP = null;
    private int params;
    private boolean result;

    public boolean isResult() {
        return this.result;
    }

    public void setResult(boolean z) {
        this.result = z;
    }

    public String getCameraOP() {
        return this.cameraOP;
    }

    public void setCameraOP(String str) {
        this.cameraOP = str;
    }

    public int getParams() {
        return this.params;
    }

    public void setParams(int i) {
        this.params = i;
    }

    public String toString() {
        return "VDCLRVCCameraOPMsg{result=" + this.result + ", cameraOP='" + this.cameraOP + "', params=" + this.params + '}';
    }

    public static VDCLRVCCameraOPMsg getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        VDCLRVCCameraOPMsg vDCLRVCCameraOPMsg = new VDCLRVCCameraOPMsg();
        vDCLRVCCameraOPMsg.setResult(vDEvent.getPayload().getBoolean(VDValueCabinLan.RESULT_STATUS));
        return vDCLRVCCameraOPMsg;
    }

    public static Bundle createPayload(VDCLRVCCameraOPMsg vDCLRVCCameraOPMsg) {
        Bundle bundle = new Bundle();
        bundle.putString(VDValueCabinLan.CAMERA_OP, vDCLRVCCameraOPMsg.getCameraOP());
        bundle.putInt(VDValueCabinLan.CAMERA_PARAMS, vDCLRVCCameraOPMsg.getParams());
        return bundle;
    }

    public static VDEvent createEvent(int i, VDCLRVCCameraOPMsg vDCLRVCCameraOPMsg) {
        return new VDEvent(i, createPayload(vDCLRVCCameraOPMsg));
    }
}
