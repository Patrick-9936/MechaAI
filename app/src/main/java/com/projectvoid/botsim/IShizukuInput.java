package com.projectvoid.botsim;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.view.InputEvent;

/** Binder interface between the app and its Shizuku UserService input injector. */
public interface IShizukuInput extends IInterface {
    public static final String DESCRIPTOR = "com.projectvoid.botsim.IShizukuInput";

    public static class Default implements IShizukuInput {
        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }

        @Override // com.projectvoid.botsim.IShizukuInput
        public boolean inject(InputEvent inputEvent, int i) {
            return false;
        }

        @Override // com.projectvoid.botsim.IShizukuInput
        public String selfTest() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IShizukuInput {
        static final int TRANSACTION_inject = 1;
        static final int TRANSACTION_selfTest = 2;

        public static class Proxy implements IShizukuInput {
            private IBinder mRemote;

            public Proxy(IBinder iBinder) {
                this.mRemote = iBinder;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IShizukuInput.DESCRIPTOR;
            }

            @Override // com.projectvoid.botsim.IShizukuInput
            public boolean inject(InputEvent inputEvent, int i) {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                try {
                    data.writeInterfaceToken(IShizukuInput.DESCRIPTOR);
                    if (inputEvent != null) {
                        data.writeInt(1);
                        inputEvent.writeToParcel(data, 0);
                    } else {
                        data.writeInt(0);
                    }
                    data.writeInt(i);
                    try {
                        this.mRemote.transact(1, data, reply, 0);
                    } catch (android.os.RemoteException e) {
                        throw new RuntimeException(e);
                    }
                    reply.readException();
                    return reply.readInt() != 0;
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }

            @Override // com.projectvoid.botsim.IShizukuInput
            public String selfTest() {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                try {
                    data.writeInterfaceToken(IShizukuInput.DESCRIPTOR);
                    try {
                        this.mRemote.transact(2, data, reply, 0);
                    } catch (android.os.RemoteException e) {
                        throw new RuntimeException(e);
                    }
                    reply.readException();
                    return reply.readString();
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }
        }

        public Stub() {
            attachInterface(this, IShizukuInput.DESCRIPTOR);
        }

        public static IShizukuInput asInterface(IBinder iBinder) {
            if (iBinder == null) {
                return null;
            }
            IInterface local = iBinder.queryLocalInterface(IShizukuInput.DESCRIPTOR);
            return (local == null || !(local instanceof IShizukuInput)) ? new Proxy(iBinder) : (IShizukuInput) local;
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface(IShizukuInput.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IShizukuInput.DESCRIPTOR);
                return true;
            }
            if (code == 1) {
                boolean result = inject((InputEvent) (data.readInt() != 0 ? InputEvent.CREATOR.createFromParcel(data) : null), data.readInt());
                reply.writeNoException();
                reply.writeInt(result ? 1 : 0);
            } else {
                if (code != 2) {
                    try {
                        return super.onTransact(code, data, reply, flags);
                    } catch (android.os.RemoteException e) {
                        throw new RuntimeException(e);
                    }
                }
                String result2 = selfTest();
                reply.writeNoException();
                reply.writeString(result2);
            }
            return true;
        }
    }

    boolean inject(InputEvent inputEvent, int i);

    String selfTest();
}
