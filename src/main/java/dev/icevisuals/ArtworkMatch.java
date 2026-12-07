package dev.icevisuals;

import java.text.Normalizer;
import java.util.Locale;

final class ArtworkMatch {
    static String primary(String artist){return artist.split("(?i)\\s*(?:,|;|\\bfeat\\.?\\s+|\\bft\\.?\\s+)\\s*",2)[0].strip();}
    static int score(String title,String artist,String album,String foundTitle,String foundArtist,String foundAlbum){
        if(!normalize(title).equals(normalize(foundTitle)))return -1;
        boolean exactAlbum=!album.isBlank()&&normalize(album).equals(normalize(foundAlbum));
        if(normalize(artist).equals(normalize(foundArtist)))return exactAlbum?100:80;
        // Catalogs can collapse several credited artists into their primary artist.
        if(!primary(artist).equals(artist)&&normalize(primary(artist)).equals(normalize(foundArtist)))return exactAlbum?75:50;
        return -1;
    }
    private static String normalize(String s){return Normalizer.normalize(s,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[\\p{Punct}\\p{P}\\s]+"," ").strip();}
}
