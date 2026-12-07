package dev.icevisuals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

// Called only on the media worker and only when the user has enabled catalog lookup.
final class CatalogArtwork {
    private static String lastTitle="", lastArtist="", lastAlbum="", cached="";
    private static long retryAt;

    static String lookup(String title, String artist, String album) {
        long now=System.currentTimeMillis();
        if(title.equals(lastTitle) && artist.equals(lastArtist) && album.equals(lastAlbum) && (!cached.isEmpty() || now<retryAt)) return cached;
        lastTitle=title;
        lastArtist=artist;
        lastAlbum=album;
        cached="";
        retryAt=now+15000;
        try {
            String query=URLEncoder.encode(ArtworkMatch.primary(artist)+" "+title,StandardCharsets.UTF_8);
            URI search=URI.create("https://itunes.apple.com/search?entity=song&limit=12&term="+query);
            var results=JsonParser.parseString(new String(read(search,256_000),StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("results");
            JsonObject best=null;int bestScore=-1;
            for(var item:results) {
                JsonObject track=item.getAsJsonObject();
                if(!track.has("artworkUrl100")||!track.has("artistName")||!track.has("trackName"))continue;
                int score=ArtworkMatch.score(title,artist,album,track.get("trackName").getAsString(),track.get("artistName").getAsString(),track.has("collectionName")?track.get("collectionName").getAsString():"");
                if(score<0)continue;
                if(score>bestScore){best=track;bestScore=score;}
            }
            if(best!=null){
                URI cover=URI.create(best.get("artworkUrl100").getAsString());
                if("https".equals(cover.getScheme()) && cover.getHost()!=null && cover.getHost().endsWith(".mzstatic.com"))cached=Base64.getEncoder().encodeToString(read(cover,512_000));
            }
        } catch(Exception error) {
            org.slf4j.LoggerFactory.getLogger("IceVisuals").debug("Artwork catalog unavailable",error);
        }
        return cached;
    }

    private static byte[] read(URI uri,int max) throws IOException {
        var connection=(java.net.HttpURLConnection)uri.toURL().openConnection();
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(3500);
        connection.setInstanceFollowRedirects(false);
        try {
            if(connection.getResponseCode()!=200) throw new IOException("Unexpected artwork response");
            try(var in=connection.getInputStream()) {
                byte[] bytes=in.readNBytes(max+1);
                if(bytes.length>max || bytes.length==0) throw new IOException("Invalid artwork size");
                return bytes;
            }
        } finally {connection.disconnect();}
    }
}
