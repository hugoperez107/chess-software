package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.architecture.ports.GameStore;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;


public class FileGameStore implements GameStore {
    private final File root;

    public FileGameStore(File root) {
        this.root = root;
    }


    @Override
    public String load(String id) {
        try {
            byte[] data = Files.readAllBytes(toFile(id).toPath());
            return new String(data);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void save(String id, String game) {
        try {
            File file = toFile(id);
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), game.getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(String id) {
        File file = toFile(id);
        if (file.exists()) {
            file.delete();
        }
        File dir = file.getParentFile();
        while (dir != null && !dir.equals(this.root)) {
            String[] remaining = dir.list();
            if (remaining != null && remaining.length == 0) {
                dir.delete();
                dir = dir.getParentFile();
            } else {
                break;
            }
        }
    }

    private File toFile(String id) {
        File current = this.root;
        for (int i = 0; i < 9; i += 3)
            current = new File(current, id.substring(0, i + 3));
        return new File(current, id + ".json");
    }
}
