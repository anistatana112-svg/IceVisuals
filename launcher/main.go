package main

import (
 "archive/zip"
 "bytes"
 "crypto/sha256"
 "crypto/sha512"
 "encoding/hex"
 "encoding/json"
 "errors"
 "fmt"
 "io"
 "net/http"
 "net/url"
 "os"
 "path/filepath"
 "regexp"
 "sort"
 "strconv"
 "strings"
 "time"
)
const game="1.21.11"
const version="1.0.0"
const releaseURL="https://api.github.com/repos/anistatana112-svg/IceVisuals/releases/latest"
var semver=regexp.MustCompile(`^[0-9]+\.[0-9]+\.[0-9]+$`)
var assetPattern=regexp.MustCompile(`^IceVisuals-Free-([0-9]+\.[0-9]+\.[0-9]+)\.jar$`)
var allowed=map[string]bool{"api.github.com":true,"github.com":true,"release-assets.githubusercontent.com":true,"objects.githubusercontent.com":true,"github-releases.githubusercontent.com":true,"meta.fabricmc.net":true,"api.modrinth.com":true,"cdn.modrinth.com":true}
func safeURL(raw string)bool{u,e:=url.Parse(raw);return e==nil&&u.Scheme=="https"&&u.User==nil&&u.Port()==""&&allowed[u.Hostname()]}
var client=&http.Client{Timeout:2*time.Minute,CheckRedirect:func(r *http.Request,prev []*http.Request)error{if len(prev)>5||!safeURL(r.URL.String()){return errors.New("unsafe redirect")};return nil}}
type Asset struct{Name string `json:"name"`; URL string `json:"browser_download_url"`; Digest string `json:"digest"`; Size int64 `json:"size"`}
type Release struct{Tag string `json:"tag_name"`; Assets []Asset `json:"assets"`; Draft bool; Prerelease bool}
type ModFile struct{URL string `json:"url"`;Filename string `json:"filename"`;Hashes map[string]string `json:"hashes"`;Primary bool `json:"primary"`;Size int64 `json:"size"`}
type ModVersion struct{Number string `json:"version_number"`;Kind string `json:"version_type"`;Published time.Time `json:"date_published"`;Games []string `json:"game_versions"`; Loaders []string `json:"loaders"`; Files []ModFile `json:"files"`}
type State struct{Installed string `json:"installed"`; Latest string `json:"latest"`; Loader string `json:"loader"`; API string `json:"api"`; GameDir string `json:"gameDir"`; RAM int `json:"ram"`; Ready bool `json:"ready"`; Error string `json:"error,omitempty"`}
type Layout struct{Root,Game,Mod,API,State,Minecraft string}
func layout() (Layout,error){
 app:=os.Getenv("APPDATA");if app==""{return Layout{},errors.New("Не найдена папка APPDATA")}
 root:=filepath.Join(app,"IceVisualsLauncher"); g:=filepath.Join(root,"game"); return Layout{root,g,filepath.Join(g,"mods","IceVisuals.jar"),filepath.Join(g,"mods","fabric-api.jar"),filepath.Join(root,"state.json"),filepath.Join(app,".minecraft")},nil
}
func get(raw string, max int64)([]byte,error){
 if !safeURL(raw){return nil,errors.New("Недопустимый адрес загрузки")}
 r,e:=http.NewRequest("GET",raw,nil);if e!=nil{return nil,e};r.Header.Set("User-Agent","IceVisualsLauncher/"+version); r.Header.Set("Accept","application/json, application/octet-stream")
 resp,e:=client.Do(r);if e!=nil{return nil,e};defer resp.Body.Close()
 if resp.StatusCode!=200{return nil,fmt.Errorf("%s: HTTP %d",r.URL.Host,resp.StatusCode)}
 if resp.ContentLength>max{return nil,errors.New("Файл слишком большой")}
 b,e:=io.ReadAll(io.LimitReader(resp.Body,max+1));if e!=nil{return nil,e};if int64(len(b))>max||len(b)==0{return nil,errors.New("Недопустимый размер файла")};return b,nil
}
func jsonGet(raw string,v any)error{b,e:=get(raw,8<<20);if e!=nil{return e};return json.Unmarshal(b,v)}
func latest()(Asset,string,error){
 var r Release
 if e:=jsonGet(releaseURL,&r);e==nil{if a,v,e:=selectAsset(r);e==nil{return a,v,nil}}
 var rs []Release;if e:=jsonGet("https://api.github.com/repos/anistatana112-svg/IceVisuals/releases?per_page=30",&rs);e!=nil{return Asset{},"",e}
 var best Asset;ver:="";for _,r:=range rs{if a,v,e:=selectAsset(r);e==nil&&(ver==""||newer(v,ver)){best=a;ver=v}}
 if ver==""{return Asset{},"",errors.New("Нет совместимого стабильного релиза IceVisuals")};return best,ver,nil
}
func newer(a,b string)bool{x,y:=strings.Split(a,"."),strings.Split(b,".");for i:=0;i<3;i++{n,_:=strconv.Atoi(x[i]);m,_:=strconv.Atoi(y[i]);if n!=m{return n>m}};return false}
func selectAsset(r Release)(Asset,string,error){
 if r.Draft||r.Prerelease{return Asset{},"",errors.New("Релиз не является стабильным")}
 for _,a:=range r.Assets{m:=assetPattern.FindStringSubmatch(a.Name);if len(m)!=2||r.Tag!="free-v"+m[1]{continue}
  prefix:="https://github.com/anistatana112-svg/IceVisuals/releases/download/"+r.Tag+"/"
  if a.URL==prefix+a.Name&&a.Size>0&&a.Size<128<<20 {return a,m[1],nil}
 };return Asset{},"",errors.New("В последнем релизе отсутствует совместимый IceVisuals Free JAR")
}
func checkDigest(b []byte,d string)error{if d==""{return nil};var actual string;if strings.HasPrefix(d,"sha256:"){h:=sha256.Sum256(b);actual="sha256:"+hex.EncodeToString(h[:])}else if strings.HasPrefix(d,"sha512:"){h:=sha512.Sum512(b);actual="sha512:"+hex.EncodeToString(h[:])}else{return errors.New("Неизвестный алгоритм хеша")};if !strings.EqualFold(actual,d){return errors.New("Контрольная сумма не совпала")};return nil}
func modMetadata(b []byte,id string)(string,error){
 z,e:=zip.NewReader(bytes.NewReader(b),int64(len(b)));if e!=nil{return "",errors.New("Загруженный JAR повреждён")}
 for _,f:=range z.File{if f.Name!="fabric.mod.json"{continue};if f.UncompressedSize64>1<<20{return "",errors.New("Слишком большой манифест")}
  rd,e:=f.Open();if e!=nil{return "",e};d,e:=io.ReadAll(io.LimitReader(rd,1<<20));rd.Close();if e!=nil{return "",e}
  var m struct{ID,Version string;Depends map[string]json.RawMessage};if e=json.Unmarshal(d,&m);e!=nil{return "",e};if m.ID!=id||m.Version==""{return "",errors.New("JAR не является ожидаемым модом")}
  if id=="icevisuals"{var mc string;if json.Unmarshal(m.Depends["minecraft"],&mc)!=nil||mc!=game{return "",errors.New("IceVisuals не совместим с Minecraft "+game)}}
  return m.Version,nil
 }
 return "",errors.New("В JAR нет fabric.mod.json")
}
func readMod(path,id string)string{b,e:=os.ReadFile(path);if e!=nil||len(b)>128<<20{return ""};v,e:=modMetadata(b,id);if e!=nil{return ""};return v}
func has(a []string,s string)bool{for _,v:=range a{if v==s{return true}};return false}
func chooseAPI(v []ModVersion)(ModFile,string,error){
 sort.SliceStable(v,func(i,j int)bool{return v[i].Published.After(v[j].Published)})
 for _,x:=range v{if x.Kind!="release"||!has(x.Games,game)||!has(x.Loaders,"fabric"){continue};for _,f:=range x.Files{if f.Primary&&strings.HasSuffix(f.Filename,".jar")&&strings.HasPrefix(f.URL,"https://cdn.modrinth.com/")&&len(f.Hashes["sha512"])==128&&f.Size>0&&f.Size<128<<20{return f,x.Number,nil}}}
 return ModFile{},"",errors.New("Не найден совместимый Fabric API")
}
func fabricAPI()(ModFile,string,error){var v []ModVersion;q:=url.Values{"loaders":{`["fabric"]`},"game_versions":{`["1.21.11"]`}};e:=jsonGet("https://api.modrinth.com/v2/project/fabric-api/version?"+q.Encode(),&v);if e!=nil{return ModFile{},"",e};return chooseAPI(v)}
func verAtLeast(s string,required [3]int)bool{if !semver.MatchString(s){return false};p:=strings.Split(s,".");for i,x:=range p{n,_:=strconv.Atoi(x);if n!=required[i]{return n>required[i]}};return true}
func loader()(string,[]byte,error){var v []struct{Loader struct{Version string;Stable bool}}
 if e:=jsonGet("https://meta.fabricmc.net/v2/versions/loader/"+game,&v);e!=nil{return "",nil,e}
 for _,x:=range v{l:=x.Loader;if !l.Stable||!verAtLeast(l.Version,[3]int{0,18,4}){continue}
  id:="fabric-loader-"+l.Version+"-"+game
  b,e:=get("https://meta.fabricmc.net/v2/versions/loader/"+game+"/"+l.Version+"/profile/json",8<<20);if e!=nil{return "",nil,e}
  var p struct{ID,InheritsFrom,MainClass string};if json.Unmarshal(b,&p)!=nil||p.ID!=id||p.InheritsFrom!=game||p.MainClass==""{return "",nil,errors.New("Некорректный профиль Fabric")}
  return id,b,nil
 };return "",nil,errors.New("Не найден совместимый Fabric Loader")
}
func atomic(path string,b []byte)error{
 if e:=os.MkdirAll(filepath.Dir(path),0700);e!=nil{return e};f,e:=os.CreateTemp(filepath.Dir(path),".icevisuals-*");if e!=nil{return e};temp:=f.Name();defer os.Remove(temp);if _,e=f.Write(b);e!=nil{f.Close();return e};if e=f.Sync();e!=nil{f.Close();return e};if e=f.Close();e!=nil{return e};return os.Rename(temp,path)
}
func profiles(root string)[]string{var out []string;for _,name:=range []string{"launcher_profiles.json","launcher_profiles_microsoft_store.json"}{p:=filepath.Join(root,name);if _,e:=os.Stat(p);e==nil{out=append(out,p)}};return out}
func profileData(old []byte,id,dir string,ram int)([]byte,error){
 var root map[string]json.RawMessage
 if e:=json.Unmarshal(old,&root);e!=nil||root==nil{return nil,errors.New("Файл профилей повреждён; изменения не внесены")}
 var prof map[string]json.RawMessage
 if b:=root["profiles"];len(b)>0{if e:=json.Unmarshal(b,&prof);e!=nil{return nil,e}}
 if prof==nil{prof=map[string]json.RawMessage{}}
 now:=time.Now().UTC().Format(time.RFC3339)
 // Preserve unrelated settings and Minecraft accounts, update only our profile.
 own:=map[string]any{"name":"IceVisuals • 1.21.11","type":"custom","lastVersionId":id,"gameDir":dir,"javaArgs":fmt.Sprintf("-Xmx%dM",ram),"icon":"Furnace","created":now,"lastUsed":now}
 if prior:=prof["icevisuals-managed"];len(prior)>0{var m map[string]any;if json.Unmarshal(prior,&m)==nil{if x,ok:=m["created"].(string);ok{own["created"]=x};for _,k:=range []string{"resolution","javaDir"}{if x,ok:=m[k];ok{own[k]=x}}}}
 b,e:=json.Marshal(own);if e!=nil{return nil,e};prof["icevisuals-managed"]=b;root["profiles"],e=json.Marshal(prof);if e!=nil{return nil,e};return json.MarshalIndent(root,"","  ")
}
func readState(l Layout)State{v:=State{RAM:4096,GameDir:l.Game};if b,e:=os.ReadFile(l.State);e==nil{_ =json.Unmarshal(b,&v)};v.GameDir=l.Game;v.Installed=readMod(l.Mod,"icevisuals");v.API=readMod(l.API,"fabric-api");v.Ready=v.Installed!=""&&v.API!=""&&v.Loader!=""&&semver.MatchString(strings.TrimSuffix(strings.TrimPrefix(v.Loader,"fabric-loader-"),"-"+game));if v.Ready{_,e:=os.Stat(filepath.Join(l.Minecraft,"versions",v.Loader,v.Loader+".json"));v.Ready=e==nil&&len(profiles(l.Minecraft))>0};return v}
func output(v State){b,_:=json.Marshal(v);fmt.Println(string(b))}
func stage(s string){fmt.Fprintln(os.Stderr,s)}
func install(l Layout,ram int)(State,error){
 state:=readState(l);if ram<2048||ram>16384{return state,errors.New("Допустимая память: 2048–16384 МБ")}
 ps:=profiles(l.Minecraft);if len(ps)==0{return state,errors.New("Сначала откройте официальный Minecraft Launcher, войдите и закройте его. Профили не найдены.")}
 // Check all existing profile files before downloading; never create/overwrite invalid ones.
 for _,p:=range ps{b,e:=os.ReadFile(p);if e!=nil{return state,e};if _,e=profileData(b,"test",l.Game,ram);e!=nil{return state,e}}
 stage("Проверка последнего релиза IceVisuals…");a,v,e:=latest();if e!=nil{return state,e};state.Latest=v
 stage("Загрузка совместимого Fabric Loader…");id,profile,e:=loader();if e!=nil{return state,e}
 stage("Проверка Fabric API…");api,av,e:=fabricAPI();if e!=nil{return state,e}
 stage("Загрузка IceVisuals "+v+"…");mod,e:=get(a.URL,128<<20);if e!=nil{return state,e};if int64(len(mod))!=a.Size{return state,errors.New("Размер IceVisuals не совпал")};if e=checkDigest(mod,a.Digest);e!=nil{return state,e};mv,e:=modMetadata(mod,"icevisuals");if e!=nil||mv!=v{return state,errors.New("Версия JAR не соответствует релизу")}
 stage("Загрузка Fabric API…");apib,e:=get(api.URL,128<<20);if e!=nil{return state,e};if int64(len(apib))!=api.Size{return state,errors.New("Размер Fabric API не совпал")};if e=checkDigest(apib,"sha512:"+api.Hashes["sha512"]);e!=nil{return state,e};if _,e=modMetadata(apib,"fabric-api");e!=nil{return state,e}
 stage("Установка в отдельный игровой профиль…")
 // Only replace files owned by this launcher. Worlds and other mods are untouched.
 for _,x:=range []struct{p string;b []byte}{{filepath.Join(l.Minecraft,"versions",id,id+".json"),profile},{l.Mod,mod},{l.API,apib}}{if e=atomic(x.p,x.b);e!=nil{return state,e}}
 for _,p:=range ps{old,e:=os.ReadFile(p);if e!=nil{return state,e};newData,e:=profileData(old,id,l.Game,ram);if e!=nil{return state,e};backup:=p+".icevisuals-"+strconv.FormatInt(time.Now().UnixNano(),10)+".bak";if e=atomic(backup,old);e!=nil{return state,e};if e=atomic(p,newData);e!=nil{return state,e}}
 state=State{Installed:v,Latest:v,Loader:id,API:av,GameDir:l.Game,RAM:ram,Ready:true};b,_:=json.MarshalIndent(state,"","  ");if e=atomic(l.State,b);e!=nil{return state,e}
 stage("Готово. Выберите профиль IceVisuals в Minecraft Launcher.");return state,nil
}
func backend(args []string)int{
 l,e:=layout();if e!=nil{output(State{Error:e.Error()});return 1}
 switch args[0]{
 case "--status":s:=readState(l);_,v,e:=latest();if e==nil{s.Latest=v}else{s.Error=e.Error()};output(s);return 0
 case "--local":output(readState(l));return 0
 case "--install":ram:=4096;if len(args)>1{if n,x:=strconv.Atoi(args[1]);x==nil{ram=n}};s,e:=install(l,ram);if e!=nil{s.Error=e.Error();output(s);return 1};output(s);return 0
 default:output(State{Error:"Неизвестная команда"});return 1
 }
}
func main(){if len(os.Args)>1{os.Exit(backend(os.Args[1:]))};if e:=launchUI();e!=nil{fmt.Fprintln(os.Stderr,e);os.Exit(1)}}
