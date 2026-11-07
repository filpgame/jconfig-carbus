package com.desaysv.ivi.vdb.event.base;

import android.os.Bundle;

public abstract class VDBundleParcelable {
    protected abstract void readFromBundle(Bundle bundle);

    protected abstract void writeToBundle(Bundle bundle);
}
