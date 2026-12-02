"""Standalone IceVisuals community API. Deploy behind HTTPS reverse proxy."""
import os, json, sqlite3, time, secrets, hmac, re, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
DB=os.environ.get("ICE_DB","community.sqlite3")
ADMIN=os.environ["ICE_ADMIN_TOKEN"]
LOCK=threading.Lock()
with sqlite3.connect(DB) as db:
    db.executescript("CREATE TABLE IF NOT EXISTS profiles(id TEXT PRIMARY KEY,name TEXT,body TEXT,created INTEGER); CREATE TABLE IF NOT EXISTS online(id TEXT PRIMARY KEY,version TEXT,seen INTEGER); CREATE TABLE IF NOT EXISTS cosmetics(id TEXT PRIMARY KEY,world TEXT,player TEXT,crown INTEGER,wings INTEGER,seen INTEGER);")
BOOL=set("watermark keybindHud handAnimations trails cosmeticCrown cosmeticWings smallOffhand noFire killEffect totemEffect optimization crosshairEditor memoryManager maceHelper damagerHelper discordRpc damageNumbers hitParticles criticalEffect autumn weather blockOverlay hitboxHelpers pvpSave customSky music trajectories armor target cooldown snow fakeName updateNotifications".split())
NUM={"handStyle":(0,2),"trailDensity":(1,4),"offhandScale":(.2,1),"totemStyle":(0,4),"optimizationDistance":(2,32),"crosshairSize":(1,12),"crosshairGap":(0,10),"crosshairColor":(-2147483648,2147483647),"particleSize":(1,12),"particleLife":(50,3000),"weatherMode":(0,2),"hudX":(-10000,10000),"hudY":(-10000,10000),"hudScale":(.35,2)}
def valid(cfg):
    if type(cfg)!=dict or set(cfg)!={"format","schema","settings"} or cfg["format"]!="icevisuals" or type(cfg["schema"])!=int or cfg["schema"]!=1: return False
    s=cfg["settings"]
    if type(s)!=dict: return False
    for k,v in s.items():
        if k in BOOL:
            if type(v)!=bool:return False
        elif k in NUM:
            if type(v) not in (int,float) or not NUM[k][0]<=v<=NUM[k][1]:return False
        elif k in ("nickname","discordApplicationId","discordImageKey"):
            if type(v)!=str or len(v)>64 or any(ord(c)<32 for c in v):return False
        elif k in ("positions","scales","binds"):
            if type(v)!=dict or len(v)>64:return False
            for n,a in v.items():
                if not re.fullmatch(r"[\w /-]{1,48}",n):return False
                if k=="positions" and not(type(a)==list and len(a)==2 and all(type(i)==int and -10000<=i<=10000 for i in a)):return False
                if k=="scales" and not(type(a) in (int,float) and .4<=a<=2):return False
                if k=="binds" and not(type(a)==int and 32<=a<=348):return False
        else:return False
    return True
class API(BaseHTTPRequestHandler):
    def reply(self,status,data):
        body=json.dumps(data,ensure_ascii=False,allow_nan=False).encode()
        self.send_response(status);self.send_header("Content-Type","application/json; charset=utf-8");self.send_header("Content-Length",str(len(body)));self.end_headers();self.wfile.write(body)
    def do_GET(self):
        with sqlite3.connect(DB) as db:
            if self.path=="/profiles":
                return self.reply(200,[dict(id=i,name=n,created=t) for i,n,t in db.execute("SELECT id,name,created FROM profiles ORDER BY created DESC LIMIT 200")])
            if self.path.startswith("/profiles/"):
                row=db.execute("SELECT body FROM profiles WHERE id=?",(self.path[10:],)).fetchone()
                return self.reply(200,json.loads(row[0])) if row else self.reply(404,{"error":"not found"})
            if self.path.startswith("/cosmetics/"):
                world=self.path[11:]
                if not re.fullmatch(r"[a-f0-9]{64}",world):return self.reply(400,{"error":"invalid world"})
                return self.reply(200,[dict(player=p,crown=bool(c),wings=bool(w)) for p,c,w in db.execute("SELECT player,crown,wings FROM cosmetics WHERE world=? AND seen>? LIMIT 500",(world,int(time.time())-120))])
            if self.path=="/online":
                return self.reply(200,{"online":db.execute("SELECT count(*) FROM online WHERE seen>?",(int(time.time())-120,)).fetchone()[0]})
        self.reply(404,{"error":"not found"})
    def do_POST(self):
        try:
            n=int(self.headers.get("Content-Length","0"))
            if not 0<n<=32768:return self.reply(413,{"error":"size"})
            data=json.loads(self.rfile.read(n))
            with LOCK,sqlite3.connect(DB) as db:
                if self.path=="/profiles":
                    name=data["name"];cfg=data["config"]
                    if type(name)!=str or not re.fullmatch(r"[\w -]{1,48}",name) or not valid(cfg):return self.reply(400,{"error":"invalid config"})
                    if db.execute("SELECT count(*) FROM profiles").fetchone()[0]>=1000:return self.reply(429,{"error":"catalog full"})
                    i=secrets.token_hex(16);db.execute("INSERT INTO profiles VALUES(?,?,?,?)",(i,name,json.dumps(cfg,allow_nan=False),int(time.time())));return self.reply(201,{"id":i})
                if self.path=="/cosmetics":
                    i=data["id"];world=data["world"];player=data["player"];c=data["crown"];w=data["wings"]
                    if not re.fullmatch(r"[a-f0-9]{32}",i) or not re.fullmatch(r"[a-f0-9]{64}",world) or not re.fullmatch(r"[a-f0-9-]{36}",player) or type(c)!=bool or type(w)!=bool:return self.reply(400,{"error":"invalid cosmetics"})
                    now=int(time.time());db.execute("DELETE FROM cosmetics WHERE seen<?",(now-120,));db.execute("INSERT OR REPLACE INTO cosmetics VALUES(?,?,?,?,?,?)",(i,world,player,int(c),int(w),now));return self.reply(200,{"ok":True})
                if self.path=="/heartbeat":
                    i=data["id"];v=data["version"]
                    if not re.fullmatch(r"[a-f0-9]{32}",i) or not re.fullmatch(r"[0-9.]{1,20}",v):return self.reply(400,{"error":"invalid heartbeat"})
                    now=int(time.time());db.execute("DELETE FROM online WHERE seen<?",(now-120,));db.execute("INSERT OR REPLACE INTO online VALUES(?,?,?)",(i,v,now));return self.reply(200,{"ok":True})
            self.reply(404,{"error":"not found"})
        except (ValueError,TypeError,KeyError,RecursionError):self.reply(400,{"error":"invalid request"})
    def do_DELETE(self):
        if not hmac.compare_digest(self.headers.get("Authorization",""),"Bearer "+ADMIN):return self.reply(403,{"error":"forbidden"})
        if not self.path.startswith("/profiles/"):return self.reply(404,{"error":"not found"})
        with sqlite3.connect(DB) as db:db.execute("DELETE FROM profiles WHERE id=?",(self.path[10:],))
        self.reply(200,{"ok":True})
if __name__=="__main__":
    ThreadingHTTPServer(("127.0.0.1",8080),API).serve_forever()
