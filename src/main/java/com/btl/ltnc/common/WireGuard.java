package com.btl.ltnc.common;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.util.Set;

/**
 * Gioi han deserialization tren socket: chi nhan lop cua giao thuc va moi goi tin co tran kich thuoc.
 * Bo dem cua JDK cong don ca doi ket noi nen phai dat lai sau moi goi bang nextMessage().
 */
public final class WireGuard extends FilterInputStream implements ObjectInputFilter {
    private static final int MAX_DEPTH = 12;
    private static final Set<String> ALLOWED = Set.of("java.lang.Object", "java.lang.String", "java.lang.Enum",
            "java.lang.Number", "java.lang.Integer", "java.lang.Long", "java.lang.Double",
            "java.util.ArrayList", "java.util.CollSer", "java.time.Ser", "java.time.LocalDateTime");
    private final long maxBytes;
    private final long maxReferences;
    private long bytes;
    private long referenceBase;
    private long lastReferences;

    private WireGuard(InputStream in, long maxBytes, long maxReferences) {
        super(in);
        this.maxBytes = maxBytes;
        this.maxReferences = maxReferences;
    }

    /** Server doc lenh cua client: lenh nho. */
    public static WireGuard forRequests(InputStream in) {
        return new WireGuard(in, 256 * 1024, 1_000);
    }

    /** Client doc phan hoi cua server: danh sach co the lon. */
    public static WireGuard forReplies(InputStream in) {
        return new WireGuard(in, 16 * 1024 * 1024, 500_000);
    }

    public ObjectInputStream open() throws IOException {
        ObjectInputStream objects = new ObjectInputStream(this);
        objects.setObjectInputFilter(this);
        return objects;
    }

    public void nextMessage() {
        bytes = 0;
        referenceBase = lastReferences;
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        count(value < 0 ? 0 : 1);
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        int read = super.read(buffer, offset, length);
        count(Math.max(read, 0));
        return read;
    }

    private void count(int read) throws IOException {
        bytes += read;
        if (bytes > maxBytes) {
            throw new IOException("Goi tin vuot qua kich thuoc cho phep");
        }
    }

    @Override
    public Status checkInput(FilterInfo info) {
        lastReferences = info.references();
        if (info.depth() > MAX_DEPTH || lastReferences - referenceBase > maxReferences
                || info.arrayLength() > maxReferences) {
            return Status.REJECTED;
        }
        Class<?> type = info.serialClass();
        if (type == null) {
            return Status.UNDECIDED;
        }
        while (type.isArray()) {
            type = type.getComponentType();
        }
        boolean known = type.isPrimitive() || ALLOWED.contains(type.getName())
                || type.getName().startsWith("com.btl.ltnc.common.")
                // Map.of va List.of: JDK kiem ca lop that sau khi doc xong lop dai dien CollSer
                || type.getName().startsWith("java.util.ImmutableCollections$");
        return known ? Status.ALLOWED : Status.REJECTED;
    }
}
