package com.cravego.db;

import com.cravego.common.Constants;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: Offline Local File Persistence Helper
// # ==============================================================================

public class FilePersistenceService {
    private FilePersistenceService() {}

    public static synchronized void saveObject(String fileName, Object data) {
        if (data == null) return;
        File dir = new File(Constants.DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File target = new File(dir, fileName);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(target))) {
            oos.writeObject(data);
        } catch (IOException ignored) {}
    }

    @SuppressWarnings("unchecked")
    public static synchronized <T> T loadObject(String fileName, Class<T> type) {
        File target = new File(Constants.DATA_DIR, fileName);
        if (!target.exists() || !target.isFile()) {
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(target))) {
            Object obj = ois.readObject();
            if (type.isInstance(obj)) {
                return (T) obj;
            }
        } catch (IOException | ClassNotFoundException ignored) {}
        return null;
    }
}
