using System.IO;
using System.Net.Http;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
namespace IceVisuals.Launcher;
internal static class IceAccount
{
    internal sealed record Profile(string Nick,long PlusExpires);
    static readonly string Dir=Path.Combine(Installer.Game,"config","icevisuals");
    static readonly string SessionFile=Path.Combine(Dir,"account.session");
    internal static readonly string SkinFile=Path.Combine(Dir,"launcher-skin.bgra");
    static readonly HttpClient Http=new(new HttpClientHandler{AllowAutoRedirect=false}){Timeout=TimeSpan.FromSeconds(15),BaseAddress=new Uri("https://icevisualss.pages.dev/api/client/")};
    static bool Hex(string? s)=>s!=null&&Regex.IsMatch(s,"^[a-f0-9]{64}$");
    static string RandomHex()=>Convert.ToHexString(RandomNumberGenerator.GetBytes(32)).ToLowerInvariant();
    static string Hwid(){
        Directory.CreateDirectory(Dir);var path=Path.Combine(Dir,"hwid.dat");var legacy=Path.Combine(Dir,"device-installation");
        if(!File.Exists(path)&&File.Exists(legacy))File.Move(legacy,path);
        if(!File.Exists(path)){try{using var f=new FileStream(path,FileMode.CreateNew);f.Write(Encoding.ASCII.GetBytes(RandomHex()));}catch(IOException)when(File.Exists(path)){}}
        var seed=File.ReadAllText(path).Trim();if(!Hex(seed))throw new InvalidDataException("Invalid IceVisuals device identity");
        return Convert.ToHexString(SHA256.HashData(Encoding.ASCII.GetBytes(seed))).ToLowerInvariant();
    }
    static async Task<JsonElement> Post(string path,object payload,string? token=null){
        using var req=new HttpRequestMessage(HttpMethod.Post,path){Content=JsonContent.Create(payload)};
        if(token!=null)req.Headers.Authorization=new System.Net.Http.Headers.AuthenticationHeaderValue("Bearer",token);
        using var res=await Http.SendAsync(req);using var json=JsonDocument.Parse(await res.Content.ReadAsByteArrayAsync());
        if(!res.IsSuccessStatusCode)throw new HttpRequestException(json.RootElement.TryGetProperty("error",out var err)?err.GetString():"IceVisuals HTTP "+(int)res.StatusCode,null,res.StatusCode);
        return json.RootElement.Clone();
    }
    internal static async Task<Profile> Login(string nick,string password){
        var data=await Post("login",new{nick,password,hwid=Hwid(),clientVersion=2});
        var token=data.GetProperty("playToken").GetString();if(!Hex(token))throw new InvalidDataException("Invalid IceVisuals session");
        Installer.Atomic(SessionFile,Encoding.ASCII.GetBytes(token!));
        return new(data.GetProperty("nick").GetString()!,data.GetProperty("plusExpires").GetInt64());
    }
    internal static async Task<Profile?> Restore(){
        if(!File.Exists(SessionFile))return null;var token=File.ReadAllText(SessionFile).Trim();if(!Hex(token))return null;
        try{
            var data=await Post("restore",new{hwid=Hwid(),challenge=RandomHex()},token);
            var segment=data.GetProperty("code").GetString()!.Split('.')[0].Replace('-','+').Replace('_','/');
            segment=segment.PadRight((segment.Length+3)/4*4,'=');using var payload=JsonDocument.Parse(Convert.FromBase64String(segment));
            return new(payload.RootElement.GetProperty("nick").GetString()!,payload.RootElement.GetProperty("plusExpires").GetInt64());
        }catch(HttpRequestException ex)when(ex.StatusCode==System.Net.HttpStatusCode.Unauthorized){Clear();return null;}
    }
    internal static void Clear(){if(File.Exists(SessionFile))File.Delete(SessionFile);}
}
