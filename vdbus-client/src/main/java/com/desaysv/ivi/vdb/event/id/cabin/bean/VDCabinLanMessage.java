package com.desaysv.ivi.vdb.event.id.cabin.bean;

import android.os.Bundle;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.id.cabin.VDValueCabinLan;

public class VDCabinLanMessage {
    private static final String BUNDLE_KEY_MSG_DATA = "CabinLanMessage_MsgData";
    private static final String BUNDLE_KEY_MSG_ID = "CabinLanMessage_MsgID";
    private static final String PREFIX_CLASS_NAME = "CabinLanMessage_";
    private static final String TAG = "VDCabinLanMessage";
    public static VDCabinLanMessage cabinLanMessage = new VDCabinLanMessage();
    private int msgID;
    private int msgResult = 0;
    private String msg = null;

    public int getMsgResult() {
        return this.msgResult;
    }

    public void setMsgResult(int i) {
        this.msgResult = i;
    }

    public int getMsgID() {
        return this.msgID;
    }

    public void setMsgID(int i) {
        this.msgID = i;
    }

    public String getMsg() {
        return this.msg;
    }

    public void setMsg(String str) {
        this.msg = str;
    }

    public String toString() {
        return "VDCabinLanMessage{msgResult=" + this.msgResult + ", msgID=" + this.msgID + ", msg='" + this.msg + "'}";
    }

    public static VDCabinLanMessage getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        cabinLanMessage.setMsgResult(vDEvent.getPayload().getInt(VDValueCabinLan.RESULT_TYPE));
        cabinLanMessage.setMsgID(vDEvent.getPayload().getInt(BUNDLE_KEY_MSG_ID));
        cabinLanMessage.setMsg(vDEvent.getPayload().getString(BUNDLE_KEY_MSG_DATA));
        return cabinLanMessage;
    }

    public static Bundle createPayload(VDCabinLanMessage vDCabinLanMessage) {
        Bundle bundle = new Bundle();
        bundle.putInt(BUNDLE_KEY_MSG_ID, vDCabinLanMessage.getMsgID());
        bundle.putString(BUNDLE_KEY_MSG_DATA, vDCabinLanMessage.getMsg());
        return bundle;
    }

    public static VDEvent createEvent(int i, VDCabinLanMessage vDCabinLanMessage) {
        return new VDEvent(i, createPayload(vDCabinLanMessage));
    }

    public static VDEvent createGetEvent(int i, VDCabinLanMessage vDCabinLanMessage) {
        return createEvent(i, vDCabinLanMessage);
    }
}
