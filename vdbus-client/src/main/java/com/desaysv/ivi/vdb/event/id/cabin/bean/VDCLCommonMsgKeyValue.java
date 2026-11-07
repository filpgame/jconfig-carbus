package com.desaysv.ivi.vdb.event.id.cabin.bean;

import java.util.Arrays;

public class VDCLCommonMsgKeyValue {
    public String key = "";
    public int[] value;

    public String toString() {
        return "VDCLCommonMsgKeyValue{key='" + this.key + "', value=" + Arrays.toString(this.value) + '}';
    }
}
