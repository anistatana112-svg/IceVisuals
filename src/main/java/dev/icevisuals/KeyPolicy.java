package dev.icevisuals;

import java.util.*;

/** GLFW key codes contain gaps; polling those gaps produces GLFW_INVALID_ENUM. */
final class KeyPolicy {
    static final int[] KEYS=java.util.stream.IntStream.rangeClosed(32,348).filter(KeyPolicy::valid).toArray();
    static boolean valid(int k){
        return k==32||k==39||between(k,44,57)||k==59||k==61||between(k,65,90)
            ||between(k,91,93)||k==96||between(k,161,162)||between(k,256,269)
            ||between(k,280,284)||between(k,290,314)||between(k,320,336)||between(k,340,348);
    }
    private static boolean between(int k,int a,int b){return k>=a&&k<=b;}
    static boolean assignable(int k){return valid(k)&&k!=344&&k!=298&&k!=256&&k!=259;}
    static boolean module(String name){return name!=null&&!name.equals("Откат")&&!name.equals("Keybind Manager");}
    static void normalize(Map<String,Integer> binds){
        Set<Integer> seen=new HashSet<>();
        // Deterministic choice when an imported config assigns one key twice.
        for(String name:new TreeSet<>(binds.keySet().stream().filter(Objects::nonNull).toList())){
            Integer key=binds.get(name);
            if(!module(name)||key==null||!assignable(key)||!seen.add(key))binds.remove(name);
        }
        binds.remove(null);
    }
}
