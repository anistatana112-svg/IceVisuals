export default {
 async fetch(request, env) {
  const path = new URL(request.url).pathname;
  const json = (data,status=200)=>Response.json(data,{status,headers:{"Cache-Control":"no-store"}});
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
   return json({verified:true,uuid:profile.id});
  }
  if(request.method!=="GET")return json({error:"Method not allowed"},405);
  if(path==="/"||path==="/health"){
   let ready=false;
   try{if(env.DB){await env.DB.prepare("SELECT player_uuid FROM verified_players LIMIT 1").all();await env.DB.prepare("SELECT player_uuid FROM cosmetic_presence LIMIT 1").all();ready=true;}}catch(e){console.error("D1 health check failed");}
   return json({service:"IceVisuals Community",version:"1.3",status:"online",database:ready,cosmetics:false});
  }
  if(path==="/online"){
   if(!env.DB)return json({error:"Database unavailable"},503);
   try{const row=await env.DB.prepare("SELECT COUNT(*) AS online FROM verified_players WHERE last_seen_at > ?").bind(Math.floor(Date.now()/1000)-120).first();return json({online:row.online,windowSeconds:120});}catch(e){return json({error:"Database unavailable"},503);}
  }
  return json({error:"Not implemented"},404);
 }
};
