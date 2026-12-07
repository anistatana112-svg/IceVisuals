package dev.icevisuals;

public class ArtworkCacheTest {
    private static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        var first=new ArtworkCache.Track("Yandex","First","Artist","Album");
        var second=new ArtworkCache.Track("Yandex","Second","Artist","Album");
        var otherAlbum=new ArtworkCache.Track("Yandex","First","Artist","Other");
        var cache=new ArtworkCache();
        cache.select(first);cache.put(first,"first",true);eq(cache.current(true),"first");
        cache.put(first,"",true);eq(cache.current(true),"first");
        cache.select(second);eq(cache.current(true),"");
        cache.put(first,"late",false);eq(cache.current(true),"");
        cache.put(second,"catalog",false);eq(cache.current(true),"catalog");eq(cache.current(false),"");
        cache.put(second,"native",true);cache.put(second,"late catalog",false);eq(cache.current(false),"native");
        cache.select(first);eq(cache.current(true),"first");
        cache.select(otherAlbum);eq(cache.current(true),"");
        cache.select(new ArtworkCache.Track("","","",""));eq(cache.current(true),"");
        eq(ArtworkMatch.primary("greyrock, tewiq, madkld"),"greyrock");
        eq(ArtworkMatch.score("распять","greyrock, tewiq, madkld","","Распять","greyrock",""),50);
        eq(ArtworkMatch.score("распять","greyrock","", "Другой трек","greyrock",""),-1);
        eq(ArtworkMatch.score("распять","greyrock","", "Распять","Other artist",""),-1);
        System.out.println("Artwork cache and matching tests passed");
    }
}
