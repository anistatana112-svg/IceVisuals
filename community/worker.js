export default {
 async fetch(request, env) {
  const path = new URL(request.url).pathname;
  const json = (data,status=200)=>Response.json(data,{status,headers:{"Cache-Control":"no-store"}});
  if(request.method==="GET" && (path==="/"||path==="/health")) return json({service:"IceVisuals Community",version:"1.3",status:"online",database:!!env.DB,cosmetics:false});
  return json({error:"Not implemented"},404);
 }
};
