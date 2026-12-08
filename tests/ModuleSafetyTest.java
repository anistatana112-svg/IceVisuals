package dev.icevisuals;

import java.nio.file.*;
import java.util.*;

public final class ModuleSafetyTest {
    public static void main(String[] args)throws Exception {
        if(!KeyPolicy.valid(65)||!KeyPolicy.valid(348)||KeyPolicy.valid(33)||KeyPolicy.valid(270)||KeyPolicy.valid(349))throw new AssertionError("GLFW key gaps");
        if(KeyPolicy.assignable(298)||KeyPolicy.assignable(344)||KeyPolicy.assignable(256)||KeyPolicy.assignable(259)||!KeyPolicy.assignable(290))throw new AssertionError("Reserved keys");
        Map<String,Integer> binds=new HashMap<>();
        binds.put("Armor",65);binds.put("Music",65);binds.put("Near",298);binds.put("Откат",70);binds.put("Keybind Manager",71);binds.put("Bad",33);binds.put(null,69);
        KeyPolicy.normalize(binds);
        if(!binds.equals(Map.of("Armor",65)))throw new AssertionError("Invalid / duplicate key cleanup: "+binds);
        Path dir=Files.createTempDirectory("ice-config-test");
        try {
            Path config=dir.resolve("settings.json");
            ConfigFiles.write(config,"old");ConfigFiles.write(config,"new");
            if(!Files.readString(config).equals("new"))throw new AssertionError("Replacement failed");
            // Simulate a failed destination move; no temp file should leak.
            Path blocked=Files.createDirectory(dir.resolve("blocked"));
            Files.writeString(blocked.resolve("keep"),"keep");
            try {ConfigFiles.write(blocked,"bad");throw new AssertionError("Expected failure");}catch(java.io.IOException expected){}
            if(!Files.readString(blocked.resolve("keep")).equals("keep"))throw new AssertionError("Previous destination damaged");
            try(var paths=Files.list(dir)){if(paths.anyMatch(p->p.getFileName().toString().endsWith(".tmp")))throw new AssertionError("Temporary file leaked");}
            Files.delete(blocked.resolve("keep"));Files.delete(blocked);Files.delete(config);
        }finally{Files.delete(dir);}
        System.out.println("Module key and atomic config regression tests passed");
    }
}
