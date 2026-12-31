// ==UserScript==
// @name         自動スクロール
// @match        <all_urls>
// @run-at       document-end
// ==/UserScript==
var on=false,timer=null;
var b=document.createElement('button');
b.textContent='⏬ 自動スクロール';
b.style.cssText='position:fixed;left:10px;bottom:150px;z-index:99999;padding:12px 18px;border:0;border-radius:24px;background:rgba(17,24,39,.92);color:#fff;font-size:16px';
b.onclick=function(){
  on=!on; b.textContent=on?'⏸ 停止':'⏬ 自動スクロール';
  if(on){timer=setInterval(function(){window.scrollBy(0,2)},30);}
  else{clearInterval(timer);}
};
document.body.appendChild(b);
