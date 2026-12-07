package dev.icevisuals;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded cache of exact track identities. Native artwork always wins. */
final class ArtworkCache {
    record Track(String app,String title,String artist,String album){}
    private record Entry(String image,boolean nativeArt){}
    private final Map<Track,Entry> entries=new LinkedHashMap<>(16,0.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Track,Entry> e){return size()>24;}
    };
    private Track current=new Track("","","","");
    boolean select(Track key){
        if(current.equals(key))return false;
        current=key;return true;
    }
    void put(Track key,String image,boolean nativeArt){
        if(key.app().isBlank()||key.title().isBlank()||image.isBlank())return;
        Entry prior=entries.get(key);
        if(prior==null||nativeArt||!prior.nativeArt())entries.put(key,new Entry(image,nativeArt));
    }
    String current(boolean catalogAllowed){
        Entry entry=entries.get(current);
        return entry!=null&&(entry.nativeArt()||catalogAllowed)?entry.image():"";
    }
}
