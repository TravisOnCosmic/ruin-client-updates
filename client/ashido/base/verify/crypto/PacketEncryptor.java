package client.ashido.base.verify.crypto;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Base64;

/**
 * Client-side port of the server's PacketEncryptor. This is a custom
 * XTEA-family block cipher (not AES/RSA) — it has to be byte-for-byte
 * identical to the server's implementation to interoperate, so the
 * internals are kept as close to the original as possible.
 *
 * Construct with the raw bytes recovered from PacketSecurity.unwrapSessionKey(),
 * with `extended = true` if the key is 24 bytes (16-byte key + 8-byte IV/tweak),
 * or `false` for a plain 16-byte key.
 */
public class PacketEncryptor {
    private final int[] key;
    private final int[] iv;
    private final boolean extended;

    public PacketEncryptor(byte[] keyBytes, boolean extended) {
        this(ByteBuffer.wrap(keyBytes), extended);
    }

    public PacketEncryptor(ByteBuffer buf, boolean extended) {
        if (extended) {
            if (buf.remaining() != 16 && buf.remaining() != 24) {
                throw new IllegalArgumentException("invalid key length: " + buf.remaining() + ", expected: 16 or 24");
            }
        } else if (buf.remaining() != 16) {
            throw new IllegalArgumentException("invalid key length: " + buf.remaining() + ", expected: 16");
        }

        buf.order(ByteOrder.BIG_ENDIAN);
        this.key = new int[]{buf.getInt(), buf.getInt(), buf.getInt(), buf.getInt()};
        if (extended && buf.hasRemaining()) {
            this.iv = new int[]{buf.getInt(), buf.getInt()};
        } else {
            this.iv = null;
        }
        this.extended = extended;
    }

    public int keyLength() {
        int len = 16;
        if (iv != null) len += 8;
        return len;
    }

    public String keyToBase64() {
        return Base64.getEncoder().encodeToString(keyToBytes());
    }

    public byte[] keyToBytes() {
        byte[] out = new byte[keyLength()];
        ByteBuffer buf = ByteBuffer.wrap(out);
        writeKey(buf);
        return out;
    }

    private void writeKey(ByteBuffer buf) {
        buf.order(ByteOrder.BIG_ENDIAN);
        buf.putInt(key[0]);
        buf.putInt(key[1]);
        buf.putInt(key[2]);
        buf.putInt(key[3]);
        if (iv != null) {
            buf.putInt(iv[0]);
            buf.putInt(iv[1]);
        }
    }

    /** Encrypts (padPkcs=true) or decrypts (padPkcs=false, input already 8-byte aligned). */
    public byte[] encrypt(byte[] data, boolean pad) {
        ByteBuffer out = encryptBuf(ByteBuffer.wrap(data), pad);
        byte[] result = new byte[out.remaining()];
        out.get(result);
        return result;
    }

    public ByteBuffer encryptBuf(ByteBuffer input, boolean pad) {
        int inputLen = input.remaining();
        int padLen = 0;
        if (inputLen > 0) {
            padLen = 8 - (inputLen & 7);
            if (!pad) {
                if (padLen != 8) {
                    throw new IllegalArgumentException("input not aligned to block size of 8");
                }
                padLen = 0;
            }
        }

        int totalLen = inputLen + padLen;
        ByteBuffer work = input.isDirect() ? ByteBuffer.allocateDirect(totalLen) : ByteBuffer.allocate(totalLen);
        work.order(ByteOrder.BIG_ENDIAN);
        work.put(input.duplicate());

        for (int i = 0; i < padLen; ++i) {
            work.put((byte) padLen);
        }

        work.flip();
        int chainA = 0, chainB = 0;
        if (iv != null) {
            chainA = iv[0];
            chainB = iv[1];
        }

        int blocks = totalLen >>> 3;
        for (int b = 0; b < blocks; ++b) {
            int off = b << 3;
            int v0 = work.getInt(off);
            int v1 = work.getInt(off + 4);
            if (extended) {
                v0 ^= chainA;
                v1 ^= chainB;
            }

            int sum = 0;
            for (int r = 0; r < 32; ++r) {
                v0 += (v1 << 4 ^ v1 >>> 5) + v1 ^ sum + key[sum & 3];
                sum -= 1640531527;
                v1 += (v0 << 4 ^ v0 >>> 5) + v0 ^ sum + key[sum >>> 11 & 3];
            }

            chainA = v0;
            chainB = v1;
            work.putInt(off, v0);
            work.putInt(off + 4, v1);
        }

        return work;
    }

    public byte[] decrypt(byte[] data, boolean verifyPad) {
        ByteBuffer out = decryptBuf(ByteBuffer.wrap(data), verifyPad);
        byte[] result = new byte[out.remaining()];
        out.get(result);
        return result;
    }

    public ByteBuffer decryptBuf(ByteBuffer data, boolean verifyPad) {
        int inputLen = data.remaining();
        if ((inputLen & 7) != 0) {
            throw new IllegalArgumentException("input not aligned to block size of 8");
        }

        ByteBuffer work = data.isDirect() ? ByteBuffer.allocateDirect(inputLen) : ByteBuffer.allocate(inputLen);
        work.order(ByteOrder.BIG_ENDIAN);
        work.put(data.duplicate());
        work.flip();

        int chainA = 0, chainB = 0;
        if (iv != null) {
            chainA = iv[0];
            chainB = iv[1];
        }

        int blocks = inputLen >>> 3;
        for (int b = 0; b < blocks; ++b) {
            int off = b << 3;
            int v0 = work.getInt(off);
            int v1 = work.getInt(off + 4);
            int origV0 = v0;
            int origV1 = v1;
            int sum = -957401312;

            for (int r = 0; r < 32; ++r) {
                v1 -= (v0 << 4 ^ v0 >>> 5) + v0 ^ sum + key[sum >>> 11 & 3];
                sum += 1640531527;
                v0 -= (v1 << 4 ^ v1 >>> 5) + v1 ^ sum + key[sum & 3];
            }

            if (extended) {
                v0 ^= chainA;
                v1 ^= chainB;
            }

            chainA = origV0;
            chainB = origV1;
            work.putInt(off, v0);
            work.putInt(off + 4, v1);
        }

        if (verifyPad && inputLen > 0) {
            int padLen = work.get(inputLen - 1) & 255;
            boolean bad = false;
            if (padLen > 0 && padLen <= 8) {
                for (int i = 2; i <= padLen; ++i) {
                    int b = work.get(inputLen - i) & 255;
                    if (padLen != b) {
                        bad = true;
                        break;
                    }
                }
            } else {
                bad = true;
            }

            if (bad) {
                throw new IllegalArgumentException("invalid padding");
            }

            work.limit(work.limit() - padLen);
            work = work.slice();
        }

        return work;
    }
}
