// ==UserScript==
// @name         Visimpex kosár frissítő (Árfigyelő)
// @namespace    raktar-arfigyelo
// @version      1.0.0
// @description  Árfigyelő kosárba rakás/törlés után VueKosarUpdate — nettó/bruttó újraszámolás
// @match        https://visimpex.hu/*
// @match        https://www.visimpex.hu/*
// @grant        none
// @connect      127.0.0.1
// ==/UserScript==

(function () {
  'use strict';
  var PORT = 18765;
  var URL = 'http://127.0.0.1:' + PORT + '/visimpex-kosar/ping';
  var lastSeq = -1;
  var busy = false;

  function frissitKosarat() {
    try {
      if (typeof VueKosarUpdate === 'function') {
        VueKosarUpdate(null, true);
        return true;
      }
    } catch (e) {}
    try {
      if (typeof vm !== 'undefined' && vm.$root) {
        vm.$root.$emit('Kosar_X', null, 'Update', 'CIKKID', null, true);
        return true;
      }
    } catch (e2) {}
    return false;
  }

  function poll() {
    if (busy) return;
    busy = true;
    fetch(URL, { cache: 'no-store' })
      .then(function (r) { return r.json(); })
      .then(function (j) {
        if (!j || typeof j.seq !== 'number') return;
        if (lastSeq < 0) { lastSeq = j.seq; return; }
        if (j.seq !== lastSeq) {
          lastSeq = j.seq;
          frissitKosarat();
          setTimeout(frissitKosarat, 400);
        }
      })
      .catch(function () {})
      .finally(function () { busy = false; });
  }

  setInterval(poll, 1200);
  poll();
})();
