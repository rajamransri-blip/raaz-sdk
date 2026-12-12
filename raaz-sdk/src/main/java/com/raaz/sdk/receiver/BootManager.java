package com.raaz.sdk.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.raaz.sdk.RAAZSDK;
import com.raaz.sdk.RaazConfig;
import com.raaz.sdk.engine.LogManager;

public class BootManager extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                || "android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            RaazConfig cfg = RaazConfig.load(context);
            if (cfg.autoStartOnBoot) {
                LogManager.log("BOOT", "Auto-starting RAAZ SDK on device boot");
                RAAZSDK.start(context);
            }
        }
    }
}
