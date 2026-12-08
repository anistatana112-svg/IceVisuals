package dev.icevisuals;

import java.io.IOException;
import java.nio.file.*;

final class ConfigFiles {
    private ConfigFiles(){}
    /** Never truncate a valid settings file while serializing its replacement. */
    static synchronized void write(Path file,String contents)throws IOException{
        Path dir=file.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path temp=Files.createTempFile(dir,".icevisuals-",".tmp");
        try {
            Files.writeString(temp,contents);
            try {Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
    }
}
