//go:build windows

package main
import (
 "bytes"
 "compress/gzip"
 _ "embed"
 "encoding/base64"
 "encoding/binary"
 "os"
 "os/exec"
 "syscall"
 "unicode/utf16"
)
//go:embed ui.ps1
var ui string
func launchUI()error{
 p,e:=os.Executable();if e!=nil{return e}
 // Compress the trusted embedded UI to fit the Windows command line limit.
 var packed bytes.Buffer
 z:=gzip.NewWriter(&packed);if _,e=z.Write([]byte(ui));e!=nil{return e};if e=z.Close();e!=nil{return e}
 cmd:="$b=[Convert]::FromBase64String('"+base64.StdEncoding.EncodeToString(packed.Bytes())+"');$s=[IO.MemoryStream]::new($b);$g=[IO.Compression.GzipStream]::new($s,[IO.Compression.CompressionMode]::Decompress);$r=[IO.StreamReader]::new($g,[Text.Encoding]::UTF8);$c=$r.ReadToEnd();$r.Dispose();& ([ScriptBlock]::Create($c))"
 words:=utf16.Encode([]rune(cmd));data:=make([]byte,len(words)*2);for i,w:=range words{binary.LittleEndian.PutUint16(data[i*2:],w)}
 c:=exec.Command("powershell.exe","-NoProfile","-NonInteractive","-STA","-EncodedCommand",base64.StdEncoding.EncodeToString(data))
 c.Env=append(os.Environ(),"ICE_LAUNCHER_EXE="+p);c.SysProcAttr=&syscall.SysProcAttr{HideWindow:true};return c.Run()
}
