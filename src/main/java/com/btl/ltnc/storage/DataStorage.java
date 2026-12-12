package com.btl.ltnc.storage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Doc ghi Snapshot bang Serialization. */
public class DataStorage {
    private final Path file;

    public DataStorage(Path file) {
        this.file = file;
    }

    public synchronized void save(Snapshot snapshot) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temp = parent.resolve(file.getFileName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
            out.writeObject(snapshot);
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Tra ve null neu chua co file. File khong doc duoc se duoc doi ten thanh .bak. */
    public synchronized Snapshot load() throws IOException {
        if (!Files.exists(file) || Files.size(file) == 0) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (Snapshot) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException ex) {
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            System.err.println("[Storage] File cu khong doc duoc, da chuyen thanh " + backup);
            return null;
        }
    }
}
