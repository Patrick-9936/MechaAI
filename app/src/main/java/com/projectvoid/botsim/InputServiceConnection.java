package com.projectvoid.botsim;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;

/**
 * ServiceConnection for the Shizuku UserService running {@link ShizukuInputService}.
 * Updates {@link AdbInput} connection state and status lines.
 * (was com.projectvoid.botsim.a)
 */
public final class InputServiceConnection implements ServiceConnection {
    @Override // android.content.ServiceConnection
    public final void onBindingDied(ComponentName componentName) {
        AdbInput.L = false;
        AdbInput.O = "UserService: binding died";
        Context context = AdbInput.J;
        if (AdbInput.K == null && context != null) {
            AdbInput.w(context);
        }
        ShizukuState.b();
    }

    @Override // android.content.ServiceConnection
    public final void onNullBinding(ComponentName componentName) {
        AdbInput.L = false;
        AdbInput.O = "UserService: null binding";
        Context context = AdbInput.J;
        if (AdbInput.K == null && context != null) {
            AdbInput.w(context);
        }
        ShizukuState.b();
    }

    @Override // android.content.ServiceConnection
    public final void onServiceConnected(ComponentName componentName, IBinder binder) {
        String selfTest;
        AdbInput.L = false;
        if (binder == null || !binder.pingBinder()) {
            AdbInput.O = L10n.c("UserService вернул мёртвый binder");
            Context context = AdbInput.J;
            if (AdbInput.K == null && context != null) {
                AdbInput.w(context);
            }
            ShizukuState.b();
            return;
        }
        IShizukuInput service = IShizukuInput.Stub.asInterface(binder);
        try {
            selfTest = service.selfTest();
        } catch (Throwable th) {
            AdbInput.O = "selfTest: " + th.getClass().getSimpleName() + ": " + th.getMessage();
            selfTest = null;
        }
        if (selfTest == null || selfTest.contains("INJECTOR_ERR")) {
            StringBuilder sb = new StringBuilder();
            sb.append(L10n.c("сервис: "));
            if (selfTest == null) {
                selfTest = L10n.c("недоступен");
            }
            sb.append(selfTest);
            AdbInput.O = sb.toString();
            Context context = AdbInput.J;
            if (AdbInput.K == null && context != null) {
                AdbInput.w(context);
            }
            ShizukuState.b();
            return;
        }
        AdbInput.O = L10n.c("UserService привязан · ") + selfTest;
        AdbInput current = AdbInput.K;
        if (current != null) {
            current.a = service;
            current.g = 0;
            current.h = false;
            AdbInput.N = "UserService OK · ".concat(selfTest);
        } else {
            AdbInput created = new AdbInput(null);
            created.a = service;
            AdbInput.K = created;
            AdbInput.N = "UserService OK · ".concat(selfTest);
        }
        AdbInput.M = "";
        AdbInput.P = 0;
        ShizukuState.b();
    }

    @Override // android.content.ServiceConnection
    public final void onServiceDisconnected(ComponentName componentName) {
        AdbInput current = AdbInput.K;
        if (current != null) {
            current.a = null;
        }
        AdbInput.O = L10n.c("UserService отключён (процесс умер?)");
        Context context = AdbInput.J;
        if (context != null && ShizukuState.a()) {
            AdbInput.P = 0;
            AdbInput.I.postDelayed(new AdbBindRunnable(context, 2), 800L);
        }
        ShizukuState.b();
    }
}
