package com.desaysv.ivi.vdb.client.listener;

import com.desaysv.ivi.vdb.event.VDEvent;
import java.util.ArrayList;

public interface VDGetListListener {
    void onVDGetList(ArrayList<VDEvent> arrayList, int i);
}
