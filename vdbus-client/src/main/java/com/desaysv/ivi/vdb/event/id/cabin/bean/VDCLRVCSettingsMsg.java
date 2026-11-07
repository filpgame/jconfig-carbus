package com.desaysv.ivi.vdb.event.id.cabin.bean;

import android.os.Bundle;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCLRVCSettingsMsg {
    private boolean result;
    private String settingId = null;
    private String settingValue = null;

    public boolean isResult() {
        return this.result;
    }

    public void setResult(boolean z) {
        this.result = z;
    }

    public String getSettingId() {
        return this.settingId;
    }

    public void setSettingId(String str) {
        this.settingId = str;
    }

    public String getSettingValue() {
        return this.settingValue;
    }

    public void setSettingValue(String str) {
        this.settingValue = str;
    }

    public String toString() {
        return "VDCLRVCSettingsMsg{result=" + this.result + ", settingId='" + this.settingId + "', settingValue='" + this.settingValue + "'}";
    }

    public static VDCLRVCSettingsMsg getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        VDCLRVCSettingsMsg vDCLRVCSettingsMsg = new VDCLRVCSettingsMsg();
        vDCLRVCSettingsMsg.setSettingValue(vDEvent.getPayload().getString("value"));
        return vDCLRVCSettingsMsg;
    }

    public static Bundle createPayload(VDCLRVCSettingsMsg vDCLRVCSettingsMsg) {
        Bundle bundle = new Bundle();
        bundle.putString(VDValueCabinLan.CABIN_ID, vDCLRVCSettingsMsg.getSettingId());
        bundle.putString("value", vDCLRVCSettingsMsg.getSettingValue());
        return bundle;
    }

    public static VDEvent createEvent(int i, VDCLRVCSettingsMsg vDCLRVCSettingsMsg) {
        return new VDEvent(i, createPayload(vDCLRVCSettingsMsg));
    }

    public static VDEvent createGetEvent(int i, String str) {
        Bundle bundle = new Bundle();
        bundle.putString(VDValueCabinLan.CABIN_ID, str);
        return new VDEvent(i, bundle);
    }
}
