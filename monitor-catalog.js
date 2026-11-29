'use strict';
const fs=require('node:fs'),path=require('node:path'),{execFile}=require('node:child_process');
function monitorCatalog(root){
  return new Promise((resolve,reject)=>{
    const exe=path.join(root,'RemoteAgent','bin','RemoteAgent.exe'),dll=path.join(root,'RemoteAgent','bin','RemoteAgent.dll');
    if(process.platform!=='win32'||(!fs.existsSync(exe)&&!fs.existsSync(dll)))return reject(Error('Build the Windows desktop helper to list monitors.'));
    execFile(fs.existsSync(exe)?exe:'dotnet',fs.existsSync(exe)?['--monitors']:[dll,'--monitors'],{cwd:root,windowsHide:true,timeout:5000,maxBuffer:65536},(error,stdout)=>{
      if(error)return reject(Error('Could not read Windows monitors.'));
      try{const data=JSON.parse(stdout);if(!Array.isArray(data.monitors))throw Error();resolve(data.monitors);}catch{reject(Error('Invalid monitor information from Windows.'));}
    });
  });
}
module.exports={monitorCatalog};
