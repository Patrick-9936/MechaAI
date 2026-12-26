package com.projectvoid.botsim;

import android.os.Build;
import android.os.IBinder;
import android.os.Process;
import android.view.InputEvent;
import java.lang.reflect.Method;

/**
 * Shizuku UserService that runs in the shell (uid 2000) or root process and injects
 * InputEvents through the hidden IInputManager.injectInputEvent API.
 */
public class ShizukuInputService extends IShizukuInput.Stub {
    private final String initError;
    private Method injectMethod;
    private Object inputManager;
    private volatile String lastInjectError = "";

    public ShizukuInputService() {
        String error = "";
        try {
            IBinder binder = (IBinder) Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class)
                    .invoke(null, "input");
            if (binder == null) {
                error = "ServiceManager.getService(\"input\") == null";
            } else {
                Object manager = Class.forName("android.hardware.input.IInputManager$Stub")
                        .getMethod("asInterface", IBinder.class)
                        .invoke(null, binder);
                this.inputManager = manager;
                this.injectMethod = manager.getClass().getMethod("injectInputEvent", InputEvent.class, Integer.TYPE);
            }
        } catch (Throwable th) {
            error = th.getClass().getSimpleName() + ": " + th.getMessage();
            this.inputManager = null;
            this.injectMethod = null;
        }
        this.initError = error;
    }

    public void destroy() {
        this.inputManager = null;
        this.injectMethod = null;
    }

    @Override // com.projectvoid.botsim.IShizukuInput
    public boolean inject(InputEvent inputEvent, int i) {
        Object manager = this.inputManager;
        Method method = this.injectMethod;
        if (manager != null && method != null && inputEvent != null) {
            try {
                Object result = method.invoke(manager, inputEvent, Integer.valueOf(i));
                boolean ok = (result instanceof Boolean) && ((Boolean) result).booleanValue();
                this.lastInjectError = ok ? "" : "injectInputEvent returned false";
                return ok;
            } catch (Throwable th) {
                if (th.getCause() != null) {
                    th = th.getCause();
                }
                this.lastInjectError = th.getClass().getSimpleName() + ": " + th.getMessage();
            }
        }
        return false;
    }

    @Override // com.projectvoid.botsim.IShizukuInput
    public String selfTest() {
        StringBuilder sb = new StringBuilder("sdk=");
        sb.append(Build.VERSION.SDK_INT);
        sb.append(" uid=");
        sb.append(Process.myUid());
        sb.append(" manufacturer=");
        sb.append(Build.MANUFACTURER);
        Object manager = this.inputManager;
        if (manager == null) {
            sb.append(" INJECTOR_ERR=");
            sb.append(this.initError);
            return sb.toString();
        }
        try {
            int[] ids = (int[]) manager.getClass().getMethod("getInputDeviceIds", (Class[]) null).invoke(this.inputManager, (Object[]) null);
            sb.append(" inputDevices=");
            sb.append(ids == null ? -1 : ids.length);
        } catch (Throwable th) {
            sb.append(" probeErr=");
            sb.append(th.getClass().getSimpleName());
        }
        if (!this.lastInjectError.isEmpty()) {
            sb.append(" lastInjectErr=");
            sb.append(this.lastInjectError);
        }
        return sb.toString();
    }
}
