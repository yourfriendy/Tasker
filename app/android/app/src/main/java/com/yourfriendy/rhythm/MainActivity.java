package com.yourfriendy.rhythm;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle b) {
        registerPlugin(ApkInstaller.class);
        super.onCreate(b);
    }
}
