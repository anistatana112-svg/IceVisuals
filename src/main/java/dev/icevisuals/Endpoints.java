package dev.icevisuals;

import java.io.IOException;
import java.net.URI;
import java.util.Properties;

/** Public service locations, bundled with the release rather than player settings. */
final class Endpoints {
    private static final Properties VALUES=load();
    private Endpoints() {}
    private static Properties load(){
        Properties values=new Properties();
        try(var in=Endpoints.class.getResourceAsStream("/assets/icevisuals/services.properties")){
            if(in==null)throw new IOException("Missing service configuration");
            values.load(in);
            return values;
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    static String get(String key){
        String value=VALUES.getProperty(key);
        if(value==null)throw new IllegalStateException("Missing service configuration");
        URI uri=URI.create(value);
        if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getFragment()!=null)throw new IllegalStateException("Invalid service configuration");
        return value;
    }
}
