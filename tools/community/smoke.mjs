// Verify the deployed API with two synthetic offline clients. No real accounts or player data.
import assert from 'node:assert/strict';
import { randomBytes } from 'node:crypto';
const base='https://icevisualss.pages.dev/api/community';
const random=()=>randomBytes(32).toString('hex');
const uuid=()=>{const x=random().slice(0,32);return x.slice(0,12)+'3'+x.slice(13)};
const a=uuid(),b=uuid(),server=random(),visible=[a,b];
const health=await fetch(base+'/health');
assert.equal(health.status,200);
assert.equal((await health.json()).accountSession,true);
async function ping(uuid){
 const resp=await fetch(base+'/offline/presence',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({installation:random(),server,uuid,visible,crown:true,wings:true,pet:2,badge:1,headStyle:5,wingStyle:4,cape:true})});
 assert.equal(resp.status,200,await resp.clone().text());
 return (await resp.json()).players;
}
await ping(a);
const players=await ping(b);
assert(players.some(x=>x.uuid===a));
assert(players.some(x=>x.uuid===b));
assert(players.every(x=>x.plus_badge===-1&&x.crown===0&&x.cape===0));
console.log('Community production: two-way discovery, Plus authorization and v4 endpoint OK');
