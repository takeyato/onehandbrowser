// ==UserScript==
// @name         ページ翻訳ボタン
// @match        <all_urls>
// @run-at       document-end
// ==/UserScript==
var b=document.createElement('button');
b.textContent='🌐 翻訳';
b.style.cssText='position:fixed;left:10px;bottom:90px;z-index:99999;padding:12px 18px;border:0;border-radius:24px;background:rgba(17,24,39,.92);color:#fff;font-size:16px';
b.onclick=function(){
  location.href='https://translate.google.com/translate?sl=auto&tl=ja&u='+encodeURIComponent(location.href);
};
document.body.appendChild(b);
