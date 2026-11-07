package com.desaysv.ivi.vdb.event.id.cabin.bean;

import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLUpdateInfo {
    int updateMsg = 0;
    int module = VDValueCabinLan.UpdateModules.MODULE_OTHERS;
    int status = 0;

    public int getUpdateMsg() {
        return this.updateMsg;
    }

    public void setUpdateMsg(int i) {
        this.updateMsg = i;
    }

    public int getModule() {
        return this.module;
    }

    public void setModule(int i) {
        this.module = i;
    }

    public int getStatus() {
        return this.status;
    }

    public void setStatus(int i) {
        this.status = i;
    }

    public static VDCLUpdateInfo getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        VDCLUpdateInfo vDCLUpdateInfo = new VDCLUpdateInfo();
        vDCLUpdateInfo.setUpdateMsg(vDEvent.getPayload().getInt(VDValueCabinLan.MSG_TYPE));
        vDCLUpdateInfo.setModule(vDEvent.getPayload().getInt(VDValueCabinLan.MODULE_TYPE));
        vDCLUpdateInfo.setStatus(vDEvent.getPayload().getInt(VDValueCabinLan.RESULT_STATUS));
        return vDCLUpdateInfo;
    }
}
