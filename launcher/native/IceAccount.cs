using System.IO;
using System.Net.Http;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Security.Authentication;
using System.Windows;
using Org.BouncyCastle.Crypto.Parameters;
using Org.BouncyCastle.Crypto.Signers;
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
    const string Origin="https://icevisualss.pages.dev";
    static HttpClient Client(SslProtocols protocol){
        var handler=new HttpClientHandler{AllowAutoRedirect=false,SslProtocols=protocol};
        return new HttpClient(handler){Timeout=TimeSpan.FromSeconds(15),BaseAddress=new Uri(Origin+"/api/client/"),DefaultRequestVersion=System.Net.HttpVersion.Version11,DefaultVersionPolicy=HttpVersionPolicy.RequestVersionExact,MaxResponseContentBufferSize=32768};
    }
    static readonly HttpClient Http=Client(SslProtocols.None),Compat=Client(SslProtocols.Tls12);
    internal static bool IsTls(Exception ex)=>ex is HttpRequestException h&&h.HttpRequestError==HttpRequestError.SecureConnectionError;
    internal static string NetworkDetails(Exception ex){
        var root=ex.GetBaseException();
        return $"{root.GetType().Name} / 0x{root.HResult:X8}";
    }
    static readonly string BrowserCache=Path.Combine(Dir,"launcher-browser.lease");
    internal sealed record BrowserRequest(string Challenge,string Hwid){
        internal string Url=>Origin+"/account#ice_challenge="+Challenge+"&ice_hwid="+Hwid+"&ice_v=2";
    }
    internal static BrowserRequest NewBrowserRequest()=>new(RandomHex(),Hwid());
    static byte[] B64(string s){
        s=s.Replace('-','+').Replace('_','/');return Convert.FromBase64String(s.PadRight((s.Length+3)/4*4,'='));
    }
    static byte[] PublicKey(){
        using var stream=Application.GetResourceStream(new Uri("pack://application:,,,/Assets/auth-public-key.txt"))?.Stream??throw new InvalidDataException("Missing IceVisuals signing key");
        using var reader=new StreamReader(stream);var raw=B64(reader.ReadToEnd().Trim());
        if(raw.Length!=32)throw new InvalidDataException("Invalid IceVisuals signing key");return raw;
    }
    internal static (Profile Profile,string Token) VerifyBrowserCode(string code,string? challenge,string hwid,byte[] key,long now){
        code=code.Trim();
        if(code.Length>2048||!Regex.IsMatch(code,@"^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]{86}$"))throw new InvalidDataException("Неверный код IceVisuals.");
        var parts=code.Split('.');var bytes=Encoding.ASCII.GetBytes(parts[0]);
        var verifier=new Ed25519Signer();verifier.Init(false,new Ed25519PublicKeyParameters(key,0));verifier.BlockUpdate(bytes,0,bytes.Length);
        if(!verifier.VerifySignature(B64(parts[1])))throw new InvalidDataException("Неверная подпись IceVisuals.");
        using var doc=JsonDocument.Parse(B64(parts[0]));var j=doc.RootElement;
        var nick=j.GetProperty("nick").GetString()!;var token=j.GetProperty("playToken").GetString()!;var nonce=j.GetProperty("challenge").GetString();
        long iat=j.GetProperty("iat").GetInt64(),exp=j.GetProperty("exp").GetInt64(),plus=j.GetProperty("plusExpires").GetInt64();
        if(j.GetProperty("v").GetInt32()!=1||j.GetProperty("aud").GetString()!="icevisuals-browser"||!Hex(nonce)||(challenge!=null&&nonce!=challenge)||j.GetProperty("hwid").GetString()!=hwid||!Hex(token)||!Regex.IsMatch(nick,@"^[A-Za-z0-9_]{3,18}$")||iat>now+60||exp<=now||exp-iat!=86400||exp>now+86460||plus<0)
            throw new InvalidDataException("Код просрочен или выдан для другого устройства.");
        return(new(nick,Math.Min(plus,exp)),token);
    }
    internal static Profile AcceptBrowser(string code,BrowserRequest request){
        var result=VerifyBrowserCode(code,request.Challenge,request.Hwid,PublicKey(),DateTimeOffset.UtcNow.ToUnixTimeSeconds());
        Installer.Atomic(SessionFile,Encoding.ASCII.GetBytes(result.Token));
        Installer.Atomic(BrowserCache,Encoding.ASCII.GetBytes(code.Trim()));
        return result.Profile;
    }
    static Profile? Cached(string token){
        try{if(!File.Exists(BrowserCache)||new FileInfo(BrowserCache).Length>2048)return null;
            var result=VerifyBrowserCode(File.ReadAllText(BrowserCache),null,Hwid(),PublicKey(),DateTimeOffset.UtcNow.ToUnixTimeSeconds());
            return result.Token==token?result.Profile:null;
        }catch{return null;}
    }
    internal static void VerifySelfTest(){
        var priv=new Ed25519PrivateKeyParameters(new Org.BouncyCastle.Security.SecureRandom());
        var pub=priv.GeneratePublicKey().GetEncoded();long t=DateTimeOffset.UtcNow.ToUnixTimeSeconds();
        string nonce=new string('a',64),hwid=new string('b',64),token=new string('c',64);
        string Enc(byte[] b)=>Convert.ToBase64String(b).TrimEnd('=').Replace('+','-').Replace('/','_');
        string payload=Enc(JsonSerializer.SerializeToUtf8Bytes(new{v=1,aud="icevisuals-browser",challenge=nonce,hwid,nick="TestUser",iat=t,exp=t+86400,plusExpires=t+3600,playToken=token}));
        var bytes=Encoding.ASCII.GetBytes(payload);var signer=new Ed25519Signer();signer.Init(true,priv);signer.BlockUpdate(bytes,0,bytes.Length);
        string code=payload+"."+Enc(signer.GenerateSignature());
        if(VerifyBrowserCode(code,nonce,hwid,pub,t).Token!=token)throw new InvalidDataException("Browser code test failed");
        bool rejected=false;try{VerifyBrowserCode(code,new string('d',64),hwid,pub,t);}catch(InvalidDataException){rejected=true;}
        if(!rejected)throw new InvalidDataException("Browser challenge test failed");
        rejected=false;try{VerifyBrowserCode(code,nonce,hwid,pub,t+86401);}catch(InvalidDataException){rejected=true;}
        if(!rejected)throw new InvalidDataException("Expired browser code accepted");
        var actual=PublicKey();if(actual.Length!=32)throw new InvalidDataException("Missing production signing key");
    }
    internal static async Task Probe(){
        using var r=await Http.GetAsync(Origin+"/api/community/health").ConfigureAwait(false);
        if(!r.IsSuccessStatusCode)throw new IOException("IceVisuals service unavailable: "+(int)r.StatusCode);
    }
    internal static async Task<int?> Online(){
        async Task<HttpResponseMessage> Send(HttpClient client)=>await client.GetAsync(Origin+"/api/community/online").ConfigureAwait(false);
        try{
            HttpResponseMessage response;
            try{response=await Send(Http).ConfigureAwait(false);}catch(HttpRequestException ex)when(IsTls(ex)){response=await Send(Compat).ConfigureAwait(false);}
            using var res=response;if(!res.IsSuccessStatusCode)return null;
            using var json=JsonDocument.Parse(await res.Content.ReadAsByteArrayAsync().ConfigureAwait(false));
            return json.RootElement.TryGetProperty("online",out var n)&&n.TryGetInt32(out var count)&&count>=0?count:null;
        }catch{return null;}
    }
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
        async Task<HttpResponseMessage> Send(HttpClient client){
            using var req=new HttpRequestMessage(HttpMethod.Post,path){Content=JsonContent.Create(payload),Version=System.Net.HttpVersion.Version11,VersionPolicy=HttpVersionPolicy.RequestVersionExact};
            if(token!=null)req.Headers.Authorization=new System.Net.Http.Headers.AuthenticationHeaderValue("Bearer",token);
            return await client.SendAsync(req).ConfigureAwait(false);
        }
        HttpResponseMessage response;
        try{response=await Send(Http).ConfigureAwait(false);}
        catch(HttpRequestException ex)when(IsTls(ex)){response=await Send(Compat).ConfigureAwait(false);}
        using var res=response;using var json=JsonDocument.Parse(await res.Content.ReadAsByteArrayAsync().ConfigureAwait(false));
        if(!res.IsSuccessStatusCode)throw new HttpRequestException(json.RootElement.TryGetProperty("error",out var err)?err.GetString():"IceVisuals HTTP "+(int)res.StatusCode,null,res.StatusCode);
        return json.RootElement.Clone();
    }
    internal static async Task<Profile> Login(string nick,string password){
        var data=await Post("login",new{nick,password,hwid=Hwid(),clientVersion=2});
        var token=data.GetProperty("playToken").GetString();if(!Hex(token))throw new InvalidDataException("Invalid IceVisuals session");
        Installer.Atomic(SessionFile,Encoding.ASCII.GetBytes(token!));
        if(File.Exists(BrowserCache))File.Delete(BrowserCache);
        return new(data.GetProperty("nick").GetString()!,data.GetProperty("plusExpires").GetInt64());
    }
    internal static async Task<Profile?> Restore(){
        if(!File.Exists(SessionFile))return null;var token=File.ReadAllText(SessionFile).Trim();if(!Hex(token))return null;
        try{
            string hwid=Hwid(),challenge=RandomHex();
            var data=await Post("restore",new{hwid,challenge},token);
            string code=data.GetProperty("code").GetString()!;
            var verified=VerifyBrowserCode(code,challenge,hwid,PublicKey(),DateTimeOffset.UtcNow.ToUnixTimeSeconds());
            if(verified.Token!=token)throw new InvalidDataException("Session mismatch");
            Installer.Atomic(BrowserCache,Encoding.ASCII.GetBytes(code));
            return verified.Profile;
        }catch(HttpRequestException ex)when(ex.StatusCode==System.Net.HttpStatusCode.Unauthorized){Clear();return null;}
        catch(HttpRequestException){return Cached(token);}
        catch(TaskCanceledException){return Cached(token);}
    }
    internal static void Clear(){if(File.Exists(SessionFile))File.Delete(SessionFile);if(File.Exists(BrowserCache))File.Delete(BrowserCache);}
}
