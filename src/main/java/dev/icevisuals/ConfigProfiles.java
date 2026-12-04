package dev.icevisuals;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
final class ConfigProfiles {
 static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("profiles");
 private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
 static Path path(String name)throws java.io.IOException {String n=name.trim();if(n.toLowerCase(Locale.ROOT).endsWith(".cfg"))n=n.substring(0,n.length()-4);if(!n.matches("[\\p{L}\\p{N}_ -]{1,48}"))throw new java.io.IOException("Недопустимое имя");Files.createDirectories(DIR);return DIR.resolve(n+".cfg");}
 static List<String> list()throws java.io.IOException {Files.createDirectories(DIR);try(var stream=Files.list(DIR)){return stream.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.getFileName().toString().endsWith(".cfg")).map(p->p.getFileName().toString()).sorted().toList();}}
 static void save(String name)throws java.io.IOException {if(!IceVisualsClient.modulesEnabled())throw new java.io.IOException("Сначала войдите в аккаунт");Path p=path(name);if(Files.exists(p,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Профиль уже существует");int limit=PlusAccess.active()?20:3;if(list().size()>=limit)throw new java.io.IOException("Лимит профилей: "+limit);JsonObject root=new JsonObject();root.addProperty("format","icevisuals");root.addProperty("schema",1);root.add("settings",JSON.toJsonTree(IceVisualsClient.settings));Files.writeString(p,JSON.toJson(root),StandardOpenOption.CREATE_NEW);}
 static void delete(String name)throws java.io.IOException {if(!IceVisualsClient.modulesEnabled())throw new java.io.IOException("Сначала войдите в аккаунт");Path p=path(name);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Нет профиля");Files.delete(p);}
 static void load(String name)throws java.io.IOException {if(!IceVisualsClient.modulesEnabled())throw new java.io.IOException("Сначала войдите в аккаунт");Path p=path(name);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>1048576)throw new java.io.IOException("Некорректный файл");JsonObject root=JsonParser.parseString(Files.readString(p)).getAsJsonObject();if(!root.has("format")||!"icevisuals".equals(root.get("format").getAsString())||!root.has("schema")||root.get("schema").getAsInt()!=1)throw new java.io.IOException("Неподдерживаемый формат");IceSettings next=JSON.fromJson(root.get("settings"),IceSettings.class);if(next==null)throw new java.io.IOException("Нет настроек");next=IceSettings.normalize(next);IceVisualsClient.settings=next;OptimizationProfile.apply(net.minecraft.client.MinecraftClient.getInstance(),next);next.save();}
}
