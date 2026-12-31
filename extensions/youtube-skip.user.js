// ==UserScript==
// @name         YouTube広告スキップ補助
// @match        *://*.youtube.com/*
// @run-at       document-end
// ==/UserScript==
setInterval(function(){
  var skip=document.querySelector('.ytp-skip-ad-button,.ytp-ad-skip-button');
  if(skip) skip.click();
  var ad=document.querySelector('.ad-showing video');
  if(ad){ ad.muted=true; if(isFinite(ad.duration)) ad.currentTime=ad.duration; }
},500);
