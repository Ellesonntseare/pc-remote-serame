'use strict';
// Only called after the Hub has authenticated its main owner.
const http=require('node:http');
const origin='http://127.0.0.1:8880';
async function serve(req,res,pathname,hubOrigin){
 res.setHeader('Cache-Control','private, no-store');
 res.setHeader('Referrer-Policy','no-referrer');
 res.setHeader('X-Content-Type-Options','nosniff');
 res.setHeader('Content-Security-Policy',"default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; frame-ancestors 'none'; base-uri 'none'; object-src 'none'");
 function fail(status,message){
  if(res.headersSent){res.destroy();return}
  res.writeHead(status,{'Content-Type':'application/json; charset=utf-8'});
  res.end(JSON.stringify({error:message}));
 }
 if(pathname==='/smartprint'){res.writeHead(303,{Location:'/smartprint/'});return res.end()}
 const path=pathname.slice('/smartprint'.length);
 const api=path==='/api'&&req.method==='POST';
 if(!api&&!(req.method==='GET'&&(/^\/(?:logo\.jpg|staff\/[a-zA-Z0-9_-]+\.jpg)?$/.test(path))))return fail(404,'Unknown SmartPrint route.');
 if(api&&(req.headers.origin!==hubOrigin||req.headers['x-pcr']!=='1'||req.headers['content-type']!=='application/json'))return fail(403,'Use SmartPrint inside Elleson Hub.');
 // Never forward cookies, credentials, caller-specified destinations or arbitrary paths.
 const headers=api?{'Content-Type':'application/json',Origin:origin}:{};
 return new Promise(resolve=>{
  const upstream=http.request(origin+path,{method:req.method,headers,timeout:100000},result=>{
   if(result.headers['x-smartprint-admin']!=='1'){result.resume();fail(502,'Update SmartPrint on this host.');return resolve()}
   for(const key of ['content-type','content-disposition'])if(result.headers[key])res.setHeader(key,result.headers[key]);
   res.statusCode=result.statusCode;
   result.on('error',()=>{res.destroy();resolve()});
   result.on('end',resolve);
   result.pipe(res);
  });
  upstream.on('timeout',()=>upstream.destroy(Error('Timeout')));
  upstream.on('error',()=>{fail(503,'Start Akademia SmartPrint on the Elleson Hub PC, then reload.');resolve()});
  res.once('close',()=>{if(!res.writableEnded)upstream.destroy()});
  req.pipe(upstream);
 });
}
module.exports={serve};
