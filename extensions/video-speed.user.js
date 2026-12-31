// ==UserScript==
// @name         動画速度コントローラー
// @match        <all_urls>
// @run-at       document-end
// ==/UserScript==
setInterval(function(){
  document.querySelectorAll('video').forEach(function(v){
    if(v.dataset.speedUi) return; v.dataset.speedUi='1';
    var bar=document.createElement('div');
    bar.style.cssText='position:fixed;right:10px;bottom:90px;z-index:99999;display:flex;gap:6px';
    [1,1.5,2,0.5].forEach(function(r){
      var b=document.createElement('button'); b.textContent=r+'x';
      b.style.cssText='padding:10px 14px;border:0;border-radius:20px;background:rgba(17,24,39,.9);color:#fff;font-size:15px';
      b.onclick=function(){v.playbackRate=r};
      bar.appendChild(b);
    });
    document.body.appendChild(bar);
  });
},2000);
