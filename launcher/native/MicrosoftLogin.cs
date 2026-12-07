using System.Diagnostics;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json.Nodes;
using CmlLib.Core.Auth;
namespace IceVisuals.Launcher;
internal sealed record Player(MSession Session,string Skin,DateTimeOffset Expires);
internal static class MicrosoftLogin
{
    static readonly HttpClient Http=new(new HttpClientHandler{AllowAutoRedirect=false}){Timeout=TimeSpan.FromSeconds(35)};
    static string S(JsonNode? node,string key)=>node?[key]?.GetValue<string>()??"";
    static async Task<JsonNode> Form(string endpoint,Dictionary<string,string> values,CancellationToken ct,bool allowError=false)
    {
        using var response=await Http.PostAsync(endpoint,new FormUrlEncodedContent(values),ct);
        var value=JsonNode.Parse(await response.Content.ReadAsStringAsync(ct))??throw new InvalidOperationException("Пустой ответ Microsoft.");
        if(!response.IsSuccessStatusCode&&!allowError)throw new InvalidOperationException("Microsoft: "+(S(value,"error")==""?$"HTTP {(int)response.StatusCode}":S(value,"error")));
        return value;
    }
    static async Task<JsonNode> Post(string endpoint,object value,CancellationToken ct)
    {
        using var req=new HttpRequestMessage(HttpMethod.Post,endpoint){Content=JsonContent.Create(value)};
        req.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/json"));req.Headers.TryAddWithoutValidation("x-xbl-contract-version","1");
        using var response=await Http.SendAsync(req,ct);
        if(!response.IsSuccessStatusCode)throw new InvalidOperationException($"Сервис Xbox/Minecraft отказал: HTTP {(int)response.StatusCode}. Проверьте, что Client ID одобрен и аккаунт имеет доступ к игре.");
        return JsonNode.Parse(await response.Content.ReadAsStringAsync(ct))??throw new InvalidOperationException("Пустой ответ.");
    }
    static async Task<JsonNode> Get(string endpoint,string token,CancellationToken ct)
    {
        using var req=new HttpRequestMessage(HttpMethod.Get,endpoint);req.Headers.Authorization=new AuthenticationHeaderValue("Bearer",token);
        using var res=await Http.SendAsync(req,ct);if(!res.IsSuccessStatusCode)throw new InvalidOperationException($"Minecraft: HTTP {(int)res.StatusCode}. Требуется лицензированный профиль.");
        return JsonNode.Parse(await res.Content.ReadAsStringAsync(ct))??throw new InvalidOperationException("Пустой профиль.");
    }
    internal static async Task<Player> Login(string clientId,Action<string,string> showCode,CancellationToken ct)
    {
        if(!Guid.TryParse(clientId,out _))throw new InvalidOperationException("Введите одобренный Application Client ID в настройках.");
        const string auth="https://login.microsoftonline.com/consumers/oauth2/v2.0/";
        var d=await Form(auth+"devicecode",new(){["client_id"]=clientId,["scope"]="XboxLive.signin offline_access"},ct);
        string code=S(d,"user_code"),device=S(d,"device_code"),url=S(d,"verification_uri");
        if(code==""||device==""||!Uri.TryCreate(url,UriKind.Absolute,out var u)||u.Scheme!="https"||!(u.Host=="microsoft.com"||u.Host=="www.microsoft.com"||u.Host=="login.microsoftonline.com"))throw new InvalidOperationException("Некорректный код Microsoft.");
        showCode(code,url);
        int interval=Math.Max(5,d["interval"]?.GetValue<int>()??5);
        var deadline=DateTimeOffset.UtcNow.AddSeconds(Math.Min(900,d["expires_in"]?.GetValue<int>()??900));
        string msa="";
        while(DateTimeOffset.UtcNow<deadline){
            await Task.Delay(TimeSpan.FromSeconds(interval),ct);
            var t=await Form(auth+"token",new(){["client_id"]=clientId,["grant_type"]="urn:ietf:params:oauth:grant-type:device_code",["device_code"]=device},ct,true);
            msa=S(t,"access_token");if(msa!="")break;
            var error=S(t,"error");if(error=="authorization_pending")continue;if(error=="slow_down"){interval+=5;continue;}
            throw new InvalidOperationException("Microsoft: "+error);
        }
        if(msa=="")throw new TimeoutException("Время подтверждения входа истекло.");
        var xbox=await Post("https://user.auth.xboxlive.com/user/authenticate",new{Properties=new{AuthMethod="RPS",SiteName="user.auth.xboxlive.com",RpsTicket="d="+msa},RelyingParty="http://auth.xboxlive.com",TokenType="JWT"},ct);
        var xsts=await Post("https://xsts.auth.xboxlive.com/xsts/authorize",new{Properties=new{SandboxId="RETAIL",UserTokens=new[]{S(xbox,"Token")}},RelyingParty="rp://api.minecraftservices.com/",TokenType="JWT"},ct);
        string uhs=S(xsts["DisplayClaims"]?["xui"]?[0],"uhs"),token=S(xsts,"Token");
        if(uhs==""||token=="")throw new InvalidOperationException("Xbox не выдал сессию.");
        var mc=await Post("https://api.minecraftservices.com/authentication/login_with_xbox",new{identityToken=$"XBL3.0 x={uhs};{token}"},ct);
        string access=S(mc,"access_token");if(access=="")throw new InvalidOperationException("Minecraft не выдал токен.");
        var ent=await Get("https://api.minecraftservices.com/entitlements/mcstore",access,ct);
        if(ent["items"] is not JsonArray items||items.Count==0)throw new InvalidOperationException("На аккаунте не найдена лицензия Minecraft Java.");
        var profile=await Get("https://api.minecraftservices.com/minecraft/profile",access,ct);
        string name=S(profile,"name"),id=S(profile,"id");
        if(!System.Text.RegularExpressions.Regex.IsMatch(name,@"^[A-Za-z0-9_]{3,16}$")||!System.Text.RegularExpressions.Regex.IsMatch(id,@"^[a-fA-F0-9]{32}$"))throw new InvalidOperationException("Некорректный профиль Minecraft.");
        string skin=profile["skins"]?.AsArray().Where(x=>S(x,"state")=="ACTIVE").Select(x=>S(x,"url")).FirstOrDefault()??"";
        if(!Uri.TryCreate(skin,UriKind.Absolute,out var su)||su.Scheme!="https"||su.Host!="textures.minecraft.net")skin="";
        return new(new MSession{Username=name,UUID=id,AccessToken=access},skin,DateTimeOffset.UtcNow.AddSeconds(Math.Max(0,(mc["expires_in"]?.GetValue<int>()??3600)-60)));
    }
}
