package main
import("archive/zip";"bytes";"encoding/json";"os";"path/filepath";"testing";"time")
func TestRelease(t *testing.T){
 a:=Asset{Name:"IceVisuals-Free-1.2.9.jar",URL:"https://github.com/anistatana112-svg/IceVisuals/releases/download/free-v1.2.9/IceVisuals-Free-1.2.9.jar",Size:100}
 r:=Release{Tag:"free-v1.2.9",Assets:[]Asset{a}}
 if _,v,e:=selectAsset(r);e!=nil||v!="1.2.9"{t.Fatal(v,e)}
 r.Tag="launcher-v1.0.0";if _,_,e:=selectAsset(r);e==nil{t.Fatal("launcher selected")}
 if !newer("1.2.10","1.2.9"){t.Fatal("version")}
 if safeURL("https://github.com.evil.test/")||safeURL("http://github.com/"){t.Fatal("unsafe URL")}
}
func TestProfile(t *testing.T){
 in:=[]byte(`{"profiles":{"own":{"name":"My world"}},"clientToken":"original","settings":{"foo":true}}`)
 b,e:=profileData(in,"fabric-loader-0.18.4-1.21.11","C:\\game",4096);if e!=nil{t.Fatal(e)}
 var r struct{Profiles map[string]map[string]any;ClientToken string;Settings map[string]bool}
 if e=json.Unmarshal(b,&r);e!=nil{t.Fatal(e)}
 if r.ClientToken!="original"||!r.Settings["foo"]||r.Profiles["own"]["name"]!="My world"||r.Profiles["icevisuals-managed"]["javaArgs"]!="-Xmx4096M"{t.Fatalf("%+v",r)}
 if _,e=profileData([]byte("broken"),"id","dir",4096);e==nil{t.Fatal("bad profile accepted")}
}
func TestJar(t *testing.T){
 var b bytes.Buffer;w:=zip.NewWriter(&b);f,_:=w.Create("fabric.mod.json");f.Write([]byte(`{"id":"icevisuals","version":"1.2.9","depends":{"minecraft":"1.21.11"}}`));w.Close()
 if v,e:=modMetadata(b.Bytes(),"icevisuals");e!=nil||v!="1.2.9"{t.Fatal(v,e)}
 if _,e:=modMetadata(b.Bytes(),"fabric-api");e==nil{t.Fatal("wrong mod accepted")}
 if e:=checkDigest(b.Bytes(),"sha256:bad");e==nil{t.Fatal("bad digest")}
}
func TestFabric(t *testing.T){
 f:=ModFile{URL:"https://cdn.modrinth.com/data/P7dR8mSH/versions/test/api.jar",Filename:"api.jar",Primary:true,Size:1,Hashes:map[string]string{"sha512":string(bytes.Repeat([]byte("a"),128))}}
 vs:=[]ModVersion{{Number:"wrong",Kind:"release",Games:[]string{"1.20"},Loaders:[]string{"fabric"},Files:[]ModFile{f},Published:time.Now()},{Number:"correct",Kind:"release",Games:[]string{game},Loaders:[]string{"fabric"},Files:[]ModFile{f}}}
 if _,v,e:=chooseAPI(vs);e!=nil||v!="correct"{t.Fatal(v,e)}
 if !verAtLeast("0.18.4",[3]int{0,18,4})||verAtLeast("0.18.3",[3]int{0,18,4}){t.Fatal("loader version")}
}
func TestAtomic(t *testing.T){p:=filepath.Join(t.TempDir(),"dir","file");if e:=atomic(p,[]byte("old"));e!=nil{t.Fatal(e)};if e:=atomic(p,[]byte("new"));e!=nil{t.Fatal(e)};b,_:=os.ReadFile(p);if string(b)!="new"{t.Fatal(string(b))}}
