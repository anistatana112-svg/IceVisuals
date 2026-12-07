using System.IO;
using System.IO.Compression;
using System.Net.Http;
using System.Security.Cryptography;
using System.Text.Json;
using System.Text.Json.Nodes;
using System.Text.RegularExpressions;
using System.Diagnostics;
using CmlLib.Core;
using CmlLib.Core.Auth;
using CmlLib.Core.ProcessBuilder;

namespace IceVisuals.Launcher;

internal sealed record ReleaseAsset(string Version, string Url, long Size, string Digest);
internal sealed record Prepared(string Version, string Loader, string Api);
internal static class Installer
{
    internal const string GameVersion="1.21.11";
    internal static readonly string Root=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),"IceVisualsLauncher");
    internal static readonly string Game=Path.Combine(Root,"game");
    internal static readonly string Official=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft");
    static readonly HashSet<string> Hosts=new(StringComparer.OrdinalIgnoreCase){"api.github.com","github.com","release-assets.githubusercontent.com","objects.githubusercontent.com","github-releases.githubusercontent.com","meta.fabricmc.net","api.modrinth.com","cdn.modrinth.com"};
    static readonly HttpClient Http=new(new HttpClientHandler{AllowAutoRedirect=false}){Timeout=TimeSpan.FromMinutes(2)};
    static Installer(){Http.DefaultRequestHeaders.UserAgent.ParseAdd("IceVisualsLauncher/2.0");}
    static bool Safe(string url)=>Uri.TryCreate(url,UriKind.Absolute,out var u)&&u.Scheme=="https"&&u.IsDefaultPort&&u.UserInfo==""&&Hosts.Contains(u.Host);
    static async Task<byte[]> Get(string url,int max,CancellationToken ct)
    {
        for(int i=0;i<6;i++){
            if(!Safe(url))throw new InvalidDataException("Недопустимый адрес загрузки.");
            using var r=await Http.GetAsync(url,HttpCompletionOption.ResponseHeadersRead,ct);
            if((int)r.StatusCode is >=300 and <400 && r.Headers.Location is Uri loc){url=new Uri(new Uri(url),loc).AbsoluteUri;continue;}
            if(!r.IsSuccessStatusCode)throw new IOException($"Сервер {new Uri(url).Host}: HTTP {(int)r.StatusCode}.");
            if(r.Content.Headers.ContentLength>max)throw new InvalidDataException("Слишком большой файл.");
            await using var input=await r.Content.ReadAsStreamAsync(ct);using var output=new MemoryStream();
            byte[] buffer=new byte[65536];int n;
            while((n=await input.ReadAsync(buffer,ct))>0){if(output.Length+n>max)throw new InvalidDataException("Слишком большой файл.");output.Write(buffer,0,n);}
            if(output.Length==0)throw new InvalidDataException("Пустой файл.");return output.ToArray();
        }
        throw new IOException("Слишком много перенаправлений.");
    }
    static async Task<JsonNode> GetJson(string url,CancellationToken ct)=>JsonNode.Parse(await Get(url,12<<20,ct))??throw new InvalidDataException("Пустой ответ.");
    static string S(JsonNode? n,string key)=>n?[key]?.GetValue<string>()??"";
    static bool B(JsonNode? n,string key)=>n?[key]?.GetValue<bool>()??false;
    static long N(JsonNode? n,string key)=>n?[key]?.GetValue<long>()??0;
    static ReleaseAsset? Select(JsonNode? r)
    {
        if(r==null||B(r,"draft")||B(r,"prerelease"))return null;
        var tag=S(r,"tag_name");
        foreach(var a in r["assets"]?.AsArray()??new JsonArray()){
            var name=S(a,"name");var m=Regex.Match(name,@"^IceVisuals-Free-([0-9]+\.[0-9]+\.[0-9]+)\.jar$");
            if(!m.Success||tag!="free-v"+m.Groups[1].Value)continue;
            var u=S(a,"browser_download_url");var size=N(a,"size");
            if(u==$"https://github.com/anistatana112-svg/IceVisuals/releases/download/{tag}/{name}"&&size>0&&size<128<<20)return new(m.Groups[1].Value,u,size,S(a,"digest"));
        }return null;
    }
    internal static async Task<ReleaseAsset> Latest(CancellationToken ct)
    {
        const string api="https://api.github.com/repos/anistatana112-svg/IceVisuals/releases";
        try{var found=Select(await GetJson(api+"/latest",ct));if(found!=null)return found;}catch(Exception)when(!ct.IsCancellationRequested){}
        var list=(await GetJson(api+"?per_page=30",ct)).AsArray().Select(Select).Where(x=>x!=null).OrderByDescending(x=>Version.Parse(x!.Version)).FirstOrDefault();
        return list??throw new IOException("Не найден стабильный релиз IceVisuals.");
    }
    static string ModVersion(byte[] bytes,string id)
    {
        using var zip=new ZipArchive(new MemoryStream(bytes),ZipArchiveMode.Read);
        var entry=zip.GetEntry("fabric.mod.json")??throw new InvalidDataException("Нет манифеста Fabric.");
        if(entry.Length>1<<20)throw new InvalidDataException("Некорректный манифест.");
        using var stream=entry.Open();var node=JsonNode.Parse(stream);
        if(S(node,"id")!=id)throw new InvalidDataException("Другой мод.");
        if(id=="icevisuals"&&S(node?["depends"],"minecraft")!=GameVersion)throw new InvalidDataException("Несовместимая версия Minecraft.");
        return S(node,"version");
    }
    internal static string Installed(){try{return ModVersion(File.ReadAllBytes(Path.Combine(Game,"mods","IceVisuals.jar")),"icevisuals");}catch{return "";}}
    static void Check(byte[] bytes,long size,string digest)
    {
        if(bytes.LongLength!=size)throw new InvalidDataException("Размер файла не совпал.");
        if(digest=="")return;
        var hash=digest.StartsWith("sha512:",StringComparison.OrdinalIgnoreCase)?"sha512:"+Convert.ToHexString(SHA512.HashData(bytes)):digest.StartsWith("sha256:",StringComparison.OrdinalIgnoreCase)?"sha256:"+Convert.ToHexString(SHA256.HashData(bytes)):"";
        if(!hash.Equals(digest,StringComparison.OrdinalIgnoreCase))throw new InvalidDataException("Контрольная сумма не совпала.");
    }
    internal static void Atomic(string path,byte[] data)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(path)!);
        string temp=path+"."+Guid.NewGuid().ToString("N")+".tmp";
        try{File.WriteAllBytes(temp,data);File.Move(temp,path,true);}finally{try{File.Delete(temp);}catch{}}
    }
    static async Task<byte[]> DownloadChecked(string path,string url,long size,string digest,string id,string? version,CancellationToken ct)
    {
        if(File.Exists(path))try{
            var old=File.ReadAllBytes(path);
            if(digest.Length>0){Check(old,size,digest);if(version==null||ModVersion(old,id)==version)return old;}
        }catch{}
        var b=await Get(url,128<<20,ct);Check(b,size,digest);
        var actual=ModVersion(b,id);if(version!=null&&actual!=version)throw new InvalidDataException("Версия JAR не соответствует релизу.");
        return b;
    }
    internal static async Task<Prepared> Prepare(IProgress<(string,double)> progress,CancellationToken ct)
    {
        progress.Report(("Проверка последнего IceVisuals…",5));
        var rel=await Latest(ct);
        progress.Report(("Получение Fabric Loader…",12));
        var loaders=(await GetJson($"https://meta.fabricmc.net/v2/versions/loader/{GameVersion}",ct)).AsArray();
        string lv=loaders.Select(x=>x?["loader"]).Where(x=>B(x,"stable")&&Version.TryParse(S(x,"version"),out var v)&&v>=new Version(0,18,4)).Select(x=>S(x,"version")).FirstOrDefault()??throw new IOException("Fabric Loader не найден.");
        if(!Regex.IsMatch(lv,@"^\d+\.\d+\.\d+$"))throw new InvalidDataException("Версия Fabric недопустима.");
        string id=$"fabric-loader-{lv}-{GameVersion}";
        var profile=await Get($"https://meta.fabricmc.net/v2/versions/loader/{GameVersion}/{lv}/profile/json",4<<20,ct);
        var p=JsonNode.Parse(profile);
        if(S(p,"id")!=id||S(p,"inheritsFrom")!=GameVersion||S(p,"mainClass")=="")throw new InvalidDataException("Некорректный профиль Fabric.");
        progress.Report(("Проверка Fabric API…",22));
        var apiList=(await GetJson("https://api.modrinth.com/v2/project/fabric-api/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%221.21.11%22%5D",ct)).AsArray();
        JsonNode? api=null;JsonNode? file=null;
        foreach(var v in apiList.OrderByDescending(x=>S(x,"date_published"))){
            if(S(v,"version_type")!="release"||!(v?["game_versions"]?.AsArray().Any(x=>x?.GetValue<string>()==GameVersion)??false)||!(v?["loaders"]?.AsArray().Any(x=>x?.GetValue<string>()=="fabric")??false))continue;
            file=v?["files"]?.AsArray().FirstOrDefault(f=>B(f,"primary")&&S(f,"filename").EndsWith(".jar")&&S(f,"url").StartsWith("https://cdn.modrinth.com/")&&S(f?["hashes"],"sha512").Length==128&&N(f,"size")>0&&N(f,"size")<128<<20);
            if(file!=null){api=v;break;}
        }
        if(api==null||file==null)throw new IOException("Совместимый Fabric API не найден.");
        string modPath=Path.Combine(Game,"mods","IceVisuals.jar"),apiPath=Path.Combine(Game,"mods","fabric-api.jar");
        progress.Report(($"IceVisuals {rel.Version}…",35));
        var mod=await DownloadChecked(modPath,rel.Url,rel.Size,rel.Digest,"icevisuals",rel.Version,ct);
        progress.Report(("Fabric API…",55));
        var fabric=await DownloadChecked(apiPath,S(file,"url"),N(file,"size"),"sha512:"+S(file["hashes"],"sha512"),"fabric-api",null,ct);
        ct.ThrowIfCancellationRequested();
        Atomic(Path.Combine(Game,"versions",id,id+".json"),profile);Atomic(modPath,mod);Atomic(apiPath,fabric);
        var ready=new Prepared(rel.Version,id,S(api,"version_number"));Atomic(Path.Combine(Root,"installation.json"),JsonSerializer.SerializeToUtf8Bytes(ready));
        progress.Report(("Мод и загрузчик готовы.",65));return ready;
    }
    internal static async Task<Process> Launch(Prepared prepared,MSession session,int ram,IProgress<(string,double)> progress,CancellationToken ct)
    {
        if(string.IsNullOrWhiteSpace(session.AccessToken)||string.IsNullOrWhiteSpace(session.UUID))throw new InvalidOperationException("Войдите в лицензированный аккаунт Minecraft.");
        var core=new MinecraftLauncher(new MinecraftPath(Game));
        core.FileProgressChanged+=(s,e)=>{if(e.TotalTasks>0)progress.Report(($"Minecraft: {e.ProgressedTasks}/{e.TotalTasks}",65+30.0*e.ProgressedTasks/e.TotalTasks));};
        progress.Report(("Загрузка Minecraft и Java…",65));
        await core.InstallAsync(prepared.Loader);
        ct.ThrowIfCancellationRequested();
        progress.Report(("Запуск Minecraft…",98));
        var process=await core.BuildProcessAsync(prepared.Loader,new MLaunchOption{Session=session,MaximumRamMb=ram});
        ct.ThrowIfCancellationRequested();process.Start();return process;
    }
    internal static void RegisterOfficial(Prepared prepared,int ram)
    {
        if(Process.GetProcessesByName("MinecraftLauncher").Length>0||Process.GetProcessesByName("Minecraft").Length>0)throw new InvalidOperationException("Закройте официальный Minecraft Launcher перед обновлением профиля.");
        var paths=new[]{"launcher_profiles.json","launcher_profiles_microsoft_store.json"}.Select(n=>Path.Combine(Official,n)).Where(File.Exists).ToList();
        if(paths.Count==0)throw new InvalidOperationException("Откройте официальный Minecraft Launcher, войдите, затем закройте его и повторите установку.");
        var source=Path.Combine(Game,"versions",prepared.Loader,prepared.Loader+".json");
        Atomic(Path.Combine(Official,"versions",prepared.Loader,prepared.Loader+".json"),File.ReadAllBytes(source));
        foreach(var file in paths){
            var bytes=File.ReadAllBytes(file);var root=JsonNode.Parse(bytes)?.AsObject()??throw new InvalidDataException("Повреждённый файл профилей.");
            var prof=root["profiles"] as JsonObject??new JsonObject();if(root["profiles"]==null)root["profiles"]=prof;
            var now=DateTime.UtcNow.ToString("O");
            prof["icevisuals-managed"]=new JsonObject{["name"]="IceVisuals • 1.21.11",["type"]="custom",["lastVersionId"]=prepared.Loader,["gameDir"]=Game,["javaArgs"]=$"-Xmx{ram}M",["icon"]="Furnace",["created"]=now,["lastUsed"]=now};
            Atomic(file+".icevisuals-"+DateTime.UtcNow.Ticks+".bak",bytes);Atomic(file,JsonSerializer.SerializeToUtf8Bytes(root,new JsonSerializerOptions{WriteIndented=true}));
        }
    }
    internal static void OpenOfficial()
    {
        foreach(var dir in new[]{Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86),Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Programs")}){
            var p=Path.Combine(dir,"Minecraft Launcher","MinecraftLauncher.exe");if(File.Exists(p)){Process.Start(new ProcessStartInfo(p){UseShellExecute=true});return;}
        }
        try {
            var type=Type.GetTypeFromProgID("Shell.Application");if(type!=null){dynamic shell=Activator.CreateInstance(type)!;dynamic folder=shell.NameSpace("shell:AppsFolder");foreach(dynamic item in folder.Items()){string name=item.Name;if(name=="Minecraft Launcher"||name=="Лаунчер Minecraft"){item.InvokeVerb();return;}}}
        } catch {}
        Process.Start(new ProcessStartInfo("https://www.minecraft.net/download"){UseShellExecute=true});
    }
}
