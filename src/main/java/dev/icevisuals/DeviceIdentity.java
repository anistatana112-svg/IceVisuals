package dev.icevisuals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import net.fabricmc.loader.api.FabricLoader;

/** Installation identity, not a hardware serial number. Never included in exported profiles. */
final class DeviceIdentity {
    private static final Path DIRECTORY=FabricLoader.getInstance().getConfigDir().resolve("icevisuals");
    private static final Path ID=DIRECTORY.resolve("hwid.dat");
    private static final Path LEGACY=DIRECTORY.resolve("device-installation");

    private DeviceIdentity() {}

    static synchronized String load() throws Exception {
        Files.createDirectories(DIRECTORY);
        if (!Files.exists(ID, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(LEGACY, LinkOption.NOFOLLOW_LINKS)) {
                read(LEGACY); // Preserve existing account binding.
                try { Files.move(LEGACY, ID, StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException e) { Files.move(LEGACY, ID); }
            } else {
                byte[] random=new byte[32];
                new SecureRandom().nextBytes(random);
                String seed=HexFormat.of().formatHex(random);
                Path temporary;
                try {
                    temporary=Files.createTempFile(DIRECTORY,"identity-", ".tmp",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                } catch (UnsupportedOperationException e) {
                    temporary=Files.createTempFile(DIRECTORY,"identity-", ".tmp");
                }
                try {
                    Files.writeString(temporary,seed,StandardCharsets.US_ASCII,StandardOpenOption.TRUNCATE_EXISTING);
                    try { Files.move(temporary,ID,StandardCopyOption.ATOMIC_MOVE); }
                    catch(AtomicMoveNotSupportedException e){ Files.move(temporary,ID); }
                } finally { Files.deleteIfExists(temporary); }
            }
        }
        String seed=read(ID);
        try { Files.setPosixFilePermissions(ID,PosixFilePermissions.fromString("rw-------")); }
        catch (UnsupportedOperationException ignored) {}
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.US_ASCII)));
    }

    private static String read(Path file) throws IOException {
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>128)throw new IOException("Invalid installation identity");
        String seed=Files.readString(file,StandardCharsets.US_ASCII).trim();
        if(!seed.matches("[a-f0-9]{64}"))throw new IOException("Invalid installation identity");
        return seed;
    }
}
