package com.projectvoid.botsim.protection;

import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Original asset crypto from the APK:
 *   - AES-GCM model keys from vX9.a(0/1/2), 12-byte IV prefix, 16-byte GCM tag suffix,
 *     AAD = single byte {index}
 *   - data.bin AES-GCM key from zQb (no AAD)
 *   - m1.bin: 4-byte header ("deadbeef") + rotating XOR with KeyA ^ KeyB (0x8a0 ^ 0x8c0)
 */
public final class AssetCrypto {
    private AssetCrypto() {}

    public static final byte[] KEY_A = hex("1fa2773be8059c44d06229b15e8a13f67d0c9138c54f26ab88146ef32a9751c0");
    public static final byte[] KEY_B = hex("454160f2aa8ef395fef621072d702697d433e0fa9dab2d3da5e30ae999171d15");
    public static final byte[] DATA_BIN_KEY = hex("1993e430f9be3d245768bca64b49e346d8500384b90ec7cf34f7b6ae223070e5");
    public static final byte[] SALT = hex("95034dfe64d837aa11cb58268fbc70e9");

    private static final byte[][] GCM_KEYS = {
            hex("2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a"),
            hex("25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80"),
            hex("11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3")
    };

    /** vXBridge11.b(byte[], int): AES-GCM decrypt for v0/v1/v2 (index 0/1/2). */
    public static byte[] decryptAesGcm(byte[] data, int keyIndex) throws Exception {
        if (data == null || data.length < 28) throw new Exception("short");
        byte[] key = GCM_KEYS[keyIndex];
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, data, 0, 12));
            cipher.updateAAD(new byte[]{(byte) keyIndex});
            return cipher.doFinal(data, 12, data.length - 12);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    /** zQb.a(byte[]): AES-GCM decrypt for data.bin (no AAD). */
    public static byte[] decryptDataBin(byte[] data) throws Exception {
        if (data == null || data.length < 28) throw new Exception("short");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(DATA_BIN_KEY, "AES"),
                new GCMParameterSpec(128, data, 0, 12));
        return cipher.doFinal(data, 12, data.length - 12);
    }

    /** Pure-Java equivalent of nativeDecryptModel(m1.bin). */
    public static byte[] decryptMainModelXor(byte[] data) {
        if (data == null || data.length < 5) return null;
        int outLen = data.length - 4;
        byte[] out = new byte[outLen];
        for (int i = 0; i < outLen; i++) {
            out[i] = (byte) (data[i + 4] ^ KEY_A[i & 31] ^ KEY_B[i & 31]);
        }
        return out;
    }

    public static byte[] encryptMainModelXor(byte[] plain) {
        byte[] out = new byte[plain.length + 4];
        out[0] = (byte) 0xde; out[1] = (byte) 0xad;
        out[2] = (byte) 0xbe; out[3] = (byte) 0xef;
        for (int i = 0; i < plain.length; i++) {
            out[i + 4] = (byte) (plain[i] ^ KEY_A[i & 31] ^ KEY_B[i & 31]);
        }
        return out;
    }

    private static byte[] hex(String s) {
        int n = s.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
