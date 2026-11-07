package com.desaysv.ivi.vdb.event.id.cabin.bean;

import android.os.Bundle;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLUpdateMessage {
    private int moduleType = VDValueCabinLan.UpdateModules.MODULE_OTHERS;
    private String checkSum = null;

    public int getModuleType() {
        return this.moduleType;
    }

    public void setModuleType(int i) {
        this.moduleType = i;
    }

    public String getCheckSum() {
        return this.checkSum;
    }

    public void setCheckSum(String str) {
        this.checkSum = str;
    }

    public String toString() {
        return "VDCLUpdateMessage{moduleType=" + this.moduleType + ", checkSum='" + this.checkSum + "'}";
    }

    public static Bundle createPayload(VDCLUpdateMessage vDCLUpdateMessage) {
        Bundle bundle = new Bundle();
        bundle.putInt(VDValueCabinLan.MODULE_TYPE, vDCLUpdateMessage.getModuleType());
        bundle.putString(VDValueCabinLan.CHECK_SUM, vDCLUpdateMessage.getCheckSum());
        return bundle;
    }

    public static VDEvent createEvent(int i, VDCLUpdateMessage vDCLUpdateMessage) {
        return new VDEvent(i, createPayload(vDCLUpdateMessage));
    }
}
