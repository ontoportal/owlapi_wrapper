package org.stanford.ncbo.owlapi.wrapper;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Objects;

/**
 * Drops C0 controls forbidden by XML 1.0. In UTF-8 these bytes cannot be
 * part of a multibyte character. Pass through whole runs of valid bytes.
 */
final class XmlControlFilter extends FilterOutputStream {
    private long dropped;

    XmlControlFilter(OutputStream out) {
        super(out);
    }

    long getDroppedCount() {
        return dropped;
    }

    private static boolean forbidden(int value) {
        int b = value & 0xff;
        return b < 0x20 && b != '\t' && b != '\n' && b != '\r';
    }

    @Override
    public void write(int value) throws IOException {
        if (forbidden(value)) {
            dropped++;
        } else {
            out.write(value);
        }
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        Objects.checkFromIndexSize(offset, length, bytes.length);
        int end = offset + length;
        int start = offset;
        for (int i = offset; i < end; i++) {
            if (forbidden(bytes[i])) {
                if (start < i) {
                    out.write(bytes, start, i - start);
                }
                dropped++;
                start = i + 1;
            }
        }
        if (start < end) {
            out.write(bytes, start, end - start);
        }
    }
}
