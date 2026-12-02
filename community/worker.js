export default {
 async fetch(request, env) {
  const path = new URL(request.url).pathname;
  const json = (data,status=200)=>Response.json(data,{status,headers:{"Cache-Control":"no-store"}});
  if(path==="/auth/challenge" && request.method==="GET"){return json({error:"Authentication not enabled yet"},503);}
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
