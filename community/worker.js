async function plusExpiry(env,code,installation){
 if(!env.DB||typeof code!=="string"||!/^[a-f0-9]{64}$/.test(code)||typeof installation!=="string"||!/^[a-f0-9]{32}$/.test(installation))return 0;
 const hash=Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(code))),b=>b.toString(16).padStart(2,"0")).join("");
 const now=Math.floor(Date.now()/1000);
 await env.DB.prepare("CREATE TABLE IF NOT EXISTS plus_codes (code_hash TEXT PRIMARY KEY, expires_at INTEGER NOT NULL, installation TEXT)").run();
 await env.DB.prepare("UPDATE plus_codes SET installation=? WHERE code_hash=? AND installation IS NULL AND expires_at>?").bind(installation,hash,now).run();
 const row=await env.DB.prepare("SELECT expires_at FROM plus_codes WHERE code_hash=? AND installation=? AND expires_at>?").bind(hash,installation,now).first();
 return row?.expires_at||0;
}
async function sitePlusExpiry(proof){
 if(typeof proof!=="string"||!/^[a-f0-9]{64}\.\d{10}\.[a-f0-9]{64}$/.test(proof))return 0;
 try{const r=await fetch("https://icevisualss.pages.dev/api/client/entitlement",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({proof}),redirect:"error",signal:AbortSignal.timeout(6000)});if(!r.ok)return 0;const b=await r.json();return Number.isSafeInteger(b.expires)?b.expires:0;}catch{return 0;}
}
async function updateBadge(env,id,expiry,badge,now,pet){
 await env.DB.prepare("CREATE TABLE IF NOT EXISTS plus_presence_badges (id TEXT PRIMARY KEY, badge INTEGER NOT NULL, expires_at INTEGER NOT NULL)").run();
 await env.DB.prepare("DELETE FROM plus_presence_badges WHERE expires_at<=?").bind(now).run();
 if(expiry>now&&Number.isInteger(badge)&&badge>=0&&badge<=2)await env.DB.prepare("INSERT INTO plus_presence_badges VALUES(?,?,?) ON CONFLICT(id) DO UPDATE SET badge=excluded.badge,expires_at=excluded.expires_at").bind(id,badge,Math.min(expiry,now+120)).run();
 else await env.DB.prepare("DELETE FROM plus_presence_badges WHERE id=?").bind(id).run();
 await env.DB.prepare("CREATE TABLE IF NOT EXISTS plus_presence_pets (id TEXT PRIMARY KEY, pet INTEGER NOT NULL, expires_at INTEGER NOT NULL)").run();
 await env.DB.prepare("DELETE FROM plus_presence_pets WHERE expires_at<=?").bind(now).run();
 if(expiry>now&&Number.isInteger(pet)&&pet>=0&&pet<4)await env.DB.prepare("INSERT INTO plus_presence_pets VALUES(?,?,?) ON CONFLICT(id) DO UPDATE SET pet=excluded.pet,expires_at=excluded.expires_at").bind(id,pet,Math.min(expiry,now+120)).run();
 else await env.DB.prepare("DELETE FROM plus_presence_pets WHERE id=?").bind(id).run();
}
export default {
 async fetch(request, env) {
  const path = new URL(request.url).pathname;
  const json = (data,status=200)=>Response.json(data,{status,headers:{"Cache-Control":"no-store"}});
  if(path==="/plus/status"&&request.method==="POST"){
   try{const raw=await request.text();if(raw.length>1024)return json({error:"Too large"},413);const b=JSON.parse(raw);return json({expires:await plusExpiry(env,b.code,b.installation)});}catch{return json({error:"Unavailable"},503);}
  }
  if(path==="/auth/challenge" && request.method==="GET"){
   if(!env.AUTH_SECRET)return json({error:"Authentication unavailable"},503);
   const nonce=crypto.randomUUID().replaceAll("-",""),expires=Math.floor(Date.now()/1000)+90;
   const key=await crypto.subtle.importKey("raw",new TextEncoder().encode(env.AUTH_SECRET),{name:"HMAC",hash:"SHA-256"},false,["sign"]);
   const sig=Array.from(new Uint8Array(await crypto.subtle.sign("HMAC",key,new TextEncoder().encode(nonce+"."+expires))),b=>b.toString(16).padStart(2,"0")).join("");
   return json({challenge:nonce,expires,signature:sig});
  }
  if(path==="/auth/verify" && request.method==="POST"){
   if(!env.AUTH_SECRET||!env.DB)return json({error:"Authentication unavailable"},503);
   if(Number(request.headers.get("content-length")||0)>4096)return json({error:"Too large"},413);
   let b;try{const raw=await request.text();if(raw.length>4096)return json({error:"Too large"},413);b=JSON.parse(raw);}catch{return json({error:"Invalid request"},400);}
   const {challenge,expires,signature,username}=b;
   if(!/^[a-f0-9]{32}$/.test(challenge)||!Number.isInteger(expires)||expires<Math.floor(Date.now()/1000)||expires>Math.floor(Date.now()/1000)+90||!/^[a-f0-9]{64}$/.test(signature)||!/^[A-Za-z0-9_]{1,16}$/.test(username))return json({error:"Invalid challenge"},400);
   const key=await crypto.subtle.importKey("raw",new TextEncoder().encode(env.AUTH_SECRET),{name:"HMAC",hash:"SHA-256"},false,["verify"]);
   const sig=Uint8Array.from(signature.match(/../g),x=>parseInt(x,16));
   if(!await crypto.subtle.verify("HMAC",key,sig,new TextEncoder().encode(challenge+"."+expires)))return json({error:"Invalid signature"},403);
   const url=new URL("https://sessionserver.mojang.com/session/minecraft/hasJoined");url.searchParams.set("username",username);url.searchParams.set("serverId",challenge);
   let profile;try{const response=await fetch(url);if(!response.ok)return json({error:"Minecraft session not verified"},403);profile=await response.json();}catch{return json({error:"Verification unavailable"},503);}
   if(!/^[a-f0-9]{32}$/.test(profile.id)||profile.name.toLowerCase()!==username.toLowerCase())return json({error:"Invalid profile"},403);
   const now=Math.floor(Date.now()/1000),uuid=profile.id,until=now+3600;
   const signing=await crypto.subtle.importKey("raw",new TextEncoder().encode(env.AUTH_SECRET),{name:"HMAC",hash:"SHA-256"},false,["sign"]);
   const payload="session."+uuid+"."+until;
   const mac=Array.from(new Uint8Array(await crypto.subtle.sign("HMAC",signing,new TextEncoder().encode(payload))),x=>x.toString(16).padStart(2,"0")).join("");
   await env.DB.prepare("INSERT INTO verified_players(player_uuid,verified_at,last_seen_at) VALUES(?,?,?) ON CONFLICT(player_uuid) DO UPDATE SET verified_at=excluded.verified_at,last_seen_at=excluded.last_seen_at").bind(uuid,now,now).run();
   return json({verified:true,uuid,token:payload+"."+mac,expires:until});
  }
  if(path==="/offline/presence" && request.method==="POST"){
   if(!env.DB)return json({error:"Unavailable"},503);
   let b;try{const raw=await request.text();if(raw.length>8192)return json({error:"Too large"},413);b=JSON.parse(raw);}catch{return json({error:"Invalid request"},400);}
   if(!b||typeof b.installation!=="string"||!/^[a-f0-9]{64}$/.test(b.installation)||typeof b.server!=="string"||!/^[a-f0-9]{64}$/.test(b.server))return json({error:"Invalid guest"},400);
   const id=Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(b.installation))),x=>x.toString(16).padStart(2,"0")).join("");
   const now=Math.floor(Date.now()/1000);
   await env.DB.prepare("CREATE TABLE IF NOT EXISTS offline_presence (guest_id TEXT PRIMARY KEY, server_hash TEXT NOT NULL, updated_at INTEGER NOT NULL)").run();
   await env.DB.prepare("CREATE TABLE IF NOT EXISTS guest_cosmetics (guest_id TEXT PRIMARY KEY, server_hash TEXT NOT NULL, game_uuid TEXT NOT NULL, crown INTEGER NOT NULL, wings INTEGER NOT NULL, updated_at INTEGER NOT NULL)").run();
   if(typeof b.uuid!=="string"||!/^[a-f0-9]{32}$/.test(b.uuid)||b.uuid[12]!=="3"||typeof b.crown!=="boolean"||typeof b.wings!=="boolean")return json({error:"Invalid offline profile"},400);
   const plus=await sitePlusExpiry(b.plusProof);
   await updateBadge(env,'g:'+id,plus,b.badge,now,b.pet);
   await env.DB.prepare("DELETE FROM guest_cosmetics WHERE updated_at<?").bind(now-120).run();
   await env.DB.prepare("INSERT INTO guest_cosmetics VALUES(?,?,?,?,?,?) ON CONFLICT(guest_id) DO UPDATE SET server_hash=excluded.server_hash,game_uuid=excluded.game_uuid,crown=excluded.crown,wings=excluded.wings,updated_at=excluded.updated_at").bind(id,b.server,b.uuid,Number(!!plus&&b.crown),Number(!!plus&&b.wings),now).run();
   await env.DB.prepare("DELETE FROM offline_presence WHERE updated_at<?").bind(now-120).run();
   await env.DB.prepare("INSERT INTO offline_presence VALUES(?,?,?) ON CONFLICT(guest_id) DO UPDATE SET server_hash=excluded.server_hash,updated_at=excluded.updated_at").bind(id,b.server,now).run();
   const ids=Array.isArray(b.visible)?[...new Set(b.visible.filter(u=>typeof u==="string"&&/^[a-f0-9]{32}$/.test(u)))].slice(0,80):[]; const rows=ids.length?await env.DB.prepare("SELECT player_uuid AS uuid,crown,wings,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM cosmetic_presence LEFT JOIN plus_presence_badges pb ON pb.id='v:'||player_uuid AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE updated_at>? AND player_uuid IN ("+ids.map(()=>"?").join(",")+")").bind(now-120,...ids).all():await env.DB.prepare("SELECT player_uuid AS uuid,crown,wings,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM cosmetic_presence LEFT JOIN plus_presence_badges pb ON pb.id='v:'||player_uuid AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE server_hash=? AND updated_at>? LIMIT 500").bind(b.server,now-120).all();
   const guests=ids.length?await env.DB.prepare("SELECT game_uuid AS uuid,crown,wings,1 AS guest,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM guest_cosmetics LEFT JOIN plus_presence_badges pb ON pb.id='g:'||guest_id AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE updated_at>? AND game_uuid IN ("+ids.map(()=>"?").join(",")+")").bind(now-120,...ids).all():await env.DB.prepare("SELECT game_uuid AS uuid,crown,wings,1 AS guest,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM guest_cosmetics LEFT JOIN plus_presence_badges pb ON pb.id='g:'||guest_id AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE server_hash=? AND updated_at>? LIMIT 500").bind(b.server,now-120).all();
   return json({guest:true,players:[...guests.results,...rows.results]});
  }
  if(path==="/presence" && request.method==="POST"){
   if(!env.AUTH_SECRET||!env.DB)return json({error:"Unavailable"},503);
   const token=(request.headers.get("Authorization")||"").replace(/^Bearer /,"");
   const match=/^session\.([a-f0-9]{32})\.(\d{10})\.([a-f0-9]{64})$/.exec(token);
   const now=Math.floor(Date.now()/1000);
   if(!match||Number(match[2])<=now)return json({error:"Unauthorized"},401);
   const key=await crypto.subtle.importKey("raw",new TextEncoder().encode(env.AUTH_SECRET),{name:"HMAC",hash:"SHA-256"},false,["verify"]);
   if(!await crypto.subtle.verify("HMAC",key,Uint8Array.from(match[3].match(/../g),x=>parseInt(x,16)),new TextEncoder().encode("session."+match[1]+"."+match[2])))return json({error:"Unauthorized"},401);
   let b;try{const raw=await request.text();if(raw.length>8192)return json({error:"Too large"},413);b=JSON.parse(raw);}catch{return json({error:"Invalid request"},400);}
   if(!b||typeof b.server!=="string"||!/^[a-f0-9]{64}$/.test(b.server)||typeof b.crown!=="boolean"||typeof b.wings!=="boolean")return json({error:"Invalid presence"},400);
   const plus=await sitePlusExpiry(b.plusProof);
   await updateBadge(env,'v:'+match[1],plus,b.badge,now,b.pet);
   await env.DB.batch([env.DB.prepare("UPDATE verified_players SET last_seen_at=? WHERE player_uuid=?").bind(now,match[1]),env.DB.prepare("INSERT INTO cosmetic_presence(player_uuid,server_hash,crown,wings,updated_at) VALUES(?,?,?,?,?) ON CONFLICT(player_uuid) DO UPDATE SET server_hash=excluded.server_hash,crown=excluded.crown,wings=excluded.wings,updated_at=excluded.updated_at").bind(match[1],b.server,Number(!!plus&&b.crown),Number(!!plus&&b.wings),now)]);
   const ids=Array.isArray(b.visible)?[...new Set(b.visible.filter(u=>typeof u==="string"&&/^[a-f0-9]{32}$/.test(u)))].slice(0,80):[]; const rows=ids.length?await env.DB.prepare("SELECT player_uuid AS uuid,crown,wings,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM cosmetic_presence LEFT JOIN plus_presence_badges pb ON pb.id='v:'||player_uuid AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE updated_at>? AND player_uuid IN ("+ids.map(()=>"?").join(",")+")").bind(now-120,...ids).all():await env.DB.prepare("SELECT player_uuid AS uuid,crown,wings,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM cosmetic_presence LEFT JOIN plus_presence_badges pb ON pb.id='v:'||player_uuid AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE server_hash=? AND updated_at>? LIMIT 500").bind(b.server,now-120).all();
   await env.DB.prepare("CREATE TABLE IF NOT EXISTS guest_cosmetics (guest_id TEXT PRIMARY KEY, server_hash TEXT NOT NULL, game_uuid TEXT NOT NULL, crown INTEGER NOT NULL, wings INTEGER NOT NULL, updated_at INTEGER NOT NULL)").run();
   const guests=ids.length?await env.DB.prepare("SELECT game_uuid AS uuid,crown,wings,1 AS guest,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM guest_cosmetics LEFT JOIN plus_presence_badges pb ON pb.id='g:'||guest_id AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE updated_at>? AND game_uuid IN ("+ids.map(()=>"?").join(",")+")").bind(now-120,...ids).all():await env.DB.prepare("SELECT game_uuid AS uuid,crown,wings,1 AS guest,pb.badge AS plus_badge,COALESCE(pp.pet,-1) AS shoulder_pet FROM guest_cosmetics LEFT JOIN plus_presence_badges pb ON pb.id='g:'||guest_id AND pb.expires_at>unixepoch() LEFT JOIN plus_presence_pets pp ON pp.id=pb.id AND pp.expires_at>unixepoch() WHERE server_hash=? AND updated_at>? LIMIT 500").bind(b.server,now-120).all();
   return json({players:[...guests.results,...rows.results]});
  }
  if(request.method!=="GET")return json({error:"Method not allowed"},405);
  if(path==="/"||path==="/health"){
   let ready=false;
   try{if(env.DB){await env.DB.prepare("SELECT player_uuid FROM verified_players LIMIT 1").all();await env.DB.prepare("SELECT player_uuid FROM cosmetic_presence LIMIT 1").all();ready=true;}}catch(e){console.error("D1 health check failed");}
   return json({service:"IceVisuals Community",version:"1.0",status:"online",database:ready,cosmetics:false});
  }
  if(path==="/online"){
   if(!env.DB)return json({error:"Database unavailable"},503);
   try{const row=await env.DB.prepare("SELECT COUNT(*) AS online FROM verified_players WHERE last_seen_at > ?").bind(Math.floor(Date.now()/1000)-120).first();await env.DB.prepare("CREATE TABLE IF NOT EXISTS offline_presence (guest_id TEXT PRIMARY KEY, server_hash TEXT NOT NULL, updated_at INTEGER NOT NULL)").run();const guests=await env.DB.prepare("SELECT COUNT(*) AS online FROM offline_presence WHERE updated_at>?").bind(Math.floor(Date.now()/1000)-120).first();return json({online:row.online+guests.online,verified:row.online,offline:guests.online,windowSeconds:120});}catch(e){return json({error:"Database unavailable"},503);}
  }
  return json({error:"Not implemented"},404);
 }
};
