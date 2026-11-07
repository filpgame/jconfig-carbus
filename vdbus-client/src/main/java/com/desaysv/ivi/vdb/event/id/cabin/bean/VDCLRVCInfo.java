package com.desaysv.ivi.vdb.event.id.cabin.bean;

import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLRVCInfo {
    int rvcMsg = 1;
    boolean status = false;
    String type = null;
    String value = null;

    public int getRvcMsg() {
        return this.rvcMsg;
    }

    public void setRvcMsg(int i) {
        this.rvcMsg = i;
    }

    public boolean isStatus() {
        return this.status;
    }

    public void setStatus(boolean z) {
        this.status = z;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String str) {
        this.type = str;
    }

    public String getValue() {
        return this.value;
    }

    public void setValue(String str) {
        this.value = str;
    }

    public static VDCLRVCInfo getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        VDCLRVCInfo vDCLRVCInfo = new VDCLRVCInfo();
        vDCLRVCInfo.setRvcMsg(vDEvent.getPayload().getInt(VDValueCabinLan.MSG_TYPE));
        vDCLRVCInfo.setStatus(vDEvent.getPayload().getBoolean(VDKey.STATUS));
        vDCLRVCInfo.setType(vDEvent.getPayload().getString(VDKey.TYPE));
        vDCLRVCInfo.setValue(vDEvent.getPayload().getString("value"));
        return vDCLRVCInfo;
    }
}
